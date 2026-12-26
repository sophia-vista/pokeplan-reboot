package app.pokeplan.core.pokemon

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.dex.HatchRules
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.dex.Rarity
import app.pokeplan.core.dex.Region
import app.pokeplan.core.dex.SpeciesInfo
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.PokemonMethod
import kotlin.math.abs
import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
enum class LureKind { TYPE, RARITY, REGION, SHINY, SPECIAL }

@Serializable
data class ActiveLure(val kind: LureKind, val value: String = "", val sure: Boolean = false, val scope: String = Lures.ALL, val left: Int = Lures.LENGTH) {
    val itemId: String get() = Lures.itemId(kind, value, sure)
}

data class LureSpec(val kind: LureKind, val value: String = "", val sure: Boolean = false)

data class LureSite(val feature: String, val module: LifeModule)

data class LureRoll(val option: HatchOption, val used: Set<ActiveLure>)

object Lures {
    const val LENGTH = 10
    const val MATCH_WEIGHT = 3.0
    const val REGION_PERCENT = 75
    const val SHINY_BOOST = 3.0
    const val SPECIAL_PERCENT = 5

    const val ALL = "all"
    const val FOCUS = "focus"
    const val TASK_EGG = "task-egg"
    const val OUTBREAK = "outbreak"
    const val EGG = "egg"

    const val SUPER_LURE = "super-lure"
    const val MAX_RARITY = "max-lure-rarity"
    const val SHINY = "shiny-lure"
    const val SPECIAL = "special-lure"

    private val NOT_BENT = setOf(PokemonMethod.UNOWN, PokemonMethod.ROTOM, PokemonMethod.BILL_TRADE)

    val regions: List<Region> get() = LifeModule.entries.map { it.region }

    fun method(method: PokemonMethod): String = "method:${method.name}"

    fun bends(method: PokemonMethod): Boolean = method !in NOT_BENT

    fun typeLure(type: PokemonType) = Items.lure(type)
    fun maxTypeLure(type: PokemonType) = "max-lure-${type.name.lowercase()}"
    fun regionLure(region: Region) = "region-lure-${region.name.lowercase()}"
    fun maxRegionLure(region: Region) = "max-region-lure-${region.name.lowercase()}"

    val commonRegionLures: List<String> by lazy { regions.map(::regionLure) }

    val rareLures: List<String> by lazy { PokemonType.entries.map(::maxTypeLure) + MAX_RARITY + regions.map(::maxRegionLure) }

    val all: List<String> by lazy { PokemonType.entries.map(::typeLure) + SUPER_LURE + commonRegionLures + rareLures + SHINY + SPECIAL }

    private val regionTypes = mapOf(
        LifeModule.CARE to PokemonType.FAIRY, LifeModule.HEAL to PokemonType.WATER, LifeModule.MINT to PokemonType.STEEL,
        LifeModule.BASE to PokemonType.NORMAL, LifeModule.LINK to PokemonType.FLYING,
    )

    fun moduleDrop(module: LifeModule): String? = regionTypes[module]?.let(::typeLure)

    fun rareDrop(rng: Random, max: Int, shiny: Int, special: Int): String? {
        val pick = rng.nextInt(1000)
        return when {
            pick < special -> SPECIAL
            pick < special + shiny -> SHINY
            pick < special + shiny + max -> rareLures[rng.nextInt(rareLures.size)]
            else -> null
        }
    }

    private val specs: Map<String, LureSpec> by lazy {
        buildMap {
            PokemonType.entries.forEach {
                put(typeLure(it), LureSpec(LureKind.TYPE, it.name))
                put(maxTypeLure(it), LureSpec(LureKind.TYPE, it.name, true))
            }
            regions.forEach {
                put(regionLure(it), LureSpec(LureKind.REGION, it.name))
                put(maxRegionLure(it), LureSpec(LureKind.REGION, it.name, true))
            }
            put(SUPER_LURE, LureSpec(LureKind.RARITY))
            put(MAX_RARITY, LureSpec(LureKind.RARITY, sure = true))
            put(SHINY, LureSpec(LureKind.SHINY, sure = true))
            put(SPECIAL, LureSpec(LureKind.SPECIAL, sure = true))
        }
    }

    fun specOf(itemId: String): LureSpec? = specs[itemId]

    fun itemId(kind: LureKind, value: String, sure: Boolean): String = when (kind) {
        LureKind.TYPE -> PokemonType.valueOf(value).let { if (sure) maxTypeLure(it) else typeLure(it) }
        LureKind.REGION -> Region.valueOf(value).let { if (sure) maxRegionLure(it) else regionLure(it) }
        LureKind.RARITY -> if (sure) MAX_RARITY else SUPER_LURE
        LureKind.SHINY -> SHINY
        LureKind.SPECIAL -> SPECIAL
    }

    fun name(itemId: String): String? {
        val spec = specOf(itemId) ?: return null
        val max = if (spec.sure) " Max" else ""
        return when (spec.kind) {
            LureKind.TYPE -> PokemonType.valueOf(spec.value).name.lowercase().replaceFirstChar { it.uppercase() } + "$max Lure"
            LureKind.REGION -> Region.valueOf(spec.value).label + "$max Lure"
            LureKind.RARITY -> if (spec.sure) "Rarity Max Lure" else "Super Lure"
            LureKind.SHINY -> "Shiny Lure"
            LureKind.SPECIAL -> "Special Lure"
        }
    }

    fun effect(itemId: String): String? {
        val spec = specOf(itemId) ?: return null
        return when (spec.kind) {
            LureKind.TYPE -> PokemonType.valueOf(spec.value).name.lowercase().replaceFirstChar { it.uppercase() }.let { if (spec.sure) "Every find is $it type." else "$it finds are 3 times as likely." }
            LureKind.REGION -> Region.valueOf(spec.value).label.let { if (spec.sure) "Every find comes from $it." else "3 in 4 finds come from $it." }
            LureKind.RARITY -> if (spec.sure) "Every find is Rare or Super Rare." else "Rare finds are 3 times as likely."
            LureKind.SHINY -> "Shiny chance is 3 times as high."
            LureKind.SPECIAL -> "Each find may be a legendary, $SPECIAL_PERCENT%."
        }
    }

    private fun narrowness(scope: String, site: LureSite): Int? = when (scope) {
        site.feature -> 2
        site.module.id -> 1
        ALL -> 0
        else -> null
    }

    fun at(lures: List<ActiveLure>, site: LureSite): Map<LureKind, ActiveLure> =
        lures.filter { it.left > 0 && narrowness(it.scope, site) != null }
            .groupBy { it.kind }
            .mapValues { (_, same) -> same.maxBy { narrowness(it.scope, site)!! } }

    fun shinyBoost(picked: Map<LureKind, ActiveLure>): Double = if (LureKind.SHINY in picked) SHINY_BOOST else 1.0

    fun spend(lures: List<ActiveLure>, used: Set<ActiveLure>): List<ActiveLure> =
        if (used.isEmpty()) lures else lures.mapNotNull { l -> if (l !in used) l else l.copy(left = l.left - 1).takeIf { it.left > 0 } }

    private val WORLD_ONLY = setOf(
        144, 145, 146, 150, 249, 250, 382, 383, 384, 483, 484, 487, 493, 643, 644, 646, 716, 717, 718,
        791, 792, 800, 888, 889, 890, 1007, 1008, 1024,
    )

    private val specials: Map<Region, List<SpeciesInfo>> by lazy {
        regions.associateWith { r -> Dex.regionDex(r).filter { it.isLegendaryClass && !it.isMythical && it.id !in WORLD_ONLY } }
    }

    fun specialsIn(region: Region): List<SpeciesInfo> = specials[region].orEmpty()

    private fun hasType(option: HatchOption, type: PokemonType) = type in Dex.form(option.formIdentifier)!!.types

    fun livesIn(type: PokemonType, region: Region): Boolean = Rarity.entries.any { r -> HatchRules.pool(region, r).any { hasType(it, type) } }

    private fun rollRarity(rates: List<Pair<Rarity, Int>>, rng: Random): Rarity {
        var pick = rng.nextInt(rates.sumOf { it.second })
        for ((rarity, weight) in rates) {
            if (pick < weight) return rarity
            pick -= weight
        }
        return rates.last().first
    }

    fun specialHits(picked: Map<LureKind, ActiveLure>, rng: Random): Boolean = LureKind.SPECIAL in picked && rng.nextInt(100) < SPECIAL_PERCENT

    fun choices(
        picked: Map<LureKind, ActiveLure>,
        count: Int,
        region: Region,
        rates: List<Pair<Rarity, Int>>,
        rng: Random,
        needs: CollectionNeeds?,
        used: MutableSet<ActiveLure>,
    ): List<HatchOption> {
        val chosen = LinkedHashMap<Int, HatchOption>()
        val typed = picked[LureKind.TYPE]?.takeIf { it.sure }
        val special = specialHits(picked, rng)
        var tries = 0
        while (chosen.size < count && tries++ < 60) {
            val roll = roll(picked, region, rates, rng, needs, special = special && chosen.isEmpty(), taken = chosen.keys)
            if (typed != null && typed !in roll.used && chosen.isNotEmpty()) break
            if (roll.option.speciesId in chosen) continue
            used += roll.used.filter { it.kind != LureKind.SPECIAL || chosen.isEmpty() }
            chosen[roll.option.speciesId] = roll.option
        }
        return chosen.values.toList()
    }

    fun roll(
        picked: Map<LureKind, ActiveLure>,
        region: Region,
        rates: List<Pair<Rarity, Int>>,
        rng: Random,
        needs: CollectionNeeds? = null,
        bump: (Rarity) -> Rarity = { it },
        special: Boolean = specialHits(picked, rng),
        taken: Set<Int> = emptySet(),
        weight: (HatchOption) -> Double = { 1.0 },
    ): LureRoll {
        val used = picked.values.toMutableSet()
        val regionLure = picked[LureKind.REGION]
        var from = region
        if (regionLure != null && (regionLure.sure || rng.nextInt(100) < REGION_PERCENT)) from = Region.valueOf(regionLure.value)

        val typeLure = picked[LureKind.TYPE]
        val type = typeLure?.let { PokemonType.valueOf(it.value) }
        val specialLure = picked[LureKind.SPECIAL]
        if (specialLure != null) {
            val pool = specialsIn(from).filter { typeLure?.sure != true || type in Dex.defaultForm(it.id).types }
            if (pool.isEmpty()) used -= specialLure
            else if (special) {
                val owed = pool.filter { needs?.owns(it.id) != true }.ifEmpty { pool }
                val species = owed[rng.nextInt(owed.size)]
                return LureRoll(HatchOption(species.id, Dex.defaultForm(species.id).identifier), used)
            }
        }

        val rarityLure = picked[LureKind.RARITY]
        var rarity = when {
            rarityLure == null -> bump(rollRarity(rates, rng))
            rarityLure.sure -> if (rng.nextInt(10) < 9) Rarity.RARE else Rarity.SUPER_RARE
            else -> bump(rollRarity(rates.map { (r, w) -> r to if (r == Rarity.RARE || r == Rarity.SUPER_RARE) (w * MATCH_WEIGHT).toInt() else w }, rng))
        }
        while (rarity.ordinal > 0 && HatchRules.pool(from, rarity).isEmpty()) rarity = Rarity.entries[rarity.ordinal - 1]

        var keep: (HatchOption) -> Boolean = { true }
        if (typeLure != null && typeLure.sure) {
            val match: (HatchOption) -> Boolean = { it.speciesId !in taken && hasType(it, type!!) }
            val here = Rarity.entries.sortedWith(
                compareBy(
                    { rarityLure?.sure == true && it != Rarity.RARE && it != Rarity.SUPER_RARE },
                    { abs(it.ordinal - rarity.ordinal) },
                    { it.ordinal },
                ),
            )
            val place = (listOf(from) + regions.filter { it != from }).firstNotNullOfOrNull { r ->
                here.firstOrNull { HatchRules.pool(r, it).any(match) }?.let { r to it }
            }
            if (place == null) used -= typeLure else {
                if (rarityLure != null && rarityLure.sure && place.second != Rarity.RARE && place.second != Rarity.SUPER_RARE) used -= rarityLure
                if (regionLure != null && place.first.name != regionLure.value && from.name == regionLure.value) used -= regionLure
                from = place.first
                rarity = place.second
                keep = match
            }
        }
        val option = HatchRules.rollWeighted(from, rarity, rng, needs, keep) { o ->
            weight(o) * (if (type != null && !typeLure.sure && hasType(o, type)) MATCH_WEIGHT else 1.0)
        }
        return LureRoll(option, used)
    }
}
