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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.theme.LoadingDots
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing

private var startupSeen = false

private const val SLOW_AFTER_MS = 2_500L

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
        Box(Modifier.fillMaxSize().background(Pixel.Paper), contentAlignment = Alignment.Center) {
            Column(
                Modifier.widthIn(max = 320.dp).padding(Spacing.Page).alpha(lit.value)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.M),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    listOf(Pixel.Red, Pixel.Yellow, Pixel.Green, Pixel.Blue).forEach { Box(Modifier.size(Spacing.S).background(it)) }
                }
                PixelTitle("PokéLife", large = true)
                Text("One gentle step at a time.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, textAlign = TextAlign.Center)
                LoadingDots(Modifier.padding(top = Spacing.S), description = null)
                Text(
                    if (slow) "Still opening. Big saves take longer." else status,
                    style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft, textAlign = TextAlign.Center,
                    minLines = 2,
                )
            }
        }
    }
}
