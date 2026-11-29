package app.pokeplan.core.pokemon

/** How an item is put to use, so the Bag can say what to do with it instead of leaving a row with no key. */
enum class ItemUseKind {
    /** Used on one Pokémon at once (vitamins, berries, mints, caps, capsules, patches, Tera Shards). */
    USE,

    /** Given to a Pokémon to hold. */
    HOLD,

    /** Exp. Candy: fed to a Pokémon toward its next level. */
    FEED,

    /** Spent by an evolution; used from the Pokémon's own page when it can evolve. */
    EVOLVE,

    /** Picked when a focus session starts. */
    FOCUS,
}

/** [how] is one short line in the Bag's own words. */
data class ItemGuide(val kind: ItemUseKind, val how: String)

object ItemGuides {
    fun of(id: String): ItemGuide = when {
        id == Items.RARE_CANDY -> ItemGuide(ItemUseKind.FEED, "Feed it to a Pokémon to level up.")
        id == Items.SUPER_CANDY -> ItemGuide(ItemUseKind.EVOLVE, "Spent on level, friendship or time evolutions.")
        id == Items.LINK_CORD -> ItemGuide(ItemUseKind.EVOLVE, "Spent when a Pokémon evolves by trade.")
        id == Items.GIMMIGHOUL_COIN -> ItemGuide(ItemUseKind.EVOLVE, "Spent when Gimmighoul evolves.")
        id in Items.vitamins -> ItemGuide(ItemUseKind.USE, "Trains one of its stats.")
        id == Items.NATURE_MINT -> ItemGuide(ItemUseKind.USE, "Changes a Pokémon's nature.")
        id == Items.BOTTLE_CAP -> ItemGuide(ItemUseKind.USE, "Maxes one stat's potential.")
        id == Items.ABILITY_CAPSULE -> ItemGuide(ItemUseKind.USE, "Swaps to its other ability.")
        id == Items.ABILITY_PATCH -> ItemGuide(ItemUseKind.USE, "Gives its hidden ability.")
        Items.category(id) == ItemCategory.BERRY -> ItemGuide(ItemUseKind.USE, "Raises a Pokémon's friendship.")
        Items.category(id) == ItemCategory.TERA -> ItemGuide(ItemUseKind.USE, "Changes its Tera type.")
        Items.category(id) == ItemCategory.LURE -> ItemGuide(ItemUseKind.FOCUS, "Pick it when you start a focus session.")
        Items.holdable(id) -> ItemGuide(ItemUseKind.HOLD, holdLine(id))
        id in Items.evolutionItems -> ItemGuide(ItemUseKind.EVOLVE, "Spent when a Pokémon evolves with it.")
        else -> ItemGuide(ItemUseKind.HOLD, "Give it to a Pokémon to hold.")
    }

    private fun holdLine(id: String): String = when {
        id == Items.EVERSTONE -> "Held, it stops a Pokémon evolving."
        id == Items.DYNAMAX_BAND || id.startsWith("mega-stone-") || FormRoutes.isFormItem(id) -> "Held, it changes a Pokémon's form."
        id in Items.tradeItems || id in Items.heldEvolutionItems -> "Held, it lets a Pokémon evolve."
        else -> "Held, it boosts a Pokémon."
    }
}
