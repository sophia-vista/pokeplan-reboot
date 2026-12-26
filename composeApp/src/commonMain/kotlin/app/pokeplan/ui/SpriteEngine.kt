package app.pokeplan.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalWindowInfo
import kotlin.math.min
import kotlin.math.sqrt

private const val PMD_REFERENCE_PIXELS = 32
private const val BIG_BOX_PIXELS = 64
private const val SHADOW_ALPHA = 0.32f

@Composable
internal fun rememberScreenPixel(): Int {
    val width = LocalWindowInfo.current.containerSize.width
    return if (width <= 0) Int.MAX_VALUE else app.pokeplan.ui.launcher.townScale(width.toFloat())
}

internal fun pixelScale(boxPx: Float, a: Animation, screenPixel: Int): Int {
    val fit = min(boxPx / a.width, boxPx / a.height).toInt()
    if (!a.dir.startsWith("pmd")) return fit.coerceAtLeast(1)
    val big = screenPixel < Int.MAX_VALUE / 2 && boxPx >= BIG_BOX_PIXELS * screenPixel
    val most = if (big) screenPixel * 2 else screenPixel
    return minOf(fit, (boxPx / PMD_REFERENCE_PIXELS).toInt(), most).coerceAtLeast(1)
}

internal fun DrawScope.spriteShadow(centreX: Float, feetY: Float, frameWidth: Int, pixel: Int, alpha: Float = 1f) {
    val wide = (frameWidth * 0.75f).toInt().coerceIn(10, 44) / 2 * 2
    val high = (wide / 4).coerceAtLeast(3)
    val top = feetY - (high - high / 3) * pixel
    val colour = Color.Black.copy(alpha = SHADOW_ALPHA * alpha)
    for (row in 0 until high) {
        val dy = (row + 0.5f) / high * 2f - 1f
        val half = (wide / 2f * sqrt(1f - dy * dy)).toInt().coerceAtLeast(1)
        drawRect(colour, Offset(centreX - half * pixel, top + row * pixel), Size(half * 2f * pixel, pixel.toFloat()))
    }
}
