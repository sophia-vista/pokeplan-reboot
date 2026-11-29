package app.pokeplan.ui.mint

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.pokeplan.mint.CardDesign
import app.pokeplan.mint.CardStyle
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Spacing

// Card designs (REP-059): flat shapes drawn in code over the card's colour, UI chrome and not art. Every pattern lays its
// shapes on a grid of whole cells (`cell` px), so edges stay square at any size. Nothing here is saved but the design's id.

/** The pattern ink: white over a dark colour, near-black over a light one, so a pattern shows on every colour in both palettes. */
private fun patternInk(base: Color): Color {
    val luminance = 0.299f * base.red + 0.587f * base.green + 0.114f * base.blue
    return if (luminance > 0.55f) Color.Black.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.28f)
}

private fun DrawScope.cellRect(ink: Color, cell: Float, x: Int, y: Int, w: Int = 1, h: Int = 1) {
    val left = x * cell
    val top = y * cell
    if (left >= size.width || top >= size.height) return
    drawRect(ink, Offset(left, top), Size(minOf(w * cell, size.width - left), minOf(h * cell, size.height - top)))
}

private fun DrawScope.drawDesign(design: CardDesign, ink: Color) {
    val cell = size.height / 8f
    val cols = (size.width / cell).toInt() + 1
    val rows = 8
    when (design) {
        CardDesign.PLAIN -> Unit
        CardDesign.STRIPES -> for (x in 0 until cols step 2) cellRect(ink, cell, x, 0, 1, rows)
        CardDesign.DIAGONAL -> for (y in 0 until rows) for (x in 0 until cols) if ((x + y) % 4 == 0) cellRect(ink, cell, x, y)
        CardDesign.CHECKS -> for (y in 0 until rows) for (x in 0 until cols) if ((x + y) % 2 == 0) cellRect(ink, cell, x, y)
        CardDesign.DOTS -> for (y in 1 until rows step 2) for (x in (if (y % 4 == 1) 1 else 2) until cols step 2) cellRect(ink, cell, x, y)
        CardDesign.GRID -> {
            for (x in 0 until cols step 3) cellRect(ink, cell, x, 0, 1, rows)
            for (y in 0 until rows step 3) cellRect(ink, cell, 0, y, cols, 1)
        }
        CardDesign.ZIGZAG -> for (x in 0 until cols) {
            val phase = x % 6
            val y = if (phase < 4) phase else 6 - phase
            cellRect(ink, cell, x, y + 1, 1, 1)
            cellRect(ink, cell, x, y + 4, 1, 1)
        }
        CardDesign.STAIRS -> for (x in 0 until cols) {
            val h = (x % 8) + 1
            cellRect(ink, cell, x, rows - h, 1, h)
        }
        CardDesign.CHEVRON -> for (x in 0 until cols) {
            val d = if (x % 8 < 4) x % 8 else 7 - x % 8
            for (band in 0 until 3) cellRect(ink, cell, x, d + band * 3, 1, 1)
        }
        CardDesign.DIAMONDS -> for (y in 0 until rows) for (x in 0 until cols) {
            val dx = kotlin.math.abs(x % 6 - 3)
            val dy = kotlin.math.abs(y % 6 - 3)
            if (dx + dy == 3) cellRect(ink, cell, x, y)
        }
        CardDesign.BRICKS -> for (y in 0 until rows) {
            if (y % 2 == 0) cellRect(ink, cell, 0, y, cols, 1)
            else for (x in (if ((y / 2) % 2 == 0) 0 else 2) until cols step 4) cellRect(ink, cell, x, y)
        }
        CardDesign.CROSSES -> for (cy in 1 until rows step 4) for (cx in (if (cy == 1) 1 else 3) until cols step 4) {
            cellRect(ink, cell, cx, cy)
            cellRect(ink, cell, cx - 1, cy)
            cellRect(ink, cell, cx + 1, cy)
            cellRect(ink, cell, cx, cy - 1)
            cellRect(ink, cell, cx, cy + 1)
        }
        CardDesign.BANDS -> {
            cellRect(ink, cell, 0, 1, cols, 2)
            cellRect(ink, cell, 0, 5, cols, 1)
        }
        CardDesign.CORNERS -> {
            val n = 3
            for (i in 0 until n) {
                cellRect(ink, cell, 0, i, n - i)
                cellRect(ink, cell, 0, rows - 1 - i, n - i)
            }
            val right = (size.width / cell).toInt()
            for (i in 0 until n) {
                cellRect(ink, cell, right - (n - i), i, n - i)
                cellRect(ink, cell, right - (n - i), rows - 1 - i, n - i)
            }
        }
        CardDesign.FRAMES -> {
            val right = (size.width / cell).toInt()
            for (inset in 0..2) {
                val w = right - inset * 2
                val h = rows - inset * 2
                if (w <= 0 || h <= 0) break
                cellRect(ink, cell, inset, inset, w, 1)
                cellRect(ink, cell, inset, rows - 1 - inset, w, 1)
                cellRect(ink, cell, inset, inset, 1, h)
                cellRect(ink, cell, right - 1 - inset, inset, 1, h)
            }
        }
        CardDesign.TARTAN -> {
            for (x in 1 until cols step 4) cellRect(ink.copy(alpha = ink.alpha * 0.7f), cell, x, 0, 2, rows)
            for (y in 1 until rows step 4) cellRect(ink.copy(alpha = ink.alpha * 0.7f), cell, 0, y, cols, 2)
        }
        CardDesign.RISING -> {
            val right = (size.width / cell).toInt()
            for (r in 1..4) for (y in rows - r until rows) for (x in right - r * 2 until right) if ((r % 2) == 1) cellRect(ink, cell, x, y)
        }
        CardDesign.WEAVE -> for (y in 0 until rows) for (x in 0 until cols) {
            if ((x / 2 + y / 2) % 2 == 0) { if (x % 2 == 0) cellRect(ink, cell, x, y) } else if (y % 2 == 0) cellRect(ink, cell, x, y)
        }
    }
}

/** A card: the colour with the design over it, in a square-cornered frame. Clipped to its bounds, so a pattern never spills. */
@Composable
internal fun CardFace(card: String, modifier: Modifier = Modifier, frame: Dp = 2.dp) {
    val base = accountColor(card)
    val design = CardDesign.of(card)
    val ink = patternInk(base)
    Canvas(modifier.border(frame, Pixel.Border)) {
        drawRect(base)
        drawDesign(design, ink)
    }
}

/** The look of a card in the edit form: a preview, then a grid of every design on the chosen colour. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CardDesignGrid(card: String, onPick: (String) -> Unit) {
    val colour = CardStyle.colourPart(card)
    val now = CardDesign.of(card)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        FieldLabel("Card design")
        FlowRow(
            Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S),
            maxItemsInEachRow = 3,
        ) {
            CardDesign.entries.forEach { d ->
                val on = d == now
                Box(
                    Modifier.weight(1f).height(Spacing.Target + Spacing.S)
                        .selectable(selected = on, role = Role.RadioButton, onClick = { onPick(CardStyle.join(colour, d)) })
                        .border(if (on) 3.dp else 2.dp, if (on) Pixel.Ink else Pixel.Border).padding(if (on) 3.dp else 2.dp)
                        .semantics { contentDescription = "${d.label} design" },
                ) {
                    CardFace(CardStyle.join(colour, d), Modifier.fillMaxWidth().height(Spacing.Target), frame = 0.dp)
                }
            }
        }
    }
}

/** A small card face for a list row: the colour and design at the size of a name's line. */
@Composable
internal fun CardChip(card: String) {
    CardFace(card, Modifier.size(width = 32.dp, height = 20.dp), frame = 1.dp)
}
