package app.pokeplan.core.dex

import app.pokeplan.core.pokemon.FormRoutes
import kotlin.random.Random

object HatchRules {
    const val SUPER_RARE_LINE_BST = 580
    const val COMMON_SHARE = 0.30
    const val UNCOMMON_SHARE = 0.40

    private val cutoffs: Pair<Int, Int> by lazy {
        val strengths = Dex.species
            .filter { it.evolvesFrom == null && !it.isSpecial }
            .map { Dex.lineStrength(it.id) }
            .filter { it < SUPER_RARE_LINE_BST }
            .sorted()
        strengths[(strengths.size * COMMON_SHARE).toInt()] to strengths[(strengths.size * (COMMON_SHARE + UNCOMMON_SHARE)).toInt()]
    }

    fun rarity(speciesId: Int): Rarity? {
        if (Dex.species(speciesId).isSpecial) return null
        val strength = Dex.lineStrength(speciesId)
        val (commonBelow, uncommonBelow) = cutoffs
        return when {
            strength >= SUPER_RARE_LINE_BST -> Rarity.SUPER_RARE
            strength < commonBelow -> Rarity.COMMON
            strength < uncommonBelow -> Rarity.UNCOMMON
            else -> Rarity.RARE
        }
    }

    private val entryPoints: Map<Region, List<SpeciesInfo>> by lazy {
        Region.entries.associateWith { region ->
            val dex = Dex.regionDex(region)
            val ids = dex.map { it.id }.toSet()
            dex.filter { !it.isSpecial && (it.evolvesFrom == null || it.evolvesFrom !in ids) }
        }
    }

    private fun formFor(species: SpeciesInfo, region: Region): FormInfo {
        val variant = Dex.formsOf(species.id).firstOrNull { Dex.regionOfForm(it) == region }
        val usable = variant != null && (region != Region.SINNOH || species.id in Dex.hisuiSpecies)
        return if (usable) variant!! else Dex.defaultForm(species.id)
    }

    /**
     * Each region's pools by rarity, worked out once: the rarity of an entry point and its form depend only on the Dex, and a pool was being rebuilt
     * from every species on each call (LINK asks per person and per slot, so a screen of people took seconds on a phone; a diagnostics report showed
     * the main thread 5 s in here). The order inside a pool is the Dex order, as before.
     */
    private val pools: Map<Region, Lazy<Map<Rarity, List<HatchOption>>>> = Region.entries.associateWith { region ->
        lazy {
            val byRarity = entryPoints.getValue(region).groupBy { rarity(it.id) }
            Rarity.entries.associateWith { r -> byRarity[r].orEmpty().map { HatchOption(it.id, formFor(it, region).identifier) } }
        }
    }

    fun pool(region: Region, rarity: Rarity): List<HatchOption> = pools.getValue(region).value.getValue(rarity)

    fun roll(region: Region, rarity: Rarity, rng: Random = Random): HatchOption {
        val options = pool(region, rarity)
        return withVariant(options[rng.nextInt(options.size)], rng)
    }

    fun rollWeighted(region: Region, rarity: Rarity, rng: Random, weight: (HatchOption) -> Double): HatchOption {
        val options = pool(region, rarity)
        val weights = options.map { weight(it).coerceAtLeast(0.0) }
        var pick = rng.nextDouble() * weights.sum()
        for ((i, w) in weights.withIndex()) {
            pick -= w
            if (pick < 0) return withVariant(options[i], rng)
        }
        return withVariant(options.last(), rng)
    }

    /** A species with separate-encounter variants (Pumpkaboo's sizes) may hatch as one; others draw nothing. */
    private fun withVariant(option: HatchOption, rng: Random): HatchOption {
        val base = Dex.form(option.formIdentifier) ?: return option
        val variant = FormRoutes.rollVariant(option.speciesId, base, rng)
        return if (variant.identifier == base.identifier) option else HatchOption(option.speciesId, variant.identifier)
    }
}
