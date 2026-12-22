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

/**
 * One logged day of a trend: a single value has [low] equal to [high]. [parts] are the entries a total is made of (each drink, each session) so a column can show its pieces; empty
 * for a reading and for sleep, whose nights can overlap.
 */
data class TrendDay(val day: LocalDate, val low: Double, val high: Double, val parts: List<Double> = emptyList()) {
    /** The middle of the day's readings: the value itself for a single one. */
    val mid: Double get() = (low + high) / 2.0
}

/** Where the records behind a trend's window came from: how many were entered by hand, how many were imported, and how many of those were read from Huawei Health's screens. */
data class TrendSources(val manual: Int = 0, val imported: Int = 0, val huawei: Int = 0) {
    val total: Int get() = manual + imported

    /** One line under the chart saying where the data is from (HEAL.md 2.4E); the last read time is added by the screen. */
    val line: String
        get() = when {
            total == 0 -> ""
            imported == 0 -> "From your entries"
            manual == 0 && huawei == imported -> "From Huawei Health, read from its screens"
            manual == 0 -> "Imported from another app"
            else -> "$manual from your entries, $imported imported" + if (huawei > 0) " ($huawei from Huawei Health)" else ""
        }
}

/**
 * The last [HealTrends.WINDOW] days of one metric, oldest first, for the small chart (HEAL.md 2.4D). [values] runs parallel to [days]: a day with nothing logged is null and is left
 * empty in the chart, never drawn as zero and never joined across (2.4A, 11.1). Derived in memory when the view opens; stored nowhere.
 */
data class Trend(
    val view: TrendView,
    val unit: String,
    val days: List<LocalDate>,
    val values: List<TrendDay?>,
    /** The logged days of the period just before this window, as long as it (for the comparison line). */
    val before: List<TrendDay> = emptyList(),
    /** Weight only: the mean of the weigh-ins in the 7 days up to each day, null where fewer than two fall in them. A derived line, labelled as such. */
    val moving: List<Double?>? = null,
    /** Skin temperature only: the mean of this window's own days. The window's own average, not a medical baseline and not Huawei's. */
    val baseline: Double? = null,
    val sources: TrendSources = TrendSources(),
) {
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

    /** The shown number for one day: a single value, or "52 to 131 bpm" for a range. */
    fun valueLabel(d: TrendDay): String =
        if (d.low == d.high) label(d.high) else numberLabel(d.low) + " to " + label(d.high)

    /** A fact about the whole window, under the chart: an average of the days logged for a total, the readings for a line, the extremes for a range. Never a judgement. */
    val caption: String
        get() = if (logged.isEmpty()) "Nothing logged in these ${days.size} days" else when (view.kind) {
            TrendKind.BARS -> "Averaged ${label(logged.sumOf { it.high } / logged.size)} over the ${logged.size} ${if (logged.size == 1) "day" else "days"} logged"
            TrendKind.LINE -> "${logged.size} ${if (logged.size == 1) "reading" else "readings"}, from ${label(lowest)} to ${label(highest)}"
            TrendKind.RANGE -> "Lowest ${label(lowest)}, highest ${label(highest)}"
        }

    /** The average of a day-per-value trend, for the comparison with the period before. */
    private fun mean(l: List<TrendDay>): Double = l.sumOf { it.mid } / l.size

    /**
     * The window against the period just before it, as two facts and no verdict (HEAL.md 2.4E): what that period averaged and how many days stand behind it, and the difference.
     * A range shows the extremes of both. Null when fewer than [HealTrends.MIN_DAYS] days of either period are logged.
     */
    val comparison: String?
        get() {
            if (logged.size < HealTrends.MIN_DAYS || before.size < HealTrends.MIN_DAYS) return null
            val n = days.size
            val ago = "The $n days before"
            if (view.kind == TrendKind.RANGE) return "$ago: lowest ${label(before.minOf { it.low })}, highest ${label(before.maxOf { it.high })}"
            val now = mean(logged); val then = mean(before)
            val gap = now - then
            val shown = numberLabel(abs(gap))
            val tail = if (shown.toDouble() == 0.0) "the same" else label(abs(gap)) + if (gap > 0) " more" else " less"
            return "$ago averaged ${label(then)} over ${before.size} days logged; now $tail"
        }

    /** Skin temperature only: how a day's reading sits against this window's own average, as a fact ("0.3°C above your average for these 28 days"). Never a baseline, never core temperature. */
    fun versusAverage(d: TrendDay): String? {
        val b = baseline ?: return null
        val gap = d.mid - b
        val shown = numberLabel(abs(gap))
        val what = if (shown.toDouble() == 0.0) "level with" else label(abs(gap)) + if (gap > 0) " above" else " below"
        return "$what your average for these ${days.size} days"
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
    /** The month view, and the span that decides whether a chart exists at all. */
    const val WINDOW = 28
    /** The longest range (HEAL.md 2.4E): about three months. */
    const val LONG = 90
    /** Logged days below which no chart appears, and no placeholder (2.4A). *(tune)* */
    const val MIN_DAYS = 3
    /** The days a moving average looks back over, today included. */
    const val MOVING = 7

    /**
     * The chart for [view] over the last [shown] days (7, 28 or [LONG]), or null when it is hidden (insights off, metric hidden from Today) or fewer than [MIN_DAYS] days of the last
     * [WINDOW] hold data. The period just before the window is kept for the comparison line (2.4E).
     */
    fun of(view: TrendView, data: HealData, today: LocalDate, shown: Int = WINDOW): Trend? {
        view.insight?.let { if (HealInsights.hidden(it, data.settings)) return null }
        if (!data.settings.showInsights) return null
        val unit = if (view == TrendView.WEIGHT) data.settings.weightUnit else view.unit
        val span = shown.coerceIn(1, LONG)
        // Only the days the chart can read are grouped: the window, the comparison period before it and the moving average's lead-in.
        val from = today.minus(DatePeriod(days = maxOf(WINDOW, span * 2, span + MOVING)))
        val byDay: Map<LocalDate, TrendDay> = when (view) {
            TrendView.HYDRATION -> data.hydration.filter { it.day >= from }.groupBy { it.day }.mapValues { (d, l) -> TrendDay(d, l.sumOf { it.ml } / 1000.0, l.sumOf { it.ml } / 1000.0, l.map { it.ml / 1000.0 }) }
            TrendView.ACTIVITY -> data.activities.filter { it.day >= from }.groupBy { it.day }.mapValues { (d, l) -> TrendDay(d, l.sumOf { it.minutes }.toDouble(), l.sumOf { it.minutes }.toDouble(), l.map { it.minutes.toDouble() }) }
            TrendView.SLEEP -> data.sleep.filter { it.day >= from && it.minutes > 0 }.groupBy { it.day }.mapValues { (d, l) -> one(d, unionMinutes(l) / 60.0) }
            TrendView.STEPS -> data.steps.filter { it.day >= from }.groupBy { it.day }.mapValues { (d, l) -> one(d, l.maxOf { it.steps }.toDouble()) }
            TrendView.WEIGHT -> data.measurements.filter { it.day >= from && it.type == MeasureType.WEIGHT }.groupBy { it.day }
                .mapValues { (d, l) -> one(d, HealInsights.convert(l.maxByOrNull { it.atMillis }!!, unit)) }
            TrendView.HEART -> range(data, from, VitalType.HEART_RATE, VitalType.HEART_RATE_LOW, VitalType.HEART_RATE_HIGH)
            TrendView.SPO2 -> range(data, from, VitalType.SPO2, VitalType.SPO2_LOW, VitalType.SPO2_HIGH)
            TrendView.SKIN_TEMPERATURE -> range(data, from, VitalType.SKIN_TEMPERATURE, VitalType.SKIN_TEMPERATURE_LOW, VitalType.SKIN_TEMPERATURE_HIGH)
            TrendView.STRESS -> data.vitals.filter { it.day >= from && it.type == VitalType.STRESS }.groupBy { it.day }.mapValues { (d, l) -> one(d, l.maxByOrNull { it.atMillis }!!.value) }
        }
        fun back(n: Int) = today.minus(DatePeriod(days = n))
        // Whether a chart exists at all is decided on the last 28 days, so switching range never makes it vanish.
        if ((0 until WINDOW).count { back(it) in byDay } < MIN_DAYS) return null
        val days = (span - 1 downTo 0).map { back(it) }
        val values = days.map { byDay[it] }
        val before = (span until span * 2).mapNotNull { byDay[back(it)] }.reversed()
        val moving = if (view == TrendView.WEIGHT) days.map { d ->
            val inside = (0 until MOVING).mapNotNull { byDay[d.minus(DatePeriod(days = it))] }
            if (inside.size >= 2) inside.sumOf { it.high } / inside.size else null
        } else null
        val logged = values.filterNotNull()
        val baseline = if (view == TrendView.SKIN_TEMPERATURE && logged.size >= MIN_DAYS) logged.sumOf { it.mid } / logged.size else null
        return Trend(view, unit, days, values, before, moving, baseline, sourcesOf(view, data, days.first(), today))
    }

    /** How many of the records in the window were entered by hand, imported, and read from Huawei Health's screens. */
    private fun sourcesOf(view: TrendView, data: HealData, from: LocalDate, to: LocalDate): TrendSources {
        val all: List<Triple<LocalDate, SourceKind, Provenance?>> = when (view) {
            TrendView.HYDRATION -> data.hydration.map { Triple(it.day, it.source, it.provenance) }
            TrendView.ACTIVITY -> data.activities.map { Triple(it.day, it.source, it.provenance) }
            TrendView.SLEEP -> data.sleep.map { Triple(it.day, it.source, it.provenance) }
            TrendView.STEPS -> data.steps.map { Triple(it.day, it.source, it.provenance) }
            TrendView.WEIGHT -> data.measurements.filter { it.type == MeasureType.WEIGHT }.map { Triple(it.day, it.source, it.provenance) }
            TrendView.HEART, TrendView.SPO2, TrendView.SKIN_TEMPERATURE, TrendView.STRESS -> {
                val types = when (view) {
                    TrendView.HEART -> setOf(VitalType.HEART_RATE, VitalType.HEART_RATE_LOW, VitalType.HEART_RATE_HIGH)
                    TrendView.SPO2 -> setOf(VitalType.SPO2, VitalType.SPO2_LOW, VitalType.SPO2_HIGH)
                    TrendView.SKIN_TEMPERATURE -> setOf(VitalType.SKIN_TEMPERATURE, VitalType.SKIN_TEMPERATURE_LOW, VitalType.SKIN_TEMPERATURE_HIGH)
                    else -> setOf(VitalType.STRESS)
                }
                data.vitals.filter { it.type in types }.map { Triple(it.day, it.source, it.provenance) }
            }
        }
        val inside = all.filter { it.first in from..to }
        return TrendSources(
            manual = inside.count { it.second == SourceKind.MANUAL },
            imported = inside.count { it.second == SourceKind.IMPORTED },
            huawei = inside.count { it.second == SourceKind.IMPORTED && it.third?.provider == HealImport.PROVIDER_HUAWEI_SCREEN },
        )
    }

    /** One cycle: the day it began and how many days it lasted (HEAL.md 8.3, 2.4E). */
    data class Cycle(val start: LocalDate, val days: Int)

    /**
     * The cycle lengths worth a chart: every finished cycle (the next start is known), oldest first, last [limit] of them. History only: the cycle still running has no length, and
     * nothing is predicted (owner, 8 December 2026). Null when insights are off or fewer than two cycles are finished.
     */
    fun cycles(data: HealData, limit: Int = 12): List<Cycle>? {
        if (!data.settings.showInsights) return null
        val done = HealRules.cycleStarts(data.periods).filter { it.cycleDays != null }.map { Cycle(it.day, it.cycleDays!!) }
        return done.takeLast(limit).takeIf { it.size >= 2 }
    }

    /** A fact about the cycles shown: how many, the shortest to the longest, and the mean. No word that judges a length. */
    fun cycleCaption(c: List<Cycle>): String =
        "${c.size} finished cycles: ${c.minOf { it.days }} to ${c.maxOf { it.days }} days, averaging ${(c.sumOf { it.days }.toDouble() / c.size).roundToInt()}"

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

    private fun range(data: HealData, from: LocalDate, vararg types: VitalType): Map<LocalDate, TrendDay> =
        data.vitals.filter { it.day >= from && it.type in types }.groupBy { it.day }.mapValues { (d, l) -> TrendDay(d, l.minOf { it.value }, l.maxOf { it.value }) }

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
