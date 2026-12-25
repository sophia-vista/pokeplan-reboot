package app.pokeplan.app

import app.pokeplan.core.pokemon.ItemCategory
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.reward.CandyType
import app.pokeplan.core.pokemon.Inventory
import app.pokeplan.core.pokemon.Shop
import app.pokeplan.core.reward.Reward

fun GameStore.martBuy(itemId: String, count: Int): Int {
    val each = Shop.price(itemId) ?: return 0
    val limit = if (Items.category(itemId) == ItemCategory.CANDY) Inventory.MAX_CANDIES else Inventory.MAX_STACK
    fun buyable(d: AppData) = minOf(count, d.player.coins / each, limit - d.player.inventory[itemId])
    if (buyable(data) <= 0) return 0
    return commit { d ->
        val n = buyable(d)
        if (n <= 0) return@commit d to 0
        val player = d.player.copy(coins = d.player.coins - n * each, inventory = d.player.inventory.add(itemId, n))
        val reward = when (itemId) {
            Items.RARE_CANDY -> Reward.Candies(CandyType.RARE, n)
            Items.SUPER_CANDY -> Reward.Candies(CandyType.SUPER, n)
            else -> Reward.ItemDrop(itemId, n)
        }
        noted(d, log("Shop", listOf(reward), d.copy(player = player), seen = true), "app:shop:$nowMillis", "APP", "shop", "purchase", nowMillis) to n
    }
}
