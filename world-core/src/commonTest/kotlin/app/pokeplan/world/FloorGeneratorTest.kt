package app.pokeplan.world

import app.pokeplan.world.floor.FloorGenerator
import app.pokeplan.world.floor.FloorLayout
import app.pokeplan.world.floor.FloorStyle
import app.pokeplan.world.floor.FloorTile
import app.pokeplan.world.floor.GeneratedFloor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class FloorGeneratorTest {
    private fun cells(f: GeneratedFloor, tile: FloorTile) = (0 until f.rows).flatMap { y -> (0 until f.cols).map { it to y } }.filter { f.at(it.first, it.second) == tile }

    private fun reached(f: GeneratedFloor): Int {
        val start = cells(f, FloorTile.FLOOR).first()
        val seen = hashSetOf(start)
        val queue = ArrayDeque(listOf(start))
        while (queue.isNotEmpty()) {
            val (x, y) = queue.removeFirst()
            for (next in listOf(x + 1 to y, x - 1 to y, x to y + 1, x to y - 1)) {
                if (f.at(next.first, next.second) == FloorTile.FLOOR && seen.add(next)) queue.add(next)
            }
        }
        return seen.size
    }

    @Test
    fun everyLayoutAtEverySizeIsOnePieceWithWallAllRound() {
        val sizes = listOf(56 to 32, 45 to 28, 40 to 28, 30 to 20, 12 to 10)
        for ((cols, rows) in sizes) for (layout in FloorLayout.entries) for (seed in 0L until 40L) {
            val f = FloorGenerator.generate(cols, rows, seed, FloorStyle(layout = layout))
            val where = "$layout ${cols}x$rows seed $seed"
            assertTrue(cells(f, FloorTile.FLOOR).isNotEmpty(), where)
            assertEquals(cells(f, FloorTile.FLOOR).size, reached(f), where)
            for (x in 0 until cols) { assertEquals(FloorTile.WALL, f.at(x, 0), where); assertEquals(FloorTile.WALL, f.at(x, rows - 1), where) }
            for (y in 0 until rows) { assertEquals(FloorTile.WALL, f.at(0, y), where); assertEquals(FloorTile.WALL, f.at(cols - 1, y), where) }
        }
    }

    @Test
    fun theFullSizeFloorNearlyAlwaysMakesTheLayoutAskedFor() {
        for (layout in FloorLayout.entries) {
            val made = (0L until 100L).count { FloorGenerator.generate(56, 32, it, FloorStyle(layout = layout)).layout != null }
            assertTrue(made >= 80, "$layout only made $made of 100")
        }
    }

    @Test
    fun theSameSeedGivesTheSameFloor() {
        val a = FloorGenerator.generate(56, 32, 9)
        val b = FloorGenerator.generate(56, 32, 9)
        assertEquals(cells(a, FloorTile.FLOOR), cells(b, FloorTile.FLOOR))
        assertEquals(cells(a, FloorTile.WATER), cells(b, FloorTile.WATER))
        assertEquals(a.rooms, b.rooms)
    }

    @Test
    fun shopsAndMonsterHousesAppearWhenAskedAndNeverTogether() {
        for (seed in 0L until 100L) {
            val shop = FloorGenerator.generate(56, 32, seed, FloorStyle(layout = FloorLayout.LARGE, shopChance = 100, houseChance = 100))
            assertTrue(shop.shop == null || shop.monsterHouse == null, "seed $seed")
        }
        assertNotNull((0L until 20L).firstNotNullOfOrNull { FloorGenerator.generate(56, 32, it, FloorStyle(shopChance = 100)).shop })
        assertNotNull((0L until 20L).firstNotNullOfOrNull { FloorGenerator.generate(56, 32, it, FloorStyle(houseChance = 100)).monsterHouse })
    }

    @Test
    fun aBandKeepsItsWalkingRowsClear() {
        for (seed in 0L until 50L) {
            val f = FloorGenerator.band(40, 9, seed, 1, 4)
            for (x in 0 until 40) {
                assertEquals(FloorTile.WALL, f.at(x, 0))
                for (y in 1..4) assertEquals(FloorTile.FLOOR, f.at(x, y), "seed $seed at $x,$y")
            }
        }
    }

    @Test
    fun anArenaIsOnePieceWithNoWallInAnOpeningAndNoneStandingAlone() {
        for ((cols, rows) in listOf(11 to 6, 11 to 7, 11 to 5, 13 to 6, 23 to 6)) for (seed in 0L until 1000L) {
            val f = FloorGenerator.arena(cols, rows, seed)
            val where = "${cols}x$rows seed $seed"
            fun open(x: Int, y: Int) = f.at(x, y) == FloorTile.FLOOR
            assertEquals(cells(f, FloorTile.FLOOR).size, reached(f), where)
            val edge = cells(f, FloorTile.FLOOR).filter { (x, y) -> x == 0 || y == 0 || x == cols - 1 || y == rows - 1 }
            assertEquals(2, edge.size, where)
            for ((x, y) in edge) assertTrue(open(x.coerceIn(1, cols - 2), y.coerceIn(1, rows - 2)), "$where opening at $x,$y")
            for ((x, y) in cells(f, FloorTile.WALL)) {
                val beside = listOf(x + 1 to y, x - 1 to y, x to y + 1, x to y - 1).count { (cx, cy) -> !open(cx, cy) }
                assertTrue(beside >= 2, "$where lone wall at $x,$y")
            }
        }
    }

    @Test
    fun aHallIsOpenWithWallsOnlyInItsCorners() {
        for (seed in 0L until 200L) {
            val f = FloorGenerator.hall(11, 5, seed)
            assertEquals(cells(f, FloorTile.FLOOR).size, reached(f), "seed $seed")
            for ((x, y) in cells(f, FloorTile.WALL)) assertTrue(x !in 3..7 && y !in 2..3, "seed $seed wall at $x,$y")
            for (x in listOf(0, 10)) for (y in listOf(0, 4)) assertEquals(FloorTile.WALL, f.at(x, y), "seed $seed corner $x,$y")
        }
    }

    @Test
    fun waterAndLakesComeOnlyWhereTheFloorHasThem() {
        val dry = FloorStyle(layout = FloorLayout.LARGE, water = false, lakes = 40, structures = 0)
        fun wet(style: FloorStyle, cols: Int = 56, rows: Int = 32) = (0L until 40L).sumOf { cells(FloorGenerator.generate(cols, rows, it, style), FloorTile.WATER).size }
        assertEquals(0, wet(dry))
        val rivers = wet(dry.copy(water = true, lakes = 0))
        assertTrue(rivers > 0)
        assertTrue(wet(dry.copy(water = true)) > rivers * 2)
        assertTrue(wet(dry.copy(water = true), 14, 28) < 40 * 14 * 28 / 3)
    }

    @Test
    fun aSmallFloorAsksForItsRoomsAcrossTheWholeGrid() {
        val style = FloorStyle(layout = FloorLayout.SMALL, roomDensity = 4, structures = 0)
        val rooms = (0L until 200L).map { FloorGenerator.generate(56, 32, it, style).rooms.size }
        assertTrue(rooms.any { it <= 2 } && rooms.any { it >= 4 }, "${rooms.groupingBy { it }.eachCount()}")
    }
}
