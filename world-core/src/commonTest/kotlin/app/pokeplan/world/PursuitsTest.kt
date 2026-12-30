package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PursuitsTest {
    private fun mon(id: String, species: Int, level: Int): OwnedPokemon =
        Hatching.create(id, HatchOption(species, Dex.defaultForm(species).identifier), OwnedPokemon.PARTY_SIZE, 0L, 60, Random(1)).copy(level = level)

    private val strong = listOf(mon("a", 6, 60), mon("b", 9, 60), mon("c", 3, 60), mon("d", 25, 60))
    private val weak = listOf(mon("w", 16, 5))
    private val start = 1_700_000_000_000L
    private val site = Dungeons.all.first()

    private fun ready(roster: List<OwnedPokemon>, xp: Int = 300, gather: Int = 0, battle: Int = 0, id: Int = 101) =
        WorldData(xp = xp, gatherXp = gather, battleXp = battle, clears = mapOf(site.id to 1)).assign(id, roster.map { it.id })!!

    @Test
    fun gatheringOpensAtBronzeAndNeedsAClearedSite() {
        assertNull(ready(strong, xp = 0).startGather(101, site.id, start), "Normal rank cannot gather yet")
        assertNull(WorldData(xp = 300).assign(101, listOf("a"))!!.startGather(101, site.id, start), "no cleared site")
        val d = ready(strong).startGather(101, site.id, start)!!
        assertEquals(Pursuit.GATHER, d.team(101)!!.expedition!!.job)
        assertNull(d.startGather(101, site.id, start), "one trip at a time")
        assertNull(ready(strong, id = 1).startGather(1, site.id, start), "an Exploring team cannot gather")
    }

    @Test
    fun aClockSetBackAndForwardAgainDoesNotHaulTheSameHoursTwice() {
        val hour = 3_600_000L
        val honest = WorldSim.settle(ready(strong).startGather(101, site.id, start)!!, strong, start + 10 * hour).data
        val hauled = honest.team(101)!!.expedition!!.floorsClimbed
        assertTrue(hauled > 0)
        val back = WorldSim.settle(honest, strong, start + 2 * hour).data
        val forward = WorldSim.settle(back, strong, start + 10 * hour).data
        assertEquals(hauled, forward.team(101)!!.expedition!!.floorsClimbed, "the eight hours were hauled once already")
        assertEquals(honest.items, forward.items)
    }

    @Test
    fun hauledItemsAreDeterministicIdempotentAndNeverLostToFrequentSettling() {
        val d = ready(strong).startGather(101, site.id, start)!!
        val late = start + 3 * 3_600_000L
        val once = WorldSim.settle(d, strong, late).data
        assertTrue(once.items.values.sum() > 0)
        assertTrue(once.gatherXp > 0)
        assertEquals(once, WorldSim.settle(once, strong, late).data.copy(lastSeenAt = once.lastSeenAt), "settling again pays nothing")
        var step = d
        var t = start
        while (t < late) { t = minOf(late, t + 20 * 60_000L); step = WorldSim.settle(step, strong, t).data }
        assertEquals(once.items, step.items, "settling often or once gives the same hauls")
        assertEquals(once.gatherXp, step.gatherXp)
    }

    @Test
    fun eachStyleWidensWithMasteryAndUsesOnlyItemsTheAppKnows() {
        GatherStyle.entries.forEach { style ->
            val one = Gathering.table(site, style, 1)
            val three = Gathering.table(site, style, 3)
            assertTrue(three.size > one.size, "$style")
            assertTrue(three.all { it == Gathering.NEWCOMER || app.pokeplan.core.pokemon.Items.get(it) != null }, "$style $three")
        }
        assertEquals(5 + app.pokeplan.core.pokemon.ApricornBall.apricorns.size, Gathering.table(site, GatherStyle.FARM, 1).size, "berries and apricorns")
        assertEquals(listOf(1, 2, 3), listOf(0, 40, 200).map { Gathering.mastery(it) })
        assertEquals(1, Gathering.haulSize(1))
        assertEquals(3, Gathering.haulSize(5))
        assertEquals(1, PursuitRank.level(0))
        assertEquals(2, PursuitRank.level(30))
        assertEquals(5, PursuitRank.level(100_000))
    }

    @Test
    fun battlingOpensAtGatheringRankTwo() {
        assertNull(ready(strong, gather = 0, id = 201).startBattle(201, Ladders.kanto.id, start))
        assertNotNull(ready(strong, gather = 30, id = 201).startBattle(201, Ladders.kanto.id, start))
        assertNull(ready(strong, gather = 30, id = 201).startBattle(201, "nowhere", start))
        assertNull(ready(strong, gather = 30, id = 101).startBattle(101, Ladders.kanto.id, start), "a Gathering team cannot battle")
    }

    @Test
    fun aStrongTeamClimbsTheTiersAndStaysOut() {
        val d = ready(strong, gather = 30, id = 201).startBattle(201, Ladders.kanto.id, start)!!
        val end = WorldSim.settle(d, strong, start + 12 * 3_600_000L).data
        val wins = end.ladderWins[Ladders.kanto.id]!!
        assertTrue(wins > Ladders.kanto.teams.size, "a second tier follows the first: $wins")
        assertNotNull(end.team(201)!!.expedition, "the trip repeats until recalled")
        val best = end.ladderBest[Ladders.kanto.id]!!
        assertTrue(best >= wins)
        assertEquals(best, app.pokeplan.core.pokemon.Items.evolutionItems.sumOf { end.items[it] ?: 0 })
        assertTrue(end.items.values.sum() > best)
        assertTrue(end.battlePoints >= best * 2L)
        assertEquals(end.battlePoints, WorldSim.settle(end, strong, start + 12 * 3_600_000L).data.battlePoints)
    }

    @Test
    fun aLaterTierAsksMoreAndPaysInFullOnce() {
        val data = WorldData()
        val first = Battling.next(data, Ladders.kanto)!!
        val second = Battling.next(data.copy(ladderWins = mapOf(Ladders.kanto.id to 8)), Ladders.kanto)!!
        assertEquals(first.strength * 1.25, second.strength, 0.001)
        val past = data.copy(ladderWins = mapOf(Ladders.kanto.id to 40))
        assertEquals(first.strength * 2.0, Battling.next(past, Ladders.kanto)!!.strength, 0.001)
    }

    @Test
    fun aRematchPaysASixthAndNoBonus() {
        val kanto = Ladders.kanto
        val done = ready(strong, gather = 30, id = 201).copy(ladderBest = mapOf(kanto.id to 40), ladderWins = mapOf(kanto.id to 0))
        val trip = done.startBattle(201, kanto.id, start)!!
        val one = Pursuits.unitMillis(trip.team(201)!!.expedition!!, strong)!!
        val end = WorldSim.settle(trip, strong, start + one).data
        assertEquals(maxOf(1, kanto.teams.first().strength.toInt() / Pursuits.REMATCH_DIVISOR), end.pokeEarned)
        assertTrue(end.items.isEmpty())
    }

    @Test
    fun theTowerRecordsTheBestFloorAndPaysEveryFifthOnce() {
        val d = ready(strong, gather = 30, id = 201).startBattle(201, Tower.ID, start)!!
        val end = WorldSim.settle(d, strong, start + 12 * 3_600_000L).data
        val best = end.ladderBest[Tower.ID]!!
        assertTrue(best >= Tower.PRIZE_EVERY, "a strong team gets past floor 5: $best")
        assertTrue((end.items[app.pokeplan.core.pokemon.Items.RARE_CANDY] ?: 0) == 2, "${end.items}")
        assertTrue(Tower.asks(best + 1) > Tower.asks(best))
        val again = end.copy(items = emptyMap(), ladderWins = mapOf(Tower.ID to 0), teams = emptyList())
            .assign(201, strong.map { it.id })!!.startBattle(201, Tower.ID, start)!!
        val second = WorldSim.settle(again, strong, start + 3_600_000L).data
        assertTrue(second.items.isEmpty(), "a floor's prize is paid once")
        assertTrue(second.battlePoints > end.battlePoints)
    }

    @Test
    fun aStoneIsARareDrawAndADeeperSiteHaulsMore() {
        val trip = Expedition(site.id, 1L, 1L, job = Pursuit.GATHER, rank = 3, style = GatherStyle.MINE.name)
        val stonesAtSite = Gathering.table(site, GatherStyle.MINE, 1).filterNot { it.startsWith("berry-") }.toSet()
        assertTrue(stonesAtSite.isNotEmpty(), "the test site yields a stone")
        val drawn = (0 until 600).flatMap { Gathering.haul(101, trip, it, site, 3) }
        val stones = drawn.count { it in stonesAtSite }
        assertTrue(stones in 1..drawn.size / 10, "stones are rare: $stones of ${drawn.size}")
        val deep = Dungeons.all.first { it.needs.ordinal >= 4 }
        assertEquals(FloorPay.hauled(deep, Gathering.haulSize(3)), Gathering.haul(101, trip, 0, deep, 3).size)
        assertEquals(Gathering.haulSize(3), Gathering.haul(101, trip, 0, Dungeons.byId("viridian-forest")!!, 3).size)
    }

    @Test
    fun aWeakTeamLosesSafelyAndStartsTheTierAgain() {
        val d = ready(weak, gather = 30, id = 201).startBattle(201, Ladders.kanto.id, start)!!
        val end = WorldSim.settle(d, weak, start + 2 * 3_600_000L).data
        assertEquals(0, end.ladderWins[Ladders.kanto.id] ?: 0)
        assertNotNull(end.team(201)!!.expedition, "the team stays out")
        assertEquals(listOf("w"), end.team(201)!!.members, "the team and its Pokémon are untouched")
        assertEquals(1, end.journal.count { "lost to Team Onix" in it.text }, "one line a settle, not one a fight")
    }

    @Test
    fun gameCornerCreditSpeedsEveryPursuitAndIsSpentBeforeRealTime() {
        val g = ready(strong).startGather(101, site.id, start)!!
        val per = Pursuits.unitMillis(g.team(101)!!.expedition!!, strong)!!
        assertTrue(per > 60_000L)
        val credited = g.withCredit(101, 2 * per, "r1", start)!!
        assertNull(credited.withCredit(101, per, "r1", start), "a round counts once")
        val got = WorldSim.settle(credited, strong, start).data
        assertEquals(2, got.team(101)!!.expedition!!.floorsClimbed, "two hauls from credit alone")
        assertEquals(0L, got.team(101)!!.expedition!!.creditMillis)
        assertEquals(start, got.team(101)!!.expedition!!.settledTo)

        val b = WorldData(xp = 300, gatherXp = 30).assign(201, strong.map { it.id })!!.startBattle(201, Ladders.kanto.id, start)!!
        assertNotNull(b.withCredit(201, 60_000, "r2", start), "Battling teams take credit too")
    }

    @Test
    fun gatheringIsPacedLikeExploringAndLoopsItsFloors() {
        val d = ready(strong).startGather(101, site.id, start)!!
        val trip = d.team(101)!!.expedition!!
        assertEquals(WorldSim.floorMillis(site, WorldSim.power(strong, site)), Pursuits.unitMillis(trip, strong))
        assertEquals(0 to site.floors, Pursuits.position(d, trip))
        val per = Pursuits.unitMillis(trip, strong)!!
        val later = WorldSim.settle(d, strong, start + (site.floors + 1) * per).data
        assertEquals((site.floors + 1) % site.floors to site.floors, Pursuits.position(later, later.team(101)!!.expedition!!))
        val e = d.team(101)!!.expedition!!
        assertEquals(Gathering.haul(101, e, 0, site, 1).size + 1, Gathering.haul(101, e, site.floors - 1, site, 1).size)
    }

    @Test
    fun startPursuitSendsATeamByItsOwnPursuitAndPlacesDrawLikeDungeons() {
        val d = ready(strong)
        assertNotNull(d.startPursuit(101, site.id, start))
        assertNull(d.startPursuit(101, "nowhere", start))
        val ladder = Ladders.kanto
        val place = Pursuits.place(d, ladder.id)!!
        assertEquals(ladder.teams.size, place.floors)
        assertEquals(ladder.name, place.name)
        assertEquals(setOf(site.id), Pursuits.places(d, Pursuit.GATHER).map { it.def.id }.toSet())
        assertEquals(listOf(Tower.ID) + Ladders.all.map { it.id }, Pursuits.places(d, Pursuit.BATTLE).map { it.def.id })
        assertNull(Pursuits.places(d, Pursuit.BATTLE).first { it.def.id == ladder.id }.lock)
        val fought = WorldData(xp = 300, gatherXp = 30, ladderWins = mapOf(ladder.id to ladder.teams.size))
        val beaten = Pursuits.places(fought, Pursuit.BATTLE).first { it.def.id == ladder.id }
        assertNull(beaten.lock, "a beaten ladder is not locked: it can be fought again")
        assertTrue("Tier 2" in beaten.note, beaten.note)
    }

    @Test
    fun eachPursuitHasItsOwnTeamsAndSlotsGrowWithItsRank() {
        assertEquals(Pursuit.EXPLORE, Pursuit.ofTeam(1))
        assertEquals(Pursuit.GATHER, Pursuit.ofTeam(101))
        assertEquals(Pursuit.BATTLE, Pursuit.ofTeam(203))
        assertEquals((101..104).toList(), WorldData().slotIds(Pursuit.GATHER))
        assertEquals((101..106).toList(), WorldData(gatherXp = 120).slotIds(Pursuit.GATHER))
        assertEquals((201..208).toList(), WorldData(battleXp = 1200).slotIds(Pursuit.BATTLE))
        assertEquals(4, WorldData().slots(Pursuit.EXPLORE).size)
        assertNull(WorldData().assign(105, listOf("a")), "no fifth Gathering team at rank 1")
        val d = WorldData().assign(1, listOf("a"))!!
        assertNull(d.assign(101, listOf("a")), "a Pokémon is on one team at a time, across pursuits")
        assertEquals("Gathering team 1", WorldTeam(101).title)
        assertEquals("Team 2", WorldTeam(2).title)
    }

    @Test
    fun anOldExpeditionLoadsAsExploring() {
        val e = kotlinx.serialization.json.Json.decodeFromString(Expedition.serializer(), """{"dungeonId":"tiny-woods","startedAt":1,"settledTo":2}""")
        assertEquals(Pursuit.EXPLORE, e.job)
        assertEquals(0, WorldData().gatherXp)
    }

    @Test
    fun gatheringAndBattlingLeaveAReportLikeExploringDoes() {
        val g = ready(strong).startGather(101, site.id, start)!!
        val per = Pursuits.unitMillis(g.team(101)!!.expedition!!, strong)!!
        val report = WorldSim.settle(g, strong, start + 3 * per)
        val hauls = report.perTeam.getValue(101).filterIsInstance<WorldEvent.Hauled>()
        assertEquals(3, hauls.size, "one event per haul")
        val summary = ReportSummary.of(report, 0)
        assertEquals(3, summary.hauls)
        assertEquals(hauls.sumOf { it.items.size }, summary.hauled.values.sum(), "every hauled item is in the report")
        assertEquals(report.data.items, summary.hauled, "the report matches what the bag received")
        assertTrue(!summary.isEmpty)

        val b = WorldData(xp = 300, gatherXp = 30).assign(201, strong.map { it.id })!!.startBattle(201, Ladders.kanto.id, start)!!
        val fought = WorldSim.settle(b, strong, start + 12 * 3_600_000L)
        val fights = ReportSummary.of(fought, 0).fights
        assertTrue(fights.isNotEmpty() && fights.first().won && fights.first().opponent == "Team Onix")
        assertTrue(ReportSummary.of(fought, 0).bonusItems.isNotEmpty(), "a first win names its bonus item")

        val lost = WorldSim.settle(WorldData(xp = 300, gatherXp = 30).assign(201, weak.map { it.id })!!.startBattle(201, Ladders.kanto.id, start)!!, weak, start + 3_600_000L)
        assertEquals(listOf(FightLine("Team Onix", false)), ReportSummary.of(lost, 0).fights, "a loss is reported once")
    }

    @Test
    fun gatheringGetsTheSameMasteryAndLegendSpeedAsExploring() {
        val g = ready(strong).startGather(101, site.id, start)!!
        val trip = g.team(101)!!.expedition!!
        val plain = Pursuits.unitMillis(trip, strong, g, strong)!!
        val mastered = Pursuits.unitMillis(trip, strong, g.copy(guardianDone = true), strong)!!
        assertEquals(WorldSim.floorMillis(site, WorldSim.power(strong, site), true, 0), mastered)
        assertTrue(mastered < plain, "the Guardian's mastery speeds Gathering as it does Exploring")
    }

    @Test
    fun theStatusCardCanListWhatAGatheringTripHasHauledSoFar() {
        val g = ready(strong).startGather(101, site.id, start)!!
        val per = Pursuits.unitMillis(g.team(101)!!.expedition!!, strong)!!
        assertTrue(Gathering.hauledSoFar(101, g.team(101)!!.expedition!!, site).isEmpty(), "nothing before the first floor")
        val later = WorldSim.settle(g, strong, start + 4 * per).data
        assertEquals(later.items, Gathering.hauledSoFar(101, later.team(101)!!.expedition!!, site), "the card lists exactly what the bag received")
    }

    @Test
    fun aLockedPursuitSaysWhatUnlocksItAndHowFarAlongThePlayerIs() {
        val fresh = WorldData()
        val gather = assertNotNull(Pursuits.gatherLockReason(fresh))
        assertTrue("Bronze" in gather && "0 of 300" in gather, gather)
        val battle = assertNotNull(Pursuits.battleLockReason(WorldData(xp = 300, gatherXp = 10)))
        assertTrue("Gathering Rank 2" in battle && "10 of 30" in battle, battle)
        assertNull(Pursuits.gatherLockReason(WorldData(xp = 300)))
        assertNull(Pursuits.battleLockReason(WorldData(xp = 300, gatherXp = 30)))
    }

    @Test
    fun everyRegionWithTeamsHasALadderOfRealSpeciesInRisingOrder() {
        assertEquals(listOf("Kanto", "Johto", "Hoenn", "Sinnoh", "Unova", "Kalos", "Alola", "Galar", "Paldea"), Ladders.layers.map { it.label })
        assertEquals(Ladders.all.size, Ladders.all.map { it.id }.toSet().size, "ids are unique")
        Ladders.all.forEach { l ->
            assertTrue(l.teams.size >= 5, "${l.name} has a ladder")
            l.teams.forEach { t ->
                assertTrue(t.species.isNotEmpty() && t.species.size <= 6, "${t.name} has a team")
                t.species.forEach { (id, level) ->
                    assertNotNull(Dex.speciesOrNull(id), "${t.name}: species $id is in the Dex")
                    assertTrue(level in 1..100)
                }
                assertTrue(t.favoured.isNotEmpty())
                assertTrue(t.species.any { (id, _) -> t.name == "Team " + Dex.speciesOrNull(id)?.name }, "${t.name} is named after one of its Pokémon")
            }
            assertEquals(l.teams.map { it.strength }, l.teams.map { it.strength }.sorted(), "${l.name} rises in strength")
            assertEquals(l.layer, Ladders.of(l.layer).first { it.id == l.id }.layer)
        }
        assertEquals(1, Ladders.all.minOf { it.needsRank })
        assertTrue(Ladders.all.maxOf { it.needsRank } <= PursuitRank.MAX)
    }

    @Test
    fun aLaterRegionsLadderOpensAtItsBattleRank() {
        val paldea = Ladders.byId("paldea-gyms")!!
        assertNotNull(Battling.lockReason(ready(strong, gather = 30, id = 201), paldea))
        assertNull(ready(strong, gather = 30, id = 201).startBattle(201, paldea.id, start), "locked by Battle Rank")
        val ranked = ready(strong, gather = 30, battle = PursuitRank.thresholds[paldea.needsRank - 1], id = 201)
        assertNull(Battling.lockReason(ranked, paldea))
        assertNotNull(ranked.startBattle(201, paldea.id, start))
        assertNotNull(Pursuits.places(ready(strong, gather = 30, id = 201), Pursuit.BATTLE).first { it.def.id == paldea.id }.lock)
    }
}
