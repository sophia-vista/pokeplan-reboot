package app.pokeplan.ui

import org.jetbrains.skia.Data
import org.jetbrains.skia.Font
import org.jetbrains.skia.FontMgr
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DegreeSignTest {
    @Test
    fun theBoldDegreeSignIsOneRingAsWideAsItLooks() {
        val bytes = File("../assets/fonts/pokemon_dp_bold.ttf").readBytes()
        val face = assertNotNull(FontMgr.default.makeFromData(Data.makeFromBytes(bytes)))
        val font = Font(face, 100f)
        val degree = font.getStringGlyphs("°")
        val zero = font.getStringGlyphs("0")
        assertTrue(font.getWidths(degree).single() < font.getWidths(zero).single())
        assertEquals(font.getWidths(degree).single(), font.getBounds(degree).single().right + font.getWidths(degree).single() / 6, 1f)
    }
}
