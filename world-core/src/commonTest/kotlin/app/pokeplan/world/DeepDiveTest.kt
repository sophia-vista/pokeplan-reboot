package app.pokeplan.world

import app.pokeplan.world.floor.FloorGenerator
import app.pokeplan.world.floor.FloorStyle
import app.pokeplan.world.floor.FloorTile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DeepDiveTest {
    @Test
    fun aLevelRaisesHealth() {
        val s = DeepDive.start(hall, stairs, 1, 393).copy(traps = emptyList(), exp = 15)
        val to = DiveSpot(s.hero.spot.x, if (s.hero.spot.y > 1) s.hero.spot.y - 1 else s.hero.spot.y + 1)
        val after = DeepDive.step(s.copy(foes = listOf(DiveUnit(98, to, 1, 1, 1))), to)
        assertEquals(2, DeepDive.level(after))
        assertTrue(after.hero.maxHp > s.hero.maxHp)
    }

    @Test
    fun aRunNeverStartsWhereTheLastOneDid() {
        for (seed in 1L..200L) for (last in DiveRun.places.indices) assertTrue(DiveRun.place(seed, 1, last) != last)
    }

    private val hall = List(14) { y -> if (y == 0 || y == 13) "#".repeat(20) else "#" + ".".repeat(18) + "#" }
    private val stairs = DiveSpot(17, 11)

    private fun play(seed: Long, progress: DiveProgress = DiveProgress()): DiveState {
        var s = DeepDive.start(hall, stairs, seed, 393, progress)
        var guard = 0
        while (s.status == DiveStatus.PLAYING && guard++ < 8000) {
            s = when {
                s.asks.isNotEmpty() -> DiveEvents.choose(s, 0)
                DivePerks.waiting(s) -> DivePerks.pick(s, DivePerks.choices(s).first())
                !s.atStairs -> DivePilot.turn(s)
                DiveRun.won(s) -> DeepDive.leave(s)
                else -> DiveRoute.ways(s).first().let { DeepDive.descend(s, hall, stairs, door = it.door, lane = it.lane) }
            }
        }
        return s
    }

    private fun wins(progress: DiveProgress = DiveProgress()): Int {
        val ends = (1L..100L).map { play(it, progress) }
        assertTrue(ends.none { it.status == DiveStatus.PLAYING })
        println("Expedition deepest floors ${ends.groupingBy { it.floor }.eachCount().toSortedMap()}")
        return ends.count { it.status == DiveStatus.CLEARED }.also { println("Expedition won $it of 100 (iq ${progress.iq})") }
    }

    private val carpet = DiveRoom(4, 3, 6, 5)

    private fun shopping(poke: Int): DiveState {
        val s = DeepDive.start(hall, stairs, 5, 393, shop = carpet)
        val open = listOf(-1, 1).map { DiveSpot(s.keeper!!.x + it, s.keeper.y) }.first { it.x in 1..18 }
        return DivePilot.turn(s.copy(foes = emptyList(), traps = emptyList(), poke = poke, hero = s.hero.copy(spot = open)))
    }

    private fun pick(state: DiveState, title: String) = DiveEvents.choose(state, DiveEvents.options(state).indexOfFirst { it.title.startsWith(title) })

    @Test
    fun aShopSellsWhatThePurseCanPayAndAsksAgain() {
        val s = shopping(500)
        assertEquals(DiveAskKind.SHOP, DiveEvents.waiting(s)?.kind)
        val bought = pick(s, "Apple")
        assertEquals(500 - DeepDive.APPLE_PRICE, bought.poke)
        assertEquals(listOf(DiveKind.APPLE), bought.bag)
        assertEquals(DiveAskKind.SHOP, DiveEvents.waiting(bought)?.kind)
        assertEquals(null, DiveEvents.waiting(pick(bought, "Move on")))
        assertTrue(DiveEvents.options(shopping(0)).none { it.does.contains("Poké") })
        assertEquals(DiveAskKind.SHOP, DiveEvents.waiting(s)?.kind)
        assertTrue(DivePilot.turn(pick(s, "Move on")).asks.isEmpty())
    }

    @Test
    fun takingItAllBringsKecleonAndLeavesTheGoodsFree() {
        val gone = pick(shopping(0), "Take it all")
        assertTrue(gone.thief && gone.keeper == null)
        assertTrue(gone.foes.count { it.species == DeepDive.KECLEON } >= DeepDive.GUARDS)
        assertTrue(gone.items.none { it.price > 0 })
    }

    @Test
    fun anUnpaidTabFromBeforeGoesBackToTheShop() {
        val s = DeepDive.start(hall, stairs, 1, 393).copy(gummis = 2, bag = listOf(DiveKind.APPLE, DiveKind.PEBBLE), owed = listOf(DiveItem(DiveKind.GUMMI, stairs, price = 1), DiveItem(DiveKind.APPLE, stairs, price = 1)))
        val ready = DeepDive.prepared(s)
        assertEquals(1, ready.gummis)
        assertEquals(listOf(DiveKind.PEBBLE), ready.bag)
        assertTrue(ready.owed.isEmpty())
    }

    @Test
    fun aShopKeeperCanAlwaysBeWalkedRound() {
        var shops = 0
        (1L..300L).forEach { seed ->
            val floor = FloorGenerator.generate(40, 28, seed, FloorStyle(organic = false, shopChance = 100))
            val shop = floor.shop ?: return@forEach
            shops++
            for (y in shop.y - 1..shop.bottom) for (x in shop.x - 1..shop.right) assertEquals(FloorTile.FLOOR, floor.at(x, y), "seed $seed at $x,$y")
        }
        assertTrue(shops > 100, "$shops")
    }

    @Test
    fun aMonsterHouseWakesOnceOnEntering() {
        val s = DeepDive.start(hall, stairs, 5, 393, house = carpet)
        val inside = s.copy(foes = emptyList(), traps = emptyList(), hero = s.hero.copy(spot = DiveSpot(6, 5)))
        val woke = DeepDive.wait(inside)
        assertEquals(DiveNote.HOUSE, woke.note)
        assertTrue(woke.foes.size in 1..5 && woke.foes.all { it.spot in carpet && it.asleep })
        assertTrue(woke.foes.all { maxOf(kotlin.math.abs(it.spot.x - 6), kotlin.math.abs(it.spot.y - 5)) >= DeepDive.HOUSE_GAP })
        assertEquals(woke.hero.maxHp, woke.hero.hp)
        assertTrue(woke.house == null)
    }

    @Test
    fun enteringARoomShowsAllOfItAndAHallwayShowsTwoSquares() {
        val rooms = listOf(DiveRoom(1, 1, 8, 6))
        val s = DeepDive.start(hall, stairs, 1, 393, rooms = rooms).copy(foes = emptyList(), traps = emptyList(), items = emptyList())
        val inRoom = s.copy(hero = s.hero.copy(spot = DiveSpot(2, 2)))
        assertTrue(DeepDive.visible(inRoom, DiveSpot(8, 6)) && DeepDive.visible(inRoom, DiveSpot(9, 7)) && !DeepDive.visible(inRoom, DiveSpot(11, 2)))
        val walked = DeepDive.step(inRoom, DiveSpot(3, 2))
        assertTrue(6 * 20 + 8 in walked.seen && 8 * 20 + 3 !in walked.seen - s.seen)
        val outside = s.copy(hero = s.hero.copy(spot = DiveSpot(13, 10)))
        assertTrue(DeepDive.visible(outside, DiveSpot(15, 12)) && !DeepDive.visible(outside, DiveSpot(16, 10)))
    }

    @Test
    fun aRunStartsAlone() {
        val s = DeepDive.start(hall, stairs, 1, 393)
        assertTrue(s.allies.isEmpty())
        assertTrue(DeepDive.descend(s.copy(atStairs = true), hall, stairs).allies.isEmpty())
    }

    @Test
    fun noPlaceRepeatsUntilAllFourHaveComeUpAndNeverTwiceInARow() {
        (1L..200L).forEach { seed ->
            val sections = (0..11).map { DiveRun.place(seed, it * DiveRun.SECTION + 1) }
            sections.chunked(4).forEach { assertEquals(4, it.toSet().size, "seed $seed $sections") }
            assertTrue(sections.zipWithNext().all { (a, b) -> a != b }, "seed $seed $sections")
            assertEquals(DiveRun.place(seed, 1), DiveRun.place(seed, 5))
        }
    }

    @Test
    fun aLevelAHouseAndABossEachGiveAnUpgradePick() {
        val s = DeepDive.start(hall, stairs, 1, 393).copy(traps = emptyList())
        val foe = DiveUnit(98, beside(s), 1, 1, 1)
        val levelled = DeepDive.step(s.copy(foes = listOf(foe), exp = 15), foe.spot)
        assertEquals(1, levelled.picks)
        val boss = DeepDive.step(s.copy(foes = listOf(foe.copy(boss = true))), foe.spot)
        assertEquals(2, boss.picks)
        assertEquals(setOf(boss.dungeon), boss.bosses)
        val swept = DeepDive.step(s.copy(foes = listOf(foe.copy(id = 100)), raided = true), foe.spot)
        assertEquals(1, swept.picks)
        assertTrue(!swept.raided)
    }

    @Test
    fun aPickIsOwedBeforeAnythingElseAndEachUpgradeCounts() {
        val s = DeepDive.start(hall, stairs, 1, 393).copy(picks = 1)
        assertEquals(s, DeepDive.wait(s))
        val choices = DivePerks.choices(s)
        assertEquals(3, choices.toSet().size)
        assertEquals(choices, DivePerks.choices(s))
        val picked = DivePerks.pick(s, choices.first())
        assertEquals(0, picked.picks)
        assertEquals(listOf(choices.first()), picked.perks)
        fun with(perk: DivePerk): DiveState {
            var at = s.copy(picks = 1)
            var seed = 1L
            while (perk !in DivePerks.choices(at)) at = at.copy(seed = ++seed)
            return DivePerks.pick(at, perk)
        }
        assertEquals(s.hero.maxHp + DivePerks.VIGOR_HP, with(DivePerk.VIGOR).hero.maxHp)
        assertEquals(s.bagSize + 1, with(DivePerk.PACK).bagSize)
        assertEquals(s.pp.map { it + DivePerks.DEEP_USES }, with(DivePerk.DEEP_PP).pp)
        val foe = DiveUnit(98, beside(s), 90, 90, 1)
        val plain = s.copy(picks = 0, foes = listOf(foe), traps = emptyList())
        fun left(state: DiveState) = DeepDive.step(state, foe.spot).foes.single().hp
        assertEquals(left(plain) - DivePerks.POWER_DAMAGE, left(plain.copy(perks = listOf(DivePerk.POWER))))
        assertTrue(left(plain.copy(perks = listOf(DivePerk.THORNS))) < left(plain))
    }

    @Test
    fun aPickWithNothingLeftToTakeDoesNotHoldTheRun() {
        val all = DivePerk.entries.flatMap { perk -> List(perk.most) { perk } }
        val s = DeepDive.start(hall, stairs, 1, 393).copy(picks = 1, perks = all)
        assertTrue(!DivePerks.waiting(s))
        assertEquals(1, DeepDive.wait(s).turn)
    }

    @Test
    fun theBellyFallsAnAppleFillsItAndAnEmptyOneDrainsHealth() {
        val s = DeepDive.start(hall, stairs, 1, 393).copy(foes = emptyList(), traps = emptyList())
        assertEquals(99, DeepDive.wait(DeepDive.wait(s)).belly)
        val ate = DeepDive.use(s.copy(belly = 3, bag = listOf(DiveKind.APPLE)), 0)
        assertEquals(DeepDive.BELLY, ate.belly)
        val starving = DeepDive.wait(s.copy(belly = 0))
        assertEquals(s.hero.hp - 1, starving.hero.hp)
        assertEquals(DiveNote.STARVING, starving.note)
        assertEquals(DiveStatus.FAINTED, DeepDive.wait(s.copy(belly = 0, hero = s.hero.copy(hp = 1))).status)
    }

    @Test
    fun theRunGoesOnPastFloorFifteenAndLeavingThenIsAWin() {
        val s = DeepDive.start(hall, stairs, 1, 393).copy(floor = DiveRun.WIN_FLOOR, atStairs = true, foes = emptyList())
        assertEquals(DiveStatus.CLEARED, DeepDive.leave(s).status)
        assertEquals(DiveRun.WIN_FLOOR + 1, DeepDive.descend(s, hall, stairs).floor)
        assertEquals(DiveStatus.LEFT, DeepDive.leave(s.copy(floor = 5)).status)
    }

    @Test
    fun aRunFromBeforeTheExpeditionEndsAsLeftWithItsTreasure() {
        val old = DeepDive.start(hall, stairs, 1, 393).copy(version = 0, treasure = 41)
        val done = DeepDive.prepared(old)
        assertEquals(DiveStatus.LEFT, done.status)
        assertEquals(41, done.treasure)
    }

    @Test
    fun theExpeditionIsHardButCanBeWon() {
        val grown = DiveProgress(iq = 15, upgrades = mapOf(DiveUpgrade.HEALTH to 4, DiveUpgrade.PACKED to 1))
        val bare = wins()
        val strong = wins(grown)
        assertTrue(bare in 5..70, "$bare")
        assertTrue(strong > bare, "$strong against $bare")
    }

    @Test
    fun wallsAndCornersBlockAndCostNoTurn() {
        val s = DeepDive.start(hall, stairs, 1, 393)
        assertEquals(s, DeepDive.step(s, DiveSpot(s.hero.spot.x + 3, s.hero.spot.y)))
        val corner = listOf("...", ".#.", "...")
        assertTrue(!DeepDive.canStep(corner, DiveSpot(0, 1), DiveSpot(1, 0)))
    }

    private fun beside(s: DiveState) = DiveSpot(s.hero.spot.x, if (s.hero.spot.y > 1) s.hero.spot.y - 1 else s.hero.spot.y + 1)

    @Test
    fun aFoeBesideTheLeaderIsHitNotWalkedThrough() {
        val s = DeepDive.start(hall, stairs, 1, 393)
        val to = beside(s)
        val set = s.copy(foes = listOf(DiveUnit(98, to, 50, 50, 1)))
        val after = DeepDive.step(set, to)
        assertEquals(set.hero.spot, after.hero.spot)
        assertTrue(after.foes.single().hp < 50)
        assertTrue(after.hero.hp < set.hero.hp)
        assertEquals(1, after.turn)
    }

    @Test
    fun movesSpendTheirUsesAndRefillOnANewFloor() {
        val s = DeepDive.start(hall, stairs, 1, 393)
        assertTrue(s.moves.isNotEmpty() && s.moves.size <= DiveMoves.MOST)
        val set = s.copy(foes = listOf(DiveUnit(98, beside(s), 99, 99, 1)))
        val slot = s.moves.indices.first { DeepDive.targets(set, it).isNotEmpty() }
        val after = DeepDive.cast(set, slot)
        assertEquals(s.pp[slot] - 1, after.pp[slot])
        assertTrue(after.foes.single().hp < 99)
        assertEquals(DiveNote.NO_TARGET, DeepDive.cast(s.copy(foes = emptyList()), 0).note)
        assertEquals(s.pp, DeepDive.descend(after.copy(atStairs = true), hall, stairs).pp)
    }

    @Test
    fun typesChangeTheDamageAndARunFromBeforeGetsItsMoves() {
        val water = app.pokeplan.core.dex.PokemonType.WATER
        assertEquals(1.4, DiveMoves.against(water, 74, 1.4).let { if (it > 1.4) 1.4 else it })
        assertTrue(DiveMoves.against(water, 393) < 1.0)
        val s = DeepDive.start(hall, stairs, 1, 393)
        val old = s.copy(moves = emptyList(), pp = listOf(5, 3), seen = emptySet())
        val fixed = DeepDive.prepared(old)
        assertEquals(s.moves, fixed.moves)
        assertEquals(s.pp, fixed.pp)
        assertTrue(fixed.seen.isNotEmpty())
    }

    @Test
    fun aRunIsSettledOnce() {
        val s = DeepDive.start(hall, stairs, 1, 393).copy(status = DiveStatus.CLEARED, treasure = 41, gummis = 2, bosses = setOf(0))
        val (progress, done) = DeepDive.settle(DiveProgress(treasure = 100, iq = 1), s)
        assertEquals(141, progress.treasure)
        assertEquals(3, progress.iq)
        assertEquals(setOf(0), progress.cleared)
        assertEquals(progress, DeepDive.settle(progress, done).first)
        assertEquals(setOf(DiveSkill.TRAP_SEER), DeepDive.active(progress))
        assertEquals(emptySet(), DeepDive.active(DeepDive.toggle(progress, DiveSkill.TRAP_SEER)))
        val bought = DeepDive.buy(progress, DiveUpgrade.HEALTH)
        assertEquals(61, bought.treasure)
        assertEquals(DiveStats.heroHp(393, 1) + 5, DeepDive.start(hall, stairs, 1, 393, progress = bought).hero.maxHp)
    }

    @Test
    fun theBossGuardsTheStairs() {
        val s = DeepDive.start(hall, stairs, 1, 393)
        var last = s
        repeat(4) { last = DeepDive.descend(last.copy(atStairs = true), hall, stairs) }
        assertEquals(5, last.floor)
        assertEquals(DiveRun.places[DiveRun.place(1, 5)].boss, last.foes.single { it.boss }.species)
        val to = DiveSpot(last.hero.spot.x, if (last.hero.spot.y > 1) last.hero.spot.y - 1 else last.hero.spot.y + 1)
        val onStairs = DeepDive.step(last.copy(stairs = to, foes = listOf(DiveUnit(99, DiveSpot(1, 1), 50, 50, 999, true))), to)
        assertEquals(DiveStatus.PLAYING, onStairs.status)
    }

    @Test
    fun aDroppedRunKeepsHalfWhenFainting() {
        val s = DeepDive.start(hall, stairs, 1, 393).copy(treasure = 41)
        assertEquals(41, DeepDive.leave(s.copy(atStairs = true)).treasure)
        val doomed = s.copy(hero = s.hero.copy(hp = 1), foes = listOf(DiveUnit(98, beside(s), 50, 50, 1)))
        val fainted = DeepDive.wait(doomed)
        assertEquals(DiveStatus.FAINTED, fainted.status)
        assertEquals(20, fainted.treasure)
        assertEquals(DiveNote.SURVIVED, DeepDive.wait(doomed.copy(skills = setOf(DiveSkill.SURVIVOR))).note)
    }

    @Test
    fun itemsArePickedUpAndUsedAndTrapsSpring() {
        val s = DeepDive.start(hall, stairs, 1, 393).copy(foes = emptyList(), items = emptyList(), traps = emptyList(), stairs = DiveSpot(18, 12))
        val to = beside(s)
        val got = DeepDive.step(s.copy(items = listOf(DiveItem(DiveKind.APPLE, to))), to)
        assertEquals(listOf(DiveKind.APPLE), got.bag)
        val ate = DeepDive.use(got.copy(hero = got.hero.copy(hp = 5)), 0)
        assertTrue(ate.hero.hp in 25..26)
        val full = DeepDive.step(s.copy(bag = List(4) { DiveKind.APPLE }, items = listOf(DiveItem(DiveKind.PEBBLE, to))), to)
        assertEquals(1, full.items.size)
        assertEquals(1, DeepDive.step(s.copy(items = listOf(DiveItem(DiveKind.GUMMI, to))), to).gummis)
        val hurt = DeepDive.step(s.copy(traps = listOf(DiveTrap(DiveSnare.POISON, to))), to)
        assertEquals(s.hero.maxHp - DeepDive.POISON_DAMAGE, hurt.hero.hp)
        assertTrue(hurt.traps.single().seen)
    }

    @Test
    fun eachFloorStartsWellAwayFromFoes() {
        (1L..50L).forEach { seed ->
            val s = DeepDive.start(hall, stairs, seed, 390, ally = 393)
            val far = DeepDive.distances(hall, s.hero.spot)
            assertTrue(s.foes.all { far.getValue(it.spot) >= DeepDive.SAFE_DISTANCE })
            assertTrue(s.hero.spot != s.stairs && s.allies.first().unit.spot != s.hero.spot)
        }
    }

    @Test
    fun foesPullAheadAfterTheWin() {
        assertEquals(DiveRun.WIN_FLOOR, DiveGrid.foeLevel(DiveRun.WIN_FLOOR, false))
        assertTrue(DiveGrid.foeLevel(DiveRun.WIN_FLOOR + 5, false) >= DiveRun.WIN_FLOOR + 15)
    }
}
