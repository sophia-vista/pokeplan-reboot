package app.pokeplan.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun PixelToggle(on: Boolean, modifier: Modifier = Modifier) {
    val track = if (on) Pixel.Green else Pixel.Shade
    val edge = if (on) Pixel.Green else Pixel.InkSoft
    Box(modifier.size(width = 44.dp, height = 24.dp).pixelFrame(track, edge), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
        Box(Modifier.offset(x = if (on) (-4).dp else 4.dp).size(14.dp).pixelFrame(if (on) Color.White else Pixel.InkSoft, if (on) Color.White else Pixel.InkSoft))
    }
}

/** A tick box, for choosing among items. A [PixelToggle] is for a setting that takes effect at once. */
@Composable
fun PixelCheck(on: Boolean, modifier: Modifier = Modifier, color: Color = Pixel.Green) {
    Box(
        modifier.size(Spacing.XL).background(if (on) color else Pixel.Panel, PixelShape).border(Sizes.Hairline, if (on) color else Pixel.InkSoft, PixelShape),
        contentAlignment = Alignment.Center,
    ) { if (on) app.pokeplan.ui.Glyph("check", Color.White, size = 16.dp) }
}

/** A row that is ticked or not: the box first, the words beside it, the whole row the target. */
@Composable
fun CheckRow(label: String, on: Boolean, modifier: Modifier = Modifier, detail: String? = null, color: Color = Pixel.Green, onChange: (Boolean) -> Unit) {
    Row(
        modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).clip(PixelShape).focusRing(PixelShape)
            .toggleable(value = on, role = Role.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        PixelCheck(on, color = color)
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
