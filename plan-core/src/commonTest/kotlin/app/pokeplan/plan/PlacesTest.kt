package app.pokeplan.plan

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlacesTest {
    private val office = Place("p1", "Office", 1.0, 2.0)

    @Test
    fun aPlaceReminderFiresOnce() {
        val data = PlacesData().with(office).reminding("t1", true, "p1").reminding("t2", false, "p1")
        val (after, due) = data.fired("p1", arrive = true)
        assertEquals(listOf("t1"), due)
        assertEquals(emptyList(), after.fired("p1", arrive = true).second)
        assertEquals("Office", after.reminder("t2", false)?.name)
    }

    @Test
    fun deletingAPlaceTakesItsMarksAndReminders() {
        val data = PlacesData().with(office).marking("p1", "work", "in").reminding("t1", true, "p1").without("p1")
        assertEquals(PlacesData(), data)
    }

    @Test
    fun aPlaceMarksADayBelowWhatWasSetAndCalendarWordsAndAboveThePattern() {
        val day = LocalDate(2026, 12, 23)
        val states = listOf(TrackedState("in", "Office", 0), TrackedState("home", "WFH", 0), TrackedState("off", "Off", 0))
        val tracker = Tracker("work", "Work", states, since = day, pattern = mapOf(3 to "home"), words = mapOf("leave" to "off"), placed = mapOf(day to "in"))
        assertEquals("in", tracker.on(day).state?.id)
        assertEquals("off", tracker.on(day, listOf("Annual leave")).state?.id)
        assertEquals("home", tracker.setDays(day, day, "home").on(day).state?.id)
        assertNull(tracker.on(LocalDate(2026, 12, 22)).state)
    }
}
