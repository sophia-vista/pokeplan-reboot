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

    private const val BURMY = 412
    private const val MOTHIM = 414
    private const val ARCEUS = 493
    private const val SILVALLY = 773

    private val oneLook = setOf(MOTHIM)
    private val notRolled = setOf(BURMY, MOTHIM, ARCEUS, SILVALLY)

    private val plates = listOf(
        "flame" to "fire", "splash" to "water", "zap" to "electric", "meadow" to "grass", "icicle" to "ice", "fist" to "fighting",
        "toxic" to "poison", "earth" to "ground", "sky" to "flying", "mind" to "psychic", "insect" to "bug", "stone" to "rock",
        "spooky" to "ghost", "draco" to "dragon", "dread" to "dark", "iron" to "steel", "pixie" to "fairy",
    )

    private val typeItems: Map<String, Pair<Int, String>> =
        plates.associate { (plate, type) -> "$plate-plate" to (ARCEUS to type) } +
            plates.associate { (_, type) -> "$type-memory" to (SILVALLY to type) }

    val items: List<String> = typeItems.keys.toList()

    fun isTypeItem(id: String): Boolean = id in typeItems

    fun lookWith(speciesId: Int, item: String?): String? = typeItems[item]?.takeIf { it.first == speciesId }?.second

    fun shown(p: OwnedPokemon): String? = lookWith(p.speciesId, p.heldItem) ?: p.cosmeticForm

    fun variants(speciesId: Int): List<String> =
        if (speciesId in oneLook) emptyList()
        else Dex.species(speciesId).cosmeticForms.filter { it !in genderLooks && !(speciesId == ARCEUS && it == "unknown") }

    fun rolled(speciesId: Int): List<String> = if (speciesId in notRolled) emptyList() else variants(speciesId)

    fun counts(name: String): Boolean = name !in genderLooks

    fun artKey(speciesId: Int, name: String): String = "$speciesId-$name"

    fun artKey(p: OwnedPokemon): String? =
        if (FormRoutes.shownForm(p) != p.form) null else shown(p)?.takeIf { counts(it) }?.let { artKey(p.speciesId, it) }

    fun label(speciesId: Int, name: String?): String = when {
        name == null -> plainLabels[speciesId] ?: "Plain"
        name in specialLabels -> specialLabels.getValue(name)
        name.length == 1 -> name.uppercase()
        else -> name.split('-').joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
    }

    fun visitorLook(speciesId: Int, visitorId: String): String? {
        val forms = rolled(speciesId)
        if (forms.isEmpty() || visitorId.isEmpty()) return null
        return (listOf<String?>(null) + forms)[(visitorId.hashCode() and Int.MAX_VALUE) % (forms.size + 1)]
    }

    fun visitorArtKey(speciesId: Int, visitorId: String): String? = visitorLook(speciesId, visitorId)?.let { artKey(speciesId, it) }

    fun carryOver(name: String?, toSpecies: Int): String? =
        name?.takeIf { toSpecies !in oneLook && it in Dex.species(toSpecies).cosmeticForms }

    val species: List<Int> by lazy { Dex.species.filter { variants(it.id).isNotEmpty() }.map { it.id } }

    val total: Int by lazy { species.sumOf { 1 + variants(it).size } }

    fun held(owned: List<OwnedPokemon>): Set<Pair<Int, String?>> =
        owned.mapNotNull { p ->
            val forms = variants(p.speciesId)
            val look = shown(p)?.takeIf { counts(it) }
            if (forms.isEmpty() || (look != null && look !in forms)) null else p.speciesId to look
        }.toSet()
}
