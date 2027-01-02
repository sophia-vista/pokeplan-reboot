package app.pokeplan.data

import app.cash.sqldelight.db.QueryResult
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

    private class Cache(val cipher: Any?, val fingerprint: List<Pair<Long, Long>>, val records: Map<String, List<RecordRows.Row>>, val state: Map<String, String>)

    @Volatile private var cache: Cache? = null

    @Volatile private var openChecked = false

    internal fun discardCachedRows() {
        cache = null
        openChecked = false
    }

    private fun fingerprint(): List<Pair<Long, Long>> = (SLICES.map { it.table } + STATE).map { t ->
        var n = 0L; var len = 0L
        store.driver.executeQuery(null, "SELECT COUNT(*), COALESCE(SUM(LENGTH(json)), 0) FROM $t", { c -> if (c.next().value) { n = c.getLong(0) ?: 0L; len = c.getLong(1) ?: 0L }; QueryResult.Unit }, 0)
        n to len
    }

    private fun validCache(): Cache? {
        val kept = cache ?: return null
        if (kept.cipher === store.linkCipher && kept.fingerprint == fingerprint()) return kept
        cache = null
        return null
    }

    fun isSealed(): Boolean = q.meta(META_LINK_SEALED).executeAsOneOrNull() == SEALED

    private fun codec(): RecordRows.Codec? {
        if (!isSealed()) return null
        val c = store.linkCipher ?: throw LinkLockedException()
        return RecordRows.Codec({ c.seal(it) }, { c.open(it) ?: throw LinkLockedException() })
    }

    private fun opened(): Pair<Map<String, List<RecordRows.Row>>, Map<String, String>> {
        validCache()?.let { return it.records to it.state }
        val codec = codec()
        val records = SLICES.associate { it.table to rows.records(it.table, codec) }
        val state = rows.state(STATE, codec)
        if (codec != null) cache = Cache(store.linkCipher, fingerprint(), records, state)
        return records to state
    }

    private fun photos(): PhotoFiles? {
        val inner = store.photoFiles ?: return null
        return object : PhotoFiles by inner {
            override fun put(id: String, bytes: ByteArray) {
                if (!isSealed()) return inner.put(id, bytes)
                inner.put(id, (store.linkCipher as? BlobCipher ?: throw LinkLockedException()).sealBytes(bytes))
            }

            override fun get(id: String): ByteArray? {
                val raw = inner.get(id) ?: return null
                return if (BlobCipher.isSealed(raw)) (store.linkCipher as? BlobCipher)?.openBytes(raw) else raw
            }

            override fun size(id: String): Long? = if (isSealed()) get(id)?.size?.toLong() else inner.size(id)
        }
    }

    fun isActive(): Boolean = q.meta(META_LINK_TABLES).executeAsOneOrNull() == ACTIVE

    fun read(): String? = store.transaction { assembleText(inlinePhotos = false) }

    fun readOrNull(): String? = store.transaction {
        try { assembleText(inlinePhotos = false) } catch (e: SealedRowsException) { null }
    }

    /**
     * The document as text, put together from the stored rows as they are (each row and each state value is already valid JSON), without parsing every row
     * into a tree and printing the tree again: LINK photos are base64 inside this document, and that route held about five copies of them at once, which ran a
     * phone out of memory (OutOfMemoryError in the JSON writer, 9 December 2026 diagnostics report). Same content and key order as [assemble].
     */
    private fun assembleText(inlinePhotos: Boolean): String? {
        val (tables, allState) = opened()
        val records = SLICES.map { slice -> slice to tables.getValue(slice.table) }.filter { it.second.isNotEmpty() }
        val taken = records.map { it.first.field }.toSet()
        val state = allState.filterKeys { it !in taken }
        if (state.isEmpty() && records.isEmpty()) return null
        var size = 2L
        state.forEach { (k, v) -> size += k.length + v.length + 6 }
        records.forEach { (slice, recs) -> size += slice.field.length + 8 + recs.sumOf { it.json.length + 1L } }
        val out = StringBuilder(size.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
        out.append('{')
        var first = true
        fun key(name: String) { if (!first) out.append(','); first = false; out.append(JsonPrimitive(name).toString()).append(':') }
        val files = photos().takeIf { inlinePhotos }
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
        if (isSealed() && store.linkCipher == null) throw LinkLockedException()
        val parsed = externalized(parse(document))
        var written: Pair<Map<String, List<RecordRows.Row>>, Map<String, String>>? = null
        try {
            store.transaction {
                if (isSealed() && !openChecked) { if (locked()) throw LinkLockedException(); openChecked = true }
                written = replaceRows(parsed)
            }
        } catch (e: Throwable) { cache = null; throw e }
        if (isSealed()) written?.let { (records, state) -> cache = Cache(store.linkCipher, fingerprint(), records, state) }
    }

    fun locked(): Boolean {
        if (!isSealed()) return false
        val c = store.linkCipher ?: return true
        if (validCache() != null) return false
        return SLICES.any { s -> rows.records(s.table).any { !c.opens(it.json) } } || rows.state(STATE).values.any { !c.opens(it) }
    }

    fun opens(): Boolean = store.transaction { try { assembleText(inlinePhotos = false); true } catch (e: SealedRowsException) { false } }

    fun holdsSealedRows(): Boolean = isSealed() && !rows.isEmpty(SLICES.map { it.table } + STATE)

    fun setLockedAside() = store.transaction {
        cache = null
        openChecked = false
        val text = rows.asSealedText(SLICES.map { it.table }, STATE)
        q.liveWrite("aside:link:locked:" + Sha256.hex(text).take(16), text, 0L)
        for (t in SLICES.map { it.table } + STATE) store.driver.execute(null, "DELETE FROM $t", 0)
    }

    fun seal(nowMillis: Long): Boolean {
        if (isSealed() || !isActive()) return false
        val c = store.linkCipher ?: return false
        sealPhotoFiles(c as? BlobCipher ?: return false)
        cache = null
        store.transaction {
            val before = assembleText(inlinePhotos = false)
            for (slice in SLICES) {
                for (row in rows.records(slice.table)) if (!RowCipher.isSealed(row.json)) {
                    store.driver.execute(null, "UPDATE ${slice.table} SET json = ?, day = NULL WHERE key = ?", 2) { bindString(0, c.seal(row.json)); bindString(1, row.key) }
                }
            }
            for ((key, json) in rows.state(STATE)) if (!RowCipher.isSealed(json)) {
                store.driver.execute(null, "UPDATE $STATE SET json = ? WHERE key = ?", 2) { bindString(0, c.seal(json)); bindString(1, key) }
            }
            sealKeptAside(c)
            q.setMeta(META_LINK_SEALED, SEALED)
            q.setMeta(META_LINK_SEALED_AT, nowMillis.toString())
            cache = null
            check(assembleText(inlinePhotos = false) == before) { "the Link records did not read back equal after sealing" }
            check(SLICES.all { s -> rows.records(s.table).all { RowCipher.isSealed(it.json) && it.day == null } } && rows.state(STATE).values.all(RowCipher::isSealed)) { "a Link row is still in clear" }
        }
        cache = null
        return true
    }

    private fun sealPhotoFiles(cipher: BlobCipher) {
        val files = store.photoFiles ?: return
        files.clearPartial()
        for ((id, _) in files.list()) {
            val plain = files.get(id) ?: error("a Link photo could not be read")
            if (BlobCipher.isSealed(plain)) continue
            val sealed = cipher.sealBytes(plain)
            check(cipher.openBytes(sealed)?.contentEquals(plain) == true) { "a Link photo did not open again" }
            files.put(id, sealed)
        }
    }

    private fun sealKeptAside(c: RowCipher) {
        val names = mutableListOf<String>()
        store.driver.executeQuery(null, "SELECT name FROM live_document WHERE name LIKE 'aside:link:%'", { cur ->
            while (cur.next().value) names += cur.getString(0)!!
            QueryResult.Unit
        }, 0)
        for (name in names) {
            if (name.startsWith("aside:link:locked:")) continue
            val json = q.liveRead(name).executeAsOneOrNull() ?: continue
            if (!RowCipher.isSealed(json)) q.liveWrite(name, c.seal(json), 0L)
        }
    }

    fun scrub(): Boolean {
        val vacuumed = runCatching { store.driver.execute(null, "VACUUM", 0) }.isSuccess
        val checkpointed = runCatching { store.driver.executeQuery(null, "PRAGMA wal_checkpoint(TRUNCATE)", { cur -> while (cur.next().value) Unit; QueryResult.Unit }, 0) }.isSuccess
        if (!vacuumed || !checkpointed) return false
        runCatching { q.setMeta(META_LINK_SCRUBBED, SCRUBBED) }
        return true
    }

    fun needsScrub(): Boolean = isSealed() && q.meta(META_LINK_SCRUBBED).executeAsOneOrNull() != SCRUBBED

    fun snapshot(): String? = store.transaction { assembleText(inlinePhotos = true) }

    /** The bytes of a photo kept as a file, or null. */
    fun photoBytes(id: String): ByteArray? = photos()?.get(id)

    fun missingPhotos(): Int {
        val text = store.transaction { opened().second["photos"] } ?: return 0
        val array = runCatching { JSON.parseToJsonElement(text) as? JsonArray }.getOrNull() ?: return 0
        return array.filter { needsBytes(it) }.map { ((it as JsonObject)["id"] as JsonPrimitive).content }.distinct().count { store.photoFiles?.size(it) == null }
    }

    internal fun fileIds(text: String): List<String> {
        val array = (JSON.parseToJsonElement(text) as? JsonObject)?.get("photos") as? JsonArray ?: return emptyList()
        return array.filter(::needsBytes).map { ((it as JsonObject).getValue("id") as JsonPrimitive).content }.distinct()
    }

    internal fun restorePhotos(text: String, ids: Set<String>, photo: (String) -> ByteArray?, created: MutableList<String>): String {
        val files = photos() ?: return text.also { check(ids.isEmpty()) }
        val document = JSON.parseToJsonElement(text) as JsonObject
        val array = document["photos"] as? JsonArray ?: return text.also { check(ids.isEmpty()) }
        val pending = ids.toMutableSet()
        val seen = mutableSetOf<String>()
        val restored = array.map { element ->
            val item = element as JsonObject
            val id = (item.getValue("id") as JsonPrimitive).content
            require(id.isNotEmpty() && id.none { it == '/' || it == '\\' || it == '.' } && seen.add(id))
            val bytes = when {
                pending.remove(id) -> checkNotNull(photo(id)) { "a Link photo could not be read from the backup" }
                hasInlineBytes(item) -> Base64.decode((item.getValue("data") as JsonPrimitive).content)
                else -> return@map item
            }
            var target = id
            if (!files.get(id).contentEquals(bytes)) {
                if (store.photoFiles?.size(id) != null) {
                    target = "restore_${kotlin.random.Random.nextLong().toULong().toString(16)}"
                    check(store.photoFiles?.size(target) == null && target !in pending && seen.add(target))
                }
                created += target
                files.put(target, bytes)
                check(files.get(target).contentEquals(bytes)) { "could not save a Link photo" }
            }
            JsonObject(item + mapOf("id" to JsonPrimitive(target), "data" to JsonPrimitive("")))
        }
        check(pending.isEmpty())
        return JsonObject(document + ("photos" to JsonArray(restored))).toString()
    }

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
        val files = photos() ?: return document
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
        val files = photos() ?: return false
        if (isSealed() || !isActive() || q.meta(META_LINK_PHOTOS).executeAsOneOrNull() == FILES) return false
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
        if (q.liveNames().executeAsList().any { it.startsWith("aside:link:locked:") }) return
        val text = try { store.transaction { opened().second["photos"] } } catch (e: SealedRowsException) { return }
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
        return store.transaction { JSON.encodeToString(JsonElement.serializer(), JsonArray(opened().first.getValue(slice.table).map { JSON.parseToJsonElement(it.json) })) }
    }

    fun erase(field: String) {
        val slice = SLICES.firstOrNull { it.field == field } ?: error("unknown kind of LINK record: $field")
        store.transaction { store.driver.execute(null, "DELETE FROM ${slice.table}", 0) }
    }

    fun clear() {
        cache = null
        store.transaction {
            for (slice in SLICES) store.driver.execute(null, "DELETE FROM ${slice.table}", 0)
            store.driver.execute(null, "DELETE FROM link_state", 0)
        }
        store.photoFiles?.let { files -> for ((id, _) in files.list()) runCatching { files.delete(id) } }
    }

    private fun replaceRows(document: JsonObject): Pair<Map<String, List<RecordRows.Row>>, Map<String, String>> {
        val codec = codec()
        val known = validCache()
        val records = SLICES.associate { slice ->
            val built = rowsOf(slice, document[slice.field] as? JsonArray)
            rows.diffRecords(slice.table, built, codec, known?.records?.get(slice.table)?.associateBy { it.key })
            slice.table to if (codec == null) built else built.map { RecordRows.Row(it.key, it.position, null, it.json) }
        }
        val state = document.filterKeys { key -> SLICES.none { it.field == key && document[key] is JsonArray } }
            .mapValues { JSON.encodeToString(JsonElement.serializer(), it.value) }
        rows.diffState(STATE, state, codec, known?.state)
        return records to state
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
        val (tables, state) = opened()
        val fields = mutableMapOf<String, JsonElement>()
        for ((key, json) in state) fields[key] = JSON.parseToJsonElement(json)
        var any = fields.isNotEmpty()
        for (slice in SLICES) {
            val records = tables.getValue(slice.table).map { JSON.parseToJsonElement(it.json) }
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
        const val META_LINK_SEALED = "link_sealed"
        const val META_LINK_SEALED_AT = "link_sealed_since"
        const val META_LINK_SCRUBBED = "link_scrubbed"
        const val SEALED = "sealed"
        const val SCRUBBED = "done"
        private const val STATE = "link_state"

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
