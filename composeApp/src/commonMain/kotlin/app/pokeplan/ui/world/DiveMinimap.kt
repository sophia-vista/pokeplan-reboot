package app.pokeplan.ui.world

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.DeepDive
import app.pokeplan.world.DiveSpot
import app.pokeplan.world.DiveState
import kotlin.math.floor
import kotlin.math.max

private const val CORNER_SHARE = 0.46f
private const val WHOLE_SHARE = 0.96f
private const val FLOOR_FILL = 0.55f
private const val SHADE = 0.25f

internal enum class DiveMapSize {
    CORNER, WHOLE, OFF;

    fun next(): DiveMapSize = entries[(ordinal + 1) % entries.size]
}

private fun Density.dot(width: Float, state: DiveState, size: DiveMapSize): Float {
    val share = if (size == DiveMapSize.WHOLE) WHOLE_SHARE else CORNER_SHARE
    return max(1f, floor(width * share / state.map.first().length))
}

private fun Density.diveMapBounds(width: Float, state: DiveState, size: DiveMapSize): Rect {
    val dot = dot(width, state, size)
    val wide = dot * state.map.first().length
    val left = if (size == DiveMapSize.WHOLE) (width - wide) / 2 else width - wide - Spacing.S.toPx()
    return Rect(Offset(left, Spacing.S.toPx()), Size(wide, dot * state.map.size))
}

internal fun DrawScope.diveMap(state: DiveState, size: DiveMapSize, hero: Offset) {
    if (size == DiveMapSize.OFF) return
    val wide = state.map.first().length
    val corner = diveMapBounds(this.size.width, state, size)
    val covers = size == DiveMapSize.CORNER && corner.inflate(Spacing.L.toPx()).contains(hero)
    val bounds = if (covers) corner.translate(Spacing.S.toPx() - corner.left, 0f) else corner
    val dot = dot(this.size.width, state, size)
    val line = max(1f, dot / 4)
    fun known(spot: DiveSpot) = spot.x in 0 until wide && spot.y in state.map.indices && spot.y * wide + spot.x in state.seen
    fun at(spot: DiveSpot) = Offset(bounds.left + spot.x * dot, bounds.top + spot.y * dot)
    fun middle(spot: DiveSpot) = at(spot) + Offset(dot / 2, dot / 2)
    fun square(spot: DiveSpot, color: Color, side: Float) {
        drawRect(Pixel.Outline, middle(spot) - Offset(side / 2 + line, side / 2 + line), Size(side + line * 2, side + line * 2))
        drawRect(color, middle(spot) - Offset(side / 2, side / 2), Size(side, side))
    }
    fun round(spot: DiveSpot, color: Color) {
        drawCircle(Pixel.Outline, dot * 0.7f + line, middle(spot))
        drawCircle(color, dot * 0.7f, middle(spot))
    }
    fun diamond(spot: DiveSpot, color: Color) {
        fun shape(reach: Float) = Path().apply {
            val c = middle(spot)
            moveTo(c.x, c.y - reach)
            lineTo(c.x + reach, c.y)
            lineTo(c.x, c.y + reach)
            lineTo(c.x - reach, c.y)
            close()
        }
        drawPath(shape(dot * 0.9f + line), Pixel.Outline)
        drawPath(shape(dot * 0.9f), color)
    }
    fun stairs(spot: DiveSpot) {
        square(spot, Color.White, dot * 1.6f)
        square(spot, Pixel.Outline, dot * 0.5f)
    }
    drawRect(Pixel.Outline, bounds.topLeft, bounds.size, alpha = SHADE)
    state.seen.forEach { cell ->
        val spot = DiveSpot(cell % wide, cell / wide)
        if (!DeepDive.open(state.map, spot)) return@forEach
        val corner = at(spot)
        drawRect(Pixel.Blue, corner, Size(dot, dot), alpha = FLOOR_FILL)
        fun wall(dx: Int, dy: Int) = !DeepDive.open(state.map, DiveSpot(spot.x + dx, spot.y + dy))
        if (wall(0, -1)) drawRect(Color.White, corner, Size(dot, line))
        if (wall(0, 1)) drawRect(Color.White, corner + Offset(0f, dot - line), Size(dot, line))
        if (wall(-1, 0)) drawRect(Color.White, corner, Size(line, dot))
        if (wall(1, 0)) drawRect(Color.White, corner + Offset(dot - line, 0f), Size(line, dot))
    }
    state.items.filter { known(it.spot) }.forEach { square(it.spot, Pixel.Amber, dot * 0.7f) }
    if (known(state.stairs)) stairs(state.stairs)
    state.foes.filter { DeepDive.visible(state, it.spot) }.forEach { diamond(it.spot, Pixel.GateTake) }
    state.allies.map { it.unit }.filter { it.hp > 0 }.forEach { round(it.spot, Pixel.Meadow) }
    round(state.hero.spot, Pixel.Yellow)
}
