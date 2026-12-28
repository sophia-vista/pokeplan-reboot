package app.pokeplan.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.Glide
import app.pokeplan.ui.PixelGlide
import app.pokeplan.ui.drawnFromLeft
import app.pokeplan.ui.rememberGlide

@Composable
fun PixelToggle(on: Boolean, modifier: Modifier = Modifier) {
    val knob = remember { KnobGlide() }
    val glide = rememberGlide(on, PixelGlide.SWITCH_MS) { knob.turn() }
    val green = Pixel.Green
    val off = KeyLook(Pixel.Shade, Pixel.InkSoft, Pixel.Ink, tinted = false)
    val full = KeyLook(green, green, Pixel.Ink, tinted = false)
    val raisedOn = KeyLook(Color.White, lerp(green, Color.Black, 0.35f), Pixel.Ink, tinted = false, build = KeyBuild.Raised)
    val raisedOff = KeyLook(Color.White, Pixel.InkSoft, Pixel.Ink, tinted = false, build = KeyBuild.Raised)
    Box(
        modifier.size(width = 48.dp, height = 28.dp).drawBehind {
            val art = PixelGlide.artPixel(this)
            val near = 4.dp.toPx()
            val wide = 20.dp.toPx()
            val far = size.width - near - wide
            knob.place(if (on) far else near, if (on) far + wide else near + wide, glide, art)
            val middle = (knob.left + knob.right) / 2
            pixelKey(if (on && !glide.moving) full else off, corner = TrackCorner, inside = TrackInside)
            if (glide.moving) clipRect(right = middle) { pixelKey(full, corner = TrackCorner, inside = TrackInside) }
            val top = (size.height - wide) / 2
            pixelKey(if (on) raisedOn else raisedOff, knob.left, top, knob.right, top + wide, corner = KnobCorner, inside = KnobInside)
        },
    )
}

private val TrackCorner = pixelRound(4)
private val TrackInside = pixelRound(3)
internal val KnobCorner = pixelRound(3)
internal val KnobInside = pixelRound(2)

class KnobGlide {
    var left = 0f
        private set
    var right = 0f
        private set
    private var fromLeft = 0f
    private var fromRight = 0f

    fun turn() { fromLeft = left; fromRight = right }

    fun settle() { fromLeft = 0f; fromRight = 0f }

    fun place(toLeft: Float, toRight: Float, glide: Glide, art: Int) {
        val at = glide.progress
        if (at >= 1f || fromRight <= fromLeft) { left = toLeft; right = toRight; return }
        val lead = PixelGlide.leading(at)
        val trail = PixelGlide.trailing(at)
        val ahead = toLeft > fromLeft
        left = PixelGlide.snap(PixelGlide.mix(fromLeft, toLeft, if (ahead) trail else lead), art).toFloat()
        right = PixelGlide.snap(PixelGlide.mix(fromRight, toRight, if (ahead) lead else trail), art).toFloat()
    }
}

@Composable
fun PixelCheck(on: Boolean, modifier: Modifier = Modifier, color: Color = Pixel.Green) {
    TickBox(on, if (on) color else Pixel.InkSoft, color, modifier = modifier)
}

@Composable
internal fun TickBox(done: Boolean, edge: Color, fill: Color, glyph: String = "check", modifier: Modifier = Modifier) {
    val finishing = LocalFinishing.current
    val own = rememberGlide(done, TICK_DRAW_MS)
    val millis = { if (finishing != null) finishing.progress * PixelGlide.TICK_MS else if (own.moving) own.progress * TICK_DRAW_MS else Float.MAX_VALUE }
    val ticked = done || finishing != null
    val empty = Pixel.Panel
    Box(
        modifier.size(Spacing.XL).pixelFrame(empty, edge).drawBehind {
            if (!ticked) return@drawBehind
            val inset = tickBoxInset(millis()) * 2.dp.toPx()
            drawPath(stairRect(2.dp.toPx(), inset, inset, size.width - inset, size.height - inset, TickCorner), fill)
        },
        contentAlignment = Alignment.Center,
    ) { if (ticked) app.pokeplan.ui.Glyph(glyph, onFill(fill), Modifier.drawnFromLeft { tickShown(millis()) }, size = 16.dp) }
}

private val TickCorner = intArrayOf(1, 0)

@Composable
fun CheckRow(label: String, on: Boolean, modifier: Modifier = Modifier, detail: String? = null, color: Color = Pixel.Green, icon: String? = null, onChange: (Boolean) -> Unit) {
    Row(
        modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).clip(PixelShape).focusRing(PixelShape)
            .toggleable(value = on, role = Role.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        PixelCheck(on, color = color)
        if (icon != null) app.pokeplan.ui.ItemIcon(icon, size = 28.dp, description = null)
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun PixelSlider(value: Float, onChange: (Float) -> Unit, modifier: Modifier = Modifier, steps: Int = 0, valueRange: ClosedFloatingPointRange<Float> = 0f..1f, color: Color = Pixel.Blue) {
    val interaction = remember { MutableInteractionSource() }
    val colors = SliderDefaults.colors(activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent)
    Slider(
        value = value, onValueChange = onChange, valueRange = valueRange, steps = steps, colors = colors, interactionSource = interaction,
        thumb = { Box(Modifier.size(24.dp).pixelFrame(Pixel.Panel, color)) },
        track = { state ->
            val f = ((state.value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
            Box(
                Modifier.fillMaxWidth().height(12.dp).drawBehind {
                    val p = 2.dp.toPx()
                    drawPath(stairRect(p, 0f, 0f, size.width, size.height, intArrayOf(1, 0)), Pixel.Border)
                    if (f > 0f) drawPath(stairRect(p, 0f, 0f, maxOf(size.width * f, 2 * p), size.height, intArrayOf(1, 0)), color)
                },
            )
        },
        modifier = modifier,
    )
}
