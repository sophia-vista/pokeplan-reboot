package app.pokeplan.link

import kotlin.test.Test
import kotlin.test.assertEquals

class MemoryRichnessTest {
    private val story = "x".repeat(MemoryRichness.NOTE_STORY_MIN)

    @Test fun aBareMemoryHoldsNothingExtra() = assertEquals(0, MemoryRichness.details(Memory("a", "Coffee"), 0))

    @Test fun aPartialDateIsNotAFullDate() =
        assertEquals(0, MemoryRichness.details(Memory("a", "Coffee", date = PartialDate(2026, 5)), 0))

    @Test fun everyDetailCountsOnce() {
        val m = Memory("a", "Hike", note = story, date = PartialDate(2026, 5, 2), place = "Ridge", personIds = listOf("p"))
        assertEquals(MemoryRichness.DETAILS_MAX, MemoryRichness.details(m, 3))
    }

    @Test fun aShortNoteIsNotAStory() =
        assertEquals(0, MemoryRichness.details(Memory("a", "Coffee", note = story.dropLast(1)), 0))
}
