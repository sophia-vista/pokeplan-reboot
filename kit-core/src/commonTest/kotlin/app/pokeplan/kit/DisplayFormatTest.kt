package app.pokeplan.kit

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class DisplayFormatTest {
    private val day = LocalDate(2026, 12, 3)

    @Test
    fun shortFormsFollowTheChosenStyle() {
        assertEquals(
            listOf("3 Dec", "3 Dec", "12-03", "03/12", "12/03", "3 December"),
            DatePattern.examples.map { DisplayFormat(it).dayMonth(day) },
        )
        assertEquals("12/03/2026", DisplayFormat("MM/dd/yyyy").dayMonthYear(day))
        assertEquals("Thu 3 Dec", DisplayFormat().dateShort(day))
        assertEquals("29/02", DisplayFormat("dd/MM/yyyy").dayMonth(2, 29))
    }

    @Test
    fun clockFollowsTheChoice() {
        assertEquals("00:05", DisplayFormat().time(0, 5))
        assertEquals("12:05 AM", DisplayFormat(hour12 = true).time(0, 5))
        assertEquals("9:30 PM", DisplayFormat(hour12 = true).minuteOfDay(21 * 60 + 30))
    }

    @Test
    fun weekStartsOnTheChosenDay() {
        val first = LocalDate(2026, 12, 1)
        assertEquals(listOf(1, 2, 3), listOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY, DayOfWeek.SATURDAY).map { DisplayFormat(weekStart = it).leadingBlanks(first) })
        assertEquals(DayOfWeek.SATURDAY, DisplayFormat(weekStart = DayOfWeek.SATURDAY).week().first())
    }
}
