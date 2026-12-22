package app.pokeplan.care

import app.pokeplan.kit.Periods
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

object CareTrends {
    data class FeelingWeek(val weekStart: LocalDate, val averages: Map<Emotion, Double>, val cards: Int)

    fun feelingWeeks(cards: List<DiaryCard>, today: LocalDate, weeks: Int, weekStart: DayOfWeek = DayOfWeek.MONDAY): List<FeelingWeek> {
        val current = Periods.weekStartOf(today, weekStart)
        return (weeks - 1 downTo 0).map { back ->
            val start = current.plus(DatePeriod(days = -7 * back))
            val end = start.plus(DatePeriod(days = 7))
            val inWeek = cards.filter { it.day >= start && it.day < end }
            val averages = Emotion.entries.mapNotNull { e ->
                val rated = inWeek.mapNotNull { it.feelings[e] }
                if (rated.isEmpty()) null else e to rated.average()
            }.toMap()
            FeelingWeek(start, averages, inWeek.size)
        }
    }

    /** One month of Trends (CARE.md): each day's mood, and the figures behind the four lines. Days after today count for nothing. */
    data class Month(
        val first: LocalDate,
        val days: List<LocalDate>,
        val moods: Map<LocalDate, Int>,
        val routineDaysDone: Int,
        val routineDaysPlanned: Int,
        val calmTimes: Int,
        val calmMinutes: Int,
        val entries: Int,
    )

    fun month(data: CareData, anyDay: LocalDate, today: LocalDate): Month {
        val first = LocalDate(anyDay.year, anyDay.month, 1)
        val next = first.plus(DatePeriod(months = 1))
        val days = generateSequence(first) { d -> d.plus(DatePeriod(days = 1)).takeIf { it < next } }.toList()
        val past = days.filter { it <= today }
        val done = past.filter { d -> data.routines.any { d in it.completions } }
        // A day counts as planned when a routine was on it, or when one was done on it (it may be put away since).
        val planned = past.filter { d -> d in done || data.routines.any { it.plannedOn(d) } }
        val breaks = data.breaks.filter { it.day >= first && it.day < next && it.day <= today }
        return Month(
            first, days,
            data.diary.filter { it.day >= first && it.day < next }.mapNotNull { c -> c.mood?.let { c.day to it } }.toMap(),
            done.size, planned.size, breaks.size, breaks.sumOf { it.seconds } / 60,
            data.journal.count { it.day >= first && it.day < next },
        )
    }

    fun skillsLast7Days(data: CareData, today: LocalDate): Int {
        val from = today.plus(DatePeriod(days = -6))
        fun inRange(d: LocalDate) = d >= from && d <= today
        val practised = data.practices.filter { inRange(it.day) }.map { it.day to it.skillId }
        val ticked = data.diary.filter { inRange(it.day) }.flatMap { c -> c.skills.map { c.day to it } }
        return (practised + ticked).toSet().size
    }

    fun routinesLast7Days(routines: List<Routine>, today: LocalDate): Int {
        val from = today.plus(DatePeriod(days = -6))
        return routines.sumOf { r -> r.completions.count { it >= from && it <= today } }
    }

    fun bestWeek(routines: List<Routine>, weekStart: DayOfWeek = DayOfWeek.MONDAY): Int =
        routines.flatMap { it.completions }.groupingBy { Periods.weekStartOf(it, weekStart) }.eachCount().values.maxOrNull() ?: 0

    fun calmMinutesLast7Days(breaks: List<CalmBreak>, today: LocalDate): Int {
        val from = today.plus(DatePeriod(days = -6))
        return breaks.filter { it.day >= from && it.day <= today }.sumOf { it.seconds } / 60
    }
}
