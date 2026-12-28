package app.pokeplan.ui

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import app.pokeplan.app.storage.MemoryStorage
import kotlin.test.Test
import kotlin.test.assertTrue
import org.junit.Rule

@OptIn(ExperimentalComposeUiApi::class)
class StartupScreenTest {
    @get:Rule val uiThread = UiThread()
    private fun words(node: SemanticsNode): String =
        node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString(" ") { it.text } + " " + node.children.joinToString(" ") { words(it) }

    private fun starting(scene: ImageComposeScene): Boolean = scene.semanticsOwners.any { "Opening your save" in words(it.rootSemanticsNode) }

    @Test
    fun theStartupScreenTurnsIntoTheApp() {
        val storage = MemoryStorage()
        val scene = ImageComposeScene(width = 540, height = 1080, density = Density(1.5f)) {
            App(storage, asyncModel = true)
        }
        var nanos = 0L
        var turnedAt = -1
        for (frame in 0 until 120) {
            scene.render(nanos).close()
            if (frame == 0) assertTrue(starting(scene), "the first frame was not the startup screen")
            if (!starting(scene)) { turnedAt = frame; break }
            nanos += 50_000_000
            Thread.sleep(5)
        }
        scene.close()
        assertTrue(turnedAt > 0, "the startup screen never turned into the app (the model never finished off the UI thread)")
    }
}
