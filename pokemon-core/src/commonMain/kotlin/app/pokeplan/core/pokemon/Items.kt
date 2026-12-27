package app.pokeplan.core.pokemon

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.EvolutionKind
import app.pokeplan.core.dex.FormKind
import app.pokeplan.core.dex.PokemonType
import kotlinx.serialization.Serializable
import kotlin.random.Random

enum class ItemCategory { CANDY, VITAMIN, TRAINING, EVOLUTION, HELD, BERRY, LURE, TERA, FORM, KEY, APRICORN }

data class Item(val id: String, val name: String, val category: ItemCategory)

object Items {
    const val RARE_CANDY = "rare-candy"
    const val LEVEL_CANDY = "true-rare-candy"
    const val SUPER_CANDY = EvolutionRules.SUPER_CANDY
    const val LINK_CORD = EvolutionRules.LINK_CORD
    const val NATURE_MINT = "nature-mint"
    const val ABILITY_CAPSULE = "ability-capsule"
    const val ABILITY_PATCH = "ability-patch"
    const val BOTTLE_CAP = "bottle-cap"
    const val DYNAMAX_BAND = "dynamax-band"
    const val EVERSTONE = EvolutionTrials.EVERSTONE
    const val GIMMIGHOUL_COIN = EvolutionTrials.GIMMIGHOUL_COIN

    val vitamins: Map<String, Stat> = mapOf(
        "hp-up" to Stat.HP, "protein" to Stat.ATTACK, "iron" to Stat.DEFENSE,
        "calcium" to Stat.SP_ATTACK, "zinc" to Stat.SP_DEFENSE, "carbos" to Stat.SPEED,
    )

    val feathers: Map<String, Stat> = mapOf(
        "health-wing" to Stat.HP, "muscle-wing" to Stat.ATTACK, "resist-wing" to Stat.DEFENSE,
        "genius-wing" to Stat.SP_ATTACK, "clever-wing" to Stat.SP_DEFENSE, "swift-wing" to Stat.SPEED,
    )

    val powerItems: Map<String, Stat> = mapOf(
        "power-weight" to Stat.HP, "power-bracer" to Stat.ATTACK, "power-belt" to Stat.DEFENSE,
        "power-lens" to Stat.SP_ATTACK, "power-band" to Stat.SP_DEFENSE, "power-anklet" to Stat.SPEED,
    )

    val flavors: Map<Stat, String> = mapOf(
        Stat.ATTACK to "spicy", Stat.DEFENSE to "sour", Stat.SPEED to "sweet",
        Stat.SP_ATTACK to "dry", Stat.SP_DEFENSE to "bitter",
    )

    fun berry(flavor: String) = "berry-$flavor"

    fun randomBerry(rng: Random): String = berry(flavors.values.toList()[rng.nextInt(flavors.size)])
    fun lure(type: PokemonType) = "lure-${type.name.lowercase()}"
    const val TERA_ORB = "tera-orb"

    val zCrystals: Map<String, PokemonType> = linkedMapOf(
        "normalium-z" to PokemonType.NORMAL, "firium-z" to PokemonType.FIRE, "waterium-z" to PokemonType.WATER, "electrium-z" to PokemonType.ELECTRIC,
        "grassium-z" to PokemonType.GRASS, "icium-z" to PokemonType.ICE, "fightinium-z" to PokemonType.FIGHTING, "poisonium-z" to PokemonType.POISON,
        "groundium-z" to PokemonType.GROUND, "flyinium-z" to PokemonType.FLYING, "psychium-z" to PokemonType.PSYCHIC, "buginium-z" to PokemonType.BUG,
        "rockium-z" to PokemonType.ROCK, "ghostium-z" to PokemonType.GHOST, "dragonium-z" to PokemonType.DRAGON, "darkinium-z" to PokemonType.DARK,
        "steelium-z" to PokemonType.STEEL, "fairium-z" to PokemonType.FAIRY,
    )

    val fossils: Map<String, Int> = linkedMapOf(
        "helix-fossil" to 138, "dome-fossil" to 140, "old-amber" to 142, "root-fossil" to 345, "claw-fossil" to 347, "skull-fossil" to 408,
        "armor-fossil" to 410, "cover-fossil" to 564, "plume-fossil" to 566, "jaw-fossil" to 696, "sail-fossil" to 698,
    )

    val fossilHalves: List<String> = listOf("fossilized-bird", "fossilized-fish", "fossilized-drake", "fossilized-dino")

    val fossilPairs: Map<Pair<String, String>, Int> = linkedMapOf(
        ("fossilized-bird" to "fossilized-drake") to 880, ("fossilized-bird" to "fossilized-dino") to 881,
        ("fossilized-fish" to "fossilized-drake") to 882, ("fossilized-fish" to "fossilized-dino") to 883,
    )

    fun teraShard(type: PokemonType) = "tera-shard-${type.name.lowercase()}"
    fun megaStone(formIdentifier: String) = "mega-stone-$formIdentifier"

    fun megaStoneForm(id: String) = Dex.form(id.removePrefix("mega-stone-"))

    val megaStones: List<String> by lazy {
        Dex.forms.filter { it.kind == FormKind.MEGA }.map { megaStone(it.identifier) }.sorted()
    }

    private fun megaStoneName(id: String): String = when (id) {
        megaStone("kyogre-primal") -> "Blue Orb"
        megaStone("groudon-primal") -> "Red Orb"
        megaStone("rayquaza-mega") -> "Mega Rayquaza Stone"
        else -> megaStoneForm(id)?.let { "${it.name} Stone" } ?: pretty(id)
    }

    private val special = mapOf(
        RARE_CANDY to ("Exp. Candy" to ItemCategory.CANDY),
        LEVEL_CANDY to ("Rare Candy" to ItemCategory.CANDY),
        SUPER_CANDY to ("Super Candy" to ItemCategory.CANDY),
        LINK_CORD to ("Link Cord" to ItemCategory.EVOLUTION),
        NATURE_MINT to ("Nature Mint" to ItemCategory.TRAINING),
        ABILITY_CAPSULE to ("Ability Capsule" to ItemCategory.TRAINING),
        ABILITY_PATCH to ("Ability Patch" to ItemCategory.TRAINING),
        BOTTLE_CAP to ("Bottle Cap" to ItemCategory.TRAINING),
        DYNAMAX_BAND to ("Dynamax Band" to ItemCategory.KEY),
        EVERSTONE to ("Everstone" to ItemCategory.HELD),
        GIMMIGHOUL_COIN to ("Gimmighoul Coin" to ItemCategory.EVOLUTION),
        "pearl" to ("Pearl" to ItemCategory.KEY), "big-pearl" to ("Big Pearl" to ItemCategory.KEY),
        "stardust" to ("Stardust" to ItemCategory.KEY), "nugget" to ("Nugget" to ItemCategory.KEY),
        "hp-up" to ("HP Up" to ItemCategory.VITAMIN), "protein" to ("Protein" to ItemCategory.VITAMIN),
        "iron" to ("Iron" to ItemCategory.VITAMIN), "calcium" to ("Calcium" to ItemCategory.VITAMIN),
        "zinc" to ("Zinc" to ItemCategory.VITAMIN), "carbos" to ("Carbos" to ItemCategory.VITAMIN),
        "health-wing" to ("Health Feather" to ItemCategory.VITAMIN), "muscle-wing" to ("Muscle Feather" to ItemCategory.VITAMIN),
        "resist-wing" to ("Resist Feather" to ItemCategory.VITAMIN), "genius-wing" to ("Genius Feather" to ItemCategory.VITAMIN),
        "clever-wing" to ("Clever Feather" to ItemCategory.VITAMIN), "swift-wing" to ("Swift Feather" to ItemCategory.VITAMIN),
        "power-weight" to ("Power Weight" to ItemCategory.HELD), "power-bracer" to ("Power Bracer" to ItemCategory.HELD),
        "power-belt" to ("Power Belt" to ItemCategory.HELD), "power-lens" to ("Power Lens" to ItemCategory.HELD),
        "power-band" to ("Power Band" to ItemCategory.HELD), "power-anklet" to ("Power Anklet" to ItemCategory.HELD),
    )

    private fun pretty(id: String): String {
        val words = when {
            id.startsWith("berry-") -> id.removePrefix("berry-") + "-berry"
            id.startsWith("lure-") -> id.removePrefix("lure-") + "-lure"
            id.startsWith("tera-shard-") -> id.removePrefix("tera-shard-") + "-tera-shard"
            else -> id
        }
        return words.split('-').joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
    }

    val evolutionItems: List<String> by lazy {
        Dex.evolutions.filter { it.kind == EvolutionKind.STONE || (it.kind == EvolutionKind.GENDER && it.item != null) }
            .mapNotNull { it.item }.distinct().sorted()
    }

    val tradeItems: List<String> by lazy {
        Dex.evolutions.filter { it.kind == EvolutionKind.TRADE }.mapNotNull { it.heldItem }.distinct().sorted()
    }

    val heldEvolutionItems: List<String> by lazy {
        Dex.evolutions.filter { it.kind == EvolutionKind.TRIAL }.mapNotNull { it.heldItem }.distinct().sorted()
    }

    fun holdable(id: String): Boolean = id in HeldItems.perks || id in powerItems || id.startsWith("mega-stone-") || id == DYNAMAX_BAND || FormRoutes.isFormItem(id) || id in tradeItems || id in heldEvolutionItems || id == EVERSTONE || id == TERA_ORB || id in zCrystals || CosmeticForms.isTypeItem(id)

    fun category(id: String): ItemCategory? = when {
        id in special -> special.getValue(id).second
        id.startsWith("berry-") -> ItemCategory.BERRY
        Lures.specOf(id) != null -> ItemCategory.LURE
        id.startsWith("tera-shard-") -> ItemCategory.TERA
        id.startsWith("mega-stone-") || FormRoutes.isFormItem(id) || CosmeticForms.isTypeItem(id) -> ItemCategory.FORM
        id in HeldItems.perks || id == TERA_ORB || id in zCrystals -> ItemCategory.HELD
        id in fossils || id in fossilHalves -> ItemCategory.KEY
        id in evolutionItems || id in tradeItems || id in heldEvolutionItems -> ItemCategory.EVOLUTION
        ApricornBall.of(id) != null || id in ApricornBall.apricorns -> ItemCategory.APRICORN
        else -> null
    }

    fun get(id: String): Item? = category(id)?.let {
        val name = Lures.name(id) ?: special[id]?.first ?: FormRoutes.formItem(id)?.name ?: if (id.startsWith("mega-stone-")) megaStoneName(id) else pretty(id)
        Item(id, name, it)
    }

    fun name(id: String): String = get(id)?.name ?: pretty(id)
}

@Serializable
data class Inventory(val counts: Map<String, Int> = emptyMap()) {
    operator fun get(id: String): Int = counts[id] ?: 0

    fun has(id: String, n: Int = 1): Boolean = this[id] >= n

    fun add(id: String, n: Int = 1): Inventory {
        require(n >= 0) { "cannot add a negative amount" }
        return if (n == 0) this else Inventory(counts + (id to this[id] + n))
    }

    fun remove(id: String, n: Int = 1): Inventory {
        require(n >= 0) { "cannot remove a negative amount" }
        check(has(id, n)) { "not enough ${Items.name(id)}: have ${this[id]}, need $n" }
        val left = this[id] - n
        return Inventory(if (left == 0) counts - id else counts + (id to left))
    }

    fun addCapped(id: String, n: Int): Pair<Inventory, Int> {
        val limit = if (Items.category(id) == ItemCategory.CANDY) MAX_CANDIES else MAX_STACK
        val room = (limit - this[id]).coerceAtLeast(0)
        val stored = minOf(n, room)
        return add(id, stored) to (n - stored)
    }

    companion object {
        const val MAX_STACK = 999
        const val MAX_CANDIES = 9_999
    }
}

sealed interface ItemUse {
    val itemId: String

    data class Plain(override val itemId: String) : ItemUse

    data class BottleCap(val stat: Stat) : ItemUse {
        override val itemId: String get() = Items.BOTTLE_CAP
    }

    data class NatureMint(val nature: Nature) : ItemUse {
        override val itemId: String get() = Items.NATURE_MINT
    }
}

object ItemEffects {
    const val VITAMIN_EVS = 10

    fun useVitamin(p: OwnedPokemon, itemId: String): OwnedPokemon =
        p.gainEv(requireNotNull(Items.vitamins[itemId]) { "$itemId is not a vitamin" }, VITAMIN_EVS)

    const val FEATHER_EVS = 1

    fun useFeather(p: OwnedPokemon, itemId: String): OwnedPokemon =
        p.gainEv(requireNotNull(Items.feathers[itemId]) { "$itemId is not a feather" }, FEATHER_EVS)

    fun useBottleCap(p: OwnedPokemon, stat: Stat): OwnedPokemon {
        check(p.ivs[stat] < StatCalculator.MAX_IV) { "${stat.label} is already perfect" }
        return p.withIv(stat, StatCalculator.MAX_IV)
    }

    fun useNatureMint(p: OwnedPokemon, nature: Nature): OwnedPokemon {
        check(p.nature != nature) { "${p.nickname} already has the ${nature.label} nature" }
        return p.withNature(nature)
    }

    fun useAbilityCapsule(p: OwnedPokemon): OwnedPokemon {
        val options = p.form.abilities
        check(options.size == 2 && p.ability in options) { "${p.nickname} has no other regular ability" }
        return p.withAbility(options.first { it != p.ability })
    }

    fun useAbilityPatch(p: OwnedPokemon): OwnedPokemon {
        val hidden = checkNotNull(p.form.hiddenAbility) { "${p.nickname} has no hidden ability" }
        check(p.ability != hidden) { "${p.nickname} already has its hidden ability" }
        return p.withAbility(hidden)
    }

    fun useTeraShard(p: OwnedPokemon, type: PokemonType): OwnedPokemon {
        check(p.teraType != type) { "${p.nickname} is already ${type.label} Tera" }
        return p.withTeraType(type)
    }

    fun apply(p: OwnedPokemon, use: ItemUse): OwnedPokemon? = when (use) {
        is ItemUse.BottleCap -> if (p.ivs[use.stat] < StatCalculator.MAX_IV) useBottleCap(p, use.stat) else null
        is ItemUse.NatureMint -> if (p.nature != use.nature) useNatureMint(p, use.nature) else null
        is ItemUse.Plain -> applyPlain(p, use.itemId)
    }

    fun canUse(itemId: String, p: OwnedPokemon): Boolean = when (itemId) {
        Items.BOTTLE_CAP -> p.ivs.values.any { it < StatCalculator.MAX_IV }
        Items.NATURE_MINT -> true
        else -> applyPlain(p, itemId) != null
    }

    private fun applyPlain(p: OwnedPokemon, itemId: String): OwnedPokemon? = when {
        itemId == Items.LEVEL_CANDY -> if (p.canFeed) p.raisedOneLevel() else null
        itemId in Items.vitamins -> useVitamin(p, itemId)
        itemId in Items.feathers -> useFeather(p, itemId)
        Items.category(itemId) == ItemCategory.BERRY -> feedBerry(p)
        itemId == Items.ABILITY_CAPSULE -> if (p.form.abilities.size == 2 && p.ability in p.form.abilities) useAbilityCapsule(p) else null
        itemId == Items.ABILITY_PATCH -> if (p.form.hiddenAbility.let { it != null && it != p.ability }) useAbilityPatch(p) else null
        else -> PokemonType.entries.firstOrNull { Items.teraShard(it) == itemId }?.takeIf { it != p.teraType }?.let { useTeraShard(p, it) }
    }

    fun feedBerry(p: OwnedPokemon): OwnedPokemon = p.gainFriendship(FriendshipRules.Source.BERRY)

    fun taste(p: OwnedPokemon, flavor: String): Int = when (flavor) {
        Items.flavors[p.nature.raised] -> 1
        Items.flavors[p.nature.lowered] -> -1
        else -> 0
    }
}
