package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.world.rescueSave
import app.pokeplan.world.RescueState
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class RescueRecruitTest {
    @Test
    fun eachArrivalBecomesOnePokemonOnce() {
        val s = GameStore(MemoryStorage(), { 1_700_000_000_000L }, TimeZone.UTC, Random(5)).also { it.start("Red", 25) }
        val before = s.data.player.pokemon.size
        val kept = s.rescueSave(RescueState(recruited = setOf(1), arrivals = listOf(1, 1)))
        s.rescueSave(kept)
        assertEquals(before + 2, s.data.player.pokemon.size)
        assertEquals(emptyList(), s.data.world.rescue.arrivals)
        assertEquals(setOf(1), s.data.world.rescue.recruited)
        val recruit = s.data.player.pokemon.last()
        assertEquals(app.pokeplan.core.pokemon.Transfer.quote(recruit, fromGame = true), s.data.transferQuote(recruit))
    }
}
