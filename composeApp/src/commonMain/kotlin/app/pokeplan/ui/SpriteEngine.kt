package app.pokeplan.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val PMD_REFERENCE_PIXELS = 32
private const val SCREEN_PIXELS_PER_DP = 1.75f
private const val SHADOW_ALPHA = 0.32f

@Composable
internal fun rememberScreenPixel(): Int = (LocalDensity.current.density * SCREEN_PIXELS_PER_DP).roundToInt().coerceAtLeast(1)

internal fun pixelScale(boxPx: Float, a: Animation, screenPixel: Int, featured: Boolean = false, scene: Boolean = false): Int {
    val fit = min(boxPx / a.width, boxPx / a.height).toInt()
    if (!a.dir.startsWith("pmd")) return fit.coerceAtLeast(1)
    val most = if (featured) screenPixel * 2 else screenPixel
    return minOf(if (scene) Int.MAX_VALUE else fit, (boxPx / PMD_REFERENCE_PIXELS).toInt(), most).coerceAtLeast(1)
}

internal fun olderPixel(scenePixel: Int, boxPx: Float, width: Int, height: Int): Int =
    minOf((scenePixel + 1) / 2, (min(boxPx / width, boxPx / height)).toInt()).coerceAtLeast(1)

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
