package app.pokeplan.ui.gear

import kotlin.test.Test
import kotlin.test.assertEquals

class CurrencyBoardTest {
    private val home = "PHP"
    private val board = listOf("JPY", "VND", "USD", "CAD")

    @Test
    fun changingARowToANewCurrencyReplacesItInPlace() {
        val b = Currencies.change(home, board, "VND", "EUR")
        assertEquals(home, b.home)
        assertEquals(listOf("JPY", "EUR", "USD", "CAD"), b.board)
    }

    @Test
    fun changingTheTopRowChangesTheHomeCurrency() {
        val b = Currencies.change(home, board, "PHP", "GBP")
        assertEquals("GBP", b.home)
        assertEquals(board, b.board)
    }

    @Test
    fun aCurrencyAlreadyOnTheBoardSwapsPlacesSoNoCodeShowsTwice() {
        val b = Currencies.change(home, board, "JPY", "CAD")
        assertEquals(home, b.home)
        assertEquals(listOf("CAD", "VND", "USD", "JPY"), b.board)
        val toHome = Currencies.change(home, board, "USD", "PHP")
        assertEquals("USD", toHome.home)
        assertEquals(listOf("JPY", "VND", "PHP", "CAD"), toHome.board)
    }

    @Test
    fun moveShiftsOneRowAndTheTopRowIsHome() {
        assertEquals(listOf("JPY", "USD", "VND", "CAD"), Currencies.move(home, board, "USD", up = true).board)
        val top = Currencies.move(home, board, "JPY", up = true)
        assertEquals("JPY", top.home)
        assertEquals(listOf("PHP", "VND", "USD", "CAD"), top.board)
        val edge = Currencies.move(home, board, "PHP", up = true)
        assertEquals(home, edge.home)
        assertEquals(board, edge.board)
        assertEquals(board, Currencies.move(home, board, "CAD", up = false).board)
    }

    @Test
    fun removeKeepsAtLeastOneRow() {
        assertEquals(listOf("JPY", "USD", "CAD"), Currencies.remove(home, board, "VND").board)
        assertEquals("JPY", Currencies.remove(home, board, "PHP").home)
        val last = Currencies.remove("USD", emptyList(), "USD")
        assertEquals("USD", last.home)
    }

    @Test
    fun addAppendsOnceAndStopsAtTheLimit() {
        assertEquals(board + "EUR", Currencies.add(home, board, "EUR").board)
        assertEquals(board, Currencies.add(home, board, "USD").board)
        val full = (1 until Currencies.MAX_ROWS).map { "C$it" }
        assertEquals(full, Currencies.add(home, full, "ZZZ").board)
    }
}
