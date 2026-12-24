package app.pokeplan.app.base

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.base.BaseRules
import app.pokeplan.base.ChoreState
import app.pokeplan.base.Recurrence
import app.pokeplan.base.RepeatKind
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BaseFromDoneTest {

    private val utc = TimeZone.UTC
    private val clock = FakeClock(LocalDateTime(2026, 11, 7, 18, 0).toInstant(utc).toEpochMilliseconds())
    private val game = GameStore(MemoryStorage(), clock, utc, Random(7)).also { it.start("Sophia", 25) }
    private val home = BaseStore(MemoryStorage(), clock, game, utc, rng = Random(3))
    private val weekly = Recurrence(RepeatKind.WEEKLY)

    private fun days(count: Int) {
        clock.millis += count * 86_400_000L
    }

    private fun view() = BaseRules.view(home.data, home.data.chores.single(), home.today, kotlinx.datetime.DayOfWeek.MONDAY)

    @Test
    fun theNextDayCountsFromTheDayItWasDone() {
        val chore = home.addChore("Wash the towels", weekly, LocalDate(2026, 11, 7), fromDone = true).record!!
        days(3)
        assertEquals(ChoreState.OVERDUE, view().state)
        assertNotNull(home.complete(chore.id).record)
        assertEquals(LocalDate(2026, 11, 17), view().dueDay)
        assertNull(home.complete(chore.id).record)
        days(30)
        assertEquals(LocalDate(2026, 11, 17), view().dueDay)
    }

    @Test
    fun doneBeforeItIsDueMovesTheDateAndFindsNothing() {
        val chore = home.addChore("Wash the towels", weekly, LocalDate(2026, 11, 7), fromDone = true).record!!
        assertTrue(home.complete(chore.id).record!!.paid)
        days(1)
        assertFalse(home.complete(chore.id).record!!.paid)
        assertEquals(LocalDate(2026, 11, 15), view().dueDay)
        days(7)
        assertTrue(home.complete(chore.id).record!!.paid)
    }

    @Test
    fun aSkipCountsFromTheDaySkippedAndChosenWeekdaysStayOnTheCalendar() {
        val chore = home.addChore("Mop", weekly, LocalDate(2026, 11, 7), fromDone = true).record!!
        days(2)
        assertTrue(home.skip(chore.id))
        assertEquals(LocalDate(2026, 11, 16), view().dueDay)
        assertFalse(chore.copy(recurrence = Recurrence(RepeatKind.WEEKLY, weekdays = listOf(1))).countsFromDone)
    }

    @Test
    fun anAreaSaysWhenItWasLastDoneAndTheWeeksAreCounted() {
        val kitchen = home.data.areas.first().id
        val chore = home.addChore("Wipe", weekly, LocalDate(2026, 11, 7), areaId = kitchen).record!!
        assertNull(BaseRules.lastDoneIn(home.data, kitchen))
        home.complete(chore.id)
        assertEquals(LocalDate(2026, 11, 7), BaseRules.lastDoneIn(home.data, kitchen))
        val weeks = BaseRules.doneByWeek(home.data, home.today, kotlinx.datetime.DayOfWeek.MONDAY)
        assertEquals(6, weeks.size)
        assertEquals(1, weeks.last().second)
    }
}
