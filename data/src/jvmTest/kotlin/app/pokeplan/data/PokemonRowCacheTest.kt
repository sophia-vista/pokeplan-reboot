package app.pokeplan.data

import app.cash.sqldelight.Query
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.JdbcDriver
import app.pokeplan.app.GameStore
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.util.Properties
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PokemonRowCacheTest {
    private val tables = listOf("owned_pokemon", "pokemon_place", "bag_stack", "currency_balance", "reward_event", "reward_ledger_entry", "dex_history", "player_progress", "pokemon_state", "live_document")

    private class OneConnection(private val connection: Connection) : JdbcDriver() {
        override fun getConnection() = connection
        override fun closeConnection(connection: Connection) = Unit
        override fun addListener(vararg queryKeys: String, listener: Query.Listener) = Unit
        override fun removeListener(vararg queryKeys: String, listener: Query.Listener) = Unit
        override fun notifyListeners(vararg queryKeys: String) = Unit
        override fun close() = connection.close()
    }

    private fun open(path: String? = null): DataStore {
        val s = if (path == null) JvmDatabase.open() else DataStore.open(OneConnection(DriverManager.getConnection("jdbc:sqlite:$path", Properties().apply { setProperty("foreign_keys", "true") })))
        s.live.normalizer = GameStore::normalizeDocument
        if (!s.pokemonTables.isActive()) {
            s.live.activate(javaClass.getResource("/fixtures/0.123.0/main-heavy-70-days.json")!!.readText(), null, 5)
            s.live.movePlanToTables(6)
            s.live.movePokemonToTables(7)
        }
        return s
    }

    private fun text(s: DataStore, sql: String): String? =
        s.driver.executeQuery(null, sql, { c -> QueryResult.Value(if (c.next().value) c.getString(0) else null) }, 0).value

    private fun dump(s: DataStore): Map<String, List<String>> = tables.associateWith { table ->
        val columns = mutableListOf<String>()
        s.driver.executeQuery(null, "SELECT name FROM pragma_table_info('$table')", { c -> while (c.next().value) columns += c.getString(0)!!; QueryResult.Unit }, 0)
        val rows = mutableListOf<String>()
        s.driver.executeQuery(null, "SELECT ${columns.joinToString(" || '|' || ") { "quote($it)" }} FROM $table ORDER BY 1", { c -> while (c.next().value) rows += c.getString(0)!!; QueryResult.Unit }, 0)
        rows
    }

    private fun save(s: DataStore) = Json.parseToJsonElement(s.live.read("save")!!) as JsonObject
    private fun player(doc: JsonObject) = doc["player"] as JsonObject
    private fun mons(doc: JsonObject) = (player(doc)["pokemon"] as JsonArray).map { it as JsonObject }
    private fun id(mon: JsonObject) = (mon["id"] as JsonPrimitive).content
    private fun JsonObject.with(vararg pairs: Pair<String, JsonElement>) = JsonObject(this + pairs)
    private fun withMons(doc: JsonObject, mons: List<JsonObject>) = doc.with("player" to player(doc).with("pokemon" to JsonArray(mons)))
    private fun levels(doc: JsonObject, level: Int) = withMons(doc, mons(doc).map { it.with("level" to JsonPrimitive(level)) })

    private fun edit(doc: JsonObject, random: Random, step: Int): JsonObject {
        val list = mons(doc)
        val at = random.nextInt(list.size)
        val others = withMons(doc, emptyList()).with("favorites" to JsonArray(emptyList()), "origins" to JsonObject(emptyMap())).toString()
        val free = list.indices.filter { i -> (list[i]["inParty"] as JsonPrimitive).content == "false" && "\"${id(list[i])}\"" !in others }
        return when (random.nextInt(8)) {
            0 -> doc.with("trainerName" to JsonPrimitive("T$step"))
            1 -> withMons(doc, list.mapIndexed { i, m -> if (i == at) m.with("level" to JsonPrimitive(random.nextInt(1, 100))) else m })
            2 -> withMons(doc, list + list[at].with("id" to JsonPrimitive("new$step"), "inParty" to JsonPrimitive(false)))
            3 -> withMons(doc, listOf(list[at].with("id" to JsonPrimitive("front$step"), "inParty" to JsonPrimitive(false))) + list)
            4 -> if (free.size > 1) free.random(random).let { gone -> withMons(doc, list.filterIndexed { i, _ -> i != gone }) } else doc
            5 -> withMons(doc, list.shuffled(random))
            6 -> doc.with("favorites" to JsonArray(list.filter { random.nextBoolean() }.map { JsonPrimitive(id(it)) }))
            else -> doc.with("player" to player(doc).with("coins" to JsonPrimitive((player(doc)["coins"] as JsonPrimitive).int + random.nextInt(1, 20))))
        }
    }

    @Test
    fun aLongRunOfSavesLeavesTheSameTablesAsReadingEveryRowEachTime() {
        for (seed in 1..2) {
            val remembered = open()
            val reading = open()
            val random = Random(seed)
            var doc = save(remembered)
            repeat(60) { step ->
                val next = edit(doc, random, step)
                if (random.nextInt(6) == 0) {
                    for (s in listOf(remembered, reading)) assertFailsWith<IllegalStateException> { s.transaction { s.live.write("save", next.toString(), 100L + step); error("rolled back") } }
                } else {
                    doc = next
                    remembered.live.write("save", doc.toString(), 100L + step)
                    reading.pokemonTables.changed()
                    reading.live.write("save", doc.toString(), 100L + step)
                }
                assertEquals(dump(reading), dump(remembered), "seed $seed step $step")
                assertEquals(reading.live.read("save"), remembered.live.read("save"))
            }
            assertEquals(emptyList(), remembered.economy.reconcile())
            assertEquals(emptyList(), remembered.integrityIssues())
        }
    }

    @Test
    fun anOrdinarySaveDoesUseTheRememberedRows() {
        val s = open()
        val doc = levels(save(s), 10)
        s.live.write("save", doc.toString(), 8)
        s.driver.execute(null, "UPDATE owned_pokemon SET level = 77", 0)
        s.live.write("save", doc.toString(), 9)
        assertEquals("77", text(s, "SELECT max(level) FROM owned_pokemon"), "the rows were not read again")
        s.pokemonTables.changed()
        s.live.write("save", doc.toString(), 10)
        assertEquals("10", text(s, "SELECT max(level) FROM owned_pokemon"))
    }

    @Test
    fun aRolledBackSaveIsNeverRemembered() {
        val s = open()
        val ten = levels(save(s), 10)
        val twenty = levels(ten, 20)
        s.live.write("save", ten.toString(), 8)
        assertFailsWith<IllegalStateException> { s.transaction { s.live.write("save", twenty.toString(), 9); error("rolled back") } }
        s.live.write("save", twenty.toString(), 10)
        assertEquals("20", text(s, "SELECT min(level) FROM owned_pokemon"))
    }

    @Test
    fun aRestoreAndADirectReleaseAreNoticed() {
        val s = open()
        val ten = levels(save(s), 10)
        s.live.write("save", ten.toString(), 8)
        val backup = s.live.snapshot()
        s.live.write("save", levels(ten, 20).toString(), 9)
        s.live.replaceAll(backup, 10)
        assertEquals("10", text(s, "SELECT max(level) FROM owned_pokemon"))
        s.pokemon.release(id(mons(ten).last()))
        s.live.write("save", ten.toString(), 11)
        assertEquals(mons(ten).size.toLong(), s.pokemon.count())
    }

    @Test
    fun aChangeFromAnotherConnectionAndAReopenedFileAreNoticed() {
        val file = File.createTempFile("row-cache", ".db").also { it.delete() }
        try {
            val s = open(file.path)
            val ten = levels(save(s), 10)
            s.live.write("save", ten.toString(), 8)
            DriverManager.getConnection("jdbc:sqlite:${file.path}").use { it.createStatement().execute("UPDATE owned_pokemon SET level = 55") }
            s.live.write("save", ten.toString(), 9)
            assertEquals("10", text(s, "SELECT max(level) FROM owned_pokemon"))
            s.close()
            val again = open(file.path)
            again.live.write("save", levels(ten, 30).toString(), 10)
            assertEquals("30", text(again, "SELECT min(level) FROM owned_pokemon"))
            again.close()
        } finally { file.delete() }
    }
}
