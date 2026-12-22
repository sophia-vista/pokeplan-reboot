package app.pokeplan.ui.launcher

import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TownMapFloorTest {
    private val assets = listOf("../assets", "assets").map(::File).first { it.isDirectory }

    private fun mask(scene: String): MapMask {
        val name = scene.removePrefix("map:")
        val file = if (name.startsWith("sky-")) File(assets, "sky-maps/collision/${name.removePrefix("sky-").uppercase()}.txt")
        else File(assets, "rescue-maps/collision/${name.replace('-', '_').uppercase()}.txt")
        assertTrue(file.isFile, "$scene needs its walkable data at $file")
        return assertNotNull(MapMask.parse(file.readText()), "$file does not parse")
    }

    @Test
    fun everyTownMapHasItsMaskMatchingItsPicture() {
        for ((scene, _) in TownMaps.all) {
            val m = mask(scene)
            val name = scene.removePrefix("map:")
            val picture = if (name.startsWith("sky-")) File(assets, "sky-maps/${name.removePrefix("sky-").uppercase()}.png")
            else File(assets, "rescue-maps/${name.replace('-', '_').uppercase()}.png")
            val image = ImageIO.read(picture)
            assertEquals(image.width to image.height, m.pixelsWide to m.pixelsHigh, "$scene: the mask is one value per 8 px tile of its picture")
            assertEquals(0, m.tilesWide % MapMask.CHUNK)
            assertEquals(0, m.tilesHigh % MapMask.CHUNK)
        }
    }

    @Test
    fun aSquareIsFreeOnlyWhenAllNineTilesAre() {
        val rows = listOf("......", "..#...", "......", "......", "......", "......")
        val m = MapMask.parse("# 6 6\n" + rows.joinToString("\n"))!!
        assertTrue(!m.chunkFree(0, 0), "a blocked tile in the square blocks it")
        assertTrue(m.chunkFree(1, 0))
        assertTrue(m.chunkFree(0, 1))
        assertTrue(!m.isBlocked(0, 0) && m.isBlocked(2, 1) && m.isBlocked(-1, 0) && m.isBlocked(0, 6))
    }

    @Test
    fun badFilesAreRefused() {
        assertEquals(null, MapMask.parse(""))
        assertEquals(null, MapMask.parse("# 3 3\n...\n...\n"))
        assertEquals(null, MapMask.parse("# 3 3\n...\n..\n..."))
    }

    @Test
    fun theWorldCoversTheScreenAtAWholeNumberScale() {
        val m = mask("map:pokemon-square")
        val v = MapView.of(m, widthPx = 3 * 1080f, heightPx = 2400f, minimum = 3)
        assertTrue(v.scale * m.pixelsWide >= 3 * 1080 && v.scale * m.pixelsHigh >= 2400)
        assertEquals(m.chunksHigh - v.rows, v.offsetY, "extra height is cropped from the top")
        assertTrue(v.offsetX >= 0 && v.offsetX + v.cols <= m.chunksWide)
        val small = MapView.of(m, widthPx = 1080f, heightPx = 2400f, minimum = 3)
        assertEquals(m.chunksHigh - small.rows, small.offsetY)
        assertEquals((m.chunksWide - small.cols) / 2, small.offsetX, "one page shows the middle of the map")
    }

    @Test
    fun theFloorWalksOnlyOnFreeGroundAndTheEntranceIsReachable() {
        for ((scene, _) in TownMaps.all) {
            val m = mask(scene)
            val view = MapView.of(m, widthPx = 3 * 1080f, heightPx = 2400f, minimum = 3)
            val floor = TownMapFloor.build(m, view)
            assertEquals(view.cols, floor.cols)
            assertEquals(view.rows, floor.rows)
            assertTrue(floor.traps.isEmpty() && floor.finds.isEmpty(), "$scene: no traps, no pick-ups")
            assertTrue(floor.canStand(floor.stairs, Mover.WALKER), "$scene: the entrance is on free ground")
            val region = floor.region(Mover.WALKER)
            assertTrue(region.size > 40, "$scene: the biggest stretch of free ground is big enough to roam (${region.size} squares)")
            assertTrue(floor.restingCells(Mover.WALKER).isNotEmpty())
            for (c in region) {
                val x = view.offsetX + c.x
                val y = view.offsetY + c.y
                assertTrue(m.chunkFree(x, y), "$scene: ${c} is reachable but blocked in the game's data")
            }
            // a path round the floor never leaves the free squares
            val far = region.maxBy { kotlin.math.abs(it.x - floor.stairs.x) + kotlin.math.abs(it.y - floor.stairs.y) }
            val way = assertNotNull(floor.path(floor.stairs, far, Mover.WALKER), "$scene: a path to the farthest square")
            assertTrue(way.all { floor.canStand(it, Mover.WALKER) })
        }
    }

    @Test
    fun aTownHidesTheSameThreeFindsOnReachableGroundAwayFromTheBands() {
        for ((scene, _) in TownMaps.all) {
            val m = mask(scene)
            val view = MapView.of(m, widthPx = 3 * 1080f, heightPx = 2400f, minimum = 3)
            val home = view.cols / 3 until view.cols * 2 / 3
            val soft: (Cell) -> Boolean = { it.y < 3 }
            val floor = TownMapFloor.build(m, view, soft, finds = 3, seed = 7L, home = home)
            assertEquals(3, floor.finds.toSet().size, scene)
            val region = floor.region(Mover.WALKER)
            assertTrue(floor.finds.all { it in region && !soft(it) && it != floor.stairs }, "$scene: ${floor.finds}")
            assertEquals(floor.finds, TownMapFloor.build(m, view, soft, finds = 3, seed = 7L, home = home).finds)
        }
    }

    @Test
    fun aTownHidesTheSameThreeFindsOnReachableGroundAwayFromTheBands() {
        for ((scene, _) in TownMaps.all) {
            val m = mask(scene)
            val view = MapView.of(m, widthPx = 3 * 1080f, heightPx = 2400f, minimum = 3)
            val home = view.cols / 3 until view.cols * 2 / 3
            val soft: (Cell) -> Boolean = { it.y < 3 }
            val floor = TownMapFloor.build(m, view, soft, finds = 3, seed = 7L, home = home)
            assertEquals(3, floor.finds.toSet().size, scene)
            val region = floor.region(Mover.WALKER)
            assertTrue(floor.finds.all { it in region && !soft(it) && it != floor.stairs }, "$scene: ${floor.finds}")
            assertEquals(floor.finds, TownMapFloor.build(m, view, soft, finds = 3, seed = 7L, home = home).finds)
        }
    }

    @Test
    fun theEntranceIsInTheBiggestStretchNearTheTopMiddle() {
        val cells = Array(5 * 4) { TownCell.WALL }
        fun free(x: Int, y: Int) { cells[y * 5 + x] = TownCell.GROUND }
        free(0, 0) // a pocket on its own, higher than anything else
        for (x in 1..4) free(x, 2)
        free(2, 1)
        val entrance = TownMapFloor.entrance(TownMap(5, 4, cells))
        assertEquals(Cell(2, 1), entrance)
    }
}
