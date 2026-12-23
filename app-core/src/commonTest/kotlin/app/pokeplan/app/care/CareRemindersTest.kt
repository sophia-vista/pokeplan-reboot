package app.pokeplan.app.care

import app.pokeplan.care.CareData
import app.pokeplan.care.CareSettings
import app.pokeplan.care.DiaryCard
import app.pokeplan.care.Routine
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import app.pokeplan.app.AppData
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.plan.startFocus

class CareRemindersTest {
    private val utc = TimeZone.UTC
    private val monday = LocalDate(2026, 10, 19)
    private fun at(day: LocalDate, h: Int, m: Int = 0) = LocalDateTime(day, LocalTime(h, m)).toInstant(utc).toEpochMilliseconds()
    private val now = at(monday, 9)

    private val water = Routine("w", "Drink water", time = LocalTime(10, 0), createdOn = monday)
    private val stretch = Routine("s", "Stretch", time = LocalTime(8, 0), createdOn = monday)
    private val walk = Routine("k", "Walk", time = LocalTime(18, 0), days = setOf(DayOfWeek.TUESDAY), createdOn = monday)
    private val anyTime = Routine("a", "Tidy up", createdOn = monday)
    private val app = AppData()

    @Test
    fun eachTimedRoutineRemindsAtItsTimeOnItsDays() {
        val care = CareData(routines = listOf(water, stretch, walk, anyTime))
        val r = CareReminders.upcoming(care, app, now, utc)
        assertEquals(listOf("w" to monday, "s" to monday.plusDays(1), "w" to monday.plusDays(1), "k" to monday.plusDays(1), "s" to monday.plusDays(2), "w" to monday.plusDays(2)),
            r.map { it.routineId to it.day })
        assertEquals(at(monday, 10), r.first().atMillis)
    }

    @Test
    fun editingARoutineMovesItsReminderAndDropsDaysItIsNoLongerFor() {
        val edited = water.copy(time = LocalTime(11, 30), days = setOf(DayOfWeek.TUESDAY))
        val care = CareData(routines = listOf(edited))
        val r = CareReminders.upcoming(care, app, now, utc)
        assertEquals(listOf(monday.plusDays(1)), r.map { it.day }.distinct().take(1), "today (a Monday) is no longer one of its days")
        assertEquals(at(monday.plusDays(1), 11, 30), r.first().atMillis, "and it goes off at the new time")
        assertFalse(CareReminders.stillWanted(care, app, "w", monday))
        assertTrue(CareReminders.stillWanted(care, app, "w", monday.plusDays(1)))
    }

    @Test
    fun aRoutineDoneTodayOrPutAwayStaysQuiet() {
        val care = CareData(routines = listOf(water.complete(monday), walk.copy(archived = true)))
        val r = CareReminders.upcoming(care, app, now, utc)
        assertTrue(r.none { it.day == monday })
        assertTrue(r.none { it.routineId == "k" })
        assertFalse(CareReminders.stillWanted(care, app, "w", monday))
        assertTrue(CareReminders.stillWanted(care, app, "w", monday.plusDays(1)))
    }

    @Test
    fun nothingWhenItsRemindersAreOff() {
        val care = CareData(routines = listOf(water))
        assertEquals(emptyList(), CareReminders.upcoming(care.copy(settings = CareSettings(reminders = false)), app, now, utc))
        assertFalse(CareReminders.stillWanted(care.copy(settings = CareSettings(reminders = false)), app, "w", monday))
    }

    @Test
    fun oneInAFocusSessionWaitsForItsEnd() {
        val clock = object : Clock { override fun nowMillis() = at(monday, 9, 50) }
        val game = GameStore(MemoryStorage(), clock, utc, Random(1)).also { it.start("Sophia", 25) }
        game.startFocus(25, deepFocus = false)
        val r = CareReminders.upcoming(CareData(routines = listOf(water)), game.data, clock.nowMillis(), utc)
        assertEquals(at(monday, 10, 15), r.first().atMillis)
    }

    @Test
    fun theCheckInComesDailyUntilTheDayIsLoggedAndHasItsOwnSwitch() {
        val care = CareData(settings = CareSettings(reminders = false, checkInAt = LocalTime(20, 0)))
        val r = CareReminders.upcoming(care, app, now, utc)
        assertEquals(listOf(at(monday, 20), at(monday.plusDays(1), 20), at(monday.plusDays(2), 20)), r.map { it.atMillis })
        assertTrue(r.all { it.routineId == CareReminders.CHECK_IN && it.title == "Check in" })

        val logged = care.copy(diary = listOf(DiaryCard("d", monday, now, mood = 3)))
        assertEquals(2, CareReminders.upcoming(logged, app, now, utc).size)
        assertFalse(CareReminders.stillWanted(logged, app, CareReminders.CHECK_IN, monday))
        assertTrue(CareReminders.stillWanted(logged, app, CareReminders.CHECK_IN, monday.plusDays(1)))
        assertEquals(emptyList(), CareReminders.upcoming(CareData(), app, now, utc), "off until the player sets a time")
    }

    private fun LocalDate.plusDays(n: Int) = LocalDate.fromEpochDays(toEpochDays() + n)

    @Test
    fun yesterdaysLateRoutineHeldByQuietHoursIsStillDueThisMorning() {
        val late = Routine("l", "Wind down", time = LocalTime(23, 30), createdOn = monday)
        val morning = at(monday.plusDays(1), 1)
        val first = CareReminders.upcoming(CareData(routines = listOf(late)), app, morning, utc).first()
        assertEquals(monday, first.day)
        assertTrue(first.atMillis > morning && first.atMillis < at(monday.plusDays(1), 12))
    }
}
