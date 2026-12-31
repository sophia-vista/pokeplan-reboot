package app.pokeplan.data

import app.cash.sqldelight.db.QueryResult
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

internal fun jsonObject(text: String) = Json.parseToJsonElement(text) as JsonObject

internal fun countRows(s: DataStore, table: String): Long =
    s.driver.executeQuery(null, "SELECT count(*) FROM $table", { c -> QueryResult.Value(if (c.next().value) c.getLong(0) else null) }, 0).value ?: 0L

internal fun logWrites(s: DataStore, tables: List<String>) {
    s.driver.execute(null, "CREATE TABLE write_log(t TEXT NOT NULL)", 0)
    for (t in tables) {
        s.driver.execute(null, "CREATE TRIGGER log_ins_$t AFTER INSERT ON $t BEGIN INSERT INTO write_log VALUES ('$t'); END", 0)
        s.driver.execute(null, "CREATE TRIGGER log_del_$t AFTER DELETE ON $t BEGIN INSERT INTO write_log VALUES ('$t'); END", 0)
    }
}

internal fun loggedWrites(s: DataStore) = countRows(s, "write_log")
