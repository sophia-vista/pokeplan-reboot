package app.pokeplan.ui.gear

import app.pokeplan.app.platform.PdfText
import kotlin.test.Test
import kotlin.test.assertEquals

class PdfTextTest {
    private val doc = PdfText("Biology/notes.PDF", listOf("Cells and membranes", "Osmosis moves water", "More on osmosis"))

    @Test
    fun searchFindsEveryPageWithTheWords() {
        assertEquals(listOf(1, 2), doc.pagesMatching(" OSMOSIS "))
        assertEquals(emptyList(), doc.pagesMatching(""))
        assertEquals(emptyList(), doc.pagesMatching("mitosis"))
    }

    @Test
    fun theNoteTakesTheFileName() {
        assertEquals("Biology-notes", doc.noteName())
        assertEquals("PDF text", PdfText(".pdf", emptyList()).noteName())
    }
}
