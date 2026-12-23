package app.pokeplan.heal

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlin.math.abs
import kotlin.math.roundToInt

enum class InsightView { HYDRATION, ACTIVITY, SLEEP, STEPS, WEIGHT, FOOD }

object HealInsights {
    const val WEEK = 7
    const val MONTH = 28
    const val MIN_WATER_DAYS = 4
    const val MIN_ACTIVITY_DAYS = 3
    const val MIN_STEP_DAYS = 4
    const val MIN_SLEEP_NIGHTS = 4
    const val MIN_WEIGHTS = 3
    const val MIN_FOOD_DAYS = 4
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
            InsightView.FOOD -> food(data, today)
        }
    }

    fun hidden(view: InsightView, s: HealSettings): Boolean {
        if (!s.showInsights) return true
        return when (view) {
            InsightView.HYDRATION -> TodayMetric.WATER in s.todayHidden
            InsightView.ACTIVITY -> TodayMetric.ACTIVITY in s.todayHidden
            InsightView.SLEEP -> TodayMetric.SLEEP in s.todayHidden
            InsightView.STEPS -> false
            InsightView.WEIGHT -> !s.showMeasurementsOnToday || TodayMetric.WEIGHT in s.todayHidden
            InsightView.FOOD -> false
        }
    }

    private fun lastDays(today: LocalDate, count: Int, endingBefore: Int = 0): Set<LocalDate> =
        (endingBefore until endingBefore + count).map { today.minus(DatePeriod(days = it)) }.toSet()

    private fun notLogged(count: Int, noun: String = "day"): String =
        if (count <= 0) "" else " ($count ${noun}${if (count == 1) "" else "s"} not logged)"

    fun goal(view: InsightView, data: HealData, today: LocalDate, weekStart: DayOfWeek = DayOfWeek.MONDAY): String? {
        val kinds = when (view) {
            InsightView.HYDRATION -> listOf(GoalKind.DAILY_HYDRATION)
            InsightView.ACTIVITY -> listOf(GoalKind.WEEKLY_ACTIVE_MINUTES, GoalKind.WEEKLY_ACTIVE_DAYS, GoalKind.WEEKLY_WORKOUTS, GoalKind.DAILY_STEPS, GoalKind.WEEKLY_STRENGTH_DAYS)
            else -> return null
        }
        val g = data.goals.firstOrNull { it.status == GoalStatus.ACTIVE && it.kind in kinds && it.startDay <= today } ?: return null
        val done = HealRules.progress(g, data, today, weekStart).done ?: return null
        val span = if (g.kind == GoalKind.DAILY_HYDRATION || g.kind == GoalKind.DAILY_STEPS) "today" else "this week"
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

    fun food(data: HealData, today: LocalDate): String? {
        val days = lastDays(today, WEEK)
        val totals = data.meals.filter { it.day in days }.groupBy { it.day }.values.map { entries -> FoodRules.total(entries.map { it.total }) }
        fun average(n: Nutrient): Pair<Int, Int>? {
            val known = totals.filter { n !in it.incomplete }.mapNotNull { it.known[n] }
            return if (known.size < MIN_FOOD_DAYS) null else known.average().roundToInt() to known.size
        }
        val energy = average(Nutrient.KCAL)
        val protein = average(Nutrient.PROTEIN)
        fun days(count: Int) = "over the $count days you logged in the last $WEEK"
        fun kcal(x: Int) = "${thousands(x)} kcal"
        fun grams(x: Int) = "${thousands(x)} g protein"
        return when {
            energy != null && protein != null && energy.second == protein.second -> "Food averaged ${kcal(energy.first)} and ${grams(protein.first)} ${days(energy.second)}"
            energy != null -> "Food averaged ${kcal(energy.first)} ${days(energy.second)}"
            protein != null -> "Food averaged ${grams(protein.first)} ${days(protein.second)}"
            else -> null
        }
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
