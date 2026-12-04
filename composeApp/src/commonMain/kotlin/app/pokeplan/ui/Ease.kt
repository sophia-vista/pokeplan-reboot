package app.pokeplan.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import app.pokeplan.ui.screens.LocalReduceMotion

object Ease {
    /** Pixel motion (owner, 4 December 2026): the value moves in [steps] visible jumps instead of gliding, like a sprite sheet. */
    fun Steps(steps: Int) = androidx.compose.animation.core.Easing { f -> if (f >= 1f) 1f else kotlin.math.floor(f.coerceIn(0f, 1f) * steps) / steps }

    /** Five frames: enough to read as a transition, few enough to read as pixels. */
    val Pixel = Steps(PIXEL_STEPS)

    val Smooth = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val Out = CubicBezierEasing(0.17f, 1f, 0.32f, 0.9999f)
    val Spring = CubicBezierEasing(0.35f, 1.55f, 0.65f, 1f)
    val InOut = CubicBezierEasing(0.66f, 0f, 0.34f, 1f)
}

const val PIXEL_STEPS = 5
const val PIXEL_MS = 200

const val PRESS_SCALE = 0.98f
const val PRESS_MS = 120

/** A key under a mouse or stylus pointer grows a touch and springs back on release; a finger never hovers, so phones see only the press. */
const val HOVER_SCALE = 1.03f
const val HOVER_MS = 180

@Composable
fun Modifier.pressScale(source: InteractionSource): Modifier {
    if (LocalReduceMotion.current) return this
    val pressed by source.collectIsPressedAsState()
    val hovered by source.collectIsHoveredAsState()
    val scale = remember { Animatable(1f) }
    LaunchedEffect(pressed, hovered) {
        when {
            pressed -> scale.animateTo(PRESS_SCALE, tween(PRESS_MS, easing = Ease.Smooth))
            hovered -> scale.animateTo(HOVER_SCALE, tween(HOVER_MS, easing = Ease.Spring))
            else -> scale.animateTo(1f, tween(HOVER_MS, easing = Ease.Smooth))
        }
    }
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}

@Composable
fun Modifier.entrance(): Modifier {
    val calm = LocalReduceMotion.current
    val progress = remember { Animatable(if (calm) 1f else 0f) }
    LaunchedEffect(Unit) { if (!calm) progress.animateTo(1f, tween(280, easing = Ease.Smooth)) }
    val rise = 6 * LocalDensity.current.density
    return alpha(progress.value).graphicsLayer { translationY = (1f - progress.value) * rise }
}
