package app.pokeplan.ui.gear

import app.pokeplan.app.platform.Picture
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object PictureMath {
    val EDGES = listOf(0, 4096, 2048, 1080, 720, 480)

    val GIF_WIDTHS = listOf(240, 360, 480, 720)

    const val GIF_MIN_FRAMES = 2
    const val GIF_MAX_FRAMES = 60

    const val GIF_MAX_PIXELS = 36_000_000L

    const val CONVERT_MAX_PICTURES = 20

    const val VIDEO_MAX_FRAMES = 120

    val VIDEO_LENGTHS_MS = listOf(1000L, 2000L, 3000L, 5000L, 8000L, 10000L)
    val VIDEO_FPS = listOf(5, 8, 10, 12, 15)

    fun videoFrameTimes(startMs: Long, lengthMs: Long, durationMs: Long, fps: Int): List<Long> {
        val end = min(startMs + lengthMs, durationMs)
        val n = ((end - startMs).coerceAtLeast(0) * fps / 1000).toInt().coerceIn(0, VIDEO_MAX_FRAMES)
        return List(n) { startMs + (it * 1000.0 / fps).toLong() }
    }

    fun videoDelayMs(fps: Int): Int = (100.0 / fps).roundToInt().coerceAtLeast(2) * 10

    fun clock(ms: Long): String = "${ms / 60_000}:${(ms / 1000 % 60).toString().padStart(2, '0')}"

    fun fit(width: Int, height: Int, maxEdge: Int): Pair<Int, Int> {
        val longest = max(width, height)
        if (maxEdge <= 0 || longest <= maxEdge) return width to height
        val scale = maxEdge.toDouble() / longest
        return max(1, (width * scale).roundToInt()) to max(1, (height * scale).roundToInt())
    }

    fun over(argb: Int, background: Int): Int {
        val a = argb ushr 24
        if (a == 255) return argb or (0xFF shl 24)
        val inv = 255 - a
        fun mix(shift: Int): Int = ((argb shr shift and 255) * a + (background shr shift and 255) * inv + 127) / 255
        return (0xFF shl 24) or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
    }

    fun hasTransparency(p: Picture): Boolean = p.argb.any { it ushr 24 != 255 }

    fun flatten(p: Picture, background: Int): Picture = Picture(p.width, p.height, IntArray(p.argb.size) { over(p.argb[it], background) })

    fun compose(src: Picture, width: Int, height: Int, cover: Boolean, background: Int): IntArray {
        val flat = flatten(src, background).argb
        val scale = if (cover) max(width.toDouble() / src.width, height.toDouble() / src.height) else min(width.toDouble() / src.width, height.toDouble() / src.height)
        val w = src.width * scale
        val h = src.height * scale
        val left = (width - w) / 2
        val top = (height - h) / 2
        val fill = (0xFF shl 24) or (background and 0xFFFFFF)
        val out = IntArray(width * height)
        for (y in 0 until height) {
            val fy = (y + 0.5 - top) / scale - 0.5
            for (x in 0 until width) {
                val fx = (x + 0.5 - left) / scale - 0.5
                out[y * width + x] = if (fx < -0.5 || fy < -0.5 || fx > src.width - 0.5 || fy > src.height - 0.5) fill else sample(flat, src.width, src.height, fx, fy)
            }
        }
        return out
    }

    private fun sample(px: IntArray, w: Int, h: Int, x: Double, y: Double): Int {
        val x0 = x.toInt().let { if (x < 0) -1 else it }.coerceIn(-1, w - 1)
        val y0 = y.toInt().let { if (y < 0) -1 else it }.coerceIn(-1, h - 1)
        val tx = x - x0; val ty = y - y0
        fun at(ix: Int, iy: Int) = px[iy.coerceIn(0, h - 1) * w + ix.coerceIn(0, w - 1)]
        val a = at(x0, y0); val b = at(x0 + 1, y0); val c = at(x0, y0 + 1); val d = at(x0 + 1, y0 + 1)
        fun ch(shift: Int): Int {
            val top = (a shr shift and 255) * (1 - tx) + (b shr shift and 255) * tx
            val bottom = (c shr shift and 255) * (1 - tx) + (d shr shift and 255) * tx
            return (top * (1 - ty) + bottom * ty).roundToInt().coerceIn(0, 255)
        }
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    fun pingPong(count: Int): List<Int> = if (count < 3) (0 until count).toList() else (0 until count).toList() + (count - 2 downTo 1).toList()

    fun gifHeight(width: Int, firstWidth: Int, firstHeight: Int): Int = (width.toDouble() * firstHeight / firstWidth).roundToInt().coerceIn(1, width * 2)

    fun gifEstimate(width: Int, height: Int, frames: Int): Long = width.toLong() * height * frames / 4 + frames * 800L

    fun gifFits(width: Int, height: Int, frames: Int): Boolean = width.toLong() * height * frames <= GIF_MAX_PIXELS

    fun gifWidthFor(wanted: Int, firstWidth: Int, firstHeight: Int, frames: Int): Int? =
        GIF_WIDTHS.filter { it <= wanted }.sortedDescending().firstOrNull { gifFits(it, gifHeight(it, firstWidth, firstHeight), frames) }

    fun size(bytes: Long): String = when {
        bytes >= 1_000_000 -> "${(bytes / 100_000) / 10.0} MB"
        bytes >= 1_000 -> "${bytes / 1_000} KB"
        else -> "$bytes B"
    }
}
