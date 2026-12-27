package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.world.aceAct
import app.pokeplan.world.AceState
import app.pokeplan.world.AceTournament
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.TimeZone

class AceStoreTest {
    private val storage = MemoryStorage()
    private fun store() = GameStore(storage, { 1_700_000_000_000L }, TimeZone.UTC, Random(5))

    private fun GameStore.winThree(): AceState {
        aceAct { AceTournament.draw(AceTournament.leave(it), nowMillis) }
        repeat(AceTournament.ROUNDS) {
            val own = data.player.pokemon.take(1).map(AceTournament::copy)
            aceAct { AceTournament.settle(AceTournament.start(AceTournament.leave(it), own), true) }
        }
        return data.world.ace
    }

    @Test
    fun theFirstTitlePaysOnceAndReplaysPayNothing() {
        val s = store().also { it.start("Red", 25) }
        val partner = s.data.player.pokemon.first()
        assertEquals(1, s.winThree().titles)
        assertEquals(1, s.data.player.inventory[AceTournament.PRIZE])
        assertTrue(s.data.world.honours.getValue(partner.id).ace)
        assertEquals(partner, s.data.player.pokemon.first())
        assertEquals(2, s.winThree().titles)
        assertEquals(1, s.data.player.inventory[AceTournament.PRIZE])
        assertEquals(s.data.world.ace, store().data.world.ace)
    }
}
