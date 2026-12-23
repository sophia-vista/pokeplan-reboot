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

    @Test
    fun ribbonsAndMedalsPayOnce() {
        val star = mon("a", 6, 100)
        var data = WorldData()
        var paid = 0
        for (seed in 0L until 200L) {
            val show = Contests.show(data, ContestKind.COOL, star, seed)
            data = Contests.awarded(data, ContestKind.COOL, show)
            paid = data.pokeEarned
        }
        assertEquals(Contests.RANKS.size, Contests.rank(data, ContestKind.COOL))
        assertEquals(1100, paid)
        val gold = Pokeathlon.awarded(WorldData(), Pokeathlon.MARKS.last())
        assertEquals(1400, gold.pokeEarned)
        assertEquals(gold, Pokeathlon.awarded(gold, Pokeathlon.MARKS.last()))
    }
}
