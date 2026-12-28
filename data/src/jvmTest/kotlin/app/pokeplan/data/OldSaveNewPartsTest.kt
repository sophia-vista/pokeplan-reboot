package app.pokeplan.data

import app.pokeplan.app.GameStore
import app.pokeplan.app.levelUpMany
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.Storage
import app.pokeplan.app.transfer
import app.pokeplan.app.world.worldBuildLookout
import app.pokeplan.app.world.worldRestart
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.LevelPlan
import app.pokeplan.world.Lookouts
import app.pokeplan.world.WorldLayer
import app.pokeplan.world.WorldRegions
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OldSaveNewPartsTest {
    private class Tables(private val live: LiveDocuments) : Storage {
        override fun load(): String? = live.read("save")
        override fun save(text: String) = live.write("save", text, 1)
        override fun keepAside(text: String) = live.keepAside("save", text, 1)
    }

    private val clock = object : Clock { override fun nowMillis() = 1_799_000_000_000L }

    private fun game(s: DataStore) = GameStore(Tables(s.live), clock, TimeZone.UTC, Random(7))

    private fun richOldSave(): String {
        val doc = Json.parseToJsonElement(javaClass.getResource("/fixtures/0.123.0/main-heavy-70-days.json")!!.readText()) as JsonObject
        val player = doc.getValue("player") as JsonObject
        val pokemon = player.getValue("pokemon") as JsonArray
        val more = listOf("a", "b", "c").map { JsonObject((pokemon.first() as JsonObject) + mapOf("id" to JsonPrimitive(it), "level" to JsonPrimitive(5), "inParty" to JsonPrimitive(false))) }
        val bag = JsonObject(mapOf("counts" to JsonObject(mapOf(Items.RARE_CANDY to JsonPrimitive(500)))))
        return JsonObject(doc + ("player" to JsonObject(player + mapOf("pokemon" to JsonArray(pokemon + more), "coins" to JsonPrimitive(30_000), "inventory" to bag)))).toString()
    }

    @Test
    fun anOldSaveTakesLevelsTransfersALookoutAndARestartTogetherAndKeepsThemAll() {
        val file = File.createTempFile("save", ".db").also { it.delete(); it.deleteOnExit() }
        val old = richOldSave()
        val before = JvmDatabase.open(file.path).let { s ->
            s.live.normalizer = GameStore::normalizeDocument
            s.live.activate(old, null, clock.nowMillis())
            s.live.movePlanToTables(clock.nowMillis())
            s.live.movePokemonToTables(clock.nowMillis())
            val store = game(s)
            assertEquals(WorldLayer.entries, WorldRegions.open(store.data.world), "an old save keeps every region")
            assertEquals(0, Lookouts.level(store.data.world, WorldLayer.KANTO))
            assertEquals(0, store.data.transfers.total)
            assertEquals(store.today, store.data.transfers.since)

            val (rises, alsoRises, leaves) = listOf("a", "b", "c")
            assertNotNull(store.levelUpMany(LevelPlan.of(store.data.player.pokemon, setOf(rises, alsoRises), 20)))
            assertTrue(store.transfer(leaves))
            assertTrue(store.worldBuildLookout(WorldLayer.KANTO))
            store.worldRestart()

            val held = store.data
            assertEquals(listOf(20, 20), listOf(rises, alsoRises).map { id -> held.player.pokemon.first { it.id == id }.level })
            assertNull(held.player.pokemon.firstOrNull { it.id == leaves })
            assertEquals(1, held.transfers.total)
            assertEquals(1, Lookouts.level(held.world, WorldLayer.KANTO), "a restart keeps the Lookouts")
            assertEquals(WorldRegions.starting, held.world.regions)
            s.close()
            held
        }
        JvmDatabase.open(file.path).let { s ->
            s.live.normalizer = GameStore::normalizeDocument
            val again = game(s).data
            assertEquals(before.player, again.player)
            assertEquals(before.transfers, again.transfers)
            assertEquals(before.world, again.world)
            assertEquals(before.rewardLog, again.rewardLog)
            s.close()
        }
    }
}
