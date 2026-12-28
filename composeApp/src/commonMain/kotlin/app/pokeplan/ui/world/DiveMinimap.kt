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
import kotlin.math.round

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

internal fun DrawScope.mapSquare(map: List<String>, spot: DiveSpot, origin: Offset, dot: Float) {
    if (!DeepDive.open(map, spot)) return
    val line = max(1f, dot / 4)
    val corner = origin + Offset(spot.x * dot, spot.y * dot)
    drawRect(Pixel.Blue, corner, Size(dot, dot), alpha = FLOOR_FILL)
    fun wall(dx: Int, dy: Int) = !DeepDive.open(map, DiveSpot(spot.x + dx, spot.y + dy))
    if (wall(0, -1)) drawRect(Color.White, corner, Size(dot, line))
    if (wall(0, 1)) drawRect(Color.White, corner + Offset(0f, dot - line), Size(dot, line))
    if (wall(-1, 0)) drawRect(Color.White, corner, Size(line, dot))
    if (wall(1, 0)) drawRect(Color.White, corner + Offset(dot - line, 0f), Size(line, dot))
}

internal fun DrawScope.mapStairs(spot: DiveSpot, origin: Offset, dot: Float) {
    val line = max(1f, dot / 4)
    fun square(color: Color, side: Float) = drawRect(color, origin + Offset((spot.x + 0.5f) * dot - side / 2, (spot.y + 0.5f) * dot - side / 2), Size(side, side))
    square(Pixel.Outline, dot * 1.6f + line * 2)
    square(Color.White, dot * 1.6f)
    square(Pixel.Outline, dot * 0.5f)
}

private fun DrawScope.mapMark(middle: Offset, color: Color, side: Float, line: Float) {
    val corner = Offset(round(middle.x - side / 2), round(middle.y - side / 2))
    drawRect(Pixel.Outline, corner - Offset(line, line), Size(side + line * 2, side + line * 2))
    drawRect(color, corner, Size(side, side))
}

internal fun DrawScope.mapDot(spot: DiveSpot, color: Color, origin: Offset, dot: Float) {
    mapMark(origin + Offset((spot.x + 0.5f) * dot, (spot.y + 0.5f) * dot), color, round(dot * 1.4f), max(1f, round(dot / 4)))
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
    fun cross(spot: DiveSpot, color: Color) {
        val arm = max(1f, round(dot * 0.6f))
        val corner = Offset(round(middle(spot).x - arm * 1.5f), round(middle(spot).y - arm * 1.5f))
        listOf(Pixel.Outline to line, color to 0f).forEach { (ink, edge) ->
            drawRect(ink, corner + Offset(-edge, arm - edge), Size(arm * 3 + edge * 2, arm + edge * 2))
            drawRect(ink, corner + Offset(arm - edge, -edge), Size(arm + edge * 2, arm * 3 + edge * 2))
        }
    }
    drawRect(Pixel.Outline, bounds.topLeft, bounds.size, alpha = SHADE)
    state.seen.forEach { cell -> mapSquare(state.map, DiveSpot(cell % wide, cell / wide), bounds.topLeft, dot) }
    state.items.filter { known(it.spot) }.forEach { mapMark(middle(it.spot), Pixel.Amber, round(dot * 0.7f), line) }
    if (known(state.stairs)) mapStairs(state.stairs, bounds.topLeft, dot)
    state.foes.filter { DeepDive.visible(state, it.spot) }.forEach { cross(it.spot, Pixel.GateTake) }
    state.allies.map { it.unit }.filter { it.hp > 0 }.forEach { mapDot(it.spot, Pixel.Meadow, bounds.topLeft, dot) }
    mapDot(state.hero.spot, Pixel.Yellow, bounds.topLeft, dot)
}
