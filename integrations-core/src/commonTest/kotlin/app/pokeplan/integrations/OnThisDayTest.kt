package app.pokeplan.integrations

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class OnThisDayTest {
    private val today = LocalDate(2026, 12, 9)
    private fun item(module: String, title: String, y: Int, m: Int = 12, d: Int = 9) = DatedItem(module, title, LocalDate(y, m, d), RecordRef(module, title))

    @Test fun onlyEarlierYearsOnTheSameDateAreListedNewestFirst() {
        val list = listOf(
            item(RecordRef.MEMORY, "Dinner", 2024), item(RecordRef.MEMORY, "Picnic", 2025), item(RecordRef.MEMORY, "Today's own", 2026),
            item(RecordRef.MEMORY, "Other day", 2024, 12, 10), item(RecordRef.JOURNAL, "Journal entry", 2025), item(RecordRef.EVENT, "Concert", 2025),
        )
        assertEquals(listOf("Picnic", "Concert", "Journal entry", "Dinner"), OnThisDay.entries(today, list).map { it.title })
    }

    @Test fun aLeapDayMatchesOnlyALeapDay() {
        val leap = item(RecordRef.MEMORY, "Leap", 2024, 2, 29)
        assertEquals(emptyList(), OnThisDay.entries(LocalDate(2027, 2, 28), listOf(leap)))
        assertEquals(listOf("Leap"), OnThisDay.entries(LocalDate(2028, 2, 29), listOf(leap)).map { it.title })
    }

    @Test fun onlyFiveAreShownAndTheRestCounted() {
        val list = (2015..2025).map { item(RecordRef.MEMORY, "M$it", it) }
        val (shown, more) = OnThisDay.shown(OnThisDay.entries(today, list))
        assertEquals(5, shown.size); assertEquals(6, more); assertEquals("M2025", shown.first().title)
    }

    @Test fun aPersonTimelineIsNewestFirstAcrossKinds() {
        val items = listOf(
            DatedItem("LINK", "Met at the park", LocalDate(2025, 5, 1), kind = "memory"),
            DatedItem("PLAN", "Catch up", LocalDate(2026, 12, 20), kind = "event"),
            DatedItem("LINK", "Birthday", LocalDate(2026, 3, 3), kind = "date"),
        )
        assertEquals(listOf("Catch up", "Birthday", "Met at the park"), PersonTimeline.order(items).map { it.title })
    }
}
