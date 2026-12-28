package app.pokeplan.world

import app.pokeplan.world.floor.FloorGenerator
import app.pokeplan.world.floor.FloorLayout
import app.pokeplan.world.floor.FloorStyle
import app.pokeplan.world.floor.FloorStyles
import app.pokeplan.world.floor.FloorTile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class FloorStylesTest {
    @Test
    fun theTableHoldsTheGamesOwnNumbers() {
        val tiny = assertNotNull(FloorStyles.of("rr-14"))
        assertEquals("Tiny Woods", tiny.dungeon)
        val plain = FloorStyle(layout = FloorLayout.SMALL, connectivity = 15, extraHallways = 5, structures = 0, water = false)
        assertEquals(listOf(5, 6, 6).map { plain.copy(roomDensity = it) }, tiny.floors)
        val fall = assertNotNull(FloorStyles.of("waterfall-cave")).floors
        assertEquals(8, fall.size)
        assertTrue(fall.all { it.water && it.lakes == 25 && it.layout == FloorLayout.LARGE })
    }

    @Test
    fun aPlaceWithNoDungeonOfItsOwnSaysItIsTheClosest() {
        val close = FloorStyles.places.filterValues { it.closest }
        assertEquals(37, close.size)
        assertTrue(close.keys.all { it.startsWith("ex-") || it.startsWith("rr-") })
        assertTrue(FloorStyles.places.values.all { it.dungeon.isNotBlank() && it.floors.isNotEmpty() })
    }

    @Test
    fun placesDifferAndAFloorIsTheSameEachTime() {
        assertTrue(FloorStyles.places.values.map { it.floors }.toSet().size > 120)
        val place = assertNotNull(FloorStyles.of("ex-030"))
        assertEquals(place.on(5), place.on(5))
        assertTrue((0L until 60L).map(place::on).toSet().size >= 6)
        assertEquals(place.floors.first(), place.deep(0, 5))
        assertEquals(place.floors, (0 until place.floors.size).map { place.deep(it, place.floors.size) })
        assertEquals(place.deep(4, 5), place.deep(9, 5))
        for (each in FloorStyles.places.values) assertEquals(listOf(each.floors.first(), each.floors.last()), listOf(each.deep(0, 5), each.deep(4, 5)))
        assertEquals(place.floors.first(), place.deep(0, 1))
    }

    @Test
    fun everyRealFloorCanBeMadeAtFullSizeAndOnAPhone() {
        for (style in FloorStyles.places.values.flatMap { it.floors }.toSet()) for ((cols, rows) in listOf(56 to 32, 45 to 28, 15 to 28)) {
            val f = FloorGenerator.generate(cols, rows, 3, style)
            val floor = (0 until rows).flatMap { y -> (0 until cols).map { it to y } }.filter { (x, y) -> f.at(x, y) == FloorTile.FLOOR }.toSet()
            assertTrue(floor.size >= 30, "$style ${cols}x$rows")
            val seen = hashSetOf(floor.first())
            val queue = ArrayDeque(seen)
            while (queue.isNotEmpty()) {
                val (x, y) = queue.removeFirst()
                for (next in listOf(x + 1 to y, x - 1 to y, x to y + 1, x to y - 1)) if (next in floor && seen.add(next)) queue.add(next)
            }
            assertEquals(floor.size, seen.size, "$style ${cols}x$rows")
        }
    }

    @Test
    fun aSmallFloorNeverFallsBackToOneBigHall() {
        for (name in listOf("ex-001", "ex-002")) for (style in assertNotNull(FloorStyles.of(name)).floors.toSet()) for (seed in 0L until 1500L) {
            val f = FloorGenerator.generate(56, 32, seed, style.copy(water = false))
            assertTrue(f.rooms.none { it.w >= 54 }, "$style seed $seed")
        }
    }
}
