package app.pokeplan.plan

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/**
 * A repeat the player sets again and again (PLAN 5.1A): the [Repeat] and nothing else (no start, end, time or title), so
 * applying it changes only a task's repeat. Kept in PokéLife's save and never paid for.
 */
@Serializable
data class RepeatPreset(val id: String, val repeat: Repeat)

object RepeatPresets {
    const val MAX = 12

    /** [repeat] as a preset keeps it: a weekly repeat with no day chosen means the start's weekday, which a preset must name. */
    fun normal(repeat: Repeat, start: LocalDate): Repeat =
        if (repeat is Repeat.Weekly && repeat.days.isEmpty()) repeat.copy(days = setOf(start.dayOfWeek)) else repeat

    /** The saved repeat that matches [repeat] (read with [start]), if any. */
    fun matching(all: List<RepeatPreset>, repeat: Repeat?, start: LocalDate): RepeatPreset? =
        repeat?.let { r -> normal(r, start).let { n -> all.firstOrNull { it.repeat == n } } }

    /** Adds [repeat]; the list as it was when it is already saved or the limit is reached. */
    fun saved(all: List<RepeatPreset>, repeat: Repeat, start: LocalDate, id: String): List<RepeatPreset> {
        val n = normal(repeat, start)
        return if (all.any { it.repeat == n } || all.size >= MAX) all else all + RepeatPreset(id, n)
    }

    /** The repeat in words for a key: "weekly on Mon, Thu", "every 2 weeks on Fri", "monthly on the 30th". */
    fun label(repeat: Repeat): String = when (repeat) {
        is Repeat.Monthly -> {
            val every = if (repeat.every == 1) "monthly" else "every ${repeat.every} months"
            val on = when (val rule = repeat.rule) {
                is MonthlyRule.DayOfMonth -> "the ${ordinal(rule.day)}"
                MonthlyRule.LastDay -> "the last day"
                is MonthlyRule.NthWeekday -> "the ${ordinal(rule.n)} ${rule.weekday.short()}"
                is MonthlyRule.LastWeekday -> "the last ${rule.weekday.short()}"
            }
            "$every on $on"
        }
        // One chosen day is still named ("weekly on Fri"), because a saved repeat has no start to read it from.
        is Repeat.Weekly -> repeat.words(LocalDate(2026, 1, 5)).let { w ->
            if (repeat.days.size == 1) {
                val day = repeat.days.single().short()
                if (repeat.every == 1) "weekly on $day" else "every ${repeat.every} weeks on $day"
            } else w
        }
        else -> repeat.words(LocalDate(2026, 1, 5))
    }

    private fun DayOfWeek.short() = name.take(1) + name.substring(1, 3).lowercase()

    private fun ordinal(n: Int): String {
        val suffix = if (n % 100 in 11..13) "th" else when (n % 10) { 1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th" }
        return "$n$suffix"
    }
}
