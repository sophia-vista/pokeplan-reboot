package app.pokeplan.app

import app.pokeplan.app.gear.gearRemove
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.world.WorldAlerts
import app.pokeplan.core.pokemon.GearTool
import app.pokeplan.world.Find
import app.pokeplan.world.WorldData
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WorldNewsTest {
    private val clock = object : Clock { override fun nowMillis() = 1_700_000_000_000L }

    @Test
    fun severalFindsBecomeOneAlertAndNothingNewStaysQuiet() {
        val one = WorldData(finds = listOf(Find(25, "tiny-woods", 1, 1)))
        val two = WorldData(finds = one.finds + Find(16, "tiny-woods", 2, 2))
        assertEquals("A Find is waiting.", WorldAlerts.news(WorldData(), one))
        assertEquals("2 Finds are waiting.", WorldAlerts.news(one, two))
        assertNull(WorldAlerts.news(two, two))
        assertNull(WorldAlerts.news(two, one))
        assertEquals("A Guardian has a story for you.", WorldAlerts.news(WorldData(), WorldData(guardianDone = true)))
    }

    @Test
    fun aRemovedToolIsSavedAndComesBack() {
        val storage = MemoryStorage()
        val store = GameStore(storage, clock, TimeZone.UTC, Random(1)).also { it.start("Sophia", 25) }
        store.gearRemove(GearTool.SOUND, true)
        assertEquals(listOf("SOUND"), GameStore(MemoryStorage(storage.text), clock, TimeZone.UTC, Random(1)).data.gear.removed)
        store.gearRemove(GearTool.SOUND, false)
        assertEquals(emptyList(), store.data.gear.removed)
    }
}
