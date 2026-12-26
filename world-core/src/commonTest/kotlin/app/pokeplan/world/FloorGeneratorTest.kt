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
}
