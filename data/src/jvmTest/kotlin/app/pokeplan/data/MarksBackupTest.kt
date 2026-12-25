package app.pokeplan.data

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import java.io.File
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MarksBackupTest {
    private val clock = object : Clock { override fun nowMillis() = 1_800_000_000_000L }

    private fun game(storage: MemoryStorage) = GameStore(storage, clock, TimeZone.UTC, Random(3))

    private fun withHistoryAndMarks(): String {
        val storage = MemoryStorage()
        game(storage).start("Tester", 4)
        val doc = Json.parseToJsonElement(storage.text!!) as JsonObject
        val player = doc["player"] as JsonObject
        val caught = JsonArray((1..100).map { JsonPrimitive(it) })
        val pokemon = (player["pokemon"] as JsonArray).map { p ->
            JsonObject((p as JsonObject) + ("evolutions" to Json.parseToJsonElement("""[{"fromSpeciesId":4,"toSpeciesId":5,"atMillis":9}]""")))
        }
        storage.text = JsonObject(doc + ("player" to JsonObject(player + ("caught" to caught) + ("pokemon" to JsonArray(pokemon))))).toString()
        game(storage).tick()
        return storage.text!!
    }

    @Test
    fun historyAndPaidMarksSurviveABackupAndARestoreAndNeverPayAgain() {
        val saved = withHistoryAndMarks()
        val tables = JvmDatabase.open()
        tables.live.normalizer = GameStore::normalizeDocument
        tables.live.activate(saved, null, 1)
        tables.live.movePlanToTables(2)
        tables.live.movePokemonToTables(3)
        val dir = File.createTempFile("marks", "").also { it.delete(); it.mkdirs(); it.deleteOnExit() }
        val backups = LiveBackup(dir, keep = 3, everyMillis = 1)
        backups.take(tables.live, 1000)
        tables.live.write("save", """{"player":{"coins":1}}""", 4)
        assertTrue(backups.restore(tables.live, 1000, 2000))

        val restored = game(MemoryStorage(tables.live.read("save")))
        val before = game(MemoryStorage(saved))
        assertEquals(listOf("species-100"), restored.data.marksPaid)
        assertEquals(before.data.player.pokemon, restored.data.player.pokemon)
        assertEquals(5, restored.data.player.pokemon.single().evolutions.single().toSpeciesId)
        assertTrue(restored.data.player.pokemon.single().originalNature != null)
        restored.tick()
        assertEquals(before.data.player.inventory, restored.data.player.inventory)
    }
}
