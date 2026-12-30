package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.world.aceAct
import app.pokeplan.app.world.Payment
import app.pokeplan.app.world.worldBuy
import app.pokeplan.core.pokemon.Inventory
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
    fun onlyPointsRepeatAfterTheFirstTitle() {
        val s = store().also { it.start("Red", 25) }
        val partner = s.data.player.pokemon.first()
        assertEquals(1, s.winThree().titles)
        assertEquals(18L, s.data.world.battlePoints)
        assertEquals(1, s.data.player.inventory[AceTournament.PRIZE])
        assertTrue(s.data.world.honours.getValue(partner.id).ace)
        assertEquals(partner, s.data.player.pokemon.first())
        assertEquals(2, s.winThree().titles)
        assertEquals(36L, store().data.world.battlePoints)
        assertEquals(1, s.data.player.inventory[AceTournament.PRIZE])
        assertEquals(s.data.world.ace, store().data.world.ace)
    }

    @Test
    fun aFullStackKeepsTheFirstPatchAsAClaim() {
        val s = store().also { it.start("Red", 25) }
        val patch = AceTournament.PRIZE
        s.update { it.copy(player = it.player.copy(inventory = Inventory(mapOf(patch to Inventory.MAX_STACK)))) }
        s.winThree()
        assertEquals(false, s.worldBuy(patch, Payment.PRIZE))
        s.update { it.copy(player = it.player.copy(inventory = it.player.inventory.remove(patch))) }
        val restored = store()
        assertTrue(restored.worldBuy(patch, Payment.PRIZE))
        assertEquals(Inventory.MAX_STACK, restored.data.player.inventory[patch])
        assertEquals(18L, restored.data.world.battlePoints)
    }

    @Test
    fun aLostSemiFinalKeepsTheFirstWinAfterReload() {
        val s = store().also { it.start("Red", 25) }
        s.aceAct { AceTournament.settle(AceTournament.start(AceTournament.draw(it, 17), emptyList()), true) }
        val again = store()
        again.aceAct { AceTournament.settle(it, true) }
        again.aceAct { AceTournament.settle(AceTournament.start(AceTournament.leave(it), emptyList()), false) }
        again.aceAct(AceTournament::leave)
        assertEquals(4L, store().data.world.battlePoints)
    }
}
