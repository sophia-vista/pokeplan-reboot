package app.pokeplan.kit

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

object Periods {
    fun weekStartOf(day: LocalDate, first: DayOfWeek = DayOfWeek.MONDAY): LocalDate {
        val back = (day.dayOfWeek.ordinal - first.ordinal + 7) % 7
        return day.minus(DatePeriod(days = back))
    }

    fun monthStart(day: LocalDate): LocalDate = LocalDate(day.year, day.monthNumber, 1)

    fun weekRange(day: LocalDate, first: DayOfWeek = DayOfWeek.MONDAY): Pair<LocalDate, LocalDate> =
        weekStartOf(day, first).let { it to it.plus(7, DateTimeUnit.DAY) }

    fun monthRange(day: LocalDate): Pair<LocalDate, LocalDate> =
        monthStart(day).let { it to it.plus(1, DateTimeUnit.MONTH) }
}
