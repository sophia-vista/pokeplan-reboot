package app.pokeplan.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

/**
 * Pixel dissolve and wipe (owner, 4 December 2026, "more of a pixel wipe/dissolve"): a screen or a box appears and goes
 * in coarse square blocks, like a console transition, instead of sliding or fading. Drawn in code from the content itself
 * (blocks are cut out of it), so nothing here is art. Callers show no transition at all under Reduce motion.
 */
object PixelMotion {
    const val CELL_DP = 8
    const val MS = 160

    private val bayer = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)

    /**
     * When a block comes in, 0 to 1. [mode]: [DISSOLVE] a scattered checker; [CIRCLE] a circle of blocks that grows from the
     * middle; [WIPE_BACK] a sweep from the left edge to the right. The dither blurs each edge so it reads as pixels, not a line.
     */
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

    /** An entering page shows the blocks whose time has come; an exiting one keeps the others, so the two never overlap or leave a gap. */
    fun shown(threshold: Float, progress: Float, exiting: Boolean): Boolean =
        if (exiting) threshold >= 1f - progress else threshold < progress
}

/** [progress] is read while drawing, so a running transition never recomposes the content. */
fun Modifier.pixelDissolve(progress: () -> Float, mode: Int = PixelMotion.DISSOLVE, exiting: Boolean = false): Modifier =
    graphicsLayer { compositingStrategy = if (exiting || progress() < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
        .drawWithContent {
            drawContent()
            val p = progress()
            if (p >= 1f && !exiting) return@drawWithContent
            val cell = PixelMotion.CELL_DP.dp.toPx()
            val cols = ceil(size.width / cell).toInt()
            val rows = ceil(size.height / cell).toInt()
            // Smaller blocks mean thousands of them, so the hidden ones go into one path and are cut out with a single draw.
            val hidden = Path()
            for (r in 0 until rows) for (c in 0 until cols) {
                if (!PixelMotion.shown(PixelMotion.threshold(c, r, cols, rows, mode), p, exiting)) hidden.addRect(Rect(c * cell, r * cell, (c + 1) * cell, (r + 1) * cell))
            }
            drawPath(hidden, Color.Black, blendMode = BlendMode.Clear)
        }
