package app.pokeplan.world.floor

import kotlin.random.Random

class FloorPlace(val dungeon: String, val closest: Boolean, val floors: List<FloorStyle>) {
    fun on(seed: Long): FloorStyle = floors.random(Random(seed))

    fun deep(step: Int, steps: Int): FloorStyle = floors[(step.coerceIn(0, steps - 1) * floors.size / steps).coerceAtMost(floors.lastIndex)]
}

object FloorStyles {
    private val shapes = mapOf(
        'S' to FloorLayout.SMALL, 'M' to FloorLayout.MEDIUM, 'L' to FloorLayout.LARGE, 'R' to FloorLayout.OUTER_RING, 'X' to FloorLayout.CROSSROADS,
        'I' to FloorLayout.LINE, 'C' to FloorLayout.CROSS, 'B' to FloorLayout.BEETLE, 'O' to FloorLayout.OUTER_ROOMS,
    )
    private val floor = Regex("""([A-Z])(\d+)\.(\d+)\.(\d+)(d?)(?:p(\d+))?(?:w(\d+))?(?:\*(\d+))?""")

    val places: Map<String, FloorPlace> by lazy {
        val rows = FLOOR_TABLE.trim().lines()
        val own = rows.filter { '|' in it }.map { it.split('|') }.associate { (tiles, name, floors) ->
            tiles to FloorPlace(name.removePrefix("~"), name.startsWith("~"), floors.split(' ').flatMap(::read))
        }
        own + rows.filter { '|' !in it }.map { it.split('=') }.associate { (tiles, same) -> tiles to own.getValue(same) }
    }

    fun of(tiles: String): FloorPlace? = places[tiles]

    private fun read(text: String): List<FloorStyle> {
        val (shape, rooms, links, halls, ends, structures, lakes, times) = (floor.matchEntire(text) ?: error("Not a floor: $text")).destructured
        val style = FloorStyle(
            layout = shapes.getValue(shape.single()), roomDensity = rooms.toInt(), connectivity = links.toInt(), extraHallways = halls.toInt(),
            deadEnds = ends.isNotEmpty(), structures = structures.toIntOrNull() ?: 0, water = lakes.isNotEmpty(), lakes = lakes.toIntOrNull() ?: 0,
        )
        return List(times.toIntOrNull() ?: 1) { style }
    }
}
