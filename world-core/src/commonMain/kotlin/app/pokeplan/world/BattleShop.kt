package app.pokeplan.world

import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.HeldItems
import app.pokeplan.core.pokemon.Items

enum class ShopPrize(val label: String) {
    POWER("Power Item"), VITAMIN("Vitamin"), TRADE("Trade item"), SHARD("Tera Shard"), CRYSTAL("Z-Crystal"), BAND("Dynamax Band"), PATCH("Ability Patch");

    val items: Collection<String> get() = when (this) {
        POWER -> Items.powerItems.keys
        VITAMIN -> Items.vitamins.keys
        TRADE -> Items.tradeItems
        SHARD -> PokemonType.entries.map(Items::teraShard)
        CRYSTAL -> Items.zCrystals.keys
        BAND -> listOf(Items.DYNAMAX_BAND)
        PATCH -> listOf(Items.ABILITY_PATCH)
    }
}

fun WorldData.award(prize: ShopPrize, count: Int = 1): WorldData =
    copy(prizes = prizes + (prize to (prizes.getOrElse(prize) { 0 } + count)))

object BattleShop {
    const val WORLD_WIN = 2
    const val MAISON_WIN = 1
    const val CHALLENGER_WIN = 6

    fun ace(before: AceState, after: AceState): Int {
        val previous = when (after.draws) {
            before.draws -> before.round
            before.draws + 1 -> 0
            else -> return 0
        }
        if (after.round != previous + 1 || after.battle?.won != true) return 0
        return if (after.champion) 10 else 4
    }

    fun stadium(before: StadiumState, after: StadiumState): Int {
        val career = before.career ?: return 0
        val battle = career.battle ?: return 0
        val next = after.career ?: return 0
        if (next.seed != career.seed || next.battle != null) return 0
        return when {
            after.champions > before.champions -> 14
            next.badges > career.badges -> 6
            battle.cup && Stadium.fight(career)?.won == true -> 3
            else -> 0
        }
    }

    val stock by lazy {
        Items.feathers.keys.map { ShopOffer(it, 2) } +
            Items.vitamins.keys.map { ShopOffer(it, 10) } +
            (Items.powerItems.keys + HeldItems.battle.keys).map { ShopOffer(it, 30) } +
            listOf(ShopOffer(Items.NATURE_MINT, 25), ShopOffer(Items.ABILITY_CAPSULE, 40),
                ShopOffer(Items.BOTTLE_CAP, 50), ShopOffer(Items.ABILITY_PATCH, 120), ShopOffer(Items.DYNAMAX_BAND, 120)) +
            ShopPrize.SHARD.items.map { ShopOffer(it, 60) } +
            ShopPrize.CRYSTAL.items.map { ShopOffer(it, 80) }
    }

    fun unlocked(world: WorldData, item: String) = item != Items.DYNAMAX_BAND || "dusty-bowl:9" in world.milestonesPaid

    fun choices(world: WorldData) = world.prizes.keys.flatMap { prize -> prize.items.map { ShopOffer(it, 0) } }
}
