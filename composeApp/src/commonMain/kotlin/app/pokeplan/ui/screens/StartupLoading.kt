package app.pokeplan.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.theme.LoadingDots
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.SceneImage
import app.pokeplan.ui.AnimatedSprite
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.fillMaxWidth
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing

private var startupSeen = false

internal var startupEvolved = false
    private set

private class Evolution(val formId: Int, val name: String)

private val eeveelutions = listOf(
    Evolution(134, "Vaporeon"), Evolution(135, "Jolteon"), Evolution(136, "Flareon"), Evolution(196, "Espeon"),
    Evolution(197, "Umbreon"), Evolution(470, "Leafeon"), Evolution(471, "Glaceon"), Evolution(700, "Sylveon"),
)

private val evolution = eeveelutions.random()

private val startupShiny = app.pokeplan.app.passingShiny(kotlin.random.Random.nextLong())

private const val EVOLVE_MS = 1_600
private const val EVOLVED_HOLD_MS = 700L
private const val FADE_MS = 700
private const val WHITE_FROM = 0.1f
private const val SWAP_FROM = 0.35f
private const val REVEAL_FROM = 0.75f
private val swaps = floatArrayOf(0.35f, 0.47f, 0.56f, 0.63f, 0.68f, 0.72f, REVEAL_FROM)

private fun evolvedAt(t: Float) = t >= REVEAL_FROM || (t >= SWAP_FROM && swaps.count { t >= it } % 2 == 0)

private fun whiteAt(t: Float) = when {
    t < WHITE_FROM -> 0f
    t < SWAP_FROM -> (t - WHITE_FROM) / (SWAP_FROM - WHITE_FROM)
    t < REVEAL_FROM -> 1f
    else -> ((1f - t) / (1f - REVEAL_FROM)).coerceIn(0f, 1f)
}

private fun Modifier.whitened(amount: () -> Float) = graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
    drawContent()
    drawRect(Color.White, alpha = amount(), blendMode = BlendMode.SrcAtop)
}

@Composable
internal fun StartupCurtain(darkTheme: Boolean, onGone: () -> Unit) {
    val shown = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        shown.animateTo(0f, tween(FADE_MS))
        onGone()
    }
    Box(Modifier.graphicsLayer { alpha = shown.value }) { StartupLoading(darkTheme) }
}

private const val SLOW_AFTER_MS = 2_500L
private const val STARTUP_POKEMON = 133
private val SPRITE_PIXEL = 3.dp
private val SPRITE_BOX = 160.dp

@Composable
fun StartupLoading(
    darkTheme: Boolean = isSystemInDarkTheme(), status: String = "Opening your save…",
    evolve: Boolean = false, still: Boolean = false, onSettled: () -> Unit = {},
) {
    PixelTheme(darkTheme) {
        val calm = still || LocalReduceMotion.current
        val progress = remember { Animatable(if (startupEvolved) 1f else 0f) }
        val morph = progress.value
        LaunchedEffect(evolve) {
            if (!evolve) return@LaunchedEffect
            if (!calm && progress.value < 1f) {
                progress.animateTo(1f, tween(EVOLVE_MS, easing = LinearEasing))
                delay(EVOLVED_HOLD_MS)
            }
            startupEvolved = true
            onSettled()
        }
        val lit = remember { Animatable(if (calm || startupSeen) 1f else 0f) }
        var slow by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            startupSeen = true
            if (lit.value < 1f) lit.animateTo(1f, tween(320, easing = LinearEasing))
        }
        LaunchedEffect(status) {
            slow = false
            val start = withFrameNanos { it }
            while (withFrameNanos { it } - start < SLOW_AFTER_MS * 1_000_000L) Unit
            slow = true
        }
        val pixel = with(LocalDensity.current) { SPRITE_PIXEL.toPx().toInt().coerceAtLeast(1) }
        Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
            SceneImage("link-today", Modifier.fillMaxSize(), darkness = 0.1f, crisp = true)
            val evolved = evolvedAt(morph)
            val at = Modifier.align(Alignment.Center).padding(top = Spacing.XXL)
            AnimatedSprite(
                STARTUP_POKEMON, startupShiny, "Eevee", at.alpha(if (evolved) 0f else 1f).whitened { whiteAt(progress.value) },
                size = SPRITE_BOX, fixedScale = pixel,
            )
            if (morph > 0f) AnimatedSprite(
                evolution.formId, startupShiny, evolution.name, at.alpha(if (evolved) 1f else 0f).whitened { whiteAt(progress.value) },
                size = SPRITE_BOX, fixedScale = pixel,
            )
            Box(Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(Spacing.L).widthIn(max = 480.dp).alpha(lit.value)) {
                TextBox {
                    Column(
                        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                        verticalArrangement = Arrangement.spacedBy(Spacing.S),
                    ) {
                        PixelTitle("PokéLife")
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                            Text(if (slow && !evolve) "Still opening. Big saves take longer." else status, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, minLines = 2)
                            LoadingDots(description = null)
                        }
                    }
                }
            }
        }
    }
}
