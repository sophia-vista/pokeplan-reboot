package app.pokeplan.core.life

import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.dex.Region
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.PerkBucket
import app.pokeplan.core.pokemon.Perks
import app.pokeplan.core.reward.AchievementEvent
import app.pokeplan.core.reward.PlayerState
import app.pokeplan.core.reward.Reward
import app.pokeplan.core.reward.RewardEngine
import app.pokeplan.core.reward.RewardFocus
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import app.pokeplan.core.reward.achievement

class MethodsTest {
    @Test
    fun everyLifeModuleHasAFirstMethodAndCareHasThree() {
        assertEquals(LifeModule.entries.toList(), PokemonMethod.entries.map { it.module }.distinct())
        assertEquals(PokemonMethod.MYSTERY_GIFT, PokemonMethod.of(LifeModule.PLAN))
        assertEquals(listOf(PokemonMethod.HONEY_TREE, PokemonMethod.HOT_SPRING, PokemonMethod.DREAM_WORLD), PokemonMethod.entries.filter { it.module == LifeModule.CARE })
        assertEquals(PokemonMethod.HONEY_TREE, PokemonMethod.of(LifeModule.CARE))
    }

    @Test
    fun progressPastFiveWaitingIsHeldAndNotLost() {
        val m = PokemonMethod.HONEY_TREE
        assertEquals(Methods.Step(1, 1), Methods.advance(m, 2, 2, waiting = 0))
        val full = Methods.advance(m, 2, 7, waiting = Methods.MAX_WAITING)
        assertEquals(Methods.Step(9, 0), full)
        assertEquals(Methods.Step(6, 1), Methods.advance(m, full.progress, 0, waiting = Methods.MAX_WAITING - 1))
    }

    @Test
    fun oneImportBringsAtMostOnePokemonHoweverManyRowsItHas() {
        val m = PokemonMethod.GIMMIGHOUL_COINS
        assertEquals(Methods.Step(m.needed - 1, 1), Methods.advance(m, 0, 300, waiting = 0, bulk = true))
        assertEquals(0, Methods.advance(m, m.needed - 1, 0, waiting = 0).opened, "what is left never opens a second by itself")
        assertEquals(Methods.Step(3, 0), Methods.advance(m, 0, 3, waiting = 0, bulk = true))
    }

    @Test
    fun aPickOffersThreeDifferentPokemonOfTheModulesRegionAndGivesOnlyThose() {
        for (m in PokemonMethod.entries) {
            val e = assertNotNull(Methods.open(PlayerState(), m, m.module.region, "e", 1_000L, Random(4)))
            assertEquals(m.options, e.options.map { it.speciesId }.distinct().size, m.label)
            val pick = e.options.last().speciesId
            val at = e.readyAtMillis
            assertNull(Methods.claim(PlayerState(), e, 9_999, "p", at, Random(1)))
            val out = assertNotNull(Methods.claim(PlayerState(), e, pick, "p", at, Random(1)))
            val p = out.rewards.filterIsInstance<Reward.Hatched>().single().pokemon
            assertEquals(m.module.partyId, p.partyId)
            assertEquals(p.id, out.state.lead(m.module.partyId)?.id, "the first one leads the party")
        }
    }

    @Test
    fun eachUnownIsALetterNotYetHeld() {
        var state = PlayerState()
        repeat(28) { i ->
            val e = assertNotNull(Methods.open(state, PokemonMethod.UNOWN, Region.PLAN, "e$i", 0L, Random(i)))
            state = assertNotNull(Methods.claim(state, e, 201, "p$i", 0L, Random(i))).state
        }
        assertEquals(28, state.pokemon.map { it.cosmeticForm }.distinct().size)
    }

    @Test
    fun theHoneyTreeTakesTenMinutesToAnHour() {
        repeat(40) { seed ->
            val e = assertNotNull(Methods.open(PlayerState(), PokemonMethod.HONEY_TREE, Region.CARE, "e", 0L, Random(seed)))
            assertTrue(e.readyAtMillis in 600_000L..3_600_000L)
            assertNull(Methods.claim(PlayerState(), e, e.options.first().speciesId, "p", e.readyAtMillis - 1, Random(1)))
        }
    }

    private fun task(meter: Int, tier: Int, focus: RewardFocus) =
        RewardEngine.achievement(PlayerState(eggMeter = meter), AchievementEvent(tier, Region.PLAN, newPokemonId = "n", nowMillis = 0, focus = focus), Random(3))

    @Test
    fun oneTaskPaysEveryEggItsPointsReachUpToThree() {
        val out = task(meter = 4, tier = 5, focus = RewardFocus.EGG)
        assertEquals(3, out.rewards.filterIsInstance<Reward.Hatched>().size)
        assertEquals(3, out.state.eggMeter, "4 + 14 - 15")
        assertEquals(3, out.state.pokemon.map { it.id }.distinct().size)
        val owed = task(meter = 30, tier = 1, focus = RewardFocus.EXP)
        assertEquals(3, owed.rewards.filterIsInstance<Reward.Hatched>().size)
        assertEquals(17, owed.state.eggMeter, "points already stuck pay out over the next tasks")
    }

    @Test
    fun aFireLeadWarmsTheEggMeterSometimes() {
        val lead = Hatching.create("l", HatchOption(4, "charmander"), 0, 0, 25, Random(1)).copy(level = 100, friendship = 255)
        assertTrue(Perks.total(lead)[PerkBucket.EGG_WARMTH] > 0)
        val meters = (1..200).map { RewardEngine.achievement(PlayerState(pokemon = listOf(lead)), AchievementEvent(1, Region.PLAN, newPokemonId = "n", nowMillis = 0), Random(it)).state.eggMeter }
        assertEquals(setOf(2, 3), meters.toSet())
    }
}
