package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlinx.serialization.json.Json
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorldRegionsTest {
    private val rich = 10_000_000
    private val everyone = (1..400).toSet()

    private fun mon(id: String, species: Int, level: Int, form: String = Dex.defaultForm(species).identifier): OwnedPokemon =
        Hatching.create(id, HatchOption(species, form), 6, 0L, 60, Random(1)).copy(level = level)

    private fun fresh() = WorldData(regions = WorldRegions.starting)

    private fun WorldData.faced(layer: WorldLayer) =
        if (layer == WorldLayer.EXPLORERS) copy(guardianDone = true) else copy(layersDone = layersDone + layer.id)

    private fun top(data: WorldData) = data.copy(xp = ExplorerRank.DIAMOND.points)

    @Test
    fun aSaveFromBeforeKeepsEveryRegionOpenWithItsOwnNumbers() {
        val old = Json.decodeFromString(WorldData.serializer(), """{"xp":70000}""")
        assertNull(old.regions)
        WorldLayer.entries.forEach { assertTrue(WorldRegions.isOpen(old, it)) }
        assertEquals(0, WorldRegions.rights(old.faced(WorldLayer.KANTO)))
        Dungeons.all.forEach { assertEquals(it, old.here(it)) }
        assertEquals(WorldLayer.entries.toSet(), DailyBoard.dungeons(old).map { it.layer }.toSet())
    }

    @Test
    fun aNewWorldOpensWithTwoRegionsAndNothingElseCanBeEntered() {
        val roster = listOf(mon("a", 25, 100))
        val data = top(fresh()).assign(1, listOf("a"))!!
        assertEquals(WorldRegions.START, WorldRegions.open(data))
        for (layer in WorldRegions.closed(data)) {
            val first = Dungeons.of(layer).first()
            assertNull(data.start(1, first.id, 0))
            assertEquals(listOf("${layer.label} is not open yet."), WorldGuide.lockReasons(data, first))
            assertNull(Raids.start(data, roster, layer, 0))
            Ladders.all.filter { it.layer == layer }.forEach { assertNotNull(Battling.lockReason(data.copy(battleXp = 100_000), it)) }
            assertTrue(WorldGuide.nextStep(data, layer).title.startsWith("Open "))
        }
        assertTrue(DailyBoard.dungeons(data).all { it.layer in WorldRegions.START })
        assertTrue(Missions.available(data).all { it.dungeonId == null || Missions.layerOf(it) in WorldRegions.START })
        assertTrue(Dungeons.byId(data.bestPlace(Pursuit.EXPLORE, roster)!!)!!.layer in WorldRegions.START)
        assertNull(Battling.lockReason(data, Tower.ladder))
    }

    @Test
    fun eachGuardianOpensOneRegionAndBothPricesAreAsked() {
        val none = fresh().copy(discovered = everyone)
        val pick = WorldRegions.offers(none, emptyList()).first()
        assertNull(WorldRegions.unlock(none, emptyList(), pick, rich), "no Guardian faced yet")
        val faced = none.faced(WorldLayer.RESCUE)
        assertNull(WorldRegions.unlock(faced, emptyList(), pick, WorldRegions.POKE_STEP - 1))
        assertNull(WorldRegions.unlock(faced.copy(discovered = (1 until WorldRegions.MET_STEP).toSet()), emptyList(), pick, rich))
        val second = WorldRegions.closed(faced).last()
        assertFalse(second in WorldRegions.offers(faced, emptyList()))
        assertNull(WorldRegions.unlock(faced, emptyList(), second, rich), "only an offered region opens")
        val opened = assertNotNull(WorldRegions.unlock(faced, emptyList(), pick, WorldRegions.POKE_STEP))
        assertTrue(WorldRegions.isOpen(opened, pick))
        assertEquals(1, WorldRegions.step(opened, pick))
        assertNull(WorldRegions.unlock(opened, emptyList(), WorldRegions.offers(opened, emptyList()).first(), rich), "one Guardian, one region")
        assertEquals(RegionPrice(2 * WorldRegions.POKE_STEP, 2 * WorldRegions.MET_STEP), WorldRegions.price(opened))
        assertNull(WorldRegions.unlock(faced, emptyList(), WorldLayer.KANTO, rich), "an open region is never paid for")
    }

    @Test
    fun everyRegionOpensInTheEndWhateverIsPicked() {
        for (seed in 1..40) {
            val dice = Random(seed)
            var data = fresh().copy(discovered = everyone)
            while (WorldRegions.closed(data).isNotEmpty()) {
                val next = WorldRegions.open(data).filterNot { data.layerDone(it) }.random(dice)
                data = data.faced(next)
                data = assertNotNull(WorldRegions.unlock(data, emptyList(), WorldRegions.offers(data, emptyList()).random(dice), rich))
            }
            assertEquals(WorldLayer.entries.toSet(), WorldRegions.open(data).toSet())
        }
    }

    @Test
    fun theOpenRegionsAlwaysHoldEnoughSpeciesForTheNextPrice() {
        val later = WorldLayer.entries - WorldRegions.START.toSet()
        val species = WorldLayer.entries.associateWith { l -> Dungeons.of(l).flatMap { Dungeons.finds(it) }.toSet() }
        for (mask in 0 until (1 shl later.size) - 1) {
            val open = WorldRegions.START + later.filterIndexed { i, _ -> mask shr i and 1 == 1 }
            val price = WorldRegions.MET_STEP * (open.size - WorldRegions.START.size + 1)
            assertTrue(open.flatMap { species.getValue(it) }.toSet().size >= price, "$open")
        }
    }

    @Test
    fun aRegionWhereATrialWaitsIsOfferedFirst() {
        val waiting = mapOf(
            WorldLayer.HISUI to mon("w", 234, 60), WorldLayer.PALDEA to mon("p", 57, 60), WorldLayer.GALAR to mon("g", 562, 60, "yamask-galar"),
            WorldLayer.HOENN to mon("h", 290, 60),
        )
        for ((layer, p) in waiting) {
            assertTrue(EvolutionTrialSites.open(p, emptySet()).any { (_, site) -> Dungeons.byId(site.dungeonId)?.layer == layer }, "$layer")
            assertEquals(layer, WorldRegions.offers(fresh(), listOf(p)).first())
        }
        assertFalse(WorldLayer.HISUI in WorldRegions.offers(fresh(), listOf(waiting.getValue(WorldLayer.HISUI).copy(heldItem = Items.EVERSTONE))))
    }

    @Test
    fun eachRegionOpenedIsAStepUp() {
        val order = WorldRegions.starting + (WorldLayer.entries.map { it.id } - WorldRegions.starting.toSet())
        val data = WorldData(regions = order)
        val steps = order.map { WorldLayer.byId(it)!! }.drop(WorldRegions.START.size - 1).map { data.here(Dungeons.of(it).first { d -> d.guardian }) }
        steps.zipWithNext { a, b ->
            assertTrue(Outcomes.required(b, b.floors) > Outcomes.required(a, a.floors), "${b.name} asks more than ${a.name}")
            assertTrue(FloorPay.pokePerHour(b) > FloorPay.pokePerHour(a), "${b.name} pays more than ${a.name}")
        }
        val start = data.here(Dungeons.byId("viridian-forest")!!)
        assertEquals(start.floors, Outcomes.clearsUpTo(1.0, start), "the first region never stops a new player")
        val last = data.here(Dungeons.of(WorldLayer.byId(order.last())!!).first { it.needs == ExplorerRank.NORMAL })
        assertTrue(Outcomes.required(last, last.floors) > Outcomes.required(start, start.floors))
        assertTrue(Outcomes.clearsUpTo(1.0, last) < last.floors, "later regions ask for strength from their first place")
    }

    @Test
    fun aRestartStartsTheClimbAgainAndKeepsTheRest() {
        val played = WorldData(
            xp = 90_000, gatherXp = 2_000, battleXp = 3_000, clears = mapOf("tiny-woods" to 9, "tin-tower" to 3), deepest = mapOf("tiny-woods" to 5),
            guardianDone = true, guardianGranted = true, layersDone = setOf("rescue", "kanto", "johto"), ladderWins = mapOf("kanto" to 4), ladderBest = mapOf("kanto" to 9),
            legends = setOf("kanto-mewtwo"), legendClears = mapOf("kanto-mewtwo" to 1), milestonesPaid = setOf("tiny-woods:5"), researchClaimed = setOf(3), missionsDone = setOf("x"),
            finds = listOf(Find(25, "tiny-woods", 1, 5)), treasure = mapOf(3 to 2), discovered = setOf(25, 74), skillXp = mapOf("SCOUTING" to 900), facilities = mapOf("CAMP" to 5),
            lookouts = mapOf("kanto" to 2), evolutionTrials = setOf("t"), ribbons = mapOf("COOL" to 4), honours = mapOf("a" to Honours(clears = 25)), raidsWon = setOf("kanto"),
            storyFlags = setOf("f"), episodesDone = setOf("intro:1"), scenesDone = setOf("s"), presets = listOf(TeamPreset("Best", listOf("a"))),
            teams = (1..8).map { WorldTeam(it, listOf("m$it"), Expedition("tiny-woods", 0, 0)) } + WorldTeam(105, listOf("g")),
            missions = listOf(MissionProgress("done", done = true), MissionProgress("open")), rescue = RescueState(floor = 40),
        )
        val again = WorldRegions.restarted(played)
        assertEquals(WorldRegions.starting, again.regions)
        assertEquals(ExplorerRank.NORMAL, again.rank)
        assertTrue(again.clears.isEmpty() && again.deepest.isEmpty() && again.layersDone.isEmpty() && !again.guardianDone)
        assertEquals(0, again.gatherXp + again.battleXp)
        assertEquals((1..4).toList(), again.teams.filter { it.members.isNotEmpty() }.map { it.id })
        assertTrue(again.teams.all { it.expedition == null && it.last.isEmpty() })
        assertEquals(listOf("done"), again.missions.map { it.id })
        val kept = again.copy(
            xp = played.xp, gatherXp = played.gatherXp, battleXp = played.battleXp, clears = played.clears, deepest = played.deepest, guardianDone = true, layersDone = played.layersDone,
            ladderWins = played.ladderWins, legendClears = played.legendClears, missions = played.missions, teams = played.teams, seenRank = played.seenRank, regions = null,
        )
        assertEquals(played, kept, "everything else is as it was")
    }

    @Test
    fun aRestartDuringARaidOrALairLeavesNoOneOnATeamThatIsLocked() {
        val teams = listOf(1, 2, 7, 101, 201).map { WorldTeam(it, listOf("m$it")) }
        val top = WorldData(xp = 90_000, gatherXp = 2_000, battleXp = 2_000, teams = teams)
        val raid = WorldRegions.restarted(top.copy(raid = RaidRun(WorldLayer.KANTO.id, 0, teams.map { it.id })))
        assertEquals(teams.size, raid.assigned.size, "the raid goes on")
        assertEquals(setOf("m1", "m2"), Raids.claim(raid, Raids.MILLIS)!!.first.assigned)
        val lair = WorldRegions.restarted(top.copy(lair = RaidRun("lair", 0, listOf(7))))
        assertEquals(setOf("m1", "m2", "m7"), lair.assigned)
        assertEquals(setOf("m1", "m2"), MaxLair.claim(lair, MaxLair.MILLIS)!!.assigned)
        assertEquals(top, WorldRegions.housed(top), "a save with every region open is left alone")
    }

    @Test
    fun aMilestonePaidBeforeARestartIsNotPaidAgain() {
        val roster = List(4) { mon("m$it", 25, 100) }
        fun run(data: WorldData) = WorldSim.settle(data.assign(1, roster.map { it.id })!!.start(1, "tiny-woods", 0)!!, roster, 24 * 3_600_000L)
        val first = run(fresh())
        assertTrue(first.events.any { it is WorldEvent.Milestone })
        val second = run(WorldRegions.restarted(first.data))
        assertTrue(second.events.none { it is WorldEvent.Milestone })
        assertTrue(second.events.any { it is WorldEvent.Cleared })
    }

    @Test
    fun aRegionThatOpensPlaysItsArrival() {
        val data = WorldMoments.adopted(fresh().copy(discovered = everyone, episodesDone = setOf(WorldMoments.INTRO_KEY)).faced(WorldLayer.RESCUE))
        assertTrue(WorldMoments.pending(data).none { it is WorldMoment.ChapterOpened })
        val pick = WorldRegions.offers(data, emptyList()).first()
        val opened = WorldRegions.unlock(data, emptyList(), pick, rich)!!
        assertEquals(listOf(pick), WorldMoments.pending(opened).filterIsInstance<WorldMoment.ChapterOpened>().map { it.layer })
    }
}
