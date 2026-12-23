package app.pokeplan.app

import kotlinx.datetime.plus
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.plan.MonthlyRule
import app.pokeplan.plan.Rank
import app.pokeplan.plan.Recurrence
import app.pokeplan.plan.ReminderOffset
import app.pokeplan.plan.Repeat
import app.pokeplan.plan.toEpochMillis
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import app.pokeplan.app.plan.addTask
import app.pokeplan.app.plan.completeTask
import app.pokeplan.app.plan.deleteTask
import app.pokeplan.app.plan.makeRepeating
import app.pokeplan.app.plan.refresh
import app.pokeplan.app.plan.setReminders
import app.pokeplan.app.plan.upcomingReminders

class RecurringReminderTest {

    private val utc = TimeZone.UTC
    private val start = LocalDateTime(2026, 10, 19, 9, 0).toInstant(utc).toEpochMilliseconds()

    private fun started(): Pair<GameStore, FakeClock> {
        val clock = FakeClock(start)
        return GameStore(MemoryStorage(), clock, utc, Random(7)).also { it.start("Sophia", 25) } to clock
    }

    @Test
    fun completingARepeatingTaskLeavesTheNextOneWithItsReminder() {
        val (s, _) = started()
        val task = s.addTask("Pay rent", Rank.C, due = LocalDateTime(2026, 10, 19, 17, 0))
        s.setReminders(task.id, listOf(ReminderOffset.AtTime))
        assertTrue(s.makeRepeating(task.id, Repeat.Daily()))
        s.completeTask(task.id)
        val tomorrow = LocalDateTime(2026, 10, 20, 17, 0).toEpochMillis(utc)
        val next = s.data.tasks.first { it.seriesId != null && it.planned == s.today.let { d -> kotlinx.datetime.LocalDate(2026, 10, 20) } }
        assertEquals(listOf(ReminderOffset.AtTime), next.reminders)
        assertTrue(tomorrow in s.upcomingReminders().map { it.atMillis }, "tomorrow's instance reminds at its own time")
    }

    @Test
    fun aMonthlyBillGetsItsReminderOnceRefreshHasRunWithinTheHorizon() {
        val (s, clock) = started()
        val task = s.addTask("Pay rent", Rank.C, due = LocalDateTime(2026, 10, 19, 17, 0))
        s.setReminders(task.id, listOf(ReminderOffset.AtTime))
        assertTrue(s.makeRepeating(task.id, Repeat.Monthly(1, MonthlyRule.DayOfMonth(19))))
        val november = LocalDateTime(2026, 11, 19, 17, 0).toEpochMillis(utc)
        assertTrue(november !in s.upcomingReminders().map { it.atMillis }, "19 November is beyond the 14 day horizon on 19 October")
        clock.advanceDays(20)
        s.refresh()
        assertTrue(november in s.upcomingReminders().map { it.atMillis }, "after refresh() the instance and its reminder exist")
    }

    @Test
    fun countingFromTheDayFinishedKeepsOneCopyAndSetsTheNextFromThatDay() {
        val (store, clock) = started()
        val task = store.addTask("Water the plants", Rank.C, planned = store.today)
        store.makeRepeating(task.id, Repeat.Daily(3), app.pokeplan.plan.RepeatMode.AFTER_COMPLETION)
        fun open() = store.data.tasks.filter { it.title == "Water the plants" && it.isOpen }
        store.tick()
        assertEquals(listOf(task.id), open().map { it.id })
        clock.advanceDays(2)
        store.completeTask(task.id)
        clock.advanceMinutes(1)
        store.tick()
        assertEquals(listOf(store.today.plus(3, kotlinx.datetime.DateTimeUnit.DAY)), open().map { it.planned })
        val waiting = open().single()
        store.deleteTask(waiting.id)
        store.tick()
        assertEquals(listOf(waiting.planned!!.plus(3, kotlinx.datetime.DateTimeUnit.DAY)), open().map { it.planned })
    }
}

