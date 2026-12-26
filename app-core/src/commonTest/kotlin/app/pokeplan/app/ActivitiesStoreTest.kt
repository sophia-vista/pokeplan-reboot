package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.world.worldCraftBall
import app.pokeplan.app.world.worldPicnic
import app.pokeplan.core.pokemon.ApricornBall
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.world.Picnic
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ActivitiesStoreTest {
    private fun store() = GameStore(MemoryStorage(), { 1_700_000_000_000L }, TimeZone.UTC, Random(5)).also { it.start("Red", 25) }

    @Test
    fun anApricornMakesOneBall() {
        val s = store()
        assertFalse(s.worldCraftBall(ApricornBall.FRIEND))
        s.grant("green-apricorn", 1)
        assertTrue(s.worldCraftBall(ApricornBall.FRIEND))
        assertEquals(1, s.data.player.inventory["friend-ball"])
        assertEquals(0, s.data.player.inventory["green-apricorn"])
    }

    @Test
    fun aPicnicSpendsBerriesAndRaisesThePartysFriendship() {
        val s = store()
        assertFalse(s.worldPicnic(PartyIds.PLAN))
        s.grant("berry-sweet", Picnic.BERRIES)
        s.update { it.copy(player = it.player.copy(pokemon = it.player.pokemon.map { p -> p.copy(inParty = true, partyId = PartyIds.PLAN) })) }
        val before = s.data.player.pokemon.single().friendship
        assertTrue(s.worldPicnic(PartyIds.PLAN))
        assertTrue(s.data.player.pokemon.single().friendship > before)
        assertEquals(0, s.data.player.inventory["berry-sweet"])
    }
}
