package app.pokeplan.heal

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

/** The metrics that get a small chart behind a pull-down (HEAL.md 2.4D, REP-064): the five insight views, then the readings that are a range or a number per day. */
enum class TrendView(val title: String, val unit: String, val kind: TrendKind, val insight: InsightView? = null, val defaultDays: Int = 7) {
    HYDRATION("Drinks", "L", TrendKind.BARS, InsightView.HYDRATION),
    ACTIVITY("Active time", "min", TrendKind.BARS, InsightView.ACTIVITY),
    SLEEP("Hours asleep", "h", TrendKind.BARS, InsightView.SLEEP),
    STEPS("Steps", "steps", TrendKind.BARS, InsightView.STEPS),
    WEIGHT("Weight", "", TrendKind.LINE, InsightView.WEIGHT, defaultDays = 28),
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

    /** The index of the newest logged day, or null when the window holds none (a short window can be empty while the 28 days are not). */
    val lastIndex: Int? get() = values.indexOfLast { it != null }.takeIf { it >= 0 }

    /** The chart's lowest edge: zero for columns (a total), a little under the lowest reading for a line or a range. */
    val axisLow: Double get() = if (view.kind == TrendKind.BARS || logged.isEmpty()) 0.0 else lowest - pad

    /** The chart's top edge: the next round number above the highest total, or a little over the highest reading. Never below a sliver, so an all-equal window still draws. */
    val axisHigh: Double
        get() = when {
            logged.isEmpty() -> 1.0
            view.kind == TrendKind.BARS -> roundUp(highest)
            else -> highest + pad
        }

    private val pad: Double get() = ((highest - lowest).takeIf { it > 0 } ?: maxOf(1.0, abs(highest) * 0.05)) * 0.12

    private fun roundUp(v: Double): Double {
        if (v <= 0) return 1.0
        val scale = 10.0.pow(floor(log10(v)))
        return listOf(1.0, 1.2, 1.5, 2.0, 2.5, 3.0, 4.0, 5.0, 6.0, 8.0, 10.0).map { it * scale }.first { it >= v - 1e-9 }
    }

    /** The shown number for one day: a single value, or "52–131 bpm" for a range. */
    fun valueLabel(d: TrendDay): String =
        if (d.low == d.high) label(d.high) else numberLabel(d.low) + "\u2013" + label(d.high)

    /** A fact about the whole window, under the chart: an average of the days logged for a total, the readings for a line, the extremes for a range. Never a judgement. */
    val caption: String
        get() = if (logged.isEmpty()) "Nothing logged in these ${days.size} days" else when (view.kind) {
            TrendKind.BARS -> "Averaged ${label(logged.sumOf { it.high } / logged.size)} over the ${logged.size} ${if (logged.size == 1) "day" else "days"} logged"
            TrendKind.LINE -> "${logged.size} ${if (logged.size == 1) "reading" else "readings"}, from ${label(lowest)} to ${label(highest)}"
            TrendKind.RANGE -> "Lowest ${label(lowest)}, highest ${label(highest)}"
        }

    /** The chart's text alternative (read whole by TalkBack): how many days it holds and the range, no judgement. */
    val summary: String
        get() = if (logged.isEmpty()) "${view.title}, last ${days.size} days: nothing logged"
        else "${view.title}, last ${days.size} days: ${logged.size} logged, from ${label(lowest)} to ${label(highest)}"

    /** A number as the axis and the summary show it, with its unit. */
    fun label(v: Double): String {
        val n = numberLabel(v)
        return if (unit.isEmpty()) n else if (unit == "%" || unit == "°C") n + unit else "$n $unit"
    }

    /** The number alone, whole for counts and one decimal for the rest. */
    fun numberLabel(v: Double): String = when (view) {
        TrendView.STEPS, TrendView.ACTIVITY, TrendView.HEART, TrendView.SPO2, TrendView.STRESS -> v.roundToInt().toString()
        else -> { val t = (v * 10).roundToInt(); "${t / 10}.${abs(t % 10)}" }
    }
}

object HealTrends {
    const val WINDOW = 28
    /** Logged days below which no chart appears, and no placeholder (2.4A). *(tune)* */
    const val MIN_DAYS = 3

    /** The chart for [view], or null when it is hidden (insights off, metric hidden from Today) or fewer than [MIN_DAYS] days hold data. */
    fun of(view: TrendView, data: HealData, today: LocalDate, shown: Int = WINDOW): Trend? {
        view.insight?.let { if (HealInsights.hidden(it, data.settings)) return null }
        if (!data.settings.showInsights) return null
        val days = (WINDOW - 1 downTo 0).map { today.minus(DatePeriod(days = it)) }
        val unit = if (view == TrendView.WEIGHT) data.settings.weightUnit else view.unit
        val byDay: Map<LocalDate, TrendDay> = when (view) {
            TrendView.HYDRATION -> data.hydration.groupBy { it.day }.mapValues { (d, l) -> one(d, l.sumOf { it.ml } / 1000.0) }
            TrendView.ACTIVITY -> data.activities.groupBy { it.day }.mapValues { (d, l) -> one(d, l.sumOf { it.minutes }.toDouble()) }
            TrendView.SLEEP -> data.sleep.filter { it.minutes > 0 }.groupBy { it.day }.mapValues { (d, l) -> one(d, unionMinutes(l) / 60.0) }
            TrendView.STEPS -> data.steps.groupBy { it.day }.mapValues { (d, l) -> one(d, l.maxOf { it.steps }.toDouble()) }
            TrendView.WEIGHT -> data.measurements.filter { it.type == MeasureType.WEIGHT }.groupBy { it.day }
                .mapValues { (d, l) -> one(d, HealInsights.convert(l.maxByOrNull { it.atMillis }!!, unit)) }
            TrendView.HEART -> range(data, VitalType.HEART_RATE, VitalType.HEART_RATE_LOW, VitalType.HEART_RATE_HIGH)
            TrendView.SPO2 -> range(data, VitalType.SPO2, VitalType.SPO2_LOW, VitalType.SPO2_HIGH)
            TrendView.SKIN_TEMPERATURE -> range(data, VitalType.SKIN_TEMPERATURE, VitalType.SKIN_TEMPERATURE_LOW, VitalType.SKIN_TEMPERATURE_HIGH)
            TrendView.STRESS -> data.vitals.filter { it.type == VitalType.STRESS }.groupBy { it.day }.mapValues { (d, l) -> one(d, l.maxByOrNull { it.atMillis }!!.value) }
        }
        val values = days.map { byDay[it] }
        // Whether a chart exists at all is decided on the whole 28 days, so switching to 7 days never makes it vanish.
        if (values.count { it != null } < MIN_DAYS) return null
        return Trend(view, unit, days.takeLast(shown), values.takeLast(shown))
    }

    private fun one(day: LocalDate, v: Double) = TrendDay(day, v, v)

    /** The minutes covered by [nights] with overlaps counted once (a manual night and an imported one for the same sleep are one night's sleep). */
    private fun unionMinutes(nights: List<SleepRecord>): Int {
        var total = 0L
        var end = Long.MIN_VALUE
        for (n in nights.sortedBy { it.startMillis }) {
            val from = maxOf(n.startMillis, end)
            if (n.endMillis > from) total += n.endMillis - from
            end = maxOf(end, n.endMillis)
        }
        return (total / 60_000L).toInt()
    }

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
        return window.map { SleepDay(it, merged(spans[it].orEmpty())) }
    }

    /** Spans in time order with any that overlap or touch joined, so a day's strip and its total never count one hour twice. */
    private fun merged(spans: List<SleepSpan>): List<SleepSpan> {
        val out = ArrayList<SleepSpan>()
        for (sp in spans.sortedBy { it.from }) {
            val last = out.lastOrNull()
            if (last != null && sp.from <= last.to) out[out.size - 1] = SleepSpan(last.from, maxOf(last.to, sp.to)) else out += sp
        }
        return out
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
