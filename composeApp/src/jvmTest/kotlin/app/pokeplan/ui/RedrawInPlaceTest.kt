package app.pokeplan.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.theme.PixelTheme
import app.pokeplan.ui.world.TileBox
import org.jetbrains.skia.EncodedImageFormat
import kotlin.test.Test
import kotlin.test.assertTrue
import org.junit.Rule

@OptIn(ExperimentalComposeUiApi::class)
class RedrawInPlaceTest {
    @get:Rule val uiThread = UiThread()
    @Test
    fun aSpriteStaysAfterItsPokemonEvolvesInPlace() {
        var form by mutableIntStateOf(4)
        val scene = ImageComposeScene(width = 300, height = 300, density = Density(1f, 1f)) { PixelTheme { AnimatedSprite(form, false, "x", size = 200.dp, animate = false) } }
        var nanos = 0L
        fun draw(frames: Int): Int {
            repeat(frames) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(20) }
            return scene.render(nanos).encodeToData(EncodedImageFormat.PNG)!!.bytes.size
        }
        val before = draw(60)
        form = 5
        val after = draw(60)
        scene.close()
        assertTrue(before > 800 && after > 800, "the sprite is drawn before ($before) and after ($after) the form changes")
    }

    @Test
    fun aTileBoxChangedInPlaceDrawsWhatAFreshOneDraws() {
        fun frames(content: @Composable () -> Unit, change: (() -> Unit)?): ByteArray {
            val scene = ImageComposeScene(width = 300, height = 300, density = Density(1f, 1f)) { PixelTheme { content() } }
            var nanos = 0L
            fun draw(n: Int): ByteArray { repeat(n) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(20) }; return scene.render(nanos).encodeToData(EncodedImageFormat.PNG)!!.bytes }
            draw(60)
            change?.invoke()
            val out = draw(60)
            scene.close()
            return out
        }
        fun box(id: String) = @Composable { TileBox(id, emptyList(), animate = false) { Text("x") } }
        var dungeon by mutableStateOf("mt-ember")
        val changed = frames({ box(dungeon)() }, { dungeon = "sky-pillar" })
        val fresh = frames(box("sky-pillar"), null)
        assertTrue(changed.contentEquals(fresh), "a card whose dungeon changed is drawn in the new dungeon's tiles, not the old one's")
    }
}
