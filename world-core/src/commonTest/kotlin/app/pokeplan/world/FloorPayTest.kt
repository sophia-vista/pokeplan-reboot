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

class FloorPayTest {
    private val hour = 3_600_000L

    private fun mon(id: String, species: Int, level: Int): OwnedPokemon =
        Hatching.create(id, HatchOption(species, Dex.defaultForm(species).identifier), OwnedPokemon.PARTY_SIZE, 0L, 60, Random(1)).copy(level = level)

    private val strong = listOf(25, 74, 25, 74).mapIndexed { i, s -> mon("m$i", s, 100) }

    private class Week(val poke: Int, val xp: Int, val finds: Int, val boxes: Int, val training: Int)

    private fun week(id: String, weeks: Int = 1, start: WorldData = WorldData(xp = 1_000_000, clears = Dungeons.all.associate { it.id to 1 }), caught: Set<Int> = emptySet()): Week {
        var data = start.assign(1, strong.map { it.id })!!.start(1, id, 0L)!!
        var finds = 0
        var training = 0
        for (h in 1..24 * 7 * weeks) {
            val r = WorldSim.settle(data, strong, h * hour, caught)
            data = r.data.copy(finds = emptyList(), journal = emptyList())
            finds += r.events.count { it is WorldEvent.Found }
            training += r.training["m0"] ?: 0
        }
        return Week(data.pokeEarned, data.xp - 1_000_000, finds, data.treasure.values.sum(), training)
    }

    @Test
    fun anHourAtAHarderRankPaysMoreInEveryRegion() {
        WorldLayer.entries.forEach { layer ->
            val hourly = Dungeons.of(layer).groupBy { it.needs }.toList().sortedBy { it.first.ordinal }.map { (rank, places) -> rank to places.maxOf { FloorPay.pokePerHour(it) } }
            hourly.zipWithNext { a, b -> assertTrue(b.second > a.second, "$layer ${a.first} to ${b.first}") }
        }
    }

    @Test
    fun aStrongTeamEarnsMoreInTheLastDungeonThanInTheFirst() {
        val forest = week("viridian-forest")
        val road = week("victory-road")
        val cave = week("cerulean-cave")
        assertTrue(cave.poke > forest.poke * 2 && cave.poke > road.poke, "forest ${forest.poke}, road ${road.poke}, cave ${cave.poke}")
        assertTrue(cave.xp > forest.xp * 2, "forest ${forest.xp}, cave ${cave.xp}")
        assertTrue(cave.boxes > forest.boxes, "forest ${forest.boxes}, cave ${cave.boxes}")
        assertTrue(cave.training >= forest.training * 9 / 10, "a member learns about as much in an hour anywhere: forest ${forest.training}, cave ${cave.training}")
    }

    @Test
    fun hardPlacesRaisePokeAndDoNotFloodTheBag() {
        val forest = Dungeons.byId("viridian-forest")!!
        fun boxesAnHour(d: DungeonDef) = FloorPay.boxes(d) / FloorPay.hours(d)
        fun itemsAnHour(d: DungeonDef) = FloorPay.hauled(d, 3) / FloorPay.hours(d)
        Dungeons.all.forEach { d ->
            assertTrue(boxesAnHour(d) in boxesAnHour(forest)..boxesAnHour(forest) * 1.31, "${d.id} boxes ${boxesAnHour(d)}")
            assertTrue(itemsAnHour(d) <= itemsAnHour(forest), "${d.id} items ${itemsAnHour(d)}")
            assertTrue(FloorPay.hauled(d, 1) in 1..3, "${d.id} haul ${FloorPay.hauled(d, 1)}")
        }
        val cave = Dungeons.byId("cerulean-cave")!!
        assertTrue(FloorPay.hauled(cave, 3) > FloorPay.hauled(forest, 3), "a longer haul still brings more")
        assertTrue(FloorPay.haul(cave) > FloorPay.haul(forest) * 2, "Gathering XP keeps following time")
    }

    @Test
    fun theBestPlaceForATeamIsTheBestPaidOneItCanClear() {
        val open = WorldData(xp = 1_000_000, clears = Dungeons.all.associate { it.id to 1 })
        val best = Dungeons.byId(open.bestPlace(Pursuit.EXPLORE, strong)!!)!!
        assertEquals(ExplorerRank.DIAMOND, best.needs)
        val weak = strong.map { it.copy(level = 12) }
        val modest = Dungeons.byId(open.bestPlace(Pursuit.EXPLORE, weak)!!)!!
        assertTrue(modest.needs < ExplorerRank.GOLD)
        assertEquals(modest.floors, Outcomes.clearsUpTo(open.power(weak, modest), modest))
    }

    @Test
    fun findsComeByTimeSoNoPlaceIsAFindFarm() {
        val forest = week("viridian-forest", weeks = 8).finds / 56.0
        val cave = week("cerulean-cave", weeks = 8).finds / 56.0
        assertTrue(forest in 0.8..2.0, "forest $forest a day")
        assertTrue(cave in 0.8..2.0, "cave $cave a day")
    }

    @Test
    fun everyBonusTogetherStillFindsAboutThreeADay() {
        val most = FindPace.SCOUTING_PERCENT * (WorldSkill.MAX_LEVEL + AbilityPerks.MAX_BONUS) + FindPace.SKY_GUARDIAN_PERCENT + FindPace.BREW_PERCENT + FindPace.CURIOUS_PERCENT + 20
        assertTrue(FindPace.chance(24 * hour, most) in 2.0..3.2)
        assertEquals(FindPace.PER_DAY, FindPace.chance(24 * hour, 0), 1e-9)
    }

    @Test
    fun trainingAddsUpTheSameHoweverATripIsSplit() {
        for (seconds in listOf(1800, 2880, 4320, 5400, 14_400)) {
            val whole = FloorPay.training(seconds, 0, 97)
            assertEquals(whole, (0 until 97).sumOf { FloorPay.training(seconds, it, 1) })
            assertEquals(whole, FloorPay.training(seconds, 0, 40) + FloorPay.training(seconds, 40, 57))
        }
        assertEquals(1, FloorPay.training(1800, 0, 1))
        assertEquals(8, FloorPay.training(14_400, 0, 1))
    }

    private fun speciesFound(caught: Set<Int>, data: WorldData = WorldData()): Map<Int, Int> {
        var d = data.assign(1, strong.map { it.id })!!.start(1, "viridian-forest", 0L)!!
        val out = mutableMapOf<Int, Int>()
        for (h in 1..24 * 240) {
            val r = WorldSim.settle(d, strong, h * hour, caught)
            d = r.data.copy(finds = emptyList(), journal = emptyList())
            r.events.filterIsInstance<WorldEvent.Found>().forEach { out[it.speciesId] = (out[it.speciesId] ?: 0) + 1 }
        }
        return out
    }

    @Test
    fun aPokemonYouLackTurnsUpFarMoreOftenAndALookoutHelpsMore() {
        val forest = Dungeons.finds(Dungeons.byId("viridian-forest")!!).toSet()
        val all = speciesFound(forest)
        val lacking = speciesFound(forest - PIKACHU)
        val watched = speciesFound(forest - PIKACHU, WorldData(lookouts = mapOf(WorldLayer.KANTO.id to Lookouts.MAX_LEVEL)))
        fun share(m: Map<Int, Int>) = (m[PIKACHU] ?: 0) / m.values.sum().toDouble()
        assertTrue(share(lacking) > share(all) * 3, "caught ${share(all)}, missing ${share(lacking)}")
        assertTrue(share(watched) > share(lacking), "missing ${share(lacking)}, with a Lookout ${share(watched)}")
    }

    @Test
    fun aFindThatWaitsIsNoLongerMissing() {
        val forest = Dungeons.finds(Dungeons.byId("viridian-forest")!!).toSet()
        val waiting = List(1) { Find(PIKACHU, "viridian-forest", 5, 0L) }
        var d = WorldData(finds = waiting).assign(1, strong.map { it.id })!!.start(1, "viridian-forest", 0L)!!
        var pikachu = 0
        var total = 0
        for (h in 1..24 * 240) {
            val r = WorldSim.settle(d, strong, h * hour, forest - PIKACHU)
            d = r.data.copy(finds = waiting, journal = emptyList())
            r.events.filterIsInstance<WorldEvent.Found>().forEach { total++; if (it.speciesId == PIKACHU) pikachu++ }
        }
        assertTrue(pikachu * 10 < total, "$pikachu of $total")
    }

    @Test
    fun aLookoutCostsMoreEachLevelAndStopsAtTheTop() {
        var d = WorldData()
        assertNull(Lookouts.build(d, WorldLayer.KANTO, Lookouts.COSTS.first() - 1))
        repeat(Lookouts.MAX_LEVEL) { level ->
            assertEquals(Lookouts.COSTS[level], Lookouts.cost(d, WorldLayer.KANTO))
            assertTrue(Lookouts.weight(level + 1) > Lookouts.weight(level))
            d = assertNotNull(Lookouts.build(d, WorldLayer.KANTO, 1_000_000))
        }
        assertNull(Lookouts.cost(d, WorldLayer.KANTO))
        assertNull(Lookouts.build(d, WorldLayer.KANTO, 1_000_000))
        assertEquals(0, Lookouts.level(d, WorldLayer.JOHTO))
    }

    private companion object { const val PIKACHU = 25 }
}
