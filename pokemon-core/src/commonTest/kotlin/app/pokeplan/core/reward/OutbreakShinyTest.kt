package app.pokeplan.core.reward

import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.pokemon.Perks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.dex.Dex
import kotlin.random.Random

class OutbreakShinyTest {

    @Test
    fun theLeadsShinyCharmRaisesTheOddsWithinTheCap() {
        val lead = Hatching.create("a", HatchOption(25, Dex.defaultForm(25).identifier), 0, 0, 0, Random(1)).copy(partyId = PartyIds.CARE)
        val plain = PlayerState(pokemon = listOf(lead))
        val charmed = PlayerState(pokemon = listOf(lead.copy(heldItem = "shiny-charm")))
        val without = RewardEngine.outbreakShinyMultiplier(plain, PartyIds.CARE)
        val with = RewardEngine.outbreakShinyMultiplier(charmed, PartyIds.CARE)
        assertTrue(without > 1.0)
        assertEquals(without + 0.04, with, 1e-9)
        assertTrue(with <= 1.0 + Perks.BUCKET_CAP / 100.0)
    }
}
