package app.pokeplan.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing

private val PLOT_HEIGHT = 132.dp
private val AXIS_WIDTH = 52.dp

@Composable
internal fun Headline(value: String, caption: String, large: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Text(value, style = if (large) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium, color = Pixel.Ink)
        Text(caption, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

@Composable
internal fun ChartPlot(high: String, low: String, columns: Int, spoken: String, onPick: (Int) -> Unit, under: @Composable () -> Unit, draw: DrawScope.() -> Unit) {
    val grid = Pixel.Border
    val pick by rememberUpdatedState(onPick)
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Column(Modifier.width(AXIS_WIDTH).height(PLOT_HEIGHT).clearAndSetSemantics { }, verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.End) {
            Text(high, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            Text(low, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Canvas(
                Modifier.fillMaxWidth().height(PLOT_HEIGHT)
                    .semantics { contentDescription = spoken }
                    .pointerInput(columns) { detectTapGestures { at -> pick((at.x / (size.width / columns)).toInt().coerceIn(0, columns - 1)) } },
            ) {
                chartGrid(grid)
                draw()
            }
            under()
        }
    }
}

@Composable
internal fun ChartLabels(labels: List<String>, strong: Int?) {
    Row(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
        labels.forEachIndexed { i, label ->
            Text(
                label, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall,
                color = if (i == strong) Pixel.Ink else Pixel.InkSoft, maxLines = 1, softWrap = false,
            )
        }
    }
}

@Composable
internal fun ChartEnds(first: String, middle: String, last: String) {
    Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(first, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        Text(middle, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        Text(last, style = MaterialTheme.typography.bodySmall, color = Pixel.Ink)
    }
}

private fun DrawScope.chartGrid(color: Color) {
    val dash = 4.dp.toPx()
    val t = Sizes.Hairline.toPx().coerceAtLeast(1f)
    for (k in 0..2) {
        val y = (size.height - t) * k / 2f
        var x = 0f
        while (x < size.width) { drawRect(color, Offset(x, y), Size(minOf(dash, size.width - x), t)); x += dash * 2 }
    }
}

internal fun DrawScope.chartPicked(column: Int, columns: Int, soft: Color) {
    val width = size.width / columns
    drawRect(soft.copy(alpha = 0.16f), Offset((column * width).toInt().toFloat(), 0f), Size(width, size.height))
}

internal fun DrawScope.chartGap(left: Float, width: Float, soft: Color, dense: Boolean = false) {
    val tick = (if (dense) Sizes.Hairline else Sizes.Line).toPx()
    drawRect(soft.copy(alpha = 0.55f), Offset(left, size.height - tick), Size(width, tick))
}

internal fun DrawScope.chartDotted(y: Float, ink: Color) {
    val t = Sizes.Hairline.toPx().coerceAtLeast(1f)
    var x = 0f
    while (x < size.width) { drawRect(ink.copy(alpha = 0.6f), Offset(x, y), Size(minOf(2.dp.toPx(), size.width - x), t)); x += 5.dp.toPx() }
}

internal fun DrawScope.chartLine(points: List<Offset?>, accent: Color, dense: Boolean = false) {
    val stroke = (if (dense) 1.5.dp else 2.dp).toPx()
    val dashed = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
    var before = -1
    points.forEachIndexed { i, to ->
        if (to == null) return@forEachIndexed
        val from = points.getOrNull(before)
        if (from != null) {
            if (i == before + 1) drawLine(accent, from, to, strokeWidth = stroke, cap = StrokeCap.Square)
            else drawLine(accent.copy(alpha = 0.55f), from, to, strokeWidth = stroke, pathEffect = dashed)
        }
        before = i
    }
}

internal fun DrawScope.chartDot(at: Offset, picked: Boolean, accent: Color, ink: Color, dense: Boolean = false) {
    val dot = (if (dense) 3.dp else 6.dp).toPx()
    val ring = 2.dp.toPx()
    if (picked) drawRect(ink, Offset(at.x - dot / 2f - ring, at.y - dot / 2f - ring), Size(dot + ring * 2, dot + ring * 2))
    drawRect(accent, Offset(at.x - dot / 2f, at.y - dot / 2f), Size(dot, dot))
}
