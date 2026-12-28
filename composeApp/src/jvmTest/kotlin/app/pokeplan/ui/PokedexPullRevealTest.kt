package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.ui.pokemon.DexFilter
import app.pokeplan.ui.pokemon.DexView
import app.pokeplan.ui.pokemon.PokedexView
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import app.pokeplan.app.markRewardsSeen
import org.junit.Rule

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class PokedexPullRevealTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock { override fun nowMillis() = 1_797_000_000_000L }

    private class Dex(private val scene: ImageComposeScene) {
        private var nanos = 0L
        fun settle() = repeat(30) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(8) }
        private fun tree(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::tree)
        fun shows(word: String) = scene.semanticsOwners.flatMap { tree(it.rootSemanticsNode) }.any { n ->
            (n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }).any { it == word }
        }
        fun drag(dy: Float) {
            fun frame() { scene.render(nanos).close(); nanos += 16_000_000 }
            var y = if (dy > 0) 300f else 800f
            scene.sendPointerEvent(PointerEventType.Press, Offset(270f, y), type = PointerType.Touch); frame()
            repeat(25) {
                y += dy / 25
                scene.sendPointerEvent(PointerEventType.Move, Offset(270f, y), type = PointerType.Touch); frame()
            }
            scene.sendPointerEvent(PointerEventType.Release, Offset(270f, y), type = PointerType.Touch); frame()
            settle()
        }
    }

    private fun dex(start: DexView, body: Dex.(set: (DexView) -> Unit) -> Unit) {
        val model = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Tester", 25); it.markRewardsSeen() })
        var view by mutableStateOf(start)
        val scene = ImageComposeScene(540, 900, Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { PokedexView(model, view, { view = it }) {} } }
        }
        try {
            val dex = Dex(scene)
            dex.settle()
            dex.body { view = it }
        } finally { scene.close() }
    }

    @Test
    fun aSwipeUpAtTheTopClosesTheFilters() = dex(DexView()) {
        drag(300f)
        assertTrue(shows(SEARCH))
        drag(-300f)
        assertFalse(shows(SEARCH))
    }

    @Test
    fun aSwipeUpFurtherDownTheListLeavesTheFiltersOpen() = dex(DexView(filter = DexFilter.MISSING)) { set ->
        drag(300f)
        drag(-600f)
        assertFalse(shows(HEADER))
        set(DexView())
        settle()
        drag(-300f)
        assertTrue(shows(SEARCH))
    }

    private companion object {
        const val SEARCH = "Search by name or number"
        const val HEADER = "Every Pokémon"
    }
}
