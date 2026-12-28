package app.pokeplan.core.reward

import app.pokeplan.core.dex.Region
import app.pokeplan.core.dex.Egg
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.dex.Rarity
import app.pokeplan.core.pokemon.ActiveLure
import app.pokeplan.core.pokemon.CollectionNeeds
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.LifeWeight
import app.pokeplan.core.pokemon.Guardians
import app.pokeplan.core.pokemon.Inventory
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.Lures
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.PartyIds
import kotlin.math.roundToInt
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.random.Random


@Serializable
data class PlayerState(
    val pokemon: List<OwnedPokemon> = emptyList(),
    val buddyId: String? = null,
    val inventory: Inventory = Inventory(),
    val coins: Int = 0,
    val eggMeter: Int = 0,
    val trainerPoints: Int = 0,
    val caught: Set<Int> = emptySet(),
    val guardians: List<String> = emptyList(),
    val moduleGuardians: Map<String, String> = emptyMap(),
    val careLeadId: String? = null,
    val healLeadId: String? = null,
    val mintLeadId: String? = null,
    @SerialName("homeLeadId") val baseLeadId: String? = null,
    val linkLeadId: String? = null,
    val planLeadId: String? = null,
    val rolesVersion: Int = 0,
    val met: Map<Int, Int> = emptyMap(),
    val metSinceShiny: Map<Int, Int> = emptyMap(),
    val metSeeded: Boolean = false,
    val lures: List<ActiveLure> = emptyList(),
    val lureMarks: Set<String> = emptySet(),
) {
    fun needs(owned: List<OwnedPokemon> = pokemon): CollectionNeeds = CollectionNeeds.of(owned, metSinceShiny)

    fun counted(p: OwnedPokemon): PlayerState = copy(
        met = met + (p.speciesId to (met[p.speciesId] ?: 0) + 1),
        metSinceShiny = if (p.isShiny) metSinceShiny - p.speciesId else metSinceShiny + (p.speciesId to (metSinceShiny[p.speciesId] ?: 0) + 1),
    )

    fun seedMet(): PlayerState {
        if (metSeeded) return this
        val owned = pokemon.groupingBy { it.speciesId }.eachCount()
        val counts = (caught + owned.keys + met.keys).associateWith { maxOf(owned[it] ?: 0, met[it] ?: 0, 1) }
        val shinies = pokemon.filter { it.isShiny }.map { it.speciesId }.toSet()
        return copy(met = counts, metSinceShiny = counts.filterKeys { it !in shinies }, metSeeded = true)
    }

    val buddy: OwnedPokemon? get() = pokemon.firstOrNull { it.id == buddyId }
    fun guardianOf(partyId: String): OwnedPokemon? = moduleGuardians[partyId]?.let { id -> pokemon.firstOrNull { it.id == id } }

    val guardianPokemon: List<OwnedPokemon> get() = Guardians.MODULES.mapNotNull { guardianOf(it) }
    val party: List<OwnedPokemon> get() = partyOf(PartyIds.PLAN)

    fun lead(partyId: String): OwnedPokemon? {
        val members = partyOf(partyId)
        val chosen = when (partyId) { PartyIds.PLAN -> planLeadId; PartyIds.CARE -> careLeadId; PartyIds.HEAL -> healLeadId; PartyIds.MINT -> mintLeadId; PartyIds.BASE -> baseLeadId; PartyIds.LINK -> linkLeadId; else -> null }
        return members.firstOrNull { it.id == chosen } ?: members.firstOrNull()
    }

    fun withLead(partyId: String, id: String?): PlayerState = when (partyId) {
        PartyIds.PLAN -> copy(planLeadId = id)
        PartyIds.CARE -> copy(careLeadId = id)
        PartyIds.HEAL -> copy(healLeadId = id)
        PartyIds.MINT -> copy(mintLeadId = id)
        PartyIds.BASE -> copy(baseLeadId = id)
        PartyIds.LINK -> copy(linkLeadId = id)
        else -> this
    }

    val planLead: OwnedPokemon? get() = lead(PartyIds.PLAN)

    val careLead: OwnedPokemon? get() = lead(PartyIds.CARE)

    val healLead: OwnedPokemon? get() = lead(PartyIds.HEAL)

    val mintLead: OwnedPokemon? get() = lead(PartyIds.MINT)

    val baseLead: OwnedPokemon? get() = lead(PartyIds.BASE)

    val linkLead: OwnedPokemon? get() = lead(PartyIds.LINK)

    fun partyOf(partyId: String): List<OwnedPokemon> = pokemon.filter { it.inParty && it.partyId == partyId }

    val rank: Int get() = TrainerRank.rankFor(trainerPoints)
}

@Serializable
sealed interface Reward {
    @Serializable
    @SerialName("hatched")
    data class Hatched(val pokemon: OwnedPokemon, val fromTask: Boolean) : Reward
    @Serializable
    @SerialName("candies")
    data class Candies(val type: CandyType, val amount: Int) : Reward
    @Serializable
    @SerialName("coins")
    data class Coins(val amount: Int) : Reward
    @Serializable
    @SerialName("item")
    data class ItemDrop(val itemId: String, val amount: Int) : Reward
    @Serializable
    @SerialName("evs")
    data class Evs(val points: Int) : Reward
    @Serializable
    @SerialName("friendship")
    data class Friendship(val amount: Int) : Reward
    @Serializable
    @SerialName("poke")
    data class Poke(val amount: Int) : Reward
    @Serializable
    @SerialName("decoration")
    data class Decoration(val decorationId: String) : Reward
    @Serializable
    @SerialName("exp")
    data class Exp(val points: Int, val name: String) : Reward
}

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
@Serializable
data class Outcome(
    val state: PlayerState,
    val rewards: List<Reward>,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val helped: Int = 0,
)

@Serializable
data class EffortEvent(
    val minutes: Int,
    val deepFocus: Boolean,
    val region: Region,
    val lure: PokemonType? = null,
    val epochDay: Long = 0,
    val newPokemonId: String,
    val nowMillis: Long,
)

@Serializable
data class BefriendEvent(
    val speciesId: Int,
    val formIdentifier: String,
    val newPokemonId: String,
    val nowMillis: Long,
    val visitorId: String = "",
)

@Serializable
enum class RewardFocus(val label: String) {
    EXP("Exp"), EGG("Egg"), ITEMS("Items");

    companion object {
        val DEFAULT = EXP
    }
}

@Serializable
data class AchievementEvent(
    val tier: Int,
    val region: Region,
    val onTime: Boolean = false,
    val focusedOnIt: Boolean = false,
    val newPokemonId: String,
    val nowMillis: Long,
    val picked: Boolean = false,
    val focus: RewardFocus = RewardFocus.EXP,
)

@Serializable
enum class CareKind {
    @SerialName("routine_completed") ROUTINE,
    @SerialName("calm_break_completed") CALM_BREAK,
    @SerialName("weekly_rhythm") WEEKLY_RHYTHM,
    @SerialName("skill_practised") SKILL,
    @SerialName("care_play") PLAY,
}

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
@Serializable
data class CareEvent(
    val kind: CareKind,
    val nowMillis: Long,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val pokemonId: String? = null,
)

@Serializable
enum class HealKind {
    @SerialName("activity_logged") ACTIVITY,
    @SerialName("participation") PARTICIPATION,
    @SerialName("steps_reached") STEPS,
    @SerialName("records_imported") IMPORT,
}

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
@Serializable
data class HealEvent(
    val id: String,
    val kind: HealKind,
    val nowMillis: Long,
    val ref: String,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.ALWAYS)
    val module: String = MODULE,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val doneAtMillis: Long? = null,
) {
    companion object { const val MODULE = "heal" }
}

@Serializable
enum class MintKind {
    @SerialName("account_reconciled") RECONCILED,
    @SerialName("financial_review_completed") REVIEW,
    @SerialName("record_logged") LOGGED,
    @SerialName("target_reached") TARGET,
}

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
@Serializable
data class MintEvent(
    val id: String,
    val kind: MintKind,
    val nowMillis: Long,
    val ref: String,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.ALWAYS)
    val module: String = MODULE,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val bulk: Boolean = false,
) {
    companion object { const val MODULE = "mint" }
}

@Serializable
enum class BaseKind {
    @SerialName("chore_completed") CHORE,
    @SerialName("maintenance_completed") MAINTENANCE,
}

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
@Serializable
data class BaseEvent(
    val id: String,
    val kind: BaseKind,
    val nowMillis: Long,
    val ref: String,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.ALWAYS)
    val module: String = MODULE,
) {
    companion object { const val MODULE = "home" }
}

@Serializable
enum class LinkMoment {
    @SerialName("followup_completed") FOLLOW_UP,
    @SerialName("memory_added") MEMORY,
    @SerialName("memory_rich") MEMORY_RICH,
    @SerialName("memory_vivid") MEMORY_VIVID,
}

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
@Serializable
data class LinkEvent(
    val id: String,
    val kind: LinkMoment,
    val nowMillis: Long,
    val ref: String,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.ALWAYS)
    val policy: Int = POLICY,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.ALWAYS)
    val module: String = MODULE,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val plannedAhead: Boolean = false,
) {
    companion object { const val MODULE = "link"; const val POLICY = 1 }
}

@Serializable
enum class KeptModule {
    @SerialName("care") CARE,
    @SerialName("heal") HEAL,
    @SerialName("mint") MINT,
    @SerialName("home") BASE,
    @SerialName("link") LINK,
    @SerialName("gear") GEAR,
    @SerialName("plan") PLAN,
}

@Serializable
data class KeptEvent(val id: String, val module: KeptModule, val nowMillis: Long)

object Spotlight {
    fun typeFor(epochDay: Long): PokemonType = PokemonType.entries[(((epochDay % PokemonType.entries.size) + PokemonType.entries.size) % PokemonType.entries.size).toInt()]
}

object DropTable {
    val weights: Map<String, Double> by lazy {
        buildMap {
            Items.vitamins.keys.forEach { put(it, 8.0) }
            Items.flavors.values.forEach { put(Items.berry(it), 4.0) }
            PokemonType.entries.forEach { put(Items.lure(it), 1.0) }
            put(Lures.SUPER_LURE, 1.0)
            Lures.commonRegionLures.forEach { put(it, 0.25) }
            Items.evolutionItems.forEach { put(it, 1.0) }
            Items.tradeItems.forEach { put(it, 1.0) }
            put(Items.LINK_CORD, 2.0)
            put("lucky-egg", 1.0); put("oval-charm", 1.0); put("star-piece", 1.0); put("scope-lens", 1.0)
            put("shiny-charm", 0.5); put("leftovers", 1.0); put("amulet-coin", 1.0)
            put(Items.BOTTLE_CAP, 0.5); put(Items.NATURE_MINT, 0.5); put(Items.ABILITY_CAPSULE, 0.5)
            PokemonType.entries.forEach { put(Items.teraShard(it), 0.1) }
        }
    }

    fun roll(rng: Random): String {
        var pick = rng.nextDouble() * weights.values.sum()
        for ((id, w) in weights) {
            pick -= w
            if (pick < 0) return id
        }
        return weights.keys.last()
    }
}

object BuddyFind {
    const val PERCENT = 3

    fun add(outcome: Outcome, rng: Random): Outcome {
        if (outcome.state.buddy == null || rng.nextInt(100) >= PERCENT) return outcome
        val berry = Items.randomBerry(rng)
        val (bag, extra) = outcome.state.inventory.addCapped(berry, 1)
        return outcome.copy(state = outcome.state.copy(inventory = bag, coins = outcome.state.coins + extra), rewards = outcome.rewards + Reward.ItemDrop(berry, 1))
    }
}

object ModuleDrops {
    const val PERCENT = 10

    const val COIN_HANDFUL = 10

    enum class Module { CARE, HEAL, MINT, BASE, LINK }

    private fun stones(vararg ids: String) = ids.filter { it in Items.evolutionItems }

    private val itemTables: Map<Module, Map<String, Double>> by lazy {
        mapOf(
            Module.CARE to buildMap {
                put("strawberry-sweet", 4.0); put("oval-stone", 2.0); put(Items.EVERSTONE, 2.0); put("leftovers", 0.5)
                stones("moon-stone", "shiny-stone", "dawn-stone").forEach { put(it, 1.0) }
            },
            Module.HEAL to buildMap {
                Items.vitamins.keys.forEach { put(it, 3.0) }
                put("razor-claw", 1.0); put("razor-fang", 1.0)
                stones("sun-stone", "leaf-stone", "water-stone").forEach { put(it, 1.0) }
            },
            Module.MINT to mapOf(Items.NATURE_MINT to 6.0, Items.GIMMIGHOUL_COIN to 3.0, Items.BOTTLE_CAP to 1.0, "amulet-coin" to 1.0, "star-piece" to 1.0),
            Module.BASE to buildMap {
                stones("fire-stone", "water-stone", "thunder-stone", "leaf-stone").forEach { put(it, 2.0) }
                stones("ice-stone", "dusk-stone").forEach { put(it, 1.0) }
                put(Items.EVERSTONE, 2.0); put("oval-stone", 1.0)
            },
            Module.LINK to buildMap { put(Items.LINK_CORD, 4.0); Items.tradeItems.forEach { put(it, 1.0) } },
        )
    }

    val tables: Map<Module, Map<String, Double>> by lazy {
        itemTables.mapValues { (module, table) -> table + listOfNotNull(Lures.moduleDrop(LifeModule.valueOf(module.name))).associateWith { 1.0 } }
    }

    fun roll(module: Module, rng: Random): String? {
        if (rng.nextInt(100) >= PERCENT) return null
        val table = tables.getValue(module)
        var pick = rng.nextDouble() * table.values.sum()
        for ((id, w) in table) { pick -= w; if (pick < 0) return id }
        return table.keys.last()
    }

    fun add(outcome: Outcome, module: Module, rng: Random, guaranteed: String? = null): Outcome {
        var state = outcome.state
        val rewards = outcome.rewards.toMutableList()
        for (id in listOfNotNull(guaranteed, roll(module, rng))) {
            val n = if (id == Items.GIMMIGHOUL_COIN) COIN_HANDFUL else 1
            val (bag, extra) = state.inventory.addCapped(id, n)
            state = state.copy(inventory = bag, coins = state.coins + extra)
            rewards += Reward.ItemDrop(id, n)
        }
        return BuddyFind.add(outcome.copy(state = state, rewards = rewards), rng)
    }
}

object RewardEngine {
    const val COINS_PER_FIVE_MINUTES = 5

    const val CANDIES_PER_FIVE_MINUTES = 3

    const val NEW_SPECIES_CANDIES = 5
    const val NEW_SPECIES_SUPER_CANDIES = 1

    const val COINS_PER_TIER = 10

    const val MODULE_POKE = 10

    const val RHYTHM_POKE = 30

    const val LURE_WEIGHT = 3.0

    const val SPOTLIGHT_WEIGHT = 2.0

    const val DROP_BASE_PERCENT = 8
    const val DROP_PER_TIER_PERCENT = 2

    const val EGG_METER_SIZE = 5
    const val MAX_TASK_EGGS = 3

    const val FOCUS_CANDY_PERCENT = 50

    const val EGG_FOCUS_POINT_FACTOR = 1.5

    const val ITEMS_FOCUS_DROP_FACTOR = 2.0
    const val TASK_EGG_MINUTES = 15

    const val ON_TIME_BONUS = 1.10
    const val FOCUSED_BONUS = 1.10

    const val PICKED_BONUS = 1.10

    const val PLAY_POINTS = 1

    val CARE_CANDIES: Map<CareKind, Int> = mapOf(CareKind.ROUTINE to 3, CareKind.CALM_BREAK to 4, CareKind.SKILL to 4, CareKind.WEEKLY_RHYTHM to 15, CareKind.PLAY to 1)

    const val CARE_EGG_METER_SIZE = 3

    const val BEFRIEND_POINTS = 3
    const val BEFRIEND_IV_FLOOR = 10
    const val BEFRIEND_LUCK_IV_BONUS = 6
    const val BEFRIEND_DIRECT_JOIN_PERCENT = 10.0
    const val BEFRIEND_LUCK_JOIN_SHARE = 0.2
    const val BEFRIEND_JOIN_FRIENDSHIP = 150
    const val RHYTHM_BERRIES = 3

    val HEAL_CANDIES: Map<HealKind, Int> = mapOf(HealKind.ACTIVITY to 4, HealKind.PARTICIPATION to 1, HealKind.STEPS to 1, HealKind.IMPORT to 1)

    val HEAL_EGG_POINTS: Map<HealKind, Int> = mapOf(HealKind.ACTIVITY to 0, HealKind.PARTICIPATION to 0, HealKind.STEPS to 0, HealKind.IMPORT to 0)
    const val HEAL_EGG_METER_SIZE = 4

    val MINT_CANDIES: Map<MintKind, Int> = mapOf(MintKind.RECONCILED to 3, MintKind.REVIEW to 5, MintKind.LOGGED to 1, MintKind.TARGET to 15)

    val MINT_EGG_POINTS: Map<MintKind, Int> = mapOf(MintKind.RECONCILED to 0, MintKind.REVIEW to 0, MintKind.LOGGED to 0, MintKind.TARGET to 0)
    const val MINT_EGG_METER_SIZE = 4


    val HOME_CANDIES: Map<BaseKind, Int> = mapOf(BaseKind.CHORE to 2, BaseKind.MAINTENANCE to 4)

    val HOME_EGG_POINTS: Map<BaseKind, Int> = mapOf(BaseKind.CHORE to 0, BaseKind.MAINTENANCE to 0)
    const val HOME_EGG_METER_SIZE = 5

    val LINK_CANDIES: Map<LinkMoment, Int> = mapOf(
        LinkMoment.FOLLOW_UP to 2, LinkMoment.MEMORY to 1, LinkMoment.MEMORY_RICH to 2, LinkMoment.MEMORY_VIVID to 3,
    )

    val LINK_EGG_POINTS: Map<LinkMoment, Int> = mapOf(
        LinkMoment.FOLLOW_UP to 1, LinkMoment.MEMORY to 0, LinkMoment.MEMORY_RICH to 0, LinkMoment.MEMORY_VIVID to 0,
    )
    const val LINK_EGG_METER_SIZE = 3

    internal fun scaled(base: Int, multiplier: Double): Int = maxOf(base, (base * multiplier).roundToInt())

    internal fun newSpecies(known: Set<Int>, species: Int, inventory: Inventory): Triple<Inventory, Int, List<Reward>> {
        if (species in known) return Triple(inventory, 0, emptyList())
        val (withRare, rareOverflow) = inventory.addCapped(Items.RARE_CANDY, NEW_SPECIES_CANDIES)
        val (bag, superOverflow) = withRare.addCapped(Items.SUPER_CANDY, NEW_SPECIES_SUPER_CANDIES)
        return Triple(bag, rareOverflow + superOverflow, listOf(
            Reward.Candies(CandyType.RARE, NEW_SPECIES_CANDIES), Reward.Candies(CandyType.SUPER, NEW_SPECIES_SUPER_CANDIES),
        ))
    }

    internal fun luckyBump(rarity: app.pokeplan.core.dex.Rarity, eggLuckPercent: Double, rng: Random) =
        if (rng.nextDouble() * 100 < eggLuckPercent) rarity.next() else rarity

    const val PLAN_FILL_CANDIES = 1
    const val BASE_FILL_CANDIES = 1

    const val OUTBREAK_OPTIONS = 3
    const val OUTBREAK_LEVEL_CANDIES = 1
    const val MAX_PENDING_OUTBREAKS = 5

    const val KEPT_CANDIES = 1
    const val KEPT_POKE = 5
    val KEPT_POINTS: Int = LifeWeight.QUICK.points
}
