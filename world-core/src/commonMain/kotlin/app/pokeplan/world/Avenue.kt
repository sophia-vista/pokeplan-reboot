package app.pokeplan.world

import app.pokeplan.core.pokemon.Shiny
import kotlin.random.Random
import kotlinx.serialization.Serializable

enum class AvenuePrice(val label: String, val accepts: Int, val crowd: Double, val points: Int) {
    CHEAP("Cheap", 100, 1.0, 3),
    FAIR("Fair", 75, 1.0, 2),
    DEAR("Dear", 40, 0.8, 1),
}

data class AvenueGood(val item: String, val label: String, val cost: Int, val cheap: Int, val fair: Int, val dear: Int, val spoils: Int = 0) {
    fun price(price: AvenuePrice): Int = when (price) {
        AvenuePrice.CHEAP -> cheap
        AvenuePrice.FAIR -> fair
        AvenuePrice.DEAR -> dear
    }
}

enum class AvenueKind(val label: String, val crowd: Double, val goods: List<AvenueGood>) {
    MARKET(
        "Market", 1.0,
        listOf(
            AvenueGood("potion", "Potion", 20, 30, 45, 65), AvenueGood("poke-ball", "Poké Ball", 12, 20, 30, 44),
            AvenueGood("super-potion", "Super Potion", 30, 45, 66, 95), AvenueGood("revive", "Revive", 45, 66, 98, 140),
        ),
    ),
    CAFE(
        "Café", 1.0,
        listOf(
            AvenueGood("fresh-water", "Fresh Water", 10, 17, 27, 40), AvenueGood("lemonade", "Lemonade", 15, 25, 40, 60, 50),
            AvenueGood("soda-pop", "Soda Pop", 22, 36, 58, 86, 50), AvenueGood("moomoo-milk", "Moomoo Milk", 30, 50, 78, 115, 100),
        ),
    ),
    FLOWER(
        "Flower shop", 0.9,
        listOf(
            AvenueGood("pink-nectar", "Pink Nectar", 10, 18, 28, 42, 100), AvenueGood("yellow-nectar", "Yellow Nectar", 15, 27, 42, 62, 100),
            AvenueGood("red-nectar", "Red Nectar", 18, 32, 50, 75, 50), AvenueGood("purple-nectar", "Purple Nectar", 22, 38, 60, 90, 100),
        ),
    ),
    ANTIQUE(
        "Antique shop", 0.45,
        listOf(
            AvenueGood("relic-copper", "Relic Copper", 40, 60, 88, 128), AvenueGood("relic-vase", "Relic Vase", 60, 90, 130, 190),
            AvenueGood("relic-band", "Relic Band", 90, 135, 192, 280), AvenueGood("relic-crown", "Relic Crown", 120, 180, 255, 370),
        ),
    ),
}

enum class AvenueKnack(val label: String) {
    SELLS("sells faster"),
    FRESH("wastes less"),
    DRAWS("draws shoppers"),
    THRIFT("buys cheaper"),
    HAGGLE("haggles well"),
}

enum class AvenueKeeper(val species: Int, val knacks: List<AvenueKnack>, val price: Int, val rank: Int) {
    AUDINO(531, listOf(AvenueKnack.SELLS), 0, 1),
    PANSAGE(511, listOf(AvenueKnack.FRESH), 0, 1),
    PETILIL(548, listOf(AvenueKnack.DRAWS), 0, 1),
    MINCCINO(572, listOf(AvenueKnack.THRIFT), 0, 1),
    LILLIPUP(506, listOf(AvenueKnack.THRIFT), 900, 2),
    PURRLOIN(509, listOf(AvenueKnack.HAGGLE), 1_500, 3),
    MUNNA(517, listOf(AvenueKnack.DRAWS), 2_500, 4),
    EMOLGA(587, listOf(AvenueKnack.SELLS, AvenueKnack.HAGGLE), 8_000, 5),
    CINCCINO(573, listOf(AvenueKnack.THRIFT, AvenueKnack.DRAWS), 10_000, 7),
    MUSHARNA(518, listOf(AvenueKnack.SELLS, AvenueKnack.DRAWS, AvenueKnack.FRESH), 14_000, 8),
}

enum class AvenueTrend(val words: String, val hint: String, val kind: AvenueKind?, val good: String? = null) {
    HOT("Hot day. Café sells more, Lemonade most.", "heat", AvenueKind.CAFE, "lemonade"),
    RAIN("Rainy day. Market sells more, Potions most.", "rain", AvenueKind.MARKET, "potion"),
    BLOOM("Flower festival. Pink Nectar sells most.", "flowers", AvenueKind.FLOWER, "pink-nectar"),
    COLLECT("Collectors in town. Vases sell most.", "collectors", AvenueKind.ANTIQUE, "relic-vase"),
    PAYDAY("Payday. Shoppers want the dearest goods.", "payday", null),
    BARGAIN("Bargain day. Cheap sells best.", "bargains", null),
}

@Serializable
data class AvenueShop(
    val kind: AvenueKind, val keeper: AvenueKeeper, val level: Int = 1, val shelves: List<Int> = emptyList(), val price: AvenuePrice = AvenuePrice.FAIR,
    val stored: List<Int> = emptyList(), val storeroom: Int = 0,
) {
    val goods: List<AvenueGood> get() = kind.goods.take(level.coerceIn(1, Avenue.LEVEL_MOST) + 1)
    val capacity: Int get() = Avenue.CAPACITY[level.coerceIn(1, Avenue.LEVEL_MOST) - 1]
    val stocked: Int get() = goods.indices.sumOf { stock(it) }
    val worth: Int get() = goods.indices.sumOf { (stock(it) + kept(it)) * cost(it) }
    val room: Int get() = Avenue.ROOM[storeroom.coerceIn(0, Avenue.ROOM.lastIndex)] + if (AvenueKnack.FRESH in keeper.knacks) Avenue.FRESH_ROOM else 0
    val lowest: Int get() = goods.indices.minBy { stock(it) }
    fun stock(good: Int): Int = shelves.getOrElse(good) { 0 }
    fun kept(good: Int): Int = stored.getOrElse(good) { 0 }
    fun keeping(good: Int, count: Int): AvenueShop = copy(stored = goods.indices.map { if (it == good) count else kept(it) })
    fun cost(good: Int): Int = goods[good].cost.let { if (AvenueKnack.THRIFT in keeper.knacks) it * (100 - Avenue.THRIFT_PERCENT) / 100 else it }
    fun holding(good: Int, count: Int): AvenueShop = copy(shelves = goods.indices.map { if (it == good) count else stock(it) })
}

@Serializable
data class AvenueState(
    val seed: Long = 0,
    val day: Int = 1,
    val money: Int = Avenue.START_MONEY,
    val points: Int = 0,
    val shops: Map<Int, AvenueShop> = Avenue.opening,
    val hired: Set<AvenueKeeper> = Avenue.starters,
    val shiny: Set<AvenueKeeper> = emptySet(),
    val sinceShiny: Int = 0,
    val bought: Int = 0,
    val settled: Long = 0,
) {
    val rank: Int get() = Avenue.RANK_POINTS.count { points >= it }
}

@Serializable
data class AvenueShopper(val lot: Int, val at: Int, val roll: Int, val look: Int, val good: Int = 0)

@Serializable
enum class AvenueResult(val sold: AvenuePrice?) {
    CHEAP(AvenuePrice.CHEAP), FAIR(AvenuePrice.FAIR), DEAR(AvenuePrice.DEAR), OUT(null), COSTLY(null),
}

@Serializable
data class AvenueDelivery(val lot: Int, val at: Int, val count: Int, val good: Int = 0)

@Serializable
data class AvenueBooks(
    val sales: Int, val stock: Int, val pay: Int, val net: Int, val sold: Int, val shoppers: Int,
    val spoiled: Int, val spoiledWorth: Int, val points: Int, val rank: Int? = null, val help: Int = 0,
)

@Serializable
data class AvenueDay(
    val seed: Long,
    val day: Int,
    val trend: AvenueTrend,
    val shoppers: List<AvenueShopper>,
    val shops: Map<Int, AvenueShop>,
    val money: Int,
    val millis: Int = 0,
    val results: List<AvenueResult> = emptyList(),
    val deliveries: List<AvenueDelivery> = emptyList(),
    val sales: Int = 0,
    val spent: Int = 0,
    val books: AvenueBooks? = null,
) {
    val over: Boolean get() = millis >= Avenue.RUSH_MILLIS
    fun coming(lot: Int, good: Int): Int = deliveries.filter { it.lot == lot && it.good == good }.sumOf { it.count }
    fun lowest(lot: Int): Int = shops.getValue(lot).let { shop -> shop.goods.indices.minWith(compareBy({ shop.stock(it) }, { coming(lot, it) })) }
}

object Avenue {
    const val LOTS = 6
    const val LEVEL_MOST = 3
    const val START_MONEY = 500
    const val FLOOR = 200
    const val RUSH_MILLIS = 60_000
    const val DELIVERY_MILLIS = 6_000
    const val WALK_MILLIS = 6_000
    const val CHEAP_EXTRA = 3
    const val FAVOURITE = 3.0
    const val THRIFT_PERCENT = 10
    const val SHOPPERS_MOST = 60
    const val SHINY_MINUTES = 60
    const val SHINY_GROWTH = 0.005
    const val HINT_RIGHT = 4
    const val SLOT_MILLIS = 600_000L
    const val SLOTS_PER_CROWD = 24
    const val KEEPER_CUT = 10
    const val FRESH_ROOM = 3
    val ROOM = listOf(3, 9, 15)
    val ROOM_PRICES = listOf(600, 2_500)
    val CAPACITY = listOf(3, 3, 4)
    val PAY = listOf(15, 60, 160)
    val RANK_POINTS = listOf(0, 40, 120, 280, 520, 900, 1_500, 2_300, 3_400, 5_000)
    private val LOT_PRICES = listOf(300, 700, 1_500, 3_000)
    private val LOT_RANKS = listOf(1, 1, 3, 4)
    private val LEVEL_PRICES = listOf(800, 3_500)
    private val LEVEL_RANKS = listOf(2, 5)
    private const val FIRST_SHOPPER = 5_000
    private const val LAST_SHOPPER = 57_000
    private const val LOOKS = 100

    val starters = setOf(AvenueKeeper.AUDINO, AvenueKeeper.PANSAGE, AvenueKeeper.PETILIL, AvenueKeeper.MINCCINO)
    val opening = mapOf(0 to AvenueShop(AvenueKind.MARKET, AvenueKeeper.AUDINO), 1 to AvenueShop(AvenueKind.CAFE, AvenueKeeper.PANSAGE))

    fun keeperOf(kind: AvenueKind): AvenueKeeper = when (kind) {
        AvenueKind.MARKET -> AvenueKeeper.AUDINO
        AvenueKind.CAFE -> AvenueKeeper.PANSAGE
        AvenueKind.FLOWER -> AvenueKeeper.PETILIL
        AvenueKind.ANTIQUE -> AvenueKeeper.MINCCINO
    }

    fun start(seed: Long): AvenueState {
        val random = Random(seed * 17 + 1)
        val shiny = starters.filter { Shiny.roll(random, SHINY_MINUTES) }.toSet()
        return AvenueState(seed = seed, shiny = shiny)
    }

    fun trend(seed: Long, day: Int): AvenueTrend = AvenueTrend.entries[Random(seed * 1_009 + day * 31L).nextInt(AvenueTrend.entries.size)]

    fun hint(seed: Long, day: Int): AvenueTrend {
        val random = Random(seed * 7_919 + day * 37L)
        val next = trend(seed, day + 1)
        return if (random.nextInt(HINT_RIGHT) > 0) next else AvenueTrend.entries.filter { it != next }.random(random)
    }

    fun neighbours(lot: Int): List<Int> = (0 until LOTS).filter { it != lot && (it / 2 == lot / 2 || (it % 2 == lot % 2 && (it / 2 - lot / 2) in -1..1)) }

    fun free(state: AvenueState): List<AvenueKeeper> = AvenueKeeper.entries.filter { k -> k in state.hired && state.shops.values.none { it.keeper == k } }

    fun lotPrice(state: AvenueState): Int? = LOT_PRICES.getOrNull(state.shops.size - opening.size)

    fun lotRank(state: AvenueState): Int = LOT_RANKS.getOrNull(state.shops.size - opening.size) ?: 1

    fun levelPrice(shop: AvenueShop): Int? = LEVEL_PRICES.getOrNull(shop.level - 1)

    fun levelRank(shop: AvenueShop): Int = LEVEL_RANKS.getOrNull(shop.level - 1) ?: 1

    fun affords(state: AvenueState, price: Int): Boolean = state.money - price >= FLOOR

    fun canOpen(state: AvenueState): Boolean {
        val price = lotPrice(state) ?: return false
        return affords(state, price) && state.rank >= lotRank(state) && free(state).isNotEmpty()
    }

    fun open(state: AvenueState, lot: Int, kind: AvenueKind): AvenueState {
        if (lot !in 0 until LOTS || lot in state.shops || !canOpen(state)) return state
        val keeper = keeperOf(kind).takeIf { it in free(state) } ?: free(state).first()
        return state.copy(money = state.money - (lotPrice(state) ?: 0), shops = state.shops + (lot to AvenueShop(kind, keeper)))
    }

    private fun emptied(state: AvenueState, lot: Int): AvenueState {
        val shop = state.shops[lot] ?: return state
        return state.copy(money = state.money + shop.worth, bought = state.bought - shop.worth, shops = state.shops + (lot to shop.copy(shelves = emptyList(), stored = emptyList())))
    }

    fun upgrade(state: AvenueState, lot: Int): AvenueState {
        val shop = state.shops[lot] ?: return state
        val price = levelPrice(shop) ?: return state
        if (state.rank < levelRank(shop)) return state
        val cleared = emptied(state, lot)
        if (!affords(cleared, price)) return state
        return cleared.copy(money = cleared.money - price, shops = cleared.shops + (lot to cleared.shops.getValue(lot).copy(level = shop.level + 1)))
    }

    fun canHire(state: AvenueState, keeper: AvenueKeeper): Boolean = keeper !in state.hired && state.rank >= keeper.rank && affords(state, keeper.price)

    fun assign(state: AvenueState, lot: Int, keeper: AvenueKeeper): AvenueState {
        val shop = state.shops[lot] ?: return state
        if (shop.keeper == keeper) return state
        var next = state
        if (keeper !in next.hired) {
            if (!canHire(next, keeper)) return state
            val shiny = Random(next.seed * 131 + keeper.ordinal).nextDouble() < Shiny.chance(SHINY_MINUTES, growth = SHINY_GROWTH * next.sinceShiny)
            next = next.copy(
                money = next.money - keeper.price, hired = next.hired + keeper,
                shiny = if (shiny) next.shiny + keeper else next.shiny, sinceShiny = if (shiny) 0 else next.sinceShiny + 1,
            )
        }
        val other = next.shops.entries.firstOrNull { it.value.keeper == keeper }?.key
        next = emptied(next, lot)
        if (other != null) next = emptied(next, other)
        val shops = next.shops.toMutableMap()
        if (other != null) shops[other] = shops.getValue(other).copy(keeper = shop.keeper)
        shops[lot] = shops.getValue(lot).copy(keeper = keeper)
        return next.copy(shops = shops)
    }

    fun move(state: AvenueState, from: Int, to: Int): AvenueState {
        if (from == to || from !in 0 until LOTS || to !in 0 until LOTS) return state
        val shops = (state.shops - from - to).toMutableMap()
        state.shops[from]?.let { shops[to] = it }
        state.shops[to]?.let { shops[from] = it }
        return state.copy(shops = shops)
    }

    fun stock(state: AvenueState, lot: Int, good: Int, change: Int): AvenueState {
        val shop = state.shops[lot] ?: return state
        if (good !in shop.goods.indices) return state
        val held = shop.stock(good)
        val cost = shop.cost(good)
        val count = if (change > 0) minOf(change, shop.capacity - held, state.money / cost).coerceAtLeast(0) else -minOf(-change, held)
        if (count == 0) return state
        return state.copy(money = state.money - count * cost, bought = state.bought + count * cost, shops = state.shops + (lot to shop.holding(good, held + count)))
    }

    fun fill(state: AvenueState, lot: Int): AvenueState {
        val shop = state.shops[lot] ?: return state
        return shop.goods.indices.fold(state) { s, good -> stock(s, lot, good, shop.capacity) }
    }

    fun price(state: AvenueState, lot: Int, price: AvenuePrice): AvenueState {
        val shop = state.shops[lot] ?: return state
        return state.copy(shops = state.shops + (lot to shop.copy(price = price)))
    }

    fun accepts(shop: AvenueShop, trend: AvenueTrend, price: AvenuePrice = shop.price): Int {
        var percent = if (trend == AvenueTrend.BARGAIN) when (price) {
            AvenuePrice.CHEAP -> 100
            AvenuePrice.FAIR -> 45
            AvenuePrice.DEAR -> 10
        } else price.accepts
        if (trend.kind == shop.kind || trend == AvenueTrend.PAYDAY) percent += 20
        if (AvenueKnack.SELLS in shop.keeper.knacks) percent += 10
        if (AvenueKnack.HAGGLE in shop.keeper.knacks && price == AvenuePrice.DEAR) percent += 20
        return percent.coerceIn(0, 100)
    }

    fun helpers(state: AvenueState, lot: Int): Int {
        val kind = state.shops[lot]?.kind ?: return 0
        return neighbours(lot).mapNotNull { state.shops[it]?.kind }.filter { it != kind }.distinct().size.coerceAtMost(2)
    }

    fun rivals(state: AvenueState, lot: Int): Int {
        val kind = state.shops[lot]?.kind ?: return 0
        return neighbours(lot).count { state.shops[it]?.kind == kind }
    }

    fun appeal(state: AvenueState, lot: Int, trend: AvenueTrend): Double {
        val shop = state.shops[lot] ?: return 0.0
        var appeal = shop.kind.crowd * shop.price.crowd
        if (trend.kind == shop.kind) appeal *= 2.2
        appeal *= (1.0 + 0.2 * helpers(state, lot) - 0.25 * rivals(state, lot)).coerceAtLeast(0.25)
        if (AvenueKnack.DRAWS in shop.keeper.knacks) appeal *= 1.35
        if (shop.keeper in state.shiny) appeal *= 1.25
        return appeal * (1.0 + 0.1 * (shop.level - 1))
    }

    fun crowd(state: AvenueState, trend: AvenueTrend): Int = passing(state, trend) + extra(state)

    fun extra(state: AvenueState): Int = CHEAP_EXTRA * state.shops.values.count { it.price == AvenuePrice.CHEAP }

    internal fun passing(state: AvenueState, trend: AvenueTrend): Int {
        val shops = state.shops.values
        val drawn = shops.sumOf {
            (it.level - 1) + (if (AvenueKnack.DRAWS in it.keeper.knacks) 2 else 0) + (if (it.keeper in state.shiny) 2 else 0) + (if (trend.kind == it.kind) 3 else 0)
        }
        return (8 + 4 * shops.size + 2 * (state.rank - 1) + drawn).coerceAtMost(SHOPPERS_MOST)
    }

    fun wants(shop: AvenueShop, trend: AvenueTrend): List<Double> {
        val goods = shop.goods
        val liked = when (trend) {
            AvenueTrend.PAYDAY -> goods.maxBy { it.cost }.item
            AvenueTrend.BARGAIN -> goods.minBy { it.cost }.item
            else -> trend.good
        }
        val weights = goods.map { if (it.item == liked) FAVOURITE else 1.0 }
        return weights.map { it / weights.sum() }
    }

    fun expected(state: AvenueState, lot: Int, trend: AvenueTrend): Double {
        val shop = state.shops[lot] ?: return 0.0
        val total = state.shops.keys.sumOf { appeal(state, it, trend) }
        return passing(state, trend) * appeal(state, lot, trend) / total + if (shop.price == AvenuePrice.CHEAP) CHEAP_EXTRA else 0
    }

    internal fun <T> pick(from: List<T>, weights: List<Double>, random: Random): T {
        var left = random.nextDouble() * weights.sum()
        var at = 0
        while (at < from.lastIndex && left >= weights[at]) left -= weights[at++]
        return from[at]
    }

    private fun visitors(state: AvenueState, trend: AvenueTrend, seed: Long): List<AvenueShopper> {
        val random = Random(seed)
        val lots = state.shops.keys.sorted()
        if (lots.isEmpty()) return emptyList()
        val weights = lots.map { appeal(state, it, trend) }
        val called = lots.filter { state.shops.getValue(it).price == AvenuePrice.CHEAP }.flatMap { lot -> List(CHEAP_EXTRA) { lot } }
        val stops = (List(passing(state, trend)) { pick(lots, weights, random) } + called).shuffled(random)
        val gap = (LAST_SHOPPER - FIRST_SHOPPER) / stops.size.coerceAtLeast(1)
        return stops.mapIndexed { i, lot ->
            val shop = state.shops.getValue(lot)
            AvenueShopper(
                lot, FIRST_SHOPPER + gap * i + random.nextInt(gap.coerceAtLeast(1)), random.nextInt(100), random.nextInt(LOOKS),
                pick(shop.goods.indices.toList(), wants(shop, trend), random),
            )
        }
    }

    fun openDay(state: AvenueState, seed: Long): AvenueDay {
        val trend = trend(state.seed, state.day)
        return AvenueDay(seed, state.day, trend, visitors(state, trend, seed), state.shops, state.money)
    }

    fun tick(day: AvenueDay, millis: Int): AvenueDay {
        if (day.books != null || millis <= 0 || day.over) return day
        val now = (day.millis + millis).coerceAtMost(RUSH_MILLIS)
        val shops = day.shops.toMutableMap()
        val waiting = day.deliveries.toMutableList()
        val results = day.results.toMutableList()
        var money = day.money
        var sales = day.sales
        fun deliver(until: Int) {
            waiting.filter { it.at <= until }.forEach { d -> shops[d.lot]?.let { shops[d.lot] = it.holding(d.good, it.stock(d.good) + d.count) } }
            waiting.removeAll { it.at <= until }
        }
        while (results.size < day.shoppers.size && day.shoppers[results.size].at <= now) {
            val shopper = day.shoppers[results.size]
            deliver(shopper.at)
            val shop = shops.getValue(shopper.lot)
            val good = shopper.good.coerceIn(shop.goods.indices)
            results += if (shop.stock(good) == 0) AvenueResult.OUT else if (shopper.roll >= accepts(shop, day.trend)) AvenueResult.COSTLY else {
                shops[shopper.lot] = shop.holding(good, shop.stock(good) - 1)
                money += shop.goods[good].price(shop.price)
                sales += shop.goods[good].price(shop.price)
                AvenueResult.entries.first { it.sold == shop.price }
            }
        }
        deliver(now)
        return day.copy(millis = now, shops = shops, deliveries = waiting, results = results, money = money, sales = sales)
    }

    fun restockCount(day: AvenueDay, lot: Int, good: Int): Int {
        val shop = day.shops[lot]?.takeIf { good in it.goods.indices } ?: return 0
        return minOf(shop.capacity - shop.stock(good) - day.coming(lot, good), day.money / shop.cost(good)).coerceAtLeast(0)
    }

    fun restock(day: AvenueDay, lot: Int, good: Int): AvenueDay {
        val count = restockCount(day, lot, good)
        if (day.over || day.books != null || count == 0) return day
        val cost = count * day.shops.getValue(lot).cost(good)
        return day.copy(money = day.money - cost, spent = day.spent + cost, deliveries = day.deliveries + AvenueDelivery(lot, day.millis + DELIVERY_MILLIS, count, good))
    }

    fun reprice(state: AvenueState, day: AvenueDay, lot: Int, price: AvenuePrice): AvenueDay {
        val shop = day.shops[lot] ?: return day
        if (day.over || day.books != null || shop.price == price) return day
        val shops = day.shops + (lot to shop.copy(price = price))
        val inside = day.millis + WALK_MILLIS
        val coming = visitors(state.copy(shops = shops), day.trend, day.seed).filter { it.at > inside }
        return day.copy(shops = shops, shoppers = day.shoppers.filter { it.at <= inside } + coming)
    }

    fun spoils(shop: AvenueShop, good: Int): Int {
        val gone = (shop.stock(good) * shop.goods[good].spoils + 99) / 100
        return if (AvenueKnack.FRESH in shop.keeper.knacks) gone / 2 else gone
    }

    fun spoils(shop: AvenueShop): Int = shop.goods.indices.sumOf { spoils(shop, it) }

    fun toNextRank(state: AvenueState): Int? = RANK_POINTS.getOrNull(state.rank)?.let { it - state.points }

    fun close(state: AvenueState, day: AvenueDay): Pair<AvenueState, AvenueDay> {
        if (!day.over || day.books != null || day.day != state.day) return state to day
        val arrived = day.shops.mapValues { (lot, shop) -> shop.goods.indices.fold(shop) { s, good -> s.holding(good, s.stock(good) + day.coming(lot, good)) } }
        val spoiled = arrived.values.sumOf { spoils(it) }
        val spoiledWorth = arrived.values.sumOf { shop -> shop.goods.indices.sumOf { spoils(shop, it) * shop.cost(it) } }
        val shops = arrived.mapValues { (_, shop) -> shop.goods.indices.fold(shop) { s, good -> s.holding(good, shop.stock(good) - spoils(shop, good)) } }
        val pay = shops.values.sumOf { PAY[it.level - 1] }.coerceAtMost(day.sales)
        val points = day.results.sumOf { it.sold?.points ?: 0 }
        val left = day.money - pay
        val help = (FLOOR - left - shops.values.sumOf { it.worth }).coerceAtLeast(0)
        val grown = state.copy(day = state.day + 1, money = left + help, points = state.points + points, shops = shops, bought = 0)
        val stock = state.bought + day.spent
        val books = AvenueBooks(
            sales = day.sales, stock = stock, pay = pay, net = day.sales - stock - pay, sold = day.results.count { it.sold != null }, shoppers = day.shoppers.size,
            spoiled = spoiled, spoiledWorth = spoiledWorth, points = points, rank = grown.rank.takeIf { it > state.rank }, help = help,
        )
        return grown to day.copy(shops = shops, deliveries = emptyList(), books = books)
    }

    fun unlocks(rank: Int): List<String> = buildList {
        LEVEL_RANKS.forEachIndexed { i, needed -> if (needed == rank) add("Shops can reach level ${i + 2}") }
        LOT_RANKS.forEachIndexed { i, needed -> if (needed == rank && needed > 1) add("A ${if (i == 2) "fifth" else "sixth"} shop can open") }
        if (AvenueKeeper.entries.any { it.rank == rank && it.price > 0 }) add("A new keeper is looking for work")
    }
}
