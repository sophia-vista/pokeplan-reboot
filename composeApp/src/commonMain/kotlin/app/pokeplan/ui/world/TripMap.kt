package app.pokeplan.ui.world

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.launcher.TownTiles
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.world.DeepDive
import app.pokeplan.world.DiveSpot
import app.pokeplan.world.TripFloor
import app.pokeplan.world.TripFloors
import kotlin.math.floor
import kotlin.math.max

private val TALL = 120.dp
private const val UNSEEN = 0.18f

internal fun walked(now: Long, from: Long, per: Long): Float = if (per <= 0) 0f else ((now - from).coerceAtLeast(0) % per).toFloat() / per

@Composable
internal fun TripMap(dungeon: String, trip: Long, floor: Int, floors: Int, share: Float) {
    val made = remember(dungeon, trip, floor, floors) { TripFloors.make(TownTiles.source(dungeonTiles(dungeon)), trip, floor, floors) }
    val step = made.at(share)
    val seen = remember(made, step) { made.seen(step) }
    val open = remember(made) { openSquares(made) }
    Canvas(
        Modifier.fillMaxWidth().height(TALL).semantics { contentDescription = "Map of floor ${floor + 1} of $floors. ${(share * PERCENT).toInt()}% of the way to the stairs" },
    ) {
        val left = open.minOf { it.x }
        val top = open.minOf { it.y }
        val wide = open.maxOf { it.x } - left + 1
        val high = open.maxOf { it.y } - top + 1
        val dot = max(1f, floor(minOf(size.width / (wide + 2), size.height / (high + 2))))
        val origin = Offset(floor((size.width - wide * dot) / 2) - left * dot, floor((size.height - high * dot) / 2) - top * dot)
        open.forEach { spot ->
            if (spot in seen) mapSquare(made.map, spot, origin, dot)
            else drawRect(Color.White, origin + Offset(spot.x * dot, spot.y * dot), Size(dot, dot), alpha = UNSEEN)
        }
        mapStairs(made.stairs, origin, dot)
        mapDot(made.path[step], Pixel.Yellow, origin, dot)
    }
}

private const val PERCENT = 100

private fun openSquares(floor: TripFloor): List<DiveSpot> =
    floor.map.indices.flatMap { y -> floor.map[y].indices.map { x -> DiveSpot(x, y) } }.filter { DeepDive.open(floor.map, it) }
