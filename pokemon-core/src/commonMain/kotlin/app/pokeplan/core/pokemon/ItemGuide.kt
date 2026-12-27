package app.pokeplan.core.pokemon

enum class ItemUseKind {
    USE,

    HOLD,

    FEED,

    EVOLVE,

    LURE,
}

data class ItemGuide(val kind: ItemUseKind, val how: String)

object ItemGuides {
    fun of(id: String): ItemGuide = when {
        id == Items.RARE_CANDY -> ItemGuide(ItemUseKind.FEED, "Feed it to a Pokémon to level up.")
        id == Items.LEVEL_CANDY -> ItemGuide(ItemUseKind.USE, "Raises a Pokémon one full level.")
        id == Items.SUPER_CANDY -> ItemGuide(ItemUseKind.EVOLVE, "Spent on level, friendship or time evolutions.")
        id == Items.LINK_CORD -> ItemGuide(ItemUseKind.EVOLVE, "Spent when a Pokémon evolves by trade.")
        id == Items.GIMMIGHOUL_COIN -> ItemGuide(ItemUseKind.EVOLVE, "Spent when Gimmighoul evolves.")
        id in Items.vitamins -> ItemGuide(ItemUseKind.USE, "Trains one of its stats.")
        id in Items.feathers -> ItemGuide(ItemUseKind.USE, "Trains one of its stats by 1 EV.")
        id == Items.NATURE_MINT -> ItemGuide(ItemUseKind.USE, "Changes a Pokémon's nature.")
        id == Items.BOTTLE_CAP -> ItemGuide(ItemUseKind.USE, "Maxes one stat's potential.")
        id == Items.ABILITY_CAPSULE -> ItemGuide(ItemUseKind.USE, "Swaps to its other ability.")
        id == Items.ABILITY_PATCH -> ItemGuide(ItemUseKind.USE, "Gives its hidden ability.")
        ApricornBall.of(id) != null -> ItemGuide(ItemUseKind.USE, "Thrown at a pick of three. Gives ${ApricornBall.of(id)?.gives}.")
        id in ApricornBall.apricorns -> ItemGuide(ItemUseKind.USE, "Made into a Ball at the World Camp.")
        Items.category(id) == ItemCategory.BERRY -> ItemGuide(ItemUseKind.USE, "Raises a Pokémon's friendship.")
        Items.category(id) == ItemCategory.TERA -> ItemGuide(ItemUseKind.USE, "Changes its Tera type.")
        Items.category(id) == ItemCategory.LURE -> ItemGuide(ItemUseKind.LURE, Lures.effect(id)!!)
        id in Items.fossils -> ItemGuide(ItemUseKind.USE, "The Research Lab in World revives it.")
        id in Items.fossilHalves -> ItemGuide(ItemUseKind.USE, "The Research Lab in World joins two halves and revives them.")
        Items.holdable(id) -> ItemGuide(ItemUseKind.HOLD, holdLine(id))
        id in Items.evolutionItems -> ItemGuide(ItemUseKind.EVOLVE, "Spent when a Pokémon evolves with it.")
        else -> ItemGuide(ItemUseKind.HOLD, "Give it to a Pokémon to hold.")
    }

    private fun holdLine(id: String): String = when {
        id in Items.powerItems -> "Held, it trains ${Items.powerItems.getValue(id).label} as floors are climbed in World."
        id == Items.EVERSTONE -> "Held, it stops a Pokémon evolving."
        id == Items.TERA_ORB -> "Held, its Tera type counts in World fights."
        id in Items.zCrystals -> "Held, it powers a Z-Move in World fights."
        id == Items.DYNAMAX_BAND || id.startsWith("mega-stone-") || FormRoutes.isFormItem(id) || CosmeticForms.isTypeItem(id) -> "Held, it changes a Pokémon's form."
        id in Items.tradeItems || id in Items.heldEvolutionItems -> "Held, it lets a Pokémon evolve."
        else -> "Held, it boosts a Pokémon."
    }
}
