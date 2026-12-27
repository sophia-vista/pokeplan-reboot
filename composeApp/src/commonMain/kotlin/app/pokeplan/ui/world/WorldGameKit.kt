package app.pokeplan.ui.world

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing

@Composable
internal fun GameSession(model: AppModel, foreground: Boolean, save: () -> Unit, leave: () -> Unit, awake: suspend () -> Unit = {}) {
    val saveNow by rememberUpdatedState(save)
    val leaveNow by rememberUpdatedState(leave)
    val awakeNow by rememberUpdatedState(awake)
    LaunchedEffect(foreground) { if (foreground) awakeNow() else saveNow() }
    DisposableEffect(Unit) {
        model.playing = true
        onDispose { model.playing = false; leaveNow() }
    }
}

@Composable
internal fun BookLine(label: String, amount: String, total: Boolean = false) {
    val style = if (total) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge
    Row(Modifier.semantics(mergeDescendants = true) {}) {
        Text(label, Modifier.weight(1f), style = style)
        Text(amount, style = style)
    }
}

internal const val ATLAS_TILE = 24

internal fun DrawScope.drawTile(atlas: ImageBitmap, column: Int, row: Int, at: IntOffset, size: Int) =
    drawImage(atlas, IntOffset(column * ATLAS_TILE, row * ATLAS_TILE), IntSize(ATLAS_TILE, ATLAS_TILE), at, IntSize(size, size), filterQuality = FilterQuality.None)

@Composable
internal fun Purse(amount: String, spoken: String) =
    Text(amount, Modifier.semantics { contentDescription = "$amount $spoken" }, style = MaterialTheme.typography.titleMedium, color = Pixel.Yellow)

@Composable
internal fun DayBar(part: Float) =
    PixelBar(part, Modifier.padding(Spacing.S), label = "Open, ${(part * 100).toInt()} percent of the day")

@Composable
internal fun Modifier.pickFrame(on: Boolean): Modifier {
    val accent = Module.WORLD.look.accent
    return background(Pixel.Panel).background(if (on) accent.copy(alpha = PICK_WASH) else Color.Transparent).border(Sizes.Line, if (on) accent else Pixel.Border)
}

private const val PICK_WASH = 0.22f

@Composable
internal fun KeyFrame(on: Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    Row(
        modifier.pickFrame(on).padding(Spacing.S),
        horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}
