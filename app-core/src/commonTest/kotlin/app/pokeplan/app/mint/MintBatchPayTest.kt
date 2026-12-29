package app.pokeplan.app.mint

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.core.reward.MintEvent
import app.pokeplan.core.reward.MintKind
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import app.pokeplan.app.encounters
import app.pokeplan.app.methodProgress

class MintBatchPayTest {
    private fun game() = GameStore(MemoryStorage(), FakeClock(1_794_000_000_000L), TimeZone.UTC, Random(7)).also { it.start("Sophia", 25) }
    private fun logged(n: Int) = (1..n).map { MintEvent("mint:logged:r$it", MintKind.LOGGED, 1_794_000_000_000L, "r$it") }

    @Test fun aBatchPaysEveryEventOnceInOneCallAndFillsTheCoins() {
        val g = game()
        val before = g.data.player.coins
        val rewards = assertNotNull(g.mintAll(logged(9)))
        assertEquals(9, g.data.mintPaid.size)
        assertEquals(34, g.methodProgress(app.pokeplan.core.life.PokemonMethod.GIMMIGHOUL_COINS), "9 records count 54: five wait, 34 kept")
        assertEquals(5, g.encounters(app.pokeplan.core.life.LifeModule.MINT).size)
        assertTrue(g.data.player.coins >= before + 9 * 10, "10 Poké a row")
        assertTrue(rewards.isNotEmpty())
        val settled = g.data
        assertNull(g.mintAll(logged(9)), "the same ids pay nothing a second time")
        assertEquals(9, g.data.mintPaid.size)
        assertEquals(settled, g.data, "no coins, eggs, encounters or other progress on replay")
    }

    @Test fun aBatchWithRepeatedIdsPaysThatIdOnce() {
        val g = game()
        val once = game()
        val expected = assertNotNull(once.mintAll(logged(2)))
        assertEquals(expected, g.mintAll(logged(2) + logged(2)))
        assertEquals(once.data.player.coins, g.data.player.coins)
        assertEquals(once.data.player.trainerPoints, g.data.player.trainerPoints)
        assertEquals(logged(2).map { it.id }.toSet(), g.data.mintPaid.toSet())
        assertEquals(2, g.data.mintPaid.size)
    }

    @Test fun oneEventStillPaysThroughTheSamePath() {
        val g = game()
        assertNotNull(g.mint(logged(1).single()))
        assertNull(g.mint(logged(1).single()))
        assertEquals(1, g.encounters(app.pokeplan.core.life.LifeModule.MINT).size)
        assertEquals(2, g.methodProgress(app.pokeplan.core.life.PokemonMethod.GIMMIGHOUL_COINS))
    }
}
