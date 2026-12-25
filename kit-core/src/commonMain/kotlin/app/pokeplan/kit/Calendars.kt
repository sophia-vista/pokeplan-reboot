package app.pokeplan.kit

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

object Calendars {
    private val monthNames = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")

    fun monthName(month: Int, short: Boolean = false): String = monthNames[month - 1].let { if (short) it.take(3) else it }

    fun ordinal(n: Int): String {
        val suffix = if (n % 100 in 11..13) "th" else when (n % 10) { 1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th" }
        return "$n$suffix"
    }

    fun isLeap(year: Int): Boolean = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0

    fun daysInMonth(year: Int, month: Int): Int = when (month) {
        2 -> if (isLeap(year)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }

    fun monthIndex(d: LocalDate): Int = d.year * 12 + d.monthNumber - 1

    fun monthsBetween(a: LocalDate, b: LocalDate): Int = monthIndex(b) - monthIndex(a)

    fun clampedDate(year: Int, month: Int, day: Int): LocalDate = LocalDate(year, month, minOf(day, daysInMonth(year, month)))

    fun inMonthIndex(index: Int, day: Int): LocalDate {
        val year = index.floorDiv(12)
        return clampedDate(year, index - year * 12 + 1, day)
    }

    fun addMonths(d: LocalDate, months: Int, day: Int = d.dayOfMonth): LocalDate = inMonthIndex(monthIndex(d) + months, day)

    fun plusDays(d: LocalDate, n: Int): LocalDate = d.plus(DatePeriod(days = n))
}
