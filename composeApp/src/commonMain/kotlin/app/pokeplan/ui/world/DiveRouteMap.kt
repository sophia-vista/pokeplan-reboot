package app.pokeplan.ui.world

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.drawPixelLine
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.DiveDoor
import app.pokeplan.world.DiveRoute
import app.pokeplan.world.DiveRun
import app.pokeplan.world.DiveState
import app.pokeplan.world.DiveWay

private const val APART = 0.31f
private const val HERE = 0.35f
private val NODE = 48.dp

private fun column(width: Int, lane: Int): Float = 0.5f + (lane - (width - 1) / 2f) * APART

internal fun routeSpoken(state: DiveState): String = DiveRoute.ahead(state).drop(1).joinToString(". ") { floor ->
    "Floor $floor: " + DiveRoute.row(state.seed, floor).joinToString(" or ") { it.title }
}

@Composable
internal fun DiveRouteMap(state: DiveState, ways: List<DiveWay>, modifier: Modifier) {
    val floors = DiveRoute.ahead(state).toList()
    val rows = floors.map { if (it == state.floor) listOf(DiveDoor.PLAIN) else DiveRoute.row(state.seed, it) }
    val width = { floor: Int -> DiveRoute.row(state.seed, floor).size }
    val accent = Module.WORLD.look.accent
    val open = ways.map { it.lane }.toSet()
    val lines = Pixel.Border
    BoxWithConstraints(modifier.background(Pixel.Panel).border(Sizes.Line, Pixel.Border).clearAndSetSemantics { contentDescription = "The way ahead. ${routeSpoken(state)}" }) {
        val step = maxHeight / floors.size
        val node = minOf(NODE, step - Spacing.S)
        fun x(floor: Int, lane: Int): Dp = maxWidth * column(width(floor), if (floor == state.floor) lane.coerceIn(0, width(floor) - 1) else lane)
        fun y(row: Int): Dp = maxHeight - step * (row + 0.5f)
        Canvas(Modifier.fillMaxSize()) {
            floors.dropLast(1).forEachIndexed { row, floor ->
                val from = if (row == 0) listOf(state.lane) else rows[row].indices.toList()
                from.forEach { lane ->
                    DiveRoute.lanes(floor, lane).forEach { next ->
                        drawPixelLine(
                            if (row == 0) accent else lines, Offset(x(floor, lane).toPx(), y(row).toPx()), Offset(x(floor + 1, next).toPx(), y(row + 1).toPx()), (if (row == 0) Sizes.Frame else Sizes.Line).toPx(),
                        )
                    }
                }
            }
        }
        floors.forEachIndexed { row, floor ->
            Text("$floor", Modifier.offset(Spacing.S, y(row) - Spacing.S), style = MaterialTheme.typography.titleSmall, color = Pixel.InkSoft)
            val here = row == 0
            rows[row].forEachIndexed { lane, door ->
                val at = if (here) state.lane else lane
                val edge = if (here || (row == 1 && lane in open)) accent else if (door == DiveDoor.BOSS) Pixel.Danger else lines
                Box(
                    Modifier.offset(x(floor, at) - node / 2, y(row) - node / 2).size(node)
                        .background(Pixel.Paper).background(if (here) accent.copy(alpha = HERE) else Color.Transparent).border(Sizes.Frame, edge),
                    contentAlignment = Alignment.Center,
                ) { if (here) DiveFace(state.hero.species) else DiveDoorIcon(state, door) }
            }
        }
        val boss = DiveRun.places[DiveRun.place(state.seed, floors.last(), state.after)].boss
        Text(Dex.species(boss).name + if (wideText()) "" else " waits", Modifier.offset(maxWidth / 2 + node / 2 + Spacing.S, y(floors.lastIndex) - Spacing.S).widthIn(max = maxWidth / 2 - node / 2 - Spacing.L), style = MaterialTheme.typography.titleSmall)
    }
}
