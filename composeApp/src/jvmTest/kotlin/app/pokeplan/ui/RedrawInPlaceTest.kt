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
        val scene = pumpedScene(width = 300, height = 300, density = Density(1f, 1f)) { PixelTheme { AnimatedSprite(form, false, "x", size = 200.dp, animate = false) } }
        var nanos = 0L
        fun size(): Int = pumpFrame(scene, nanos).use { it.encodeToData(EncodedImageFormat.PNG)!!.bytes.size }
        fun draw(frames: Int): Int {
            nanos = settleScene(scene, nanos, frames)
            return size()
        }
        try {
            val before = draw(60)
            form = 5
            nanos = settleScene(scene, nanos, 60)
            var after = size()
            val until = System.currentTimeMillis() + 2_000
            while (after <= 800 && System.currentTimeMillis() < until) {
                nanos = settleScene(scene, nanos, 5)
                after = size()
                Thread.yield()
            }
            assertTrue(before > 800 && after > 800, "the sprite is drawn before ($before) and after ($after) the form changes")
        } finally {
            scene.close()
        }
    }

    @Test
    fun aTileBoxChangedInPlaceDrawsWhatAFreshOneDraws() {
        fun frames(content: @Composable () -> Unit, change: (() -> Unit)?): ByteArray {
            val scene = pumpedScene(width = 300, height = 300, density = Density(1f, 1f)) { PixelTheme { content() } }
            var nanos = 0L
            fun draw(n: Int): ByteArray {
                nanos = settleScene(scene, nanos, n)
                return pumpFrame(scene, nanos).use { it.encodeToData(EncodedImageFormat.PNG)!!.bytes }
            }
            try {
                draw(60)
                change?.invoke()
                return draw(60)
            } finally {
                scene.close()
            }
        }
        fun box(id: String) = @Composable { TileBox(id, emptyList(), animate = false) { Text("x") } }
        var dungeon by mutableStateOf("mt-ember")
        val changed = frames({ box(dungeon)() }, { dungeon = "sky-pillar" })
        val fresh = frames(box("sky-pillar"), null)
        assertTrue(changed.contentEquals(fresh), "a card whose dungeon changed is drawn in the new dungeon's tiles, not the old one's")
    }
}
