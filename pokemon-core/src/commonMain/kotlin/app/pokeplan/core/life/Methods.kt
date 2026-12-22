package app.pokeplan.core.life

import app.pokeplan.core.dex.Egg
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.dex.HatchRules
import app.pokeplan.core.dex.Rarity
import app.pokeplan.core.dex.Region
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.reward.Outcome
import app.pokeplan.core.reward.OutbreakOption
import app.pokeplan.core.reward.PlayerState
import app.pokeplan.core.reward.RewardEngine
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.random.Random

/** The three ways a method brings a Pokémon (`POKEMON_ECOSYSTEM.md` 10.1A). A method is one of these plus its numbers and its scene. */
enum class MethodShape {
    /** Enough actions and one Pokémon is there. */
    FILL,

    /** Enough actions set something up; the Pokémon is there a little later and stays until met. */
    WAIT,

    /** Enough actions open a choice of three. */
    PICK,
}

/** One feature's own way of finding Pokémon. The first one of each life module (audit answer 3A). *(tune)* */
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
    ;

    val options: Int get() = if (shape == MethodShape.PICK) 3 else 1

    companion object {
        fun of(module: LifeModule): PokemonMethod = entries.first { it.module == module }
    }
}

/** A Pokémon (or a choice of three) a method brought. It never expires; [readyAtMillis] is when it can be met. */
@Serializable
data class Encounter(
    val id: String,
    val method: PokemonMethod,
    val options: List<OutbreakOption>,
    val foundAtMillis: Long,
    val readyAtMillis: Long = foundAtMillis,
) {
    fun isReady(nowMillis: Long): Boolean = nowMillis >= readyAtMillis
}

object Methods {
    /** At most this many wait in one module. Further progress is kept and pays out when one is met. */
    const val MAX_WAITING = 5

    data class Step(val progress: Int, val opened: Int)

    /**
     * [added] actions on top of [progress], with [waiting] encounters already there. [bulk] is one import: it opens at most one,
     * and what it leaves behind never reaches a second.
     */
    fun advance(method: PokemonMethod, progress: Int, added: Int, waiting: Int, bulk: Boolean = false): Step {
        val total = progress + added
        val room = (MAX_WAITING - waiting).coerceAtLeast(0)
        val opened = minOf(total / method.needed, if (bulk) minOf(room, 1) else room)
        val left = total - opened * method.needed
        return Step(if (bulk) minOf(left, maxOf(progress, method.needed - 1)) else left, opened)
    }

    fun open(state: PlayerState, method: PokemonMethod, region: Region, id: String, nowMillis: Long, rng: Random): Encounter? {
        val known = state.caught + state.pokemon.map { it.speciesId }
        val chosen = LinkedHashMap<Int, OutbreakOption>()
        var tries = 0
        while (chosen.size < method.options && tries++ < 60) {
            var rarity = Egg.rates(RewardEngine.TASK_EGG_MINUTES, false).roll(rng)
            while (rarity.ordinal > 0 && HatchRules.pool(region, rarity).isEmpty()) rarity = Rarity.entries[rarity.ordinal - 1]
            val option = HatchRules.rollWeighted(region, rarity, rng) { o -> if (o.speciesId !in known) RewardEngine.UNCAUGHT_WEIGHT else 1.0 }
            if (option.speciesId !in chosen) chosen[option.speciesId] = OutbreakOption(option.speciesId, option.formIdentifier)
        }
        if (chosen.isEmpty()) return null
        val wait = if (method.waitMinutes.last == 0) 0L else rng.nextInt(method.waitMinutes.first, method.waitMinutes.last + 1) * 60_000L
        return Encounter(id, method, chosen.values.toList(), nowMillis, nowMillis + wait)
    }

    /** Meets [speciesId] from [encounter]; null when it is not ready or does not offer that Pokémon. */
    fun claim(state: PlayerState, encounter: Encounter, speciesId: Int, newPokemonId: String, nowMillis: Long, rng: Random): Outcome? {
        if (!encounter.isReady(nowMillis)) return null
        val option = encounter.options.firstOrNull { it.speciesId == speciesId } ?: return null
        val partyId = encounter.method.module.partyId
        val p = Hatching.create(newPokemonId, HatchOption(option.speciesId, option.formIdentifier), state.partyOf(partyId).size, nowMillis, RewardEngine.TASK_EGG_MINUTES, rng)
            .copy(partyId = partyId)
        return RewardEngine.join(state, p, fromTask = false)
    }
}
