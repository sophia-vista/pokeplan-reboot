package app.pokeplan.world

import app.pokeplan.core.pokemon.Items
import kotlin.random.Random
import kotlinx.serialization.Serializable

@Serializable
enum class AvenueRegular(val label: String, val look: String, val keepsake: String) {
    LADY("Lady", "lady", "heart-scale"),
    HIKER("Hiker", "hiker", "star-piece"),
    LASS("Lass", "lass", "bloom-mail");

    val exclusives: List<String>
        get() = when (this) {
            LADY -> Safari.PRIZE_STONES
            HIKER -> Items.vitamins.keys.toList()
            LASS -> listOf(Items.NATURE_MINT)
        }
}

@Serializable
data class AvenueCard(val wish: String = "", val stamps: Int = 0, val full: Int = 0, val stamped: Int = 0)

data class AvenueServed(val regular: AvenueRegular, val pay: Int, val item: String? = null)

const val AVENUE_CARD_STAMPS = 5

fun Avenue.greet(state: AvenueState, date: Int): AvenueState {
    val goods = state.shops.entries.sortedBy { it.key }.flatMap { it.value.goods }.map { it.item }.distinct()
    if (goods.isEmpty()) return state
    val greeted = AvenueRegular.entries.fold(state.cards) { cards, regular ->
        val card = state.card(regular)
        if (card.wish.isNotEmpty() || date <= card.stamped) cards else {
            val visit = card.full * AVENUE_CARD_STAMPS + card.stamps
            val random = Random(state.seed * 9_973 + regular.ordinal * 131L + visit * 7L)
            cards + (regular to card.copy(wish = goods.random(random)))
        }
    }
    return if (greeted == state.cards) state else state.copy(cards = greeted)
}

fun Avenue.wished(item: String): AvenueGood? = AvenueKind.entries.flatMap { it.goods }.firstOrNull { it.item == item }

fun Avenue.holder(state: AvenueState, item: String): Int? = state.shops.keys.sorted().firstOrNull { lot ->
    val shop = state.shops.getValue(lot)
    shop.goods.indices.any { shop.goods[it].item == item && shop.stock(it) + shop.kept(it) > 0 }
}

fun Avenue.exclusive(state: AvenueState, regular: AvenueRegular): String =
    regular.exclusives.random(Random(state.seed * 4_099 + regular.ordinal * 977L + state.card(regular).full * 13L))

fun Avenue.fills(state: AvenueState, regular: AvenueRegular): Boolean = state.card(regular).stamps == AVENUE_CARD_STAMPS - 1

fun Avenue.serve(state: AvenueState, regular: AvenueRegular, date: Int): Pair<AvenueState, AvenueServed?> {
    val card = state.card(regular)
    val lot = holder(state, card.wish) ?: return state to null
    val shop = state.shops.getValue(lot)
    val good = shop.goods.indexOfFirst { it.item == card.wish }
    val onShelf = shop.stock(good)
    val after = if (onShelf > 0) shop.holding(good, onShelf - 1) else shop.keeping(good, shop.kept(good) - 1)
    val price = shop.goods[good].fair
    val pay = price - price * KEEPER_CUT / 100
    val item = if (fills(state, regular)) exclusive(state, regular) else null
    val stamped = card.copy(wish = "", stamps = (card.stamps + 1) % AVENUE_CARD_STAMPS, full = card.full + if (item != null) 1 else 0, stamped = date)
    return state.copy(money = state.money + pay, shops = state.shops + (lot to after), cards = state.cards + (regular to stamped)) to AvenueServed(regular, pay, item)
}
