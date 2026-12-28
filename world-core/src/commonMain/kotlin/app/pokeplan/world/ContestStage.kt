package app.pokeplan.world

import app.pokeplan.core.dex.ContestRivalInfo
import app.pokeplan.core.dex.Dex
import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
data class ContestStand(
    val stars: Int = 0,
    val watched: Boolean = false,
    val last: String? = null,
    val repeats: Int = 0,
    val resting: Boolean = false,
    val finished: Boolean = false,
) {
    val idle: Boolean get() = resting || finished
}

@Serializable
data class ContestAct(
    val who: Int,
    val move: String = "",
    val hearts: Int = 0,
    val jams: List<Int> = emptyList(),
    val crowd: Int = 0,
    val combo: Boolean = false,
    val watched: Boolean = false,
    val repeated: Boolean = false,
    val star: Boolean = false,
    val burst: Boolean = false,
    val nervous: Boolean = false,
    val idle: Boolean = false,
) {
    val jamming: Boolean get() = jams.any { it > 0 }
}

@Serializable
data class ContestTurn(val acts: List<ContestAct> = emptyList()) {
    fun jammed(who: Int): Int = acts.sumOf { it.jams.getOrElse(who) { 0 } }

    fun hearts(who: Int): Int = acts.filter { it.who == who }.sumOf { it.hearts } - jammed(who)

    fun hearts(who: Int, shown: Int): Int = ContestTurn(acts.take(shown)).hearts(who)

    fun act(who: Int): ContestAct? = acts.firstOrNull { it.who == who }
}

data class ContestForecast(val hearts: Int, val jam: Int, val fitting: Boolean, val combo: Boolean, val starts: Boolean, val repeated: Boolean, val burst: Boolean)

internal class ContestStage(private val kind: ContestKind, private val order: List<Int>, private val stands: List<ContestStand>, crowd: Int, private val lastTurn: Boolean, private val random: Random) {
    private class Live(stand: ContestStand) {
        var stars = stand.stars
        var watched = stand.watched
        var hearts = 0
        var nervous = false
        var guarded = false
        var guardedOnce = false
        var exposed = false
        var softened = 0
        var tough = false
        var kind: ContestKind? = null
    }

    private val live = stands.map { Live(it) }
    private val next = stands.toMutableList()
    private val queue = arrayOfNulls<Int>(stands.size)
    private var scrambled = false
    private var frozenBy: Int? = null
    var crowd = crowd
        private set

    fun turn(picks: List<ContestMove>): Pair<ContestTurn, List<ContestStand>> {
        val acts = order.map { act(it, picks[it]) }
        return ContestTurn(acts) to next.toList()
    }

    fun nextOrder(totals: List<Int>): List<Int> {
        val ranked = totals.indices.shuffled(random).sortedByDescending { totals[it] }
        if (scrambled) return totals.indices.shuffled(random)
        val out = ranked.toMutableList()
        order.forEach { who ->
            when (queue[who]) {
                FIRST -> { out.remove(who); out.add(0, who) }
                LAST -> { out.remove(who); out.add(who) }
            }
        }
        return out
    }

    private fun before(who: Int): List<Int> = order.takeWhile { it != who }.filter { !stands[it].idle }

    private fun act(who: Int, move: ContestMove): ContestAct {
        val stand = stands[who]
        val me = live[who]
        if (stand.idle) {
            next[who] = stand.copy(resting = false, watched = false, last = null, repeats = 0)
            return ContestAct(who, idle = true)
        }
        if (me.nervous) {
            next[who] = stand.copy(stars = me.stars, watched = false, last = null, repeats = 0)
            return ContestAct(who, move.move.identifier, nervous = true)
        }
        val effect = move.effect
        me.kind = move.kind
        val repeats = if (stand.last == move.move.identifier && effect != ContestEffect.REPETITION_NOT_BORING) stand.repeats + 1 else 0
        val combo = repeats == 0 && me.watched && move.comboAfter(stand.last?.let { ContestMoves.of(it) })
        val starsBefore = me.stars
        val jams = MutableList(stands.size) { 0 }
        me.hearts = appeal(who, move)
        strike(who, move, jams)
        unsettle(who, effect)
        val gained = effect == ContestEffect.IMPROVE_CONDITION_PREVENT_NERVOUSNESS && me.stars < STARS
        if (gained) me.stars++
        me.hearts += if (effect == ContestEffect.BETTER_WITH_GOOD_CONDITION) starsBefore * 3 else starsBefore
        if (combo) me.hearts += effect.hearts
        if (repeats > 0) me.hearts -= repeats + 1
        me.watched = !combo && repeats == 0 && move.starts != null
        val stirred = stir(who, move, repeats > 0)
        val burst = stirred > 0 && crowd == CROWD
        if (stirred > 0) me.hearts += if (burst) BURST else 1
        if (burst) crowd = 0
        next[who] = ContestStand(
            stars = me.stars, watched = me.watched, last = move.move.identifier, repeats = repeats,
            resting = effect == ContestEffect.JAMS_OTHERS_BUT_MISS_ONE_TURN, finished = effect == ContestEffect.GREAT_APPEAL_BUT_NO_MORE_MOVES,
        )
        return ContestAct(who, move.move.identifier, me.hearts, jams, stirred, combo, me.watched, repeats > 0, gained, burst)
    }

    private fun appeal(who: Int, move: ContestMove): Int {
        val place = order.indexOf(who)
        val effect = move.effect
        val base = effect.hearts
        val ahead = before(who).lastOrNull()
        return when (effect) {
            ContestEffect.BETTER_IF_FIRST -> if (place == 0) base * 3 else base
            ContestEffect.BETTER_IF_LAST -> if (place == order.lastIndex) base * 3 else base
            ContestEffect.BETTER_WHEN_LATER -> if (place == 0) 1 else place * 2
            ContestEffect.APPEAL_AS_GOOD_AS_PREV_ONES -> base + before(who).sumOf { live[it].hearts }.coerceAtLeast(0) / 2
            ContestEffect.APPEAL_AS_GOOD_AS_PREV_ONE -> base + (ahead?.let { live[it].hearts } ?: 0).coerceAtLeast(0)
            ContestEffect.QUALITY_DEPENDS_ON_TIMING -> TIMING[random.nextInt(TIMING.size)]
            ContestEffect.BETTER_IF_SAME_TYPE -> if (ahead != null && live[ahead].kind == move.kind) base * 3 else base
            ContestEffect.BETTER_IF_DIFF_TYPE -> if (ahead != null && live[ahead].kind != move.kind) base * 3 else base
            ContestEffect.AFFECTED_BY_PREV_APPEAL -> {
                val other = ahead?.let { live[it].hearts } ?: base
                if (base > other) base * 2 else if (base < other) 0 else base
            }
            ContestEffect.BETTER_WHEN_AUDIENCE_EXCITED -> EXCITED[crowd.coerceIn(0, EXCITED.lastIndex)]
            else -> base
        }
    }

    private fun strike(who: Int, move: ContestMove, jams: MutableList<Int>) {
        val effect = move.effect
        val me = live[who]
        val prior = before(who)
        fun hit(target: Int, size: Int) {
            val it = live[target]
            if (it.nervous || shrugs(it)) return
            val doubled = if (it.exposed) size * 2 else size
            val jam = if (it.tough) 1 else (doubled - it.softened).coerceAtLeast(0)
            it.hearts -= jam
            jams[target] += jam
        }
        fun each(size: (Live) -> Int) = prior.forEach { hit(it, size(live[it])) }
        fun ofKind(kind: ContestKind) = each { if (it.kind == kind) 4 else 1 }
        when (effect) {
            ContestEffect.STARTLE_FRONT_MON, ContestEffect.STARTLE_PREV_MON, ContestEffect.BADLY_STARTLE_FRONT_MON -> prior.lastOrNull()?.let { hit(it, effect.jam) }
            ContestEffect.STARTLE_PREV_MON_2 -> prior.lastOrNull()?.let { hit(it, listOf(2, 2, 4, 4, 4, 4, 4, 4, 6, 6)[random.nextInt(10)]) }
            ContestEffect.STARTLE_PREV_MONS_2 -> each { listOf(0, 1, 1, 2, 2, 3, 3, 4, 4, 6)[random.nextInt(10)] }
            ContestEffect.SLIGHTLY_STARTLE_PREV_MONS, ContestEffect.STARTLE_PREV_MONS, ContestEffect.BADLY_STARTLE_PREV_MONS,
            ContestEffect.JAMS_OTHERS_BUT_MISS_ONE_TURN -> each { effect.jam }
            ContestEffect.STARTLE_MON_WITH_JUDGES_ATTENTION -> each { if (it.watched) 5 else 1 }
            ContestEffect.STARTLE_MONS_SAME_TYPE_APPEAL -> ofKind(move.kind)
            ContestEffect.STARTLE_MONS_COOL_APPEAL -> ofKind(ContestKind.COOL)
            ContestEffect.STARTLE_MONS_BEAUTY_APPEAL -> ofKind(ContestKind.BEAUTY)
            ContestEffect.STARTLE_MONS_CUTE_APPEAL -> ofKind(ContestKind.CUTE)
            ContestEffect.STARTLE_MONS_SMART_APPEAL -> ofKind(ContestKind.SMART)
            ContestEffect.STARTLE_MONS_TOUGH_APPEAL -> ofKind(ContestKind.TOUGH)
            ContestEffect.BADLY_STARTLES_MONS_IN_GOOD_CONDITION -> each { if (it.stars > 0) 4 else 1 }
            ContestEffect.BADLY_STARTLE_MONS_WITH_GOOD_APPEALS -> each { if (it.hearts > 0) (it.hearts + 1) / 2 else 1 }
            ContestEffect.WORSEN_CONDITION_OF_PREV_MONS -> prior.map { live[it] }.filter { it.stars > 0 && !shrugs(it) }.forEach { it.stars = 0 }
            ContestEffect.SHIFT_JUDGE_ATTENTION -> prior.map { live[it] }.filter { it.watched && !shrugs(it) }.forEach { it.watched = false }
            ContestEffect.AVOID_STARTLE_ONCE -> me.guardedOnce = true
            ContestEffect.AVOID_STARTLE -> me.guarded = true
            ContestEffect.AVOID_STARTLE_SLIGHTLY -> me.softened = 2
            ContestEffect.USER_LESS_EASILY_STARTLED -> me.tough = true
            ContestEffect.USER_MORE_EASILY_STARTLED -> me.exposed = true
            else -> Unit
        }
        prior.forEach { next[it] = next[it].copy(stars = live[it].stars, watched = live[it].watched) }
    }

    private fun shrugs(it: Live): Boolean {
        if (it.guarded) return true
        if (!it.guardedOnce) return false
        it.guardedOnce = false
        return true
    }

    private fun unsettle(who: Int, effect: ContestEffect) {
        val after = order.drop(order.indexOf(who) + 1).filter { !stands[it].idle && !live[it].nervous }
        when (effect) {
            ContestEffect.MAKE_FOLLOWING_MON_NERVOUS -> after.firstOrNull()?.let { live[it].nervous = true }
            ContestEffect.MAKE_FOLLOWING_MONS_NERVOUS -> after.forEach {
                val odds = NERVES / after.size + (if (live[it].watched) 10 else 0) - live[it].stars * 10
                if (random.nextInt(100) < odds) live[it].nervous = true
            }
            ContestEffect.NEXT_APPEAL_EARLIER -> queue[who] = FIRST
            ContestEffect.NEXT_APPEAL_LATER -> queue[who] = LAST
            ContestEffect.SCRAMBLE_NEXT_TURN_ORDER, ContestEffect.MAKE_SCRAMBLING_TURN_ORDER_EASIER -> scrambled = !lastTurn
            ContestEffect.DONT_EXCITE_AUDIENCE -> if (frozenBy == null) frozenBy = who
            else -> Unit
        }
    }

    private fun stir(who: Int, move: ContestMove, repeated: Boolean): Int {
        if (frozenBy != null && frozenBy != who) return 0
        val feeling = if (move.effect == ContestEffect.EXCITE_AUDIENCE_IN_ANY_CONTEST) 1 else kind.feels(move.kind)
        if (feeling > 0 && repeated) return 0
        crowd = (crowd + feeling).coerceIn(0, CROWD)
        return feeling
    }

    fun forecast(who: Int, move: ContestMove): ContestForecast {
        val stand = stands[who]
        val effect = move.effect
        val place = order.indexOf(who)
        val repeated = stand.last == move.move.identifier && effect != ContestEffect.REPETITION_NOT_BORING
        val combo = !repeated && stand.watched && move.comboAfter(stand.last?.let { ContestMoves.of(it) })
        val feeling = if (effect == ContestEffect.EXCITE_AUDIENCE_IN_ANY_CONTEST) 1 else kind.feels(move.kind)
        val burst = feeling > 0 && !repeated && crowd == CROWD - 1
        var hearts = when (effect) {
            ContestEffect.BETTER_IF_FIRST -> if (place == 0) effect.hearts * 3 else effect.hearts
            ContestEffect.BETTER_IF_LAST -> if (place == order.lastIndex) effect.hearts * 3 else effect.hearts
            ContestEffect.BETTER_WHEN_LATER -> if (place == 0) 1 else place * 2
            ContestEffect.BETTER_WHEN_AUDIENCE_EXCITED -> EXCITED[crowd.coerceIn(0, EXCITED.lastIndex)]
            else -> effect.hearts
        }
        hearts += if (effect == ContestEffect.BETTER_WITH_GOOD_CONDITION) stand.stars * 3 else stand.stars
        if (combo) hearts += effect.hearts
        if (repeated) hearts -= stand.repeats + 2
        if (feeling > 0 && !repeated) hearts += if (burst) BURST else 1
        return ContestForecast(hearts, if (place == 0) 0 else effect.jam, feeling > 0, combo, move.starts != null && !combo && !repeated, repeated, burst)
    }

    companion object {
        const val STARS = 3
        const val CROWD = 5
        const val BURST = 6
        private const val NERVES = 60
        private const val FIRST = 1
        private const val LAST = -1
        private val TIMING = listOf(1, 1, 1, 2, 2, 2, 4, 4, 6, 8)
        private val EXCITED = listOf(1, 2, 3, 5, 6)
    }
}

object ContestRivals {
    fun of(id: Int): ContestRivalInfo = Dex.contestRivals.getOrElse(id) { Dex.contestRivals.first() }

    fun at(rank: Int, kind: ContestKind): List<Int> = Dex.contestRivals.filter { it.rank == rank && kind.ordinal in it.kinds }.map { it.id }

    fun opening(rival: ContestRivalInfo, kind: ContestKind): Int = (rival.opening[kind.ordinal] + OPENING_STEP / 2) / OPENING_STEP

    internal fun pick(stage: ContestStage, who: Int, rival: ContestRivalInfo, place: Int, turnsLeft: Int, festival: Boolean, random: Random): ContestMove {
        val moves = rival.moves.map { ContestMoves.of(it) }
        if (random.nextDouble() < if (festival) FESTIVAL_WANDER else WANDERS[rival.rank]) return moves[random.nextInt(moves.size)]
        return moves.maxBy { move ->
            val seen = stage.forecast(who, move)
            val follows = moves.any { it != move && it.comboAfter(move) }
            var score = (seen.hearts - move.effect.hearts + move.effect.worth.coerceAtLeast(move.effect.hearts.takeIf { turnsLeft == 0 } ?: 0)).toDouble()
            score += seen.jam * place * JAM_WORTH
            if (seen.starts && follows && turnsLeft > 0) score += STARTER_WORTH
            if (move.effect == ContestEffect.IMPROVE_CONDITION_PREVENT_NERVOUSNESS) score += (turnsLeft - 2) * 0.8
            score + random.nextDouble()
        }
    }

    private const val OPENING_STEP = 120
    private const val JAM_WORTH = 0.4
    private const val STARTER_WORTH = 2.0
    private const val FESTIVAL_WANDER = 0.2
    private val WANDERS = listOf(1.0, 0.85, 0.7, 0.6)
}
