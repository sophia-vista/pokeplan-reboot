package app.pokeplan.heal

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.math.abs
import kotlin.math.roundToInt

/** The metrics that get a small chart behind a pull-down (HEAL.md 2.4D, REP-064): the five insight views, then the readings that are a range or a number per day. */
enum class TrendView(val title: String, val unit: String, val kind: TrendKind, val insight: InsightView? = null) {
    HYDRATION("Drinks", "L", TrendKind.BARS, InsightView.HYDRATION),
    ACTIVITY("Active time", "min", TrendKind.BARS, InsightView.ACTIVITY),
    SLEEP("Sleep", "h", TrendKind.BARS, InsightView.SLEEP),
    STEPS("Steps", "steps", TrendKind.BARS, InsightView.STEPS),
    WEIGHT("Weight", "", TrendKind.LINE, InsightView.WEIGHT),
    HEART("Heart rate", "bpm", TrendKind.RANGE),
    SPO2("Blood oxygen", "%", TrendKind.RANGE),
    SKIN_TEMPERATURE("Skin temperature", "°C", TrendKind.RANGE),
    STRESS("Stress", "", TrendKind.LINE),
}

/** How a trend is drawn: columns from zero (a total), a line through the days (one reading), or a bar from the day's lowest to its highest reading. */
enum class TrendKind { BARS, LINE, RANGE }

/** One logged day of a trend: a single value has [low] equal to [high]. */
data class TrendDay(val day: LocalDate, val low: Double, val high: Double)

/**
 * The last [HealTrends.WINDOW] days of one metric, oldest first, for the small chart (HEAL.md 2.4D). [values] runs parallel to [days]: a day with nothing logged is null and is left
 * empty in the chart, never drawn as zero and never joined across (2.4A, 11.1). Derived in memory when the view opens; stored nowhere.
 */
data class Trend(val view: TrendView, val unit: String, val days: List<LocalDate>, val values: List<TrendDay?>) {
    val logged: List<TrendDay> get() = values.filterNotNull()
    val lowest: Double get() = logged.minOf { it.low }
    val highest: Double get() = logged.maxOf { it.high }

    /** The chart's text alternative (read whole by TalkBack): how many days it holds and the range, no judgement. */
    val summary: String
        get() = "${view.title}, last ${days.size} days: ${logged.size} logged, from ${label(lowest)} to ${label(highest)}"

    /** A number as the axis and the summary show it, with its unit. */
    fun label(v: Double): String {
        val n = when (view) {
            TrendView.STEPS, TrendView.ACTIVITY, TrendView.HEART, TrendView.SPO2, TrendView.STRESS -> v.roundToInt().toString()
            else -> { val t = (v * 10).roundToInt(); "${t / 10}.${abs(t % 10)}" }
        }
        return if (unit.isEmpty()) n else if (unit == "%" || unit == "°C") n + unit else "$n $unit"
    }
}

object HealTrends {
    const val WINDOW = 28
    /** Logged days below which no chart appears, and no placeholder (2.4A). *(tune)* */
    const val MIN_DAYS = 3

    /** The chart for [view], or null when it is hidden (insights off, metric hidden from Today) or fewer than [MIN_DAYS] days hold data. */
    fun of(view: TrendView, data: HealData, today: LocalDate): Trend? {
        view.insight?.let { if (HealInsights.hidden(it, data.settings)) return null }
        if (!data.settings.showInsights) return null
        val days = (WINDOW - 1 downTo 0).map { today.minus(DatePeriod(days = it)) }
        val unit = if (view == TrendView.WEIGHT) data.settings.weightUnit else view.unit
        val byDay: Map<LocalDate, TrendDay> = when (view) {
            TrendView.HYDRATION -> data.hydration.groupBy { it.day }.mapValues { (d, l) -> one(d, l.sumOf { it.ml } / 1000.0) }
            TrendView.ACTIVITY -> data.activities.groupBy { it.day }.mapValues { (d, l) -> one(d, l.sumOf { it.minutes }.toDouble()) }
            TrendView.SLEEP -> data.sleep.filter { it.minutes > 0 }.groupBy { it.day }.mapValues { (d, l) -> one(d, l.sumOf { it.minutes } / 60.0) }
            TrendView.STEPS -> data.steps.groupBy { it.day }.mapValues { (d, l) -> one(d, l.maxOf { it.steps }.toDouble()) }
            TrendView.WEIGHT -> data.measurements.filter { it.type == MeasureType.WEIGHT }.groupBy { it.day }
                .mapValues { (d, l) -> one(d, HealInsights.convert(l.maxByOrNull { it.atMillis }!!, unit)) }
            TrendView.HEART -> range(data, VitalType.HEART_RATE, VitalType.HEART_RATE_LOW, VitalType.HEART_RATE_HIGH)
            TrendView.SPO2 -> range(data, VitalType.SPO2, VitalType.SPO2_LOW, VitalType.SPO2_HIGH)
            TrendView.SKIN_TEMPERATURE -> range(data, VitalType.SKIN_TEMPERATURE, VitalType.SKIN_TEMPERATURE_LOW, VitalType.SKIN_TEMPERATURE_HIGH)
            TrendView.STRESS -> data.vitals.filter { it.type == VitalType.STRESS }.groupBy { it.day }.mapValues { (d, l) -> one(d, l.maxByOrNull { it.atMillis }!!.value) }
        }
        val values = days.map { byDay[it] }
        if (values.count { it != null } < MIN_DAYS) return null
        return Trend(view, unit, days, values)
    }

    private fun one(day: LocalDate, v: Double) = TrendDay(day, v, v)

    private fun range(data: HealData, vararg types: VitalType): Map<LocalDate, TrendDay> =
        data.vitals.filter { it.type in types }.groupBy { it.day }.mapValues { (d, l) -> TrendDay(d, l.minOf { it.value }, l.maxOf { it.value }) }

    /**
     * Sleep as a strip per calendar day (owner, 8 December 2026: "day by day charts, so i can see what part of the day i am asleep"; HEAL.md 2.4D): the minutes of each of the last
     * [days] days, newest first, that a night or nap covers. A night that crosses midnight is split across the two days it touches. A day with no sleep has no spans and is drawn empty
     * (it is not logged, never "zero hours"). Null when insights are off, Sleep is hidden from Today, or fewer than [MIN_DAYS] days in the window hold sleep.
     */
    fun sleepDays(data: HealData, today: LocalDate, zone: TimeZone, days: Int = HealInsights.WEEK): List<SleepDay>? {
        if (HealInsights.hidden(InsightView.SLEEP, data.settings)) return null
        val window = (0 until days).map { today.minus(DatePeriod(days = it)) }
        val spans = HashMap<LocalDate, MutableList<SleepSpan>>()
        for (r in data.sleep) {
            if (r.endMillis <= r.startMillis) continue
            val from = kotlinx.datetime.Instant.fromEpochMilliseconds(r.startMillis).toLocalDateTime(zone)
            val to = kotlinx.datetime.Instant.fromEpochMilliseconds(r.endMillis).toLocalDateTime(zone)
            var d = from.date
            while (d <= to.date) {
                val a = if (d == from.date) from.hour * 60 + from.minute else 0
                val b = if (d == to.date) to.hour * 60 + to.minute else MINUTES_IN_DAY
                if (b > a && d in window) spans.getOrPut(d) { ArrayList() }.add(SleepSpan(a, b))
                d = d.plus(DatePeriod(days = 1))
            }
        }
        if (spans.size < MIN_DAYS) return null
        return window.map { SleepDay(it, spans[it].orEmpty().sortedBy { s -> s.from }) }
    }

    const val MINUTES_IN_DAY = 24 * 60
}

/** Minutes of a day, from midnight, that one night or nap covers on that day: [from] up to [to] (at most 24 * 60). */
data class SleepSpan(val from: Int, val to: Int)

/** One calendar day of the sleep strips: the spans asleep, empty when nothing is logged for it. */
data class SleepDay(val day: LocalDate, val spans: List<SleepSpan>) {
    /** The row's text alternative: the clock times asleep, or "nothing logged". */
    val summary: String
        get() = if (spans.isEmpty()) "nothing logged" else "asleep " + spans.joinToString(", ") { clock(it.from) + " to " + clock(it.to) }

    private fun clock(minute: Int): String = (minute / 60).toString().padStart(2, '0') + ":" + (minute % 60).toString().padStart(2, '0')
}
