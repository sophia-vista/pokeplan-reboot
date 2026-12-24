package app.pokeplan.app.base

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.base.Recurrence
import app.pokeplan.base.RepeatKind
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BaseDueTest {

    private val utc = TimeZone.UTC
    private val clock = FakeClock(LocalDateTime(2026, 11, 7, 18, 0).toInstant(utc).toEpochMilliseconds())
    private val game = GameStore(MemoryStorage(), clock, utc, Random(7)).also { it.start("Sophia", 25) }
    private val home = BaseStore(MemoryStorage(), clock, game, utc, rng = Random(3))

    @Test
    fun dueChoresAndUpkeepAreListedAndASecondTickDoesNothing() {
        val monthly = Recurrence(RepeatKind.MONTHLY)
        home.addChore("Wash the dishes", Recurrence(RepeatKind.DAILY), home.today)
        home.addChore("Scrub the shower", monthly, home.today.plus(3, DateTimeUnit.DAY))
        home.addSchedule("Clean the filter", home.today, monthly)
        val due = dueWork(home.data, home.today, home.weekStart)
        assertEquals(listOf("Wash the dishes", "Clean the filter"), due.map { it.title })
        due.forEach {
            assertTrue(home.finishDue(it.key))
            assertFalse(home.finishDue(it.key))
        }
        assertEquals(1, home.data.entries.size)
        assertEquals(1, home.data.maintenance.size)
    }
}
