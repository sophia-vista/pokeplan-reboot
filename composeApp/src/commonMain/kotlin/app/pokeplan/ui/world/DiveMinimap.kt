package app.pokeplan.ui.world

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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

internal fun Density.diveMapBounds(width: Float, state: DiveState, size: DiveMapSize): Rect {
    val dot = dot(width, state, size)
    val wide = dot * state.map.first().length
    val left = if (size == DiveMapSize.WHOLE) (width - wide) / 2 else width - wide - Spacing.S.toPx()
    return Rect(Offset(left, Spacing.S.toPx()), Size(wide, dot * state.map.size))
}

internal fun DrawScope.diveMap(state: DiveState, size: DiveMapSize) {
    if (size == DiveMapSize.OFF) return
    val wide = state.map.first().length
    val bounds = diveMapBounds(this.size.width, state, size)
    val dot = dot(this.size.width, state, size)
    val line = max(1f, dot / 4)
    fun known(spot: DiveSpot) = spot.x in 0 until wide && spot.y in state.map.indices && spot.y * wide + spot.x in state.seen
    fun at(spot: DiveSpot) = Offset(bounds.left + spot.x * dot, bounds.top + spot.y * dot)
    fun mark(spot: DiveSpot, color: Color) {
        drawRect(Pixel.Outline, at(spot) - Offset(line, line), Size(dot + line * 2, dot + line * 2))
        drawRect(color, at(spot), Size(dot, dot))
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
    state.items.filter { known(it.spot) }.forEach { mark(it.spot, Pixel.Amber) }
    if (known(state.stairs)) mark(state.stairs, Color.White)
    state.foes.filter { DeepDive.visible(state, it.spot) }.forEach { mark(it.spot, Pixel.GateTake) }
    state.partner?.takeIf { it.hp > 0 }?.let { mark(it.spot, Pixel.Meadow) }
    mark(state.hero.spot, Pixel.Yellow)
}
