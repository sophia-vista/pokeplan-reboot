package app.pokeplan.ui.gear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pokeplan.app.gear.WakeRing
import app.pokeplan.core.dex.Dex
import app.pokeplan.kit.DisplayFormat
import app.pokeplan.plan.toLocalDateTime
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.SceneImage
import app.pokeplan.ui.screens.LocalReduceMotion
import app.pokeplan.ui.theme.GameBox
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelTheme
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.titleCased
import kotlinx.coroutines.delay
import kotlinx.datetime.TimeZone

private const val WAKE_SCENE = "meadow"
private const val NOON = 12
private val WAKER_SIZE = 200.dp

@Composable
fun WakeScreen(
    rings: List<WakeRing>, display: DisplayFormat, reduceMotion: Boolean, onStop: () -> Unit, onSnooze: () -> Unit,
    zone: TimeZone = TimeZone.currentSystemDefault(), now: () -> Long = { kotlin.time.Clock.System.now().toEpochMilliseconds() },
) {
    var shown by remember { mutableStateOf(rings) }
    if (rings.isNotEmpty()) shown = rings
    var millis by remember { mutableStateOf(now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            millis = now()
        }
    }
    val at = millis.toLocalDateTime(zone)
    PixelTheme(dark = remember { Pixel.dark }) {
        CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                SceneImage(WAKE_SCENE, Modifier.matchParentSize(), darkness = WAKE_SHADE, crisp = true)
                Column(
                    Modifier.safeDrawingPadding().widthIn(max = 480.dp).fillMaxSize().padding(Spacing.L),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    Spacer(Modifier.weight(1f))
                    Text(display.time(at.time), style = MaterialTheme.typography.displaySmall.copy(fontSize = 72.sp, lineHeight = 72.sp), color = Color.White, textAlign = TextAlign.Center)
                    Text(underTime(shown, "${at.date.dayOfWeek.titleCased} ${display.dayMonth(at.date)}"), style = MaterialTheme.typography.bodyLarge, color = Color.White, textAlign = TextAlign.Center)
                    Spacer(Modifier.weight(2f))
                    Waking(shown, at.hour < NOON)
                    Spacer(Modifier.weight(0.4f))
                    PixelButton("Stop", onStop, Modifier.fillMaxWidth(), Pixel.Red, main = true)
                    shown.firstOrNull { it.snoozesLeft > 0 }?.let { PixelButton("Snooze ${it.alarm.snoozeMinutes} min", onSnooze, Modifier.fillMaxWidth(), Pixel.InkSoft) }
                }
            }
        }
    }
}

private const val WAKE_SHADE = 0.35f

private fun underTime(rings: List<WakeRing>, day: String): String =
    (rings.map { it.alarm.name }.filter { it.isNotEmpty() }.distinct() + day).joinToString(", ")

@Composable
private fun Waking(rings: List<WakeRing>, morning: Boolean) {
    val waker = rings.firstOrNull()?.shelved?.waker ?: return
    val name = waker.name.ifEmpty { Dex.species(waker.speciesId).name }
    AnimatedSprite(waker.formId, waker.shiny, name, size = WAKER_SIZE, cosmetic = waker.cosmetic, featured = true)
    GameBox {
        Text("$name: ${if (morning) "Time to get up." else "It's time."}", Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyLarge)
    }
}
