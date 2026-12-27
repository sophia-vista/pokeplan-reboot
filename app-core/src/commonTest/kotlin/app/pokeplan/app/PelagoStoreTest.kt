package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.world.pelagoAct
import app.pokeplan.app.world.pelagoCollect
import app.pokeplan.app.world.pelagoPlay
import app.pokeplan.app.world.pelagoSettle
import app.pokeplan.core.pokemon.Items
import app.pokeplan.world.Isle
import app.pokeplan.world.Pelago
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.random.Random
import kotlinx.datetime.TimeZone

class PelagoStoreTest {
    private var now = 1_700_000_000_000L
    private fun store() = GameStore(MemoryStorage(), { now }, TimeZone.UTC, Random(5)).also { it.start("Red", 25) }

    @Test
    fun collectingPaysBeansAndACandyOnceAndLeavesYourPokemonAlone() {
        val s = store()
        s.pelagoSettle()
        s.pelagoAct { Pelago.place(it, Isle.TRAINING, 722) }
        now += 8 * Pelago.HOUR
        val before = s.data.player
        val haul = s.pelagoCollect()
        assertEquals(before.pokemon, s.data.player.pokemon)
        assertEquals(haul.beans, s.data.world.pelago.beans)
        assertEquals(1, haul.items[Items.RARE_CANDY])
        assertTrue(s.pelagoCollect().empty)
    }

    @Test
    fun aShakeOfTheTreePutsABerryInTheBag() {
        val s = store()
        s.pelagoSettle()
        val before = s.data.player.inventory
        val gift = s.pelagoPlay(Isle.BERRIES)
        val berry = gift.items.keys.single()
        assertEquals((before.counts[berry] ?: 0) + 1, s.data.player.inventory.counts[berry])
    }
}
