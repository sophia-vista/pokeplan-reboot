package app.pokeplan.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import app.pokeplan.ui.screens.LocalReduceMotion
import app.pokeplan.ui.theme.LocalChromeColor
import app.pokeplan.ui.theme.LocalPageActive
import app.pokeplan.ui.theme.Pixel
import kotlin.math.abs

val LocalPageBackdrop = staticCompositionLocalOf<GraphicsLayer?> { null }

internal fun Modifier.recordedIn(layer: GraphicsLayer): Modifier = drawWithContent {
    layer.record { this@drawWithContent.drawContent() }
    drawLayer(layer)
}

internal class PageSpot {
    var bar = 0
    private var placed: LayoutCoordinates? = null

    fun place(at: LayoutCoordinates) { placed = at }

    fun origin(): Offset = placed?.takeIf { it.isAttached }?.positionInRoot() ?: Offset.Zero

    fun above(): Float = if (abs(origin().y - bar) < 1f) bar.toFloat() else 0f
}

@Composable
internal fun rememberPageSpot(): PageSpot {
    val spot = remember { PageSpot() }
    spot.bar = WindowInsets.statusBars.getTop(LocalDensity.current)
    return spot
}

internal fun Modifier.pageSpot(spot: PageSpot): Modifier = onPlaced(spot::place)

internal fun Modifier.pageBack(spot: PageSpot, backdrop: GraphicsLayer?, paper: Color, strip: () -> Color?, shown: () -> Boolean): Modifier = drawBehind {
    if (!shown()) return@drawBehind
    val above = spot.above()
    strip()?.let { if (above > 0f) drawRect(it, Offset(0f, -above), Size(size.width, above)) }
    drawRect(paper)
    if (backdrop != null) clipRect {
        val origin = spot.origin()
        translate(-origin.x, -origin.y) { drawLayer(backdrop) }
    }
}

internal fun Modifier.pageFade(alpha: () -> Float, above: () -> Float): Modifier = drawWithContent {
    val part = alpha()
    if (part >= 1f) drawContent()
    else drawIntoCanvas { canvas ->
        canvas.saveLayer(Rect(0f, -above(), size.width, size.height), Paint().apply { this.alpha = part })
        drawContent()
        canvas.restore()
    }
}.graphicsLayer {}

@Composable
internal fun PageOver(open: Boolean, chrome: MutableState<Color>? = null, content: @Composable () -> Unit) {
    val reduce = LocalReduceMotion.current
    val transition = updateTransition(open, label = "page over")
    val progress by transition.animateFloat({ if (reduce) snap() else tween(PixelGlide.PAGE_MS, easing = LinearEasing) }, label = "pixels") { if (it) 1f else 0f }
    if (!open && (reduce || (!transition.currentState && !transition.isRunning))) return
    val spot = rememberPageSpot()
    CompositionLocalProvider(LocalPageBackdrop provides null, LocalChromeColor provides chrome, LocalPageActive provides open) {
        Box(
            Modifier.fillMaxSize().pageSpot(spot)
                .pageSlide({ if (open) progress else 1f - progress }, deeper = open, over = true, above = spot::above)
                .pageBack(spot, null, Pixel.Paper, { chrome?.value }) { true }
                .pointerInput(Unit) {},
        ) { content() }
    }
}
