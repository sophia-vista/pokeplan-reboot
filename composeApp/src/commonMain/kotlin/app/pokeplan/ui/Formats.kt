package app.pokeplan.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.pokeplan.app.Settings
import app.pokeplan.kit.ClockText
import app.pokeplan.kit.DatePattern
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * The player's date format and clock (Me → Settings → General → Date and time), read by every module's screens.
 * Held as Compose state so a screen showing a date redraws the moment the setting changes.
 */
object AppFormats {
    var datePattern by mutableStateOf(DatePattern.DEFAULT)
        private set
    var hour12 by mutableStateOf(false)
        private set

    /** Called once the settings are known (and again whenever they change). */
    fun apply(settings: Settings) {
        val pattern = DatePattern.resolve(settings.dateFormat)
        if (pattern != datePattern) datePattern = pattern
        if (settings.clock12Hour != hour12) hour12 = settings.clock12Hour
    }

    /** The full date: the player's pattern, with a year added when it has none. */
    fun date(d: LocalDate): String = DatePattern.format(d, DatePattern.withYear(datePattern))

    /** The date exactly as the player's pattern writes it (the launcher clock shows it so). */
    fun dateAsChosen(d: LocalDate): String = DatePattern.format(d, datePattern)

    /** What a typed date field shows and reads back: a full date, no weekday, in the player's order. */
    fun dateTyped(d: LocalDate): String = DatePattern.format(d, DatePattern.forTyping(datePattern))

    val dateTypedPattern: String get() = DatePattern.forTyping(datePattern)

    /** The date without its year (`Sat 28 Nov`), for days near today. */
    fun dateShort(d: LocalDate): String = DatePattern.format(d, DatePattern.withoutYear(datePattern))

    /** Day and month only (`28 Nov`). */
    fun dayMonth(d: LocalDate): String = DatePattern.format(d, DatePattern.withoutWeekday(DatePattern.withoutYear(datePattern)))

    fun time(t: LocalTime): String = ClockText.format(t.hour, t.minute, hour12)

    fun time(hour: Int, minute: Int, second: Int? = null): String = ClockText.format(hour, minute, hour12, second)

    /** A whole hour (`18:00` or `6:00 PM`), for a reminder's hour list. */
    fun hour(hour: Int): String = ClockText.format(hour, 0, hour12)

    fun minuteOfDay(minute: Int): String = ClockText.ofMinute(minute, hour12)

    /** True when a typed `11/07/2026` means 7 November. */
    val monthFirst: Boolean get() = DatePattern.monthFirst(datePattern)
}

/** "FRIDAY" or "friday" as "Friday": the one title-casing every screen uses for an enum name or a word. */
fun String.titleCase(): String = lowercase().replaceFirstChar { it.uppercase() }

/** An enum's name as a word: `DayOfWeek.FRIDAY` is "Friday". */
val Enum<*>.titleCased: String get() = name.titleCase()
