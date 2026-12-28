package app.pokeplan.ui

import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.ModuleTone
import app.pokeplan.ui.theme.ModuleAccent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.delay

val LocalOverlayInset = androidx.compose.runtime.compositionLocalOf { 0.dp }

@Composable
fun Modifier.overlayRoom(): Modifier = padding(bottom = LocalOverlayInset.current)

enum class FeedbackKind(val shownMillis: Long) { SAVED(2_500L), REWARD(4_000L), ERROR(6_000L) }

internal const val HELD_LINE_MILLIS = 10_000L

internal const val SAVE_FAILED_LINE = "A change could not be saved to the phone. Try again, and keep the app open."


data class Feedback(val text: String, val kind: FeedbackKind, val sticky: Boolean, val serial: Long, val icon: String? = null)

@Composable
fun Report(model: AppModel, text: String?, tone: NoticeTone = NoticeTone.INFO) {
    if (text == null) return
    val kind = if (tone == NoticeTone.INFO) FeedbackKind.SAVED else FeedbackKind.ERROR
    DisposableEffect(text, kind) {
        model.showFeedback(text, kind, sticky = true)
        onDispose { model.dropFeedback(text) }
    }
}

@Composable
fun FeedbackHost(model: AppModel, modifier: Modifier = Modifier) {
    val feedback = model.feedback ?: return
    if (!feedback.sticky || feedback.kind == FeedbackKind.SAVED) LaunchedEffect(feedback.serial) {
        delay(feedback.kind.shownMillis)
        model.dropFeedback(feedback.serial)
    }
    val color = if (feedback.kind == FeedbackKind.ERROR) Pixel.Warning else Pixel.Green
    if (feedback.kind == FeedbackKind.REWARD) {
        val line: @Composable () -> Unit = {
            val hop = rememberGlide(feedback.serial, PixelGlide.REWARD_MS, fromStart = true)
            TextBox(
                modifier.offset { IntOffset(0, RewardHop.rise(hop.progress, PixelGlide.artPixel(this))) }.padding(horizontal = Spacing.M, vertical = Spacing.S)
                    .clickable(onClickLabel = "Dismiss") { model.dropFeedback(feedback.serial) }.semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                    feedback.icon?.let { ItemIcon(it, modifier = Modifier.rewardHop(hop), size = Sizes.Icon, description = null) }
                    Text(feedback.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        val module = model.module
        if (module != null) ModuleTone(ModuleAccent.valueOf(module.name), line) else line()
        return
    }
    Row(
        modifier.fillMaxWidth().padding(horizontal = Spacing.M, vertical = Spacing.S)
            .background(Pixel.Ink, PixelShape)
            .clickable(onClickLabel = "Dismiss") { model.dropFeedback(feedback.serial) }
            .semantics { liveRegion = if (feedback.kind == FeedbackKind.ERROR) LiveRegionMode.Assertive else LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(Spacing.XS).height(Spacing.Target).background(color))
        Text(feedback.text, Modifier.weight(1f).padding(horizontal = Spacing.L, vertical = Spacing.M), style = MaterialTheme.typography.bodyLarge, color = Pixel.OnInk, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}
