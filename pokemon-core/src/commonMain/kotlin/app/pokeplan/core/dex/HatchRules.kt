package app.pokeplan.core.dex

import app.pokeplan.core.pokemon.CollectionNeeds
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
        Region.entries.associateWith { region -> Dex.regionDex(region).filter { !it.isSpecial } }
    }

    private val stageWeights = listOf(1.0, 0.5, 0.35)

    private val stages: Map<Int, Double> by lazy {
        Dex.species.associate { s ->
            val depth = generateSequence(s.evolvesFrom) { Dex.species(it).evolvesFrom }.count()
            s.id to stageWeights[minOf(depth, stageWeights.lastIndex)]
        }
    }

    fun stageWeight(speciesId: Int): Double = stages.getValue(speciesId)

    private fun formFor(species: SpeciesInfo, region: Region): FormInfo {
        val variant = Dex.formsOf(species.id).firstOrNull { Dex.regionOfForm(it) == region }
        val usable = variant != null && (region != Region.SINNOH || species.id in Dex.hisuiSpecies)
        return if (usable) variant!! else Dex.defaultForm(species.id)
    }

    private val pools: Map<Region, Lazy<Map<Rarity, List<HatchOption>>>> = Region.entries.associateWith { region ->
        lazy {
            val byRarity = entryPoints.getValue(region).groupBy { rarity(it.id) }
            Rarity.entries.associateWith { r -> byRarity[r].orEmpty().map { HatchOption(it.id, formFor(it, region).identifier) } }
        }
    }

    fun pool(region: Region, rarity: Rarity): List<HatchOption> = pools.getValue(region).value.getValue(rarity)

    fun roll(region: Region, rarity: Rarity, rng: Random = Random, needs: CollectionNeeds? = null): HatchOption =
        rollWeighted(region, rarity, rng, needs) { 1.0 }

    fun rollWeighted(region: Region, rarity: Rarity, rng: Random, needs: CollectionNeeds? = null, keep: (HatchOption) -> Boolean = { true }, weight: (HatchOption) -> Double): HatchOption {
        val picked = choose(pool(region, rarity).filter(keep), rng) { weight(it) * (needs?.weight(it.speciesId) ?: 1.0) }
        return withVariant(picked, rng, needs).takeIf(keep) ?: picked
    }

    fun choose(options: List<HatchOption>, rng: Random, weight: (HatchOption) -> Double = { 1.0 }): HatchOption {
        val weights = options.map { (weight(it) * stageWeight(it.speciesId)).coerceAtLeast(0.0) }
        var pick = rng.nextDouble() * weights.sum()
        for ((i, w) in weights.withIndex()) {
            pick -= w
            if (pick < 0) return options[i]
        }
        return options.last()
    }

    private fun withVariant(option: HatchOption, rng: Random, needs: CollectionNeeds?): HatchOption {
        val base = Dex.form(option.formIdentifier) ?: return option
        val variant = FormRoutes.rollVariant(option.speciesId, base, rng, needs)
        return if (variant.identifier == base.identifier) option else HatchOption(option.speciesId, variant.identifier)
    }
}
