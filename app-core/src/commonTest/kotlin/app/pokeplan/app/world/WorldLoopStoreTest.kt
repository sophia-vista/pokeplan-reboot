package app.pokeplan.app.world

import app.pokeplan.app.GameStore
import app.pokeplan.app.grantPokemon
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.worldMissing
import app.pokeplan.world.Dungeons
import app.pokeplan.world.Lookouts
import app.pokeplan.world.WorldLayer
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WorldLoopStoreTest {
    private class Clock(var millis: Long = 1_700_000_000_000L) : app.pokeplan.app.storage.Clock {
        override fun nowMillis() = millis
    }

    private fun store(clock: Clock = Clock()) =
        GameStore(MemoryStorage(), clock, TimeZone.UTC, Random(5)).also { it.start("Sam", 25) }

    private fun GameStore.purse(coins: Int) = update { it.copy(player = it.player.copy(coins = coins)) }

    @Test
    fun aLookoutIsPaidForOnceALevelAndStopsAtTheTop() {
        val store = store()
        store.purse(Lookouts.COSTS.sum() + 7)
        repeat(Lookouts.MAX_LEVEL) { assertTrue(store.worldBuildLookout(WorldLayer.KANTO)) }
        assertEquals(7, store.data.player.coins)
        assertEquals(Lookouts.MAX_LEVEL, Lookouts.level(store.data.world, WorldLayer.KANTO))
        assertEquals(0, Lookouts.level(store.data.world, WorldLayer.JOHTO), "each region has its own")
        store.purse(1_000_000)
        assertFalse(store.worldBuildLookout(WorldLayer.KANTO))
        assertEquals(1_000_000, store.data.player.coins)
    }

    @Test
    fun aLookoutThatCannotBeAffordedTakesNothing() {
        val store = store()
        store.purse(Lookouts.COSTS.first() - 1)
        val before = store.data
        assertFalse(store.worldBuildLookout(WorldLayer.KANTO))
        assertEquals(before, store.data)
    }

    @Test
    fun aCaughtPokemonStopsBeingMissing() {
        val store = store()
        val place = Dungeons.byId("viridian-forest")!!
        val missing = store.data.worldMissing().at(place)
        assertTrue(missing.isNotEmpty())
        store.grantPokemon(missing.first(), "test")
        assertEquals(missing - missing.first(), store.data.worldMissing().at(place))
    }

    @Test
    fun trainingIsTheSameHoweverOftenATripIsLookedAt() {
        val often = Clock()
        val once = Clock()
        val polled = store(often)
        val single = store(once)
        listOf(polled, single).forEach { s ->
            assertTrue(s.worldAssign(1, listOf(s.data.player.pokemon.first().id)))
            assertTrue(s.worldStart(1, "viridian-forest"))
        }
        repeat(24) { often.millis += 3_600_000L; polled.worldSettle() }
        once.millis += 24 * 3_600_000L
        single.worldSettle()
        assertEquals(polled.data.player.pokemon.map { it.level to it.xp }, single.data.player.pokemon.map { it.level to it.xp })
        assertTrue(single.data.player.pokemon.first().let { it.level > 5 || it.xp > 0 })
    }
}
