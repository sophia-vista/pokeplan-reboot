package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PcSparesTest {
    private fun started(): GameStore = GameStore(MemoryStorage(), FakeClock(), TimeZone.UTC, Random(3)).also { it.start("Sophia", 25) }

    private fun spares(s: GameStore, lines: Boolean = false) = PcSpares.of(s.data, lines, s::canTransfer)

    @Test
    fun everyCopyButTheBestIsASpareAndAStarredOneNeverIs() {
        val s = started()
        val copies = List(3) { s.grantPokemon(1, "Quest: Bulbasaur") }
        val best = copies.maxWith(compareBy<app.pokeplan.core.pokemon.OwnedPokemon> { it.level }.thenBy { it.ivs.total }.thenByDescending { it.caughtAtMillis })
        assertEquals(copies.map { it.id }.toSet() - best.id, spares(s), "two spares; the best Bulbasaur is kept")
        val starred = (copies - best).first()
        s.toggleFavorite(starred.id)
        assertEquals(copies.map { it.id }.toSet() - best.id - starred.id, spares(s))
        assertTrue(s.data.player.buddyId !in spares(s), "the buddy (one of a kind here) is not a spare")
    }

    @Test
    fun theWholeLineModeWaitsUntilEveryLineMemberIsOwned() {
        val s = started()
        repeat(2) { s.grantPokemon(1, "Quest: Bulbasaur") }
        assertEquals(1, spares(s).size)
        assertTrue(spares(s, lines = true).isEmpty(), "no Ivysaur or Venusaur yet")
        s.grantPokemon(2, "Quest: Ivysaur")
        assertTrue(spares(s, lines = true).isEmpty(), "still no Venusaur")
        s.grantPokemon(3, "Quest: Venusaur")
        assertEquals(spares(s), spares(s, lines = true))
        assertEquals(setOf(1, 2, 3), PcSpares.line(2))
    }

    @Test
    fun transferringTheSparesLeavesOneOfEachAndSkipsIdsAlreadyGone() {
        val s = started()
        repeat(4) { s.grantPokemon(4, "Quest: Charmander") }
        val gone = spares(s)
        assertEquals(3, s.transferMany(gone + "no-such-id"))
        assertEquals(1, s.data.player.pokemon.count { it.speciesId == 4 })
        assertEquals(0, s.transferMany(gone), "already transferred")
        assertTrue(spares(s).isEmpty())
    }

    @Test
    fun aCopyHoldingAnItemOrInAPartyIsNeverASpare() {
        val s = started()
        val copies = List(4) { s.grantPokemon(7, "Quest: Squirtle") }
        val spare = spares(s)
        assertEquals(3, spare.size)
        val holder = spare.first()
        s.grant("lucky-egg", 1)
        assertTrue(s.holdItem(holder, "lucky-egg"))
        val member = (spare - holder).first()
        assertTrue(s.setInParty(member, true))
        assertEquals(spare - holder - member, spares(s), "the holder and the party member still count as copies but are kept")
        assertEquals(4, copies.size)
    }

    @Test
    fun aBatchTransferLeavesOneLineInTheLog() {
        val s = started()
        repeat(3) { s.grantPokemon(1, "Quest: Bulbasaur") }
        val before = s.data.rewardLog.size
        assertEquals(2, s.transferMany(spares(s)))
        val line = s.data.rewardLog.last()
        assertEquals(GameStore.TRANSFER_SOURCE, line.source)
        assertEquals(1, s.data.rewardLog.count { it.source == GameStore.TRANSFER_SOURCE })
        assertEquals(before + 1, s.data.rewardLog.size)
        assertTrue(line.rewards.isNotEmpty())
    }
}
