package app.pokeplan.plan

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrackersTest {
    private val office = TrackedState("o", "Office", 1)
    private val home = TrackedState("h", "WFH", 2)
    private val monday = LocalDate(2026, 12, 21)
    private val tuesday = LocalDate(2026, 12, 22)
    private val work = Tracker("w", "Work", listOf(office, home), since = monday, pattern = mapOf(1 to "h", 2 to "h"), words = mapOf("onsite" to "o", "remote" to "h"))

    @Test
    fun whatThePlayerSetWinsThenACalendarTitleThenThePattern() {
        assertEquals(home, work.on(monday).state)
        assertEquals(office, work.on(monday, listOf("Onsite review")).state)
        assertEquals(home, work.setDays(monday, monday, "h").on(monday, listOf("Onsite review")).state)
        assertNull(work.on(LocalDate(2026, 12, 23)).state)
    }

    @Test
    fun twoMatchesLeaveTheDayBlankAndMarked() {
        val day = work.on(monday, listOf("Onsite", "Remote call"))
        assertNull(day.state)
        assertTrue(day.clash)
    }

    @Test
    fun nothingIsInventedBeforeTheTrackerStarted() {
        assertNull(work.on(LocalDate(2026, 12, 14)).state)
    }

    @Test
    fun pastDaysStayWhenThePatternChanges() {
        val changed = work.changedTo(work.copy(pattern = mapOf(1 to "o", 2 to "o")), tuesday, emptyMap())
        assertEquals(home, changed.on(monday).state)
        assertEquals(office, changed.on(tuesday).state)
        assertEquals(listOf(home to 1, office to 1), changed.counts(listOf(monday, tuesday)).sortedBy { it.first.id })
    }

    @Test
    fun aClearedDayFallsBackToTheRules() {
        assertEquals(home, work.setDays(monday, tuesday, "o").setDays(monday, monday, null).on(monday).state)
    }
}
