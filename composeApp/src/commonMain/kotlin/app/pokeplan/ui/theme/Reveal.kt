package app.pokeplan.ui.theme

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import app.pokeplan.ui.Glide
import app.pokeplan.ui.PixelGlide
import app.pokeplan.ui.rememberGlide

private class RevealGlide(open: Boolean) {
    var tall = if (open) 1f else 0f
    var drawn = tall
    private var fromTall = tall
    private var fromDrawn = drawn

    fun turn() { fromTall = tall; fromDrawn = drawn }

    fun height(open: Boolean, glide: Glide): Float {
        val at = glide.progress
        tall = if (open) PixelGlide.mix(fromTall, 1f, PixelGlide.Out.transform(PixelGlide.part(at, 0f, 0.8f))) else PixelGlide.mix(fromTall, 0f, PixelGlide.Out.transform(at))
        if (at >= 1f) tall = if (open) 1f else 0f
        return tall
    }

    fun width(open: Boolean, glide: Glide): Float {
        val at = glide.progress
        drawn = if (open) PixelGlide.mix(fromDrawn, 1f, PixelGlide.part(at, 0f, 0.95f)) else PixelGlide.mix(fromDrawn, 0f, PixelGlide.part(at, 0f, 0.7f))
        return drawn
    }
}

@Composable
fun Reveal(open: Boolean, modifier: Modifier = Modifier, gap: Dp = Spacing.S, content: @Composable ColumnScope.() -> Unit) {
    val state = remember { RevealGlide(open) }
    val glide = rememberGlide(open, if (open) PixelGlide.ROW_IN_MS else PixelGlide.ROW_OUT_MS) { state.turn() }
    if (!open && !glide.moving) return
    Column(
        modifier.drawWithContent {
            if (!glide.moving) drawContent()
            else clipRect(right = PixelGlide.snap(size.width * state.width(open, glide), PixelGlide.artPixel(this)).toFloat()) { this@drawWithContent.drawContent() }
        }.layout { measurable, constraints ->
            val placed = measurable.measure(constraints)
            val part = state.height(open, glide)
            val height = if (glide.moving) PixelGlide.snap(placed.height * part, PixelGlide.artPixel(this)).coerceIn(0, placed.height) else placed.height
            layout(placed.width, height) { placed.place(0, 0) }
        }.padding(top = gap),
        content = content,
    )
}
