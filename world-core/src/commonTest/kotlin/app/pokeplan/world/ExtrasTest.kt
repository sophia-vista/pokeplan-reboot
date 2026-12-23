package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExtrasTest {
    private fun mon(id: String, species: Int, level: Int = 50, held: String? = null, tera: PokemonType? = null): OwnedPokemon =
        Hatching.create(id, HatchOption(species, Dex.defaultForm(species).identifier), OwnedPokemon.PARTY_SIZE, 0L, 60, Random(1)).copy(level = level, heldItem = held, teraType = tera)

    private val fire = setOf(PokemonType.FIRE)

    @Test
    fun megaComesBeforeZMoveAndTeraAndNoneLowersPower() {
        val charizard = mon("a", 6, held = Items.megaStone("charizard-mega-y"))
        val pikachu = mon("b", 25, held = "electrium-z")
        val change = BattleIdentity.transformation(listOf(pikachu, charizard), emptySet())
        assertEquals("a", change?.member?.id)
        assertEquals(BattleIdentity.Change.MEGA, change?.change)
        for (team in listOf(listOf(charizard), listOf(pikachu), listOf(mon("c", 143, held = Items.TERA_ORB, tera = PokemonType.FIRE)))) {
            assertTrue((BattleIdentity.transformation(team, fire)?.bonus ?: 0.0) >= 0.0)
            assertTrue(Pursuits.power(team, fire) >= WorldSim.power(team, Pursuits.favouring(fire)))
        }
    }

    @Test
    fun teraNeedsTheOrbAndCountsItsType() {
        val without = mon("a", 143, tera = PokemonType.FIRE)
        val with = without.copy(heldItem = Items.TERA_ORB)
        assertNull(BattleIdentity.transformation(listOf(without), fire))
        assertEquals(50 * BattleIdentity.FAVORED_TYPE_FACTOR, BattleIdentity.transformation(listOf(with), fire)?.bonus)
    }

    @Test
    fun boxesGiveFossilsAndCrystalsOnlyFromSilverUp() {
        assertTrue((0 until 200).all { Fossils.fromBox(1, { 0 }, Random(it)).isEmpty() })
        val gold = (0 until 500).flatMap { Fossils.fromBox(3, { 0 }, Random(it)) }
        assertTrue(gold.any { it in Items.fossils } && gold.any { it in Items.zCrystals })
    }

    @Test
    fun aMealPaysItsFloorsOnceAndGoesWithTheNextTrip() {
        val roster = listOf(mon("a", 1), mon("b", 25))
        var data = WorldData(meals = setOf(1)).assign(1, roster.map { it.id })!!
        data = data.start(1, "tiny-woods", 0)!!
        assertEquals(Cooking.MEAL_FLOORS, data.team(1)?.expedition?.mealFloors)
        assertTrue(1 !in data.meals)
        var eaten = 0
        for (hour in 1..200) {
            if (data.team(1)?.expedition == null) data = data.start(1, "tiny-woods", hour * 3_600_000L) ?: data
            val report = WorldSim.settle(data, roster, hour * 3_600_000L + 1)
            data = report.data
            eaten += report.mealFloors["a"] ?: 0
        }
        assertEquals(Cooking.MEAL_FLOORS, eaten)
    }

    @Test
    fun aRaidNeedsThePowerTakesTheFreeTeamsAndPaysAFirstWinOnce() {
        val strong = (1..4).map { mon("s$it", 149, 100) }
        val weak = listOf(mon("w", 10, 5))
        assertNull(Raids.start(WorldData().assign(1, listOf("w"))!!, weak, WorldLayer.KANTO, 0))
        val ready = WorldData().assign(1, strong.map { it.id })!!
        val fighting = assertNotNull(Raids.start(ready, strong, WorldLayer.RESCUE, 0))
        assertNull(fighting.start(1, "tiny-woods", 1))
        assertNull(Raids.claim(fighting, Raids.MILLIS - 1))
        val (won, first) = assertNotNull(Raids.claim(fighting, Raids.MILLIS))
        assertEquals(Raids.FIRST_POKE, first.poke)
        assertEquals(1, won.finds.size)
        assertEquals(1, won.treasure[3])
        val again = assertNotNull(Raids.start(won, strong, WorldLayer.RESCUE, Raids.MILLIS))
        val (later, second) = assertNotNull(Raids.claim(again, Raids.MILLIS * 2))
        assertEquals(Raids.LATER_POKE, second.poke)
        assertEquals(1, later.finds.size)
        assertEquals(1, won.raidWins[WorldLayer.RESCUE.id])
        assertEquals(2, later.raidWins[WorldLayer.RESCUE.id])
    }

    private fun contest(data: WorldData, p: app.pokeplan.core.pokemon.OwnedPokemon, seed: Long): ContestShow {
        var show = Contests.start(data, ContestKind.COOL, p.id, seed)
        while (!show.over) show = Contests.play(show, ContestKind.COOL, p, show.turns.size % maxOf(1, p.activeMoves.size))
        return show
    }

    @Test
    fun aRibbonBelongsToThePokemonAndEachRankPaysOnce() {
        val star = mon("a", 6, 100)
        var data = WorldData()
        for (seed in 0L until 200L) data = Contests.awarded(data, ContestKind.COOL, star.id, contest(data, star, seed))
        assertEquals(Contests.RANKS.size, Contests.rank(data, ContestKind.COOL, star.id))
        assertEquals(1_000 + 2_200, data.pokeEarned)
        assertEquals(1, data.items[app.pokeplan.core.pokemon.Items.RARE_CANDY])
        assertEquals(0, Contests.rank(data, ContestKind.COOL, "another"))
        assertEquals(Honours.SET_BONUS, data.honours[star.id]!!.bonus)
        assertNotNull(data.pickTitle(star.id, "Cool Master"))
        assertNull(data.pickTitle(star.id, "Tower 50"))
    }

    @Test
    fun aCoursePaysEachTeamMarkOnceAndGivesEachPokemonAMedal() {
        val team = listOf(mon("a", 6, 100), mon("b", 9, 100), mon("c", 3, 100))
        val best = Pokeathlon.run(Course.SPEED, team, 1.0, 1L)
        val own = Pokeathlon.run(Course.SPEED, team, Pokeathlon.ON_THEIR_OWN, 1L)
        assertTrue(best.total > own.total)
        val data = Pokeathlon.awarded(WorldData(), Course.SPEED, team, best)
        assertEquals(data.pokeEarned, Pokeathlon.awarded(data, Course.SPEED, team, best).pokeEarned)
        assertTrue(data.honours.values.all { (it.medals[Course.SPEED.name] ?: 0) > 0 })
    }

    @Test
    fun theSameMoveTwiceLosesHearts() {
        val star = mon("a", 6, 100)
        val first = Contests.play(Contests.start(WorldData(), ContestKind.COOL, star.id, 3L), ContestKind.COOL, star, 0)
        assertTrue(Contests.repeats(first, star.activeMoves[0]))
    }

    @Test
    fun setBonusStopsAtTenPercent() {
        val all = Honours(
            ribbons = ContestKind.entries.associate { it.name to Contests.RANKS.size }, medals = Course.entries.associate { it.name to 3 },
            tower = 50, clears = Honours.EXPLORER_CLEARS,
        )
        assertEquals(8, all.sets)
        assertEquals(Honours.MAX_BONUS, all.bonus)
    }
}
