package app.pokeplan.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.VerticalAlignmentLine
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt

private val PictureStart = VerticalAlignmentLine(::minOf)
private val PictureEnd = VerticalAlignmentLine(::maxOf)

internal const val GLYPH_GRID = 24
private const val USUAL_BLANK = 2
internal val GlyphBlanks = mapOf(
    "arrow-down" to 5, "arrow-left" to 4, "arrow-right" to 4, "arrow-up" to 5, "check" to 4, "chevron-left" to 8, "chevron-right" to 8,
    "clipboard" to 4, "close" to 5, "eye" to 0, "eye-off" to 0, "flag" to 4, "menu" to 4, "minus" to 4,
    "more-horizontal" to 1, "play" to 7, "plus" to 4, "repeat" to 3, "settings-cog" to 0, "star" to 1, "undo" to 4,
)

internal fun glyphBlank(glyph: String): Int = GlyphBlanks[glyph] ?: USUAL_BLANK

internal fun Modifier.pictureEdges(glyph: String): Modifier = layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    val blank = (p.width * glyphBlank(glyph) / GLYPH_GRID.toFloat()).roundToInt()
    layout(p.width, p.height, mapOf(PictureStart to blank, PictureEnd to p.width - blank)) { p.place(0, 0) }
}

internal fun Modifier.pictureAtStart(): Modifier = layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    val picture = p[PictureStart].takeIf { it != AlignmentLine.Unspecified } ?: 0
    val x = Spacing.Page.roundToPx() - picture
    layout((p.width + x).coerceAtLeast(0), p.height) { p.place(x, 0) }
}

internal fun Modifier.pictureAtEnd(): Modifier = layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    val picture = p[PictureEnd].takeIf { it != AlignmentLine.Unspecified } ?: p.width
    layout(picture + Spacing.Page.roundToPx(), p.height) { p.place(0, 0) }
}
