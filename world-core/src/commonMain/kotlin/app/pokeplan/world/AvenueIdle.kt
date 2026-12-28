package app.pokeplan.world

import kotlin.random.Random

data class AvenueGone(val lot: Int, val good: Int)

data class AvenueAway(
    val sales: Int = 0,
    val cut: Int = 0,
    val sold: Int = 0,
    val points: Int = 0,
    val ranOut: List<AvenueGone> = emptyList(),
    val rank: Int? = null,
    val hours: Int = 0,
)

private const val DAY_MILLIS = 86_400_000L
private const val HOUR_MILLIS = 3_600_000L
private const val WAIT_SLOTS = 8 * HOUR_MILLIS / Avenue.SLOT_MILLIS

fun Avenue.store(state: AvenueState, lot: Int, good: Int, change: Int): AvenueState {
    val shop = state.shops[lot] ?: return state
    if (good !in shop.goods.indices) return state
    val held = shop.kept(good)
    val cost = shop.cost(good)
    val count = if (change > 0) minOf(change, shop.room - held, state.money / cost).coerceAtLeast(0) else -minOf(-change, held)
    if (count == 0) return state
    return state.copy(money = state.money - count * cost, bought = state.bought + count * cost, shops = state.shops + (lot to shop.keeping(good, held + count)))
}

fun Avenue.stockUp(state: AvenueState, lot: Int): AvenueState {
    val shop = state.shops[lot] ?: return state
    return shop.goods.indices.fold(fill(state, lot)) { s, good -> store(s, lot, good, shop.room) }
}

fun Avenue.stockUpAll(state: AvenueState): AvenueState = state.shops.keys.sorted().fold(state) { s, lot -> stockUp(s, lot) }

fun Avenue.add(state: AvenueState, lot: Int, good: Int, by: Int): AvenueState {
    val shop = state.shops[lot] ?: return state
    if (good !in shop.goods.indices) return state
    val shelf = if (by > 0) shop.stock(good) < shop.capacity else shop.kept(good) == 0
    return if (shelf) stock(state, lot, good, by) else store(state, lot, good, by)
}

fun Avenue.lasts(state: AvenueState, lot: Int, date: Int): Int? {
    val shop = state.shops[lot] ?: return null
    val held = shop.goods.indices.sumOf { shop.stock(it) + shop.kept(it) }
    if (held == 0) return null
    val trend = trend(state.seed, date)
    val hourly = expected(state, lot, trend) * accepts(shop, trend) / 100 * (HOUR_MILLIS / SLOT_MILLIS) / SLOTS_PER_CROWD
    return if (hourly <= 0) null else (held / hourly).toInt().coerceAtLeast(1)
}

fun Avenue.roomPrice(shop: AvenueShop): Int? = ROOM_PRICES.getOrNull(shop.storeroom)

fun Avenue.enlarge(state: AvenueState, lot: Int): AvenueState {
    val shop = state.shops[lot] ?: return state
    val price = roomPrice(shop) ?: return state
    if (!affords(state, price)) return state
    return state.copy(money = state.money - price, shops = state.shops + (lot to shop.copy(storeroom = shop.storeroom + 1)))
}

fun Avenue.settle(state: AvenueState, now: Long, utcOffsetMillis: Long): Pair<AvenueState, AvenueAway> {
    val until = now.floorDiv(SLOT_MILLIS)
    if (state.settled == 0L) return state.copy(settled = until) to AvenueAway()
    if (until <= state.settled) return state.copy(settled = state.settled - TimeAway.tooFarAhead(state.settled, until, WAIT_SLOTS)) to AvenueAway()
    val shops = state.shops.toMutableMap()
    var at = state
    var sales = 0
    var cut = 0
    var sold = 0
    val ranOut = mutableListOf<AvenueGone>()
    var slot = state.settled + 1
    while (slot <= until && shops.values.any { shop -> shop.goods.indices.any { shop.stock(it) + shop.kept(it) > 0 } }) {
        val random = Random(state.seed * 6_271 + slot)
        val trend = trend(state.seed, (slot * SLOT_MILLIS + utcOffsetMillis).floorDiv(DAY_MILLIS).toInt())
        val drawn = passing(at, trend)
        val crowd = drawn + extra(at)
        val coming = crowd / SLOTS_PER_CROWD + if (random.nextInt(SLOTS_PER_CROWD) < crowd % SLOTS_PER_CROWD) 1 else 0
        val lots = shops.keys.sorted()
        val cheap = lots.filter { shops.getValue(it).price == AvenuePrice.CHEAP }
        val weights = lots.map { appeal(at, it, trend) }
        repeat(coming) {
            val lot = if (cheap.isNotEmpty() && random.nextInt(crowd) >= drawn) cheap.random(random) else pick(lots, weights, random)
            val shop = shops.getValue(lot)
            val good = pick(shop.goods.indices.toList(), wants(shop, trend), random)
            val buys = random.nextInt(100) < accepts(shop, trend)
            val onShelf = shop.stock(good)
            if (buys && onShelf + shop.kept(good) > 0) {
                val after = if (onShelf > 0) shop.holding(good, onShelf - 1) else shop.keeping(good, shop.kept(good) - 1)
                val price = shop.goods[good].price(shop.price)
                val share = price * KEEPER_CUT / 100
                shops[lot] = after
                sales += price
                cut += share
                sold++
                if (after.stock(good) + after.kept(good) == 0) ranOut += AvenueGone(lot, good)
                at = at.copy(money = at.money + price - share, points = at.points + shop.price.points, shops = shops.toMap())
            }
        }
        slot++
    }
    val help = (FLOOR - at.money - shops.values.sumOf { it.worth }).coerceAtLeast(0)
    val after = at.copy(money = at.money + help, settled = until)
    return after to AvenueAway(sales, cut, sold, at.points - state.points, ranOut, after.rank.takeIf { it > state.rank }, ((until - state.settled) * SLOT_MILLIS / HOUR_MILLIS).toInt())
}
