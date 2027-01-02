package app.pokeplan.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.pow

internal object PageSlide {
    private const val UNDER = 0.2f
    private val ragged = intArrayOf(5, 1, 3, 0, 4, 2, 5, 2, 0, 3, 1, 4)

    fun started(progress: Float): Float = PixelGlide.FIRST_MS / PixelGlide.PAGE_MS + progress * (1f - PixelGlide.FIRST_MS / PixelGlide.PAGE_MS)

    fun away(progress: Float, deeper: Boolean): Float = if (deeper) 1f - PixelGlide.Out.transform(progress) else progress.pow(1.4f)

    fun shift(width: Float, away: Float, over: Boolean): Float = if (over) width * away else -width * UNDER * (1f - away)

    fun notch(row: Int, away: Float): Float = ragged[row % ragged.size] * (away * 3f).coerceAtMost(1f)
}

internal fun Modifier.pageSlide(progress: () -> Float, deeper: Boolean, over: Boolean, above: () -> Float): Modifier {
    val away = { PageSlide.away(PageSlide.started(progress()), deeper) }
    val moved = graphicsLayer { translationX = if (over && !deeper && progress() >= 1f) size.width else if (progress() >= 1f) 0f else PixelGlide.snap(PageSlide.shift(size.width, away(), over), PixelGlide.artPixel(this)).toFloat() }
    if (!over) return moved
    val edge = Path()
    return moved.drawWithContent {
        val far = away()
        if ((deeper && progress() >= 1f) || far <= 0f) { drawContent(); return@drawWithContent }
        val cell = 4.dp.toPx()
        edge.rewind()
        var row = 0
        var y = -above()
        while (y < size.height) {
            edge.addRect(Rect(PixelGlide.snap(PageSlide.notch(row, far) * cell, PixelGlide.artPixel(this)).toFloat(), y, size.width, y + cell))
            row++
            y += cell
        }
        clipPath(edge) { this@drawWithContent.drawContent() }
    }
}
