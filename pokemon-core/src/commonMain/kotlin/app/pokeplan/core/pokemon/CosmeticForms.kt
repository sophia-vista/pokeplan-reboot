package app.pokeplan.core.pokemon

import app.pokeplan.core.dex.Dex

/**
 * Cosmetic forms: Unown's letters, Vivillon's patterns, Alcremie's creams, Shellos's seas (docs/pokelife/FEATURES/POKEMON_ECOSYSTEM.md 3.3.2).
 * A Pokémon carries one in [OwnedPokemon.cosmeticForm] (null is the species' plain form); they are the side collection,
 * never part of the form dex or of 100% Pokédex.
 */
object CosmeticForms {
    /** Gender differences (Frillish, Jellicent, Pyroar), shown with the gender and not a find of their own. */
    private val genderLooks = setOf("female")

    private val specialLabels = mapOf("exclamation" to "!", "question" to "?", "spiky-eared" to "Spiky-eared")

    /** The plain form's name where the games give it one. */
    private val plainLabels = mapOf(
        201 to "A", 422 to "West", 423 to "West", 585 to "Spring", 586 to "Spring",
        412 to "Plant", 413 to "Plant", 414 to "Plant", 666 to "Meadow", 664 to "Meadow", 665 to "Meadow",
        669 to "Red", 670 to "Red", 671 to "Red", 676 to "Natural", 649 to "Normal",
        493 to "Normal", 773 to "Normal", 869 to "Vanilla Cream",
    )

    /** The variants a species can be found in, after its plain form. */
    fun variants(speciesId: Int): List<String> = Dex.species(speciesId).cosmeticForms.filter { it !in genderLooks }

    /** True for a variant that is collected and drawn; a gender difference is neither. */
    fun counts(name: String): Boolean = name !in genderLooks

    /** The key of the art for [name] on [speciesId] (`assets/cosmetic/<key>.png`). */
    fun artKey(speciesId: Int, name: String): String = "$speciesId-$name"

    /** The art key of what [p] shows, or null for a plain form or a gender difference. */
    fun artKey(p: OwnedPokemon): String? = p.cosmeticForm?.takeIf { counts(it) }?.let { artKey(p.speciesId, it) }

    /** A variant's name for the screen: "B", "East", "Ruby Cream Strawberry Sweet". A null [name] is the plain form. */
    fun label(speciesId: Int, name: String?): String = when {
        name == null -> plainLabels[speciesId] ?: "Plain"
        name in specialLabels -> specialLabels.getValue(name)
        name.length == 1 -> name.uppercase()
        else -> name.split('-').joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
    }

    /** What an evolved Pokémon keeps: its variant, where the new species has one of that name (Shellos East to Gastrodon East). */
    fun carryOver(name: String?, toSpecies: Int): String? = name?.takeIf { it in Dex.species(toSpecies).cosmeticForms }

    /** Every species that has variants, in dex order. */
    val species: List<Int> by lazy { Dex.species.filter { variants(it.id).isNotEmpty() }.map { it.id } }

    /** The pieces of the side collection: each such species' plain form (null) and its variants. */
    val total: Int by lazy { species.sumOf { 1 + variants(it).size } }

    /** The (species, variant) pairs [owned] holds; the plain form is a null variant. */
    fun held(owned: List<OwnedPokemon>): Set<Pair<Int, String?>> =
        owned.mapNotNull { p ->
            if (variants(p.speciesId).isEmpty()) null else p.speciesId to p.cosmeticForm?.takeIf { counts(it) }
        }.toSet()
}
