package app.pokeplan.ui.world

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.pokeplan.ui.AppModel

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
