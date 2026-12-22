package app.pokeplan.ui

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
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.screens.OnboardingScreen
import app.pokeplan.ui.theme.PixelTheme
import app.pokeplan.app.storage.Clock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** First run shows every starter on one screen, and its one key takes the chosen one (DESIGN_SYSTEM, "Me and first run"). */
@OptIn(ExperimentalComposeUiApi::class)
class FirstRunTest {
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }

    private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
    private fun ImageComposeScene.nodes() = semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
    private fun SemanticsNode.words(): String = tree().flatMap { n ->
        n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
    }.joinToString(" ")

    @Test
    fun everyStarterIsOnScreenAndTheKeyTakesTheChosenOne() {
        val scene = ImageComposeScene(width = 540, height = 1080, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize()) { OnboardingScreen(GameStore(MemoryStorage(), clock), startStep = 3) } }
        }
        try {
            var nanos = 0L
            fun settle() = repeat(20) { scene.render(nanos); nanos += 50_000_000 }
            fun choices() = scene.nodes().filter { SemanticsProperties.Selected in it.config }
            fun key(text: String) = scene.nodes().first { SemanticsActions.OnClick in it.config && text in it.words() }
            settle()
            assertEquals(29, choices().size)
            assertTrue(choices().all { it.boundsInRoot.bottom <= 1080f && it.boundsInRoot.height > 0f }, "no starter needs scrolling")
            val eevee = choices().last()
            eevee.config[SemanticsActions.OnClick].action?.invoke()
            settle()
            val name = Dex.species(GameStore.starters.last()).name
            key("Choose $name").config[SemanticsActions.OnClick].action?.invoke()
            settle()
            assertTrue(scene.nodes().any { "Which parts of your life" in it.words() }, "one key goes on to the modules")
        } finally {
            scene.close()
        }
    }
}
