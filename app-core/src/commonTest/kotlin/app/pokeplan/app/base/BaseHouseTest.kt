package app.pokeplan.app.base

import app.pokeplan.app.testing.FakeClock
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.base.RepeatKind
import app.pokeplan.base.Recurrence
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import app.pokeplan.app.chooseHouse
import app.pokeplan.app.grantHouse
import app.pokeplan.app.housePoints

class BaseHouseTest {
    private val utc = TimeZone.UTC
    private val clock = FakeClock(LocalDateTime(2026, 11, 7, 18, 0).toInstant(utc).toEpochMilliseconds())
    private val game = GameStore(MemoryStorage(), clock, utc, Random(7)).also { it.start("Sophia", 25) }
    private val storage = MemoryStorage()
    private val home = BaseStore(storage, clock, game, utc, rng = Random(3))

    private fun doChore(title: String) {
        val c = assertNotNull(home.addChore(title, Recurrence(RepeatKind.DAILY)).record)
        home.complete(c.id)
    }

    @Test
    fun aFinishedChoreAddsOnePointToTheHouse() {
        doChore("Sweep")
        doChore("Dishes")
        assertEquals(2, game.housePoints())
    }

    @Test
    fun choresDoneBeforeTheHouseAreCountedOnce() {
        doChore("Sweep")
        game.grantHouse(0, emptyList(), null)
        val fresh = GameStore(MemoryStorage(), clock, utc, Random(7)).also { it.start("Sophia", 25) }
        BaseStore(storage, clock, fresh, utc, rng = Random(3))
        assertEquals(1, fresh.housePoints())
        doChore("Dishes")
        BaseStore(storage, clock, fresh, utc, rng = Random(3))
        assertEquals(1, fresh.housePoints())
    }

    @Test
    fun aChosenHouseStandsAndIsKept() {
        assertTrue(game.chooseHouse("eevee"))
        assertEquals("eevee", game.data.house)
        game.grantHouse(40, listOf("eevee"), "eevee")
        assertFalse(game.chooseHouse("mudkip"))
        assertEquals(listOf("eevee"), game.data.houses)
    }
}
