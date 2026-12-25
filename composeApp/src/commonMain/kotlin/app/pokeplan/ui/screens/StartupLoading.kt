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

private const val SLOW_AFTER_MS = 2_500L
private const val STARTUP_POKEMON = 133
private val SPRITE_PIXEL = 3.dp
private val SPRITE_BOX = 160.dp

@Composable
fun StartupLoading(darkTheme: Boolean = isSystemInDarkTheme(), status: String = "Opening your save…") {
    PixelTheme(darkTheme) {
        val calm = LocalReduceMotion.current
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
            AnimatedSprite(
                STARTUP_POKEMON, false, "Eevee", Modifier.align(Alignment.Center).padding(top = Spacing.XXL),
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
                            Text(if (slow) "Still opening. Big saves take longer." else status, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, minLines = 2)
                            LoadingDots(description = null)
                        }
                    }
                }
            }
        }
    }
}
