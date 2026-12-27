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
    private val rich = fresh.copy(money = 100_000, points = 40_000)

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

    private fun wanted(state: AvenueState, lot: Int, good: Int, trend: AvenueTrend = Avenue.trend(state.seed, state.day)): Double {
        val shop = state.shops.getValue(lot)
        return Avenue.expected(state, lot, trend) * Avenue.wants(shop, trend)[good] * Avenue.accepts(shop, trend) / 100
    }

    private fun stockUp(start: AvenueState, plan: Plan, random: Random): AvenueState {
        var state = start
        for (lot in state.shops.keys.sorted()) {
            val shop = state.shops.getValue(lot)
            for (good in shop.goods.indices) {
                val want = if (plan == Plan.CARELESS) random.nextInt(shop.capacity + 1) else shop.capacity
                val more = want - state.shops.getValue(lot).stock(good)
                if (more > 0) state = Avenue.stock(state, lot, good, more)
            }
        }
        return state
    }

    private fun restocked(state: AvenueState, start: AvenueDay): AvenueDay {
        var day = start
        for ((lot, shop) in start.shops) for (good in shop.goods.indices) {
            val still = wanted(state, lot, good, day.trend) * (57_000 - day.millis - Avenue.DELIVERY_MILLIS) / 52_000.0
            val held = day.shops.getValue(lot).stock(good) + day.coming(lot, good)
            val enough = still >= 0.3
            if (held <= 1 && day.coming(lot, good) == 0 && enough) day = Avenue.restock(day, lot, good)
        }
        return day
    }

    private fun playDay(start: AvenueState, plan: Plan, random: Random, watches: Boolean = plan == Plan.CARELESS): Pair<AvenueState, AvenueBooks> {
        var state = if (plan == Plan.CARELESS && random.nextInt(3) > 0) start else grow(start, random)
        for (lot in state.shops.keys) state = Avenue.price(state, lot, pricing(plan, state, state.shops.getValue(lot), random))
        state = stockUp(state, plan, random)
        var day = Avenue.openDay(state, state.seed * 997 + state.day)
        while (!day.over) {
            day = Avenue.tick(day, 1_000)
            if (!watches) day = restocked(state, day)
        }
        val (next, done) = Avenue.close(state, day)
        return next to done.books!!
    }

    private fun run(plan: Plan, seed: Long, days: Int = 100, watches: Boolean = plan == Plan.CARELESS, each: (AvenueState, AvenueBooks) -> Unit = { _, _ -> }): AvenueState {
        var state = Avenue.start(seed)
        val random = Random(seed + plan.ordinal)
        repeat(days) {
            val (next, books) = playDay(state, plan, random, watches)
            state = next
            each(state, books)
        }
        return state
    }

    private fun worth(state: AvenueState): Int = state.money + state.shops.values.sumOf { it.worth }

    private fun spent(state: AvenueState): Int = state.hired.sumOf { it.price } +
        listOf(800, 3_000, 10_000, 25_000).take(state.shops.size - 2).sum() + state.shops.values.sumOf { listOf(0, 5_000, 30_000)[it.level - 1] }

    private fun rush(day: AvenueDay): AvenueDay = Avenue.tick(day, Avenue.RUSH_MILLIS)

    private fun stocked(state: AvenueState): AvenueState = state.shops.keys.fold(state) { s, lot -> Avenue.fill(s, lot) }

    private fun AvenueDay.bare(): AvenueDay = copy(shops = shops.mapValues { (_, shop) -> shop.copy(shelves = emptyList()) })

    @Test
    fun aNewAvenueHasTwoShopsAndRoomForSix() {
        assertEquals(setOf(AvenueKind.MARKET, AvenueKind.CAFE), fresh.shops.values.map { it.kind }.toSet())
        assertEquals(Avenue.START_MONEY, fresh.money)
        assertEquals(1, fresh.rank)
        assertEquals(6, Avenue.LOTS)
        assertEquals(listOf(531, 511, 548, 572), AvenueKind.entries.map { Avenue.keeperOf(it).species })
        AvenueKind.entries.forEach { kind ->
            assertEquals(listOf(2, 3, 4), (1..Avenue.LEVEL_MOST).map { AvenueShop(kind, Avenue.keeperOf(kind), it).goods.size })
        }
        val items = AvenueKind.entries.flatMap { it.goods }.map { it.item }
        assertEquals(items.size, items.toSet().size)
        AvenueTrend.entries.mapNotNull { it.good }.forEach { good -> assertTrue(AvenueKind.entries.any { kind -> kind.goods.take(2).any { it.item == good } }, good) }
    }

    @Test
    fun everyGoodEarnsMoreTheDearerItIsSold() {
        AvenueKind.entries.flatMap { it.goods }.forEach { good ->
            assertTrue(good.cost < good.cheap && good.cheap < good.fair && good.fair < good.dear, good.item)
        }
    }

    @Test
    fun stockCostsMoneyAndCanBeHandedBackGoodByGood() {
        val shop = fresh.shops.getValue(0)
        val bought = Avenue.stock(fresh, 0, 1, 2)
        assertEquals(listOf(0, 2), bought.shops.getValue(0).goods.indices.map { bought.shops.getValue(0).stock(it) })
        assertEquals(fresh.money - 2 * shop.cost(1), bought.money)
        assertEquals(fresh.money, Avenue.stock(bought, 0, 1, -2).money)
        assertEquals(0, Avenue.stock(bought, 0, 1, -2).bought)
        assertEquals(shop.capacity, Avenue.stock(rich, 0, 0, 100).shops.getValue(0).stock(0))
        assertEquals(shop.capacity * shop.goods.size, Avenue.fill(rich, 0).shops.getValue(0).stocked)
        assertEquals(0, Avenue.stock(fresh.copy(money = 0), 0, 0, 3).shops.getValue(0).stocked)
        assertEquals(fresh, Avenue.stock(fresh, 0, 2, 3))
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
        assertEquals(once.results.count { it.sold != null }, state.shops.values.sumOf { it.stocked } - once.shops.values.sumOf { it.stocked })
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
    fun aRestockFillsOneShelfAfterAWhileAndIsNeverLost() {
        val day = Avenue.openDay(stocked(rich), 3).bare()
        val shop = day.shops.getValue(0)
        val ordered = Avenue.restock(day, 0, 1)
        assertEquals(shop.capacity, ordered.coming(0, 1))
        assertEquals(0, ordered.coming(0, 0))
        assertEquals(0, ordered.shops.getValue(0).stocked)
        assertEquals(day.money - shop.capacity * shop.cost(1), ordered.money)
        assertEquals(shop.capacity * shop.cost(1), ordered.spent)
        assertEquals(0, Avenue.restockCount(ordered, 0, 1))
        val late = Avenue.restock(Avenue.tick(day, Avenue.RUSH_MILLIS - 1), 0, 0)
        val closed = Avenue.close(rich, rush(late)).second
        assertEquals(shop.capacity, closed.shops.getValue(0).stock(0))
    }

    @Test
    fun theSignShowsAnEmptyShelfBeforeOneAlreadyOnItsWay() {
        val day = Avenue.openDay(stocked(rich), 3).bare()
        assertEquals(1, Avenue.restock(day, 0, 0).lowest(0))
        assertEquals(0, Avenue.restock(day, 0, 1).lowest(0))
    }

    @Test
    fun aBargainDayPaysBestAtCheapWithoutPullingShoppersFromOtherShops() {
        val gains = AvenuePrice.entries.associateWith { 0 }.toMutableMap()
        for (seed in 1L..4L) {
            var state = Avenue.start(seed)
            repeat(50) {
                if (Avenue.trend(state.seed, state.day) == AvenueTrend.BARGAIN) AvenuePrice.entries.forEach { price ->
                    val priced = state.shops.keys.fold(state) { s, lot -> Avenue.price(s, lot, price) }
                    var day = Avenue.openDay(stockUp(priced, Plan.FAIR, Random(1)), seed)
                    while (!day.over) day = restocked(priced, Avenue.tick(day, 1_000))
                    gains[price] = gains.getValue(price) + worth(Avenue.close(state, day).first) - worth(state)
                }
                state = playDay(state, Plan.SMART, Random(seed)).first
            }
        }
        assertEquals(AvenuePrice.CHEAP, gains.maxBy { it.value }.key, "$gains")
    }

    @Test
    fun everyShopperWantsOneGoodOfTheirShopAndTheTrendFavoursItsOwn() {
        val state = rich.copy(shops = rich.shops.mapValues { it.value.copy(level = 3) })
        val day = Avenue.openDay(state, 3)
        assertTrue(day.shoppers.all { it.good in day.shops.getValue(it.lot).goods.indices })
        assertTrue(day.shoppers.map { it.lot to it.good }.toSet().size > state.shops.size)
        val market = state.shops.getValue(0)
        val rain = Avenue.wants(market, AvenueTrend.RAIN)
        assertEquals("potion", market.goods[rain.indexOf(rain.max())].item)
        val payday = Avenue.wants(market, AvenueTrend.PAYDAY)
        assertEquals("revive", market.goods[payday.indexOf(payday.max())].item)
        assertEquals(1.0, rain.sum(), 1e-9)
    }

    @Test
    fun eachCheapShopBringsThreeMoreShoppersAndNoOtherShopLosesAny() {
        for (trend in AvenueTrend.entries) {
            val one = Avenue.price(rich, 0, AvenuePrice.CHEAP)
            val two = Avenue.price(one, 1, AvenuePrice.CHEAP)
            assertEquals(Avenue.crowd(rich, trend) + 3, Avenue.crowd(one, trend))
            assertEquals(Avenue.crowd(rich, trend) + 6, Avenue.crowd(two, trend))
            assertEquals(Avenue.expected(rich, 1, trend), Avenue.expected(one, 1, trend), 1e-9)
            assertEquals(Avenue.expected(rich, 0, trend) + 3, Avenue.expected(one, 0, trend), 1e-9)
        }
        val day = Avenue.openDay(Avenue.price(rich, 0, AvenuePrice.CHEAP), 3)
        assertEquals(Avenue.crowd(Avenue.price(rich, 0, AvenuePrice.CHEAP), day.trend), day.shoppers.size)
        assertEquals(day.shoppers.sortedBy { it.at }, day.shoppers)
    }

    @Test
    fun theNextRankSaysHowFarItIs() {
        assertEquals(200, Avenue.toNextRank(fresh))
        assertEquals(500, Avenue.toNextRank(fresh.copy(points = 200)))
        assertNull(Avenue.toNextRank(rich))
    }

    @Test
    fun anAvenueSavedBeforeShelvesHadGoodsStillOpens() {
        val json = Json { ignoreUnknownKeys = true }
        val old = """{"seed":7,"money":900,"shops":{"0":{"kind":"MARKET","keeper":"AUDINO","level":3,"stock":20}}}"""
        val state = json.decodeFromString(AvenueState.serializer(), old)
        assertEquals(0, state.shops.getValue(0).stocked)
        val oldDay = """{"seed":1,"day":1,"trend":"HOT","money":900,"millis":0,"shops":{"0":{"kind":"CAFE","keeper":"PANSAGE","stock":9}},"shoppers":[{"lot":0,"at":5000,"roll":1,"look":2}],"deliveries":[{"lot":0,"at":100,"count":2}]}"""
        val done = rush(json.decodeFromString(AvenueDay.serializer(), oldDay))
        assertEquals(1, done.results.size)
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
        assertEquals(rich.money - 800, three.money)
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
        fun worth(s: AvenueState) = s.money + s.shops.values.sumOf { it.worth }
        var state = Avenue.fill(Avenue.assign(rich, 0, AvenueKeeper.MINCCINO), 0)
        val before = worth(state)
        state = Avenue.assign(state, 0, AvenueKeeper.AUDINO)
        assertEquals(before, worth(state))
        val cost = Avenue.levelPrice(state.shops.getValue(0))!!
        assertEquals(before - cost, worth(Avenue.upgrade(Avenue.fill(state, 0), 0)))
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
        assertEquals(3, Avenue.stock(next, 0, 0, 3).shops.getValue(0).stock(0))
        assertTrue(!Avenue.affords(next, 1))
    }

    @Test
    fun anOpenDaySurvivesASave() {
        val day = Avenue.tick(Avenue.restock(Avenue.openDay(stocked(rich), 3).bare(), 0, 0), 30_000)
        val text = Json.encodeToString(AvenueDay.serializer(), day)
        assertEquals(day, Json.decodeFromString(AvenueDay.serializer(), text))
        val state = Json.encodeToString(AvenueState.serializer(), rich)
        assertEquals(rich, Json.decodeFromString(AvenueState.serializer(), state))
        assertNotNull(Json.decodeFromString(WorldData.serializer(), "{}").avenue)
    }

    @Test
    fun eachPriceIsBestOnSomeDays() {
        val wins = mutableMapOf<AvenuePrice, Int>()
        for (seed in 1L..200L) {
            var state = Avenue.start(seed)
            repeat((seed % 30).toInt()) { state = playDay(state, Plan.SMART, Random(seed)).first }
            val best = AvenuePrice.entries.maxBy { price ->
                var s = state.shops.keys.fold(state) { s, lot -> Avenue.price(s, lot, price) }
                s = stocked(s.copy(money = s.money + 100_000))
                val day = rush(Avenue.openDay(s, seed))
                day.sales - day.shops.entries.sumOf { (lot, shop) -> shop.goods.indices.sumOf { (s.shops.getValue(lot).stock(it) - shop.stock(it)) * shop.cost(it) } }
            }
            wins.merge(best, 1, Int::plus)
        }
        AvenuePrice.entries.forEach { assertTrue((wins[it] ?: 0) >= 10, "$wins") }
    }

    @Test
    fun readingTheTrendEarnsMostCheapRanksFastestAndRestockingPays() {
        data class Score(val money: Int, val points: Int)
        fun score(plan: Plan, watches: Boolean): Score {
            val ends = (1L..4L).map { run(plan, it, days = 60, watches = watches) }
            return Score(ends.sumOf { worth(it) + spent(it) }, ends.sumOf { it.points })
        }
        val plans = listOf(Plan.CHEAP, Plan.FAIR, Plan.DEAR, Plan.SMART)
        val scores = plans.associateWith { score(it, false) }
        assertEquals(Plan.SMART, plans.maxBy { scores.getValue(it).money }, "$scores")
        assertEquals(Plan.CHEAP, plans.maxBy { scores.getValue(it).points }, "$scores")
        assertTrue(scores.getValue(Plan.DEAR).points * 2 < scores.getValue(Plan.SMART).points, "$scores")
        plans.forEach { assertTrue(scores.getValue(it).money > score(it, true).money, "$it") }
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

    private fun checkIn(start: AvenueState, date: Int, random: Random): AvenueState {
        var state = grow(start, random)
        for (lot in state.shops.keys.sorted()) {
            val shop = state.shops.getValue(lot)
            val price = Avenue.roomPrice(shop)
            if (price != null && state.money > price + 800) state = Avenue.enlarge(state, lot)
            val trend = Avenue.trend(state.seed, date)
            val asked = if (trend == AvenueTrend.BARGAIN) AvenuePrice.CHEAP else if (trend == AvenueTrend.PAYDAY || trend.kind == shop.kind) AvenuePrice.DEAR else AvenuePrice.FAIR
            state = Avenue.price(state, lot, asked)
        }
        return Avenue.stockUpAll(state)
    }

    private data class Idle(val rankTen: Int, val everything: Int, val money: Int, val points: Int)

    private fun idle(seed: Long, visits: Int, rushes: Boolean, days: Int = 100): Idle {
        val day = 86_400_000L
        val start = 20_000 * day
        var state = Avenue.settle(Avenue.start(seed), start, 0).first
        val random = Random(seed)
        var rankTen = 0
        var everything = 0
        var earned = 0
        for (today in 0 until days) {
            val date = 20_000 + today
            for (visit in 0 until visits) {
                val (settled, away) = Avenue.settle(state, start + today * day + 7 * 3_600_000L + visit * 12 * 3_600_000L / visits, 0)
                earned += away.sales - away.cut
                state = checkIn(settled, date, random)
                if (rushes && visit == 0) {
                    var rush = Avenue.openDay(state, seed * 997 + today, date)
                    while (!rush.over) rush = restocked(state, Avenue.tick(rush, 1_000))
                    val (next, done) = Avenue.close(state, rush)
                    earned += done.books!!.sales - done.books.pay
                    state = checkIn(next, date, random)
                }
            }
            if (rankTen == 0 && state.rank >= 10) rankTen = today + 1
            if (everything == 0 && state.hired.size == AvenueKeeper.entries.size && state.shops.size == Avenue.LOTS && state.shops.values.all { it.level == Avenue.LEVEL_MOST }) everything = today + 1
        }
        return Idle(rankTen.takeIf { it > 0 } ?: days, everything.takeIf { it > 0 } ?: days, earned, state.points)
    }

    private fun average(visits: Int, rushes: Boolean): Idle {
        val all = (1L..8L).map { idle(it, visits, rushes) }
        return Idle(all.sumOf { it.rankTen } / 8, all.sumOf { it.everything } / 8, all.sumOf { it.money } / 8, all.sumOf { it.points } / 8)
    }

    @Test
    fun theAvenueIsAWeeksLongGoalAndRushHourHelpsWithoutBeingNeeded() {
        for (visits in 1..3) {
            val quiet = average(visits, rushes = false)
            val busy = average(visits, rushes = true)
            println("BOT idle $visits a day: $quiet, with Rush Hour $busy")
            assertTrue(quiet.rankTen in 70..99, "$visits $quiet")
            assertTrue(busy.rankTen in 55..75, "$visits $busy")
            assertTrue(busy.money * 100 in quiet.money * 115..quiet.money * 150, "$visits $quiet $busy")
            assertTrue(busy.everything > 60, "$visits $busy")
        }
    }
}
