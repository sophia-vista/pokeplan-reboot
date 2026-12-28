package app.pokeplan.app.world

import app.pokeplan.app.GameStore
import app.pokeplan.app.grantPokemon
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.world.MissionProgress
import app.pokeplan.world.Missions
import app.pokeplan.world.WorldLayer
import app.pokeplan.world.WorldMoments
import app.pokeplan.world.WorldRegions
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorldRegionStoreTest {
    private class Clock(var millis: Long = 1_700_000_000_000L) : app.pokeplan.app.storage.Clock {
        override fun nowMillis() = millis
    }

    private fun store(clock: Clock = Clock()) =
        GameStore(MemoryStorage(), clock, TimeZone.UTC, Random(5)).also { it.start("Sam", 25) }

    @Test
    fun aNewGameStartsWithTwoRegions() {
        assertEquals(WorldRegions.starting, store().data.world.regions)
    }

    @Test
    fun openingARegionTakesItsPriceOnce() {
        val store = store()
        store.update { d -> d.copy(player = d.player.copy(coins = 12_345), world = d.world.copy(layersDone = setOf("rescue"), discovered = (1..20).toSet())) }
        val pick = WorldRegions.offers(store.data.world, store.data.player.pokemon).first()
        assertTrue(store.worldOpenRegion(pick))
        assertEquals(12_345 - WorldRegions.POKE_STEP, store.data.player.coins)
        val after = store.data
        assertFalse(store.worldOpenRegion(pick))
        assertFalse(store.worldOpenRegion(WorldRegions.closed(after.world).first()))
        assertEquals(after, store.data)
    }

    @Test
    fun aRestartKeepsEveryPokemonPokeAndItemAndPaysNoGiftTwice() {
        val clock = Clock()
        val store = store(clock)
        repeat(6) { store.grantPokemon(150 - it, "test") }
        store.update { d ->
            d.copy(
                player = d.player.copy(coins = 54_321, inventory = d.player.inventory.add("rare-candy", 7)),
                world = d.world.copy(regions = null, xp = 90_000, guardianDone = true, layersDone = setOf("kanto"), clears = mapOf("cerulean-cave" to 12, "temporal-tower" to 3)),
            )
        }
        store.worldSettle()
        assertTrue(store.worldAssign(6, listOf(store.data.player.pokemon.first { !it.species.isSpecial }.id)))
        val before = store.data
        assertTrue("kanto-mewtwo" in before.world.legends && before.world.guardianGranted)

        store.worldRestart()
        clock.millis += 60_000
        store.worldSettle()
        val after = store.data
        assertEquals(before.player.pokemon, after.player.pokemon)
        assertEquals(before.player.coins, after.player.coins)
        assertEquals(before.player.inventory, after.player.inventory)
        assertEquals(before.player.caught, after.player.caught)
        assertEquals(before.world.legends, after.world.legends)
        assertEquals(before.rewardLog, after.rewardLog)
        assertEquals(WorldRegions.starting, after.world.regions)
        assertEquals(0, after.world.xp)
        assertTrue(after.world.assigned.isEmpty(), "a team over the first rank's four goes home")
        assertTrue(WorldMoments.pending(after.world).none { it != WorldMoments.pending(before.world).firstOrNull() })
        store.update { d -> d.copy(world = d.world.copy(guardianDone = true, layersDone = setOf("kanto"), clears = mapOf("cerulean-cave" to 1, "temporal-tower" to 1))) }
        store.worldSettle()
        assertEquals(before.player.pokemon.size, store.data.player.pokemon.size, "facing a Guardian again brings no second one")
    }

    @Test
    fun aRestartPaysTheJobsThatAreDone() {
        val store = store()
        val job = Missions.all.first { it.give == null && it.poke > 0 && it.itemId == null }
        store.update { d -> d.copy(player = d.player.copy(coins = 0), world = d.world.copy(regions = null, xp = 90_000, missions = listOf(MissionProgress(job.id, done = true)))) }
        store.worldRestart()
        assertTrue(store.data.world.missions.isEmpty())
        assertEquals(job.poke, store.data.player.coins)
        assertEquals(0, store.data.world.xp)
    }

    @Test
    fun aSaveWithoutTheChoiceKeepsEveryRegion() {
        val store = store()
        store.update { it.copy(world = it.world.copy(regions = null)) }
        store.worldSettle()
        assertNull(store.data.world.regions)
        assertEquals(WorldLayer.entries, WorldRegions.open(store.data.world))
    }
}
