package app.pokeplan.data

import app.cash.sqldelight.db.QueryResult
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal class RecordRows(private val store: DataStore, private val chunk: Int = CHUNK) {
    class Row(val key: String, val position: Int, val day: String?, val json: String)

    class Codec(val seal: (String) -> String, val open: (String) -> String)

    fun records(table: String, codec: Codec? = null): List<Row> {
        val rows = mutableListOf<Row>()
        store.driver.executeQuery(null, "SELECT key, position, day, CASE WHEN length(json) <= $chunk THEN json END FROM $table ORDER BY position, key", { c ->
            while (c.next().value) rows += Row(c.getString(0)!!, c.getLong(1)!!.toInt(), c.getString(2), c.getString(3) ?: bigText(table, c.getString(0)!!))
            QueryResult.Unit
        }, 0)
        return if (codec == null) rows else rows.map { Row(it.key, it.position, it.day, codec.open(it.json)) }
    }

    fun diffRecords(table: String, wanted: List<Row>, codec: Codec? = null, known: Map<String, Row>? = null) {
        val have = known ?: records(table, codec).associateBy { it.key }
        val keys = wanted.map { it.key }.toSet()
        for (gone in have.keys - keys) store.driver.execute(null, "DELETE FROM $table WHERE key = ?", 1) { bindString(0, gone) }
        for (row in wanted) {
            val old = have[row.key]
            if (old != null && old.position == row.position && old.day == (if (codec == null) row.day else null) && old.json == row.json) continue
            val stored = codec?.seal?.invoke(row.json) ?: row.json
            store.driver.execute(null, "INSERT OR REPLACE INTO $table(key, position, day, json) VALUES (?, ?, ?, ?)", 4) {
                bindString(0, row.key); bindLong(1, row.position.toLong()); bindString(2, if (codec == null) row.day else null); bindString(3, stored)
            }
        }
    }

    fun state(table: String, codec: Codec? = null): Map<String, String> {
        val have = mutableMapOf<String, String>()
        store.driver.executeQuery(null, "SELECT key, CASE WHEN length(json) <= $chunk THEN json END FROM $table", { c ->
            while (c.next().value) have[c.getString(0)!!] = c.getString(1) ?: bigText(table, c.getString(0)!!)
            QueryResult.Unit
        }, 0)
        return if (codec == null) have else have.mapValues { codec.open(it.value) }
    }

    fun diffState(table: String, wanted: Map<String, String>, codec: Codec? = null, known: Map<String, String>? = null) {
        val have = known ?: state(table, codec)
        for (gone in have.keys - wanted.keys) store.driver.execute(null, "DELETE FROM $table WHERE key = ?", 1) { bindString(0, gone) }
        for ((key, json) in wanted) if (have[key] != json) store.driver.execute(null, "INSERT OR REPLACE INTO $table(key, json) VALUES (?, ?)", 2) { bindString(0, key); bindString(1, codec?.seal?.invoke(json) ?: json) }
    }

    fun isEmpty(tables: List<String>): Boolean = tables.all { t ->
        store.driver.executeQuery(null, "SELECT COUNT(*) FROM $t", { c -> QueryResult.Value(if (c.next().value) c.getLong(0) else null) }, 0).value == 0L
    }

    fun asSealedText(tables: List<String>, stateTable: String): String {
        val raw = tables.associateWith { t ->
            JsonArray(records(t).map { r -> JsonObject(mapOf("key" to JsonPrimitive(r.key), "position" to JsonPrimitive(r.position), "json" to JsonPrimitive(r.json))) })
        } + (stateTable to JsonObject(state(stateTable).mapValues { JsonPrimitive(it.value) }))
        return JsonObject(raw).toString()
    }

    private fun bigText(table: String, key: String): String {
        val text = StringBuilder()
        var from = 1
        while (true) {
            var piece = ""
            store.driver.executeQuery(null, "SELECT substr(json, ?, ?) FROM $table WHERE key = ?", { c ->
                if (c.next().value) piece = c.getString(0).orEmpty()
                QueryResult.Unit
            }, 3) { bindLong(0, from.toLong()); bindLong(1, chunk.toLong()); bindString(2, key) }
            if (piece.isEmpty()) return text.toString()
            text.append(piece)
            from += chunk
        }
    }

    companion object {
        const val CHUNK = 250_000
    }
}
