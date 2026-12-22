package app.pokeplan.mint

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

object MintInsights {
    data class Recurring(val payee: String, val count: Int, val averageMinor: Long, val lastDay: LocalDate, val everyDays: Int)

    data class Change(val categoryId: String?, val nowMinor: Long, val beforeMinor: Long) {
        val differenceMinor: Long get() = nowMinor - beforeMinor
        val percent: Int? get() = if (beforeMinor <= 0) null else (differenceMinor * 100 / beforeMinor).toInt()
    }

    data class Merchant(val payee: String, val count: Int, val totalMinor: Long)

    data class Trend(val categoryId: String?, val nowMinor: Long, val beforeMinor: Long) {
        val differenceMinor: Long get() = nowMinor - beforeMinor
    }

    data class Forecast(val days: Int, val comingOutMinor: Long, val comingInMinor: Long, val usualSpendingMinor: Long) {
        val netMinor: Long get() = comingInMinor - comingOutMinor - usualSpendingMinor
    }

    private fun normalized(s: String) = s.trim().lowercase().replace(Regex("\\s+"), " ")

    private fun median(values: List<Long>): Long {
        if (values.isEmpty()) return 0
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 0) (sorted[mid - 1] + sorted[mid]) / 2 else sorted[mid]
    }

    fun recurring(data: MintData, today: LocalDate, months: Int = 6): List<Recurring> {
        val from = today.minus(DatePeriod(months = months.coerceIn(1, 24)))
        return data.transactions
            .filter { it.type == TxType.EXPENSE && it.status == TxStatus.POSTED && it.payee.isNotBlank() && it.day >= from }
            .groupBy { normalized(it.payee) }
            .mapNotNull { (payee, rows) ->
                if (rows.size < 3) return@mapNotNull null
                val sorted = rows.sortedBy { it.day }
                val amounts = sorted.map { it.amountMinor }
                val usual = median(amounts)
                if (usual <= 0 || amounts.any { it > usual + usual / 4 || it < usual - usual / 4 }) return@mapNotNull null
                val gaps = sorted.zipWithNext { a, b -> b.day.toEpochDays() - a.day.toEpochDays() }
                val averageGap = gaps.sum() / gaps.size
                if (averageGap !in 20L..40L) return@mapNotNull null
                Recurring(sorted.first().payee.trim(), sorted.size, usual, sorted.last().day, averageGap.toInt())
            }
            .sortedBy { it.lastDay }
    }

    fun changes(data: MintData, period: BudgetPeriod, today: LocalDate, weekStart: DayOfWeek = DayOfWeek.MONDAY, currency: String = data.settings.currency): List<Change> {
        val (from, end) = MintRules.periodOf(period, today, weekStart)
        val (beforeFrom, beforeEnd) = MintRules.periodOf(period, from.minus(DatePeriod(days = 1)), weekStart)
        val now = MintRules.spendingByCategory(data, from, end, currency).toMap()
        val before = MintRules.spendingByCategory(data, beforeFrom, beforeEnd, currency).toMap()
        return (now.keys + before.keys).map { id -> Change(id, now[id] ?: 0L, before[id] ?: 0L) }
            .filter { it.nowMinor != 0L || it.beforeMinor != 0L }
            .sortedByDescending { kotlin.math.abs(it.differenceMinor) }
    }

    fun merchants(data: MintData, today: LocalDate, months: Int = 3): List<Merchant> {
        val from = today.minus(DatePeriod(months = months.coerceIn(1, 24)))
        return data.transactions
            .filter { it.type == TxType.EXPENSE && it.status == TxStatus.POSTED && it.payee.isNotBlank() && it.day >= from }
            .groupBy { normalized(it.payee) }
            .map { (_, rows) -> Merchant(rows.first().payee.trim(), rows.size, rows.sumOf { it.amountMinor }) }
            .sortedByDescending { it.totalMinor }
            .take(5)
    }

    data class Share(val categoryId: String?, val percent: Int, val others: Boolean = false)

    fun shares(data: MintData, from: LocalDate, end: LocalDate, currency: String = data.settings.currency, top: Int = 3): List<Share> {
        val rows = MintRules.spendingByCategory(data, from, end, currency).filter { it.second > 0 }.sortedByDescending { it.second }
        val total = rows.sumOf { it.second }
        if (total <= 0) return emptyList()
        val lead = rows.take(top).map { (id, minor) -> Share(id, ((minor * 100 + total / 2) / total).toInt()) }
        if (rows.size <= top) return lead.mapIndexed { i, s -> if (i == 0) s.copy(percent = 100 - lead.drop(1).sumOf { it.percent }) else s }
        return lead + Share(null, (100 - lead.sumOf { it.percent }).coerceAtLeast(0), others = true)
    }

    fun trends(data: MintData, today: LocalDate, months: Int = 3, currency: String = data.settings.currency): List<Trend> {
        val (from, end) = MintRules.periodOf(BudgetPeriod.MONTHLY, today)
        val (beforeFrom, beforeEnd) = MintRules.periodOf(BudgetPeriod.MONTHLY, from.minus(DatePeriod(days = 1)))
        val now = MintRules.spendingByCategory(data, from, end, currency).toMap()
        val before = MintRules.spendingByCategory(data, beforeFrom, beforeEnd, currency).toMap()
        return now.keys.map { id -> Trend(id, now[id] ?: 0L, before[id] ?: 0L) }.sortedByDescending { it.nowMinor }.take(6)
    }

    fun forecast(data: MintData, today: LocalDate, days: Int = 30, currency: String = data.settings.currency): Forecast {
        val window = days.coerceIn(1, 365)
        val bills = MintRules.upcoming(data, today, window).filter { !it.bill.income }
        val comingOut = bills.sumOf { it.remainingMinor ?: it.bill.expectedMinor ?: 0L } +
            Installments.dueWithin(data, currency, today, window).first +
            CardCycles.dueWithin(data, today, window).sumOf { (_, c) -> c.remainingMinor }
        val comingIn = MintRules.upcoming(data, today, window).filter { it.bill.income }
            .sumOf { it.remainingMinor ?: it.bill.expectedMinor ?: 0L }
        val usual = usualDailySpending(data, today, currency) * window
        return Forecast(window, comingOut, comingIn, usual)
    }

    fun usualDailySpending(data: MintData, today: LocalDate, currency: String = data.settings.currency): Long {
        val from = today.minus(DatePeriod(days = 90))
        val total = data.transactions.filter {
            it.status == TxStatus.POSTED && it.currency == currency && it.day > from && it.day <= today &&
                it.type in setOf(TxType.EXPENSE, TxType.FEE, TxType.REFUND) && it.iou.not()
        }.sumOf { t -> when (t.type) { TxType.REFUND -> -t.amountMinor; else -> t.amountMinor } }
        return (total.coerceAtLeast(0) / 90)
    }

    fun availableLines(data: MintData, currency: String, today: LocalDate, days: Int): List<String> {
        val available = MintRules.available(data, currency, today, days)
        val hidden = data.settings.hideValues
        return buildList {
            add("Money in the wallets and banks: " + Money.format(available.liquidMinor, currency, hidden))
            if (available.billsCount > 0) add("Less the bills due in $days days: " + Money.format(available.billsMinor, currency, hidden) + " (" + available.billsCount + ")")
            if (available.installmentsCount > 0) add("Less installments due: " + Money.format(available.installmentsMinor, currency, hidden) + " (" + available.installmentsCount + ")")
            add("Available: " + Money.format(available.availableMinor, currency, hidden))
            add("It counts what is posted, not a bank balance, and it never promises the money is there.")
        }
    }
}
