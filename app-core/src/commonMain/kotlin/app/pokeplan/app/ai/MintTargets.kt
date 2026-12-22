package app.pokeplan.app.ai

import app.pokeplan.app.mint.MintStore
import app.pokeplan.kit.Check
import app.pokeplan.kit.Names
import app.pokeplan.mint.AccountStatus
import app.pokeplan.mint.CategoryKind
import app.pokeplan.mint.FinancialAccount
import app.pokeplan.mint.Frequency
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.Money
import app.pokeplan.mint.PlanStatus
import app.pokeplan.mint.Transaction
import app.pokeplan.mint.TxStatus
import app.pokeplan.mint.TxType
import kotlinx.datetime.LocalDate

/** Mint's records that shared text or an AI file can add. Mint is sealed: no refusal carries an amount, a name or an account. */
fun mintTargets(store: () -> MintStore): List<AiTarget> = listOf(
    MintRecordTarget(store, "mint.expense", "Expense", TxType.EXPENSE, CategoryKind.EXPENSE, "Paid to"),
    MintRecordTarget(store, "mint.income", "Income", TxType.INCOME, CategoryKind.INCOME, "From"),
    MintBillTarget(store),
)

private fun accountField(store: () -> MintStore, required: Boolean) = AiField("account", "Account", AiKind.CHOICE, required) {
    store().data.accounts.filter { it.status == AccountStatus.ACTIVE }.map { it.id to it.name }
}

private fun categoryField(store: () -> MintStore, kind: CategoryKind) = AiField("category", "Category", AiKind.CHOICE) {
    store().data.categories.filter { it.kind == kind && !it.archived }.map { it.id to it.name }
}

private fun Map<String, String>.text(key: String) = this[key]?.trim().orEmpty()

/** The store shortens long text, so it is refused here instead of being cut. */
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

private fun day(store: MintStore, values: Map<String, String>): LocalDate {
    val raw = values.text("date").ifEmpty { return store.today }
    return try {
        LocalDate.parse(raw)
    } catch (_: IllegalArgumentException) {
        throw AiRefused("Date must look like 2027-01-04.")
    }
}

/** Plain digits with one decimal separator, or digits grouped in threes. [Money.parse] alone would drop signs and letters. */
private val AMOUNT = Regex("""\d+([.,]\d+)?|\d{1,3}(,\d{3})+(\.\d+)?|\d{1,3}(\.\d{3})+(,\d+)?""")

private fun amount(raw: String, currency: String): Long {
    // A lone comma followed by neither a group of three nor the currency's decimals would be read as grouping: refused.
    val tail = raw.substringAfterLast(',').length
    val unclear = raw.contains(',') && !raw.contains('.') && tail != 3 && tail > Money.scale(currency)
    val minor = (if (AMOUNT.matches(raw) && !unclear) Money.parse(raw, currency) else null) ?: throw AiRefused("That amount cannot be read.")
    (MintRules.checkAmount(minor) as? Check.Refused)?.let { throw AiRefused(it.reason) }
    return minor
}

private class MintRecordTarget(
    private val store: () -> MintStore,
    override val id: String,
    override val label: String,
    private val type: TxType,
    private val categoryKind: CategoryKind,
    payeeLabel: String,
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
        AiField("date", "Date", AiKind.DATE),
    )

    private class Entry(val amountMinor: Long, val accountId: String, val categoryId: String?, val payee: String, val note: String, val day: LocalDate)

    private fun read(values: Map<String, String>): Entry {
        val mint = store()
        val account = openAccount(mint, values.text("account"))
        val entry = Entry(
            amount(values.text("amount"), account.currency), account.id, categoryId(mint, values, categoryKind),
            values.line("payee", fields[3].label, MintRules.NAME_MAX * 2), values.line("note", "Note", MintRules.NOTE_MAX), day(mint, values),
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
        val out = if (entry.day == mint.today) {
            mint.record(type, entry.amountMinor, entry.accountId, categoryId = entry.categoryId, payee = entry.payee, note = entry.note)
        } else {
            mint.record(type, entry.amountMinor, entry.accountId, categoryId = entry.categoryId, payee = entry.payee, note = entry.note, atMillis = mint.noonOf(entry.day))
        }
        val made = out.record ?: throw AiRefused(out.refused ?: "Mint could not add that.")
        // Read back: a reward marks the record paid after it is returned.
        val saved: Transaction = mint.data.transactions.first { it.id == made.id }
        return AiAdded(entry.payee.ifEmpty { label }, mint.show(saved.amountMinor, saved.currency)) {
            val data = store().data
            val untouched = data.transactions.any { it == saved } && data.transactions.none { it.refundOf == saved.id } &&
                data.billPayments.none { it.txId == saved.id }
            untouched && store().deleteTransaction(saved.id)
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
