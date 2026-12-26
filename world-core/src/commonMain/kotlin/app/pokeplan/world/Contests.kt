package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.MoveCategory
import app.pokeplan.core.dex.MoveInfo
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.Moveset
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlinx.serialization.Serializable
import kotlin.random.Random

enum class ContestKind(val label: String, val flavor: String, val types: Set<PokemonType>) {
    COOL("Cool", "spicy", setOf(PokemonType.FIRE, PokemonType.ELECTRIC, PokemonType.DRAGON, PokemonType.FLYING, PokemonType.DARK)),
    BEAUTY("Beauty", "dry", setOf(PokemonType.WATER, PokemonType.ICE, PokemonType.GRASS)),
    CUTE("Cute", "sweet", setOf(PokemonType.NORMAL, PokemonType.FAIRY)),
    SMART("Smart", "bitter", setOf(PokemonType.PSYCHIC, PokemonType.GHOST, PokemonType.POISON, PokemonType.BUG)),
    TOUGH("Tough", "sour", setOf(PokemonType.FIGHTING, PokemonType.ROCK, PokemonType.GROUND, PokemonType.STEEL)),
}

enum class ContestEffect(val label: String, val help: String) {
    STEADY("Steady", "Cannot be jammed"),
    QUICK("Quick", "2 more on the first turn"),
    SHOWSTOPPER("Showstopper", "2 more, 1 fewer next turn"),
    ROUSER("Rouser", "Stirs the crowd more"),
}

enum class RivalHabit(val label: String, val help: String, val extra: List<Int>) {
    EARLY("Early bird", "Strong at the start", listOf(2, 1, 0, 0, 0)),
    BUILDER("Builder", "Grows late", listOf(0, 0, 0, 1, 2)),
    FINISHER("Finisher", "Saves it for the last turn", listOf(0, 0, 0, 0, 3)),
    JAMMER("Jammer", "Interrupts once", listOf(1, 0, 1, 0, 1));

    companion object {
        fun of(species: Int): RivalHabit = entries[Contests.rivalPool.indexOf(species).mod(entries.size)]
    }
}

@Serializable
data class ContestTurn(
    val move: String,
    val hearts: List<Int>,
    val fitting: Boolean = false,
    val combo: Boolean = false,
    val jammed: Boolean = false,
    val burst: Boolean = false,
    val effect: ContestEffect? = null,
)

@Serializable
data class ContestShow(
    val kind: ContestKind,
    val entrantId: String,
    val rank: Int,
    val seed: Long,
    val moves: List<String>,
    val rivals: List<Int>,
    val turns: List<ContestTurn> = emptyList(),
    val crowd: Int = 0,
    val condition: Int = 0,
) {
    val appeal: Int get() = Contests.APPEAL + condition
    val totals: List<Int> get() = (0..rivals.size).map { i -> appeal + turns.sumOf { it.hearts[i] } }
    val over: Boolean get() = turns.size >= Contests.TURNS
    val won: Boolean get() = over && totals.first() >= totals.drop(1).max()

    val jamTurn: Int? get() = if (rivals.none { RivalHabit.of(it) == RivalHabit.JAMMER }) null else 1 + Random(seed * 17 + 3).nextInt(3)
    val jamComing: Boolean get() = !over && turns.size == jamTurn

    fun moveInfos(): List<MoveInfo> = moves.mapNotNull { Dex.move(it) }
}

data class ContestPrize(val poke: Int, val first: Boolean, val candy: Boolean)

data class ContestForecast(val hearts: Int, val fitting: Boolean, val combo: Boolean, val repeated: Boolean, val jammed: Boolean, val burst: Boolean, val crowd: Int, val effect: ContestEffect?)

object Contests {
    val RANKS = listOf("Normal", "Great", "Ultra", "Master")
    private val FIRSTS = listOf(200, 400, 600, 1_000)
    private val RIVAL_BASE = listOf(1, 2, 4, 5)
    const val TURNS = 5
    const val APPEAL = 1
    const val CROWD_MAX = 5
    const val BURST = 4
    const val RIVALS = 3
    const val CONDITION_MAX = 5
    const val BLOCK_BERRIES = 3
    internal val rivalPool = listOf(25, 35, 39, 52, 113, 133, 172, 175, 300, 311, 312, 351, 417, 427, 572)

    fun rank(data: WorldData, kind: ContestKind): Int = data.ribbons[kind.name] ?: 0

    fun rank(data: WorldData, kind: ContestKind, entrantId: String): Int = data.honours[entrantId]?.ribbons?.get(kind.name) ?: 0

    fun setKey(kind: ContestKind, entrantId: String): String = "$entrantId:${kind.name}"

    fun condition(data: WorldData, kind: ContestKind, entrantId: String): Int = data.condition[setKey(kind, entrantId)] ?: 0

    fun blended(data: WorldData, kind: ContestKind, entrantId: String, perfect: Boolean): WorldData? {
        val now = condition(data, kind, entrantId)
        if (now >= CONDITION_MAX) return null
        val next = (now + if (perfect) 2 else 1).coerceAtMost(CONDITION_MAX)
        return data.copy(condition = data.condition + (setKey(kind, entrantId) to next))
    }

    fun moves(data: WorldData, kind: ContestKind, p: OwnedPokemon): List<MoveInfo> {
        val saved = data.contestSets[setKey(kind, p.id)] ?: return p.activeMoves
        val allowed = Moveset.learnable(p).associateBy { it.identifier }
        return saved.mapNotNull { allowed[it] }.ifEmpty { p.activeMoves }
    }

    fun withSet(data: WorldData, kind: ContestKind, p: OwnedPokemon, identifiers: List<String>): WorldData? {
        val key = setKey(kind, p.id)
        if (identifiers.isEmpty()) return data.copy(contestSets = data.contestSets - key)
        if (identifiers.size > Moveset.MAX || identifiers.distinct().size != identifiers.size) return null
        val allowed = Moveset.learnable(p).map { it.identifier }.toSet()
        return if (identifiers.all { it in allowed }) data.copy(contestSets = data.contestSets + (key to identifiers)) else null
    }

    fun fits(kind: ContestKind, move: MoveInfo): Boolean = move.type in kind.types

    fun effect(move: MoveInfo): ContestEffect? {
        val power = move.power
        return when {
            move.category == MoveCategory.STATUS -> ContestEffect.STEADY
            move.priority > 0 -> ContestEffect.QUICK
            power != null && power >= 100 -> ContestEffect.SHOWSTOPPER
            power != null && power <= 60 -> ContestEffect.ROUSER
            else -> null
        }
    }

    fun bestSet(kind: ContestKind, p: OwnedPokemon): List<MoveInfo> {
        val pool = (Moveset.learnable(p) + p.activeMoves).distinctBy { it.identifier }
            .sortedWith(compareByDescending<MoveInfo> { fits(kind, it) }.thenByDescending { effect(it) != null }.thenBy { it.name })
        val fitting = pool.filter { fits(kind, it) }.distinctBy { effect(it) }.take(Moveset.MAX - 1)
        val steady = pool.filter { effect(it) == ContestEffect.STEADY && it !in fitting }.take(1)
        return (fitting + steady + pool).distinctBy { it.identifier }.take(Moveset.MAX)
    }

    fun suits(data: WorldData, kind: ContestKind, p: OwnedPokemon): Int = moves(data, kind, p).count { fits(kind, it) }

    fun start(data: WorldData, kind: ContestKind, entrant: OwnedPokemon, seed: Long): ContestShow {
        val rank = rank(data, kind, entrant.id).coerceAtMost(RANKS.lastIndex)
        val shuffled = rivalPool.filter { it != entrant.speciesId }.shuffled(Random(seed * 31 + kind.ordinal))
        val rivals = shuffled.distinctBy { RivalHabit.of(it) }.take(RIVALS)
        return ContestShow(kind, entrant.id, rank, seed, moves(data, kind, entrant).map { it.identifier }, rivals, condition = condition(data, kind, entrant.id))
    }

    fun forecast(show: ContestShow, entrant: OwnedPokemon, choice: Int): ContestForecast {
        val move = show.moveInfos().getOrNull(choice)
        val last = show.turns.lastOrNull()
        val effect = move?.let { effect(it) }
        val fitting = move != null && fits(show.kind, move)
        val repeated = move != null && last?.move == move.name
        val combo = fitting && !repeated && last?.fitting == true
        val jammed = show.jamComing && effect != ContestEffect.STEADY
        val stirred = if (repeated) 0 else if (!fitting) -1 else if (effect == ContestEffect.ROUSER) 2 else 1
        val raw = (show.crowd + stirred).coerceIn(0, CROWD_MAX)
        val burst = raw == CROWD_MAX
        var hearts = 1 + entrant.level / 25
        if (fitting) hearts += 2
        if (combo) hearts += 1
        if (repeated) hearts -= 2
        if (jammed) hearts -= 2
        if (effect == ContestEffect.QUICK && show.turns.isEmpty()) hearts += 2
        if (effect == ContestEffect.SHOWSTOPPER) hearts += 2
        if (last?.effect == ContestEffect.SHOWSTOPPER) hearts -= 1
        if (burst) hearts += BURST
        return ContestForecast(hearts.coerceAtLeast(0), fitting, combo, repeated, jammed, burst, if (burst) 0 else raw, effect)
    }

    fun play(show: ContestShow, entrant: OwnedPokemon, choice: Int): ContestShow {
        if (show.over) return show
        val mine = forecast(show, entrant, choice)
        val turn = show.turns.size
        val random = Random(show.seed * 131 + turn)
        val others = show.rivals.map { RIVAL_BASE[show.rank] + random.nextInt(2) + RivalHabit.of(it).extra[turn] }
        val name = show.moveInfos().getOrNull(choice)?.name ?: "Struggle"
        return show.copy(
            turns = show.turns + ContestTurn(name, listOf(mine.hearts) + others, mine.fitting, mine.combo, mine.jammed, mine.burst, mine.effect),
            crowd = mine.crowd,
        )
    }

    fun prize(data: WorldData, show: ContestShow): ContestPrize? {
        if (!show.won || rank(data, show.kind, show.entrantId) != show.rank) return null
        val first = rank(data, show.kind) == show.rank
        return ContestPrize(100 * (show.rank + 1) + if (first) FIRSTS[show.rank] else 0, first, first && show.rank == RANKS.lastIndex)
    }

    fun awarded(data: WorldData, show: ContestShow): WorldData {
        val prize = prize(data, show) ?: return data
        return data.honour(listOf(show.entrantId)) { it.copy(ribbons = it.ribbons + (show.kind.name to show.rank + 1)) }.copy(
            ribbons = data.ribbons + (show.kind.name to maxOf(rank(data, show.kind), show.rank + 1)),
            items = if (prize.candy) data.items + (Items.RARE_CANDY to (data.items[Items.RARE_CANDY] ?: 0) + 1) else data.items,
            pokeEarned = data.pokeEarned + prize.poke,
        )
    }
}

object Blender {
    const val TURN_MILLIS = 1_600L
    const val TARGET = 135f
    const val WINDOW = 25f

    fun angle(elapsed: Long): Float = (elapsed % TURN_MILLIS) * 360f / TURN_MILLIS

    fun hit(elapsed: Long): Boolean = kotlin.math.abs(angle(elapsed) - TARGET) <= WINDOW
}
