package app.pokeplan.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import app.pokeplan.ui.LocalUiSound
import app.pokeplan.ui.PixelGlide
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.rememberGlide
import app.pokeplan.ui.theme.GroupShape
import app.pokeplan.ui.theme.KeyBuild
import app.pokeplan.ui.theme.KeyLook
import app.pokeplan.ui.theme.KnobGlide
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.focusRing
import app.pokeplan.ui.theme.pixelFrame
import app.pokeplan.ui.theme.pixelKey
import app.pokeplan.ui.theme.pixelRound

internal val TabsUnderHeader = Modifier.padding(start = Spacing.Page, end = Spacing.Page, top = Spacing.L)

@Composable
internal fun <T> PageTabs(tabs: List<T>, selected: T, label: (T) -> String, modifier: Modifier = Modifier, onSelect: (T) -> Unit) =
    Segments(tabs.map(label), tabs.indexOf(selected), modifier) { onSelect(tabs[it]) }

private class SegmentPlaces { var boxes: List<Rect> = emptyList(); var row = 0f }

private val ThumbCorner = pixelRound(4)
private val ThumbInside = pixelRound(3)

@Composable
internal fun Segments(labels: List<String>, selected: Int, modifier: Modifier = Modifier, tone: Color = Pixel.Tone, onSelect: (Int) -> Unit) {
    val ui = LocalUiSound.current
    val style = MaterialTheme.typography.bodyLarge
    val bold = style.copy(fontWeight = FontWeight.Bold)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val natural = remember(labels, bold, density) { labels.map { measurer.measure(it, bold, softWrap = false).size.width + with(density) { (Spacing.S * 2).roundToPx() } } }
    val places = remember { SegmentPlaces() }
    val thumb = remember { KnobGlide() }
    val glide = rememberGlide(selected, PixelGlide.TABS_MS) { thumb.turn() }
    val panel = Pixel.Panel
    val look = KeyLook(panel, lerp(panel, tone, 0.62f), tone, tinted = false, build = KeyBuild.Raised)
    Layout(
        content = {
            labels.forEachIndexed { i, text ->
                val on = i == selected
                Box(
                    Modifier.focusRing(GroupShape).selectable(on, interactionSource = null, indication = null, role = Role.Tab) { ui(Sfx.CURSOR); onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text, Modifier.padding(horizontal = Spacing.S, vertical = Spacing.XS), style = if (on) bold else style,
                        color = if (on) tone else Pixel.InkSoft, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        modifier = modifier.selectableGroup().pixelFrame(Pixel.Shade, Pixel.Shade).drawBehind {
            val box = places.boxes.getOrNull(selected) ?: return@drawBehind
            val edge = Spacing.Tight.toPx() * 2
            if (box.top != places.row) thumb.settle()
            places.row = box.top
            thumb.place(box.left + edge, box.right - edge, glide, PixelGlide.artPixel(this))
            pixelKey(look, thumb.left, box.top + edge, thumb.right, box.bottom - edge, corner = ThumbCorner, inside = ThumbInside)
        },
    ) { measurables, constraints ->
        val target = Spacing.Target.roundToPx()
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else natural.sum()
        val rows = segmentRows(natural, width)
        val sized = rows.map { row ->
            val spare = (width - row.sumOf { natural[it] }).coerceAtLeast(0) / row.size
            val widths = row.mapIndexed { k, i -> if (k == row.lastIndex) 0 else natural[i].coerceAtMost(width) + spare }.let { it.dropLast(1) + (width - it.sum()) }
            val tall = row.mapIndexed { k, i -> measurables[i].minIntrinsicHeight(widths[k]) }.max().coerceAtLeast(target)
            row.mapIndexed { k, i -> measurables[i].measure(Constraints.fixed(widths[k], tall)) }
        }
        val boxes = mutableListOf<Rect>()
        layout(width, sized.sumOf { it.first().height }) {
            var y = 0
            sized.forEach { row ->
                var x = 0
                row.forEach { part ->
                    part.place(x, y)
                    boxes += Rect(x.toFloat(), y.toFloat(), (x + part.width).toFloat(), (y + part.height).toFloat())
                    x += part.width
                }
                y += row.first().height
            }
            places.boxes = boxes
        }
    }
}

internal fun segmentRows(natural: List<Int>, width: Int): List<List<Int>> {
    for (deep in 1..natural.size) {
        val rows = natural.indices.chunked((natural.size + deep - 1) / deep)
        if (deep == natural.size || rows.all { row -> row.sumOf { natural[it] } <= width }) return rows
    }
    return emptyList()
}
