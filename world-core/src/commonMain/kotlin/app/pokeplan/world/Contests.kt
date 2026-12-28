package app.pokeplan.world

import app.pokeplan.core.dex.ContestRivalInfo
import app.pokeplan.core.dex.MoveInfo
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.Moveset
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlinx.serialization.Serializable
import kotlin.random.Random

enum class ContestKind(val label: String, val flavor: String) {
    COOL("Cool", "spicy"),
    BEAUTY("Beauty", "dry"),
    CUTE("Cute", "sweet"),
    SMART("Smart", "bitter"),
    TOUGH("Tough", "sour");

    fun feels(move: ContestKind): Int = when ((move.ordinal - ordinal).mod(entries.size)) {
        0 -> 1
        1, entries.size - 1 -> 0
        else -> -1
    }
}

@Serializable
data class ContestShow(
    val kind: ContestKind,
    val entrantId: String,
    val rank: Int,
    val seed: Long,
    val moves: List<String>,
    val cast: List<Int> = emptyList(),
    val turns: List<ContestTurn> = emptyList(),
    val crowd: Int = 0,
    val condition: Int = 0,
    val order: List<Int> = emptyList(),
    val stands: List<ContestStand> = emptyList(),
    val season: Int = 0,
    val stage: Int = 0,
    val banked: List<Int> = emptyList(),
) {
    val current: Boolean get() = cast.size == Contests.RIVALS && order.size == cast.size + 1 && stands.size == order.size
    val festival: Boolean get() = season > 0
    val between: Boolean get() = festival && over && stage < Contests.FESTIVAL_SHOWS - 1
    val grand: List<Int> get() = totals.mapIndexed { i, hearts -> hearts + (banked.getOrNull(i) ?: 0) }

    val rivals: List<ContestRivalInfo> get() = cast.map { ContestRivals.of(it) }
    val appeals: List<Int> get() = listOf(Contests.APPEAL + condition) + rivals.map { ContestRivals.opening(it, kind) + Contests.edge(season) }
    val totals: List<Int> get() = appeals.mapIndexed { i, start -> start + turns.sumOf { it.hearts(i) } }
    val over: Boolean get() = turns.size >= Contests.TURNS
    val won: Boolean get() = over && !between && grand.first() >= grand.drop(1).max()
    val place: Int get() = order.indexOf(0)
    val resting: Boolean get() = !over && stands.first().idle

    fun contestMoves(): List<ContestMove> = moves.map { ContestMoves.of(it) }
}

data class ContestPrize(val poke: Int, val first: Boolean, val candy: Boolean)

@Serializable
data class ContestWin(val name: String, val form: Int, val shiny: Boolean, val kind: ContestKind? = null, val rank: Int = 0, val season: Int = 0)

object Contests {
    private const val PAIR_POOL = 24
    private const val SEASON_HEARTS = 2
    val RANKS = listOf("Normal", "Great", "Ultra", "Master")
    private val FIRSTS = listOf(200, 400, 600, 1_000)
    const val TURNS = 5
    const val APPEAL = 1
    const val CROWD_MAX = ContestStage.CROWD
    const val STARS_MAX = ContestStage.STARS
    const val RIVALS = 3
    const val CONDITION_MAX = 5
    const val BLOCK_BERRIES = 3
    const val FESTIVAL_OPENS = 3
    const val FESTIVAL_SHOWS = 3
    const val WINNERS_KEPT = 40
    val FESTIVAL_PRIZES = listOf(600, 800, 1_000, 1_200, 1_500)

    val RIBBONS: Int get() = ContestKind.entries.size * RANKS.size

    fun ribbons(world: WorldData): Int = ContestKind.entries.sumOf { rank(world, it) }

    fun running(data: WorldData): ContestShow? = data.contest?.takeIf { it.current }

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

    fun fits(kind: ContestKind, move: MoveInfo): Boolean = ContestMoves.of(move).kind == kind

    private fun worth(kind: ContestKind, move: ContestMove): Int = move.effect.worth + kind.feels(move.kind)

    fun bestSet(kind: ContestKind, p: OwnedPokemon): List<MoveInfo> {
        val pool = (Moveset.learnable(p) + p.activeMoves).distinctBy { it.identifier }.map { ContestMoves.of(it) }
            .sortedWith(compareByDescending<ContestMove> { worth(kind, it) }.thenBy { it.move.name })
        if (pool.size <= Moveset.MAX) return pool.map { it.move }
        fun pair(a: ContestMove, b: ContestMove): Int = 3 * worth(kind, a) + 2 * worth(kind, b) + if (b.comboAfter(a)) 2 * b.effect.hearts else 0
        val steady = pool.filter { it.effect.worth > 1 }.ifEmpty { pool }
        val openers = (steady.take(PAIR_POOL) + steady.filter { it.starts != null }).distinct()
        var best = listOf(steady.first())
        var most = -1
        openers.forEach { a ->
            steady.forEach { b ->
                val sum = if (a == b) -1 else pair(a, b)
                if (sum > most) { most = sum; best = listOf(a, b) }
            }
        }
        val guard = steady.filter { it.effect == ContestEffect.AVOID_STARTLE || it.effect == ContestEffect.AVOID_STARTLE_ONCE }.firstOrNull { it !in best }
        val rest = steady.sortedByDescending { move -> worth(kind, move) + if (best.any { move.comboAfter(it) }) move.effect.hearts else 0 }
        return (best + (rest - best.toSet()).take(1) + listOfNotNull(guard) + rest + pool).distinct().take(Moveset.MAX).map { it.move }
    }

    fun suits(data: WorldData, kind: ContestKind, p: OwnedPokemon): Int = moves(data, kind, p).count { fits(kind, it) }

    fun edge(season: Int): Int = (season - 1).coerceIn(0, TURNS) * SEASON_HEARTS

    private fun staged(show: ContestShow): ContestShow {
        val appeals = show.appeals
        val order = appeals.indices.shuffled(Random(show.seed * 31 + 7)).sortedByDescending { appeals[it] }
        return show.copy(order = order, stands = List(appeals.size) { ContestStand() })
    }

    private fun cast(kind: ContestKind, rank: Int, entrant: OwnedPokemon, seed: Long): List<Int> =
        ContestRivals.at(rank, kind).shuffled(Random(seed * 31 + kind.ordinal)).sortedBy { ContestRivals.of(it).speciesId == entrant.speciesId }
            .distinctBy { ContestRivals.of(it).speciesId }.take(RIVALS)

    fun start(data: WorldData, kind: ContestKind, entrant: OwnedPokemon, seed: Long): ContestShow {
        val rank = rank(data, kind, entrant.id).coerceAtMost(RANKS.lastIndex)
        return staged(ContestShow(kind, entrant.id, rank, seed, moves(data, kind, entrant).map { it.identifier }, cast(kind, rank, entrant, seed), condition = condition(data, kind, entrant.id)))
    }

    fun mastered(data: WorldData): Int = ContestKind.entries.count { rank(data, it) >= RANKS.size }

    fun festivalOpen(data: WorldData): Boolean = mastered(data) >= FESTIVAL_OPENS

    fun season(data: WorldData): Int = data.festivalWins + 1

    fun festivalKinds(season: Int): List<ContestKind> = List(FESTIVAL_SHOWS) { ContestKind.entries[(season - 1 + it) % ContestKind.entries.size] }

    fun festival(data: WorldData, entrant: OwnedPokemon, seed: Long): ContestShow? {
        if (!festivalOpen(data)) return null
        val season = season(data)
        val kind = festivalKinds(season).first()
        val cast = cast(kind, RANKS.lastIndex, entrant, seed)
        return staged(ContestShow(kind, entrant.id, RANKS.lastIndex, seed, moves(data, kind, entrant).map { it.identifier }, cast, condition = condition(data, kind, entrant.id), season = season))
    }

    fun nextShow(data: WorldData, show: ContestShow, entrant: OwnedPokemon): ContestShow {
        val stage = show.stage + 1
        val kind = festivalKinds(show.season)[stage]
        return staged(
            show.copy(
                kind = kind, seed = show.seed + 7_919, moves = moves(data, kind, entrant).map { it.identifier }, turns = emptyList(), crowd = 0,
                condition = condition(data, kind, entrant.id), stage = stage, banked = show.grand,
            ),
        )
    }

    private fun stage(show: ContestShow): ContestStage =
        ContestStage(show.kind, show.order, show.stands, show.crowd, show.turns.size == TURNS - 1, Random(show.seed * 131 + show.turns.size))

    fun forecast(show: ContestShow, choice: Int): ContestForecast =
        stage(show).forecast(0, show.contestMoves().getOrNull(choice) ?: ContestMoves.struggle)

    fun play(show: ContestShow, choice: Int): ContestShow {
        if (show.over || !show.current) return show
        val stage = stage(show)
        val left = TURNS - 1 - show.turns.size
        val nerves = Random(show.seed * 257 + show.turns.size)
        val mine = show.contestMoves().getOrNull(choice) ?: ContestMoves.struggle
        val picks = listOf(mine) + show.rivals.mapIndexed { i, rival -> ContestRivals.pick(stage, i + 1, rival, show.order.indexOf(i + 1), left, show.festival, nerves) }
        val (turn, stands) = stage.turn(picks)
        val next = show.copy(turns = show.turns + turn, crowd = stage.crowd, stands = stands)
        return next.copy(order = stage.nextOrder(next.totals))
    }

    fun prize(data: WorldData, show: ContestShow): ContestPrize? {
        if (!show.won) return null
        if (show.festival) return FESTIVAL_PRIZES.getOrNull(show.season - 1)?.takeIf { show.season == season(data) }?.let { ContestPrize(it, first = true, candy = false) }
        if (rank(data, show.kind, show.entrantId) != show.rank) return null
        val first = rank(data, show.kind) == show.rank
        return ContestPrize(100 * (show.rank + 1) + if (first) FIRSTS[show.rank] else 0, first, first && show.rank == RANKS.lastIndex)
    }

    fun recorded(data: WorldData, show: ContestShow, entrant: OwnedPokemon): WorldData {
        if (!show.won) return data
        val win = ContestWin(entrant.nickname, entrant.shownForm.id, entrant.isShiny, show.kind.takeUnless { show.festival }, show.rank, show.season)
        return data.copy(
            winners = (listOf(win) + data.winners).take(WINNERS_KEPT),
            festivalWins = if (show.festival && show.season == season(data)) data.festivalWins + 1 else data.festivalWins,
        )
    }

    fun awarded(data: WorldData, show: ContestShow): WorldData {
        val prize = prize(data, show) ?: return data
        if (show.festival) return data.copy(pokeEarned = data.pokeEarned + prize.poke)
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
