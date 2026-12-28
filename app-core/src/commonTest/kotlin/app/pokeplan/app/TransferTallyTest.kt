package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.core.pokemon.Inventory
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.Transfer
import app.pokeplan.core.reward.Reward
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TransferTallyTest {
    private val clock = FakeClock()

    private fun store(storage: MemoryStorage = MemoryStorage()) = GameStore(storage, clock, TimeZone.UTC, Random(3))

    private fun started() = store().also { it.start("Sophia", 25) }

    private fun GameStore.joined(speciesId: Int, how: Origin.How?): String {
        val p = commit { grantIn(it, speciesId, "Quest", shiny = false) }
        update { d -> d.copy(origins = if (how == null) d.origins - p.id else d.origins + (p.id to Origin(how))) }
        return p.id
    }

    @Test
    fun everyTransferIsCountedWithItsOriginAndWhatItPaid() {
        val s = started()
        val quote = Transfer.quote(s.pokemon(s.joined(16, Origin.How.WORLD)))
        val first = s.data.player.pokemon.last().id
        val candies = s.data.player.inventory[Items.RARE_CANDY]
        val coins = s.data.player.coins
        assertTrue(s.transfer(first))
        assertEquals(2, s.transferMany(listOf(s.joined(16, Origin.How.RESCUE_BASE), s.joined(16, null))))
        val tally = s.data.transfers
        assertEquals(3, tally.total)
        val day = tally.days.getValue(s.today)
        assertEquals(mapOf("WORLD" to 1, "RESCUE_BASE" to 1, TransferTally.UNKNOWN_ORIGIN to 1), day.from)
        assertEquals((s.data.player.inventory[Items.RARE_CANDY] - candies).toLong(), day.rareCandies, "what the tally says is what reached the Bag")
        assertEquals((s.data.player.coins - coins).toLong(), day.poke)
        assertEquals((quote.rareCandies * 2 + quote.rareCandies / Transfer.GAME_DIVISOR).toLong(), day.rareCandies, "the one from a game paid a quarter")
        assertEquals(mapOf(s.today.toString().take(7) to day), tally.months)
    }

    @Test
    fun candyPastAFullStackIsCountedAsThePokeItBecame() {
        val s = started()
        s.grant(Items.RARE_CANDY, Inventory.MAX_CANDIES - 1 - s.data.player.inventory[Items.RARE_CANDY])
        val id = s.joined(16, Origin.How.QUEST)
        val coins = s.data.player.coins
        assertTrue(s.transfer(id))
        val day = s.data.transfers.days.getValue(s.today)
        assertEquals(1L, day.rareCandies)
        assertEquals((s.data.player.coins - coins).toLong(), day.poke)
    }

    @Test
    fun aRefusedTransferCountsNothing() {
        val s = started()
        val starred = s.joined(16, Origin.How.QUEST)
        s.toggleFavorite(starred)
        assertFalse(s.transfer(starred))
        assertFalse(s.transfer(checkNotNull(s.data.player.buddyId)))
        assertEquals(0, s.transferMany(listOf(starred, "no-such-id")))
        assertEquals(TransferTally(since = s.today), s.data.transfers)
    }

    @Test
    fun aSaveFromBeforeTheCountStartsCountingTheDayItIsOpenedAndNeverGuessesTheRest() {
        val old = started().also { s -> repeat(2) { s.joined(16, Origin.How.WORLD) }; s.transferMany(s.data.player.pokemon.map { it.id }) }
        assertTrue(old.data.rewardLog.any { it.source == GameStore.TRANSFER_SOURCE })
        val full = GameStore.json.encodeToJsonElement(AppData.serializer(), old.data) as JsonObject
        val storage = MemoryStorage(JsonObject(full.filterKeys { it != "transfers" }).toString())
        clock.advanceDays(3)
        val s = store(storage)
        val opened = s.today
        assertEquals(TransferTally(since = opened), s.data.transfers, "earlier transfers are not made up from the log")
        s.joined(16, Origin.How.WORLD).let { s.toggleFavorite(it) }
        clock.advanceDays(5)
        val later = store(storage)
        assertEquals(opened, later.data.transfers.since, "opening it again does not move the start")
        assertTrue(later.transfer(later.joined(16, Origin.How.WORLD)))
        assertEquals(1, later.data.transfers.total)
        assertEquals(opened, later.data.transfers.since)
    }

    @Test
    fun theExportHoldsTheCountAndErasingStartsItOver() {
        val s = started()
        assertTrue(s.transfer(s.joined(16, Origin.How.RESCUE_BASE)))
        val export = GameStore.json.parseToJsonElement(s.exportJson()) as JsonObject
        val transfers = export.getValue("transfers") as JsonObject
        assertEquals(JsonPrimitive(s.today.toString()), transfers["since"])
        val month = (transfers.getValue("months") as JsonObject).getValue(s.today.toString().take(7)) as JsonObject
        assertEquals(JsonPrimitive(1), month["count"])
        assertEquals(JsonObject(mapOf("RESCUE_BASE" to JsonPrimitive(1))), month["from"])
        assertEquals(s.data, GameStore.json.decodeFromString(AppData.serializer(), GameStore.json.encodeToString(AppData.serializer(), s.data)))
        s.eraseDevice()
        assertEquals(0, s.data.transfers.total)
        clock.advanceDays(1)
        s.start("Sophia", 25)
        assertEquals(TransferTally(since = s.today), s.data.transfers)
    }

    @Test
    fun daysAreKeptForNinetyDaysAndMonthsForGood() {
        val first = LocalDate(2026, 12, 28)
        var tally = TransferTally(since = first)
        repeat(400) { n -> tally = tally.add(first.plus(DatePeriod(days = n)), Origin(Origin.How.WORLD), 8, 16) }
        assertEquals(400, tally.total)
        assertEquals(TransferTally.DAYS_KEPT, tally.days.size)
        assertEquals(first.plus(DatePeriod(days = 399)), tally.days.keys.max())
        assertEquals(TransferSum(4, 32, 64, mapOf("WORLD" to 4)), tally.months["2026-12"])
        assertEquals(400 * 8L, tally.months.values.sumOf { it.rareCandies })
        assertEquals(first, tally.since)
    }

    @Test
    fun aTransferInABatchLeavesOneLogLineAndTheTallyAgreesWithIt() {
        val s = started()
        val ids = List(3) { s.joined(19, Origin.How.TASK_EGG) }
        assertEquals(3, s.transferMany(ids))
        val line = s.data.rewardLog.last { it.source == GameStore.TRANSFER_SOURCE }
        val day = s.data.transfers.days.getValue(s.today)
        assertEquals(line.rewards.filterIsInstance<Reward.ItemDrop>().sumOf { it.amount }.toLong(), day.rareCandies)
        assertEquals(line.rewards.filterIsInstance<Reward.Poke>().sumOf { it.amount }.toLong(), day.poke)
        assertEquals(3, day.count)
    }
}
