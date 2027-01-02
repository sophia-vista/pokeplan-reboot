package app.pokeplan.ui

import androidx.compose.animation.core.Easing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.screens.LocalReduceMotion
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

object PixelGlide {
    const val TABS_MS = 190
    const val SWITCH_MS = 170
    const val TICK_MS = 330
    const val TICK_REST_MS = 40
    const val SHEET_IN_MS = 210
    const val SHEET_OUT_MS = 150
    const val PAGE_MS = 250
    const val FADE_MS = 120
    const val ROW_IN_MS = 210
    const val ROW_OUT_MS = 170
    const val BAR_MS = 320
    const val BAR_BLINK_MS = 100
    const val DIGIT_MS = 190
    const val DIGIT_GAP_MS = 45
    const val REWARD_MS = 430

    const val FIRST_MS = 10f
    private const val SECOND_MS = 22f
    private const val STEP_MS = 24

    val Out = Easing { 1f - (1f - it.coerceIn(0f, 1f)).pow(1.6f) }

    fun artPixel(density: Density): Int = with(density) { 2.dp.roundToPx() }.coerceAtLeast(1)

    fun snap(value: Float, art: Int): Int = (value / art).roundToInt() * art

    fun mix(from: Float, to: Float, progress: Float): Float = from + (to - from) * progress

    fun part(progress: Float, from: Float, to: Float): Float = ((progress - from) / (to - from)).coerceIn(0f, 1f)

    fun millisFor(distance: Float, art: Int, longest: Int): Int = (abs(distance) / art).roundToInt().times(STEP_MS).coerceIn(1, longest)

    fun leading(progress: Float): Float = Out.transform(part(progress, 0f, 0.74f))

    fun trailing(progress: Float): Float = Out.transform(part(progress, 0.12f, 1f))

    internal suspend fun run(millis: Int, step: (Float) -> Unit) {
        val scale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
        val whole = millis * scale
        if (whole <= SECOND_MS) { step(1f); return }
        var start = 0L
        var progress = 0f
        while (progress < 1f) withFrameNanos { now ->
            if (start == 0L) start = now - (SECOND_MS * NANOS).toLong()
            progress = ((now - start) / NANOS / whole).coerceIn(0f, 1f)
            step(progress)
        }
    }

    private const val NANOS = 1_000_000f
}

@Stable
class Glide internal constructor() {
    var progress by mutableFloatStateOf(1f)
        internal set
    val moving: Boolean by derivedStateOf { progress < 1f }
}

@Composable
fun rememberGlide(target: Any?, millis: Int, fromStart: Boolean = false, onTurn: () -> Unit = {}): Glide {
    val still = LocalReduceMotion.current
    val glide = remember { Glide() }
    val known = remember { booleanArrayOf(fromStart) }
    remember(target) {
        if (known[0]) onTurn()
        glide.progress = if (known[0] && !still) (PixelGlide.FIRST_MS / millis).coerceAtMost(1f) else 1f
        known[0] = true
        target
    }
    LaunchedEffect(target) { if (glide.progress < 1f) PixelGlide.run(millis) { glide.progress = it } }
    return glide
}

@Composable
fun Modifier.drawnIn(): Modifier {
    val glide = rememberGlide(Unit, PixelGlide.ROW_IN_MS, fromStart = true)
    return drawnFromLeft { glide.progress }
}

fun Modifier.drawnFromLeft(shown: () -> Float): Modifier = drawWithContent {
    val part = shown()
    if (part >= 1f) drawContent()
    else if (part > 0f) clipRect(right = PixelGlide.snap(size.width * part, PixelGlide.artPixel(this)).toFloat()) { this@drawWithContent.drawContent() }
}
