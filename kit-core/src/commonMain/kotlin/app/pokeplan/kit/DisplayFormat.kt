package app.pokeplan.kit

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

data class DisplayFormat(
    val pattern: String = DatePattern.DEFAULT,
    val hour12: Boolean = false,
    val weekStart: DayOfWeek = DayOfWeek.MONDAY,
) {
    fun date(d: LocalDate): String = DatePattern.format(d, DatePattern.withYear(pattern))

    fun dateShort(d: LocalDate): String = DatePattern.format(d, DatePattern.withoutYear(pattern))

    fun dayMonth(d: LocalDate): String = DatePattern.format(d, DatePattern.withoutWeekday(DatePattern.withoutYear(pattern)))

    fun dayMonthYear(d: LocalDate): String = DatePattern.format(d, DatePattern.withoutWeekday(DatePattern.withYear(pattern)))

    fun dayMonth(month: Int, day: Int): String = dayMonth(LocalDate(LEAP_YEAR, month, day))

    fun time(hour: Int, minute: Int, second: Int? = null): String = ClockText.format(hour, minute, hour12, second)

    fun time(t: LocalTime): String = time(t.hour, t.minute)

    fun minuteOfDay(minute: Int): String = ClockText.ofMinute(minute, hour12)

    fun week(): List<DayOfWeek> = (0 until 7).map { DayOfWeek.entries[(weekStart.ordinal + it) % 7] }

    fun <T> inWeekOrder(items: Iterable<T>, day: (T) -> DayOfWeek): List<T> = items.sortedBy { (day(it).ordinal - weekStart.ordinal + 7) % 7 }

    fun leadingBlanks(first: LocalDate): Int = (first.dayOfWeek.ordinal - weekStart.ordinal + 7) % 7

    private companion object {
        const val LEAP_YEAR = 2000
    }
}

val DayOfWeek.shortName: String get() = name.take(1) + name.substring(1, 3).lowercase()
