package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.world.villageSave
import app.pokeplan.app.world.villageStart
import app.pokeplan.world.Village
import app.pokeplan.world.VillageDefender
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.datetime.TimeZone

class VillageStoreTest {
    private var now = 1_700_000_000_000L
    private val storage = MemoryStorage()
    private fun store() = GameStore(storage, { now }, TimeZone.UTC, Random(5))

    @Test
    fun aDefenceSurvivesLeavingAndPaysNothingOut() {
        val s = store().also { it.start("Red", 25) }
        val before = s.data.player
        val run = assertNotNull(s.villageStart().run)
        val placed = Village.place(run, VillageDefender.STARLY, 0)
        s.villageSave(placed)
        assertEquals(placed, store().data.world.village.run)
        assertEquals(before.coins, s.data.player.coins)
        assertEquals(before.inventory, s.data.player.inventory)
    }

    @Test
    fun anOlderDefenceCannotReplaceANewerOne() {
        val s = store().also { it.start("Red", 25) }
        val old = assertNotNull(s.villageStart().run)
        now += 1_000
        val fresh = assertNotNull(s.villageStart().run)
        s.villageSave(Village.place(old, VillageDefender.STARLY, 0))
        assertEquals(fresh, s.data.world.village.run)
    }
}
