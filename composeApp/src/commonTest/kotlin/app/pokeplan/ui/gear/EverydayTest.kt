package app.pokeplan.ui.gear

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EverydayTest {
    @Test fun tipAndSplit() {
        val s = Everyday.tipSplit(86.40, 15.0, 3)!!
        assertEquals(12.96, s.tip); assertEquals(99.36, s.total); assertEquals(33.12, s.each)
        assertNull(Everyday.tipSplit(-1.0, 10.0, 2)); assertNull(Everyday.tipSplit(10.0, 10.0, 0)); assertNull(Everyday.tipSplit(Double.NaN, 10.0, 2))
    }

    @Test fun percents() {
        assertEquals(25.0, Everyday.percentOf(12.5, 200.0)); assertEquals(50.0, Everyday.whatPercent(1.0, 2.0)); assertNull(Everyday.whatPercent(1.0, 0.0))
        assertEquals(-20.0, Everyday.percentChange(50.0, 40.0)); assertNull(Everyday.percentChange(0.0, 5.0))
    }

    @Test fun saleWithTaxOnTheReducedPrice() {
        val s = Everyday.sale(100.0, 30.0, 12.0)!!
        assertEquals(30.0, s.saved); assertEquals(70.0, s.afterDiscount); assertEquals(8.4, s.tax); assertEquals(78.4, s.total)
        assertNull(Everyday.sale(100.0, 120.0, 0.0))
    }

    @Test fun loanPayment() {
        val l = Everyday.loan(200_000.0, 6.0, 30.0)!!
        assertEquals(1199.10, l.monthly)
        assertTrue(l.interest > 230_000)
        assertEquals(100.0, Everyday.loan(1200.0, 0.0, 1.0)!!.monthly, "no interest is the principal over the months")
        assertNull(Everyday.loan(0.0, 5.0, 1.0)); assertNull(Everyday.loan(100.0, 5.0, 0.0))
    }

    @Test fun savingsGrowth() {
        assertEquals(1104.71, Everyday.savings(1000.0, 10.0, 1.0, 12)!!)
        assertEquals(1200.0, Everyday.savings(0.0, 0.0, 1.0, 12, 100.0)!!)
        assertNotNull(Everyday.savings(1000.0, 5.0, 10.0)); assertNull(Everyday.savings(-1.0, 5.0, 1.0))
    }

    @Test fun tripAndMoneyText() {
        assertEquals(12.5, Everyday.tripCost(100.0, 16.0, 2.0)); assertNull(Everyday.tripCost(100.0, 0.0, 2.0))
        assertEquals("12.50", Everyday.money(12.5)); assertEquals("0.05", Everyday.money(0.05)); assertEquals("-3.00", Everyday.money(-3.0))
    }

    @Test fun datesCountDaysWeeksAndTheDayOfTheYear() {
        val today = LocalDate(2026, 12, 28)
        assertEquals(listOf("48 days from today", "6 weeks and 6 days", "A Sunday, day 45 of the year"), Everyday.dateFacts(today, LocalDate(2027, 2, 14)))
        assertEquals(listOf("14 days ago", "2 weeks", "A Monday, day 348 of the year"), Everyday.dateFacts(today, LocalDate(2026, 12, 14)))
        assertEquals(listOf("1 day from today", "A Tuesday, day 363 of the year"), Everyday.dateFacts(today, LocalDate(2026, 12, 29)))
        assertEquals(listOf("Today", "A Monday, day 362 of the year"), Everyday.dateFacts(today, today))
        assertEquals("8 days from today", Everyday.dateFacts(today, LocalDate(2027, 1, 5)).first())
        assertEquals("1 week and 1 day", Everyday.dateFacts(today, LocalDate(2027, 1, 5))[1])
    }

    @Test fun datesMoveForwardsAndBack() {
        assertEquals(LocalDate(2027, 3, 16), Everyday.daysLater(LocalDate(2027, 2, 14), 30)); assertEquals("30 days later", Everyday.laterWords(30))
        assertEquals(LocalDate(2028, 2, 29), Everyday.daysLater(LocalDate(2028, 3, 1), -1)); assertEquals("1 day earlier", Everyday.laterWords(-1))
        assertNull(Everyday.daysLater(LocalDate(2027, 2, 14), Everyday.DAYS_MAX + 1)); assertNull(Everyday.daysLater(LocalDate(2027, 2, 14), Int.MIN_VALUE))
    }
}
