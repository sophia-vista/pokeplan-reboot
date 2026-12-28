package app.pokeplan.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import app.pokeplan.ui.theme.Pixel
import kotlin.math.abs
import kotlin.math.pow

internal object RewardHop {
    private const val RISE_MS = 150f
    private const val OVER_MS = 185f
    private const val HOP_FROM = 110f
    private const val HOP_MS = 240f
    private const val SPARKS_MS = 300f
    private const val RISE_PIXELS = 8
    private const val HOP_PIXELS = 6
    private const val SPARK_REACH = 12
    private val sparks = listOf(-1f to -0.8f, 1f to -0.8f, -1f to 0.7f, 1f to 0.7f, 0f to -1.2f, 1.2f to 0f)

    private fun millis(progress: Float) = progress * PixelGlide.REWARD_MS

    fun rise(progress: Float, art: Int): Int = when {
        millis(progress) < RISE_MS -> PixelGlide.snap(RISE_PIXELS * art * (1f - PixelGlide.Out.transform(millis(progress) / RISE_MS)), art)
        millis(progress) < OVER_MS -> -art
        else -> 0
    }

    private fun air(progress: Float) = PixelGlide.part(millis(progress), HOP_FROM, HOP_FROM + HOP_MS)

    fun height(progress: Float, art: Int): Int {
        val air = air(progress)
        return if (air <= 0f || air >= 1f) 0 else PixelGlide.snap(HOP_PIXELS * art * (1f - abs(2f * air - 1f).pow(1.7f)), art)
    }

    fun squash(progress: Float): Float {
        val air = air(progress)
        val at = millis(progress)
        return when {
            progress >= 1f || at < 70f -> 0f
            at < HOP_FROM -> 0.125f
            air < 0.3f -> -0.125f
            air < 0.7f -> 0f
            air < 1f -> -0.125f
            at < 390f -> 0.125f
            else -> 0f
        }
    }

    fun DrawScope.drawSparks(progress: Float) {
        val art = PixelGlide.artPixel(this)
        val at = (millis(progress) - HOP_FROM) / SPARKS_MS
        if (at <= 0f || at >= 1f) return
        val frame = (at * 4).toInt()
        val far = PixelGlide.Out.transform(at) * SPARK_REACH * art
        sparks.forEach { (x, y) ->
            val centre = Offset(PixelGlide.snap(size.width / 2 + x * far, art).toFloat(), PixelGlide.snap(size.height / 2 + y * far, art).toFloat())
            val long = listOf(1, 2, 1, 0)[frame] * art
            drawRect(Pixel.Yellow, centre - Offset(long.toFloat(), 0f), Size((2 * long + art).toFloat(), art.toFloat()))
            drawRect(Pixel.Yellow, centre - Offset(0f, long.toFloat()), Size(art.toFloat(), (2 * long + art).toFloat()))
        }
    }
}

internal fun Modifier.rewardHop(glide: Glide): Modifier = drawBehind { if (glide.moving) with(RewardHop) { drawSparks(glide.progress) } }.graphicsLayer {
    if (!glide.moving) return@graphicsLayer
    val squash = RewardHop.squash(glide.progress)
    transformOrigin = TransformOrigin(0.5f, 1f)
    scaleX = 1f + squash
    scaleY = 1f - squash
    translationY = -RewardHop.height(glide.progress, PixelGlide.artPixel(this)).toFloat()
}
