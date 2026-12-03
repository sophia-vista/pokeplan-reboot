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
    fun theGatheringTableWidensWithRankAndUsesExistingItemsOnly() {
        val low = Gathering.table(site, 1)
        val high = Gathering.table(site, 3)
        assertEquals(5, low.size, "berries only at rank 1")
        assertTrue(high.size >= low.size)
        assertTrue(high.all { it.startsWith("berry-") || it in app.pokeplan.core.pokemon.Items.evolutionItems })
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
    fun aStrongTeamBeatsTheLadderAndTheBonusComesOnce() {
        val d = ready(strong, gather = 30, id = 201).startBattle(201, Ladders.kanto.id, start)!!
        val end = WorldSim.settle(d, strong, start + 12 * 3_600_000L).data
        assertEquals(8, end.ladderWins[Ladders.kanto.id], "all eight leaders beaten")
        assertNull(end.team(201)!!.expedition, "the team comes home at the end of the ladder")
        assertTrue(end.battleXp > 0)
        assertTrue(end.pokeEarned > 0)
        assertEquals(8, end.items.values.sum(), "one bonus item per first win")
        assertNull(end.startBattle(201, Ladders.kanto.id, start + 1), "the ladder is done")
    }

    @Test
    fun aWeakTeamLosesSafelyAndKeepsEarlierProgress() {
        val d = ready(weak, gather = 30, id = 201).startBattle(201, Ladders.kanto.id, start)!!
        val end = WorldSim.settle(d, weak, start + 2 * 3_600_000L).data
        assertEquals(0, end.ladderWins[Ladders.kanto.id] ?: 0)
        assertNull(end.team(201)!!.expedition, "a loss sends the team home")
        assertEquals(listOf("w"), end.team(201)!!.members, "the team and its Pokémon are untouched")
        assertTrue(end.journal.any { "lost to Brock" in it.text })
    }

    @Test
    fun gameCornerCreditAppliesToExploringOnly() {
        val d = ready(strong).startGather(101, site.id, start)!!
        assertNull(d.withCredit(101, 60_000, "r1", start))
    }

    @Test
    fun eachPursuitHasItsOwnTeamsAndSlotsGrowWithItsRank() {
        assertEquals(Pursuit.EXPLORE, Pursuit.ofTeam(1))
        assertEquals(Pursuit.GATHER, Pursuit.ofTeam(101))
        assertEquals(Pursuit.BATTLE, Pursuit.ofTeam(203))
        assertEquals(listOf(101), WorldData().slotIds(Pursuit.GATHER))
        assertEquals(listOf(101, 102), WorldData(gatherXp = 120).slotIds(Pursuit.GATHER))
        assertEquals(listOf(201, 202, 203), WorldData(battleXp = 1200).slotIds(Pursuit.BATTLE))
        assertEquals(2, WorldData().slots(Pursuit.EXPLORE).size)
        assertNull(WorldData().assign(102, listOf("a")), "no second Gathering team at rank 1")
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
}
