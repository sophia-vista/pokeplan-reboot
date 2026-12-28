package app.pokeplan.care

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class CareHistoryTest {
    private fun day(n: Int) = LocalDate(2026, 12, n)

    private fun card(n: Int, mood: Int?, vararg tags: String) = DiaryCard("c$n", day(n), 0L, mood = mood, tags = tags.toSet())

    private fun entry(n: Int, vararg tags: String) = JournalEntry("e$n", 0L, day(n), "x", tags = tags.toSet())

    @Test
    fun aTagShowsAfterFiveDaysThatHaveAMood() {
        val four = CareData(diary = (1..4).map { card(it, 4, "Outside") } + card(5, null, "Outside"))
        assertEquals(emptyList(), CareTrends.tagMoods(four, day(1)))

        val five = four.copy(diary = (1..5).map { card(it, if (it < 3) 2 else 4, "Outside") })
        assertEquals(listOf(CareTrends.TagMood("Outside", 4, 5)), CareTrends.tagMoods(five, day(1)))
    }

    @Test
    fun aYearOfMoodsHoldsOnlyItsOwnDaysWithAMood() {
        val old = DiaryCard("old", LocalDate(2025, 12, 31), 0L, mood = 1)
        val data = CareData(diary = listOf(card(1, 4), card(2, null), old))
        assertEquals(mapOf(day(1) to 4), CareTrends.yearMoods(data, 2026))
        assertEquals(mapOf(old.day to 1), CareTrends.yearMoods(data, 2025))
        assertEquals(2025, CareTrends.firstMoodYear(data))
        assertEquals(null, CareTrends.firstMoodYear(CareData(diary = listOf(card(2, null)))))
    }

    @Test
    fun aTagOnAnEntryCountsForTheMoodOfThatDayOnce() {
        val data = CareData(diary = (1..5).map { card(it, 3, "Climbing") }, journal = listOf(entry(1, "Climbing"), entry(2, "Rest")))

        assertEquals(listOf(CareTrends.TagMood("Climbing", 3, 5)), CareTrends.tagMoods(data, day(1)))
    }

    @Test
    fun historyListsEachDayWithSomethingNewestFirst() {
        val data = CareData(
            routines = listOf(Routine("r", "Tea", createdOn = day(1), completions = setOf(day(2), day(4)))),
            diary = listOf(card(3, 5)),
            journal = listOf(entry(2)),
        )

        assertEquals(
            listOf(
                CareTrends.DayRecord(day(4), 1, 0, 0, false, null),
                CareTrends.DayRecord(day(3), 0, 0, 0, true, 5),
                CareTrends.DayRecord(day(2), 1, 0, 1, false, null),
            ),
            CareTrends.history(data, day(1), day(10)),
        )
    }
}
