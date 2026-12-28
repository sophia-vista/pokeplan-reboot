package app.pokeplan.mint

import app.pokeplan.kit.Periods
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

enum class TrendSpan(val label: String, val count: Int, val weekly: Boolean) {
    WEEKS("8 weeks", 8, true),
    HALF_YEAR("6 months", 6, false),
    YEAR("12 months", 12, false),
}

data class TrendPeriod(val from: LocalDate, val endExclusive: LocalDate, val recorded: Boolean, val running: Boolean, val beginning: Boolean) {
    val whole: Boolean get() = recorded && !running && !beginning
    val lastDay: LocalDate get() = endExclusive.minus(1, DateTimeUnit.DAY)
}

data class FlowPoint(val period: TrendPeriod, val inMinor: Long, val spentMinor: Long) {
    val differenceMinor: Long get() = inMinor - spentMinor
}

data class CategoryTrend(val categoryId: String?, val spentMinor: List<Long?>, val usualMinor: Long?) {
    val totalMinor: Long get() = spentMinor.sumOf { it ?: 0L }
    val nowMinor: Long get() = spentMinor.lastOrNull() ?: 0L
}

data class NetPoint(
    val period: TrendPeriod, val netMinor: Long?, val addedMinor: Long = 0, val addedCount: Int = 0, val leftMinor: Long = 0, val leftCount: Int = 0,
)

data class NetTrend(val points: List<NetPoint>) {
    val first: NetPoint? get() = points.firstOrNull { it.netMinor != null }
    val changeMinor: Long? get() = first?.let { start -> if (start === points.last()) null else points.last().netMinor?.minus(start.netMinor ?: 0L) }
    val addedMinor: Long get() = points.sumOf { it.addedMinor }
    val addedCount: Int get() = points.sumOf { it.addedCount }
    val leftMinor: Long get() = points.sumOf { it.leftMinor }
    val leftCount: Int get() = points.sumOf { it.leftCount }
}

data class SameDaysBefore(val through: LocalDate, val spentMinor: Long)

data class TrendAxis(val lowMinor: Long, val highMinor: Long)

object MintTrends {
    const val USUAL_NEEDS = 2
    private const val LATE_START_DAYS = 7

    private fun counted(t: Transaction) = t.status == TxStatus.POSTED || (t.iou && t.status == TxStatus.PENDING)

    fun periods(data: MintData, span: TrendSpan, today: LocalDate, weekStart: DayOfWeek = DayOfWeek.MONDAY, currency: String = data.settings.currency): List<TrendPeriod> {
        val unit = if (span.weekly) DateTimeUnit.WEEK else DateTimeUnit.MONTH
        val current = if (span.weekly) Periods.weekStartOf(today, weekStart) else Periods.monthStart(today)
        val days = data.transactions.filter { counted(it) && it.currency == currency }.map { it.day }
        val firstDay = days.minOrNull()
        return List(span.count) { i ->
            val from = current.minus(span.count - 1 - i, unit)
            val end = from.plus(1, unit)
            val late = from.plus(if (span.weekly) 1 else LATE_START_DAYS, DateTimeUnit.DAY)
            TrendPeriod(from, end, days.any { it >= from && it < end }, from == current, firstDay != null && firstDay >= late && firstDay < end)
        }
    }

    fun opening(data: MintData, today: LocalDate, weekStart: DayOfWeek = DayOfWeek.MONDAY, currency: String = data.settings.currency): TrendSpan =
        if (periods(data, TrendSpan.HALF_YEAR, today, weekStart, currency).any { it.whole }) TrendSpan.HALF_YEAR else TrendSpan.WEEKS

    fun flow(data: MintData, periods: List<TrendPeriod>, currency: String = data.settings.currency): List<FlowPoint> =
        periods.map { FlowPoint(it, MintRules.earned(data, it.from, it.endExclusive, currency), MintRules.spent(data, it.from, it.endExclusive, currency)) }

    fun usualDifference(points: List<FlowPoint>): Long? = usual(points.filter { it.period.whole }.map { it.differenceMinor })

    fun categories(data: MintData, periods: List<TrendPeriod>, currency: String = data.settings.currency): List<CategoryTrend> {
        val byPeriod = periods.map { p -> if (p.recorded) MintRules.spendingByCategory(data, p.from, p.endExclusive, currency).toMap() else null }
        return byPeriod.flatMapTo(linkedSetOf()) { it?.keys.orEmpty() }.map { id ->
            val spent = byPeriod.map { period -> period?.let { it[id] ?: 0L } }
            CategoryTrend(id, spent, usual(periods.indices.filter { periods[it].whole }.map { spent[it] ?: 0L }))
        }.sortedByDescending { it.totalMinor }
    }

    fun sameDaysBefore(data: MintData, periods: List<TrendPeriod>, today: LocalDate, categoryId: String?, currency: String = data.settings.currency): SameDaysBefore? {
        val now = periods.lastOrNull()?.takeIf { it.running } ?: return null
        val before = periods.getOrNull(periods.size - 2)?.takeIf { it.whole } ?: return null
        val through = minOf(before.from.plus((today.toEpochDays() - now.from.toEpochDays()).toInt(), DateTimeUnit.DAY), before.lastDay)
        val spent = MintRules.spendingByCategory(data, before.from, through.plus(1, DateTimeUnit.DAY), currency).firstOrNull { it.first == categoryId }?.second ?: 0L
        return SameDaysBefore(through, spent)
    }

    fun net(data: MintData, periods: List<TrendPeriod>, today: LocalDate, currency: String = data.settings.currency): NetTrend {
        val mine = data.accounts.filter { it.currency == currency && !it.hideFromTotal }
        val known = mine.associate { it.id to knownDays(data, it) }
        var previous: Pair<LocalDate, Set<String>>? = null
        return NetTrend(periods.map { period ->
            val day = if (period.running) today else period.lastDay
            val holding = mine.filter { a ->
                if (period.running) a.status == AccountStatus.ACTIVE
                else known.getValue(a.id).let { it.start <= day && (a.status == AccountStatus.ACTIVE || it.endInclusive >= period.from) }
            }
            val seen = period.running || period.recorded || mine.any { it.openingDay >= period.from && it.openingDay <= day }
            if (holding.isEmpty() || !seen) return@map NetPoint(period, null)
            val ids = holding.mapTo(mutableSetOf()) { it.id }
            val at = if (period.running) data else asOf(data, day, ids)
            val before = previous
            previous = day to ids
            val net = MintRules.netPosition(at, day)[currency] ?: 0L
            if (before == null) return@map NetPoint(period, net)
            val (then, held) = before
            val added = holding.filter { it.id !in held && it.openingMinor != 0L }
            val gone = asOf(data, then, held - ids)
            NetPoint(
                period, net,
                added.sumOf { if (it.type.liability) -OverviewCounts.liabilityCounted(at, it, it.openingMinor, day) else it.openingMinor }, added.size,
                MintRules.netPosition(gone, then)[currency] ?: 0L, MintRules.balances(gone).count { it.postedMinor != 0L },
            )
        })
    }

    private fun knownDays(data: MintData, account: FinancialAccount): ClosedRange<LocalDate> {
        var from = account.openingDay
        var to = account.openingDay
        for (t in data.transactions) {
            if (t.status != TxStatus.POSTED || (t.accountId != account.id && t.toAccountId != account.id)) continue
            if (t.day < from) from = t.day
            if (t.day > to) to = t.day
        }
        return from..to
    }

    private fun asOf(data: MintData, day: LocalDate, accountIds: Set<String>): MintData = data.copy(
        accounts = data.accounts.filter { it.id in accountIds }.map { if (it.status == AccountStatus.ACTIVE) it else it.copy(status = AccountStatus.ACTIVE) },
        transactions = data.transactions.filter { it.day <= day },
        plans = data.plans.filter { it.startDay <= day },
    )

    private fun usual(values: List<Long>): Long? = if (values.size < USUAL_NEEDS) null else values.sum() / values.size

    fun axis(values: List<Long>, fromZero: Boolean): TrendAxis {
        val low = minOf(values.minOrNull() ?: 0L, if (fromZero) 0L else Long.MAX_VALUE)
        val high = maxOf(values.maxOrNull() ?: 0L, if (fromZero) 0L else Long.MIN_VALUE)
        var step = 100L
        while (true) {
            for (nice in listOf(step, step * 2, step * 5 / 2, step * 5)) {
                val base = low.floorDiv(nice) * nice
                if (base + nice * 2 >= high) return TrendAxis(base, base + nice * 2)
            }
            step *= 10
        }
    }

    fun axisLabel(minor: Long, axis: TrendAxis, currency: String): String {
        val unit = Money.minorPerUnit(currency)
        val whole = minor / unit
        val top = maxOf(kotlin.math.abs(axis.lowMinor), kotlin.math.abs(axis.highMinor)) / unit
        val (size, letter) = when {
            top >= 1_000_000 -> 1_000_000L to "M"
            top >= 10_000 -> 1_000L to "K"
            else -> 1L to ""
        }
        if (whole == 0L) return "0"
        val sign = if (whole < 0) "-" else ""
        val abs = kotlin.math.abs(whole)
        if (size == 1L) return sign + abs.toString().reversed().chunked(3).joinToString(",").reversed()
        val part = (abs % size * 100 / size).toString().padStart(2, '0').trimEnd('0')
        return sign + (abs / size) + (if (part.isEmpty()) "" else ".$part") + letter
    }
}
