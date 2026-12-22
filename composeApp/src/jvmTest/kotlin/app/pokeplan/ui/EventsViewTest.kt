package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.plan.CalendarEvent
import app.pokeplan.plan.PlanEvent
import app.pokeplan.plan.Task
import app.pokeplan.ui.plan.EventsView
import app.pokeplan.ui.plan.agendaEntries
import app.pokeplan.ui.screens.PlanSection
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Events tabs and the List view (PLAN "Events: the calendar", REP-183). */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class EventsViewTest {
    private val today = LocalDate(2026, 3, 2)
    private fun day(n: Int) = LocalDate(2026, 3, 2 + n)
    private fun at(d: LocalDate, h: Int, m: Int = 0) = LocalDateTime(d, LocalTime(h, m))

    @Test
    fun theListGoesDayByDaySkipsEmptyDaysAndNamesEverySourceInWords() {
        val events = listOf(
            CalendarEvent("a", PlanEvent.OWN_CALENDAR, "Piano", at(today, 16), at(today, 16, 45)),
            CalendarEvent("b", 1, "Standup", at(today, 9, 30), at(today, 10)),
            CalendarEvent("c", 2, "Fair", at(day(4), 0), at(day(7), 0), allDay = true),
            CalendarEvent("d", 2, "Secret", at(day(4), 8), at(day(4), 9), private = true),
        )
        val tasks = listOf(
            Task(id = "t", title = "Report", planned = today, plannedTime = LocalTime(9, 0), estimateMinutes = 90, createdAtMillis = 0),
            Task(id = "r", title = "Rent", due = at(day(4), 17), createdAtMillis = 0),
            Task(id = "u", title = "Someday", createdAtMillis = 0),
        )
        val rows = agendaEntries(events, tasks, today, day(20), google = setOf(2L), { Color.Black }, { Color.Black })
        assertEquals(listOf(today, day(4)), rows.map { it.day }.distinct(), "days with nothing are not listed, and a long event is listed once")
        assertEquals(
            listOf(
                "Report: 09:00 to 10:30, task",
                "Standup: 09:30 to 10:00, Phone calendar",
                "Piano: 16:00 to 16:45, PLAN event",
                "Fair: All day, to ${app.pokeplan.ui.AppFormats.dateShort(day(6))}, Google Calendar",
                "Busy: 08:00 to 09:00, Google Calendar",
                "Rent: Deadline 17:00, task",
            ),
            rows.map { "${it.title}: ${it.detail}" },
        )
    }

    @Test
    fun eventsOpenOnTheTabUsedLast() {
        val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }
        val model = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Ash", 25); it.markRewardsSeen() })
        assertEquals(EventsView.LIST, model.eventsView)
        val scene = ImageComposeScene(width = 540, height = 1200, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.plan.PlanView(model, PlanSection.CALENDAR, {}, {}, {}) } }
        }
        var nanos = 0L
        fun settle(n: Int = 30) = repeat(n) { scene.render(nanos); nanos += 50_000_000; Thread.sleep(8) }
        try {
            settle()
            // The third of the four tabs, under the header.
            val tab = Offset(312f, 135f)
            scene.sendPointerEvent(PointerEventType.Press, tab); settle(2)
            scene.sendPointerEvent(PointerEventType.Release, tab); settle()
        } finally { scene.close() }
        assertEquals(EventsView.WEEK, model.eventsView)
    }
}
