package app.pokeplan.ui.mint

import app.pokeplan.kit.Calendars
import app.pokeplan.mint.MintRules
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

internal fun dayLine(label: String, day: Int, today: LocalDate): String? {
    val next = MintRules.nextOnDay(day, today) ?: return null
    val away = today.daysUntil(next)
    return "$label on the ${Calendars.ordinal(day)}, " + when (away) { 0 -> "today"; 1 -> "tomorrow"; else -> "in $away days" }
}

internal fun agoText(day: LocalDate, today: LocalDate): String {
    val n = today.toEpochDays() - day.toEpochDays()
    return when {
        n <= 0L -> "today"
        n == 1L -> "yesterday"
        n < 30L -> "$n days ago"
        else -> day.toString().take(10)
    }
}

internal fun dayInput(raw: String): String = raw.filter { it.isDigit() }.take(2).let { t -> if ((t.toIntOrNull() ?: 0) > 31) "31" else t }
