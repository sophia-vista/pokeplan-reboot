package app.pokeplan.app.ai

import kotlinx.datetime.LocalTime
import app.pokeplan.mint.TransactionSplit
import app.pokeplan.app.mint.MintStore
import app.pokeplan.kit.Check
import app.pokeplan.kit.Names
import app.pokeplan.mint.AccountStatus
import app.pokeplan.mint.CategoryKind
import app.pokeplan.mint.FinancialAccount
import app.pokeplan.mint.FeeRule
import app.pokeplan.mint.Frequency
import app.pokeplan.mint.Installments
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.Money
import app.pokeplan.mint.MonthlyBills
import app.pokeplan.mint.PlanEvery
import app.pokeplan.mint.PlanStatus
import app.pokeplan.mint.Transaction
import app.pokeplan.mint.TxStatus
import app.pokeplan.mint.TxType
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

fun mintTargets(store: () -> MintStore): List<AiTarget> = listOf(
    MintRecordTarget(store, "mint.expense", "Expense", TxType.EXPENSE, CategoryKind.EXPENSE, "Paid to"),
    MintRecordTarget(store, "mint.income", "Income", TxType.INCOME, CategoryKind.INCOME, "From"),
    MintTransferTarget(store),
    MintStatementTarget(store),
    MintBillTarget(store),
)

fun receiptTarget(store: () -> MintStore, picture: String): AiTarget =
    MintRecordTarget(store, "mint.expense", "Expense", TxType.EXPENSE, CategoryKind.EXPENSE, "Paid to", picture)

private fun accountField(store: () -> MintStore, required: Boolean, key: String = "account", label: String = "Account", hint: String = "") = AiField(key, label, AiKind.CHOICE, required, hint = hint) {
    store().data.accounts.filter { it.status == AccountStatus.ACTIVE }.map { it.id to it.name }
}

private fun categoryField(store: () -> MintStore, kind: CategoryKind) = AiField("category", "Category", AiKind.CHOICE) {
    store().data.categories.filter { it.kind == kind && !it.archived }.map { it.id to it.name }
}

private fun Map<String, String>.text(key: String) = this[key]?.trim().orEmpty()

private fun Map<String, String>.line(key: String, label: String, max: Int): String {
    val raw = text(key)
    if (raw.length > max) throw AiRefused("$label is too long.")
    return Names.tidy(raw, max)
}

private fun openAccount(store: MintStore, id: String): FinancialAccount =
    store.data.accounts.firstOrNull { it.id == id && it.status == AccountStatus.ACTIVE } ?: throw AiRefused("Choose an open account.")

private fun categoryId(store: MintStore, values: Map<String, String>, kind: CategoryKind): String? {
    val id = values.text("category").ifEmpty { return null }
    if (store.data.categories.none { it.id == id && it.kind == kind && !it.archived }) throw AiRefused("Choose a category.")
    return id
}

private fun day(store: MintStore, values: Map<String, String>): LocalDate = dayIn(values, "date") ?: store.today

private fun dayIn(values: Map<String, String>, key: String): LocalDate? {
    val raw = values.text(key).ifEmpty { return null }
    return try {
        LocalDate.parse(raw)
    } catch (_: IllegalArgumentException) {
        throw AiRefused("Date must look like 2027-01-04.", key)
    }
}

private fun leaves(accountId: String, day: LocalDate, minor: Long) = AiMark(true, accountId, day, minor)

private fun arrives(accountId: String, day: LocalDate, minor: Long) = AiMark(false, accountId, day, minor)

private fun marksOf(t: Transaction): Set<AiMark> = when (t.type) {
    TxType.EXPENSE, TxType.FEE -> setOf(leaves(t.accountId, t.day, t.amountMinor))
    TxType.INCOME, TxType.REFUND -> setOf(arrives(t.accountId, t.day, t.amountMinor))
    TxType.TRANSFER -> setOfNotNull(leaves(t.accountId, t.day, t.amountMinor), t.toAccountId?.let { arrives(it, t.day, t.amountMinor) })
    TxType.ADJUSTMENT -> emptySet()
}

private fun recordedIn(store: MintStore, marks: Set<AiMark>): String? {
    val there = store.data.transactions.firstOrNull { t ->
        t.status != TxStatus.VOIDED && marks.any { it.minor == t.amountMinor && it.day == t.day } && marksOf(t).any { it in marks }
    } ?: return null
    val name = there.payee.ifEmpty { there.type.label.lowercase() }
    return "This may be a double. Mint has \"$name\" for the same amount on that day."
}

private fun timeOf(values: Map<String, String>): LocalTime? {
    val raw = values.text("time").ifEmpty { return null }
    return try {
        LocalTime.parse(raw)
    } catch (_: IllegalArgumentException) {
        throw AiRefused("Time must look like 09:30.", "time")
    }
}

private val PART = Regex("""\s*(.+?)\s+(\d[\d.,]*\d|\d)\s*(?:;|,\s|$)""")

private fun splits(store: MintStore, values: Map<String, String>, currency: String, total: Long, kind: CategoryKind): List<TransactionSplit> {
    val raw = values.text("split").ifEmpty { return emptyList() }
    fun refuse(why: String): Nothing = throw AiRefused(why, "split")
    if (values.text("category").isNotEmpty()) refuse("Use a category or a split, not both.")
    val parts = PART.findAll(raw).toList()
    if (parts.joinToString("") { it.value } != raw) refuse("Write the split like Food 150, Transport 100.")
    if (parts.size < 2) refuse("A split needs at least two categories.")
    val splits = parts.map { part ->
        val name = part.groupValues[1].trim()
        val id = AiNames.match(store.data.categories.filter { it.kind == kind && !it.archived }.map { it.id to it.name }, name)
            ?: refuse("A split category is not on this phone.")
        TransactionSplit(id, amount(part.groupValues[2], currency))
    }
    if (splits.map { it.categoryId }.toSet().size != splits.size) refuse("A split names a category twice.")
    if (splits.sumOf { it.amountMinor } != total) refuse("The split must add up to the amount.")
    return splits
}

private val AMOUNT = Regex("""\d+([.,]\d+)?|\d{1,3}(,\d{3})+(\.\d+)?|\d{1,3}(\.\d{3})+(,\d+)?""")

private fun amount(raw: String, currency: String): Long {
    val tail = raw.substringAfterLast(',').length
    val unclear = raw.contains(',') && !raw.contains('.') && tail != 3 && tail > Money.scale(currency)
    val minor = (if (AMOUNT.matches(raw) && !unclear) Money.parse(raw, currency) else null) ?: throw AiRefused("That amount cannot be read.")
    (MintRules.checkAmount(minor) as? Check.Refused)?.let { throw AiRefused(it.reason) }
    return minor
}

private val PLAN_FIELDS = listOf(
    AiField("installments", "Monthly installments", AiKind.NUMBER, hint = "number of months, 1 to 36, only on a credit card or pay later account; amount stays the full price"),
    AiField("installmentFee", "Fee each installment", AiKind.NUMBER, needs = "installments", hint = "number only, needs installments"),
    AiField("firstDue", "First due day", AiKind.DATE, needs = "installments", hint = "needs installments, left out to use the account's own due day"),
)

private class MintRecordTarget(
    private val store: () -> MintStore,
    override val id: String,
    override val label: String,
    private val type: TxType,
    private val categoryKind: CategoryKind,
    payeeLabel: String,
    private val picture: String = "",
) : AiTarget {
    override val module = "MINT"
    override val sensitive = true
    override val textField = "payee"
    override val fields = listOf(
        AiField("amount", "Amount", AiKind.NUMBER, required = true, hint = "number only"),
        accountField(store, required = true),
        categoryField(store, categoryKind),
        AiField("payee", payeeLabel),
        AiField("note", "Note"),
        AiField("date", "Date", AiKind.DATE, past = true),
        AiField("time", "Time", AiKind.TIME),
        AiField("split", "Split by category", hint = "two or more, such as Food 150, Transport 100; they add up to amount; use instead of category"),
    ) + if (type == TxType.EXPENSE) PLAN_FIELDS else emptyList()

    private class Entry(
        val amountMinor: Long, val accountId: String, val categoryId: String?, val payee: String, val note: String, val day: LocalDate,
        val time: LocalTime?, val splits: List<TransactionSplit>, val plan: Terms?,
    )

    private class Terms(val count: Int, val fee: FeeRule, val firstDue: LocalDate?)

    private fun terms(mint: MintStore, values: Map<String, String>, account: FinancialAccount, total: Long, day: LocalDate): Terms? {
        val raw = values.text("installments")
        if (raw.isEmpty()) {
            PLAN_FIELDS.firstOrNull { values.text(it.key).isNotEmpty() }?.let { throw AiRefused("${it.label} needs installments.", it.key) }
            return null
        }
        val count = raw.toIntOrNull() ?: throw AiRefused("Installments is a whole number.", "installments")
        if (values.text("split").isNotEmpty()) throw AiRefused("A purchase in installments cannot be split.", "split")
        if (day > mint.today) throw AiRefused("A purchase cannot be dated in the future.", "date")
        val fee = values.text("installmentFee").takeUnless { it.isEmpty() || it.toDoubleOrNull() == 0.0 }?.let { FeeRule.PerInstallment(amount(it, account.currency)) } ?: FeeRule.None
        (Installments.checkRequest(account.type, total, count, fee) as? Check.Refused)?.let { throw AiRefused(it.reason, "installments") }
        val firstDue = dayIn(values, "firstDue")
        if (firstDue != null && firstDue < day) throw AiRefused("The first due day is before the purchase.", "firstDue")
        return Terms(count, fee, firstDue)
    }

    private fun read(values: Map<String, String>): Entry {
        val mint = store()
        val account = openAccount(mint, values.text("account"))
        val total = amount(values.text("amount"), account.currency)
        val splits = splits(mint, values, account.currency, total, categoryKind)
        val day = day(mint, values)
        val plan = terms(mint, values, account, total, day)
        val payee = values.line("payee", fields[3].label, MintRules.NAME_MAX * 2)
        val entry = Entry(
            total, account.id, categoryId(mint, values, categoryKind),
            if (plan == null) payee else Names.tidy(payee, MintRules.NAME_MAX), values.line("note", "Note", MintRules.NOTE_MAX), day,
            timeOf(values), splits, plan,
        )
        val there = mint.data.transactions.any {
            it.status != TxStatus.VOIDED && it.type == type && it.accountId == entry.accountId && it.day == entry.day &&
                it.amountMinor == entry.amountMinor && it.payee.equals(entry.payee, ignoreCase = true)
        }
        if (there) throw AiRefused("That record is already in Mint.")
        return entry
    }

    override fun check(values: Map<String, String>) {
        read(values)
    }

    override fun add(values: Map<String, String>): AiAdded {
        val entry = read(values)
        val mint = store()
        entry.plan?.let { return addPlan(mint, entry, it) }
        val at = entry.time?.let { mint.momentOf(entry.day, it) } ?: if (entry.day == mint.today) null else mint.noonOf(entry.day)
        val out = if (at == null) {
            mint.record(type, entry.amountMinor, entry.accountId, categoryId = entry.categoryId, payee = entry.payee, note = entry.note, splits = entry.splits)
        } else {
            mint.record(type, entry.amountMinor, entry.accountId, categoryId = entry.categoryId, payee = entry.payee, note = entry.note, atMillis = at, splits = entry.splits)
        }
        val saved = pictured(mint, out.record ?: throw AiRefused(out.refused ?: "Mint could not add that."))
        return AiAdded(entry.payee.ifEmpty { label }, mint.show(saved.amountMinor, saved.currency)) {
            val data = store().data
            val untouched = data.transactions.any { it == saved } && data.transactions.none { it.refundOf == saved.id } &&
                data.billPayments.none { it.txId == saved.id }
            untouched && store().deleteTransaction(saved.id)
        }
    }
    override fun marks(values: Map<String, String>): Set<AiMark> = read(values).let {
        setOf(if (type == TxType.EXPENSE) leaves(it.accountId, it.day, it.amountMinor) else arrives(it.accountId, it.day, it.amountMinor))
    }

    override fun recorded(marks: Set<AiMark>): String? = recordedIn(store(), marks)

    private fun pictured(mint: MintStore, saved: Transaction): Transaction =
        if (picture.isEmpty()) saved else mint.updateTransaction(saved.copy(receiptImage = picture)).record ?: saved

    private fun addPlan(mint: MintStore, entry: Entry, terms: Terms): AiAdded {
        val out = mint.addPlanPurchase(
            entry.accountId, entry.payee, entry.amountMinor, entry.categoryId, terms.count, PlanEvery.MONTH, terms.firstDue, terms.fee,
            day = entry.day, note = entry.note, time = entry.time,
        )
        val plan = out.record ?: throw AiRefused(out.refused ?: "Mint could not add that.")
        val saved = pictured(mint, mint.data.transactions.first { it.id == plan.purchaseTxId })
        val detail = "${mint.show(plan.totalMinor, plan.currency)}, installments: ${plan.installments.size}, first due ${mint.display.date(plan.installments.first().dueDay)}"
        return AiAdded(entry.payee.ifEmpty { label }, detail) {
            val data = store().data
            data.plans.any { it == plan } && data.transactions.any { it == saved } && store().deletePlanPurchase(plan.id).record == true
        }
    }
}

private class MintTransferTarget(private val store: () -> MintStore) : AiTarget {
    override val id = "mint.transfer"
    override val module = "MINT"
    override val label = "Transfer"
    override val sensitive = true
    override val textField: String? = null
    override val addedLast = true
    override val fields = listOf(
        AiField("amount", "Amount", AiKind.NUMBER, required = true, hint = "number only"),
        accountField(store, required = true, key = "from", label = "From", hint = "one of my accounts"),
        accountField(store, required = true, key = "to", label = "To", hint = "one of my accounts; a card or pay later account for a repayment"),
        AiField("fee", "Fee", AiKind.NUMBER, hint = "number only"),
        AiField("note", "Note"),
        AiField("date", "Date", AiKind.DATE, past = true),
        AiField("time", "Time", AiKind.TIME),
    )

    private class Entry(
        val amountMinor: Long, val from: FinancialAccount, val to: FinancialAccount, val feeMinor: Long, val note: String, val day: LocalDate, val time: LocalTime?,
    )

    private fun read(values: Map<String, String>): Entry {
        val mint = store()
        val from = openAccount(mint, values.text("from"))
        val to = openAccount(mint, values.text("to"))
        if (from.id == to.id) throw AiRefused("Choose two different accounts.", "to")
        if (from.currency != to.currency) throw AiRefused("Transfers between currencies are not supported yet.", "to")
        val day = day(mint, values)
        if (Installments.allowedFor(to.type)) {
            if (from.type.liability) throw AiRefused("Pay from a bank, wallet or cash account.", "from")
            if (day > mint.today) throw AiRefused("A payment cannot be dated in the future.", "date")
        }
        val entry = Entry(
            amount(values.text("amount"), from.currency), from, to,
            values.text("fee").takeUnless { it.isEmpty() || it.toDoubleOrNull() == 0.0 }?.let { amount(it, from.currency) } ?: 0,
            values.line("note", "Note", MintRules.NOTE_MAX), day, timeOf(values),
        )
        val there = mint.data.transactions.any {
            it.status != TxStatus.VOIDED && it.type == TxType.TRANSFER && it.accountId == from.id && it.toAccountId == to.id && it.day == day &&
                it.amountMinor == entry.amountMinor
        }
        if (there) throw AiRefused("That transfer is already in Mint.")
        return entry
    }

    override fun check(values: Map<String, String>) {
        read(values)
    }

    override fun marks(values: Map<String, String>): Set<AiMark> = read(values).let {
        setOf(leaves(it.from.id, it.day, it.amountMinor), arrives(it.to.id, it.day, it.amountMinor))
    }

    override fun recorded(marks: Set<AiMark>): String? = recordedIn(store(), marks)

    override fun add(values: Map<String, String>): AiAdded {
        val entry = read(values)
        val mint = store()
        val before = mint.data.transactions.map { it.id }.toSet()
        val owesPlans = mint.planViews().any { it.plan.accountId == entry.to.id && it.remainingMinor > 0 }
        val out = if (owesPlans) {
            mint.payPlans(entry.to.id, entry.amountMinor, entry.from.id, entry.day, feeMinor = entry.feeMinor, note = entry.note, time = entry.time)
        } else {
            val at = entry.time?.let { mint.momentOf(entry.day, it) } ?: if (entry.day == mint.today) null else mint.noonOf(entry.day)
            if (at == null) {
                mint.record(TxType.TRANSFER, entry.amountMinor, entry.from.id, toAccountId = entry.to.id, note = entry.note, feeMinor = entry.feeMinor)
            } else {
                mint.record(TxType.TRANSFER, entry.amountMinor, entry.from.id, toAccountId = entry.to.id, note = entry.note, atMillis = at, feeMinor = entry.feeMinor)
            }
        }
        val saved = out.record ?: throw AiRefused(out.refused ?: "Mint could not add that.")
        val made = store().data.transactions.filter { it.id !in before }
        return AiAdded("${entry.from.name} to ${entry.to.name}", mint.show(saved.amountMinor, saved.currency)) { undo(before, made) }
    }

    private fun undo(before: Set<String>, made: List<Transaction>): Boolean {
        val mint = store()
        val ids = made.map { it.id }.toSet()
        val billed = made.filter { it.type == TxType.FEE }.map { it.planId to it.planNo }.toSet()
        val later = mint.data.transactions.filter { it.id !in before && it.id !in ids }
        val inUse = later.any { t -> t.planAllocations.any { (it.planId to it.no) in billed } } || mint.data.billPayments.any { it.txId in ids }
        if (inUse || !mint.data.transactions.containsAll(made)) return false
        return mint.deleteTransactions(ids).first == ids.size
    }
}

private class MintStatementTarget(private val store: () -> MintStore) : AiTarget {
    override val id = "mint.statement"
    override val module = "MINT"
    override val label = "Statement"
    override val sensitive = true
    override val textField: String? = null
    override val addedLast = true
    override val fields = listOf(
        accountField(store, required = true, hint = "a credit card or pay later account"),
        AiField("amount", "Statement balance", AiKind.NUMBER, required = true, hint = "number only, the full amount of the bill, paid or not"),
        AiField("date", "Statement date", AiKind.DATE, required = true, past = true, hint = "the day the bill was made, not in the future"),
        AiField("due", "Payment due date", AiKind.DATE, hint = "left out to use the account's own due day"),
        AiField("minimum", "Minimum payment", AiKind.NUMBER, hint = "number only"),
    )

    private class Entry(val account: FinancialAccount, val balanceMinor: Long, val minimumMinor: Long, val day: LocalDate, val due: LocalDate)

    private fun read(values: Map<String, String>): Entry {
        val mint = store()
        val account = openAccount(mint, values.text("account"))
        if (!Installments.allowedFor(account.type)) throw AiRefused("Choose a credit card or pay later account.", "account")
        val balance = amount(values.text("amount"), account.currency)
        val minimum = values.text("minimum").takeUnless { it.isEmpty() || it.toDoubleOrNull() == 0.0 }?.let { amount(it, account.currency) } ?: 0
        if (minimum > balance) throw AiRefused("The minimum payment cannot be more than the statement balance.", "minimum")
        val day = dayIn(values, "date") ?: throw AiRefused("Statement date is needed.", "date")
        if (day > mint.today) throw AiRefused("A statement date cannot be in the future.", "date")
        val due = dayIn(values, "due")
            ?: account.dueDay.takeIf { it in 1..31 }?.let { MonthlyBills.dayOnOrAfter(it, day.plus(DatePeriod(days = 1))) }
            ?: throw AiRefused("Payment due date is needed.", "due")
        if (due <= day) throw AiRefused("The payment due date must be after the statement date.", "due")
        if (mint.data.creditStatements.any { it.accountId == account.id && it.statementDay == day }) throw AiRefused("A statement is already recorded for that date.", "date")
        return Entry(account, balance, minimum, day, due)
    }

    override fun check(values: Map<String, String>) {
        read(values)
    }

    override fun add(values: Map<String, String>): AiAdded {
        val entry = read(values)
        val mint = store()
        val out = mint.recordCreditStatement(entry.account.id, entry.day, entry.balanceMinor, entry.minimumMinor, entry.due)
        val saved = out.record ?: throw AiRefused(out.refused ?: "Mint could not add that.")
        return AiAdded("${entry.account.name} statement", "${mint.show(saved.statementBalanceMinor, entry.account.currency)}, due ${saved.dueDay}") {
            store().data.creditStatements.any { it == saved } && store().removeCreditStatement(saved.id)
        }
    }
}

private class MintBillTarget(private val store: () -> MintStore) : AiTarget {
    override val id = "mint.bill"
    override val module = "MINT"
    override val label = "Bill"
    override val sensitive = true
    override val textField = "payee"
    override val fields = listOf(
        AiField("payee", "Name", required = true),
        AiField("amount", "Amount", AiKind.NUMBER, hint = "number only"),
        accountField(store, required = false),
        categoryField(store, CategoryKind.EXPENSE),
        AiField("date", "Due date", AiKind.DATE, hint = "due date"),
        AiField("repeats", "Repeats", AiKind.CHOICE, hint = Frequency.entries.joinToString(", ") { it.name }) { Frequency.entries.map { it.name to it.label } },
    )

    private class Entry(
        val name: String, val currency: String, val frequency: Frequency, val day: LocalDate, val amountMinor: Long?, val categoryId: String?, val accountId: String?,
    )

    private fun read(values: Map<String, String>): Entry {
        val mint = store()
        val name = values.line("payee", "Name", MintRules.NAME_MAX)
        if (name.isEmpty()) throw AiRefused("Name is needed.")
        val account = values.text("account").ifEmpty { null }?.let { openAccount(mint, it) }
        val currency = account?.currency ?: mint.data.settings.currency
        val repeats = values.text("repeats")
        val frequency = if (repeats.isEmpty()) Frequency.ONCE else Frequency.entries.firstOrNull { it.name == repeats } ?: throw AiRefused("Choose how often it repeats.")
        val entry = Entry(
            name, currency, frequency, day(mint, values), values.text("amount").ifEmpty { null }?.let { amount(it, currency) },
            categoryId(mint, values, CategoryKind.EXPENSE), account?.id,
        )
        val there = mint.data.bills.any {
            it.status != PlanStatus.ARCHIVED && !it.income && it.name.equals(entry.name, ignoreCase = true) &&
                (it.firstDue == entry.day || (entry.amountMinor != null && it.expectedMinor == entry.amountMinor && it.currency == entry.currency))
        }
        if (there) throw AiRefused("That bill is already in Mint.")
        return entry
    }

    override fun check(values: Map<String, String>) {
        read(values)
    }

    override fun add(values: Map<String, String>): AiAdded {
        val entry = read(values)
        val mint = store()
        val out = mint.addBill(entry.name, entry.currency, entry.frequency, entry.day, entry.amountMinor, entry.categoryId, entry.accountId)
        val saved = out.record ?: throw AiRefused(out.refused ?: "Mint could not add that.")
        val detail = entry.amountMinor?.let { mint.show(it, entry.currency) }.orEmpty()
        return AiAdded(saved.name, detail) {
            val data = store().data
            if (data.bills.none { it == saved } || data.billPayments.any { it.billId == saved.id }) {
                false
            } else {
                store().deleteBill(saved.id)
                true
            }
        }
    }
}
