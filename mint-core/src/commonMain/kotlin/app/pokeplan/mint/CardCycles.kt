package app.pokeplan.mint

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

object CardCycles {
    enum class State(val label: String) { UPCOMING("Upcoming"), DUE("Due today"), OVERDUE("Overdue"), PARTLY_PAID("Partly paid"), PAID("Paid") }

    data class Cycle(
        val statementDay: LocalDate,
        val dueDay: LocalDate,
        val billedMinor: Long,
        val paidMinor: Long,
        val minimumMinor: Long,
        val statementId: String?,
    ) {
        val remainingMinor: Long get() = (billedMinor - paidMinor).coerceAtLeast(0)

        fun state(today: LocalDate): State = when {
            remainingMinor == 0L -> State.PAID
            today > dueDay -> State.OVERDUE
            paidMinor > 0 -> State.PARTLY_PAID
            today == dueDay -> State.DUE
            else -> State.UPCOMING
        }
    }

    fun applies(account: FinancialAccount): Boolean =
        Installments.allowedFor(account.type) && account.statementDay in 1..31 && account.dueDay in 1..31

    private fun inMonth(year: Int, month: Int, day: Int): LocalDate {
        val last = LocalDate(year, month, 1).plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1)).dayOfMonth
        return LocalDate(year, month, minOf(day, last))
    }

    private fun onOrBefore(day: Int, date: LocalDate): LocalDate {
        val here = inMonth(date.year, date.monthNumber, day)
        return if (here <= date) here else {
            val previous = LocalDate(date.year, date.monthNumber, 1).minus(DatePeriod(months = 1))
            inMonth(previous.year, previous.monthNumber, day)
        }
    }

    private fun after(day: Int, date: LocalDate): LocalDate {
        val next = date.plus(DatePeriod(days = 1))
        val here = inMonth(next.year, next.monthNumber, day)
        return if (here >= next) here else {
            val following = LocalDate(next.year, next.monthNumber, 1).plus(DatePeriod(months = 1))
            inMonth(following.year, following.monthNumber, day)
        }
    }

    private fun cycle(data: MintData, account: FinancialAccount, close: LocalDate, today: LocalDate): Cycle {
        val due = after(account.dueDay, close)
        val statement = data.creditStatements.filter { it.accountId == account.id && it.dueDay == due }.maxByOrNull { it.statementDay }
        val billed = statement?.statementBalanceMinor ?: owedAtClose(data, account, close, due)
        val billedOn = statement?.statementDay ?: close
        val paid = data.transactions.filter {
            it.status == TxStatus.POSTED && it.type == TxType.TRANSFER && it.toAccountId == account.id && it.day > billedOn && it.day <= today
        }.sumOf { it.amountMinor }
        return Cycle(close, due, billed, paid, statement?.minimumPaymentMinor ?: 0, statement?.id)
    }

    private fun owedAtClose(data: MintData, account: FinancialAccount, close: LocalDate, due: LocalDate): Long {
        val atClose = data.copy(transactions = data.transactions.filter { it.day <= close })
        return (MintRules.balance(atClose, account).postedMinor - notYetBilled(atClose, account, close, due)).coerceAtLeast(0)
    }

    private fun notYetBilled(atClose: MintData, account: FinancialAccount, close: LocalDate, due: LocalDate): Long {
        val posted = atClose.transactions.filter { it.status == TxStatus.POSTED }.mapTo(HashSet()) { it.id }
        val plans = atClose.plans.filter { it.accountId == account.id && (it.purchaseTxId == null || it.purchaseTxId in posted) }
        return Installments.views(atClose, close, plans).sumOf { view ->
            view.installments.filter { it.dueDay > due }.sumOf { it.postedRemainingMinor }
        }
    }

    fun current(data: MintData, account: FinancialAccount, today: LocalDate): Cycle? {
        if (!applies(account)) return null
        val close = onOrBefore(account.statementDay, today)
        if (close < account.openingDay) return null
        return cycle(data, account, close, today)
    }

    fun recent(data: MintData, account: FinancialAccount, today: LocalDate, back: Int = 6): List<Cycle> {
        if (!applies(account)) return emptyList()
        val out = ArrayList<Cycle>()
        var close = onOrBefore(account.statementDay, today)
        repeat(back) {
            if (close < account.openingDay) return out
            val c = cycle(data, account, close, today)
            if (c.billedMinor > 0 || c.statementId != null) out += c
            close = onOrBefore(account.statementDay, close.minus(DatePeriod(days = 1)))
        }
        return out
    }

    fun next(account: FinancialAccount, today: LocalDate): Pair<LocalDate, LocalDate>? {
        if (!applies(account)) return null
        val close = MonthlyBills.dayOnOrAfter(account.statementDay, today)
        return close to after(account.dueDay, close)
    }

    fun dueWithin(data: MintData, today: LocalDate, days: Int): List<Pair<FinancialAccount, Cycle>> {
        val until = today.plus(DatePeriod(days = days))
        return data.accounts.filter { it.status == AccountStatus.ACTIVE }
            .mapNotNull { account -> current(data, account, today)?.let { account to it } }
            .filter { (account, c) ->
                c.remainingMinor > 0 && c.state(today) != State.PAID && c.dueDay <= until && !shownAsABill(data, account, c, today)
            }
            .sortedBy { (_, c) -> c.dueDay }
    }

    private fun forecastCycles(data: MintData, today: LocalDate, days: Int): List<Pair<FinancialAccount, Cycle>> {
        val until = today.plus(DatePeriod(days = days))
        return data.accounts.filter { it.status == AccountStatus.ACTIVE }
            .mapNotNull { account -> current(data, account, today)?.takeIf { it.dueDay <= until }?.let { account to it } }
    }

    fun forecastDue(data: MintData, today: LocalDate, days: Int, currency: String): Long =
        forecastCycles(data, today, days).filter { (account, c) -> account.currency == currency && !countedAsABill(data, account, c.dueDay, today) }.sumOf { (_, c) -> c.remainingMinor }

    fun billedInstallments(data: MintData, today: LocalDate, days: Int): (InstallmentPlan, InstallmentView) -> Long {
        val cycles = forecastCycles(data, today, days).associate { (account, c) -> account.id to (account to c) }
        val boughtOn = data.transactions.filter { it.status == TxStatus.POSTED }.associate { it.id to it.day }
        return { plan, i ->
            val (account, cycle) = cycles[plan.accountId] ?: (null to null)
            val inTheBalance = when {
                cycle == null || account == null || i.dueDay > cycle.dueDay -> false
                plan.purchaseTxId == null -> account.openingMinor > 0
                else -> boughtOn[plan.purchaseTxId]?.let { it <= cycle.statementDay } == true
            }
            if (inTheBalance) i.postedRemainingMinor else 0L
        }
    }

    private fun countedAsABill(data: MintData, account: FinancialAccount, due: LocalDate, today: LocalDate): Boolean =
        data.bills.any { bill ->
            bill.expectedMinor != null && unpaidOn(data, bill, account, due, today)
        }

    private fun shownAsABill(data: MintData, account: FinancialAccount, cycle: Cycle, today: LocalDate): Boolean =
        data.bills.any { bill ->
            bill.expectedMinor.let { it == null || it >= cycle.remainingMinor } && unpaidOn(data, bill, account, cycle.dueDay, today)
        }

    private fun unpaidOn(data: MintData, bill: Bill, account: FinancialAccount, due: LocalDate, today: LocalDate): Boolean =
        bill.accountId == account.id && !bill.income &&
            MintRules.occurrences(data, bill, due, due, today).any { it.dueDay == due && it.state != OccurrenceState.PAID && it.state != OccurrenceState.SKIPPED }
}
