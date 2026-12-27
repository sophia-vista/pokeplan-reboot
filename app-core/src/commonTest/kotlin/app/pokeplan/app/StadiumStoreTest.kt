package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.world.stadiumAct
import app.pokeplan.app.world.stadiumStart
import app.pokeplan.world.Stadium
import app.pokeplan.world.StadiumState
import app.pokeplan.world.StadiumTrainee
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.datetime.TimeZone

class StadiumStoreTest {
    @Test
    fun aSeasonIsSavedAtEveryStepAndPaysNothing() {
        val storage = MemoryStorage()
        fun open() = GameStore(storage, { 1_700_000_000_000L }, TimeZone.UTC, Random(5))
        val s = open().also { it.start("Red", 25) }
        val before = s.data.player
        s.stadiumStart(StadiumTrainee.SOBBLE, Stadium.unlocked(StadiumState()).take(Stadium.SUPPORTERS), emptyList())
        val rested = s.stadiumAct(Stadium::rest)
        assertNotNull(rested.career)
        assertEquals(rested, open().data.world.stadium)
        assertEquals(before, s.data.player)
    }
}
