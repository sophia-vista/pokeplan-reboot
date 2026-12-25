package app.pokeplan.core.reward

import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.pokemon.Items
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class OutbreakCandyTest {

    private fun claimed(tier: OutbreakTier): Outcome {
        val outbreak = RewardEngine.outbreak(PlayerState(), LifeModule.BASE, tier, "o", 0L, Random(3))!!
        return RewardEngine.claimOutbreak(PlayerState(), outbreak, outbreak.options.first().speciesId, "p", 0L, Random(4))!!
    }

    @Test
    fun onlyAGreatOutbreakBringsARareCandy() {
        assertEquals(1, claimed(OutbreakTier.GREAT).state.inventory[Items.LEVEL_CANDY])
        assertEquals(0, claimed(OutbreakTier.GOOD).state.inventory[Items.LEVEL_CANDY])
    }
}
