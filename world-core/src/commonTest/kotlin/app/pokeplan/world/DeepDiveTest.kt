package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DeepDiveTest {
    private val hall = List(14) { y -> if (y == 0 || y == 13) "#".repeat(20) else "#" + ".".repeat(18) + "#" }
    private val stairs = DiveSpot(17, 11)

    private fun play(seed: Long): DiveState {
        var s = DeepDive.start(hall, stairs, seed, 393)
        var guard = 0
        while (s.status == DiveStatus.PLAYING && guard++ < 600) {
            if (s.atStairs) { s = DeepDive.descend(s, hall, stairs); continue }
            val apple = s.bag.indexOf(DiveKind.APPLE)
            if (apple >= 0 && s.hero.hp <= s.hero.maxHp - DeepDive.APPLE_HEAL) { s = DeepDive.use(s, apple); continue }
            val far = DeepDive.distances(hall, s.stairs)
            val here = s.hero.spot
            val foe = s.foes.firstOrNull { DeepDive.canStep(hall, here, it.spot) }
            val next = foe?.spot ?: far.keys.filter { DeepDive.canStep(hall, here, it) && it != here }.minBy { far.getValue(it) }
            s = DeepDive.step(s, next)
        }
        return s
    }

    @Test
    fun aPlainRunUsuallyClearsButCanBeLost() {
        val ends = (1L..100L).map { play(it) }
        assertTrue(ends.none { it.status == DiveStatus.PLAYING })
        val cleared = ends.count { it.status == DiveStatus.CLEARED }
        println("Deep Dive cleared $cleared of 100, mean health ${ends.sumOf { it.hero.hp } / 100}")
        assertTrue(cleared >= 70, "$cleared")
    }

    @Test
    fun wallsAndCornersBlockAndCostNoTurn() {
        val s = DeepDive.start(hall, stairs, 1, 393)
        assertEquals(s, DeepDive.step(s, DiveSpot(s.hero.spot.x + 3, s.hero.spot.y)))
        val corner = listOf("...", ".#.", "...")
        assertTrue(!DeepDive.canStep(corner, DiveSpot(0, 1), DiveSpot(1, 0)))
    }

    @Test
    fun aFoeBesideTheLeaderIsHitNotWalkedThrough() {
        val s = DeepDive.start(hall, stairs, 1, 393)
        val beside = DiveSpot(s.hero.spot.x, if (s.hero.spot.y > 1) s.hero.spot.y - 1 else s.hero.spot.y + 1)
        val set = s.copy(foes = listOf(DiveUnit(98, beside, 50, 50, 1)), partner = s.partner.copy(hp = 0))
        val after = DeepDive.step(set, beside)
        assertEquals(set.hero.spot, after.hero.spot)
        assertTrue(after.foes.single().hp < 50)
        assertTrue(after.hero.hp < set.hero.hp)
        assertEquals(1, after.turn)
    }

    @Test
    fun leavingKeepsTheTreasureAndFaintingKeepsHalf() {
        val s = DeepDive.start(hall, stairs, 1, 393, banked = 100).copy(treasure = 41)
        val left = DeepDive.leave(s.copy(atStairs = true))
        assertEquals(DiveStatus.LEFT, left.status)
        assertEquals(141, left.banked)
        assertEquals(left, DeepDive.leave(left))
        val beside = DiveSpot(s.hero.spot.x, if (s.hero.spot.y > 1) s.hero.spot.y - 1 else s.hero.spot.y + 1)
        val doomed = s.copy(hero = s.hero.copy(hp = 1), foes = listOf(DiveUnit(98, beside, 50, 50, 1)), partner = s.partner.copy(hp = 0))
        val fainted = DeepDive.wait(doomed)
        assertEquals(DiveStatus.FAINTED, fainted.status)
        assertEquals(120, fainted.banked)
    }

    @Test
    fun itemsArePickedUpAndUsedAndTrapsSpring() {
        val s = DeepDive.start(hall, stairs, 1, 393).copy(foes = emptyList(), items = emptyList(), traps = emptyList(), stairs = DiveSpot(18, 12))
        val to = DiveSpot(s.hero.spot.x, if (s.hero.spot.y > 1) s.hero.spot.y - 1 else s.hero.spot.y + 1)
        val got = DeepDive.step(s.copy(items = listOf(DiveItem(DiveKind.APPLE, to))), to)
        assertEquals(listOf(DiveKind.APPLE), got.bag)
        val ate = DeepDive.use(got.copy(hero = got.hero.copy(hp = 5)), 0)
        assertTrue(ate.hero.hp in 25..26)
        assertTrue(ate.bag.isEmpty())
        val full = DeepDive.step(s.copy(bag = List(DeepDive.BAG_SIZE) { DiveKind.APPLE }, items = listOf(DiveItem(DiveKind.PEBBLE, to))), to)
        assertEquals(1, full.items.size)
        val hurt = DeepDive.step(s.copy(traps = listOf(DiveTrap(DiveSnare.POISON, to))), to)
        assertEquals(DeepDive.HERO_HP - DeepDive.POISON_DAMAGE, hurt.hero.hp)
        assertTrue(hurt.traps.single().seen)
        val none = DeepDive.use(s.copy(bag = listOf(DiveKind.PEBBLE)), 0)
        assertEquals(listOf(DiveKind.PEBBLE), none.bag)
    }

    @Test
    fun eachFloorStartsWellAwayFromFoes() {
        (1L..50L).forEach { seed ->
            val s = DeepDive.start(hall, stairs, seed, 390)
            val far = DeepDive.distances(hall, s.hero.spot)
            assertTrue(s.foes.all { far.getValue(it.spot) >= DeepDive.SAFE_DISTANCE })
            assertTrue(s.hero.spot != s.stairs && s.partner.spot != s.hero.spot)
        }
    }
}
