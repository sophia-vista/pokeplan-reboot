package app.pokeplan.integrations

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DayAgendaTest {
    private val bill = RecordRef(RecordRef.BILL, "b1")
    private val chore = RecordRef(RecordRef.CHORE, "c1")
    private val day = LocalDate(2026, 12, 9)

    @Test fun allDayEntriesComeFirstByModuleThenTimedOnesByStart() {
        val list = listOf(
            AgendaEntry("PLAN", "Dentist", RecordRef(RecordRef.EVENT, "e1"), startMinute = 15 * 60),
            AgendaEntry("BASE", "Bins", chore),
            AgendaEntry("PLAN", "Standup", startMinute = 9 * 60),
            AgendaEntry("MINT", "Internet", bill),
            AgendaEntry("LINK", "Ana's birthday"),
            AgendaEntry("PLAN", "Birthday dinner", startMinute = null),
        )
        assertEquals(
            listOf("Birthday dinner", "Ana's birthday", "Internet", "Bins", "Standup", "Dentist"),
            DayAgenda.ordered(list).map { it.title },
        )
    }

    @Test fun onlyTheFirstSixAreShownAndTheRestAreCounted() {
        val list = (1..9).map { AgendaEntry("PLAN", "Item $it", startMinute = it * 60) }
        val (shown, more) = DayAgenda.shown(list)
        assertEquals(6, shown.size); assertEquals(3, more); assertEquals("Item 1", shown.first().title)
        assertEquals(0, DayAgenda.shown(list.take(2)).second)
    }

    @Test fun aBillOrAChoreBecomesAnAllDayCalendarEntryWithItsTitleOnly() {
        val b = AgendaInPlan.entry(AgendaEntry("MINT", "Internet", bill), day)!!
        assertTrue(b.allDay); assertEquals("Internet", b.title); assertEquals(AgendaInPlan.MINT_CALENDAR_ID, b.calendarId)
        assertEquals("", b.description); assertEquals("", b.location)
        assertTrue(b.isOn(day)); assertFalse(b.isOn(day.plusDays(1)))
        assertEquals(AgendaInPlan.BASE_CALENDAR_ID, AgendaInPlan.entry(AgendaEntry("BASE", "Bins", chore), day)!!.calendarId)
        assertNull(AgendaInPlan.entry(AgendaEntry("PLAN", "Dentist", RecordRef(RecordRef.EVENT, "e1")), day), "PLAN and LINK already draw themselves")
        assertNull(AgendaInPlan.entry(AgendaEntry("LINK", "Ana's birthday"), day))
    }

    @Test fun aTapOnAnOverlayEntryNamesTheRecordAndNothingElse() {
        val e = AgendaInPlan.entry(AgendaEntry("MINT", "Internet", bill), day)!!
        assertTrue(AgendaInPlan.owns(e.id)); assertEquals(bill, AgendaInPlan.target(e.id))
        assertEquals(chore, AgendaInPlan.target(AgendaInPlan.entry(AgendaEntry("BASE", "Bins", chore), day)!!.id))
        assertFalse(AgendaInPlan.owns("link:date:1:2026-12-09")); assertNull(AgendaInPlan.target("link:date:1"))
    }

    private fun LocalDate.plusDays(n: Int) = LocalDate.fromEpochDays(toEpochDays() + n)
}
