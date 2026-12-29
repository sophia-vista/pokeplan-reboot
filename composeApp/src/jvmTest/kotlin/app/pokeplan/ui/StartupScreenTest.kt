package app.pokeplan.ui

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import app.pokeplan.app.storage.MemoryStorage
import kotlin.test.Test
import kotlin.test.assertTrue
import org.junit.Rule

@OptIn(ExperimentalComposeUiApi::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class StartupScreenTest {
    @get:Rule val uiThread = UiThread()
    private fun words(node: SemanticsNode): String =
        node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString(" ") { it.text } + " " + node.children.joinToString(" ") { words(it) }

    private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }

    private fun starting(scene: ImageComposeScene): Boolean = scene.semanticsOwners.any { "Opening your save" in words(it.rootSemanticsNode) }

    @Test
    fun theStartupScreenTurnsIntoTheApp() {
        val storage = MemoryStorage()
        val timer = kotlinx.coroutines.test.StandardTestDispatcher()
        val scene = ImageComposeScene(coroutineContext = timer, width = 540, height = 1080, density = Density(1.5f)) {
            App(storage, asyncModel = true, startupDispatcher = timer)
        }
        var nanos = 0L
        try {
            for (frame in 0 until 120) {
                timer.scheduler.runCurrent()
                androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
                scene.render(nanos).close()
                if (frame == 0) assertTrue(starting(scene), "the first frame was not the startup screen")
                if (!starting(scene)) {
                    val nodes = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
                    val naming = nodes.any { "What is your name?" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
                    if (naming && nodes.any { SemanticsActions.SetText in it.config && SemanticsProperties.Disabled !in it.config }) return
                    val dialogue = nodes.mapNotNull { it.config.getOrNull(SemanticsActions.OnClick) }
                        .firstOrNull { it.label == "Show all" || it.label == "Next" }
                    if (dialogue != null) performUiAction("advance greeting") { dialogue.action?.invoke() == true }
                }
                nanos += 50_000_000
                timer.scheduler.advanceTimeBy(50L)
            }
            kotlin.test.fail("a fresh launch must reach the editable trainer name")
        } finally {
            scene.close()
        }
    }
}
