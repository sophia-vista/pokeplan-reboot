package app.pokeplan.core.pokemon

import app.pokeplan.core.dex.Dex

object CosmeticForms {
    private val genderLooks = setOf("female")

    private val specialLabels = mapOf("exclamation" to "!", "question" to "?", "spiky-eared" to "Spiky-eared")

    private val plainLabels = mapOf(
        201 to "A", 422 to "West", 423 to "West", 585 to "Spring", 586 to "Spring",
        412 to "Plant", 413 to "Plant", 414 to "Plant", 666 to "Meadow", 664 to "Meadow", 665 to "Meadow",
        669 to "Red", 670 to "Red", 671 to "Red", 676 to "Natural", 649 to "Normal",
        493 to "Normal", 773 to "Normal", 869 to "Vanilla Cream",
    )

    fun variants(speciesId: Int): List<String> = Dex.species(speciesId).cosmeticForms.filter { it !in genderLooks }

    fun counts(name: String): Boolean = name !in genderLooks

    fun artKey(speciesId: Int, name: String): String = "$speciesId-$name"

    fun artKey(p: OwnedPokemon): String? = p.cosmeticForm?.takeIf { counts(it) }?.let { artKey(p.speciesId, it) }

    fun label(speciesId: Int, name: String?): String = when {
        name == null -> plainLabels[speciesId] ?: "Plain"
        name in specialLabels -> specialLabels.getValue(name)
        name.length == 1 -> name.uppercase()
        else -> name.split('-').joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
    }

    fun visitorLook(speciesId: Int, visitorId: String): String? {
        val forms = variants(speciesId)
        if (forms.isEmpty() || visitorId.isEmpty()) return null
        return (listOf<String?>(null) + forms)[(visitorId.hashCode() and Int.MAX_VALUE) % (forms.size + 1)]
    }

    fun visitorArtKey(speciesId: Int, visitorId: String): String? = visitorLook(speciesId, visitorId)?.let { artKey(speciesId, it) }

    fun carryOver(name: String?, toSpecies: Int): String? = name?.takeIf { it in Dex.species(toSpecies).cosmeticForms }

    val species: List<Int> by lazy { Dex.species.filter { variants(it.id).isNotEmpty() }.map { it.id } }

    val total: Int by lazy { species.sumOf { 1 + variants(it).size } }

    fun held(owned: List<OwnedPokemon>): Set<Pair<Int, String?>> =
        owned.mapNotNull { p ->
            if (variants(p.speciesId).isEmpty()) null else p.speciesId to p.cosmeticForm?.takeIf { counts(it) }
        }.toSet()
}
