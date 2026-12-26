package app.pokeplan.world

import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.FormRoutes
import app.pokeplan.core.pokemon.HeldItems
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.Lures
import kotlin.random.Random

data class ShopOffer(val itemId: String, val price: Int, val count: Int = 1)

object KecleonShop {
    const val SHELF_SIZE = 5

    const val STONE_PRICE = 400
    const val LINK_CORD_PRICE = 500
    const val EVERSTONE_PRICE = 300
    const val MEGA_STONE_PRICE = 2_000
    const val FORM_ITEM_PRICE = 1_500
    const val POWER_ITEM_PRICE = 500
    const val LURE_PRICE = 400
    const val WIDE_LURE_PRICE = 600

    val fixed: List<ShopOffer> by lazy {
        Items.evolutionItems.map { ShopOffer(it, STONE_PRICE) } + Items.powerItems.keys.map { ShopOffer(it, POWER_ITEM_PRICE) } + listOf(
            ShopOffer(Items.LINK_CORD, LINK_CORD_PRICE),
            ShopOffer(Items.EVERSTONE, EVERSTONE_PRICE),
            ShopOffer(Items.GIMMIGHOUL_COIN, 150, count = 50),
            ShopOffer(Items.TERA_ORB, 1_000),
        )
    }

    val catalogue: List<ShopOffer> by lazy {
        Items.tradeItems.map { ShopOffer(it, 500) } +
            Items.heldEvolutionItems.map { ShopOffer(it, 500) } +
            Items.vitamins.keys.map { ShopOffer(it, 100) } +
            PokemonType.entries.map { ShopOffer(Items.lure(it), LURE_PRICE) } +
            (listOf(Lures.SUPER_LURE) + Lures.commonRegionLures).map { ShopOffer(it, WIDE_LURE_PRICE) } +
            HeldItems.perks.keys.map { ShopOffer(it, if (it == "shiny-charm") 1_500 else 500) } +
            PokemonType.entries.map { ShopOffer(Items.teraShard(it), 1_000) } +
            listOf(
                ShopOffer(Items.NATURE_MINT, 400), ShopOffer(Items.ABILITY_CAPSULE, 600), ShopOffer(Items.BOTTLE_CAP, 800),
                ShopOffer(Items.ABILITY_PATCH, 2_000),
            )
    }

    val megaStones: List<ShopOffer> by lazy { Items.megaStones.map { ShopOffer(it, MEGA_STONE_PRICE) } }

    val formItems: List<ShopOffer> by lazy { (FormRoutes.formItems.map { it.id } + CosmeticForms.items).map { ShopOffer(it, FORM_ITEM_PRICE) } }

    fun shelf(day: Long): List<ShopOffer> = catalogue.shuffled(Random(day * 2_654_435_761L + 17)).take(SHELF_SIZE)

    fun onSale(day: Long): List<ShopOffer> = fixed + megaStones + formItems + shelf(day)

    fun offer(day: Long, itemId: String): ShopOffer? = onSale(day).firstOrNull { it.itemId == itemId }
}
