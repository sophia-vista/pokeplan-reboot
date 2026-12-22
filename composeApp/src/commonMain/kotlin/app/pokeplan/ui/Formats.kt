package app.pokeplan.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.pokeplan.app.Settings
import app.pokeplan.kit.ClockText
import app.pokeplan.kit.DatePattern
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

object AppFormats {
    var datePattern by mutableStateOf(DatePattern.DEFAULT)
        private set
    var hour12 by mutableStateOf(false)
        private set

    fun apply(settings: Settings) {
        val pattern = DatePattern.resolve(settings.dateFormat)
        if (pattern != datePattern) datePattern = pattern
        if (settings.clock12Hour != hour12) hour12 = settings.clock12Hour
    }

    fun date(d: LocalDate): String = DatePattern.format(d, DatePattern.withYear(datePattern))

    fun dateAsChosen(d: LocalDate): String = DatePattern.format(d, datePattern)

    fun dateTyped(d: LocalDate): String = DatePattern.format(d, DatePattern.forTyping(datePattern))

    val dateTypedPattern: String get() = DatePattern.forTyping(datePattern)

    fun dateShort(d: LocalDate): String = DatePattern.format(d, DatePattern.withoutYear(datePattern))

    fun dayMonth(d: LocalDate): String = DatePattern.format(d, DatePattern.withoutWeekday(DatePattern.withoutYear(datePattern)))

    fun time(t: LocalTime): String = ClockText.format(t.hour, t.minute, hour12)

    fun time(hour: Int, minute: Int, second: Int? = null): String = ClockText.format(hour, minute, hour12, second)

    fun hour(hour: Int): String = ClockText.format(hour, 0, hour12)

    fun minuteOfDay(minute: Int): String = ClockText.ofMinute(minute, hour12)

    val monthFirst: Boolean get() = DatePattern.monthFirst(datePattern)
}

fun String.titleCase(): String = lowercase().replaceFirstChar { it.uppercase() }

val Enum<*>.titleCased: String get() = name.titleCase()
