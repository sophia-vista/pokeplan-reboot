package app.pokeplan.app.mint

import app.pokeplan.app.testing.FakeClock
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.core.pokemon.Items
import app.pokeplan.mint.AccountType
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.TxType
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import app.pokeplan.app.encounters
import app.pokeplan.app.methodProgress

class MintLoggingRewardTest {

    private val utc = TimeZone.UTC
    private val start = LocalDateTime(2026, 11, 7, 18, 0).toInstant(utc).toEpochMilliseconds()

    private class Setup(val game: GameStore, val mint: MintStore) {
        val candies get() = game.data.player.inventory[Items.RARE_CANDY]
    }

    private fun setup(): Setup {
        val clock = FakeClock(start)
        val game = GameStore(MemoryStorage(), clock, utc, Random(7)).also { it.start("Sophia", 25) }
        return Setup(game, MintStore(MemoryStorage(), clock, game, utc, rng = Random(3)))
    }

    @Test
    fun aPurchaseAndATransferPayTheSameWhateverTheAmount() {
        val s = setup()
        val bank = assertNotNull(s.mint.addAccount("BPI", AccountType.BANK, "PHP", 1_000_000_000).record)
        val wallet = assertNotNull(s.mint.addAccount("GCash", AccountType.EWALLET, "PHP").record)
        val before = s.candies
        val tiny = s.mint.record(TxType.EXPENSE, 1, bank.id)
        assertTrue(tiny.rewards.isNotEmpty(), "a one-centavo purchase pays")
        val afterTiny = s.candies
        val huge = s.mint.record(TxType.EXPENSE, 90_000_000, bank.id)
        assertTrue(huge.rewards.isNotEmpty())
        assertEquals(afterTiny - before, s.candies - afterTiny, "the same Rare Candies for any amount")
        assertTrue(s.mint.record(TxType.TRANSFER, 500, bank.id, toAccountId = wallet.id).rewards.isNotEmpty(), "a transfer pays")
    }

    @Test
    fun everyLoggedRecordPaysWithNoDailyLimitAndIncomeBackdatedAndOffNeverPay() {
        val s = setup()
        val bank = assertNotNull(s.mint.addAccount("BPI", AccountType.BANK, "PHP", 1_000_000).record)
        repeat(12) { assertTrue(s.mint.record(TxType.EXPENSE, 100, bank.id).rewards.isNotEmpty(), "record ${it + 1} pays") }
        assertEquals(12, s.mint.data.transactions.count { it.paid })
        assertEquals(5, s.game.encounters(app.pokeplan.core.life.LifeModule.MINT).size, "five wait and no more")
        assertEquals(52, s.game.methodProgress(app.pokeplan.core.life.PokemonMethod.GIMMIGHOUL_COINS), "the rest of 72 is kept")

        val fresh = setup()
        val acct = assertNotNull(fresh.mint.addAccount("BPI", AccountType.BANK, "PHP", 1_000_000).record)
        val kept = listOf(app.pokeplan.core.reward.Reward.Candies(app.pokeplan.core.reward.CandyType.RARE, app.pokeplan.core.reward.RewardEngine.KEPT_CANDIES), app.pokeplan.core.reward.Reward.Coins(app.pokeplan.core.reward.RewardEngine.KEPT_POKE))
        assertEquals(kept, fresh.mint.record(TxType.INCOME, 100, acct.id).rewards, "income pays only the flat record-kept reward (4A)")
        assertEquals(kept, fresh.mint.record(TxType.EXPENSE, 100, acct.id, atMillis = start - 3 * 86_400_000L).rewards, "so does a backdated entry")
        val food = fresh.mint.data.categories.first { it.kind == app.pokeplan.mint.CategoryKind.EXPENSE }
        val typed = assertNotNull(fresh.mint.record(TxType.EXPENSE, 100, acct.id).record)
        assertTrue(fresh.mint.fillCategory(typed.id, food.id).rewards.isEmpty(), "a record that paid when typed does not pay again in Quick fill")
        fresh.mint.setProgression(false)
        assertTrue(fresh.mint.record(TxType.EXPENSE, 100, acct.id).rewards.isEmpty(), "Ledger Research off pays nothing")
    }
}
