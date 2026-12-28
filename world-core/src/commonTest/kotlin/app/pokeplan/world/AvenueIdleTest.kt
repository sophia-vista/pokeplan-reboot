package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

class AvenueIdleTest {
    private val hour = 3_600_000L
    private val start = 1_700_000_000_000L
    private val fresh = Avenue.settle(Avenue.start(7), start, 0).first

    private fun stocked(state: AvenueState) = state.shops.keys.fold(state.copy(money = 100_000)) { s, lot -> Avenue.stockUp(s, lot) }

    private fun left(state: AvenueState) = state.shops.values.sumOf { shop -> shop.goods.indices.sumOf { shop.stock(it) + shop.kept(it) } }

    @Test
    fun theFirstVisitOnlyMarksTheTime() {
        val (state, away) = Avenue.settle(stocked(Avenue.start(7)), start, 0)
        assertEquals(AvenueAway(), away)
        assertTrue(state.settled > 0)
    }

    @Test
    fun howOftenItIsSettledChangesNothing() {
        val once = Avenue.settle(stocked(fresh), start + 30 * hour, 0).first
        var often = stocked(fresh)
        for (minute in 1..30 * 60 step 7) often = Avenue.settle(often, start + minute * 60_000L, 0).first
        assertEquals(once, Avenue.settle(often, start + 30 * hour, 0).first)
    }

    @Test
    fun sellingStopsWhenTheStockIsGone() {
        val full = stocked(fresh)
        val (state, away) = Avenue.settle(full, start + 24 * 30 * hour, 0)
        assertEquals(0, left(state))
        assertEquals(left(full), away.sold)
        assertEquals(state.shops.values.sumOf { it.goods.size }, away.ranOut.size)
        assertEquals(full.money + away.sales - away.cut, state.money)
        assertEquals(0, Avenue.settle(state, start + 24 * 60 * hour, 0).second.sold)
    }

    @Test
    fun aClockSetBackPaysNothingAndKeepsTheMark() {
        val (state, _) = Avenue.settle(stocked(fresh), start + 3 * hour, 0)
        val (back, away) = Avenue.settle(state, start, 0)
        assertEquals(state, back)
        assertEquals(AvenueAway(), away)
    }

    @Test
    fun aClockFarAheadHoldsTheAvenueForEightHoursAtMost() {
        val (ahead, _) = Avenue.settle(fresh, start + 24 * 365 * hour, 0)
        val (back, away) = Avenue.settle(stocked(ahead), start, 0)
        assertEquals(AvenueAway(), away)
        assertEquals((start + 8 * hour).floorDiv(Avenue.SLOT_MILLIS), back.settled)
        assertEquals(0, Avenue.settle(back, start + 8 * hour, 0).second.sold)
        assertTrue(Avenue.settle(back, start + 12 * hour, 0).second.sold > 0)
    }

    @Test
    fun anEmptyPurseAndShopAreToppedUp() {
        val broke = fresh.copy(money = 0)
        assertEquals(Avenue.FLOOR, Avenue.settle(broke, start + hour, 0).first.money)
    }

    @Test
    fun aFirstStockLastsAboutAWorkingDay() {
        val gone = (1..30).map { seed ->
            var state = stocked(Avenue.settle(Avenue.start(seed.toLong()), start, 0).first)
            val half = left(state) / 5
            var hours = 0
            while (left(state) > half) state = Avenue.settle(state, start + ++hours * hour, 0).first
            hours
        }.sorted()
        println("first stock four fifths sold after ${gone.first()} to ${gone.last()} hours, median ${gone[15]}")
        assertTrue(gone[15] in 5..14)
    }

    @Test
    fun aSaveFromBeforeLoads() {
        val old = """{"seed":7,"day":3,"money":400,"shops":{"0":{"kind":"MARKET","keeper":"AUDINO","shelves":[2,1]}}}"""
        val state = Json.decodeFromString<AvenueState>(old)
        assertEquals(0, state.settled)
        assertEquals(0, state.shops.getValue(0).kept(0))
        assertEquals(3, state.shops.getValue(0).room)
    }
}
