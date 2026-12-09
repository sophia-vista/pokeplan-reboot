package app.pokeplan.data

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@OptIn(ExperimentalEncodingApi::class)
class LinkTables(private val store: DataStore) {
    private val q get() = store.db.dataQueries
    private val rows = RecordRows(store)

    fun isActive(): Boolean = q.meta(META_LINK_TABLES).executeAsOneOrNull() == ACTIVE

    fun read(): String? = store.transaction { assembleText(inlinePhotos = false) }

    /**
     * The document as text, put together from the stored rows as they are (each row and each state value is already valid JSON), without parsing every row
     * into a tree and printing the tree again: LINK photos are base64 inside this document, and that route held about five copies of them at once, which ran a
     * phone out of memory (OutOfMemoryError in the JSON writer, 9 December 2026 diagnostics report). Same content and key order as [assemble].
     */
    private fun assembleText(inlinePhotos: Boolean): String? {
        val records = SLICES.map { slice -> slice to rows.records(slice.table) }.filter { it.second.isNotEmpty() }
        val taken = records.map { it.first.field }.toSet()
        val state = rows.state("link_state").filterKeys { it !in taken }
        if (state.isEmpty() && records.isEmpty()) return null
        var size = 2L
        state.forEach { (k, v) -> size += k.length + v.length + 6 }
        records.forEach { (slice, recs) -> size += slice.field.length + 8 + recs.sumOf { it.json.length + 1L } }
        val out = StringBuilder(size.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
        out.append('{')
        var first = true
        fun key(name: String) { if (!first) out.append(','); first = false; out.append(JsonPrimitive(name).toString()).append(':') }
        val files = store.photoFiles.takeIf { inlinePhotos }
        for ((k, v) in state) { key(k); out.append(if (k == "photos" && files != null) inlineText(files, v) else v) }
        for ((slice, recs) in records) {
            key(slice.field)
            out.append('[')
            recs.forEachIndexed { i, r -> if (i > 0) out.append(','); out.append(r.json) }
            out.append(']')
        }
        return out.append('}').toString()
    }

    fun write(document: String) {
        val parsed = externalized(parse(document))
        store.transaction { replaceRows(parsed) }
    }

    /** The document as a backup, an export or a kept copy carries it: every photo's bytes back inline as base64 (`MODULES/LINK.md` 3.3A). */
    fun snapshot(): String? = store.transaction { assembleText(inlinePhotos = true) }

    /** A document text (as read from the live tables) with the photos' bytes put back inline, for a copy kept aside; unchanged when it has no photo files to put back. */
    fun withPhotosInline(document: String): String {
        val files = store.photoFiles ?: return document
        val parsed = runCatching { parse(document) }.getOrNull() ?: return document
        val array = parsed["photos"] as? JsonArray ?: return document
        if (array.none { needsBytes(it) }) return document
        return JSON.encodeToString(JsonElement.serializer(), JsonObject(parsed + ("photos" to JsonArray(array.map { inlinePhoto(files, it) }))))
    }

    /** The bytes of a photo kept as a file, or null. */
    fun photoBytes(id: String): ByteArray? = store.photoFiles?.get(id)

    private fun needsBytes(photo: JsonElement): Boolean {
        val o = photo as? JsonObject ?: return false
        return (o["data"] as? JsonPrimitive)?.contentOrNull.isNullOrEmpty() && (o["id"] as? JsonPrimitive)?.contentOrNull != null
    }

    private fun inlinePhoto(files: PhotoFiles, photo: JsonElement): JsonElement {
        if (!needsBytes(photo)) return photo
        val o = photo as JsonObject
        val bytes = files.get((o["id"] as JsonPrimitive).content) ?: return photo
        return JsonObject(o + ("data" to JsonPrimitive(Base64.encode(bytes))))
    }

    /**
     * Writes each photo that still carries inline bytes out to its file and leaves its row with `data` empty. A photo is only slimmed after its file
     * reads back at the same length; one that cannot be written (disk full, a text that is not base64) keeps its bytes inline, so nothing is lost.
     * With no [PhotoFiles] set the document is returned as it is.
     */
    private fun externalized(document: JsonObject): JsonObject {
        val files = store.photoFiles ?: return document
        val array = document["photos"] as? JsonArray ?: return document
        if (array.none { hasInlineBytes(it) }) return document
        return JsonObject(document + ("photos" to JsonArray(array.map { slimmed(files, it) ?: it })))
    }

    private fun hasInlineBytes(photo: JsonElement): Boolean = !((photo as? JsonObject)?.get("data") as? JsonPrimitive)?.contentOrNull.isNullOrEmpty()

    /** The photo without its bytes once they are safely in a file; null when they could not be moved. */
    private fun slimmed(files: PhotoFiles, photo: JsonElement): JsonElement? {
        val o = photo as? JsonObject ?: return null
        val data = (o["data"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotEmpty() } ?: return null
        val id = (o["id"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotEmpty() && it.none { c -> c == '/' || c == '\\' || c == '.' } } ?: return null
        return try {
            val bytes = Base64.decode(data)
            if (files.size(id) != bytes.size.toLong()) files.put(id, bytes)
            if (files.size(id) != bytes.size.toLong()) null else JsonObject(o + ("data" to JsonPrimitive("")))
        } catch (e: Exception) {
            null
        }
    }

    /**
     * The one-time move of the photos already stored inline in `link_state` to files (`MODULES/LINK.md` 3.3A). The old text is handed to [keepAside] first; each photo
     * is written and read back before anything in the database changes, and the rows are then slimmed in one transaction with the flag set. Returns true when it moved
     * something; false when there was nothing to move, no [PhotoFiles] is set, or a photo could not be written (the document is then left exactly as it was and the
     * move is tried again at the next start).
     */
    fun movePhotosToFiles(keepAside: (String) -> Unit): Boolean {
        val files = store.photoFiles ?: return false
        if (!isActive() || q.meta(META_LINK_PHOTOS).executeAsOneOrNull() == FILES) return false
        val state = store.transaction { rows.state("link_state") }
        val text = state["photos"]
        val array = text?.let { runCatching { JSON.parseToJsonElement(it) as? JsonArray }.getOrNull() }
        if (text == null || array == null || array.none { hasInlineBytes(it) }) {
            if (text == null || array != null) store.transaction { q.setMeta(META_LINK_PHOTOS, FILES) }
            return false
        }
        keepAside(text)
        val slim = array.map { photo -> if (hasInlineBytes(photo)) slimmed(files, photo) ?: return false else photo }
        val wanted = state + ("photos" to JSON.encodeToString(JsonElement.serializer(), JsonArray(slim)))
        store.transaction {
            rows.diffState("link_state", wanted, known = state)
            q.setMeta(META_LINK_PHOTOS, FILES)
        }
        return true
    }

    /**
     * Removes photo files no photo in the document refers to and that were written more than [graceMillis] ago (a deleted photo's file stays a while so Undo,
     * which restores the earlier LINK data, still finds it). When the photos cannot be read, nothing is removed.
     */
    fun sweepPhotoFiles(nowMillis: Long, graceMillis: Long) {
        val files = store.photoFiles ?: return
        val text = store.transaction { rows.state("link_state")["photos"] }
        val referenced = if (text == null) emptySet() else runCatching {
            (JSON.parseToJsonElement(text) as JsonArray).mapNotNull { ((it as? JsonObject)?.get("id") as? JsonPrimitive)?.contentOrNull }.toSet()
        }.getOrNull() ?: return
        sweepPhotoFiles(files, referenced, nowMillis, graceMillis)
    }

    /** As above, for a caller that knows which photos are kept (the model, right after an erase). */
    fun sweepPhotoFiles(keep: Set<String>, nowMillis: Long, graceMillis: Long) {
        val files = store.photoFiles ?: return
        sweepPhotoFiles(files, keep, nowMillis, graceMillis)
    }

    private fun sweepPhotoFiles(files: PhotoFiles, keep: Set<String>, nowMillis: Long, graceMillis: Long) {
        for ((id, writtenAt) in files.list()) if (id !in keep && nowMillis - writtenAt >= graceMillis) runCatching { files.delete(id) }
    }

    fun activate(document: String?, nowMillis: Long): Boolean {
        if (isActive()) return false
        val parsed = document?.let { externalized(parse(it)) }
        store.transaction {
            if (parsed != null) {
                replaceRows(parsed)
                val back = assemble()
                check(back != null && canonical(back) == canonical(parsed)) { "the Link records did not read back equal" }
            }
            q.setMeta(META_LINK_TABLES, ACTIVE)
            q.setMeta(META_LINK_TABLES_AT, nowMillis.toString())
        }
        return parsed != null
    }

    fun readKind(field: String): String {
        val slice = SLICES.firstOrNull { it.field == field } ?: error("unknown kind of LINK record: $field")
        return store.transaction { JSON.encodeToString(JsonElement.serializer(), JsonArray(rows.records(slice.table).map { JSON.parseToJsonElement(it.json) })) }
    }

    fun erase(field: String) {
        val slice = SLICES.firstOrNull { it.field == field } ?: error("unknown kind of LINK record: $field")
        store.transaction { store.driver.execute(null, "DELETE FROM ${slice.table}", 0) }
    }

    fun clear() {
        store.transaction {
            for (slice in SLICES) store.driver.execute(null, "DELETE FROM ${slice.table}", 0)
            store.driver.execute(null, "DELETE FROM link_state", 0)
        }
        store.photoFiles?.let { files -> for ((id, _) in files.list()) runCatching { files.delete(id) } }
    }

    private fun replaceRows(document: JsonObject) {
        for (slice in SLICES) rows.diffRecords(slice.table, rowsOf(slice, document[slice.field] as? JsonArray))
        val state = document.filterKeys { key -> SLICES.none { it.field == key && document[key] is JsonArray } }
        rows.diffState("link_state", state.mapValues { JSON.encodeToString(JsonElement.serializer(), it.value) })
    }

    private fun rowsOf(slice: Slice, array: JsonArray?): List<RecordRows.Row> {
        val seen = mutableSetOf<String>()
        return array.orEmpty().mapIndexed { index, element ->
            val obj = element as? JsonObject ?: error("a record of ${slice.field} is not an object")
            var key = (obj["id"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotEmpty() } ?: "#$index"
            if (!seen.add(key)) { key = "#$index"; seen.add(key) }
            RecordRows.Row(key, index, (obj[slice.dayField] as? JsonPrimitive)?.contentOrNull, JSON.encodeToString(JsonElement.serializer(), obj))
        }
    }

    private fun assemble(): JsonObject? {
        val fields = mutableMapOf<String, JsonElement>()
        for ((key, json) in rows.state("link_state")) fields[key] = JSON.parseToJsonElement(json)
        var any = fields.isNotEmpty()
        for (slice in SLICES) {
            val records = rows.records(slice.table).map { JSON.parseToJsonElement(it.json) }
            if (records.isNotEmpty()) { fields[slice.field] = JsonArray(records); any = true }
        }
        return if (any) JsonObject(fields) else null
    }

    /** The `photos` array text with each photo's bytes read back from its file; a photo with no file, or one that already has bytes, is kept as it is. */
    private fun inlineText(files: PhotoFiles, text: String): String {
        val array = runCatching { JSON.parseToJsonElement(text) as? JsonArray }.getOrNull() ?: return text
        if (array.none { needsBytes(it) }) return text
        return JSON.encodeToString(JsonElement.serializer(), JsonArray(array.map { inlinePhoto(files, it) }))
    }

    private class Slice(val field: String, val table: String, val dayField: String)

    companion object {
        const val META_LINK_TABLES = "link_store"
        const val META_LINK_TABLES_AT = "link_store_since"
        const val ACTIVE = "tables"
        const val META_LINK_PHOTOS = "link_photos"
        const val FILES = "files"

        private val JSON = Json { encodeDefaults = true }

        private val SLICES = listOf(
            Slice("people", "link_person", "day"),
            Slice("notes", "link_note", "day"),
            Slice("dates", "link_date", "day"),
            Slice("followUps", "link_followup", "due"),
        )

        val KINDS: List<String> = SLICES.map { it.field }

        private fun parse(text: String): JsonObject = JSON.parseToJsonElement(text) as? JsonObject ?: error("the Link document is not a JSON object")

        private fun canonical(document: JsonObject): JsonObject =
            JsonObject(document.filterNot { (key, value) -> SLICES.any { it.field == key } && (value as? JsonArray)?.isEmpty() == true })
    }
}
