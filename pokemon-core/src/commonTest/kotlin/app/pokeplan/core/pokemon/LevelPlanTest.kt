package app.pokeplan.core.pokemon

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LevelPlanTest {
    private val growthRates = listOf(290, 35, 25, 1, 147, 341)

    private fun mon(id: String, species: Int, level: Int, party: String? = null) =
        pokemon(species, level = level).copy(id = id, inParty = party != null, partyId = party ?: PartyIds.PLAN)

    private fun byHand(start: OwnedPokemon, target: Int, partner: Int): OwnedPokemon {
        var p = start
        while (p.level < target) p = p.feedRareCandy(partner)
        return p
    }

    @Test
    fun raisingAtOnceIsTheSameAsFeedingOneByOne() {
        val rng = Random(4)
        repeat(400) {
            val level = rng.nextInt(1, 100)
            val start = pokemon(growthRates.random(rng), level = level, nature = Nature.entries.random(rng), friendship = rng.nextInt(0, 256))
                .copy(candyProgress = rng.nextInt(0, 12), totalCandies = rng.nextInt(0, 50), xp = rng.nextInt(0, 20))
            val target = rng.nextInt(level + 1, 101)
            val partner = rng.nextInt(1, 101)
            assertEquals(byHand(start, target, partner), start.raisedTo(target, partner), "${start.species.name} $level to $target beside $partner")
        }
    }

    @Test
    fun aLevelAlreadyReachedChangesNothing() {
        val p = pokemon(25, level = 40).copy(candyProgress = 3)
        assertEquals(p, p.raisedTo(40))
        assertEquals(p, p.raisedTo(12))
        assertEquals(0, p.candiesTo(12))
        val top = pokemon(25, level = 100)
        assertEquals(top, top.raisedTo(130))
        assertEquals(100, pokemon(25, level = 99).raisedTo(130).level)
    }

    @Test
    fun theOnesAlreadyThereAreLeftAloneAndCounted() {
        val all = listOf(mon("low", 25, 10), mon("same", 25, 30), mon("above", 25, 45), mon("other", 25, 5))
        val plan = LevelPlan.of(all, setOf("low", "same", "above", "gone"), 30)
        assertEquals(listOf("low"), plan.raises.map { it.after.id })
        assertEquals(setOf("same", "above"), plan.already.map { it.id }.toSet())
        assertEquals(30, plan.raises.single().after.level)
        assertEquals(plan.raises.single().candies, plan.candies)
    }

    @Test
    fun thePriceIsThatOfRaisingThePartyFirstByHand() {
        val all = listOf(mon("pc", 25, 20), mon("second", 1, 30, PartyIds.CARE), mon("best", 6, 50, PartyIds.PLAN), mon("pc2", 147, 44))
        val target = 60
        val plan = LevelPlan.of(all, all.map { it.id }.toSet(), target)
        val now = all.associateBy { it.id }.toMutableMap()
        listOf("best", "second", "pc2", "pc").forEach { id ->
            while (now.getValue(id).level < target) {
                val partner = PartyBest.level(now.values) ?: now.getValue(id).level
                now[id] = now.getValue(id).feedRareCandy(partner)
            }
        }
        assertEquals(now.values.toSet(), plan.raises.map { it.after }.toSet())
        assertEquals(now.values.sumOf { it.totalCandies }, plan.candies)
    }

    @Test
    fun theOrderOfTheListDoesNotChangeThePrice() {
        val rng = Random(9)
        val all = (1..60).map { mon("p$it", growthRates.random(rng), rng.nextInt(1, 90), if (it <= 6) PartyIds.PLAN else null) }
        val ids = all.map { it.id }.toSet()
        val price = LevelPlan.of(all, ids, 70).candies
        repeat(5) { assertEquals(price, LevelPlan.of(all.shuffled(rng), ids, 70).candies) }
    }

    @Test
    fun aPersonsTeamIsNotThePartysBest() {
        assertNull(PartyBest.level(listOf(mon("pc", 25, 80), mon("friend", 25, 90, PartyIds.person("x")))))
        assertEquals(12, PartyBest.level(listOf(mon("friend", 25, 90, PartyIds.person("x")), mon("mine", 25, 12, PartyIds.MINT))))
    }

    @Test
    fun theHighestLevelIsTheLastOneTheCandiesPayFor() {
        val rng = Random(2)
        repeat(40) {
            val all = (1..12).map { i -> mon("p$i", growthRates.random(rng), rng.nextInt(1, 100), if (i <= 4) PartyIds.PLAN else null).copy(candyProgress = rng.nextInt(0, 6)) }
            val chosen = all.shuffled(rng).take(rng.nextInt(1, 12)).map { it.id }.toSet()
            val candies = rng.nextInt(0, 4_000)
            val prices = (1..100).map { LevelPlan.of(all, chosen, it).candies }
            assertTrue(prices.zipWithNext().all { (a, b) -> b >= a }, "a higher level never costs less: $prices")
            val lowest = all.filter { it.id in chosen }.minOf { it.level }
            val expected = (100 downTo lowest + 1).firstOrNull { prices[it - 1] <= candies }
            assertEquals(expected, LevelPlan.highest(all, chosen, candies))
        }
        assertNull(LevelPlan.highest(listOf(mon("a", 25, 5)), emptySet(), 100))
    }
}
