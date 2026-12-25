package app.pokeplan.core.pokemon

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GrowthTest {

    @Test
    fun everyGrowthRateHasItsOwnPrice() {
        val expected = mapOf(290 to 60, 35 to 80, 25 to 100, 1 to 106, 147 to 125, 341 to 164)
        expected.forEach { (id, percent) -> assertEquals(percent, Dex.species(id).growthPercent, Dex.species(id).name) }
        assertEquals(listOf(20, 27, 34, 36, 43, 56), listOf(60, 80, 100, 106, 125, 164).map { CandyRules.candiesNeeded(99, 99, it) })
        assertEquals(listOf(1, 1, 2, 2, 2, 3), listOf(60, 80, 100, 106, 125, 164).map { CandyRules.candiesNeeded(1, 1, it) })
    }

    @Test
    fun feedingFollowsTheSpecies() {
        val slow = pokemon(147, level = 30)
        assertEquals(6, slow.candiesNeeded())
        assertEquals(30, (1..5).fold(slow) { p, _ -> p.feedRareCandy() }.level)
        assertEquals(31, (1..6).fold(slow) { p, _ -> p.feedRareCandy() }.level)
    }

    @Test
    fun progressPastANewLowerPriceLevelsAtTheNextCandy() {
        val fed = pokemon(35, level = 99).copy(candyProgress = 33).feedRareCandy()
        assertEquals(100, fed.level)
        assertEquals(0, fed.candyProgress)
    }

    @Test
    fun aRareCandyGivesOneLevelAndKeepsTheProgress() {
        val p = pokemon(Ids.PIKACHU, level = 30).copy(candyProgress = 3, totalCandies = 40)
        val up = ItemEffects.apply(p, ItemUse.Plain(Items.LEVEL_CANDY))!!
        assertEquals(31, up.level)
        assertEquals(3, up.candyProgress)
        assertEquals(40, up.totalCandies)
        assertNull(ItemEffects.apply(pokemon(Ids.PIKACHU, level = 100), ItemUse.Plain(Items.LEVEL_CANDY)))
        assertEquals("Rare Candy", Items.name(Items.LEVEL_CANDY))
        assertEquals("Exp. Candy", Items.name(Items.RARE_CANDY))
    }

    @Test
    fun aNewPokemonStartsAtItsSpeciesFriendship() {
        fun hatched(id: Int) = Hatching.create("h", HatchOption(id, Dex.defaultForm(id).identifier), 0, 0L, 25, Random(1)).friendship
        assertEquals(70, hatched(Ids.PIKACHU))
        assertEquals(140, hatched(35))
        assertEquals(0, hatched(491))
    }
}
