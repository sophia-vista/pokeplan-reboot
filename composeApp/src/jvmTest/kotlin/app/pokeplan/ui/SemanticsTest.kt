package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import app.pokeplan.ui.theme.Spacing
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail
import app.pokeplan.app.markRewardsSeen
import org.junit.Rule

private fun SemanticsNode.semanticsTree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.semanticsTree() }

@OptIn(ExperimentalComposeUiApi::class)
class SemanticsTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }
    private val density = 1.5f

    private fun storage(): MemoryStorage {
        val store = GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25); it.markRewardsSeen() }
        return MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data))
    }

    private class ComposeSceneRoot(val scene: ImageComposeScene, val density: Float, val fontScale: Float) {
        val nodes: List<SemanticsNode> = scene.semanticsOwners.flatMap { owner -> owner.rootSemanticsNode.semanticsTree() }
    }

    private val SemanticsNode.isInteractive: Boolean
        get() = config.contains(SemanticsActions.OnClick) ||
            config.contains(SemanticsProperties.Role) ||
            config.contains(SemanticsActions.SetProgress)

    private fun SemanticsNode.label(depth: Int = 0): String {
        val description = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
        val text = config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        val own = (description + text).joinToString(" ").trim()
        if (own.isNotEmpty() || depth >= 3) return own
        return children.joinToString(" ") { it.label(depth + 1) }.trim()
    }

    private fun places() = listOf(
        Place.HOME, Place.PLAN, Place.CARE, Place.HEAL, Place.MINT, Place.BASE, Place.LINK, Place.WORLD, Place.GEAR, Place.ME, Place.COLLECTION,
    )

    @Test
    fun everyMainScreenHasLabelledControlsAtNormalAndLargeText() {
        for (fontScale in listOf(1f, 1.3f)) {
            for (place in places()) {
                val problems = renderPlace(place, fontScale)
                if (problems.isNotEmpty()) {
                    fail("screen-reader labels missing at fontScale $fontScale on $place (${problems.size}):\n" + problems.take(12).joinToString("\n"))
                }
            }
        }
    }

    @Test
    fun iconOnlyControlsAreAtLeastTheTouchTarget() {
        val minimum = Spacing.Target.value * density
        for (place in places()) {
            val small = mutableListOf<String>()
            sceneFor(place, 1f) { root ->
                root.nodes.filter { it.isInteractive }.forEach { node ->
                    val label = node.label()
                    val hasVisibleText = node.config.getOrNull(SemanticsProperties.Text).orEmpty().isNotEmpty()
                    val clickable = node.config.contains(SemanticsActions.OnClick)
                    val bounds = node.touchBoundsInRoot
                    if (clickable && !hasVisibleText && label.isNotEmpty() && bounds.width > 1f && bounds.height > 1f) {
                        val side = minOf(bounds.width, bounds.height)
                        if (side + 1f < minimum) small += "$label is ${(side / density).roundToInt()} dp"
                    }
                }
            }
            if (small.isNotEmpty()) fail("icon-only controls below 48 dp on $place:\n" + small.take(12).joinToString("\n"))
        }
    }

    private fun renderPlace(place: Place, fontScale: Float): List<String> {
        val problems = mutableListOf<String>()
        sceneFor(place, fontScale) { root ->
            val interactive = root.nodes.filter { it.isInteractive }
            if (interactive.isEmpty()) problems += "$place rendered no interactive control at all"
            interactive.forEach { node ->
                if (node.label().isBlank()) problems += "$place: a ${node.config.getOrNull(SemanticsProperties.Role) ?: "control"} has no text, content description or labelled child"
            }
        }
        return problems
    }

    private fun sceneFor(place: Place, fontScale: Float, block: (ComposeSceneRoot) -> Unit) {
        val store = GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25); it.markRewardsSeen() }
        val storage = MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data))
        val scene = ImageComposeScene(width = 540, height = 1080, density = Density(density, fontScale)) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { App(storage, focusTab = true, start = place) } }
        }
        try {
            var nanos = 0L
            repeat(60) { scene.render(nanos).close(); nanos += 50_000_000 }
            block(ComposeSceneRoot(scene, density, fontScale))
        } finally {
            scene.close()
        }
    }
}
