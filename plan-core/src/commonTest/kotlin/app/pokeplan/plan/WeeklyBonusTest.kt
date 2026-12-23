package app.pokeplan.plan

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class WeeklyBonusTest {
    private val monday = LocalDate(2026, 10, 19)
    private val tuesday = LocalDate(2026, 10, 20)
    private val twice = Repeat.Weekly(1, setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY))

    @Test
    fun aSkippedDayIsNotAskedForAndOneDayIsNotAWeek() {
        val skipped = Recurrence(Repeat.Daily(), monday, skipped = setOf(tuesday), end = RepeatEnd.Never)
        val week = (19..25).map { LocalDate(2026, 10, it) }.toSet()
        assertEquals(6, WeeklyBonus.keptDays(skipped, monday, DayOfWeek.MONDAY, week - tuesday))
        assertEquals(0, WeeklyBonus.keptDays(Recurrence(twice, monday, skipped = setOf(tuesday)), monday, DayOfWeek.MONDAY, week))
    }

    @Test
    fun countingFromTheDayFinishedPaysNothing() {
        assertEquals(0, WeeklyBonus.keptDays(Recurrence(Repeat.Daily(), monday, mode = RepeatMode.AFTER_COMPLETION), monday, DayOfWeek.MONDAY, setOf(monday, tuesday)))
    }
}
