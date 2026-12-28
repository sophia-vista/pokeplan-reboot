package app.pokeplan.mint

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class ReceiptsTest {
    private val today = LocalDate(2026, 12, 28)
    private fun read(text: String, currency: String = "PHP") = Receipts.read(text.trimIndent(), currency, today)

    @Test
    fun aShopReceiptGivesItsTotalNameAndDay() {
        val r = read(
            """
            CORNER HARDWARE STORE
            12 Mabini Street, Quezon City
            VAT REG TIN 000-111-222-00000
            Tel. 8123-4567
            OFFICIAL RECEIPT
            Date: 12/27/2026 14:05
            Paint brush 2 x 120.00 240.00
            Wall paint 1,044.00
            Subtotal 1,284.00
            TOTAL PHP 1,284.00
            CASH 1,500.00
            CHANGE 216.00
            VATable Sales 1,146.43
            VAT Amount 137.57
            PTU Date Issued 01/05/2026
            """,
        )
        assertEquals(1_284_00L, r.amountMinor)
        assertEquals("Corner Hardware Store", r.shop)
        assertEquals(LocalDate(2026, 12, 27), r.day)
    }

    @Test
    fun theAmountDueWinsOverAPlainTotal() {
        assertEquals(560_00L, read("Cafe Uno\nTotal 500.00\nService charge 60.00\nAmount due 560.00").amountMinor)
    }

    @Test
    fun aTotalOnTheNextLineCounts() {
        assertEquals(89_50L, read("Bakery\nTOTAL\n₱89.50").amountMinor)
        assertEquals(89_50L, read("Bakery\nTOTAL\nPHP 89.50").amountMinor)
    }

    @Test
    fun twoDifferentTotalsStayEmpty() {
        assertNull(read("Shop\nTotal 100.00\nTotal 120.00").amountMinor)
        assertEquals(100_00L, read("Shop\nTotal 100.00\nTotal 100.00").amountMinor)
    }

    @Test
    fun countsDiscountsTaxAndChangeAreNeverTheTotal() {
        assertNull(read("Shop\nTotal items 12\nTotal discount 50.00\nTotal VAT 20.00\nChange 5.00").amountMinor)
        assertNull(read("Shop\nRice 60.00\nEggs 90.00").amountMinor)
    }

    @Test
    fun anotherCurrencyIsNotReadAsPesos() {
        assertNull(read("Shop\nTotal $12.00").amountMinor)
        assertEquals(12_00L, read("Shop\nTotal $12.00", "USD").amountMinor)
        assertNull(read("Shop\nTotal SGD 12.00").amountMinor)
    }

    @Test
    fun daysAreReadInManyWays() {
        val christmas = LocalDate(2026, 12, 25)
        listOf("2026-12-25", "25 Dec 2026", "December 25, 2026", "25-DEC-26", "12/25/2026", "25/12/26", "25.12.2026").forEach {
            assertEquals(christmas, read("Shop\n$it 10:30").day, it)
        }
        assertEquals(LocalDate(2026, 12, 3), read("Shop\n03/12/2026").day)
        assertNull(read("Shop\nValid until 07/31/2026").day)
        assertNull(read("Shop\n01/05/2020").day)
        assertNull(read("Shop\n12/30/2026").day)
    }

    @Test
    fun theShopIsNeverAGreetingAnAddressOrANumber() {
        assertEquals("Lola's Kitchen", read("WELCOME!\n0917 000 0000\nLola's Kitchen\n5 Rizal Avenue").shop)
        assertEquals("", read("OFFICIAL RECEIPT\n12/25/2026\n000-111").shop)
    }

    @Test
    fun aPaperThatIsNoReceiptGivesNothing() {
        assertFalse(read("").found)
        assertFalse(read("12345\n2020-01-01").found)
    }
}
