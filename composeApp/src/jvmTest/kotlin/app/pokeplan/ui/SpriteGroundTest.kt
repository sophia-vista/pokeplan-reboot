package app.pokeplan.ui

import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SpriteGroundTest {
    private val pmd = listOf("../assets/pmd", "assets/pmd").map(::File).first { it.isDirectory }
    private val grounds = Ground.rows(File(pmd, "ground.tsv").readText())

    private class Sheet(val frames: Int, val width: Int, val height: Int)

    private fun sheets(dir: String): Map<Int, Sheet> {
        val folder = dir.removePrefix("pmd").removePrefix("/")
        return File(pmd, if (folder.isEmpty()) "pmd.tsv" else "$folder/$folder.tsv").readLines().filter { it.isNotBlank() }.map { it.split('\t') }
            .associate { it[0].toInt() to Sheet(it[1].toInt(), it[2].toInt(), it[3].toInt()) }
    }

    @Test
    fun everySheetHasItsGroundAndNoOther() {
        assertEquals(sheets("pmd").keys, grounds.keys, "a ground for each form with a sheet: run tools/sprites/fetch_ground.py")
        for (dir in Ground.SHEETS) {
            val listed = sheets(dir)
            for ((id, row) in grounds) {
                val ground = Ground.of(row, dir)
                val sheet = listed[id]
                if (sheet == null) assertNull(ground, "$dir/$id has a ground but no sheet") else {
                    assertNotNull(ground, "$dir/$id has a sheet but no ground")
                    assertTrue(ground.points == 1 || ground.points == sheet.frames, "$dir/$id has ${ground.points} points for ${sheet.frames} frames")
                    assertTrue(ground.x in -sheet.width..2 * sheet.width && ground.up in -sheet.height..sheet.height, "$dir/$id stands at ${ground.x}, ${ground.up} on ${sheet.width} x ${sheet.height}")
                }
            }
        }
    }

    @Test
    fun theScriptWritesTheSheetsInTheOrderTheAppReads() {
        val script = File(pmd, "../../tools/sprites/fetch_ground.py").readText().substringAfter("SHEETS = {").substringBefore('}')
        val names = Regex("'([a-z-]*)': \\(").findAll(script).map { it.groupValues[1] }.toList()
        assertEquals(Ground.SHEETS, names.map { if (it.isEmpty()) "pmd" else "pmd/$it" })
    }

    @Test
    fun everyActionIsMeasured() {
        for (action in SpriteAction.entries) action.folder?.let { assertTrue("pmd/$it" in Ground.SHEETS, "${action.name} has no column in ground.tsv") }
    }

    @Test
    fun aStandingPokemonOrItsShadowRestsOnTheLine() {
        val idle = sheets("pmd")
        for ((id, row) in grounds) {
            val ground = Ground.of(row, "pmd")!!
            val sheet = idle.getValue(id)
            val foot = footing(ground, sheet.height, 0, 100, 200, 3)
            val picture = ImageIO.read(File(pmd, "$id.png"))
            val feet = (0 until sheet.height).last { y -> (0 until sheet.width).any { x -> picture.getRGB(x, y) ushr 24 != 0 } } + 1
            assertEquals(200, maxOf(foot.top + feet * 3, foot.shadowY + ground.shadow.half * 3), "$id rests on the line")
        }
    }

    @Test
    fun aPokemonKeepsItsSpotWhenItChangesPose() {
        fun body(id: Int, dir: String): Pair<Float, Int> {
            val folder = dir.removePrefix("pmd").removePrefix("/")
            val sheet = sheets(dir).getValue(id)
            val picture = ImageIO.read(File(pmd, if (folder.isEmpty()) "$id.png" else "$folder/$id.png"))
            val drawn = (0 until sheet.height).flatMap { y -> (0 until sheet.width).filter { x -> picture.getRGB(x, y) ushr 24 != 0 }.map { x -> x to y } }
            val foot = footing(Ground.of(grounds.getValue(id), dir)!!, sheet.height, 0, 100, 200, 1)
            return foot.left + (drawn.minOf { it.first } + drawn.maxOf { it.first } + 1) / 2f to foot.top + drawn.maxOf { it.second } + 1
        }
        for ((id, name) in listOf(19 to "Rattata", 98 to "Krabby", 921 to "Pawmi", 41 to "Zubat")) {
            val (standsAt, standsOn) = body(id, "pmd")
            val (walksAt, walksOn) = body(id, "pmd/walk-down")
            assertTrue(kotlin.math.abs(standsAt - walksAt) <= 4f && kotlin.math.abs(standsOn - walksOn) <= 3, "$name stands at $standsAt, $standsOn and walks at $walksAt, $walksOn")
        }
    }

    @Test
    fun aLungeCarriesTheShadowAndStopsAtTheEdgeOfATile() {
        val attack = Ground.of(grounds.getValue(1), "pmd/attack")!!
        val lowest = (0 until attack.points).maxBy { attack.down(it) }
        val down = attack.down(lowest)
        assertTrue(down > 10, "Bulbasaur lunges $down pixels towards the viewer")
        val still = footing(attack, 44, 0, 100, 200, 3)
        val free = footing(attack, 44, lowest, 100, 200, 3)
        assertEquals(still.top, free.top, "the sheet stays, the body moves inside it")
        assertEquals(still.shadowY + down * 3, free.shadowY)
        val held = footing(attack, 44, lowest, 100, 200, 3, reach = 12)
        assertEquals(still.shadowY + 12, held.shadowY, "in a tile it goes only as far as there is room")
        assertEquals(free.top - (down - 4) * 3, held.top)
    }

    @Test
    fun theWorstShadowsOfTheAuditMatchTheArtists() {
        fun shadow(id: Int) = Ground.of(grounds.getValue(id), "pmd")!!
        assertEquals(SpriteShadow.SMALL, shadow(41).shadow, "Zubat")
        assertTrue(shadow(41).raised > 0 && shadow(482).raised > 0, "Zubat and Azelf hover")
        assertEquals(SpriteShadow.LARGE, shadow(411).shadow, "Bastiodon")
        assertEquals(SpriteShadow.LARGE, shadow(483).shadow, "Dialga")
        assertTrue(shadow(483).up > 4, "Dialga's front feet are ahead of its shadow")
        assertTrue(shadow(959).x > sheets("pmd").getValue(959).width / 2 + 5, "Tinkaton stands beside its hammer")
    }

    @Test
    fun aTilePutsTheShadowInTheMiddleWhenThePictureFits() {
        val ground = Ground.of(grounds.getValue(959), "pmd")!!
        val width = sheets("pmd").getValue(959).width
        assertEquals(200, standingCentre(400, width, ground, 3), "room on both sides")
        for (box in listOf(width * 3, width * 3 + 10, width * 2)) {
            val left = standingCentre(box, width, ground, 3) - ground.x * 3
            assertTrue(left >= minOf(0, (box - width * 3) / 2) && left + width * 3 <= maxOf(box, (box + width * 3) / 2 + 1), "in $box pixels it is drawn from $left")
        }
    }

    @Test
    fun aHeadPointStaysOnTheHeadWhereverThePictureIsPlaced() {
        val heads = File(pmd, "heads.tsv").readLines().filter { it.isNotBlank() }.map { it.split('\t') }
        for ((view, dir) in listOf("pmd", "pmd/idle-side", "pmd/idle-up").withIndex()) {
            val listed = sheets(dir)
            for (cells in heads) {
                val head = HeadPoint(cells[1 + 2 * view].toIntOrNull() ?: continue, cells[2 + 2 * view].toInt())
                val id = cells[0].toInt()
                val sheet = listed.getValue(id)
                val ground = Ground.of(grounds.getValue(id), dir)!!
                val foot = footing(ground, sheet.height, 0, 100, 200, 2)
                val shown = head.aboveGround(sheet.width, ground)
                assertEquals(foot.left + sheet.width + head.dx2, 100 + shown.dx2, "$dir/$id sideways")
                assertEquals(foot.top + (sheet.height - head.up) * 2, 200 - shown.up * 2, "$dir/$id up")
            }
        }
    }

    @Test
    fun aPictureThatDipsLowerLaterIsLiftedIntoAWidget() {
        val idle = sheets("pmd")
        for ((id, row) in grounds) {
            val ground = Ground.of(row, "pmd")!!
            val height = idle.getValue(id).height
            val line = lineInside(180, 192, ground, 5)
            for (frame in 0 until ground.points) assertTrue(footing(ground, height, frame, 96, line, 5, reach = 0).top + height * 5 <= 192, "$id frame $frame")
        }
        assertEquals(157, lineInside(180, 192, Ground.of(grounds.getValue(631), "pmd")!!, 5), "Heatmor")
    }

    @Test
    fun visibleFeetSitOnTheSameLineEvenWhenTheirShadowAnchorsDiffer() {
        fun feet(id: Int, frame: Int = 0): Int {
            val sheet = sheets("idle-side").getValue(id)
            val picture = ImageIO.read(File(pmd, "idle-side/$id.png"))
            val pixels = IntArray(picture.width * sheet.height) { i -> picture.getRGB(i % picture.width, i / picture.width) }
            return feetRow(pixels, sheet.width, sheet.height, picture.width, frame * sheet.width)
        }
        val line = 200
        val scale = 6
        val tops = listOf(6, 939).associateWith { line - feet(it) * scale }
        for ((id, top) in tops) assertEquals(line, top + feet(id) * scale, "$id rests on the line")
        assertEquals(28, feet(6), "Charizard")
        assertEquals(29, feet(6, 3), "Charizard's last idle frame")
        assertEquals(31, feet(939), "Bellibolt")
        assertEquals(2, feetRow(intArrayOf(0, 0, 0xff000000.toInt(), 0, 0, 0), 2, 3))
    }

    @Test
    fun theDynamaxCourtLineMatchesTheNormalLine() {
        val height = 450f
        val normal = 450f * 0.85f - 432f
        assertEquals(normal, app.pokeplan.ui.world.courtTopPx(height, 432f, 6), "normal")
        val dynamax = app.pokeplan.ui.world.courtTopPx(height, 504f, 7)
        assertEquals(450f * 0.85f, dynamax + 448f, "Dynamax")
        assertEquals(450f * 0.85f, normal + 432f, "Normal")
    }

    @Test
    fun olderArtStandsOnTheLineAtHalfTheScenesPixels() {
        assertEquals(4, olderPixel(8, 462f, 57, 58), "Tranquill beside pixels of 8")
        assertEquals(1, olderPixel(1, 40f, 96, 96))
        assertTrue(olderPixel(8, 200f, 96, 96) * 96 <= 200, "it never outgrows its box")
        val foot = olderFooting(57, 58, 200, 400, 4, 8)
        assertEquals(400, foot.top + 58 * 4)
        assertEquals(400, foot.shadowY + olderShadow(57, 4, 8).half * 8)
    }
}
