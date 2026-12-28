package app.pokeplan.app.plan

import app.pokeplan.app.AppData
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.plan.FocusRecord
import app.pokeplan.plan.Rank
import app.pokeplan.plan.Task
import app.pokeplan.plan.TaskState
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals

class LookBackTest {
    private val monday = LocalDate(2026, 10, 19)

    private fun at(day: Int, hour: Int = 12) = LocalDateTime(monday.plus(DatePeriod(days = day)), LocalTime(hour, 0)).toInstant(TimeZone.UTC).toEpochMilliseconds()

    private fun store(change: (AppData) -> AppData = { it }): GameStore {
        val made = GameStore(MemoryStorage(), FakeClock(at(2))).also { it.start("Red", 25) }
        return GameStore(MemoryStorage(GameStore.json.encodeToString(AppData.serializer(), change(made.data))), FakeClock(at(2)), TimeZone.UTC)
    }

    private fun done(id: String, day: Int) = Task(id = id, title = id, rank = Rank.E, state = TaskState.DONE, completedAtMillis = at(day), createdAtMillis = 0)

    @Test
    fun aWeekHoldsItsOwnTasksFocusEventsAndPokemon() {
        val s = store { it.copy(tasks = listOf(done("late", 1), done("early", 0), done("before", -1)), focusHistory = listOf(FocusRecord(at(0), 25, true), FocusRecord(at(0), 40, false), FocusRecord(at(-3), 50, true))) }
        s.addEvent("Lunch", monday, LocalTime(12, 0))
        s.addEvent("Dentist", monday.plus(DatePeriod(days = 5)), LocalTime(9, 0))
        s.addEvent("Market", monday.plus(DatePeriod(days = -2)), LocalTime(9, 0))

        val now = s.lookBackWeek(0)
        assertEquals(monday, now.plan.days.first())
        assertEquals(listOf("early", "late"), now.plan.finished.map { it.second.title })
        assertEquals(listOf(1, 1, 0, 0, 0, 0, 0), now.plan.perDay)
        assertEquals(25, now.plan.focusMinutes)
        assertEquals(1, now.events, "an event still to come is not looked back on")
        assertEquals(s.data.player.pokemon.size, now.joined.size)

        val last = s.lookBackWeek(1)
        assertEquals(listOf("before"), last.plan.finished.map { it.second.title })
        assertEquals(50, last.plan.focusMinutes)
        assertEquals(1, last.events)
        assertEquals(emptyList(), last.joined)
    }

    @Test
    fun theStepperGoesBackToTheFirstWeekWithARecord() {
        assertEquals(0, store().weeksToLookBack())
        assertEquals(3, store { it.copy(tasks = listOf(done("old", -15))) }.weeksToLookBack())
        assertEquals(1, store { it.copy(focusHistory = listOf(FocusRecord(at(-1), 25, true))) }.weeksToLookBack())
    }
}
