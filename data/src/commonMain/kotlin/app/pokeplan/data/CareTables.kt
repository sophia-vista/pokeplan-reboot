package app.pokeplan.data

import app.cash.sqldelight.db.QueryResult
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

class CareTables(private val store: DataStore) {
    private val q get() = store.db.dataQueries
    private val rows = RecordRows(store)

    /**
     * The diary and journal rows and the state fields as they were last written or read, opened (plain text, in memory only: the same text the app already holds as its Care document),
     * so a save need not open every sealed row to learn which ones changed (one Android Keystore call per row; Heal had the same cost, owner, 21 November 2026). It is
     * used only while it provably still matches the database: the same sealed state, the same key object, and each sealed table's row count and total text length as
     * when it was made; anything else throws it away. Nothing is cached for a locked Care.
     */
    private class Cache(val sealed: Boolean, val cipher: Any?, val fingerprint: List<Pair<Long, Long>>, val records: Map<String, List<RecordRows.Row>>, val state: Map<String, String>)

    @Volatile private var cache: Cache? = null

    @Volatile private var openChecked = false

    private fun fingerprint(): List<Pair<Long, Long>> = (SEALED_TABLES + STATE).map { t ->
        var n = 0L; var len = 0L
        store.driver.executeQuery(null, "SELECT COUNT(*), COALESCE(SUM(LENGTH(json)), 0) FROM $t", { c -> if (c.next().value) { n = c.getLong(0) ?: 0L; len = c.getLong(1) ?: 0L }; QueryResult.Unit }, 0)
        n to len
    }

    private fun validCache(): Cache? {
        val kept = cache ?: return null
        if (kept.sealed == isSealed() && kept.cipher === store.careCipher && kept.fingerprint == fingerprint()) return kept
        cache = null
        return null
    }

    private fun remember(records: Map<String, List<RecordRows.Row>>, state: Map<String, String>) {
        cache = Cache(isSealed(), store.careCipher, fingerprint(), records, state)
    }

    /** Whether the diary and journal rows (and the state fields, which hold the journal draft) are sealed (set once by [seal]); the marker is never cleared, not even by [clear]. */
    fun isSealed(): Boolean = q.meta(META_CARE_SEALED).executeAsOneOrNull() == SEALED

    private fun codec(): RecordRows.Codec? {
        if (!isSealed()) return null
        val c = store.careCipher ?: throw CareLockedException()
        return RecordRows.Codec({ c.seal(it) }, { c.open(it) ?: throw CareLockedException() })
    }

    fun isActive(): Boolean = q.meta(META_CARE_TABLES).executeAsOneOrNull() == ACTIVE

    fun read(): String? = store.transaction { assemble()?.let { JSON.encodeToString(JsonElement.serializer(), it) } }

    /** Care's document, or null when it is empty or locked: the callers that must not fail inside a transaction (or that treat a locked Care as empty) use this. */
    fun readOrNull(): String? = store.transaction {
        // Caught inside the transaction body: an exception leaving a (nested) transaction would roll back the one around it.
        try { assemble()?.let { JSON.encodeToString(JsonElement.serializer(), it) } } catch (e: CareLockedException) { null }
    }

    /** The document for a copy that leaves the tables: sealed whole with this phone's key once the rows are sealed. */
    fun snapshot(): String? = readOrNull()?.let { text -> if (isSealed()) (store.careCipher ?: throw CareLockedException()).seal(text) else text }

    fun write(document: String) {
        val parsed = parse(document)
        var pending: Pair<Map<String, List<RecordRows.Row>>, Map<String, String>>? = null
        try {
            store.transaction {
                if (isSealed()) {
                    if (store.careCipher == null) throw CareLockedException() // no key: nothing is written (fail closed)
                    if (!openChecked) { if (locked()) keepLockedAside(); openChecked = true }
                }
                pending = replaceRows(parsed)
            }
        } catch (e: Throwable) { cache = null; throw e }
        if (isSealed()) pending?.let { (records, state) -> remember(records, state) }
    }

    /** Whether a sealed diary or journal holds a row this phone's key cannot open. */
    fun locked(): Boolean {
        if (!isSealed()) return false
        val c = store.careCipher ?: return true
        if (validCache() != null) return false
        return SEALED_TABLES.any { t -> rows.records(t).any { c.open(it.json) == null } } || rows.state(STATE).values.any { c.open(it) == null }
    }

    /** Rows sealed with another key are kept as they are (still sealed) in a copy, and the tables start empty, so the app never mixes the two. */
    private fun keepLockedAside() {
        cache = null
        val raw = JsonObject(SEALED_TABLES.associateWith { t -> JsonArray(rows.records(t).map { r -> JsonPrimitive(r.json) }) } + (STATE to JsonArray(rows.state(STATE).values.map { JsonPrimitive(it) })))
        val text = JSON.encodeToString(JsonElement.serializer(), raw)
        q.liveWrite("aside:care:locked:" + Sha256.hex(text).take(16), text, 0L)
        for (t in SEALED_TABLES + STATE) store.driver.execute(null, "DELETE FROM $t", 0)
    }

    /**
     * Seals the diary and journal rows and the state fields once, in one transaction: each row's text is sealed and its day column cleared, the plaintext copies kept aside are sealed whole,
     * the marker is set, and the whole document must read back equal. Returns false when it is already sealed, the tables are not active or there is no key.
     */
    fun seal(nowMillis: Long): Boolean {
        if (isSealed() || !isActive()) return false
        val c = store.careCipher ?: return false
        cache = null
        store.transaction {
            val before = assemble(fresh = true)
            for (t in SEALED_TABLES) sealTable(t, c)
            sealState(c)
            sealKeptAside(c)
            q.setMeta(META_CARE_SEALED, SEALED)
            q.setMeta(META_CARE_SEALED_AT, nowMillis.toString())
            val back = assemble(fresh = true)
            check(back == before) { "the Care records did not read back equal after sealing" }
            check(SEALED_TABLES.all { t -> rows.records(t).all { RowCipher.isSealed(it.json) && it.day == null } } && rows.state(STATE).values.all(RowCipher::isSealed)) { "a Care row is still in clear" }
        }
        cache = null
        return true
    }

    private fun sealTable(table: String, c: RowCipher) {
        for (row in rows.records(table)) {
            if (RowCipher.isSealed(row.json)) continue
            store.driver.execute(null, "UPDATE $table SET json = ?, day = NULL WHERE key = ?", 2) { bindString(0, c.seal(row.json)); bindString(1, row.key) }
        }
    }

    private fun sealState(c: RowCipher) {
        for ((key, json) in rows.state(STATE)) {
            if (RowCipher.isSealed(json)) continue
            store.driver.execute(null, "UPDATE $STATE SET json = ? WHERE key = ?", 2) { bindString(0, c.seal(json)); bindString(1, key) }
        }
    }

    private fun sealKeptAside(c: RowCipher) {
        val copies = mutableListOf<Triple<String, String, Long>>()
        store.driver.executeQuery(null, "SELECT name, json, updated_at FROM live_document WHERE name LIKE 'aside:care:%'", { cur ->
            while (cur.next().value) copies += Triple(cur.getString(0)!!, cur.getString(1)!!, cur.getLong(2)!!)
            QueryResult.Unit
        }, 0)
        for ((name, json, at) in copies) if (!name.startsWith("aside:care:locked:") && !RowCipher.isSealed(json)) q.liveWrite(name, c.seal(json), at)
    }

    /**
     * After [seal]: forgets what the old plaintext rows left in the file's free pages and write-ahead log (VACUUM, then a truncating checkpoint). Outside any
     * transaction; it reports whether both steps succeeded, and a failure is retried at the next start ([needsScrub]).
     */
    fun scrub(): Boolean {
        val vacuumed = runCatching { store.driver.execute(null, "VACUUM", 0) }.isSuccess
        val checkpointed = runCatching { store.driver.executeQuery(null, "PRAGMA wal_checkpoint(TRUNCATE)", { cur -> while (cur.next().value) Unit; QueryResult.Unit }, 0) }.isSuccess
        if (!vacuumed || !checkpointed) return false
        runCatching { q.setMeta(META_CARE_SCRUBBED, SCRUBBED) }
        return true
    }

    fun needsScrub(): Boolean = isSealed() && q.meta(META_CARE_SCRUBBED).executeAsOneOrNull() != SCRUBBED

    fun activate(document: String?, nowMillis: Long): Boolean {
        if (isActive()) return false
        val parsed = document?.let(::parse)
        store.transaction {
            if (parsed != null) {
                replaceRows(parsed)
                val back = assemble()
                check(back != null && canonical(back) == canonical(parsed)) { "the Care records did not read back equal" }
            }
            q.setMeta(META_CARE_TABLES, ACTIVE)
            q.setMeta(META_CARE_TABLES_AT, nowMillis.toString())
        }
        return parsed != null
    }

    fun clear() {
        cache = null
        store.transaction {
            for (slice in SLICES) store.driver.execute(null, "DELETE FROM ${slice.table}", 0)
            store.driver.execute(null, "DELETE FROM care_state", 0)
        }
    }

    /** Writes the rows that differ and returns the sealed rows and state as they now stand (opened), for [remember]; the caller keeps them only once the transaction has committed. */
    private fun replaceRows(document: JsonObject): Pair<Map<String, List<RecordRows.Row>>, Map<String, String>> {
        val codec = codec()
        val known = validCache()
        val opened = LinkedHashMap<String, List<RecordRows.Row>>()
        for (slice in SLICES) {
            val built = rowsOf(slice, document[slice.field] as? JsonArray)
            if (slice.table in SEALED_TABLES) {
                rows.diffRecords(slice.table, built.map { it.row }, codec, known?.records?.get(slice.table)?.associateBy { it.key })
                // As [RecordRows.records] would give them back: a sealed row keeps no date beside it.
                opened[slice.table] = built.map { RecordRows.Row(it.row.key, it.row.position, if (codec == null) it.row.day else null, it.row.json) }
            } else rows.diffRecords(slice.table, built.map { it.row })
            if (slice == ROUTINES) diffCompletions(built)
        }
        val state = document.filterKeys { key -> SLICES.none { it.field == key && document[key] is JsonArray } }
        val wantedState = state.mapValues { JSON.encodeToString(JsonElement.serializer(), it.value) }
        rows.diffState(STATE, wantedState, codec, known?.state)
        return opened to wantedState
    }

    private class Built(val row: RecordRows.Row, val completions: List<String>)

    private fun rowsOf(slice: Slice, array: JsonArray?): List<Built> {
        val seen = mutableSetOf<String>()
        return array.orEmpty().mapIndexed { index, element ->
            val obj = element as? JsonObject ?: error("a record of ${slice.field} is not an object")
            var key = (obj["id"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotEmpty() } ?: "#$index"
            if (!seen.add(key)) { key = "#$index"; seen.add(key) }
            val day = (obj[slice.dayField] as? JsonPrimitive)?.contentOrNull
            val completions = if (slice == ROUTINES) (obj["completions"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull } else emptyList()
            val body = if (slice == ROUTINES) JsonObject(obj.filterKeys { it != "completions" }) else obj
            Built(RecordRows.Row(key, index, day, JSON.encodeToString(JsonElement.serializer(), body)), completions)
        }
    }

    private fun diffCompletions(routines: List<Built>) {
        val have = mutableSetOf<Pair<String, String>>()
        store.driver.executeQuery(null, "SELECT routine_key, day FROM care_routine_completion", { c ->
            while (c.next().value) have += c.getString(0)!! to c.getString(1)!!
            QueryResult.Unit
        }, 0)
        val wanted = routines.flatMap { r -> r.completions.map { r.row.key to it } }.toSet()
        for ((key, day) in have - wanted) store.driver.execute(null, "DELETE FROM care_routine_completion WHERE routine_key = ? AND day = ?", 2) { bindString(0, key); bindString(1, day) }
        for ((key, day) in wanted - have) store.driver.execute(null, "INSERT INTO care_routine_completion(routine_key, day) VALUES (?, ?)", 2) { bindString(0, key); bindString(1, day) }
    }

    private fun assemble(fresh: Boolean = false): JsonObject? {
        val fields = mutableMapOf<String, JsonElement>()
        val have = if (fresh) null else validCache()
        val codec = codec()
        val state = have?.state ?: rows.state(STATE, codec)
        for ((key, json) in state) fields[key] = JSON.parseToJsonElement(json)
        val completions = mutableMapOf<String, MutableList<JsonElement>>()
        store.driver.executeQuery(null, "SELECT routine_key, day FROM care_routine_completion ORDER BY routine_key, day", { c ->
            while (c.next().value) completions.getOrPut(c.getString(0)!!) { mutableListOf() } += JsonPrimitive(c.getString(1)!!)
            QueryResult.Unit
        }, 0)
        val read = LinkedHashMap<String, List<RecordRows.Row>>()
        var any = fields.isNotEmpty()
        for (slice in SLICES) {
            val sealedSlice = slice.table in SEALED_TABLES
            val list = if (sealedSlice) (have?.records?.get(slice.table) ?: rows.records(slice.table, codec)).also { read[slice.table] = it } else rows.records(slice.table)
            val records = list.map { row ->
                val obj = JSON.parseToJsonElement(row.json) as JsonObject
                if (slice == ROUTINES) JsonObject(obj + ("completions" to JsonArray(completions[row.key].orEmpty()))) else obj
            }
            if (records.isNotEmpty()) { fields[slice.field] = JsonArray(records); any = true }
        }
        // Opened without error (a row that cannot be opened throws above), so the rows are known: keep them for the next save and read.
        if (have == null && !fresh && isSealed()) remember(read, state)
        return if (any) JsonObject(fields) else null
    }

    private class Slice(val field: String, val table: String, val dayField: String)

    companion object {
        const val META_CARE_TABLES = "care_store"
        const val META_CARE_TABLES_AT = "care_store_since"
        const val META_CARE_SEALED = "care_sealed"
        const val META_CARE_SEALED_AT = "care_sealed_since"
        /** Set once [scrub] has succeeded; a marker only, never a date or a path. */
        const val META_CARE_SCRUBBED = "care_scrubbed"
        const val SEALED = "sealed"
        const val SCRUBBED = "done"
        const val ACTIVE = "tables"

        private val JSON = Json { encodeDefaults = true }

        private val ROUTINES = Slice("routines", "care_routine", "createdOn")
        private val SLICES = listOf(
            ROUTINES,
            Slice("diary", "care_diary_card", "day"),
            Slice("breaks", "care_calm_break", "day"),
            Slice("practices", "care_skill_practice", "day"),
            Slice("journal", "care_journal_entry", "day"),
            Slice("visitors", "care_visitor", "arrivedDay"),
            Slice("dismissed", "care_dismissed_visitor", "arrivedDay"),
        )

        /** The two private record tables sealed with the Care key (REP-021). */
        private val SEALED_TABLES = listOf("care_diary_card", "care_journal_entry")
        private const val STATE = "care_state"

        private fun parse(text: String): JsonObject = JSON.parseToJsonElement(text) as? JsonObject ?: error("the Care document is not a JSON object")

        private fun canonical(document: JsonObject): JsonObject {
            val kept = document.filterNot { (key, value) -> SLICES.any { it.field == key } && (value as? JsonArray)?.isEmpty() == true }
            val routines = kept["routines"] as? JsonArray ?: return JsonObject(kept)
            val cleaned = routines.map { r ->
                val obj = r as? JsonObject ?: return@map r
                val done = obj["completions"] as? JsonArray ?: return@map obj
                if (done.isEmpty()) JsonObject(obj - "completions") else JsonObject(obj + ("completions" to JsonArray(done.sortedBy { (it as? JsonPrimitive)?.contentOrNull.orEmpty() })))
            }
            return JsonObject(kept + ("routines" to JsonArray(cleaned)))
        }
    }
}
