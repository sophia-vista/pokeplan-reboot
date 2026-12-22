package app.pokeplan.ui

import androidx.compose.ui.text.font.FontWeight
import app.pokeplan.ui.theme.degreeSafe
import kotlin.test.Test
import kotlin.test.assertEquals

class DegreeSignTest {
    @Test
    fun onlyTheDegreeSignTakesTheRegularWeight() {
        val t = degreeSafe("33.1 to 35.4 °C")
        assertEquals("33.1 to 35.4 °C", t.text)
        val span = t.spanStyles.single()
        assertEquals("°", t.text.substring(span.start, span.end))
        assertEquals(FontWeight.Normal, span.item.fontWeight)
    }
}
