package app.pokeplan.ui.theme

import app.pokeplan.ui.screens.MenuWindow
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.pokeplan.ui.Glide
import app.pokeplan.ui.PixelGlide
import app.pokeplan.ui.rememberGlide
import app.pokeplan.ui.screens.LocalReduceMotion
import kotlin.math.pow

private const val DIM = 0.4f
internal const val DOT_STEPS = 4
private val SheetShape = StairShape(intArrayOf(3, 2, 1, 0), px = 4.dp, roundBottom = false)
private val DRAG_AWAY = 72.dp

internal fun dimStep(progress: Float): Int = (progress * (DOT_STEPS + 1)).toInt().coerceIn(0, DOT_STEPS)

private fun dotTile(step: Int, art: Int): ShaderBrush {
    val tile = ImageBitmap(art * 2, art * 2)
    val canvas = Canvas(tile)
    val paint = Paint().apply { color = Color.Black.copy(alpha = DIM) }
    listOf(0 to 0, 1 to 1, 1 to 0).take(step).forEach { (x, y) -> canvas.drawRect((x * art).toFloat(), (y * art).toFloat(), ((x + 1) * art).toFloat(), ((y + 1) * art).toFloat(), paint) }
    return ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
}

@Composable
internal fun Modifier.pixelDim(shown: () -> Float): Modifier {
    val density = LocalDensity.current
    val dots = remember(density) { List(DOT_STEPS - 1) { dotTile(it + 1, PixelGlide.artPixel(density) * 2) } }
    return drawBehind {
        when (val step = dimStep(shown())) {
            0 -> Unit
            DOT_STEPS -> drawRect(Color.Black.copy(alpha = DIM))
            else -> drawRect(dots[step - 1])
        }
    }
}

private class SheetGlide {
    var height = 0f
    var dragged by mutableFloatStateOf(0f)
    var leftFrom = 0f
}

@Composable
fun PixelSheet(onClose: () -> Unit, content: @Composable ColumnScope.(grip: Modifier, close: () -> Unit) -> Unit) {
    val still = LocalReduceMotion.current
    val opening = rememberGlide(Unit, PixelGlide.SHEET_IN_MS, fromStart = true)
    val leaving = remember { Glide().apply { progress = 0f } }
    val sheet = remember { SheetGlide() }
    var gone by remember { mutableStateOf(false) }
    val close = { if (still) onClose() else if (!gone) { sheet.leftFrom = sheet.dragged; gone = true } }
    LaunchedEffect(gone) { if (gone) { PixelGlide.run(PixelGlide.SHEET_OUT_MS) { leaving.progress = it }; onClose() } }
    val down = {
        if (gone) PixelGlide.mix(sheet.leftFrom, sheet.height, leaving.progress.pow(1.3f))
        else sheet.dragged + if (opening.moving) sheet.height * (1f - PixelGlide.Out.transform(opening.progress)) else 0f
    }
    val away = with(LocalDensity.current) { DRAG_AWAY.toPx() }
    val drag = rememberDraggableState { by -> sheet.dragged = (sheet.dragged + by).coerceAtLeast(0f) }
    val grip = Modifier.draggable(drag, Orientation.Vertical, enabled = !gone, onDragStopped = { if (sheet.dragged > away) close() else sheet.dragged = 0f })
    val dim = { if (gone) 1f - leaving.progress else if (opening.moving) opening.progress else 1f }
    Dialog(close, DialogProperties(usePlatformDefaultWidth = false)) { androidx.compose.runtime.CompositionLocalProvider(LocalInBox provides false) {
        MenuWindow { dimStep(dim()) / DOT_STEPS.toFloat() }
        Box(
            Modifier.fillMaxSize().pixelDim(dim)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Close", onClick = close)
                .semantics { contentDescription = "Close" },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().heightIn(max = 620.dp)
                    .layout { measurable, constraints ->
                        val placed = measurable.measure(constraints)
                        sheet.height = placed.height.toFloat()
                        val art = PixelGlide.artPixel(this)
                        layout(placed.width, placed.height) { placed.placeWithLayer(0, PixelGlide.snap(down(), art)) }
                    }
                    .background(Pixel.Paper, SheetShape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            ) {
                Box(grip.fillMaxWidth().padding(top = Spacing.S), contentAlignment = Alignment.Center) { Box(Modifier.size(width = Sizes.IconL, height = Spacing.XS).background(Pixel.Gray)) }
                content(grip, close)
            }
        }
    } }
}
