package app.pokeplan.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.sp
import app.pokeplan.ui.Glide
import app.pokeplan.ui.PixelGlide
import app.pokeplan.ui.screens.LocalReduceMotion
import kotlinx.coroutines.delay

internal const val TICK_DRAW_MS = 190
private const val TICK_FROM_MS = 45f
private const val TICK_TO_MS = 189f
private const val LINE_FROM_MS = 130f

internal val LocalFinishing = compositionLocalOf<Glide?> { null }

class Finishing<T : Any> internal constructor(private val id: (T) -> Any) {
    private val leaving = mutableStateMapOf<Any, T>()
    private var before: List<T> = emptyList()

    val any: Boolean get() = leaving.isNotEmpty()

    fun holds(item: T): Boolean = id(item) in leaving

    fun gone(item: T) { leaving.remove(id(item)) }

    internal fun take(now: List<T>, open: (T) -> Boolean, done: (T) -> Boolean, still: Boolean) {
        now.filter(open).forEach { leaving.remove(id(it)) }
        if (!still) before.filter { open(it) && done(it) }.forEach { leaving[id(it)] = it }
        before = shown(now)
    }

    internal fun shown(now: List<T>): List<T> {
        if (leaving.isEmpty()) return now
        val woven = now.mapTo(mutableListOf()) { leaving[id(it)] ?: it }
        val present = now.mapTo(mutableSetOf(), id)
        before.forEachIndexed { i, old ->
            if (id(old) !in leaving || id(old) in present) return@forEachIndexed
            val above = before.take(i).lastOrNull { id(it) in present }
            woven.add(if (above == null) 0 else woven.indexOfFirst { id(it) == id(above) } + 1, old)
            present += id(old)
        }
        return woven
    }
}

@Composable
fun <T : Any> rememberFinishing(now: List<T>, id: (T) -> Any, open: (T) -> Boolean, done: (T) -> Boolean): Pair<Finishing<T>, List<T>> {
    val still = LocalReduceMotion.current
    val finishing = remember { Finishing(id) }
    remember(now) { finishing.take(now, open, done, still) }
    return finishing to finishing.shown(now)
}

@Composable
fun FinishingRow(finishing: Boolean, onGone: () -> Unit, content: @Composable () -> Unit) {
    if (!finishing) { Box { content() }; return }
    val tick = remember { Glide().apply { progress = PixelGlide.FIRST_MS / PixelGlide.TICK_MS } }
    val shut = remember { Glide().apply { progress = 0f } }
    LaunchedEffect(Unit) {
        PixelGlide.run(PixelGlide.TICK_MS) { tick.progress = it }
        delay(PixelGlide.TICK_REST_MS.toLong())
        PixelGlide.run(PixelGlide.ROW_OUT_MS) { shut.progress = it }
        onGone()
    }
    CompositionLocalProvider(LocalFinishing provides tick) {
        Box(Modifier.closingBy { shut.progress }) { content() }
    }
}

private fun Modifier.closingBy(progress: () -> Float): Modifier = clipToBounds().layout { measurable, constraints ->
    val placed = measurable.measure(constraints)
    val height = PixelGlide.snap(placed.height * (1f - PixelGlide.Out.transform(progress())), PixelGlide.artPixel(this))
    layout(placed.width, height.coerceIn(0, placed.height)) { placed.place(0, 0) }
}

@Composable
fun Modifier.crossOut(color: Color = Pixel.Ink): Modifier {
    val finishing = LocalFinishing.current ?: return this
    return drawWithContent {
        drawContent()
        val art = PixelGlide.artPixel(this)
        val lines = (size.height / LINE.toPx()).toInt().coerceAtLeast(1)
        val drawn = PixelGlide.part(finishing.progress * PixelGlide.TICK_MS, LINE_FROM_MS, PixelGlide.TICK_MS.toFloat()) * lines
        repeat(lines) { i ->
            val width = PixelGlide.snap(size.width * (drawn - i).coerceIn(0f, 1f), art).toFloat()
            val y = PixelGlide.snap(size.height * (i + 0.5f) / lines, art).toFloat()
            if (width > 0f) drawRect(color, Offset(0f, y), Size(width, art.toFloat()))
        }
    }
}

private val LINE = 18.sp

internal fun tickBoxInset(millis: Float): Int = when { millis < 30f -> 3; millis < 60f -> 2; millis < 90f -> 1; else -> 0 }

internal fun tickShown(millis: Float): Float = PixelGlide.part(millis, TICK_FROM_MS, TICK_TO_MS)
