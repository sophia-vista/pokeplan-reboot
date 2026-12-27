package app.pokeplan.world

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

class AvenueTest {
    private val fresh = Avenue.start(7)
    private val rich = fresh.copy(money = 100_000, points = 10_000)

    private enum class Plan { CHEAP, FAIR, DEAR, SMART, CARELESS }

    private fun pricing(plan: Plan, state: AvenueState, shop: AvenueShop, random: Random): AvenuePrice {
        val trend = Avenue.trend(state.seed, state.day)
        return when (plan) {
            Plan.CHEAP -> AvenuePrice.CHEAP
            Plan.FAIR -> AvenuePrice.FAIR
            Plan.DEAR -> AvenuePrice.DEAR
            Plan.CARELESS -> AvenuePrice.entries.random(random)
            Plan.SMART -> if (trend == AvenueTrend.BARGAIN) AvenuePrice.CHEAP else if (trend == AvenueTrend.PAYDAY || trend.kind == shop.kind) AvenuePrice.DEAR else AvenuePrice.FAIR
        }
    }

    private fun grow(start: AvenueState, random: Random): AvenueState {
        var state = start
        val kinds = listOf(AvenueKind.FLOWER, AvenueKind.ANTIQUE, AvenueKind.CAFE, AvenueKind.MARKET)
        if (state.shops.size >= 4 && Avenue.free(state).isEmpty()) AvenueKeeper.entries.firstOrNull { it !in state.hired }?.let { k ->
            if (Avenue.lotPrice(state) != null && Avenue.canHire(state, k) && state.money > k.price + (Avenue.lotPrice(state) ?: 0) + 600) {
                state = state.copy(money = state.money - k.price, hired = state.hired + k)
            }
        }
        if (Avenue.canOpen(state) && state.money > (Avenue.lotPrice(state) ?: 0) + 600) {
            val lot = (0 until Avenue.LOTS).first { it !in state.shops }
            state = Avenue.open(state, lot, kinds[(state.shops.size - 2) % kinds.size])
        }
        for (lot in state.shops.keys.sorted()) {
            val price = Avenue.levelPrice(state.shops.getValue(lot)) ?: continue
            if (state.money > price + 800 && (state.shops.size >= 4 || random.nextBoolean())) state = Avenue.upgrade(state, lot)
        }
        for (keeper in AvenueKeeper.entries.filter { it.price > 0 && it !in state.hired }) {
            if (state.shops.size == Avenue.LOTS && Avenue.canHire(state, keeper) && state.money > keeper.price + 1_500) {
                val lot = state.shops.entries.minByOrNull { it.value.keeper.knacks.size * 10_000 + it.value.keeper.price }!!.key
                state = Avenue.assign(state, lot, keeper)
            }
        }
        return state
    }

    private fun playDay(start: AvenueState, plan: Plan, random: Random): Pair<AvenueState, AvenueBooks> {
        var state = if (plan == Plan.CARELESS && random.nextInt(3) > 0) start else grow(start, random)
        for (lot in state.shops.keys) state = Avenue.price(state, lot, pricing(plan, state, state.shops.getValue(lot), random))
        for (lot in state.shops.keys.sorted()) {
            val expected = Avenue.crowd(state, Avenue.trend(state.seed, state.day))
            val total = state.shops.keys.sumOf { Avenue.appeal(state, it, Avenue.trend(state.seed, state.day)) }
            val shop = state.shops.getValue(lot)
            val want = if (plan == Plan.CARELESS) random.nextInt(shop.capacity + 1)
            else (expected * Avenue.appeal(state, lot, Avenue.trend(state.seed, state.day)) / total * Avenue.accepts(shop, Avenue.trend(state.seed, state.day)) / 100).toInt() + 1
            if (want > shop.stock) state = Avenue.stock(state, lot, want - shop.stock)
        }
        var day = Avenue.openDay(state, state.seed * 997 + state.day)
        while (!day.over) {
            day = Avenue.tick(day, 2_000)
            if (plan != Plan.CARELESS) day.shops.forEach { (lot, shop) -> if (shop.stock <= 1 && day.coming(lot) == 0 && day.millis < 45_000 && day.shoppers.drop(day.results.size).count { it.lot == lot } > 1) day = Avenue.restock(day, lot) }
        }
        val (next, done) = Avenue.close(state, day)
        return next to done.books!!
    }

    private fun run(plan: Plan, seed: Long, days: Int = 100, each: (AvenueState, AvenueBooks) -> Unit = { _, _ -> }): AvenueState {
        var state = Avenue.start(seed)
        val random = Random(seed + plan.ordinal)
        repeat(days) {
            val (next, books) = playDay(state, plan, random)
            state = next
            each(state, books)
        }
        return state
    }

    private fun worth(state: AvenueState): Int = state.money + state.shops.values.sumOf { it.stock * it.cost }

    private fun spent(state: AvenueState): Int = state.hired.sumOf { it.price } +
        listOf(300, 700, 1_500, 3_000).take(state.shops.size - 2).sum() + state.shops.values.sumOf { listOf(0, 800, 4_300)[it.level - 1] }

    private fun rush(day: AvenueDay): AvenueDay = Avenue.tick(day, Avenue.RUSH_MILLIS)

    private fun stocked(state: AvenueState): AvenueState = state.shops.keys.fold(state) { s, lot -> Avenue.stock(s, lot, 24) }

    @Test
    fun aNewAvenueHasTwoShopsAndRoomForSix() {
        assertEquals(setOf(AvenueKind.MARKET, AvenueKind.CAFE), fresh.shops.values.map { it.kind }.toSet())
        assertEquals(Avenue.START_MONEY, fresh.money)
        assertEquals(1, fresh.rank)
        assertEquals(6, Avenue.LOTS)
        assertEquals(listOf(531, 511, 548, 572), AvenueKind.entries.map { Avenue.keeperOf(it).species })
        AvenueKind.entries.forEach { assertEquals(Avenue.LEVEL_MOST, it.goods.size) }
    }

    @Test
    fun everyGoodEarnsMoreTheDearerItIsSold() {
        AvenueKind.entries.flatMap { it.goods }.forEach { good ->
            assertTrue(good.cost < good.cheap && good.cheap < good.fair && good.fair < good.dear, good.item)
        }
    }

    @Test
    fun stockCostsMoneyAndCanBeHandedBack() {
        val bought = Avenue.stock(fresh, 0, Avenue.STEP)
        assertEquals(Avenue.STEP, bought.shops.getValue(0).stock)
        assertEquals(fresh.money - Avenue.STEP * bought.shops.getValue(0).cost, bought.money)
        assertEquals(fresh.money, Avenue.stock(bought, 0, -Avenue.STEP).money)
        assertEquals(0, Avenue.stock(bought, 0, -Avenue.STEP).bought)
        assertEquals(12, Avenue.stock(rich, 0, 100).shops.getValue(0).stock)
        assertEquals(0, Avenue.stock(fresh.copy(money = 0), 0, 3).shops.getValue(0).stock)
    }

    @Test
    fun aRushIsPureAndSellsOnlyWhatIsOnTheShelf() {
        val state = stocked(fresh)
        val day = Avenue.openDay(state, 3)
        val once = rush(day)
        var slowly = day
        repeat(600) { slowly = Avenue.tick(slowly, 100) }
        assertEquals(once, slowly)
        assertEquals(once.shoppers.size, once.results.size)
        assertEquals(once.results.count { it.sold != null }, state.shops.values.sumOf { it.stock } - once.shops.values.sumOf { it.stock })
        assertEquals(state.money + once.sales, once.money)
    }

    @Test
    fun anEmptyShelfAndADearPriceSendShoppersAway() {
        assertTrue(rush(Avenue.openDay(fresh, 3)).results.all { it == AvenueResult.OUT })
        var state = stocked(rich)
        state = state.shops.keys.fold(state) { s, lot -> Avenue.price(s, lot, AvenuePrice.DEAR) }
        val results = (1L..20L).flatMap { rush(Avenue.openDay(state, it)).results }
        assertTrue(results.any { it == AvenueResult.COSTLY } && results.any { it == AvenueResult.DEAR })
    }

    @Test
    fun aPriceChangedInTheRushCountsForLaterShoppers() {
        var day = Avenue.openDay(stocked(rich), 3)
        day = Avenue.tick(day, 20_000)
        val early = day.results
        day = day.shops.keys.fold(day) { d, lot -> Avenue.reprice(rich, d, lot, AvenuePrice.CHEAP) }
        val later = rush(day).results
        assertEquals(early, later.take(early.size))
        assertTrue(later.drop(early.size).none { it == AvenueResult.COSTLY || it == AvenueResult.DEAR || it == AvenueResult.FAIR })
    }

    @Test
    fun aPriceChangedInTheRushChangesWhoIsStillToCome() {
        val fair = stocked(rich)
        val cheap = fair.shops.keys.fold(fair) { s, lot -> Avenue.price(s, lot, AvenuePrice.CHEAP) }
        fun late(day: AvenueDay) = day.shoppers.filter { it.at > Avenue.WALK_MILLIS }
        fun swapped(from: AvenueState, to: AvenuePrice) = from.shops.keys.fold(Avenue.openDay(from, 3)) { d, lot -> Avenue.reprice(from, d, lot, to) }
        assertEquals(late(Avenue.openDay(fair, 3)), late(swapped(cheap, AvenuePrice.FAIR)))
        assertEquals(late(Avenue.openDay(cheap, 3)), late(swapped(fair, AvenuePrice.CHEAP)))
        val middle = Avenue.tick(Avenue.openDay(fair, 3), 20_000)
        val changed = Avenue.reprice(fair, middle, 0, AvenuePrice.CHEAP)
        assertTrue(middle.shoppers != changed.shoppers)
        fun inside(day: AvenueDay) = day.shoppers.filter { it.at <= 20_000 + Avenue.WALK_MILLIS }
        assertEquals(inside(middle), inside(changed))
        assertEquals(changed.shoppers.sortedBy { it.at }, changed.shoppers)
        assertEquals(middle.shoppers, Avenue.reprice(fair, changed, 0, AvenuePrice.FAIR).shoppers)
    }

    @Test
    fun openingCheapAndRaisingThePriceAtOnceDoesNotPay() {
        fun earned(from: AvenuePrice, to: AvenuePrice): Int = (1L..200L).sumOf { seed ->
            val base = stocked(Avenue.start(seed).copy(money = 10_000, day = (seed % 60).toInt() + 1))
            val state = base.shops.keys.fold(base) { s, lot -> Avenue.price(s, lot, from) }
            rush(state.shops.keys.fold(Avenue.openDay(state, seed)) { d, lot -> Avenue.reprice(state, d, lot, to) }).sales
        }
        val honest = earned(AvenuePrice.FAIR, AvenuePrice.FAIR)
        val bait = earned(AvenuePrice.CHEAP, AvenuePrice.FAIR)
        assertTrue(bait < honest * 106 / 100, "$bait $honest")
    }

    @Test
    fun aRestockArrivesAfterAWhileAndIsNeverLost() {
        var day = Avenue.openDay(stocked(rich), 3)
        day = day.shops.keys.fold(day) { d, lot -> d.copy(shops = d.shops + (lot to d.shops.getValue(lot).copy(stock = 0))) }
        val ordered = Avenue.restock(day, 0)
        assertEquals(Avenue.RESTOCK, ordered.coming(0))
        assertEquals(0, ordered.shops.getValue(0).stock)
        assertEquals(day.money - Avenue.RESTOCK * day.shops.getValue(0).cost, ordered.money)
        assertEquals(Avenue.RESTOCK * day.shops.getValue(0).cost, ordered.spent)
        assertEquals(Avenue.RESTOCK, Avenue.restockCount(ordered, 0).coerceAtMost(Avenue.RESTOCK))
        val late = Avenue.restock(Avenue.tick(day, Avenue.RUSH_MILLIS - 1), 0)
        val closed = Avenue.close(rich, rush(late)).second
        assertEquals(Avenue.RESTOCK, closed.shops.getValue(0).stock)
    }

    @Test
    fun booksAddUpAndADayPaysOnce() {
        val state = stocked(fresh)
        val day = rush(Avenue.openDay(state, 3))
        val (next, done) = Avenue.close(state, day)
        val books = done.books!!
        assertEquals(books.sales - books.stock - books.pay, books.net)
        assertEquals(day.money - books.pay + books.help, next.money)
        assertEquals(2, next.day)
        assertEquals(books.points, next.points)
        assertEquals(next to done, Avenue.close(next, done))
        assertNull(Avenue.close(state, Avenue.openDay(state, 3)).second.books)
    }

    @Test
    fun flowersWiltAndDrinksHalfSpoilButGoodsKeep() {
        fun shop(kind: AvenueKind, keeper: AvenueKeeper) = AvenueShop(kind, keeper, stock = 8)
        assertEquals(0, Avenue.spoils(shop(AvenueKind.MARKET, AvenueKeeper.AUDINO)))
        assertEquals(0, Avenue.spoils(shop(AvenueKind.ANTIQUE, AvenueKeeper.MINCCINO)))
        assertEquals(4, Avenue.spoils(shop(AvenueKind.CAFE, AvenueKeeper.AUDINO)))
        assertEquals(2, Avenue.spoils(shop(AvenueKind.CAFE, AvenueKeeper.PANSAGE)))
        assertEquals(8, Avenue.spoils(shop(AvenueKind.FLOWER, AvenueKeeper.PETILIL)))
    }

    @Test
    fun aDifferentShopNextDoorHelpsAndTheSameOneHurts() {
        val trend = AvenueTrend.PAYDAY
        fun with(other: AvenueKind) = fresh.copy(shops = mapOf(0 to fresh.shops.getValue(0), 1 to AvenueShop(other, AvenueKeeper.PANSAGE)))
        assertTrue(Avenue.appeal(with(AvenueKind.CAFE), 0, trend) > Avenue.appeal(with(AvenueKind.MARKET), 0, trend))
        assertEquals(1, Avenue.helpers(with(AvenueKind.CAFE), 0))
        assertEquals(1, Avenue.rivals(with(AvenueKind.MARKET), 0))
        assertEquals(listOf(0, 3, 4), Avenue.neighbours(2))
    }

    @Test
    fun shinyKeepersDrawMoreShoppers() {
        val plain = fresh.copy(shiny = emptySet())
        val shiny = plain.copy(shiny = setOf(AvenueKeeper.AUDINO))
        assertTrue(Avenue.appeal(shiny, 0, AvenueTrend.PAYDAY) > Avenue.appeal(plain, 0, AvenueTrend.PAYDAY))
        assertTrue(Avenue.crowd(shiny, AvenueTrend.PAYDAY) > Avenue.crowd(plain, AvenueTrend.PAYDAY))
    }

    @Test
    fun theTrendIsFixedPerDayAndTheHintIsUsuallyRight() {
        assertEquals(Avenue.trend(7, 4), Avenue.trend(7, 4))
        val right = (1..400).count { Avenue.hint(7, it) == Avenue.trend(7, it + 1) }
        assertTrue(right in 260..340, "$right")
    }

    @Test
    fun lotsUpgradesAndKeepersCostMoneyAndWaitForRank() {
        val state = rich.copy(points = 0)
        assertEquals(state, Avenue.upgrade(state, 0))
        assertEquals(2, Avenue.upgrade(rich, 0).shops.getValue(0).level)
        val three = Avenue.open(rich, 2, AvenueKind.FLOWER)
        assertEquals(AvenueKeeper.PETILIL, three.shops.getValue(2).keeper)
        assertEquals(rich.money - 300, three.money)
        val four = Avenue.open(three, 3, AvenueKind.ANTIQUE)
        assertEquals(four, Avenue.open(four, 4, AvenueKind.CAFE))
        val hired = Avenue.assign(four, 0, AvenueKeeper.LILLIPUP)
        assertEquals(AvenueKeeper.LILLIPUP, hired.shops.getValue(0).keeper)
        assertEquals(listOf(AvenueKeeper.AUDINO), Avenue.free(hired))
        assertEquals(AvenueKeeper.AUDINO, Avenue.open(hired, 4, AvenueKind.CAFE).shops.getValue(4).keeper)
        val swapped = Avenue.assign(hired, 0, AvenueKeeper.PANSAGE)
        assertEquals(AvenueKeeper.LILLIPUP, swapped.shops.getValue(1).keeper)
    }

    @Test
    fun noTradeOfStockOrKeepersMakesMoney() {
        fun worth(s: AvenueState) = s.money + s.shops.values.sumOf { it.stock * it.cost }
        var state = Avenue.stock(Avenue.assign(rich, 0, AvenueKeeper.MINCCINO), 0, 12)
        val before = worth(state)
        state = Avenue.assign(state, 0, AvenueKeeper.AUDINO)
        assertEquals(before, worth(state))
        val cost = Avenue.levelPrice(state.shops.getValue(0))!!
        assertEquals(before - cost, worth(Avenue.upgrade(Avenue.stock(state, 0, 12), 0)))
    }

    @Test
    fun movingSwapsShops() {
        val moved = Avenue.move(fresh, 0, 4)
        assertEquals(AvenueKind.MARKET, moved.shops.getValue(4).kind)
        assertTrue(0 !in moved.shops)
        assertEquals(AvenueKind.CAFE, Avenue.move(fresh, 0, 1).shops.getValue(0).kind)
    }

    @Test
    fun aBrokePlayerCanAlwaysStartTradingAgain() {
        val broke = fresh.copy(money = 0)
        val (next, done) = Avenue.close(broke, rush(Avenue.openDay(broke, 3)))
        assertEquals(Avenue.FLOOR, next.money)
        assertEquals(Avenue.FLOOR, done.books!!.help)
        assertTrue(Avenue.stock(next, 0, 3).shops.getValue(0).stock == 3)
        assertTrue(!Avenue.affords(next, 1))
    }

    @Test
    fun anOpenDaySurvivesASave() {
        val day = Avenue.tick(Avenue.restock(Avenue.openDay(stocked(rich), 3), 0), 30_000)
        val text = Json.encodeToString(AvenueDay.serializer(), day)
        assertEquals(day, Json.decodeFromString(AvenueDay.serializer(), text))
        val state = Json.encodeToString(AvenueState.serializer(), rich)
        assertEquals(rich, Json.decodeFromString(AvenueState.serializer(), state))
        assertNotNull(Json.decodeFromString(WorldData.serializer(), "{}").avenue)
    }

    @Test
    fun eachPriceIsBestOnSomeDaysAndSmartPricingPays() {
        val wins = mutableMapOf<AvenuePrice, Int>()
        for (seed in 1L..200L) {
            var state = Avenue.start(seed)
            repeat((seed % 30).toInt()) { state = playDay(state, Plan.SMART, Random(seed)).first }
            val best = AvenuePrice.entries.maxBy { price ->
                var s = state.shops.keys.fold(state) { s, lot -> Avenue.price(s, lot, price) }
                s = s.shops.keys.fold(s.copy(money = s.money + 100_000)) { grown, lot -> Avenue.stock(grown, lot, 24) }
                val day = rush(Avenue.openDay(s, seed))
                day.sales - day.shops.entries.sumOf { (lot, shop) -> (s.shops.getValue(lot).stock - shop.stock) * shop.cost } - day.shops.values.sumOf { Avenue.spoils(it) * it.cost }
            }
            wins.merge(best, 1, Int::plus)
        }
        AvenuePrice.entries.forEach { assertTrue((wins[it] ?: 0) >= 20, "$wins") }
        val smart = (1L..3L).sumOf { run(Plan.SMART, it).let { s -> worth(s) + spent(s) } }
        listOf(Plan.CHEAP, Plan.FAIR, Plan.DEAR, Plan.CARELESS).forEach { plan ->
            assertTrue(smart > (1L..3L).sumOf { run(plan, it).let { s -> worth(s) + spent(s) } }, "$plan")
        }
    }

    @Test
    fun moneyNeitherRunsAwayNorStopsAndThereIsStillSomethingToBuyAfterSixtyDays() {
        for (seed in 1L..4L) for (plan in Plan.entries) {
            var low = Int.MAX_VALUE
            var high = 0
            var everything: Int? = null
            run(plan, seed) { s, _ ->
                low = minOf(low, worth(s))
                high = maxOf(high, s.money)
                if (everything == null && s.hired.size == AvenueKeeper.entries.size && s.shops.size == Avenue.LOTS && s.shops.values.all { it.level == Avenue.LEVEL_MOST }) everything = s.day
            }
            assertTrue(low >= Avenue.FLOOR, "$plan $seed $low")
            assertTrue(high < 120_000, "$plan $seed $high")
            assertTrue(everything == null || everything!! > 60, "$plan $seed $everything")
        }
    }

    @Test
    fun botReport() {
        for (plan in Plan.entries) {
            val line = StringBuilder()
            var everything = 0
            val state = run(plan, 11) { s, b ->
                if ((s.day - 1) % 10 == 0 || s.day - 1 == 1) line.append("\n  d${s.day - 1} money ${s.money} rank ${s.rank} shops ${s.shops.size} levels ${s.shops.values.sumOf { it.level }} keepers ${s.hired.size} net ${b.net} sold ${b.sold}/${b.shoppers}")
                if (everything == 0 && s.hired.size == AvenueKeeper.entries.size) everything = s.day
            }
            println("BOT $plan spent ${spent(state)} allKeepers $everything $line")
        }
        for (seed in 1L..6L) println("BOT seed $seed " + Plan.entries.joinToString { "$it ${run(it, seed).let { s -> worth(s) + spent(s) }}" })
    }
}
