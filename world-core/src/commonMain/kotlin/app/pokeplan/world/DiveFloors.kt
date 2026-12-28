package app.pokeplan.world

import app.pokeplan.world.floor.FloorGenerator
import app.pokeplan.world.floor.FloorRect
import app.pokeplan.world.floor.FloorStyle
import app.pokeplan.world.floor.FloorStyles
import app.pokeplan.world.floor.FloorTile
import app.pokeplan.world.floor.GeneratedFloor
import kotlin.random.Random

class DiveFloor(val map: List<String>, val stairs: DiveSpot, val shop: DiveRoom?, val house: DiveRoom?, val rooms: List<DiveRoom>)

object DiveFloors {
    const val COLS = 56
    const val ROWS = 32
    const val GROUND = '.'
    const val WALL = '#'
    const val WATER = '~'
    const val HALL_VIEW = 2
    private const val TRIES = 6
    private const val ALWAYS = 100

    fun make(seed: Long, floor: Int, door: DiveDoor = DiveDoor.PLAIN, before: Int = -1): DiveFloor {
        val place = DiveRun.places[DiveRun.place(seed, floor, before)]
        val style = FloorStyles.of(place.tiles)?.deep((floor - 1) % DiveRun.SECTION, DiveRun.SECTION) ?: FloorStyle()
        return build(style, seed * 131 + floor, door == DiveDoor.SHOP, door == DiveDoor.HOUSE || door == DiveDoor.VAULT)
    }

    fun build(style: FloorStyle, start: Long, shop: Boolean = false, den: Boolean = false): DiveFloor {
        val look = style.copy(shopChance = if (shop) ALWAYS else 0, houseChance = if (den) ALWAYS else 0)
        val made = (0 until TRIES).asSequence().map { FloorGenerator.generate(COLS, ROWS, start + it * 7919L, look) }
            .let { tries -> tries.firstOrNull { (!shop || it.shop != null) && (!den || it.monsterHouse != null) } ?: tries.first() }
        val kept = listOfNotNull(made.shop, made.monsterHouse)
        val open = made.rooms.flatMap { room -> (room.y until room.bottom).flatMap { y -> (room.x until room.right).map { DiveSpot(it, y) } } }
            .distinct().filter { made.at(it.x, it.y) == FloorTile.FLOOR }
        val stairs = open.filter { spot -> kept.none { it.has(spot.x, spot.y) } }.ifEmpty { open }.random(Random(start))
        return DiveFloor(rows(made), stairs, made.shop?.let(::room), made.monsterHouse?.let(::room), made.rooms.map(::room))
    }

    fun sight(rooms: List<DiveRoom>, here: DiveSpot, far: Int = HALL_VIEW): DiveRoom {
        val room = rooms.firstOrNull { here in it } ?: return DiveRoom(here.x - far, here.y - far, far * 2 + 1, far * 2 + 1)
        return DiveRoom(room.x - 1, room.y - 1, room.w + 2, room.h + 2)
    }

    private fun rows(made: GeneratedFloor): List<String> = (0 until made.rows).map { y ->
        (0 until made.cols).joinToString("") { x ->
            when (made.at(x, y)) {
                FloorTile.FLOOR -> GROUND
                FloorTile.WATER -> WATER
                FloorTile.WALL -> WALL
            }.toString()
        }
    }

    private fun room(rect: FloorRect) = DiveRoom(rect.x, rect.y, rect.w, rect.h)
}
