package app.pokeplan.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.min
import kotlin.math.roundToInt

private const val PMD_REFERENCE_PIXELS = 32
private const val SCREEN_PIXELS_PER_DP = 1.75f
const val SHADOW_ALPHA = 0.32f

@Composable
internal fun rememberScreenPixel(): Int = (LocalDensity.current.density * SCREEN_PIXELS_PER_DP).roundToInt().coerceAtLeast(1)

internal fun pixelScale(boxPx: Float, a: Animation, screenPixel: Int, featured: Boolean = false, scene: Boolean = false): Int {
    val fit = min(boxPx / a.width, boxPx / a.height).toInt()
    if (!a.dir.startsWith("pmd")) return fit.coerceAtLeast(1)
    return minOf(if (scene) Int.MAX_VALUE else fit, scenePixel(boxPx, screenPixel, featured)).coerceAtLeast(1)
}

internal fun scenePixel(boxPx: Float, screenPixel: Int, featured: Boolean): Int =
    minOf((boxPx / PMD_REFERENCE_PIXELS).toInt(), if (featured) screenPixel * 2 else screenPixel).coerceAtLeast(1)

internal fun DrawScope.spriteShadow(shadow: SpriteShadow, centreX: Int, centreY: Int, pixel: Int, alpha: Float = 1f) {
    val colour = Color.Black.copy(alpha = SHADOW_ALPHA * alpha)
    shadow.rows.forEachIndexed { row, wide ->
        drawRect(colour, Offset((centreX - wide / 2 * pixel).toFloat(), (centreY + (row - shadow.half) * pixel).toFloat()), Size(wide * pixel.toFloat(), pixel.toFloat()))
    }
}
