package app.pokeplan.ui

import app.pokeplan.ui.theme.GLYPH_GRID
import app.pokeplan.ui.theme.GlyphBlanks
import app.pokeplan.ui.theme.glyphBlank
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HeaderEdgeTest {
    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "assets/pixelarticons").isDirectory }

    @Test
    fun everyKeyGlyphKnowsItsBlankEdge() {
        val used = File(root, "composeApp/src/commonMain/kotlin").walk().filter { it.extension == "kt" }
            .flatMap { Regex("(?:GlyphKey|PixelIconButton)\\(\\s*\"([a-z0-9-]+)\"").findAll(it.readText()).map { m -> m.groupValues[1] } }.toSet()
        assertTrue(used.size > 10)
        (used + GlyphBlanks.keys).forEach { glyph ->
            val image = ImageIO.read(File(root, "assets/pixelarticons/$glyph.png"))
            assertEquals(GLYPH_GRID, image.width, glyph)
            val inked = (0 until image.width).filter { x -> (0 until image.height).any { y -> image.getRGB(x, y) ushr 24 != 0 } }
            assertEquals(listOf(glyphBlank(glyph), glyphBlank(glyph)), listOf(inked.first(), image.width - 1 - inked.last()), glyph)
        }
    }
}
