package app.pokeplan.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.pokeplan.app.Settings
import app.pokeplan.kit.DatePattern
import app.pokeplan.kit.DisplayFormat
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

internal fun grouped(value: Int): String = value.toString().reversed().chunked(3).joinToString(",").reversed()

object AppFormats {
    var display by mutableStateOf(DisplayFormat())
        private set

    var fahrenheit by mutableStateOf(false)

    fun apply(settings: Settings) {
        val next = settings.display
        if (next != display) display = next
    }

    val datePattern: String get() = display.pattern

    val hour12: Boolean get() = display.hour12

    val weekStart: DayOfWeek get() = display.weekStart

    fun date(d: LocalDate): String = display.date(d)

    fun dateAsChosen(d: LocalDate): String = DatePattern.format(d, datePattern)

    fun dateTyped(d: LocalDate): String = DatePattern.format(d, DatePattern.forTyping(datePattern))

    val dateTypedPattern: String get() = DatePattern.forTyping(datePattern)

    fun dateShort(d: LocalDate): String = display.dateShort(d)

    fun dayMonth(d: LocalDate): String = display.dayMonth(d)

    fun month(d: LocalDate): String = d.month.titleCased

    fun monthYear(d: LocalDate): String = "${month(d)} ${d.year}"

    fun weekday(d: LocalDate): String = d.dayOfWeek.titleCased

    fun weekdayShort(d: LocalDate): String = weekday(d).take(3)

    fun dayMonthYear(d: LocalDate): String = display.dayMonthYear(d)

    fun dayMonth(month: Int, day: Int): String = display.dayMonth(month, day)

    fun time(t: LocalTime): String = display.time(t)

    fun time(hour: Int, minute: Int, second: Int? = null): String = display.time(hour, minute, second)

    fun hour(hour: Int): String = display.time(hour, 0)

    fun minuteOfDay(minute: Int): String = display.minuteOfDay(minute)

    val monthFirst: Boolean get() = DatePattern.monthFirst(datePattern)
}

fun String.titleCase(): String = lowercase().replaceFirstChar { it.uppercase() }

val Enum<*>.titleCased: String get() = name.titleCase()
