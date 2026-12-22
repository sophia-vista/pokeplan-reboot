package app.pokeplan.ui.media

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import kotlin.math.max
import kotlin.math.min

object ViewerMath {
    const val MAX_SCALE = 8f
    const val DOUBLE_TAP_SCALE = 2.5f

    const val ZOOMED = 1.01f

    fun baseScale(vw: Float, vh: Float, iw: Float, ih: Float, fit: ImageFitMode): Float {
        if (vw <= 0f || vh <= 0f || iw <= 0f || ih <= 0f) return 1f
        val across = vw / iw
        val down = vh / ih
        return if (fit == ImageFitMode.FIT_CENTER) min(across, down) else max(across, down)
    }

    fun drawnSize(vw: Float, vh: Float, iw: Float, ih: Float, fit: ImageFitMode, turns: Int): Pair<Float, Float> {
        if (fit == ImageFitMode.FILL_CENTER) return vw to vh
        val odd = turns % 2 != 0
        val w = if (odd) ih else iw
        val h = if (odd) iw else ih
        val s = baseScale(vw, vh, w, h, ImageFitMode.FIT_CENTER)
        return w * s to h * s
    }

    fun limit(scale: Float, viewport: Float, content: Float): Float = max(0f, (content * scale - viewport) / 2f)

    fun clampOffset(offset: Float, scale: Float, viewport: Float, content: Float): Float {
        val l = limit(scale, viewport, content)
        return offset.coerceIn(-l, l)
    }
}

class ZoomState {
    var scale by mutableFloatStateOf(1f)
        private set
    var tx by mutableFloatStateOf(0f)
        private set
    var ty by mutableFloatStateOf(0f)
        private set

    val zoomed: Boolean get() = scale > ViewerMath.ZOOMED

    fun transform(fx: Float, fy: Float, zoom: Float, panX: Float, panY: Float, cw: Float, ch: Float, vw: Float, vh: Float) {
        val next = (scale * zoom).coerceIn(1f, ViewerMath.MAX_SCALE)
        if (next <= ViewerMath.ZOOMED) {
            reset()
            return
        }
        val ratio = next / scale
        val x = fx - ratio * (fx - tx) + panX
        val y = fy - ratio * (fy - ty) + panY
        scale = next
        tx = ViewerMath.clampOffset(x, next, vw, cw)
        ty = ViewerMath.clampOffset(y, next, vh, ch)
    }

    fun toggle(fx: Float, fy: Float, cw: Float, ch: Float, vw: Float, vh: Float) {
        if (zoomed) reset() else transform(fx, fy, ViewerMath.DOUBLE_TAP_SCALE, 0f, 0f, cw, ch, vw, vh)
    }

    fun reset() {
        scale = 1f
        tx = 0f
        ty = 0f
    }
}
