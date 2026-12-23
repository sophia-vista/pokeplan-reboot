package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertNotEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MissionsTest {
    private fun mon(id: String, species: Int, level: Int): OwnedPokemon =
        Hatching.create(id, HatchOption(species, Dex.defaultForm(species).identifier), OwnedPokemon.PARTY_SIZE, 0L, 60, Random(1)).copy(level = level)

    private val roster = listOf(mon("a", 25, 30), mon("b", 74, 30), mon("c", 10, 30), mon("d", 1, 30))
    private val open = WorldData(xp = 400, clears = mapOf("tiny-woods" to 1))

    @Test
    fun theBoardStaysClosedUntilTheStoryOpensIt() {
        assertTrue(Missions.available(WorldData()).isEmpty())
        assertNull(WorldData().acceptMission("explore-woods-3"))
        assertNotNull(open.acceptMission("explore-woods-3"))
    }

    @Test
    fun rescuesNameRealHatchableSpecies() {
        Missions.all.filter { it.kind == MissionKind.RESCUE }.forEach { assertNotNull(Dex.speciesOrNull(it.rescued!!), it.id) }
        Missions.all.forEach { m -> m.dungeonId?.let { assertTrue(m.floor <= Dungeons.byId(it)!!.floors, m.id) } }
    }

    @Test
    fun aJobIsDoneExactlyWhenTheForecastSays() {
        val trip = Expedition("tiny-woods", startedAt = 0, settledTo = 0)
        val d = open.acceptMission("explore-woods-3")!!.copy(teams = listOf(WorldTeam(1, listOf("a", "b"), trip)))
        val at = assertNotNull(WorldSim.jobsDoneAt(d, roster)["explore-woods-3"])
        assertTrue(at > 0)
        assertTrue(WorldSim.settle(d, roster, at - 1).data.missions.none { it.done }, "not a moment before")
        assertTrue(WorldSim.settle(d, roster, at).data.missions.single().done, "done at the forecast moment")
    }

    @Test
    fun noForecastWithoutATeamInTheRightDungeonOrForBerryJobs() {
        val elsewhere = WorldTeam(1, listOf("a"), Expedition("thunderwave-cave", 0, 0))
        val d = open.acceptMission("explore-woods-3")!!.acceptMission("gather-10")!!.copy(teams = listOf(elsewhere))
        assertTrue(WorldSim.jobsDoneAt(d, roster).isEmpty())
        val home = d.copy(teams = listOf(WorldTeam(1, listOf("a"), Expedition("tiny-woods", 0, 0))))
        assertEquals(setOf("explore-woods-3"), WorldSim.jobsDoneAt(home, roster).keys, "berries depend on the finds, so no forecast")
    }

    @Test
    fun atMostEightJobsAtOnce() {
        var d = DailyBoard.refill(open, 10)
        d.offers.forEach { d = d.acceptMission(it)!! }
        assertEquals(Missions.MAX_ACTIVE, d.missions.size)
        assertNull(d.acceptMission("gather-10"))
        assertNull(d.acceptMission(d.missions.first().id), "already taken")
    }

    @Test
    fun theDailyBoardFillsOnlyEmptyPlacesAndKeepsWhatWasNotTaken() {
        val first = DailyBoard.refill(open, 10)
        assertEquals(DailyBoard.OFFERS, first.offers.size)
        assertEquals(first, DailyBoard.refill(first, 10), "once a day")
        assertEquals(first.offers, DailyBoard.refill(first, 11).offers, "an offer stays until taken or dismissed")
        val after = DailyBoard.refill(first.dismissOffer(first.offers.first()), 11)
        assertEquals(first.offers.drop(1), after.offers.dropLast(1))
        assertNotEquals(first.offers.first(), after.offers.last())
        assertNotNull(DailyBoard.redraw(after, 12))
        assertNull(DailyBoard.redraw(DailyBoard.redraw(after, 12)!!, 12), "one swap a day")
    }

    @Test
    fun everyOfferReadsBackAsAJobWithAReward() {
        var d = open
        repeat(30) { day ->
            d = DailyBoard.refill(d.copy(offers = emptyList()), day + 1L)
            d.offers.forEach { id ->
                val m = assertNotNull(Missions.byId(id), id)
                assertTrue(m.poke > 0 && (m.itemId != null || m.pokemon != null), id)
            }
        }
    }

    @Test
    fun aChainGoesThreeStepsAndTheLastPaysMost() {
        val first = Chains.next(open).first()
        val last = assertNotNull(Missions.byId(Chains.id(WorldLayer.RESCUE, 3)))
        assertEquals(Chains.id(WorldLayer.RESCUE, 1), first.id)
        assertNotNull(last.pokemon)
        assertEquals(3, last.box)
        val done = open.copy(missions = listOf(MissionProgress(last.id, 1, true)))
        val claimed = assertNotNull(done.claimMission(last.id))
        assertEquals(1, claimed.treasure[3])
        assertTrue(claimed.finds.any { it.speciesId == last.pokemon })
    }

    @Test
    fun anExploreJobFinishesWhenTheFloorIsReachedAndPaysOnClaim() {
        val d = open.acceptMission("explore-woods-3")!!.assign(1, listOf("a", "b", "c", "d"))!!.start(1, "tiny-woods", 0L)!!
        val r = WorldSim.settle(d, roster, 12L * 60 * 60 * 1000)
        assertTrue(r.events.any { it == WorldEvent.MissionDone("explore-woods-3") })
        assertTrue(r.data.missions.single().done)
        val poke = r.data.pokeEarned
        val claimed = r.data.claimMission("explore-woods-3")!!
        assertEquals(poke + 40, claimed.pokeEarned)
        assertTrue(claimed.missions.isEmpty())
        assertNull(claimed.acceptMission("explore-woods-3"), "ordinary jobs wait two weeks")
        assertNotNull(claimed.copy(lastSeenAt = claimed.lastSeenAt + 15 * 86_400_000L).acceptMission("explore-woods-3"), "then they are repeatable")
    }

    @Test
    fun aRescueLeavesAFindAndNeverComesBack() {
        val d = open.acceptMission("rescue-vulpix")!!.assign(1, listOf("a", "b", "c", "d"))!!.start(1, "tiny-woods", 0L)!!
        val r = WorldSim.settle(d, roster, 12L * 60 * 60 * 1000).data
        assertTrue(r.finds.any { it.speciesId == 37 })
        val after = r.claimMission("rescue-vulpix")!!
        assertTrue("rescue-vulpix" in after.missionsDone)
        assertNull(after.acceptMission("rescue-vulpix"))
    }

    @Test
    fun collectCountsBerriesAndAJobCanBeAbandoned() {
        val d = open.acceptMission("gather-10")!!.assign(1, listOf("a", "b", "c", "d"))!!.start(1, "tiny-woods", 0L)!!
        val r = WorldSim.settle(d, roster, 12L * 60 * 60 * 1000).data
        assertTrue(r.missions.single().progress >= 10 && r.missions.single().done)
        assertNull(r.abandonMission("gather-10"), "a finished job is claimed, not abandoned")
        assertTrue(open.acceptMission("gather-10")!!.abandonMission("gather-10")!!.missions.isEmpty())
    }
}

class EscortDefeatTest {
    private fun mon(id: String, species: Int, level: Int): OwnedPokemon =
        Hatching.create(id, HatchOption(species, Dex.defaultForm(species).identifier), OwnedPokemon.PARTY_SIZE, 0L, 60, Random(1)).copy(level = level)

    private val roster = listOf(mon("a", 74, 40), mon("b", 74, 40), mon("c", 74, 40), mon("d", 74, 40))
    private val open = WorldData(xp = 400, clears = mapOf("tiny-woods" to 1))
    private val day = 12L * 3_600_000

    @Test
    fun anEscortNeedsACrowd() {
        val small = open.acceptMission("escort-cubone")!!.assign(1, listOf("a", "b"))!!.start(1, "thunderwave-cave", 0L)!!
        assertTrue(WorldSim.settle(small, roster, day * 4).data.missions.single().done.not(), "two Pokémon are not enough")
        val crowd = open.acceptMission("escort-cubone")!!.assign(1, listOf("a", "b", "c"))!!.start(1, "thunderwave-cave", 0L)!!
        assertTrue(WorldSim.settle(crowd, roster, day).data.missions.single().done)
    }

    @Test
    fun aDefeatNeedsPower() {
        val weak = open.acceptMission("defeat-geodude")!!.assign(1, listOf("a"))!!.start(1, "mt-steel", 0L)!!
        val r = WorldSim.settle(weak, roster, day * 8).data
        assertTrue(r.missions.single().done.not(), "one level 40 Pokémon has about 50 power")
        val strong = open.copy(xp = 400).acceptMission("defeat-geodude")!!.assign(1, listOf("a", "b", "c", "d"))!!.start(1, "mt-steel", 0L)!!
        assertTrue(WorldSim.settle(strong, roster, day * 2).data.missions.single().done, "four level 40 Pokémon have 160")
    }

    @Test
    fun aChallengeCountsOnlyForASmallTeam() {
        val duo = open.acceptMission("challenge-woods-duo")!!.copy(teams = listOf(WorldTeam(1, listOf("a", "b"), Expedition("tiny-woods", 0, 0))))
        val crowd = open.acceptMission("challenge-woods-duo")!!.copy(teams = listOf(WorldTeam(1, listOf("a", "b", "c"), Expedition("tiny-woods", 0, 0))))
        val day = 3L * 24 * 3_600_000
        assertTrue(WorldSim.settle(duo, roster, day).data.missions.single().done, "two Pokémon do it")
        assertTrue(WorldSim.settle(crowd, roster, day).data.missions.none { it.done }, "three do not, however far they climb")
        assertNotNull(WorldSim.jobsDoneAt(duo, roster)["challenge-woods-duo"])
        assertNull(WorldSim.jobsDoneAt(crowd, roster)["challenge-woods-duo"], "no forecast for a team that is too big")
    }

    @Test
    fun aStoryRequestIsDoneByTheStoryAndAskedOnlyWhileItsChapterIsClosed() {
        val m = Missions.byId("story-rescue-3")!!
        val ahead = WorldData(xp = 400, clears = mapOf("tiny-woods" to 1))
        assertTrue(Story.opened(ahead, WorldLayer.RESCUE) < m.count, "the test needs chapter ${m.count} closed")
        assertTrue(m.id in Missions.available(ahead).map { it.id })
        val rich = ahead.copy(xp = 100_000, clears = Dungeons.all.associate { it.id to 3 })
        if (Story.opened(rich, WorldLayer.RESCUE) >= m.count) {
            assertTrue(m.id !in Missions.available(rich).map { it.id })
            assertEquals(Missions.BoardState.UNAVAILABLE, Missions.board(rich).first { it.mission.id == m.id }.state)
        }
        assertNull(WorldSim.jobsDoneAt(ahead.acceptMission(m.id)!!.copy(teams = listOf(WorldTeam(1, listOf("a"), Expedition("tiny-woods", 0, 0)))), roster)[m.id], "no floor forecast")
    }

    @Test
    fun anInvestigationCountsOpenedSidePathsOfItsDungeonOnly() {
        val m = Missions.byId("investigate-woods")!!
        val events = mutableListOf<WorldEvent>()
        val accepted = open.acceptMission(m.id)!!
        val elsewhere = Missions.advance(accepted, "thunderwave-cave", 3, 0, 0L, 2, 10.0, events, opened = 5)
        assertEquals(0, elsewhere.missions.single().progress, "another dungeon does not count")
        val one = Missions.advance(accepted, "tiny-woods", 3, 0, 0L, 2, 10.0, events, opened = 1)
        assertEquals(1, one.missions.single().progress)
        assertTrue(!one.missions.single().done)
        val done = Missions.advance(one, "tiny-woods", 4, 0, 0L, 2, 10.0, events, opened = 1)
        assertTrue(done.missions.single().done)
    }

    @Test
    fun everyJobNamesARealDungeonAndAReachableFloorOrCount() {
        Missions.all.forEach { m ->
            when (m.kind) {
                MissionKind.CHALLENGE -> assertTrue(m.count in 1..3 && m.floor in 1..Dungeons.byId(m.dungeonId!!)!!.floors, m.id)
                MissionKind.INVESTIGATION -> assertTrue(m.count in 1..5 && Dungeons.byId(m.dungeonId!!) != null, m.id)
                MissionKind.STORY -> assertTrue(m.count <= Story.chaptersOf(layerOfJob(m)).size && m.once, m.id)
                else -> {}
            }
        }
    }

    private fun layerOfJob(m: MissionDef) = Missions.layerOf(m)
}
