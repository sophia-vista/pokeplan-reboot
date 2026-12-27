package app.pokeplan.world

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

class UndergroundTest {
    private val fresh = DigProgress()

    private fun cellsOf(b: DigBuried) = Underground.cells(b.find.rows, b.at)

    @Test
    fun everyWallFitsAndNothingOverlaps() {
        for (seed in 1L..200L) {
            val s = Underground.start(fresh, seed)
            val all = s.buried.flatMap(::cellsOf) + s.rocks.flatMap { Underground.cells(it.rock.rows, it.at) }
            assertEquals(all.size, all.toSet().size)
            assertTrue(all.all { it.x in 0 until Underground.WIDTH && it.y in 0 until Underground.HEIGHT })
            assertTrue(s.buried.size >= 2)
            assertEquals(s, Underground.start(fresh, seed))
        }
    }

    @Test
    fun thePickIsGentleAndTheHammerWide() {
        val s = Underground.start(fresh, 5)
        val clear = (1 until Underground.HEIGHT - 1).flatMap { y -> (1 until Underground.WIDTH - 1).map { DigSpot(it, y) } }
            .first { at -> s.rocks.none { at in Underground.cells(it.rock.rows, it.at) } }
        val pick = Underground.hit(s, fresh, clear)
        val hammer = Underground.hit(s.copy(tool = DigTool.HAMMER), fresh, clear)
        assertEquals(s.holds - 4, pick.holds)
        assertEquals(s.holds - 8, hammer.holds)
        fun left(d: DigState) = d.layers.sumOf { row -> row.sumOf { it.digitToInt() } }
        assertTrue(left(hammer) < left(pick) && left(pick) < left(s))
    }

    @Test
    fun aFallenWallKeepsEverythingFound() {
        var s = Underground.start(fresh, 9)
        cellsOf(s.buried.first()).forEach { s = Underground.hit(s.copy(holds = 200), fresh, it) }
        cellsOf(s.buried.first()).forEach { s = Underground.hit(s.copy(holds = 200), fresh, it) }
        assertTrue(s.buried.first().found)
        val open = DigSpot(0, 0)
        val fallen = Underground.hit(s.copy(holds = 1, status = DigStatus.DIGGING, buried = s.buried + DigBuried(DigFind.HEART_SCALE, DigSpot(9, 11)), layers = s.layers.map { "2".repeat(Underground.WIDTH) }), fresh, open)
        assertEquals(DigStatus.FALLEN, fallen.status)
        assertEquals(s.haul, fallen.haul)
        val (p, paid) = Underground.collect(fresh, fallen)
        assertEquals(s.haul.size, p.finds.values.sum())
        assertEquals(p, Underground.collect(p, paid).first)
        assertEquals(fallen, Underground.hit(fallen, fresh, open))
    }

    @Test
    fun helpersWorkOncePerWall() {
        val s = Underground.start(fresh, 3)
        val once = Underground.help(s, DigHelper.CRANIDOS, DigSpot(5, 5))
        assertEquals(s.holds, once.holds)
        assertEquals(once, Underground.help(once, DigHelper.CRANIDOS, DigSpot(5, 5)))
        assertEquals(s, Underground.help(s, DigHelper.GIBLE))
        val shown = Underground.help(s.copy(crew = listOf(DigHelper.BRONZOR, DigHelper.GIBLE)), DigHelper.BRONZOR)
        assertEquals(1, shown.buried.count { it.shown })
        assertTrue(Underground.help(shown, DigHelper.GIBLE).haul.isNotEmpty())
    }

    @Test
    fun upgradesCostSpheresAndStopAtTheirLimit() {
        assertEquals(fresh, Underground.buy(fresh, DigUpgrade.WALL))
        var p = DigProgress(spheres = 100_000)
        repeat(20) { DigUpgrade.entries.forEach { u -> p = Underground.buy(p, u) } }
        DigUpgrade.entries.forEach { assertEquals(it.max, p.level(it)) }
        assertTrue(DigTool.entries.all { Underground.wear(p, it) > 0 })
        assertFalse(DigHelper.GIBLE in Underground.joined(fresh))
    }

    @Test
    fun savesReadBack() {
        val s = Underground.start(fresh, 77)
        assertEquals(s, Json.decodeFromString(DigState.serializer(), Json.encodeToString(DigState.serializer(), s)))
        assertEquals(fresh, Json.decodeFromString(DigProgress.serializer(), "{}"))
    }

    private fun enter(cave: DigCave, seed: Long, progress: DigProgress = fresh): DigState {
        val cleared = Underground.start(progress, seed).copy(status = DigStatus.CLEARED, tunnels = listOf(DigTunnel(DigSort.SPHERE, false, cave)))
        return Underground.next(cleared, progress, 0)
    }

    private fun DigState.left() = layers.sumOf { row -> row.sumOf { it.digitToInt() } }

    @Test
    fun cavesOpenByDepthAndTwoTunnelsDiffer() {
        assertEquals(listOf(DigCave.EARTH), Underground.cavesFor(2))
        assertEquals(listOf(DigCave.EARTH, DigCave.CRYSTAL, DigCave.FOSSIL_BED), Underground.cavesFor(4))
        assertEquals(DigCave.entries.toList(), Underground.cavesFor(8))
    }

    @Test
    fun eachCaveHasItsRule() {
        val radar = DigProgress(upgrades = mapOf(DigUpgrade.RADAR to 2))
        val earth = enter(DigCave.EARTH, 4)
        val corner = DigSpot(0, 0)
        val crystal = enter(DigCave.CRYSTAL, 4).copy(layers = earth.layers, rocks = emptyList())
        val mirrored = Underground.hit(crystal, fresh, corner)
        val plain = Underground.hit(crystal.copy(cave = DigCave.EARTH), fresh, corner)
        assertEquals(plain.left() - 1, mirrored.left())
        assertEquals(plain.holds - 1, mirrored.holds)
        assertEquals(earth.holds - 6, Underground.hit(earth.copy(cave = DigCave.LAVA), fresh, corner).holds)
        for (seed in 1L..50L) {
            assertTrue(enter(DigCave.ICE, seed, radar).buried.none { it.shown })
            assertTrue(enter(DigCave.FOSSIL_BED, seed).buried.any { it.find.sort == DigSort.FOSSIL })
            assertTrue(enter(DigCave.RUINS, seed).buried.any { it.find.sort == DigSort.PLATE || it.find == DigFind.ODD_KEYSTONE })
        }
        val ice = enter(DigCave.ICE, 4).copy(crew = listOf(DigHelper.BRONZOR, DigHelper.GIBLE))
        assertEquals(ice, Underground.help(ice, DigHelper.BRONZOR))
        assertTrue(Underground.help(ice, DigHelper.GIBLE).haul.isNotEmpty())
    }

    @Test
    fun coldAndHotCavesPayMoreSpheresOnce() {
        val start = enter(DigCave.LAVA, 4).copy(crew = listOf(DigHelper.GIBLE))
        val sphere = DigBuried(DigFind.LARGE_PRISM, DigSpot(0, 0), shown = true)
        val (dug, paid) = Underground.collect(fresh, Underground.help(start.copy(buried = listOf(sphere) + start.buried), DigHelper.GIBLE))
        assertEquals(DigFind.LARGE_PRISM.worth * 2, dug.spheres)
        assertEquals(dug, Underground.collect(dug, paid).first)
    }

    @Test
    fun anOlderWallReadsBackAsEarth() {
        val old = Json.encodeToString(DigState.serializer(), Underground.start(fresh, 1))
        assertFalse("cave" in old)
        assertEquals(DigCave.EARTH, Json.decodeFromString(DigState.serializer(), old).cave)
        assertEquals(null, Json.decodeFromString(DigProgress.serializer(), "{}").bagged)
    }

    private fun play(progress: DigProgress, seed: Long): Pair<DigState, Int> {
        val random = Random(seed)
        var s = Underground.start(progress, seed)
        var taps = 0
        while (s.wall < 60) {
            while (s.status == DigStatus.DIGGING) {
                if (DigHelper.BRONZOR in s.crew && DigHelper.BRONZOR !in s.used) { val h = Underground.help(s, DigHelper.BRONZOR); if (h != s) { s = h; continue } }
                if (DigHelper.GIBLE in s.crew && DigHelper.GIBLE !in s.used) { val h = Underground.help(s, DigHelper.GIBLE); if (h != s) { s = h; continue } }
                if (DigHelper.SHIELDON in s.crew && DigHelper.SHIELDON !in s.used && s.holds <= s.holdsMax - Underground.BRACE) { s = Underground.help(s, DigHelper.SHIELDON); continue }
                val known = s.buried.filter { b -> !b.found && (b.shown || cellsOf(b).any { Underground.layer(s, it) == 0 }) }
                val left = known.flatMap(::cellsOf).filter { Underground.layer(s, it) > 0 }
                if (left.isNotEmpty()) {
                    if (DigHelper.CRANIDOS in s.crew && DigHelper.CRANIDOS !in s.used) { s = Underground.help(s, DigHelper.CRANIDOS, left.first()); continue }
                    s = Underground.hit(s.copy(tool = DigTool.PICK), progress, left.maxBy { at -> left.count { kotlin.math.abs(it.x - at.x) + kotlin.math.abs(it.y - at.y) <= 1 } })
                } else {
                    val spots = (1 until Underground.HEIGHT - 1).flatMap { y -> (1 until Underground.WIDTH - 1).map { DigSpot(it, y) } }
                        .filterNot { at -> Underground.layer(s, at) == 0 && s.rocks.any { at in Underground.cells(it.rock.rows, it.at) } }
                    fun open(at: DigSpot) = (-1..1).sumOf { dy -> (-1..1).count { dx -> val l = Underground.layer(s, DigSpot(at.x + dx, at.y + dy)); l in 1..2 } * 2 + (-1..1).count { dx -> Underground.layer(s, DigSpot(at.x + dx, at.y + dy)) > 2 } }
                    s = Underground.hit(s.copy(tool = DigTool.HAMMER), progress, spots.shuffled(random).maxBy(::open))
                }
                taps++
            }
            if (s.status == DigStatus.FALLEN) break
            s = Underground.next(s, progress, 0)
        }
        return s to taps
    }

    @Test
    fun aRunLastsLongEnoughAndUpgradesTakeItDeeper() {
        fun report(name: String, p: DigProgress): Double {
            val runs = (1L..150L).map { play(p, it) }
            val walls = runs.map { it.first.wall }.sorted()
            println("DIG $name firstWall ${runs.count { it.first.wall == 1 }} mean ${walls.average()} median ${walls[75]} low ${walls[15]} high ${walls[135]} taps ${runs.map { it.second }.average()} spheres ${runs.map { r -> r.first.haul.sumOf { it.worth } }.average()} finds ${runs.map { it.first.haul.size }.average()}")
            return walls.average()
        }
        DigCave.entries.forEach { cave ->
            val left = (1L..100L).map { seed ->
                var s = enter(cave, seed)
                var taps = 0
                while (s.status == DigStatus.DIGGING && taps < 400) {
                    val at = s.buried.filter { !it.found }.flatMap(::cellsOf).first { Underground.layer(s, it) > 0 }
                    s = Underground.hit(s, fresh, at); taps++
                }
                s.holds * 100 / s.holdsMax
            }
            println("DIG cave $cave wall strength left ${left.average()}")
        }
        val first = report("fresh", fresh)
        val mid = report("mid", DigProgress(upgrades = mapOf(DigUpgrade.WALL to 3, DigUpgrade.HAMMER to 1, DigUpgrade.RADAR to 1)))
        val full = report("full", DigProgress(upgrades = DigUpgrade.entries.associateWith { it.max }, crew = listOf(DigHelper.BRONZOR, DigHelper.GIBLE)))
        assertTrue(first in 4.0..8.0, "fresh $first")
        assertTrue(mid > first && full > mid)
        assertTrue(full < 30, "full $full")
    }
}
