package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.world.pelagoAct
import app.pokeplan.app.world.pelagoCollect
import app.pokeplan.app.world.pelagoPlay
import app.pokeplan.app.world.pelagoSettle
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
    fun collectingPaysExperienceFriendshipBeansAndBerriesOnce() {
        val s = store()
        val buddy = s.data.player.pokemon.first()
        s.pelagoSettle()
        s.pelagoAct { Pelago.place(it, Isle.TRAINING, buddy.id) }
        now += 8 * Pelago.HOUR
        val before = s.data.player
        val haul = s.pelagoCollect()
        val after = s.data.player.pokemon.first()
        assertTrue(after.level > buddy.level || after.candyProgress > buddy.candyProgress || after.xp > buddy.xp)
        assertEquals(haul.beans, s.data.world.pelago.beans)
        assertEquals(before.coins, s.data.player.coins)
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

    @Test
    fun aPokemonThatLeftIsOffItsIsle() {
        val s = store()
        s.pelagoSettle()
        assertEquals(emptyList(), s.pelagoAct { Pelago.place(it, Isle.BEANS, "gone") }.let { s.pelagoSettle() }.on(Isle.BEANS))
    }
}
