package app.pokeplan.core.life

import app.pokeplan.core.pokemon.ActiveLure
import app.pokeplan.core.pokemon.CollectionNeeds
import app.pokeplan.core.pokemon.LureKind
import app.pokeplan.core.pokemon.LureSite
import app.pokeplan.core.pokemon.Lures
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.Egg
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.dex.Region
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.reward.Outcome
import app.pokeplan.core.reward.OutbreakOption
import app.pokeplan.core.reward.PlayerState
import app.pokeplan.core.reward.RewardEngine
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.random.Random
import app.pokeplan.core.reward.join

enum class MethodShape {
    FILL,

    WAIT,

    PICK,
}

@Serializable
enum class PokemonMethod(
    val module: LifeModule,
    val shape: MethodShape,
    val needed: Int,
    val label: String,
    val action: String,
    val ready: String,
    val waitMinutes: IntRange = 0..0,
) {
    @SerialName("mystery-gift") MYSTERY_GIFT(LifeModule.PLAN, MethodShape.WAIT, 1, "Mystery Gift", "one-off event reached", "A Mystery Gift is waiting"),
    @SerialName("honey-tree") HONEY_TREE(LifeModule.CARE, MethodShape.WAIT, 3, "Honey Tree", "routines", "Something is at the Honey Tree", 10..60),
    @SerialName("poke-radar") POKE_RADAR(LifeModule.HEAL, MethodShape.PICK, 2, "Poké Radar", "activities", "The grass is rustling"),
    @SerialName("gimmighoul-coins") GIMMIGHOUL_COINS(LifeModule.MINT, MethodShape.FILL, 4, "Gimmighoul coins", "records", "The coins drew a Pokémon"),
    @SerialName("secret-base") SECRET_BASE(LifeModule.BASE, MethodShape.FILL, 5, "Secret Base visitor", "chores", "A visitor dropped into your base"),
    @SerialName("snap") SNAP(LifeModule.LINK, MethodShape.PICK, 2, "Pokémon Snap", "memories", "Your photos are ready to look at"),
    @SerialName("hot-spring") HOT_SPRING(LifeModule.CARE, MethodShape.FILL, 3, "Hot spring", "breaks", "Someone strolled into the hot spring"),
    @SerialName("dream-world") DREAM_WORLD(LifeModule.CARE, MethodShape.FILL, 3, "Dream World", "days of writing", "Someone is dreaming here"),
    @SerialName("unown") UNOWN(LifeModule.PLAN, MethodShape.FILL, 7, "Unown", "days of notes", "Your notes spelled something"),
    @SerialName("rotom") ROTOM(LifeModule.BASE, MethodShape.FILL, 3, "Rotom", "upkeeps", "Rotom came out of an appliance"),
    @SerialName("pokeblock") POKEBLOCK(LifeModule.BASE, MethodShape.WAIT, 3, "Pokéblocks", "cooks", "Someone is drawn to the Pokéblock", 10..60),
    @SerialName("safari-zone") SAFARI_ZONE(LifeModule.HEAL, MethodShape.FILL, 10, "Safari walk", "steps", "Something followed you on your walk"),
    @SerialName("pokemon-sleep") POKEMON_SLEEP(LifeModule.HEAL, MethodShape.FILL, 3, "Pokémon Sleep", "nights", "Someone came to sleep beside you"),
    @SerialName("fishing-rod") FISHING_ROD(LifeModule.HEAL, MethodShape.WAIT, 3, "Fishing rod", "days", "Something bit", 10..60),
    @SerialName("pokemon-center") POKEMON_CENTER(LifeModule.HEAL, MethodShape.WAIT, 5, "Nurse's egg", "records", "The egg is ready to hatch", 10..60),
    @SerialName("bill-trade") BILL_TRADE(LifeModule.MINT, MethodShape.FILL, 1, "In-game trade", "payments", "A trader has an offer"),
    ;

    val options: Int get() = if (shape == MethodShape.PICK) 3 else 1

    companion object {
        fun of(module: LifeModule): PokemonMethod = entries.first { it.module == module }
    }
}

@Serializable
data class Encounter(
    val id: String,
    val method: PokemonMethod,
    val options: List<OutbreakOption>,
    val foundAtMillis: Long,
    val readyAtMillis: Long = foundAtMillis,
    val shinyBoost: Double = 1.0,
) {
    fun isReady(nowMillis: Long): Boolean = nowMillis >= readyAtMillis
}

object Methods {
    const val MAX_WAITING = 5

    data class Step(val progress: Int, val opened: Int)

    fun advance(method: PokemonMethod, progress: Int, added: Int, waiting: Int, bulk: Boolean = false): Step {
        val total = progress + added
        val room = (MAX_WAITING - waiting).coerceAtLeast(0)
        val opened = minOf(total / method.needed, if (bulk) minOf(room, 1) else room)
        val left = total - opened * method.needed
        return Step(if (bulk) minOf(left, maxOf(progress, method.needed - 1)) else left, opened)
    }

    private const val UNOWN_ID = 201
    const val ROTOM_ID = 479

    data class Found(val encounter: Encounter?, val state: PlayerState)

    fun openFound(state: PlayerState, method: PokemonMethod, region: Region, id: String, nowMillis: Long, rng: Random, waitingForms: Set<String> = emptySet()): Found {
        if (!Lures.bends(method)) return Found(open(state, method, region, id, nowMillis, rng, waitingForms), state)
        val picked = Lures.at(state.lures, LureSite(Lures.method(method), method.module))
        val used = mutableSetOf<ActiveLure>()
        val chosen = options(state.needs(), method, region, rng, picked, used)
        if (chosen.isEmpty()) return Found(null, state)
        return Found(encounter(method, chosen, id, nowMillis, rng, Lures.shinyBoost(picked)), state.copy(lures = Lures.spend(state.lures, used)))
    }

    private fun encounter(method: PokemonMethod, chosen: List<OutbreakOption>, id: String, nowMillis: Long, rng: Random, shinyBoost: Double): Encounter {
        val wait = if (method.waitMinutes.last == 0) 0L else rng.nextInt(method.waitMinutes.first, method.waitMinutes.last + 1) * 60_000L
        return Encounter(id, method, chosen, nowMillis, nowMillis + wait, shinyBoost)
    }

    fun open(state: PlayerState, method: PokemonMethod, region: Region, id: String, nowMillis: Long, rng: Random, waitingForms: Set<String> = emptySet()): Encounter? {
        if (method == PokemonMethod.ROTOM) {
            val forms = Dex.formsOf(ROTOM_ID).map { it.identifier }
            val held = state.pokemon.filter { it.speciesId == ROTOM_ID }.map { it.formIdentifier }.toSet() + waitingForms
            return Encounter(id, method, listOf(OutbreakOption(ROTOM_ID, forms.filterNot { it in held }.ifEmpty { forms }.random(rng))), nowMillis, nowMillis)
        }
        if (method == PokemonMethod.UNOWN) return Encounter(id, method, listOf(OutbreakOption(UNOWN_ID, Dex.defaultForm(UNOWN_ID).identifier)), nowMillis, nowMillis)
        if (Lures.bends(method)) return openFound(state, method, region, id, nowMillis, rng, waitingForms).encounter
        val chosen = options(state.needs(), method, region, rng)
        if (chosen.isEmpty()) return null
        return encounter(method, chosen, id, nowMillis, rng, 1.0)
    }

    fun options(
        needs: CollectionNeeds,
        method: PokemonMethod,
        region: Region,
        rng: Random,
        picked: Map<LureKind, ActiveLure> = emptyMap(),
        used: MutableSet<ActiveLure> = mutableSetOf(),
    ): List<OutbreakOption> {
        val chosen = LinkedHashMap<Int, OutbreakOption>()
        var tries = 0
        while (chosen.size < method.options && tries++ < 60) {
            val roll = Lures.roll(picked, region, Egg.rates(RewardEngine.TASK_EGG_MINUTES, false).weights, rng, needs)
            val option = roll.option
            if (option.speciesId in chosen) continue
            used += roll.used
            chosen[option.speciesId] = OutbreakOption(option.speciesId, option.formIdentifier)
        }
        return chosen.values.toList()
    }

    fun claim(state: PlayerState, encounter: Encounter, speciesId: Int, newPokemonId: String, nowMillis: Long, rng: Random): Outcome? {
        if (!encounter.isReady(nowMillis)) return null
        val option = encounter.options.firstOrNull { it.speciesId == speciesId } ?: return null
        val partyId = encounter.method.module.partyId
        val p = Hatching.create(newPokemonId, HatchOption(option.speciesId, option.formIdentifier), state.partyOf(partyId).size, nowMillis, RewardEngine.TASK_EGG_MINUTES, rng, encounter.shinyBoost, state.needs())
            .copy(partyId = partyId)
            .let { if (encounter.method == PokemonMethod.UNOWN) it.copy(cosmeticForm = newLetter(state, rng)) else it }
        return RewardEngine.join(state, p, fromTask = false)
    }

    private fun newLetter(state: PlayerState, rng: Random): String? {
        val letters = listOf<String?>(null) + CosmeticForms.variants(UNOWN_ID)
        val held = state.pokemon.filter { it.speciesId == UNOWN_ID }.map { it.cosmeticForm }.toSet()
        return letters.filterNot { it in held }.ifEmpty { letters }.random(rng)
    }
}
