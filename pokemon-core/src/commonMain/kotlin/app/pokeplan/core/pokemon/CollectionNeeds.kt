package app.pokeplan.core.pokemon

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormKind
import app.pokeplan.core.dex.Gender
import app.pokeplan.core.dex.HatchRules
import app.pokeplan.core.dex.Rarity

object CollectionRules {
    const val MISSING_WEIGHT = 12.0

    fun divisor(rarity: Rarity): Int = when (rarity) {
        Rarity.COMMON -> 26
        Rarity.UNCOMMON -> 17
        Rarity.RARE -> 7
        Rarity.SUPER_RARE -> 3
    }
}

class CollectionSlots(val ordinary: Set<String>, val shiny: Set<String>, val copies: Int, val itemForms: Set<String> = emptySet()) {
    val ordinaryTotal: Int get() = ordinary.size + copies
    val shinyTotal: Int get() = shiny.size + copies

    companion object {
        private const val ALCREMIE = 869
        private val unseenLooks = setOf(664, 665)
        private val cache = HashMap<Int, CollectionSlots>()

        private fun countedLooks(speciesId: Int): List<String> = if (speciesId in unseenLooks) emptyList() else CosmeticForms.rolled(speciesId)

        fun gendered(speciesId: Int): Boolean =
            Dex.formsOf(speciesId).any { it.kind == FormKind.GENDER } || "female" in Dex.species(speciesId).cosmeticForms

        fun key(speciesId: Int, formIdentifier: String, look: String?, female: Boolean): String = when {
            female && gendered(speciesId) -> "$formIdentifier#female"
            look != null && look in countedLooks(speciesId) -> "$formIdentifier/$look"
            else -> formIdentifier
        }

        fun shinyKey(speciesId: Int, key: String): String {
            if (speciesId != ALCREMIE) return key
            val look = key.substringAfter('/', "")
            val sweet = if (look.isEmpty()) "strawberry" else look.split('-').let { it[it.size - 2] }
            return "${key.substringBefore('/')}/$sweet"
        }

        fun of(speciesId: Int): CollectionSlots = cache[speciesId] ?: build(speciesId).also { cache[speciesId] = it }

        private fun build(speciesId: Int): CollectionSlots {
            if (Dex.species(speciesId).isSpecial) return CollectionSlots(emptySet(), emptySet(), 0)
            val base = Dex.defaultForm(speciesId)
            val ordinary = LinkedHashSet<String>()
            ordinary += base.identifier
            countedLooks(speciesId).forEach { ordinary += "${base.identifier}/$it" }
            if (gendered(speciesId)) ordinary += "${base.identifier}#female"
            FormRoutes.variants(speciesId).forEach { ordinary += it.identifier }
            val copies = Dex.formsOf(speciesId).count {
                (it.kind == FormKind.MEGA && it.identifier !in FormRoutes.noArt) ||
                    ((it.kind == FormKind.GMAX || it.kind == FormKind.ALTERNATE) && FormRoutes.route(it) == FormRoute.ITEM)
            }
            val itemForms = Dex.formsOf(speciesId).filter { it.kind == FormKind.ALTERNATE && FormRoutes.route(it) == FormRoute.ITEM }.map { it.identifier }.toSet()
            return CollectionSlots(ordinary, ordinary.map { shinyKey(speciesId, it) }.toSet(), copies, itemForms)
        }
    }
}

class CollectionNeeds(private val metSinceShiny: Map<Int, Int> = emptyMap()) {
    private class Held {
        val keys = HashSet<String>()
        var count = 0
    }

    private val ordinary = HashMap<Int, Held>()
    private val shiny = HashMap<Int, Held>()

    fun add(speciesId: Int, formIdentifier: String, look: String?, female: Boolean, isShiny: Boolean) {
        val slots = CollectionSlots.of(speciesId)
        val raw = CollectionSlots.key(speciesId, formIdentifier, look, female)
        val key = if (isShiny) CollectionSlots.shinyKey(speciesId, raw) else raw
        val held = (if (isShiny) shiny else ordinary).getOrPut(speciesId) { Held() }
        held.keys += key
        if (key in (if (isShiny) slots.shiny else slots.ordinary) || key in slots.itemForms) held.count++
    }

    fun add(p: OwnedPokemon) = add(p.speciesId, p.formIdentifier, p.cosmeticForm, p.gender == Gender.FEMALE, p.isShiny)

    fun owns(speciesId: Int): Boolean = speciesId in ordinary || speciesId in shiny

    fun filled(speciesId: Int, isShiny: Boolean): Int {
        val slots = CollectionSlots.of(speciesId)
        val wanted = if (isShiny) slots.shiny else slots.ordinary
        val held = (if (isShiny) shiny else ordinary)[speciesId] ?: return 0
        val distinct = held.keys.count { it in wanted }
        return distinct + minOf(slots.copies, held.count - distinct)
    }

    fun missing(speciesId: Int, isShiny: Boolean): Boolean {
        val slots = CollectionSlots.of(speciesId)
        return filled(speciesId, isShiny) < if (isShiny) slots.shinyTotal else slots.ordinaryTotal
    }

    fun weight(speciesId: Int): Double =
        if (missing(speciesId, false) || missing(speciesId, true)) CollectionRules.MISSING_WEIGHT else 1.0

    fun has(speciesId: Int, key: String, isShiny: Boolean): Boolean =
        (if (isShiny) shiny else ordinary)[speciesId]?.keys?.contains(if (isShiny) CollectionSlots.shinyKey(speciesId, key) else key) == true

    fun <T> missingFirst(speciesId: Int, options: List<T>, keys: (T) -> List<String>): List<T> {
        for (isShiny in listOf(false, true)) {
            val wanted = options.filter { o -> keys(o).any { !has(speciesId, it, isShiny) } }
            if (wanted.isNotEmpty()) return wanted
        }
        return options
    }

    fun growth(speciesId: Int): Double = if (missing(speciesId, true)) grown(speciesId) else 0.0

    fun formGrowth(speciesId: Int, formIdentifier: String): Double =
        if (!has(speciesId, formIdentifier, true)) grown(speciesId) else 0.0

    private fun grown(speciesId: Int): Double {
        val rarity = HatchRules.rarity(speciesId) ?: return 0.0
        return (metSinceShiny[speciesId] ?: 0).toDouble() / CollectionRules.divisor(rarity)
    }

    companion object {
        private class Cached(val owned: List<OwnedPokemon>, val since: Map<Int, Int>, val needs: CollectionNeeds)

        private var last: Cached? = null

        fun of(owned: List<OwnedPokemon>, metSinceShiny: Map<Int, Int>): CollectionNeeds {
            last?.let { if (it.owned === owned && it.since === metSinceShiny) return it.needs }
            val needs = CollectionNeeds(metSinceShiny)
            owned.forEach { needs.add(it) }
            last = Cached(owned, metSinceShiny, needs)
            return needs
        }
    }
}
