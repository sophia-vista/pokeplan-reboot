package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DivePilotTest {
    private fun first(seed: Long, species: Int = 393) =
        DiveFloors.make(seed, 1).let { DeepDive.start(it.map, it.stairs, seed, species, shop = it.shop, house = it.house, rooms = it.rooms) }

    private fun down(state: DiveState, way: DiveWay): DiveState =
        DiveFloors.make(state.seed, state.floor + 1, way.door, state.after)
            .let { DeepDive.descend(state, it.map, it.stairs, it.shop, it.house, it.rooms, way.door, way.lane) }

    private fun answered(state: DiveState): DiveState = when {
        state.asks.isNotEmpty() -> DiveEvents.choose(state, DiveEvents.options(state).lastIndex)
        DivePerks.waiting(state) -> DivePerks.pick(state, DivePerks.choices(state).first())
        else -> down(state, DiveRoute.ways(state).last())
    }

    @Test
    fun itFindsTheStairsByItselfAndStopsAtEveryChoice() {
        for (seed in 1L..40L) {
            var s = first(seed)
            var turns = 0
            while (s.status == DiveStatus.PLAYING && s.floor < 4) {
                s = if (DivePilot.waits(s)) answered(s) else DivePilot.turn(s)
                assertTrue(turns++ < 4_000, "seed $seed stuck on floor ${s.floor}")
            }
            val waiting = s.copy(asks = listOf(DiveAsk(DiveAskKind.SPRING)), status = DiveStatus.PLAYING)
            assertEquals(waiting, DivePilot.turn(waiting))
        }
    }

    @Test
    fun aClosedAppNeverLosesARun() {
        for (seed in 1L..30L) {
            var s = first(seed)
            repeat(30) {
                s = DivePilot.away(s, Int.MAX_VALUE)
                assertEquals(DiveStatus.PLAYING, s.status, "seed $seed")
                assertTrue(s.hero.hp > 0)
                if (DivePilot.waits(s)) s = answered(s)
            }
            assertEquals(s, DivePilot.away(s, -5))
        }
    }

    private val hall = List(14) { y -> if (y == 0 || y == 13) "#".repeat(20) else "#" + ".".repeat(18) + "#" }
    private val stairs = DiveSpot(17, 11)
    private val room = listOf(DiveRoom(1, 1, 18, 12))

    private fun quiet(species: Int = 393) = DeepDive.start(hall, stairs, 1, species, rooms = room)
        .let { it.copy(hero = it.hero.copy(spot = DiveSpot(3, 6)), foes = emptyList(), traps = emptyList(), items = emptyList()) }

    @Test
    fun lowHealthAsksOnceAFloorAndEachAnswerHolds() {
        val s = quiet().let { it.copy(hero = it.hero.copy(hp = 3), bag = listOf(DiveKind.APPLE), foes = listOf(DiveUnit(98, DiveSpot(10, 6), 60, 60, 1))) }
        val asked = DivePilot.turn(s)
        assertEquals(DiveAskKind.LOW, DiveEvents.waiting(asked)?.kind)
        val titles = DiveEvents.options(asked).map { it.title }
        assertEquals(listOf("Eat an Apple", "Run for the stairs", "Fight on"), titles)
        val ate = DiveEvents.choose(asked, 0)
        assertTrue(ate.hero.hp > 3 && ate.bag.isEmpty() && !ate.alarmed)
        assertTrue(DiveEvents.choose(asked, 1).fleeing)
        assertTrue(DivePilot.turn(DiveEvents.choose(asked, 2)).asks.isEmpty())
    }

    @Test
    fun aGuardedChestIsFoughtForOrWalkedPast() {
        val guard = DiveUnit(73, DiveSpot(9, 4), 10, 10, DeepDive.KEEPER_ID, asleep = true)
        val s = quiet().copy(foes = listOf(guard), items = listOf(DiveItem(DiveKind.CHEST, DiveSpot(10, 4))))
        val asked = DivePilot.turn(s)
        assertEquals(DiveAskKind.GUARD, DiveEvents.waiting(asked)?.kind)
        fun play(at: Int): DiveState {
            var now = DiveEvents.choose(asked, at)
            repeat(60) { if (!now.atStairs) now = if (DivePerks.waiting(now)) DivePerks.pick(now, DivePerks.choices(now).first()) else DivePilot.turn(now) }
            return now
        }
        val fought = play(0)
        assertTrue(fought.atStairs && fought.foes.isEmpty() && fought.items.isEmpty() && fought.perks.isNotEmpty())
        val passed = play(1)
        assertTrue(passed.atStairs && passed.foes.single().asleep && passed.items.size == 1 && passed.perks.isEmpty())
    }

    @Test
    fun theMoveSetFirstIsUsedFirstAndSavingKeepsMovesForStrongFoes() {
        val s = quiet().let { it.copy(foes = listOf(DiveUnit(98, DiveSpot(4, 6), 8, 8, 1))) }
        val slots = s.moves.indices.filter { DeepDive.targets(s, it).isNotEmpty() }
        for (slot in slots) {
            val after = DivePilot.turn(DivePlan.first(s, slot))
            assertEquals(s.pp[slot] - 1, after.pp[slot])
        }
        assertEquals(0, DivePlan.first(DivePlan.first(s, 0), 0).first)
        assertEquals(s.pp, DivePilot.turn(s.copy(stance = DiveStance.SAVE)).pp)
        assertTrue(DivePilot.turn(s.copy(stance = DiveStance.SAVE, foes = s.foes.map { it.copy(boss = true, id = 999) })).pp != s.pp)
    }

    @Test
    fun keepingAwayTradesDamageForSafety() {
        val s = quiet().let { it.copy(floor = 9, exp = 600, hero = it.hero.copy(hp = 90, maxHp = 90), foes = listOf(DiveUnit(98, DiveSpot(4, 6), 99, 99, 1))) }
        fun after(stance: DiveStance) = (1L..20L).map { DeepDive.step(s.copy(seed = it, stance = stance), DiveSpot(4, 6)) }
        val close = after(DiveStance.CLOSE)
        val away = after(DiveStance.AWAY)
        assertTrue(close.sumOf { it.foes.single().hp } < away.sumOf { it.foes.single().hp })
        assertTrue(close.sumOf { it.hero.hp } < away.sumOf { it.hero.hp })
    }

    @Test
    fun aBossIsScoutedAndPreparedFor() {
        val s = quiet(5).copy(floor = 4, atStairs = true, picks = 0)
        assertEquals(listOf(DiveWay(0, DiveDoor.BOSS)), DiveRoute.ways(s))
        assertEquals(DiveRun.places[DiveRun.place(1, 5)].boss, DivePlan.boss(s))
        val told = DivePlan.scout(s)
        assertTrue(told.size in 2..3 && told.first().startsWith("It hits"))
        fun go(prep: DivePrep) = DeepDive.descend(s.copy(hero = s.hero.copy(hp = 1)), hall, stairs, rooms = room, door = DiveDoor.BOSS, prep = prep)
        assertEquals(s.hero.maxHp, go(DivePrep.REST).hero.hp)
        assertEquals(1, go(DivePrep.TRAIN).picks)
        assertEquals(listOf(DiveKind.APPLE, DiveKind.PEBBLE), go(DivePrep.SEARCH).bag)
    }

    @Test
    fun everyPathLeadsToTheBossAndShowsWhatIsThere() {
        for (seed in 1L..100L) {
            val s = quiet().copy(seed = seed)
            for (floor in 1..4) {
                val here = DiveRoute.row(seed, floor)
                assertEquals(here.size, here.toSet().size)
                here.indices.forEach { lane ->
                    val ways = DiveRoute.ways(s.copy(floor = floor, lane = lane))
                    assertTrue(ways.size in 1..2)
                    assertTrue(ways.all { DiveRoute.row(seed, floor + 1)[it.lane] == it.door })
                }
                assertTrue(DiveRoute.row(seed, floor + 1).indices.all { lane -> here.indices.any { lane in DiveRoute.lanes(floor, it) } })
            }
            assertEquals(listOf(DiveDoor.BOSS), DiveRoute.row(seed, 5))
            assertEquals(6..10, DiveRoute.ahead(s.copy(floor = 6)))
            assertEquals(5..10, DiveRoute.ahead(s.copy(floor = 5)))
            assertEquals(1, DiveRoute.ways(s.copy(floor = 5, lane = 3)).size)
        }
    }

    @Test
    fun aRunCarriesEightKindsAndOffersOnlyWhatItCanUse() {
        val s = quiet(5).copy(picks = 1)
        val eight = DivePerk.entries.take(DivePerks.KINDS)
        for (seed in 1L..60L) {
            assertTrue(DivePerks.choices(s.copy(seed = seed, perks = eight)).all { it in eight })
            assertTrue(DivePerks.choices(s.copy(seed = seed)).none { it == DivePerk.SWIM || it == DivePerk.SPLASH || it == DivePerk.LEADER || it == DivePerk.COVER })
        }
        assertEquals("Spread", DivePerks.partner(s.copy(perks = listOf(DivePerk.SPREAD)), DivePerk.KINDLE))
        assertTrue(DivePerks.partner(s, DivePerk.PIERCE) in DeepDive.attacks(s).map { it.name })
        assertEquals("Foes that hit you take 6", DivePerks.says(DivePerk.THORNS, 2))
    }

    @Test
    fun buildsChangeAFight() {
        val flames = 53
        val foes = listOf(DiveUnit(98, DiveSpot(5, 6), 99, 99, 1), DiveUnit(98, DiveSpot(7, 6), 99, 99, 2), DiveUnit(98, DiveSpot(5, 5), 99, 99, 3))
        val s = quiet(5).copy(moves = listOf(flames), pp = listOf(3), foes = foes)
        fun hit(vararg perks: DivePerk) = DeepDive.cast(s.copy(perks = perks.toList()), 0).foes.associateBy { it.id }
        val plain = hit()
        assertTrue(plain.getValue(1).ailment != null && plain.getValue(2).hp == 99 && plain.getValue(3).ailment == null)
        assertTrue(hit(DivePerk.PIERCE).getValue(2).hp < 99)
        assertTrue(hit(DivePerk.SPREAD).getValue(3).ailment != null)
        assertTrue(hit(DivePerk.KINDLE).getValue(1).ailing > plain.getValue(1).ailing)
        assertTrue(hit(DivePerk.FIRST_STRIKE).getValue(1).hp < plain.getValue(1).hp)
    }

    @Test
    fun aSwimmerCrossesWaterAndOthersDoNot() {
        val pond = hall.mapIndexed { y, row -> if (y == 0 || y == 13) row else row.take(8) + "~~" + row.drop(10) }
        val s = quiet(7).copy(map = pond, hero = quiet(7).hero.copy(spot = DiveSpot(7, 6)))
        assertEquals(s, DeepDive.step(s, DiveSpot(8, 6)))
        val swum = DeepDive.step(s.copy(perks = listOf(DivePerk.SWIM)), DiveSpot(8, 6))
        assertEquals(DiveSpot(8, 6), swum.hero.spot)
    }
}
