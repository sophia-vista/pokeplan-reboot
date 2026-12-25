package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.Gender
import app.pokeplan.core.pokemon.ItemEffects
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.Nature
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.Stat
import app.pokeplan.core.pokemon.StatSpread
import kotlin.test.Test
import kotlin.test.assertEquals

class GrowthTest {
    private val p = OwnedPokemon(
        id = "a", speciesId = 25, formIdentifier = "pikachu", nickname = "Pikachu", nature = Nature.HARDY,
        ability = Dex.defaultForm(25).abilities.first(), gender = Gender.MALE, ivs = StatSpread.ZERO, level = 20,
        inParty = false, caughtAtMillis = 0,
    )

    @Test
    fun aFeatherGivesOneEv() {
        assertEquals(1, ItemEffects.useFeather(p, "muscle-wing").evs[Stat.ATTACK])
    }

    @Test
    fun aPowerItemTrainsEveryFiveFloorsAndKeepsTheRest() {
        val held = p.withHeldItem("power-anklet")
        val (first, a) = Growth.climbed(WorldData(), held, 7)
        val (second, b) = Growth.climbed(first, a, 3)
        assertEquals(1, a.evs[Stat.SPEED])
        assertEquals(2, b.evs[Stat.SPEED])
        assertEquals(0, second.growth.getValue("a").powerFloors)
        assertEquals(0, Growth.climbed(WorldData(), p, 50).second.evs.total)
    }

    @Test
    fun aMoveIsMasteredAfterAHundredFloorsAndAddsACappedShare() {
        val (almost, _) = Growth.climbed(WorldData(), p, 99)
        assertEquals(emptySet(), Growth.mastered(almost.growth["a"], p))
        assertEquals(1.0, almost.boost(listOf(p)))
        val (done, _) = Growth.climbed(almost, p, 1)
        assertEquals(p.activeMoves.size, Growth.mastered(done.growth["a"], p).size)
        assertEquals(1.0 + Growth.MASTERY_CAP_PERCENT / 100.0, done.boost(listOf(p)), 1e-9)
    }

    @Test
    fun researchReadsWhatIsAlreadyKept() {
        val tasks = SpeciesResearch.of(25, WorldData(discovered = setOf(25)), listOf(p.copy(level = 50, isShiny = true)))
        assertEquals(listOf(true, true, false, true), tasks.map { it.done })
    }

    @Test
    fun everyNewItemHasAName() {
        (Items.feathers.keys + Items.powerItems.keys).forEach { assertEquals(true, Items.get(it) != null, it) }
    }
}
