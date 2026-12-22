package app.pokeplan.ui.launcher

import app.pokeplan.plan.CalendarEvent
import app.pokeplan.plan.EventRepeat
import app.pokeplan.plan.PlanEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CalendarDotTest {
    private val day = LocalDate(2026, 12, 7)
    private fun event(allDay: Boolean, repeat: EventRepeat?) = PlanEvent("e", "Event", day, LocalTime(9, 0), allDay = allDay, repeat = repeat)
    private fun dot(e: PlanEvent) = hasDot(day, listOf(e), emptyList(), emptyList())
    private fun device(allDay: Boolean, often: Boolean) =
        CalendarEvent("p", 1, "Phone", LocalDateTime(day, LocalTime(0, 0)), LocalDateTime(LocalDate(2026, 12, 8), LocalTime(0, 0)), allDay = allDay, dailyOrWeekly = often)

    @Test
    fun anAllDayEntryEveryDayOrWeekGivesNoDot() {
        listOf(EventRepeat.DAILY, EventRepeat.WEEKDAYS, EventRepeat.WEEKLY, EventRepeat.FORTNIGHTLY).forEach { assertFalse(dot(event(true, it)), it.name) }
        assertFalse(hasDot(day, emptyList(), listOf(device(allDay = true, often = true)), emptyList()))
    }

    @Test
    fun timedOnceMonthlyAndYearlyEntriesGiveADot() {
        assertTrue(dot(event(false, EventRepeat.DAILY)))
        listOf(null, EventRepeat.MONTHLY, EventRepeat.YEARLY).forEach { assertTrue(dot(event(true, it))) }
        assertTrue(hasDot(day, emptyList(), listOf(device(allDay = true, often = false)), emptyList()))
    }
}
