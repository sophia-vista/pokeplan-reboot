package app.pokeplan.heal

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlin.math.abs
import kotlin.math.roundToInt

/** The places that show one insight line (HEAL.md 2.4B). */
enum class InsightView { HYDRATION, ACTIVITY, SLEEP, STEPS, WEIGHT }

/**
 * Plain facts about the player's own logged data (HEAL.md 2.4 to 2.4C, backlog REP-064). Computed when a view opens, from rows
 * already read; stored nowhere, paid for nowhere. A sentence says what the data shows and how much data stands behind it; it
 * never advises, grades or names a cause. Days with no record are "not logged" and never zero. Below its minimum a place says
 * nothing, or (owner answer 1B, 3 December 2026) one neutral note that nothing has been logged for a while.
 * The minimums are *(tune)* values.
 */
object HealInsights {
    const val WEEK = 7
    const val MONTH = 28
    const val MIN_WATER_DAYS = 4
    const val MIN_ACTIVITY_DAYS = 3
    const val MIN_STEP_DAYS = 4
    const val MIN_SLEEP_NIGHTS = 4
    const val MIN_WEIGHTS = 3
    const val QUIET_DAYS = 7
    const val QUIET_WEIGHT_DAYS = 14

    fun forView(view: InsightView, data: HealData, today: LocalDate, weekStart: DayOfWeek = DayOfWeek.MONDAY): String? {
        if (hidden(view, data.settings)) return null
        return when (view) {
            InsightView.HYDRATION -> hydration(data, today) ?: goal(view, data, today, weekStart) ?: quiet("drink", data.hydration.map { it.day }, today, QUIET_DAYS)
            InsightView.ACTIVITY -> activity(data, today) ?: goal(view, data, today, weekStart) ?: quiet("activity", data.activities.map { it.day }, today, QUIET_DAYS)
            InsightView.SLEEP -> sleep(data, today) ?: quiet("sleep", data.sleep.map { it.day }, today, QUIET_DAYS)
            InsightView.STEPS -> steps(data, today)
            InsightView.WEIGHT -> weight(data, today) ?: quiet("weight", data.measurements.filter { it.type == MeasureType.WEIGHT }.map { it.day }, today, QUIET_WEIGHT_DAYS)
        }
    }

    /** Insights are off, or the metric is hidden from Today (2.2A): no sentence, and no trend chart either (REP-064). */
    fun hidden(view: InsightView, s: HealSettings): Boolean {
        if (!s.showInsights) return true
        return when (view) {
            InsightView.HYDRATION -> TodayMetric.WATER in s.todayHidden
            InsightView.ACTIVITY -> TodayMetric.ACTIVITY in s.todayHidden
            InsightView.SLEEP -> TodayMetric.SLEEP in s.todayHidden
            InsightView.STEPS -> false
            // Weight stays quiet until the player chose to see it on Today (2.2A).
            InsightView.WEIGHT -> !s.showMeasurementsOnToday || TodayMetric.WEIGHT in s.todayHidden
        }
    }

    private fun lastDays(today: LocalDate, count: Int, endingBefore: Int = 0): Set<LocalDate> =
        (endingBefore until endingBefore + count).map { today.minus(DatePeriod(days = it)) }.toSet()

    private fun notLogged(count: Int, noun: String = "day"): String =
        if (count <= 0) "" else " ($count ${noun}${if (count == 1) "" else "s"} not logged)"

    /**
     * The goal row of 2.4B: "Active minutes a week: 95 of 150 so far this week". It follows the view's own sentence in the fixed order, so it
     * shows when that one has too little data; it reads "so far", never "behind" or "missed", and says nothing until something is logged
     * (`HealRules.progress` gives no figure for an empty week). The first active goal of the view's kind is the one named.
     */
    fun goal(view: InsightView, data: HealData, today: LocalDate, weekStart: DayOfWeek = DayOfWeek.MONDAY): String? {
        val kinds = when (view) {
            InsightView.HYDRATION -> listOf(GoalKind.DAILY_HYDRATION)
            InsightView.ACTIVITY -> listOf(GoalKind.WEEKLY_ACTIVE_MINUTES, GoalKind.WEEKLY_ACTIVE_DAYS)
            else -> return null
        }
        val g = data.goals.firstOrNull { it.status == GoalStatus.ACTIVE && it.kind in kinds && it.startDay <= today } ?: return null
        val done = HealRules.progress(g, data, today, weekStart).done ?: return null
        val span = if (g.kind == GoalKind.DAILY_HYDRATION) "today" else "this week"
        return "${g.kind.label}: ${thousands(done)} of ${thousands(g.target)} so far $span"
    }

    fun hydration(data: HealData, today: LocalDate): String? {
        val days = lastDays(today, WEEK)
        val byDay = data.hydration.filter { it.day in days }.groupBy { it.day }.mapValues { (_, v) -> v.sumOf { it.ml } }
        if (byDay.size < MIN_WATER_DAYS) return null
        val missing = notLogged(WEEK - byDay.size)
        val target = data.settings.hydrationTargetMl
        if (target != null && target > 0) {
            val reached = byDay.values.count { it >= target }
            return "Hydration reached your target on $reached of the last $WEEK days$missing"
        }
        val average = byDay.values.average() / 1000.0
        return "Drinks averaged ${oneDecimal(average)} L over the ${byDay.size} days you logged in the last $WEEK"
    }

    fun activity(data: HealData, today: LocalDate): String? {
        val now = lastDays(today, WEEK)
        val before = lastDays(today, WEEK, WEEK)
        val a = data.activities.filter { it.day in now }
        val b = data.activities.filter { it.day in before }
        val aDays = a.map { it.day }.toSet().size
        val bDays = b.map { it.day }.toSet().size
        if (aDays < MIN_ACTIVITY_DAYS || bDays < MIN_ACTIVITY_DAYS) return null
        return "Active time was ${a.sumOf { it.minutes }} minutes in the last $WEEK days and ${b.sumOf { it.minutes }} minutes in the $WEEK before ($aDays and $bDays days logged)"
    }

    fun steps(data: HealData, today: LocalDate): String? {
        val days = lastDays(today, WEEK)
        val byDay = data.steps.filter { it.day in days }.groupBy { it.day }.mapValues { (_, v) -> v.maxOf { it.steps } }
        if (byDay.size < MIN_STEP_DAYS) return null
        val average = byDay.values.average().roundToInt()
        val none = WEEK - byDay.size
        val tail = if (none == 0) "" else " ($none ${if (none == 1) "day has" else "days have"} no reading)"
        return "Steps averaged ${thousands(average)} a day over the last $WEEK days$tail"
    }

    fun sleep(data: HealData, today: LocalDate): String? {
        val days = lastDays(today, WEEK)
        val nights = data.sleep.filter { it.day in days && it.minutes > 0 }
        val recorded = nights.map { it.day }.toSet().size
        if (recorded < MIN_SLEEP_NIGHTS) return null
        val average = (nights.sumOf { it.minutes } / nights.size.toDouble()).roundToInt()
        val missing = WEEK - recorded
        val tail = if (missing == 0) "" else " ($missing ${if (missing == 1) "night" else "nights"} not recorded)"
        return "Sleep averaged ${average / 60} h ${average % 60} min over the last $WEEK days$tail"
    }

    fun weight(data: HealData, today: LocalDate): String? {
        val unit = data.settings.weightUnit
        val window = lastDays(today, MONTH)
        val readings = data.measurements.filter { it.type == MeasureType.WEIGHT && it.day in window }.sortedBy { it.atMillis }
        if (readings.size < MIN_WEIGHTS) return null
        val recentHalf = lastDays(today, MONTH / 2)
        if (readings.none { it.day in recentHalf } || readings.none { it.day !in recentHalf }) return null
        val first = convert(readings.first(), unit)
        val last = convert(readings.last(), unit)
        val delta = oneDecimal(abs(last - first))
        val shown = when {
            oneDecimal(last) == oneDecimal(first) -> "Weight is the same as"
            last < first -> "Weight is $delta $unit lower than"
            else -> "Weight is $delta $unit higher than"
        }
        return "$shown your first reading in the last $MONTH days (${readings.size} readings)"
    }

    /** A neutral note about the data itself (owner answer 1B). Only after the player has logged something at least once. */
    private fun quiet(noun: String, days: List<LocalDate>, today: LocalDate, after: Int): String? {
        val latest = days.maxOrNull() ?: return null
        val gap = latest.daysUntil(today)
        return if (gap >= after) "No $noun logged for $gap days" else null
    }

    internal fun convert(m: Measurement, unit: String): Double = when {
        m.unit == unit -> m.value
        m.unit == "lb" && unit == "kg" -> m.value * 0.45359237
        m.unit == "kg" && unit == "lb" -> m.value / 0.45359237
        else -> m.value
    }

    private fun oneDecimal(x: Double): String {
        val tenths = (x * 10).roundToInt()
        return "${tenths / 10}.${abs(tenths % 10)}"
    }

    private fun thousands(n: Int): String {
        val s = abs(n).toString()
        val out = StringBuilder()
        s.forEachIndexed { i, c -> if (i > 0 && (s.length - i) % 3 == 0) out.append(','); out.append(c) }
        return (if (n < 0) "-" else "") + out
    }
}
