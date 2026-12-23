package app.pokeplan.plan

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

object WeeklyBonus {
    const val CANDY_PER_DAY = 10
    const val CANDY_PER_WEEK = 100

    fun keptDays(recurrence: Recurrence, week: LocalDate, weekStart: DayOfWeek, done: Set<LocalDate>, first: LocalDate? = null): Int {
        val repeat = recurrence.repeat
        val fixedDays = repeat is Repeat.Weekly || (repeat is Repeat.Daily && repeat.every == 1)
        if (!fixedDays || recurrence.mode != RepeatMode.FIXED) return 0
        val last = week.plus(6, DateTimeUnit.DAY)
        val due = (recurrence.occurrences(week, last, weekStart) + listOfNotNull(first?.takeIf { it in week..last })).toSet()
        return if (due.size >= 2 && done.containsAll(due)) due.size else 0
    }
}
