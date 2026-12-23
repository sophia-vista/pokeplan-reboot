package app.pokeplan.ui.world

import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing

internal data class SquareSpot(val label: String, val x: Float, val y: Float, val open: () -> Unit)

@Composable
internal fun TownSquare(spots: List<SquareSpot>) {
    Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f).clipToBounds().clearAndSetSemantics {}) {
        SquarePicture(Modifier.fillMaxSize())
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val w = constraints.maxWidth
            val h = constraints.maxHeight
            spots.forEach { s ->
                Box(
                    Modifier.layout { measurable, c ->
                        val p = measurable.measure(c.copy(minWidth = 0, minHeight = 0))
                        layout(p.width, p.height) {
                            val v = squareView(w, h)
                            p.place((v.x + s.x * SQUARE_W * v.scale - p.width / 2).toInt().coerceIn(0, (w - p.width).coerceAtLeast(0)), (v.y + s.y * SQUARE_H * v.scale - p.height / 2).toInt().coerceIn(0, (h - p.height).coerceAtLeast(0)))
                        }
                    }.defaultMinSize(minHeight = Spacing.Target).clickable(role = Role.Button, onClick = s.open),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(s.label, Modifier.background(Pixel.Panel).border(Sizes.Line, Pixel.Ink).padding(horizontal = Spacing.S, vertical = Spacing.XS), style = MaterialTheme.typography.bodyMedium, color = Pixel.Ink)
                }
            }
        }
    }
}

@Composable
internal fun SquarePicture(modifier: Modifier) {
    val image = squareImage()
    Canvas(modifier.clipToBounds()) {
        val picture = image ?: return@Canvas
        val v = squareView(size.width.toInt(), size.height.toInt())
        drawImage(picture, dstOffset = IntOffset(v.x, v.y), dstSize = IntSize(picture.width * v.scale, picture.height * v.scale), filterQuality = FilterQuality.None)
    }
}

internal class SquareView(val scale: Int, val x: Int, val y: Int)

internal fun squareView(width: Int, height: Int): SquareView {
    val scale = (width * ZOOM / SQUARE_W).toInt().coerceAtLeast(1)
    fun offset(box: Int, art: Int, focus: Float) = if (art <= box) (box - art) / 2 else (box / 2 - focus * art).toInt().coerceIn(box - art, 0)
    return SquareView(scale, offset(width, SQUARE_W * scale, FOCUS_X), offset(height, SQUARE_H * scale, FOCUS_Y))
}

private const val SQUARE_W = 960
private const val SQUARE_H = 720
private const val ZOOM = 1.4f
private const val FOCUS_X = 0.54f
private const val FOCUS_Y = 0.42f
