package app.pokeplan.heal

import app.pokeplan.kit.DisplayFormat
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
    MEASURE("Measurement", "", TrendKind.LINE, defaultDays = 28),
}

enum class TrendKind { BARS, LINE, RANGE }

data class TrendDay(val day: LocalDate, val low: Double, val high: Double, val parts: List<Double> = emptyList()) {
    val mid: Double get() = (low + high) / 2.0
}

data class TrendSources(val manual: Int = 0, val imported: Int = 0, val huawei: Int = 0) {
    val total: Int get() = manual + imported

    val line: String
        get() = when {
            total == 0 -> ""
            imported == 0 -> "From your entries"
            manual == 0 && huawei == imported -> "From Huawei Health, read from its screens"
            manual == 0 -> "Imported from another app"
            else -> "$manual from your entries, $imported imported" + if (huawei > 0) " ($huawei from Huawei Health)" else ""
        }
}

data class Trend(
    val view: TrendView,
    val unit: String,
    val days: List<LocalDate>,
    val values: List<TrendDay?>,
    val before: List<TrendDay> = emptyList(),
    val moving: List<Double?>? = null,
    val baseline: Double? = null,
    val sources: TrendSources = TrendSources(),
    val name: String = view.title,
) {
    val logged: List<TrendDay> get() = values.filterNotNull()
    val lowest: Double get() = logged.minOf { it.low }
    val highest: Double get() = logged.maxOf { it.high }

    val lastIndex: Int? get() = values.indexOfLast { it != null }.takeIf { it >= 0 }

    val axisLow: Double get() = if (view.kind == TrendKind.BARS || logged.isEmpty()) 0.0 else lowest - pad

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

    fun valueLabel(d: TrendDay): String =
        if (d.low == d.high) label(d.high) else numberLabel(d.low) + " to " + label(d.high)

    val caption: String
        get() = if (logged.isEmpty()) "Nothing logged in these ${days.size} days" else when (view.kind) {
            TrendKind.BARS -> "Averaged ${label(logged.sumOf { it.high } / logged.size)} over the ${logged.size} ${if (logged.size == 1) "day" else "days"} logged"
            TrendKind.LINE -> "${logged.size} ${if (logged.size == 1) "reading" else "readings"}, from ${label(lowest)} to ${label(highest)}"
            TrendKind.RANGE -> "Lowest ${label(lowest)}, highest ${label(highest)}"
        }

    private fun mean(l: List<TrendDay>): Double = l.sumOf { it.mid } / l.size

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

    fun versusAverage(d: TrendDay): String? {
        val b = baseline ?: return null
        val gap = d.mid - b
        val shown = numberLabel(abs(gap))
        val what = if (shown.toDouble() == 0.0) "level with" else label(abs(gap)) + if (gap > 0) " above" else " below"
        return "$what your average for these ${days.size} days"
    }

    val summary: String
        get() = if (logged.isEmpty()) "$name, last ${days.size} days: nothing logged"
        else "$name, last ${days.size} days: ${logged.size} logged, from ${label(lowest)} to ${label(highest)}"

    fun label(v: Double): String {
        val n = numberLabel(v)
        return if (unit.isEmpty()) n else if (unit == "%" || unit == "°C" || unit == "°F") n + unit else "$n $unit"
    }

    fun numberLabel(v: Double): String = when (view) {
        TrendView.STEPS, TrendView.ACTIVITY, TrendView.HEART, TrendView.SPO2, TrendView.STRESS -> v.roundToInt().toString()
        else -> { val t = (v * 10).roundToInt(); "${t / 10}.${abs(t % 10)}" }
    }
}

object HealTrends {
    const val WINDOW = 28
    const val LONG = 90
    const val MIN_DAYS = 3
    const val MOVING = 7

    fun of(view: TrendView, data: HealData, today: LocalDate, shown: Int = WINDOW, fahrenheit: Boolean = false): Trend? {
        view.insight?.let { if (HealInsights.hidden(it, data.settings)) return null }
        val inFahrenheit = fahrenheit && view == TrendView.SKIN_TEMPERATURE
        val unit = when {
            view == TrendView.WEIGHT -> data.settings.weightUnit
            inFahrenheit -> "°F"
            else -> view.unit
        }
        val span = shown.coerceIn(1, LONG)
        val from = earliest(today, span)
        val stored: Map<LocalDate, TrendDay> = when (view) {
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
            TrendView.MEASURE -> return null
        }
        val byDay = if (!inFahrenheit) stored else stored.mapValues { (d, v) -> TrendDay(d, HealUnits.fahrenheit(v.low), HealUnits.fahrenheit(v.high), v.parts.map { HealUnits.fahrenheit(it) }) }
        fun back(n: Int) = today.minus(DatePeriod(days = n))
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
            TrendView.MEASURE -> emptyList()
        }
        return counted(all, from, to)
    }

    private fun counted(all: List<Triple<LocalDate, SourceKind, Provenance?>>, from: LocalDate, to: LocalDate): TrendSources {
        val inside = all.filter { it.first in from..to }
        return TrendSources(
            manual = inside.count { it.second == SourceKind.MANUAL },
            imported = inside.count { it.second == SourceKind.IMPORTED },
            huawei = inside.count { it.second == SourceKind.IMPORTED && it.third?.provider == HealImport.PROVIDER_HUAWEI_SCREEN },
        )
    }

    fun measures(type: MeasureType, data: HealData, today: LocalDate, shown: Int = WINDOW): List<Trend> {
        if (type == MeasureType.WEIGHT) return listOfNotNull(of(TrendView.WEIGHT, data, today, shown))
        val span = shown.coerceIn(1, LONG)
        val from = earliest(today, span)
        fun back(n: Int) = today.minus(DatePeriod(days = n))
        val newestFirst = data.measurements.filter { it.type == type && it.day >= from }.sortedByDescending { it.atMillis }
        return newestFirst.groupBy { if (type == MeasureType.OTHER) it.label.trim().lowercase() else "" }.values.flatMap { sameThing ->
            var left = sameThing
            val out = ArrayList<Trend>()
            while (left.isNotEmpty()) {
                val latest = left.first()
                val (fits, rest) = left.partition { HealUnits.convert(it.value, it.unit, latest.unit) != null }
                left = rest
                val byDay = fits.groupBy { it.day }.mapValues { (d, l) -> one(d, HealUnits.convert(l.first().value, l.first().unit, latest.unit)!!) }
                if ((0 until WINDOW).count { back(it) in byDay } < MIN_DAYS) continue
                val days = (span - 1 downTo 0).map { back(it) }
                out += Trend(
                    view = TrendView.MEASURE,
                    unit = latest.unit,
                    days = days,
                    values = days.map { byDay[it] },
                    before = (span until span * 2).mapNotNull { byDay[back(it)] }.reversed(),
                    sources = counted(fits.map { Triple(it.day, it.source, it.provenance) }, days.first(), today),
                    name = if (type == MeasureType.OTHER) latest.label.trim().ifEmpty { type.label } else type.label,
                )
            }
            out
        }
    }

    private fun earliest(today: LocalDate, span: Int): LocalDate = today.minus(DatePeriod(days = maxOf(WINDOW, span * 2, span + MOVING)))

    data class Cycle(val start: LocalDate, val days: Int)

    fun cycles(data: HealData, limit: Int = 12): List<Cycle>? {
        val done = HealRules.cycleStarts(data.periods).filter { it.cycleDays != null }.map { Cycle(it.day, it.cycleDays!!) }
        return done.takeLast(limit).takeIf { it.size >= 2 }
    }

    fun cycleCaption(c: List<Cycle>): String =
        "${c.size} finished cycles: ${c.minOf { it.days }} to ${c.maxOf { it.days }} days, averaging ${(c.sumOf { it.days }.toDouble() / c.size).roundToInt()}"

    private fun one(day: LocalDate, v: Double) = TrendDay(day, v, v)

    fun unionMinutes(nights: List<SleepRecord>): Int {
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

data class SleepSpan(val from: Int, val to: Int)

data class SleepDay(val day: LocalDate, val spans: List<SleepSpan>) {
    fun summary(format: DisplayFormat): String =
        if (spans.isEmpty()) "nothing logged" else "asleep " + spans.joinToString(", ") { clock(it.from, format) + " to " + clock(it.to, format) }

    private fun clock(minute: Int, format: DisplayFormat): String =
        if (!format.hour12 && minute == HealTrends.MINUTES_IN_DAY) "24:00" else format.minuteOfDay(minute)
}
