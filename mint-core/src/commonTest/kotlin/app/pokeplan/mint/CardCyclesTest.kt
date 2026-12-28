package app.pokeplan.mint

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CardCyclesTest {
    private fun account(id: String, type: AccountType = AccountType.CREDIT_CARD, opening: Long = 0, statementDay: Int = 15, dueDay: Int = 5) =
        FinancialAccount(id, id, type, "PHP", opening, LocalDate(2026, 1, 1), statementDay = statementDay, dueDay = dueDay)

    private fun tx(id: String, type: TxType, minor: Long, account: String, day: LocalDate, to: String? = null, status: TxStatus = TxStatus.POSTED) =
        Transaction(id, type, minor, "PHP", day.toEpochDays() * 86_400_000L, day, account, to, status = status)

    private fun statement(id: String, account: String, close: LocalDate, balance: Long, minimum: Long, due: LocalDate) =
        CreditStatement(id, account, close, balance, minimum, due)

    @Test
    fun theOpenCycleIsWhatTheLastCloseBilled() {
        val card = account("card")
        val data = MintData(
            accounts = listOf(card),
            transactions = listOf(
                tx("p1", TxType.EXPENSE, 100_000, "card", LocalDate(2026, 11, 3)),
                tx("p2", TxType.EXPENSE, 50_000, "card", LocalDate(2026, 11, 20)),
            ),
        )
        val today = LocalDate(2026, 11, 25)
        val cycle = assertNotNull(CardCycles.current(data, card, today))
        assertEquals(LocalDate(2026, 11, 15), cycle.statementDay)
        assertEquals(LocalDate(2026, 12, 5), cycle.dueDay)
        assertEquals(100_000L, cycle.billedMinor, "only what was owed at the close")
        assertEquals(0L, cycle.paidMinor)
        assertEquals(CardCycles.State.UPCOMING, cycle.state(today))
    }

    @Test
    fun paymentsSinceTheCloseAreTrackedAndPartlyPaid() {
        val card = account("card")
        val data = MintData(
            accounts = listOf(card),
            transactions = listOf(
                tx("p1", TxType.EXPENSE, 100_000, "card", LocalDate(2026, 11, 3)),
                tx("pay", TxType.TRANSFER, 30_000, "bank", LocalDate(2026, 11, 20), to = "card"),
            ),
        )
        val cycle = assertNotNull(CardCycles.current(data, card, LocalDate(2026, 11, 25)))
        assertEquals(30_000L, cycle.paidMinor)
        assertEquals(70_000L, cycle.remainingMinor)
        assertEquals(CardCycles.State.PARTLY_PAID, cycle.state(LocalDate(2026, 11, 25)))
    }

    @Test
    fun theRecordedStatementsMinimumIsCarriedAndPaidOffShowsPaid() {
        val card = account("card")
        val due = LocalDate(2026, 12, 5)
        val data = MintData(
            accounts = listOf(card),
            transactions = listOf(tx("p1", TxType.EXPENSE, 100_000, "card", LocalDate(2026, 11, 3))),
            creditStatements = listOf(statement("s1", "card", LocalDate(2026, 11, 15), 100_000, 10_000, due)),
        )
        val cycle = assertNotNull(CardCycles.current(data, card, LocalDate(2026, 11, 25)))
        assertEquals(10_000L, cycle.minimumMinor)
        assertEquals("s1", cycle.statementId)
        assertEquals(CardCycles.State.DUE, cycle.state(due))
        val paid = data.copy(transactions = data.transactions + tx("pay", TxType.TRANSFER, 100_000, "bank", LocalDate(2026, 12, 1), to = "card"))
        assertEquals(CardCycles.State.PAID, assertNotNull(CardCycles.current(paid, card, LocalDate(2026, 12, 6))).state(LocalDate(2026, 12, 6)))
    }

    @Test
    fun anUnpaidDueDayBecomesOverdue() {
        val card = account("card")
        val data = MintData(accounts = listOf(card), transactions = listOf(tx("p1", TxType.EXPENSE, 100_000, "card", LocalDate(2026, 11, 3))))
        val cycle = assertNotNull(CardCycles.current(data, card, LocalDate(2026, 12, 10)))
        assertEquals(CardCycles.State.OVERDUE, cycle.state(LocalDate(2026, 12, 10)))
    }

    @Test
    fun aMonthThatLacksTheDayClampsToItsLastDay() {
        val card = account("card", statementDay = 31, dueDay = 5)
        val data = MintData(accounts = listOf(card), transactions = listOf(tx("p1", TxType.EXPENSE, 10_000, "card", LocalDate(2026, 11, 10))))
        val cycle = assertNotNull(CardCycles.current(data, card, LocalDate(2026, 11, 30)))
        assertEquals(LocalDate(2026, 11, 30), cycle.statementDay, "November has no 31st")
    }

    @Test
    fun anObligationAlreadyABillIsNotShownTwice() {
        val card = account("card")
        val data = MintData(
            accounts = listOf(card),
            transactions = listOf(tx("p1", TxType.EXPENSE, 100_000, "card", LocalDate(2026, 11, 3))),
            bills = listOf(Bill("b1", "SPayLater bill", "PHP", Frequency.MONTHLY, LocalDate(2026, 11, 5), accountId = "card")),
        )
        assertTrue(CardCycles.dueWithin(data, LocalDate(2026, 11, 25), 30).isEmpty(), "the bill already shows this payment")
        assertNotNull(CardCycles.current(data, card, LocalDate(2026, 11, 25)), "the cycle itself still exists")
    }

    @Test
    fun aBillThatIsNotThePaymentHidesNothing() {
        val card = account("card")
        val today = LocalDate(2026, 11, 25)
        val data = MintData(accounts = listOf(card), transactions = listOf(tx("p1", TxType.EXPENSE, 100_000, "card", LocalDate(2026, 11, 3))))
        fun shown(vararg bills: Bill) = CardCycles.dueWithin(data.copy(bills = bills.toList()), today, 30).map { it.second.remainingMinor }
        fun bill(day: Int, amount: Long?, income: Boolean = false) =
            Bill("b$day", "Music", "PHP", Frequency.MONTHLY, LocalDate(2026, 11, day), expectedMinor = amount, accountId = "card", income = income)
        assertEquals(listOf(100_000L), shown(bill(7, 14_900)), "a bill on another day")
        assertEquals(listOf(100_000L), shown(bill(5, 14_900)), "a smaller bill on the same day")
        assertEquals(listOf(100_000L), shown(bill(5, 100_000, income = true)), "money coming in")
        assertEquals(emptyList(), shown(bill(5, 100_000)), "a bill for all of it")
        val paid = data.copy(bills = listOf(bill(5, 100_000)), billPayments = listOf(BillPayment("pay", "b5", LocalDate(2026, 12, 5), SettleStatus.PAID, 100_000, today)))
        assertEquals(listOf(100_000L), CardCycles.dueWithin(paid, today, 30).map { it.second.remainingMinor }, "a bill ticked as paid with no payment to the card")
    }

    @Test
    fun theNextCloseIsTheUpcomingStatement() {
        val card = account("card", dueDay = 5).copy(statementDay = 28)
        assertEquals(LocalDate(2026, 11, 28) to LocalDate(2026, 12, 5), CardCycles.next(card, LocalDate(2026, 11, 27)))
        assertEquals(LocalDate(2026, 12, 28) to LocalDate(2027, 1, 5), CardCycles.next(card, LocalDate(2026, 11, 29)))
        assertNull(CardCycles.next(card.copy(statementDay = 0), LocalDate(2026, 11, 27)))
    }

    @Test
    fun aCycleBeforeTheAccountWasAddedIsNotAStatement() {
        val card = FinancialAccount("card", "card", AccountType.PAY_LATER, "PHP", 500_000, LocalDate(2026, 11, 20), statementDay = 28, dueDay = 5)
        val data = MintData(accounts = listOf(card))
        val today = LocalDate(2026, 11, 27)
        val cycle = CardCycles.current(data, card, today)
        assertNull(cycle, "no statement has closed since the account was added")
        assertTrue(CardCycles.dueWithin(data, today, 30).isEmpty(), "so nothing is shown as overdue")
        val later = LocalDate(2026, 12, 1)
        val first = assertNotNull(CardCycles.current(data, card, later))
        assertEquals(LocalDate(2026, 11, 28), first.statementDay)
        assertEquals(LocalDate(2026, 12, 5), first.dueDay)
        assertEquals(CardCycles.State.UPCOMING, first.state(later))
        assertEquals(500_000L, first.billedMinor)
    }

    @Test
    fun aCardWithoutBothDaysHasNoCycle() {
        val card = account("card").copy(statementDay = 0)
        assertNull(CardCycles.current(MintData(accounts = listOf(card)), card, LocalDate(2026, 11, 25)))
        assertTrue(CardCycles.recent(MintData(accounts = listOf(card)), card, LocalDate(2026, 11, 25)).isEmpty())
    }

    @Test
    fun obligationsWithinTheWindowAreListedInDueOrder() {
        val card = account("card", dueDay = 5)
        val later = account("later", statementDay = 20, dueDay = 25)
        val data = MintData(
            accounts = listOf(card, later),
            transactions = listOf(
                tx("p1", TxType.EXPENSE, 100_000, "card", LocalDate(2026, 11, 3)),
                tx("p2", TxType.EXPENSE, 50_000, "later", LocalDate(2026, 11, 10)),
            ),
        )
        val due = CardCycles.dueWithin(data, LocalDate(2026, 11, 25), 30)
        assertEquals(listOf("later", "card"), due.map { it.first.id }, "the 25th is due today, the 5th next month")
        assertEquals(listOf("later"), CardCycles.dueWithin(data, LocalDate(2026, 11, 25), 1).map { it.first.id })
    }

    private fun payLater(opening: Long = 0) = account("spl", AccountType.PAY_LATER, opening, statementDay = 5, dueDay = 15)

    private fun plan(id: String, purchase: String?, rows: List<Installment>) =
        InstallmentPlan(id, "spl", id, "PHP", purchase, rows.sumOf { it.principalMinor }, rows.first().dueDay, PlanEvery.MONTH, installments = rows)

    private fun rows(vararg minor: Long, fee: Long = 0) =
        minor.mapIndexed { i, m -> Installment(i + 1, Installments.dueOn(LocalDate(2026, 12, 15), PlanEvery.MONTH, i), m, fee) }

    @Test
    fun onlyTheInstallmentsDueByTheDueDayAreBilled() {
        val card = payLater()
        val data = MintData(
            accounts = listOf(card),
            transactions = listOf(
                tx("p1", TxType.EXPENSE, 90_000, "spl", LocalDate(2026, 12, 2)),
                tx("plain", TxType.EXPENSE, 5_000, "spl", LocalDate(2026, 12, 3)),
            ),
            plans = listOf(plan("a", "p1", rows(30_000, 30_000, 30_000, fee = 50))),
        )
        val today = LocalDate(2026, 12, 10)
        assertEquals(35_000L, assertNotNull(CardCycles.current(data, card, today)).billedMinor)
        val paid = data.copy(transactions = data.transactions + tx("pay", TxType.TRANSFER, 35_000, "bank", LocalDate(2026, 12, 14), to = "spl"))
        val after = LocalDate(2026, 12, 25)
        assertEquals(CardCycles.State.PAID, assertNotNull(CardCycles.current(paid, card, after)).state(after))
        assertTrue(CardCycles.dueWithin(paid, after, 7).isEmpty())
    }

    @Test
    fun aPlanBoughtAfterTheCloseTakesNothingOffTheBill() {
        val card = payLater()
        val data = MintData(
            accounts = listOf(card),
            transactions = listOf(
                tx("old", TxType.EXPENSE, 40_000, "spl", LocalDate(2026, 11, 20)),
                tx("new", TxType.EXPENSE, 90_000, "spl", LocalDate(2026, 12, 9)),
            ),
            plans = listOf(plan("a", "new", rows(30_000, 30_000, 30_000).map { it.copy(dueDay = Installments.dueOn(it.dueDay, PlanEvery.MONTH, 1)) })),
        )
        assertEquals(40_000L, assertNotNull(CardCycles.current(data, card, LocalDate(2026, 12, 10))).billedMinor)
    }

    @Test
    fun anAlreadyOwedScheduleSpreadsTheOpeningBalance() {
        val card = payLater(opening = 90_000)
        val data = MintData(accounts = listOf(card), plans = listOf(plan("owed", null, rows(30_000, 40_000, 20_000))))
        assertEquals(30_000L, assertNotNull(CardCycles.current(data, card, LocalDate(2026, 12, 10))).billedMinor)
        assertEquals(70_000L, assertNotNull(CardCycles.current(data, card, LocalDate(2027, 1, 10))).billedMinor, "December was never paid")
    }

    @Test
    fun anInstallmentPaidEarlyIsNotTakenOffTwice() {
        val card = payLater()
        val data = MintData(
            accounts = listOf(card),
            transactions = listOf(
                tx("p1", TxType.EXPENSE, 90_000, "spl", LocalDate(2026, 11, 20)),
                tx("early", TxType.TRANSFER, 40_000, "bank", LocalDate(2026, 12, 1), to = "spl").copy(planId = "a"),
            ),
            plans = listOf(plan("a", "p1", rows(30_000, 30_000, 30_000))),
        )
        assertEquals(0L, assertNotNull(CardCycles.current(data, card, LocalDate(2026, 12, 10))).billedMinor)
        assertEquals(20_000L, assertNotNull(CardCycles.current(data, card, LocalDate(2027, 1, 10))).billedMinor)
    }

    @Test
    fun theLendersStatementBalanceWinsOverTheWorkedOutOne() {
        val card = payLater(opening = 1_941_408)
        val due = LocalDate(2026, 12, 15)
        val data = MintData(
            accounts = listOf(card),
            transactions = listOf(
                tx("p1", TxType.EXPENSE, 80_200, "spl", LocalDate(2026, 12, 2)),
                tx("pay", TxType.TRANSFER, 929_119, "bank", LocalDate(2026, 12, 14), to = "spl"),
            ),
        )
        val today = LocalDate(2026, 12, 25)
        val before = assertNotNull(CardCycles.current(data, card, today))
        assertEquals(1_092_489L, before.remainingMinor)
        assertEquals(CardCycles.State.OVERDUE, before.state(today))
        val told = data.copy(creditStatements = listOf(statement("s1", "spl", LocalDate(2026, 12, 5), 929_119, 0, due)))
        val after = assertNotNull(CardCycles.current(told, card, today))
        assertEquals(929_119L, after.billedMinor)
        assertEquals(CardCycles.State.PAID, after.state(today))
        assertTrue(CardCycles.dueWithin(told, today, 7).isEmpty())
    }

    private fun payLaterWithAPlan(vararg payments: Transaction) = MintData(
        accounts = listOf(payLater()),
        transactions = listOf(
            tx("p1", TxType.EXPENSE, 90_000, "spl", LocalDate(2026, 12, 2)),
            tx("plain", TxType.EXPENSE, 5_000, "spl", LocalDate(2026, 12, 3)),
        ) + payments,
        plans = listOf(plan("a", "p1", rows(30_000, 30_000, 30_000))),
    )

    @Test
    fun theForecastCountsAnInstallmentInsideTheCardsBillOnce() {
        val today = LocalDate(2026, 12, 10)
        assertEquals(35_000L, MintInsights.forecast(payLaterWithAPlan(), today, 10).comingOutMinor)
        assertEquals(65_000L, MintInsights.forecast(payLaterWithAPlan(), today, 40).comingOutMinor, "January's installment is not in December's bill")
    }

    @Test
    fun aPaidCardBillLeavesNoInstallmentBehindInTheForecast() {
        val data = payLaterWithAPlan(tx("pay", TxType.TRANSFER, 35_000, "bank", LocalDate(2026, 12, 9), to = "spl"))
        assertEquals(0L, MintInsights.forecast(data, LocalDate(2026, 12, 10), 10).comingOutMinor)
    }

    @Test
    fun aCardBillDueAfterTheWindowDoesNotHideAnInstallmentDueInsideIt() {
        val data = payLaterWithAPlan().let { d -> d.copy(plans = listOf(plan("a", "p1", rows(30_000, 30_000, 30_000).map { it.copy(dueDay = Installments.dueOn(LocalDate(2026, 12, 12), PlanEvery.MONTH, it.no - 1)) }))) }
        assertEquals(30_000L, MintInsights.forecast(data, LocalDate(2026, 12, 10), 3).comingOutMinor)
    }

    @Test
    fun anInstallmentWithoutACardCycleStaysInTheForecast() {
        val data = payLaterWithAPlan().let { d -> d.copy(accounts = d.accounts.map { it.copy(statementDay = 0, dueDay = 0) }) }
        assertEquals(30_000L, MintInsights.forecast(data, LocalDate(2026, 12, 10), 10).comingOutMinor)
    }

    @Test
    fun aBillLinkedToTheCardNeverHidesWhatTheCardOwes() {
        val today = LocalDate(2026, 12, 10)
        val card = payLaterWithAPlan()
        fun out(bill: Bill, vararg paid: BillPayment) = MintInsights.forecast(card.copy(bills = listOf(bill), billPayments = paid.toList()), today, 10).comingOutMinor
        val netflix = Bill("n", "Netflix", "PHP", Frequency.MONTHLY, LocalDate(2026, 12, 18), expectedMinor = 549, accountId = "spl")
        assertEquals(35_549L, out(netflix))
        val repair = Bill("r", "Repair", "PHP", Frequency.ONCE, LocalDate(2026, 10, 1), expectedMinor = 2_000, accountId = "spl")
        assertEquals(35_000L, out(repair, BillPayment("p", "r", LocalDate(2026, 10, 1), SettleStatus.PAID, 2_000, LocalDate(2026, 10, 1))))
        val own = Bill("o", "SPayLater", "PHP", Frequency.MONTHLY, LocalDate(2026, 12, 15), accountId = "spl")
        assertEquals(35_000L, out(own), "a bill without an amount does not stand in for the card's")
        assertEquals(35_000L, out(own.copy(expectedMinor = 35_000)))
    }

    @Test
    fun anInstallmentsUnbilledFeeStaysInTheForecast() {
        val data = payLaterWithAPlan().copy(plans = listOf(plan("a", "p1", rows(30_000, 30_000, 30_000, fee = 500))))
        assertEquals(35_500L, MintInsights.forecast(data, LocalDate(2026, 12, 10), 10).comingOutMinor)
    }

    @Test
    fun anOlderPlanCountsOnceWhetherOrNotItIsInTheStartingBalance() {
        val today = LocalDate(2026, 12, 10)
        fun out(opening: Long) = MintInsights.forecast(MintData(accounts = listOf(payLater(opening)), plans = listOf(plan("owed", null, rows(30_000, 30_000)))), today, 10).comingOutMinor
        assertEquals(30_000L, out(0))
        assertEquals(30_000L, out(60_000))
    }
}
