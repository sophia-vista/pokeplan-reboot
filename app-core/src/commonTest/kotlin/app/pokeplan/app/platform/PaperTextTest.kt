package app.pokeplan.app.platform

import kotlin.test.Test
import kotlin.test.assertEquals

class PaperTextTest {
    private fun piece(text: String, left: Int, top: Int, height: Int = 20) = PaperPiece(text, left, top, left + 100, top + height)

    @Test
    fun aLabelAndItsAmountMeetOnOneLine() {
        val page = PaperPage(ByteArray(0), listOf(piece("Total", 10, 100), piece("Rice", 10, 60), piece("1,284.00", 400, 104), piece("60.00", 400, 57), piece("Corner Store", 150, 10)))
        assertEquals("Corner Store\nRice 60.00\nTotal 1,284.00", page.text)
    }

    @Test
    fun linesCloseTogetherStayApart() {
        assertEquals("one\ntwo\nthree", PaperText.lines(listOf(piece("one", 0, 0), piece("two", 200, 18), piece("three", 0, 36))))
        assertEquals("", PaperText.lines(listOf(piece("  ", 0, 0))))
    }

    @Test
    fun aPaperKeepsAtMostTwentyPages() {
        val page = PaperPage(ByteArray(0), listOf(piece("two words", 0, 0)))
        val paper = Paper(List(15) { page })
        assertEquals(PaperScanner.MAX_PAGES, (paper + paper).pages.size)
        assertEquals(30, paper.words)
    }
}
