package app.pokeplan.app.mint

import app.pokeplan.app.testing.FakeClock
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.mint.CaptureChannel
import app.pokeplan.mint.CaptureCandidate
import app.pokeplan.mint.AccountType
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.TxStatus
import app.pokeplan.mint.TxType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun app.pokeplan.app.mint.MintStore.cardCycles(accountId: String) = data.accounts.firstOrNull { it.id == accountId }?.let { app.pokeplan.mint.CardCycles.recent(data, it, today) }.orEmpty()

class MintStatementsAndHistoryTest {

    private val utc = TimeZone.UTC
    private val start = LocalDateTime(2026, 11, 25, 18, 0).toInstant(utc).toEpochMilliseconds()
    private val today = LocalDate(2026, 11, 25)

    private fun store(): Pair<MintStore, FakeClock> {
        val clock = FakeClock(start)
        val game = GameStore(MemoryStorage(), clock, utc, Random(7)).also { it.start("Sophia", 25) }
        return MintStore(MemoryStorage(), clock, game, utc, rng = Random(3)) to clock
    }

    private fun card(m: MintStore, opening: Long = 0): String =
        assertNotNull(m.addAccount("Visa", AccountType.CREDIT_CARD, "PHP", opening, statementDay = 15, dueDay = 5).record).id

    private fun millisAt(day: LocalDate): Long = day.toEpochDays() * 86_400_000L + 12 * 3_600_000L

    private fun closeAStatement(clock: FakeClock) {
        clock.millis += 25 * 86_400_000L
    }

    private fun bank(m: MintStore): String = assertNotNull(m.addAccount("BPI", AccountType.BANK, "PHP", 1_000_000).record).id

    @Test
    fun aCardAddedThisMonthHasNoStatementItMissed() {
        val (m, _) = store()
        val card = assertNotNull(m.addAccount("SPayLater", AccountType.PAY_LATER, "PHP", 500_000, statementDay = 15, dueDay = 5).record)
        assertNull(m.currentCardCycle(card.id), "no statement has closed since it was added")
        assertTrue(m.cardObligationsWithin(30).isEmpty(), "so nothing is overdue for it")
        assertTrue(m.cardCycles(card.id).isEmpty())
    }

    @Test
    fun installmentsForNextMonthAreUpcomingNotOverdue() {
        val (m, _) = store()
        val card = assertNotNull(m.addAccount("Visa", AccountType.CREDIT_CARD, "PHP", 0, statementDay = 15, dueDay = 5).record)
        val plan = assertNotNull(m.addPlanPurchase(card.id, "Laptop", 300_000, null, 3, app.pokeplan.mint.PlanEvery.MONTH, null, day = LocalDate(2026, 11, 10)).record)
        val view = assertNotNull(m.planView(plan.id))
        assertEquals(LocalDate(2026, 12, 5), view.installments.first().dueDay)
        assertTrue(view.installments.all { it.state != app.pokeplan.mint.InstallmentState.OVERDUE }, view.installments.map { it.state }.toString())
        assertEquals(app.pokeplan.mint.InstallmentState.UPCOMING, view.installments.first().state)
        val bills = m.openBills(card.id)
        assertEquals(3, bills.size, "one bill a month for the three installments")
        assertEquals(LocalDate(2026, 12, 5), bills.first().dueDay)
        assertEquals(app.pokeplan.mint.InstallmentState.UPCOMING, bills.first().state, "next month's bill is not overdue")
        assertTrue(bills.none { it.state == app.pokeplan.mint.InstallmentState.OVERDUE }, "none of them is overdue")
    }

    @Test
    fun aCardCanBePaidEarlyBeforeAnyStatementCloses() {
        val (m, _) = store()
        val c = card(m)
        val b = bank(m)
        assertNull(m.currentCardCycle(c))
        assertNotNull(m.record(TxType.EXPENSE, 50_000, c, payee = "Laptop").record)
        val out = assertNotNull(m.payStatement(c, 20_000, b).record, "an early payment needs no statement")
        assertEquals(TxType.TRANSFER, out.type, "it is still a transfer, never spending")
        assertEquals(30_000L, MintRules.balance(m.data, m.data.accounts.first { it.id == c }).postedMinor)
        assertNull(m.currentCardCycle(c), "paying early is not a statement payment")
    }

    @Test
    fun aStatementPaymentIsATransferThatNeverCountsAsSpending() {
        val (m, clock) = store()
        val c = card(m)
        val b = bank(m)
        closeAStatement(clock)
        assertNotNull(m.record(TxType.EXPENSE, 100_000, c, payee = "Laptop", atMillis = millisAt(LocalDate(2026, 12, 1))).record)
        val cycle = assertNotNull(m.currentCardCycle(c))
        assertEquals(100_000L, cycle.remainingMinor)
        val out = assertNotNull(m.payStatement(c, 40_000, b, statementId = null).record)
        assertEquals(TxType.TRANSFER, out.type)
        assertEquals(60_000L, assertNotNull(m.currentCardCycle(c)).remainingMinor, "part payment leaves the rest due")
        assertEquals(0L, MintRules.spent(m.data, m.today, m.today, "PHP"), "a repayment is not spending")
        assertEquals(960_000L, MintRules.balance(m.data, m.data.accounts.first { it.id == b }).postedMinor, "the paying account falls")
    }

    @Test
    fun aStatementPaymentOnACardWithPlansSettlesTheEarliestInstallmentsFirst() {
        val (m, _) = store()
        val c = card(m)
        val b = bank(m)
        val plan = assertNotNull(m.addPlanPurchase(c, "Laptop", 300_000, null, 3, app.pokeplan.mint.PlanEvery.MONTH, null, day = LocalDate(2026, 11, 10)).record)
        assertNotNull(m.record(TxType.EXPENSE, 50_000, c, payee = "Lunch").record)
        val out = assertNotNull(m.payStatement(c, 150_000, b).record)
        assertEquals(150_000L, out.planAllocations.sumOf { it.amountMinor }, "allocated installment by installment (MINT.md 5.6A)")
        val view = assertNotNull(m.planView(plan.id))
        assertEquals(150_000L, view.remainingMinor)
        assertEquals(app.pokeplan.mint.InstallmentState.PAID, view.installments.first().state)
        assertEquals(200_000L, MintRules.balance(m.data, m.data.accounts.first { it.id == c }).postedMinor, "the whole payment still reduces what is owed")
    }

    @Test
    fun aStatementPaymentCannotBeMoreThanIsOwedOrComeFromACreditLine() {
        val (m, clock) = store()
        val c = card(m)
        val b = bank(m)
        closeAStatement(clock)
        assertNotNull(m.record(TxType.EXPENSE, 100_000, c, atMillis = millisAt(LocalDate(2026, 12, 1))).record)
        assertNull(m.payStatement(c, 200_000, b).record, "more than is owed")
        assertNull(m.payStatement(c, 10_000, c).record, "a credit line does not pay itself")
        m.setAccountStatus(b, app.pokeplan.mint.AccountStatus.CLOSED)
        assertNull(m.payStatement(c, 10_000, b).record, "a closed account does not pay")
        assertNull(m.payStatement(c, 0, b).record)
    }

    @Test
    fun theCycleCanBecomeTheRecordedStatement() {
        val (m, clock) = store()
        val c = card(m)
        closeAStatement(clock)
        assertNotNull(m.record(TxType.EXPENSE, 100_000, c, atMillis = millisAt(LocalDate(2026, 12, 1)), status = TxStatus.POSTED).record)
        val cycle = assertNotNull(m.currentCardCycle(c))
        assertEquals(100_000L, cycle.billedMinor)
        val statement = assertNotNull(m.recordStatementFromCycle(c, 10_000).record)
        assertEquals(cycle.statementDay, statement.statementDay)
        assertEquals(100_000L, statement.statementBalanceMinor)
        assertEquals(10_000L, statement.minimumPaymentMinor)
        assertEquals(cycle.dueDay, statement.dueDay)
        assertNull(m.recordStatementFromCycle(c, 10_000).record, "the same statement is not recorded twice")
    }

    @Test
    fun recordsThatLookTheSameAreListedAsPossibleDuplicates() {
        val (m, _) = store()
        val b = bank(m)
        val wallet = assertNotNull(m.addAccount("GCash", AccountType.EWALLET, "PHP", 1_000_000).record).id
        assertNotNull(m.record(TxType.EXPENSE, 25_000, b, payee = "Coffee").record)
        assertNotNull(m.record(TxType.EXPENSE, 25_000, b, payee = "Coffee").record)
        assertNotNull(m.record(TxType.EXPENSE, 25_000, b, payee = "Coffee", status = TxStatus.PENDING).record)
        assertNotNull(m.record(TxType.EXPENSE, 26_000, b, payee = "Coffee").record)
        assertNotNull(m.record(TxType.TRANSFER, 25_000, b, toAccountId = wallet).record)
        val group = m.duplicates().single()
        assertEquals(25_000L, group.amountMinor)
        assertEquals(2, group.ids.size, "the pending one is not history yet")
    }

    @Test
    fun differentNamesAreNotDuplicatesAndADismissedGroupStaysHidden() {
        val (m, _) = store()
        val b = bank(m)
        assertNotNull(m.record(TxType.EXPENSE, 24, b, payee = "Room spray").record)
        assertNotNull(m.record(TxType.EXPENSE, 24, b, payee = "Exchange gift").record)
        assertEquals(emptyList(), m.duplicates())
        assertNotNull(m.record(TxType.EXPENSE, 24, b, payee = "room spray ").record)
        val group = m.duplicates().single()
        assertEquals(2, group.ids.size)
        m.notDuplicate(group.ids)
        assertEquals(emptyList(), m.duplicates())
        assertNotNull(m.record(TxType.EXPENSE, 24, b, payee = "Room spray").record)
        assertEquals(3, m.duplicates().single().ids.size, "a new match brings the group back")
    }

    @Test
    fun capturedRecordsFarApartInTimeAreNotPossibleDuplicates() {
        val (m, _) = store()
        val b = bank(m)
        fun alert(ref: String, minutes: Int): String {
            val at = start + minutes * 60_000L
            val candidate = CaptureCandidate(
                ref = ref, source = "BPI", channel = CaptureChannel.NOTIFICATION, type = TxType.EXPENSE, amountMinor = 25_000, currency = "PHP",
                payee = "Coffee", note = "", day = LocalDate(2026, 11, 25), atMillis = at, lastDigits = null,
            )
            val id = assertNotNull(m.capture(candidate, b).record).id
            return assertNotNull(m.confirmPending(id).record).id
        }
        val first = alert("one", -180)
        val second = alert("two", -176)
        alert("three", -60)
        assertEquals(listOf(first, second), m.duplicates().single().ids)
        assertNotNull(m.record(TxType.EXPENSE, 25_000, b, payee = "Coffee").record)
        assertEquals(4, m.duplicates().single().ids.size, "a typed record keeps the whole group flagged")
    }

    @Test
    fun manyRecordsCanBeCategorisedAtOnceAndTransfersAreLeftAlone() {
        val (m, _) = store()
        val b = bank(m)
        val a = assertNotNull(m.record(TxType.EXPENSE, 10_000, b, payee = "A").record)
        val t = assertNotNull(m.record(TxType.EXPENSE, 20_000, b, payee = "B").record)
        val wallet = assertNotNull(m.addAccount("GCash", AccountType.EWALLET, "PHP", 1_000_000).record).id
        val transfer = assertNotNull(m.record(TxType.TRANSFER, 30_000, b, toAccountId = wallet).record)
        val cat = assertNotNull(m.addCategory("Food", app.pokeplan.mint.CategoryKind.EXPENSE))
        assertEquals(2, m.categorise(setOf(a.id, t.id, transfer.id), cat.id))
        assertEquals(cat.id, m.data.transactions.single { it.id == a.id }.categoryId)
        assertEquals(cat.id, m.data.transactions.single { it.id == t.id }.categoryId)
        assertNull(m.data.transactions.single { it.id == transfer.id }.categoryId, "a transfer stays uncategorised")
        assertEquals(0, m.categorise(setOf(a.id), "nope"))
    }

    @Test
    fun aRefundIsCheckedAgainstTheExpenseAndNeverExceedsIt() {
        val (m, _) = store()
        val b = bank(m)
        val other = assertNotNull(m.addAccount("Cash", AccountType.CASH, "PHP", 0).record).id
        val purchase = assertNotNull(m.record(TxType.EXPENSE, 100_000, b, payee = "Shop").record)
        val part = assertNotNull(m.record(TxType.REFUND, 40_000, b, refundOf = purchase.id).record)
        assertEquals(purchase.id, part.refundOf)
        assertNull(m.record(TxType.REFUND, 70_000, b, refundOf = purchase.id).record, "40 + 70 is more than the expense")
        assertNull(m.record(TxType.REFUND, 10_000, other, refundOf = purchase.id).record, "a refund goes back to the same account")
        val income = assertNotNull(m.record(TxType.INCOME, 5_000, b, payee = "Gift").record)
        assertNull(m.record(TxType.REFUND, 1_000, b, refundOf = income.id).record, "only an expense can be refunded")
    }

    @Test
    fun theRecordHistorySaysWhatChangedAndNewestComesFirst() {
        val (m, clock) = store()
        val b = bank(m)
        val tx = assertNotNull(m.record(TxType.EXPENSE, 10_000, b, payee = "Old name").record)
        val edited = assertNotNull(m.updateTransaction(tx.copy(amountMinor = 12_000, payee = "New name")).record)
        clock.millis += 5_000
        assertTrue(m.setTransactionStatus(tx.id, TxStatus.EXCLUDED))
        val history = m.historyOf(tx.id)
        assertEquals(listOf("status", "edited"), history.map { it.kind })
        val edit = history.first { it.kind == "edited" }
        assertTrue(edit.detail.contains("amount"), edit.detail)
        assertTrue(edit.detail.contains("name"), edit.detail)
        assertEquals("posted to excluded", history.first { it.kind == "status" }.detail)
        assertNotNull(edited)
    }

    @Test
    fun editingARefundCannotPushItsTotalPastTheExpense() {
        val (m, _) = store()
        val b = bank(m)
        val purchase = assertNotNull(m.record(TxType.EXPENSE, 100_000, b, payee = "Shop").record)
        val first = assertNotNull(m.record(TxType.REFUND, 40_000, b, refundOf = purchase.id).record)
        assertNotNull(m.record(TxType.REFUND, 50_000, b, refundOf = purchase.id).record)
        assertNull(m.updateTransaction(first.copy(amountMinor = 60_000)).record, "60 + 50 is more than the expense")
        assertNotNull(m.updateTransaction(first.copy(amountMinor = 50_000)).record, "50 + 50 fits, and the edited refund is not counted twice")
    }

    private fun LocalDate.minusDays(n: Int) = LocalDate.fromEpochDays(toEpochDays() - n)
    private fun LocalDate.toEpochMillis(): Long = toEpochDays() * 86_400_000L + 12 * 3_600_000L
}
