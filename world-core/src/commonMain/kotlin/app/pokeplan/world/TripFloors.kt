package app.pokeplan.world

import app.pokeplan.world.floor.FloorStyle
import app.pokeplan.world.floor.FloorStyles
import kotlin.random.Random

class TripFloor(val map: List<String>, val rooms: List<DiveRoom>, val stairs: DiveSpot, val path: List<DiveSpot>) {
    fun at(share: Float): Int = (share.coerceIn(0f, 1f) * path.lastIndex).toInt()

    fun seen(step: Int): Set<DiveSpot> = path.take(step + 1).flatMapTo(HashSet()) { spot ->
        val area = DiveFloors.sight(rooms, spot)
        (area.y until area.y + area.h).flatMap { y -> (area.x until area.x + area.w).map { x -> DiveSpot(x, y) } }.filter { it.y in map.indices && it.x in map.first().indices }
    }
}

object TripFloors {
    fun make(tiles: String, trip: Long, floor: Int, floors: Int): TripFloor {
        val start = trip * 131 + floor
        val made = DiveFloors.build(FloorStyles.of(tiles)?.deep(floor, floors) ?: FloorStyle(), start)
        val far = DeepDive.distances(made.map, made.stairs)
        val cells = far.keys.sortedWith(compareBy({ far.getValue(it) }, { it.y }, { it.x }))
        val path = mutableListOf(cells.drop(cells.size * 3 / 4).random(Random(start)))
        while (path.last() != made.stairs) path += DeepDive.around(made.map, path.last()).minBy { far.getValue(it) * 10 + if (it.x == path.last().x || it.y == path.last().y) 0 else 1 }
        return TripFloor(made.map, made.rooms, made.stairs, path)
    }
}
