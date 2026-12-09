package app.pokeplan.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

class LinkTables(private val store: DataStore) {
    private val q get() = store.db.dataQueries
    private val rows = RecordRows(store)

    fun isActive(): Boolean = q.meta(META_LINK_TABLES).executeAsOneOrNull() == ACTIVE

    fun read(): String? = store.transaction { assembleText() }

    /**
     * The document as text, put together from the stored rows as they are (each row and each state value is already valid JSON), without parsing every row
     * into a tree and printing the tree again: LINK photos are base64 inside this document, and that route held about five copies of them at once, which ran a
     * phone out of memory (OutOfMemoryError in the JSON writer, 9 December 2026 diagnostics report). Same content and key order as [assemble].
     */
    private fun assembleText(): String? {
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
        for ((k, v) in state) { key(k); out.append(v) }
        for ((slice, recs) in records) {
            key(slice.field)
            out.append('[')
            recs.forEachIndexed { i, r -> if (i > 0) out.append(','); out.append(r.json) }
            out.append(']')
        }
        return out.append('}').toString()
    }

    fun write(document: String) {
        val parsed = parse(document)
        store.transaction { replaceRows(parsed) }
    }

    fun activate(document: String?, nowMillis: Long): Boolean {
        if (isActive()) return false
        val parsed = document?.let(::parse)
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

    private class Slice(val field: String, val table: String, val dayField: String)

    companion object {
        const val META_LINK_TABLES = "link_store"
        const val META_LINK_TABLES_AT = "link_store_since"
        const val ACTIVE = "tables"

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
