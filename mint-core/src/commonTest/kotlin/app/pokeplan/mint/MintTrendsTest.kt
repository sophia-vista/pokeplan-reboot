package app.pokeplan.mint

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MintTrendsTest {
    private val today = LocalDate(2026, 12, 28)
    private val half = TrendSpan.HALF_YEAR

    private fun day(month: Int, day: Int = 15) = LocalDate(2026, month, day)

    private fun account(id: String, type: AccountType = AccountType.BANK, opening: Long = 0, from: LocalDate = day(1, 1), currency: String = "PHP") =
        FinancialAccount(id, id, type, currency, opening, from)

    private var next = 0

    private fun tx(type: TxType, minor: Long, on: LocalDate, account: String = "bank", to: String? = null, category: String? = null) =
        Transaction("t${next++}", type, minor, "PHP", on.toEpochDays() * 86_400_000L, on, account, to, category)

    private fun data(accounts: List<FinancialAccount>, vararg txs: Transaction) =
        MintData(accounts = accounts, categories = MintRules.seedCategories(), transactions = txs.toList())

    private fun months(d: MintData) = MintTrends.periods(d, half, today)
    private fun flow(d: MintData) = MintTrends.flow(d, months(d))
    private fun net(d: MintData, span: TrendSpan = half) = MintTrends.net(d, MintTrends.periods(d, span, today), today)

    @Test
    fun sixMonthsEndWithTheRunningOne() {
        val d = data(listOf(account("bank")), tx(TxType.EXPENSE, 100, day(7, 1)))
        val p = months(d)
        assertEquals(listOf(7, 8, 9, 10, 11, 12), p.map { it.from.monthNumber })
        assertEquals(day(7, 1), p.first().from)
        assertEquals(day(8, 1), p.first().endExclusive)
        assertEquals(listOf(false, false, false, false, false, true), p.map { it.running })
        assertEquals(LocalDate(2026, 12, 31), p.last().lastDay)
    }

    @Test
    fun twelveMonthsCrossTheYearAndFebruaryKeepsItsLength() {
        val on = LocalDate(2027, 3, 31)
        val p = MintTrends.periods(data(listOf(account("bank"))), TrendSpan.YEAR, on)
        assertEquals(LocalDate(2026, 4, 1), p.first().from)
        assertEquals(LocalDate(2027, 2, 28), p[10].lastDay)
    }

    @Test
    fun weeksFollowTheDayTheWeekStarts() {
        val d = data(listOf(account("bank")))
        val monday = MintTrends.periods(d, TrendSpan.WEEKS, today)
        val sunday = MintTrends.periods(d, TrendSpan.WEEKS, today, DayOfWeek.SUNDAY)
        assertEquals(8, monday.size)
        assertEquals(LocalDate(2026, 12, 28), monday.last().from)
        assertEquals(LocalDate(2026, 12, 27), sunday.last().from)
        assertTrue(monday.zipWithNext().all { (a, b) -> a.endExclusive == b.from })
    }

    @Test
    fun aTransferBetweenOwnAccountsIsNeitherMoneyInNorSpentAndLeavesTheNetPositionAlone() {
        val d = data(
            listOf(account("bank", opening = 100_000), account("wallet", AccountType.EWALLET)),
            tx(TxType.TRANSFER, 40_000, day(11), to = "wallet"),
        )
        val november = flow(d)[4]
        assertEquals(0L, november.inMinor)
        assertEquals(0L, november.spentMinor)
        assertEquals(100_000L, net(d).points[4].netMinor)
        assertEquals(100_000L, net(d).points[5].netMinor)
    }

    @Test
    fun onlyTheFeeOfATransferIsSpent() {
        val d = data(
            listOf(account("bank", opening = 100_000), account("wallet", AccountType.EWALLET)),
            tx(TxType.TRANSFER, 40_000, day(11), to = "wallet").copy(feeMinor = 1_500, categoryId = "cat-bills"),
        )
        assertEquals(1_500L, flow(d)[4].spentMinor)
        assertEquals(98_500L, net(d).points[4].netMinor)
        assertEquals(1_500L, MintTrends.categories(d, months(d)).single { it.categoryId == "cat-bills" }.spentMinor[4])
    }

    @Test
    fun aCardPurchaseIsSpentOnceOnItsDayAndItsRepaymentIsNot() {
        val d = data(
            listOf(account("bank", opening = 500_000), account("card", AccountType.CREDIT_CARD)),
            tx(TxType.EXPENSE, 120_000, day(10), "card", category = "cat-shopping"),
            tx(TxType.TRANSFER, 120_000, day(11), to = "card"),
        )
        assertEquals(listOf(0L, 0L, 0L, 120_000L, 0L, 0L), flow(d).map { it.spentMinor })
        val line = net(d).points.map { it.netMinor }
        assertEquals(380_000L, line[3])
        assertEquals(380_000L, line[4])
    }

    @Test
    fun anInstalmentPurchaseIsSpentInFullInItsMonthAndNoInstalmentAddsToIt() {
        val purchase = tx(TxType.EXPENSE, 600_000, day(9, 10), "later", category = "cat-shopping").copy(planId = "p")
        val plan = InstallmentPlan("p", "later", "Phone", "PHP", purchase.id, 600_000, day(9, 10), PlanEvery.MONTH, installments = Installments.generate(600_000, 3, PlanEvery.MONTH, day(10, 5), FeeRule.None))
        val pay = listOf(10, 11, 12).map { tx(TxType.TRANSFER, 200_000, day(it, 5), to = "later").copy(planId = "p") }
        val d = data(listOf(account("bank", opening = 1_000_000), account("later", AccountType.PAY_LATER)), purchase, *pay.toTypedArray()).copy(plans = listOf(plan))
        assertEquals(listOf(0L, 0L, 600_000L, 0L, 0L, 0L), flow(d).map { it.spentMinor })
        assertEquals(listOf(400_000L, 400_000L, 400_000L, 400_000L), net(d).points.drop(2).map { it.netMinor })
        assertEquals(listOf(0L, 600_000L), MintTrends.categories(d, months(d)).single().spentMinor.filterNotNull().distinct().sorted())
    }

    @Test
    fun anInstalmentFeeIsSpentInTheMonthItWasBilled() {
        val d = data(
            listOf(account("bank", opening = 1_000_000), account("later", AccountType.PAY_LATER)),
            tx(TxType.EXPENSE, 300_000, day(9), "later"),
            tx(TxType.FEE, 4_000, day(10), "later").copy(feeKind = FeeKind.INTEREST),
        )
        assertEquals(4_000L, flow(d)[3].spentMinor)
        assertEquals(696_000L, net(d).points[3].netMinor)
    }

    @Test
    fun payLaterCountsTheWayTheOverviewCountsIt() {
        val base = data(
            listOf(account("bank", opening = 1_000_000), account("later", AccountType.PAY_LATER)),
            tx(TxType.EXPENSE, 300_000, day(9), "later"),
        )
        val none = base.copy(settings = base.settings.copy(overviewPayLater = PayLaterCount.NONE))
        assertEquals(1_000_000L, net(none).points[2].netMinor)
        PayLaterCount.entries.forEach { choice ->
            val d = base.copy(settings = base.settings.copy(overviewPayLater = choice))
            assertEquals(MintRules.netPosition(d, today)["PHP"], net(d).points.last().netMinor)
        }
    }

    @Test
    fun eachPartOfASplitCountsOnceInItsOwnCategory() {
        val split = tx(TxType.EXPENSE, 100_000, day(11)).copy(splits = listOf(TransactionSplit("cat-food", 70_000), TransactionSplit("cat-transport", 30_000)))
        val d = data(listOf(account("bank")), split, tx(TxType.EXPENSE, 5_000, day(11), category = "cat-food"))
        val rows = MintTrends.categories(d, months(d)).associate { it.categoryId to it.spentMinor[4] }
        assertEquals(mapOf<String?, Long?>("cat-food" to 75_000L, "cat-transport" to 30_000L), rows)
        assertEquals(105_000L, flow(d)[4].spentMinor)
    }

    @Test
    fun theCategoriesOfAMonthAddUpToWhatWasSpentInIt() {
        val d = data(
            listOf(account("bank", opening = 900_000), account("wallet"), account("card", AccountType.CREDIT_CARD)),
            tx(TxType.EXPENSE, 80_000, day(8), category = "cat-food"),
            tx(TxType.EXPENSE, 20_000, day(8)),
            tx(TxType.EXPENSE, 33_333, day(9), "card").copy(splits = listOf(TransactionSplit("cat-food", 11_111), TransactionSplit(null, 22_222))),
            tx(TxType.REFUND, 5_000, day(10), category = "cat-food"),
            tx(TxType.TRANSFER, 60_000, day(10), to = "wallet").copy(feeMinor = 700),
            tx(TxType.FEE, 900, day(11), "card"),
            tx(TxType.INCOME, 12_000, day(11), category = "cat-dining").copy(iou = true),
            tx(TxType.EXPENSE, 44_000, day(12, 27), category = "cat-dining"),
        )
        val rows = MintTrends.categories(d, months(d))
        flow(d).forEachIndexed { i, point -> assertEquals(point.spentMinor, rows.sumOf { it.spentMinor[i] ?: 0L }, "month $i") }
    }

    @Test
    fun aRefundTakesOffSpendingAndIsNotMoneyIn() {
        val d = data(listOf(account("bank")), tx(TxType.EXPENSE, 10_000, day(10), category = "cat-food"), tx(TxType.REFUND, 4_000, day(11), category = "cat-food"))
        val points = flow(d)
        assertEquals(0L, points[4].inMinor)
        assertEquals(-4_000L, points[4].spentMinor)
        assertEquals(4_000L, points[4].differenceMinor)
    }

    @Test
    fun pendingAndExcludedRecordsAreInNoChart() {
        val d = data(
            listOf(account("bank", opening = 50_000)),
            tx(TxType.EXPENSE, 10_000, day(11), category = "cat-food").copy(status = TxStatus.PENDING),
            tx(TxType.EXPENSE, 20_000, day(11), category = "cat-food").copy(status = TxStatus.EXCLUDED),
        )
        assertFalse(months(d)[4].recorded)
        assertTrue(MintTrends.categories(d, months(d)).isEmpty())
        assertEquals(50_000L, net(d).points.last().netMinor)
    }

    @Test
    fun anotherCurrencyIsNeverAddedIn() {
        val d = data(
            listOf(account("bank", opening = 50_000), account("usd", opening = 90_000, currency = "USD")),
            tx(TxType.EXPENSE, 10_000, day(11), "usd", category = "cat-food").copy(currency = "USD"),
        )
        assertFalse(months(d)[4].recorded)
        assertEquals(50_000L, net(d).points.last().netMinor)
        val dollars = MintTrends.periods(d, half, today, currency = "USD")
        assertEquals(10_000L, MintTrends.flow(d, dollars, "USD")[4].spentMinor)
        assertEquals(80_000L, MintTrends.net(d, dollars, today, "USD").points.last().netMinor)
    }

    @Test
    fun aMonthWithNothingRecordedIsAGapAndNotAZero() {
        val d = data(
            listOf(account("bank", opening = 100_000, from = day(7, 1))),
            tx(TxType.EXPENSE, 10_000, day(7, 3), category = "cat-food"),
            tx(TxType.EXPENSE, 20_000, day(8), category = "cat-food"),
            tx(TxType.EXPENSE, 30_000, day(10), category = "cat-food"),
        )
        assertEquals(listOf(true, true, false, true, false, false), months(d).map { it.recorded })
        assertEquals(listOf(90_000L, 70_000L, null, 40_000L, null, 40_000L), net(d).points.map { it.netMinor })
        val food = MintTrends.categories(d, months(d)).single()
        assertNull(food.spentMinor[2])
        assertEquals(20_000L, food.usualMinor)
    }

    @Test
    fun aRecordedMonthWithoutTheCategoryCountsAsZeroInWhatIsUsual() {
        val d = data(
            listOf(account("bank")),
            tx(TxType.EXPENSE, 30_000, day(9, 1), category = "cat-shopping"),
            tx(TxType.EXPENSE, 10_000, day(10), category = "cat-food"),
            tx(TxType.EXPENSE, 10_000, day(11), category = "cat-food"),
            tx(TxType.EXPENSE, 90_000, day(12), category = "cat-shopping"),
        )
        val shopping = MintTrends.categories(d, months(d)).first()
        assertEquals("cat-shopping", shopping.categoryId)
        assertEquals(listOf(null, null, 30_000L, 0L, 0L, 90_000L), shopping.spentMinor)
        assertEquals(10_000L, shopping.usualMinor)
        assertEquals(90_000L, shopping.nowMinor)
    }

    @Test
    fun theRunningMonthAndOneBegunLateAreLeftOutOfWhatIsUsual() {
        val d = data(
            listOf(account("bank")),
            tx(TxType.INCOME, 5_000, day(8, 20)),
            tx(TxType.INCOME, 100_000, day(9)), tx(TxType.EXPENSE, 60_000, day(9)),
            tx(TxType.INCOME, 100_000, day(10)), tx(TxType.EXPENSE, 80_000, day(10)),
            tx(TxType.INCOME, 900_000, day(12, 2)),
        )
        val points = flow(d)
        assertTrue(points[1].period.beginning)
        assertEquals(30_000L, MintTrends.usualDifference(points))
    }

    @Test
    fun oneWholeMonthIsNotYetWhatIsUsual() {
        val d = data(listOf(account("bank")), tx(TxType.EXPENSE, 60_000, day(11, 2), category = "cat-food"), tx(TxType.EXPENSE, 1_000, day(12, 2), category = "cat-food"))
        assertNull(MintTrends.usualDifference(flow(d)))
        assertNull(MintTrends.categories(d, months(d)).single().usualMinor)
    }

    @Test
    fun aMonthIsWholeWhenRecordsBeganInItsFirstWeek() {
        fun began(on: Int) = months(data(listOf(account("bank")), tx(TxType.EXPENSE, 1_000, day(10, on))))[3].whole
        assertTrue(began(7))
        assertFalse(began(8))
    }

    @Test
    fun theLastPointIsTheNetPositionOfTheOverview() {
        val d = data(
            listOf(account("bank", opening = 100_000), account("card", AccountType.CREDIT_CARD, 30_000), account("hidden", opening = 7_000).copy(hideFromTotal = true)),
            tx(TxType.EXPENSE, 10_000, day(9)),
            tx(TxType.EXPENSE, 5_000, day(12, 28), "card"),
            tx(TxType.ADJUSTMENT, 2_000, day(12, 28)),
        )
        val line = net(d)
        assertEquals(MintRules.netPosition(d, today)["PHP"], line.points.last().netMinor)
        assertEquals(57_000L, line.points.last().netMinor)
        assertEquals(60_000L, line.points[2].netMinor)
    }

    @Test
    fun moneyAlreadyInAnAccountThatWasAddedIsToldApartFromMoneySaved() {
        val d = data(
            listOf(account("bank", opening = 100_000, from = day(7, 1)), account("savings", opening = 200_000, from = day(10, 4)), account("loan", AccountType.LOAN, 50_000, day(11, 4))),
            tx(TxType.INCOME, 10_000, day(7, 2)),
            tx(TxType.INCOME, 10_000, day(12, 2)),
        )
        val line = net(d)
        assertEquals(listOf(110_000L, null, null, 310_000L, 260_000L, 270_000L), line.points.map { it.netMinor })
        assertEquals(listOf(0L, 0L, 0L, 200_000L, -50_000L, 0L), line.points.map { it.addedMinor })
        assertEquals(160_000L, line.changeMinor)
        assertEquals(150_000L, line.addedMinor)
        assertEquals(2, line.addedCount)
        assertEquals(day(7, 1), line.first?.period?.from)
    }

    @Test
    fun theFirstAccountsAreTheStartOfTheLineAndNotAnAddition() {
        val d = data(listOf(account("bank", opening = 100_000, from = day(10, 9))))
        val line = net(d)
        assertEquals(listOf(null, null, null, 100_000L, null, 100_000L), line.points.map { it.netMinor })
        assertEquals(0L, line.addedMinor)
        assertEquals(0L, line.changeMinor)
    }

    @Test
    fun aRecordFromBeforeTheAccountWasAddedStretchesTheAccountBack() {
        val d = data(listOf(account("bank", opening = 100_000, from = day(12, 5))), tx(TxType.EXPENSE, 20_000, day(10)))
        val points = net(d).points
        assertNull(points[2].netMinor)
        assertEquals(80_000L, points[3].netMinor)
        assertEquals(80_000L, points[5].netMinor)
    }

    @Test
    fun anArchivedAccountStaysInTheMonthsItWasUsed() {
        val accounts = listOf(account("bank", opening = 100_000), account("old", opening = 60_000).copy(status = AccountStatus.ARCHIVED))
        val emptied = data(accounts, tx(TxType.EXPENSE, 10_000, day(8), "old"), tx(TxType.TRANSFER, 50_000, day(10), "old", "bank"), tx(TxType.EXPENSE, 5_000, day(11)))
        assertEquals(listOf(null, 150_000L, null, 150_000L, 145_000L, 145_000L), net(emptied).points.map { it.netMinor })
        assertEquals(0L, net(emptied).leftMinor)
        val kept = data(accounts, tx(TxType.EXPENSE, 10_000, day(8), "old"), tx(TxType.EXPENSE, 5_000, day(11)))
        assertEquals(listOf(null, 150_000L, null, null, 95_000L, 95_000L), net(kept).points.map { it.netMinor })
        assertEquals(50_000L, net(kept).leftMinor)
        assertEquals(1, net(kept).leftCount)
    }

    @Test
    fun thisMonthIsComparedWithTheSameDaysOfTheMonthBefore() {
        val d = data(
            listOf(account("bank")),
            tx(TxType.EXPENSE, 1_000, day(10, 2), category = "cat-food"),
            tx(TxType.EXPENSE, 7_000, day(11, 28), category = "cat-food"),
            tx(TxType.EXPENSE, 9_000, day(11, 29), category = "cat-food"),
        )
        assertEquals(SameDaysBefore(day(11, 28), 7_000), MintTrends.sameDaysBefore(d, months(d), today, "cat-food"))
        assertEquals(0L, MintTrends.sameDaysBefore(d, months(d), today, "cat-fun")?.spentMinor)
    }

    @Test
    fun theLastDayOfAShorterMonthStandsInForAMissingDay() {
        val on = LocalDate(2027, 3, 31)
        val d = data(listOf(account("bank")), tx(TxType.EXPENSE, 1_000, LocalDate(2027, 1, 2), category = "cat-food"), tx(TxType.EXPENSE, 3_000, LocalDate(2027, 2, 28), category = "cat-food"))
        assertEquals(SameDaysBefore(LocalDate(2027, 2, 28), 3_000), MintTrends.sameDaysBefore(d, MintTrends.periods(d, half, on), on, "cat-food"))
    }

    @Test
    fun thereIsNothingToCompareWithBeforeAWholeMonth() {
        val d = data(listOf(account("bank")), tx(TxType.EXPENSE, 1_000, day(11, 20), category = "cat-food"))
        assertNull(MintTrends.sameDaysBefore(d, months(d), today, "cat-food"))
    }

    @Test
    fun aNewPlayerOpensOnWeeks() {
        val fresh = data(listOf(account("bank")), tx(TxType.EXPENSE, 1_000, day(12, 10)))
        val settled = data(listOf(account("bank")), tx(TxType.EXPENSE, 1_000, day(11, 3)))
        assertEquals(TrendSpan.WEEKS, MintTrends.opening(fresh, today))
        assertEquals(TrendSpan.WEEKS, MintTrends.opening(MintData(), today))
        assertEquals(half, MintTrends.opening(settled, today))
    }

    @Test
    fun anEmptyMintHasNoPoints() {
        val d = MintData()
        assertTrue(net(d).points.all { it.netMinor == null })
        assertNull(net(d).first)
        assertNull(net(d).changeMinor)
        assertTrue(MintTrends.categories(d, months(d)).isEmpty())
    }

    @Test
    fun theAxisHoldsEveryValueOnRoundFigures() {
        assertEquals(TrendAxis(0, 5_000_000), MintTrends.axis(listOf(3_800_000, 4_320_000), fromZero = true))
        assertEquals(TrendAxis(4_000_000, 8_000_000), MintTrends.axis(listOf(5_230_000, 7_715_000), fromZero = false))
        assertEquals(TrendAxis(-200_000, 200_000), MintTrends.axis(listOf(-130_000, 40_000), fromZero = false))
        val cases = listOf(listOf(0L), listOf(1L), listOf(-1L, 1L), listOf(99_999L, 100_001L), listOf(Money.MAX_MINOR, -Money.MAX_MINOR), listOf(777L, 777L))
        for (values in cases) for (zero in listOf(true, false)) {
            val axis = MintTrends.axis(values, zero)
            assertTrue(axis.lowMinor < axis.highMinor)
            assertTrue(values.all { it in axis.lowMinor..axis.highMinor })
            if (zero) assertTrue(0L in axis.lowMinor..axis.highMinor)
        }
    }

    @Test
    fun aChartFigureIsRoundedToTheWholePeso() {
        assertEquals("\u20B177,150", Money.whole(7_715_049, "PHP"))
        assertEquals("\u20B177,151", Money.whole(7_715_050, "PHP"))
        assertEquals("-\u20B11,700", Money.whole(-170_000, "PHP"))
        assertEquals("\u20B10", Money.whole(-49, "PHP"))
        assertEquals("JPY 1,234", Money.whole(1_234, "JPY"))
        assertFalse(Money.whole(7_715_049, "PHP", hidden = true).any { it.isDigit() })
    }

    @Test
    fun axisFiguresAreShortAndInOneStyle() {
        fun label(minor: Long, low: Long, high: Long, currency: String = "PHP") = MintTrends.axisLabel(minor, TrendAxis(low, high), currency)
        assertEquals("50K", label(5_000_000, 0, 5_000_000))
        assertEquals("0", label(0, 0, 5_000_000))
        assertEquals("7,500", label(750_000, 0, 750_000))
        assertEquals("12.5K", label(1_250_000, 0, 2_500_000))
        assertEquals("1.25M", label(125_000_000, 0, 250_000_000))
        assertEquals("-20K", label(-2_000_000, -2_000_000, 2_000_000))
        assertEquals("5K", label(500_000, 500_000, 1_000_000))
        assertEquals("50K", label(50_000, 0, 50_000, "JPY"))
    }
}
