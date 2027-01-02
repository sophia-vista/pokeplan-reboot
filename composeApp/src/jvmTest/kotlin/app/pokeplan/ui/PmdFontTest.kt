package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.theme.PixelTheme
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.PmdFont
import app.pokeplan.ui.theme.PmdText
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.Bitmap
import org.junit.Rule

@OptIn(ExperimentalComposeUiApi::class)
class PmdFontTest {
    @get:Rule val uiThread = UiThread()

    private val font = runBlocking { PmdFont.load()!! }

    @Test
    fun theLinesCutBeforeAreUnchanged() {
        val table = runBlocking { res.Res.readBytes("files/fonts/pmd-dialogue.tsv").decodeToString() }.lines().toSet()
        val before = javaClass.getResource("/pmd-dialogue-sheet.tsv")!!.readText().lines().filter { it.isNotBlank() }
        assertEquals(91, before.size)
        for (line in before) assertTrue(line in table, "changed or missing: $line")
    }

    @Test
    fun theNewLettersAreDrawnBySheet() {
        for (text in listOf("Piña, ₱1,240 (50%)", "ÉCOLE", "Nicer pond \u20bd8,000", "Niño & Zoë")) assertTrue(font.exact(text), text)
        assertEquals("ñ ₱", font.clean("ñ ₱"))
    }

    private fun render(content: @Composable () -> Unit): ByteArray {
        val scene = pumpedScene(width = 600, height = 300, density = Density(2f, 1f)) { PixelTheme { Box(Modifier.background(Color.Magenta).padding(20.dp)) { content() } } }
        val n = settleScene(scene, 0L, 40)
        val image = pumpFrame(scene, n)
        val bitmap = Bitmap.makeFromImage(image)
        val pixels = bitmap.readPixels()!!
        image.close()
        bitmap.close()
        scene.close()
        return pixels
    }

    @Test
    fun accentedCapitalsStayInsideTheirLines() {
        val text = "ÉÀÑÖÜ ÉÀÑÖÜ"
        val cases: List<Pair<String, @Composable (Modifier) -> Unit>> = listOf(
            "title" to { m -> PixelTitle("ÉÀÑÖÜ", m) },
            "title wrapped" to { m -> PixelTitle(text, m.width(90.dp), maxLines = 3) },
            "text" to { m -> PmdText("ÉÀÑÖÜ", 4, m) },
            "text wrapped" to { m -> PmdText(text, 4, m.width(120.dp), maxLines = 3) },
        )
        for ((name, draw) in cases) {
            val open = render { draw(Modifier) }
            assertContentEquals(open, render { draw(Modifier.clipToBounds()) }, "$name: letters reach past their box")
            assertTrue(!open.contentEquals(render {}), "$name: nothing was drawn")
        }
    }
}
