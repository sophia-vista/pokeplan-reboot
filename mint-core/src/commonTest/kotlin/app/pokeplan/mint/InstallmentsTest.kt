package app.pokeplan.mint

import app.pokeplan.kit.Check
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class InstallmentsTest {
    private val nov10 = LocalDate(2026, 11, 10)

    @Test
    fun principalAddsUpExactlyAndTheLeftoverGoesToTheFirstInstallments() {
        val s = Installments.generate(100_000, 3, PlanEvery.MONTH, nov10, FeeRule.None)
        assertEquals(listOf(33_334L, 33_333L, 33_333L), s.map { it.principalMinor })
        assertEquals(100_000L, s.sumOf { it.principalMinor })
        assertEquals(listOf(LocalDate(2026, 11, 10), LocalDate(2026, 12, 10), LocalDate(2027, 1, 10)), s.map { it.dueDay })
        assertEquals(listOf(1, 2, 3), s.map { it.no })
    }

    @Test
    fun aMonthlyDayThatAMonthLacksFallsOnItsLastDayWithoutDriftingLater() {
        val s = Installments.generate(30_000, 3, PlanEvery.MONTH, LocalDate(2027, 1, 31), FeeRule.None)
        assertEquals(listOf(LocalDate(2027, 1, 31), LocalDate(2027, 2, 28), LocalDate(2027, 3, 31)), s.map { it.dueDay })
    }

    @Test
    fun weeklyAndFortnightlyStepsAreExactDays() {
        assertEquals(listOf(LocalDate(2026, 11, 10), LocalDate(2026, 11, 24)), Installments.generate(1_000, 2, PlanEvery.TWO_WEEKS, nov10, FeeRule.None).map { it.dueDay })
        assertEquals(listOf(LocalDate(2026, 11, 10), LocalDate(2026, 11, 17)), Installments.generate(1_000, 2, PlanEvery.WEEK, nov10, FeeRule.None).map { it.dueDay })
    }

    @Test
    fun feeRulesShareOrChargeOnWhatIsStillUnpaid() {
        assertEquals(listOf(0L, 0L, 0L), Installments.generate(100_000, 3, PlanEvery.MONTH, nov10, FeeRule.None).map { it.feeMinor })
        assertEquals(listOf(250L, 250L, 250L), Installments.generate(100_000, 3, PlanEvery.MONTH, nov10, FeeRule.PerInstallment(250)).map { it.feeMinor })
        assertEquals(listOf(34L, 33L, 33L), Installments.generate(100_000, 3, PlanEvery.MONTH, nov10, FeeRule.Total(100)).map { it.feeMinor })
        assertEquals(listOf(1_500L, 1_000L, 500L), Installments.generate(100_000, 3, PlanEvery.MONTH, nov10, FeeRule.RatePerPeriod(150)).map { it.feeMinor })
    }

    @Test
    fun aRequestIsCheckedForTheAccountTypeTheCountAndTheFee() {
        assertEquals(Check.Ok, Installments.checkRequest(AccountType.PAY_LATER, 100, 12, FeeRule.None))
        assertEquals(Check.Ok, Installments.checkRequest(AccountType.CREDIT_CARD, 100, 1, FeeRule.RatePerPeriod(0)))
        assertIs<Check.Refused>(Installments.checkRequest(AccountType.EWALLET, 100, 3, FeeRule.None))
        assertIs<Check.Refused>(Installments.checkRequest(AccountType.PAY_LATER, 0, 3, FeeRule.None))
        assertIs<Check.Refused>(Installments.checkRequest(AccountType.PAY_LATER, 100, 0, FeeRule.None))
        assertIs<Check.Refused>(Installments.checkRequest(AccountType.PAY_LATER, 100, 37, FeeRule.None))
        assertIs<Check.Refused>(Installments.checkRequest(AccountType.PAY_LATER, 100, 3, FeeRule.PerInstallment(-1)))
        assertIs<Check.Refused>(Installments.checkRequest(AccountType.PAY_LATER, 100, 3, FeeRule.RatePerPeriod(10_001)))
    }

    @Test
    fun interestRoundsAtHalfACentavoOnTheRemainingPrincipal() {
        val rows = Installments.generate(100, 2, PlanEvery.MONTH, nov10, FeeRule.RatePerPeriod(100))
        assertEquals(listOf(1L, 1L), rows.map { it.feeMinor })
        assertEquals(0L, Installments.generate(49, 1, PlanEvery.MONTH, nov10, FeeRule.RatePerPeriod(100)).single().feeMinor)
    }

    @Test
    fun requestLimitsIncludeTheEndpointAndRejectOneBeyond() {
        val type = AccountType.CREDIT_CARD
        assertEquals(Check.Ok, Installments.checkRequest(type, Money.MAX_MINOR, 36, FeeRule.RatePerPeriod(10_000)))
        assertEquals(Check.Ok, Installments.checkRequest(type, 100, 1, FeeRule.Total(Money.MAX_MINOR)))
        assertIs<Check.Refused>(Installments.checkRequest(type, 100, 1, FeeRule.Total(Money.MAX_MINOR + 1)))
        assertIs<Check.Refused>(Installments.checkRequest(type, Money.MAX_MINOR + 1, 1, FeeRule.None))
        assertIs<Check.Refused>(Installments.checkRequest(type, 100, 1, FeeRule.RatePerPeriod(-1)))
    }

    @Test
    fun existingPlansNeedOrderedPositiveRowsWithinTheTotalLimit() {
        val type = AccountType.PAY_LATER
        val first = Installment(1, nov10, 100)
        val next = Installment(2, LocalDate(2026, 12, 10), 100)
        assertEquals(Check.Ok, Installments.checkExisting(type, listOf(first, next)))
        assertIs<Check.Refused>(Installments.checkExisting(type, emptyList()))
        assertIs<Check.Refused>(Installments.checkExisting(type, listOf(first, next.copy(dueDay = LocalDate(2026, 11, 9)))))
        assertIs<Check.Refused>(Installments.checkExisting(type, listOf(first.copy(principalMinor = 0))))
        assertIs<Check.Refused>(Installments.checkExisting(type, listOf(first, next.copy(feeMinor = -1))))
        assertIs<Check.Refused>(Installments.checkExisting(type, listOf(first, next.copy(principalMinor = Money.MAX_MINOR))))
    }

    @Test
    fun cashFlowCountsARepaymentAsCashOutAndACreditPurchaseNotAtAll() {
        fun acct(id: String, t: AccountType) = FinancialAccount(id, id, t, "PHP", 0, LocalDate(2026, 1, 1))
        fun tx(id: String, type: TxType, amount: Long, from: String, to: String? = null) = Transaction(id, type, amount, "PHP", 0, LocalDate(2026, 11, 7), from, toAccountId = to)
        val d = MintData(
            accounts = listOf(acct("bank", AccountType.BANK), acct("wallet", AccountType.EWALLET), acct("later", AccountType.PAY_LATER)),
            transactions = listOf(
                tx("pay", TxType.INCOME, 100_000, "bank"),
                tx("buy", TxType.EXPENSE, 30_000, "later"),
                tx("fee", TxType.FEE, 500, "later"),
                tx("repay", TxType.TRANSFER, 10_000, "wallet", "later"),
                tx("move", TxType.TRANSFER, 5_000, "bank", "wallet"),
                tx("coffee", TxType.EXPENSE, 200, "wallet"),
            ),
        )
        val flow = Installments.cashFlow(d, LocalDate(2026, 11, 1), LocalDate(2026, 12, 1), "PHP")
        assertEquals(100_000L, flow.inflowMinor)
        assertEquals(10_200L, flow.outflowMinor)
        assertEquals(89_800L, flow.netMinor)
    }

    @Test
    fun viewsForEveryPlanMatchEachPlanOnItsOwn() {
        val day = LocalDate(2026, 11, 7)
        fun plan(id: String) = InstallmentPlan(id, "card", id, "PHP", totalMinor = 3_000, startDay = day, every = PlanEvery.MONTH, installments = (1..3).map { Installment(it, LocalDate(2026, 11 + (it % 2), it), 1_000, 50) })
        fun tx(id: String, type: TxType, amount: Long, planId: String?, no: Int? = null, rows: List<PlanPaymentAllocation> = emptyList(), status: TxStatus = TxStatus.POSTED, kind: FeeKind? = null) =
            Transaction(id, type, amount, "PHP", 0, day, "cash", toAccountId = "card", planId = planId, planNo = no, planAllocations = rows, status = status, feeKind = kind)
        val data = MintData(plans = listOf(plan("a"), plan("b"), plan("c")), transactions = listOf(
            tx("1", TxType.TRANSFER, 700, "a"),
            tx("2", TxType.TRANSFER, 900, "a", rows = listOf(PlanPaymentAllocation("a", 400, 2), PlanPaymentAllocation("b", 500))),
            tx("3", TxType.FEE, 50, "a", no = 1),
            tx("4", TxType.FEE, 25, "b", no = 2, kind = FeeKind.LATE),
            tx("5", TxType.REFUND, 1_200, "b"),
            tx("6", TxType.TRANSFER, 999, "c", status = TxStatus.VOIDED),
        ))
        assertEquals(data.plans.map { Installments.view(data, it, day) }, Installments.views(data, day))
    }
}
