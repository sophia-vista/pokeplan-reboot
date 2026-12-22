package app.pokeplan.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

object PixelMotion {
    const val CELL_DP = 6
    const val MS = 240

    private val bayer = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)

    fun threshold(col: Int, row: Int, cols: Int, rows: Int, mode: Int): Float {
        val dither = (bayer[(row and 3) * 4 + (col and 3)] + 0.5f) / 16f
        return when (mode) {
            CIRCLE -> {
                val dx = col + 0.5f - cols / 2f
                val dy = row + 0.5f - rows / 2f
                val far = kotlin.math.sqrt((cols * cols + rows * rows) / 4f)
                (0.88f * (kotlin.math.sqrt(dx * dx + dy * dy) / far) + 0.12f * dither).coerceIn(0f, 0.999f)
            }
            WIPE_BACK -> {
                val x = if (cols <= 1) 0f else col.toFloat() / (cols - 1)
                (0.7f * x + 0.3f * dither).coerceIn(0f, 0.999f)
            }
            else -> dither
        }
    }

    const val DISSOLVE = 0
    const val CIRCLE = 1
    const val WIPE_BACK = -1

    fun shown(threshold: Float, progress: Float, exiting: Boolean): Boolean =
        if (exiting) threshold >= 1f - progress else threshold < progress
}

fun Modifier.pixelDissolve(progress: () -> Float, mode: Int = PixelMotion.DISSOLVE, exiting: Boolean = false): Modifier =
    graphicsLayer { compositingStrategy = if (exiting || progress() < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
        .drawWithCache {
            val cell = PixelMotion.CELL_DP.dp.toPx()
            val cols = ceil(size.width / cell).toInt()
            val rows = ceil(size.height / cell).toInt()
            var order: FloatArray? = null
            val hidden = Path()
            onDrawWithContent {
                drawContent()
                val p = progress()
                if (p >= 1f && !exiting) return@onDrawWithContent
                val times = order ?: FloatArray(cols * rows) { PixelMotion.threshold(it % cols, it / cols, cols, rows, mode) }.also { order = it }
                hidden.rewind()
                for (r in 0 until rows) {
                    var from = -1
                    for (c in 0..cols) {
                        val cut = c < cols && !PixelMotion.shown(times[r * cols + c], p, exiting)
                        if (cut && from < 0) from = c
                        if (!cut && from >= 0) { hidden.addRect(Rect(from * cell, r * cell, c * cell, (r + 1) * cell)); from = -1 }
                    }
                }
                drawPath(hidden, Color.Black, blendMode = BlendMode.Clear)
            }
        }
