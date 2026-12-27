package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.world.diveSave
import app.pokeplan.core.pokemon.Items
import app.pokeplan.world.DeepDive
import app.pokeplan.world.DiveSpot
import app.pokeplan.world.DiveStatus
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class DiveRewardTest {
    @Test
    fun aBossFirstPaysOnceEvenWhileTheRunGoesOn() {
        val s = GameStore(MemoryStorage(), { 1_700_000_000_000L }, TimeZone.UTC, Random(5)).also { it.start("Red", 25) }
        val hall = List(12) { y -> if (y == 0 || y == 11) "#".repeat(14) else "#" + ".".repeat(12) + "#" }
        val won = DeepDive.start(hall, DiveSpot(11, 9), 1, 393).copy(bosses = setOf(0), treasure = 10)
        val before = s.data.player.pokemon.size
        val berries = s.data.player.inventory[Items.berry("sweet")]
        val saved = s.diveSave(won)
        s.diveSave(saved)
        s.diveSave(won.copy(status = DiveStatus.CLEARED))
        s.diveSave(won)
        assertEquals(before + 1, s.data.player.pokemon.size)
        assertEquals(298, s.data.player.pokemon.last().speciesId)
        assertEquals(berries + 3, s.data.player.inventory[Items.berry("sweet")])
        assertEquals(setOf(0), s.data.world.diveProgress.cleared)
        assertEquals(10, s.data.world.diveProgress.treasure)
    }
}
