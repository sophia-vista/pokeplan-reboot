package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormInfo
import app.pokeplan.core.dex.FormKind
import app.pokeplan.core.pokemon.Items
import kotlin.random.Random
import kotlinx.serialization.Serializable

enum class DuelIntent { STRIKE, BIG, BRACE }

enum class DuelAction { ATTACK, GUARD, SWITCH, MEGA }

enum class ChallengerHabit(val strike: Int, val big: Int, val bluff: Int, val line: String) {
    EAGER(65, 20, 0, "Likes to strike first."),
    PATIENT(30, 35, 0, "Braces, then hits hard."),
    TRICKY(45, 35, 25, "Not every tell is true."),
    HEAVY(30, 55, 0, "Watch for the big hit."),
}

enum class MaisonChallenger(val label: String, val person: String, val team: List<Int>, val habit: ChallengerHabit, val prize: String, val recruit: Int? = null) {
    YOUNGSTER("The youngster", "youngster", listOf(398, 405, 78), ChallengerHabit.EAGER, Items.NATURE_MINT),
    HIKER("The hiker", "hiker", listOf(76, 208, 464), ChallengerHabit.PATIENT, Items.BOTTLE_CAP, 95),
    LASS("The lass", "lass", listOf(428, 282, 468), ChallengerHabit.TRICKY, Items.ABILITY_CAPSULE, 175),
    EXPERT("The veteran", "expert_m", listOf(350, 131, 478), ChallengerHabit.PATIENT, Items.NATURE_MINT),
    BLACK_BELT("The black belt", "black_belt", listOf(68, 534, 448), ChallengerHabit.HEAVY, Items.BOTTLE_CAP),
    GENTLEMAN("The gentleman", "gentleman", listOf(635, 376, 445), ChallengerHabit.TRICKY, "mega-stone", 443),
}

@Serializable
data class MaisonDuel(
    val challenger: MaisonChallenger,
    val seed: Long,
    val team: List<MaisonMon>,
    val practice: Boolean = false,
    val prize: String = challenger.prize,
    val turn: Int = 0,
    val hp: List<Int> = team.map { MaisonChallenge.FULL },
    val foeHp: List<Int> = challenger.team.map { MaisonChallenge.FULL },
    val active: Int = 0,
    val foe: Int = 0,
    val mega: Int? = null,
    val intent: DuelIntent = DuelIntent.STRIKE,
    val shown: DuelIntent = DuelIntent.STRIKE,
    val told: List<String> = emptyList(),
) {
    val won: Boolean get() = foeHp.all { it <= 0 }
    val lost: Boolean get() = hp.all { it <= 0 }
    val over: Boolean get() = won || lost
}

object MaisonChallenge {
    const val PASSES = 3
    const val PASS_MILLIS = 8 * 3_600_000L
    const val FULL = 1_000
    private const val LEAST_BLOW = 140
    private const val MOST_BLOW = 420
    private const val FOE_BULK = 1.15
    private const val TRAINING_STEP = 0.03
    private const val RECOVERY_STEP = 0.03
    private const val BOOST = 1.3
    private const val BIG_HIT = 2.0
    private const val GUARDED_BIG = 0.3
    private const val GUARDED_STRIKE = 0.45
    private const val COUNTER = 1.4
    private const val BRACED = 0.35

    fun next(state: MaisonState): MaisonChallenger = MaisonChallenger.entries[state.duelWins % MaisonChallenger.entries.size]

    fun species(challenger: MaisonChallenger): List<FormInfo> = challenger.team.map { Dex.defaultForm(it) }

    fun prize(challenger: MaisonChallenger, wins: Int): String {
        if (challenger.prize != "mega-stone") return challenger.prize
        val megas = challenger.team.flatMap { Dex.formsOf(it) }.filter { it.kind == FormKind.MEGA }
        return if (megas.isEmpty()) Items.BOTTLE_CAP else Items.megaStone(megas[wins / MaisonChallenger.entries.size % megas.size].identifier)
    }

    fun recruit(state: MaisonState, challenger: MaisonChallenger): Int? =
        challenger.recruit.takeIf { state.duelWins / MaisonChallenger.entries.size == 0 }

    fun start(state: MaisonState, practice: Boolean, prize: String = prize(next(state), state.duelWins)): MaisonState {
        if (state.duel != null || (!practice && state.passes <= 0)) return state
        val team = MaisonTeams.filled(state, MaisonLine.SINGLES)
        val duel = MaisonDuel(next(state), state.seed * 514_229 + state.duels * 7_561L, team, practice, prize)
        return state.copy(duels = state.duels + 1, duel = intend(duel))
    }

    fun leave(state: MaisonState): MaisonState = state.copy(duel = null)

    fun form(duel: MaisonDuel, at: Int): FormInfo {
        val mon = duel.team[at]
        return if (duel.mega == at) Maison.mega(mon) ?: mon.info else mon.info
    }

    fun foeForm(duel: MaisonDuel): FormInfo = Dex.defaultForm(duel.challenger.team[duel.foe])

    fun strength(duel: MaisonDuel): Double = MaisonBattle.strength(form(duel, duel.active), foeForm(duel))

    private fun mine(state: MaisonState, duel: MaisonDuel, at: Int): MaisonBattle.Side {
        val boost = if (duel.mega == at && Maison.mega(duel.team[at]) == null) BOOST else 1.0
        val power = 1 + TRAINING_STEP * state.level(MaisonUpgrade.TRAINING)
        val bulk = 1 + RECOVERY_STEP * state.level(MaisonUpgrade.RECOVERY)
        return MaisonBattle.Side(form(duel, at), power * boost, bulk * boost)
    }

    private fun theirs(duel: MaisonDuel): MaisonBattle.Side = MaisonBattle.Side(foeForm(duel), 1.0, FOE_BULK)

    private fun share(from: MaisonBattle.Side, to: MaisonBattle.Side): Int =
        (MaisonBattle.blow(from, to) * FULL).toInt().coerceIn(LEAST_BLOW, MOST_BLOW)

    private fun intend(duel: MaisonDuel): MaisonDuel {
        val random = Random(duel.seed + duel.turn * 104_729L)
        val habit = duel.challenger.habit
        val roll = random.nextInt(100)
        val intent = when {
            roll < habit.strike -> DuelIntent.STRIKE
            roll < habit.strike + habit.big -> DuelIntent.BIG
            else -> DuelIntent.BRACE
        }
        val shown = if (random.nextInt(100) < habit.bluff) DuelIntent.entries[(intent.ordinal + 1 + random.nextInt(2)) % DuelIntent.entries.size] else intent
        return duel.copy(intent = intent, shown = shown)
    }

    fun tell(intent: DuelIntent): String = when (intent) {
        DuelIntent.STRIKE -> "is ready to strike."
        DuelIntent.BIG -> "digs in. A big hit is coming."
        DuelIntent.BRACE -> "raises its guard."
    }

    fun can(duel: MaisonDuel, action: DuelAction, at: Int = duel.active): Boolean = !duel.over && when (action) {
        DuelAction.ATTACK, DuelAction.GUARD -> true
        DuelAction.SWITCH -> at != duel.active && duel.hp.getOrElse(at) { 0 } > 0
        DuelAction.MEGA -> duel.mega == null
    }

    fun act(state: MaisonState, action: DuelAction, to: Int = 0): MaisonState {
        val duel = state.duel ?: return state
        if (!can(duel, action, if (action == DuelAction.SWITCH) to else duel.active)) return state
        if (action == DuelAction.MEGA) return state.copy(duel = duel.copy(mega = duel.active))
        val after = turn(state, duel, action, to)
        if (!after.won) return state.copy(duel = after)
        if (after.practice || state.passes <= 0) return state.copy(duel = after.copy(practice = true))
        return state.copy(duel = after, passes = state.passes - 1, duelWins = state.duelWins + 1)
    }

    private fun turn(state: MaisonState, duel: MaisonDuel, action: DuelAction, to: Int): MaisonDuel {
        val at = if (action == DuelAction.SWITCH) to else duel.active
        val me = mine(state, duel, at)
        val them = theirs(duel)
        val name = Dex.species(me.form.speciesId).name
        val foe = Dex.species(them.form.speciesId).name
        var dealt = 0
        var taken = 0
        val incoming = share(them, me)
        val outgoing = share(me, them)
        when (action) {
            DuelAction.ATTACK -> {
                dealt = if (duel.intent == DuelIntent.BRACE) (outgoing * BRACED).toInt() else outgoing
                taken = when (duel.intent) {
                    DuelIntent.STRIKE -> incoming
                    DuelIntent.BIG -> (incoming * BIG_HIT).toInt()
                    DuelIntent.BRACE -> 0
                }
            }
            DuelAction.GUARD -> {
                taken = when (duel.intent) {
                    DuelIntent.STRIKE -> (incoming * GUARDED_STRIKE).toInt()
                    DuelIntent.BIG -> (incoming * GUARDED_BIG).toInt()
                    DuelIntent.BRACE -> 0
                }
                if (duel.intent == DuelIntent.BIG) dealt = (outgoing * COUNTER).toInt()
            }
            else -> taken = when (duel.intent) {
                DuelIntent.STRIKE -> incoming
                DuelIntent.BIG -> (incoming * BIG_HIT).toInt()
                DuelIntent.BRACE -> 0
            }
        }
        val first = MaisonBattle.faster(me, them)
        val theirLeft = duel.foeHp[duel.foe]
        val myLeft = duel.hp[at]
        if (action == DuelAction.ATTACK && first && dealt >= theirLeft) taken = 0
        if (action == DuelAction.ATTACK && !first && taken >= myLeft) dealt = 0
        val hp = duel.hp.mapIndexed { i, v -> if (i == at) (v - taken).coerceAtLeast(0) else v }
        val foeHp = duel.foeHp.mapIndexed { i, v -> if (i == duel.foe) (v - dealt).coerceAtLeast(0) else v }
        val told = buildList {
            if (action == DuelAction.SWITCH) add("$name stepped in.")
            if (action == DuelAction.GUARD) add("$name guarded.")
            if (dealt > 0) add(if (action == DuelAction.GUARD) "$name hit back!" else "$name hit $foe.")
            if (taken > 0) add("$foe hit $name.")
            if (hp[at] == 0) add("$name is out.")
            if (foeHp[duel.foe] == 0) add("$foe is out.")
        }
        val active = if (hp[at] > 0) at else hp.indexOfFirst { it > 0 }.coerceAtLeast(0)
        val foeAt = if (foeHp[duel.foe] > 0) duel.foe else foeHp.indexOfFirst { it > 0 }.coerceAtLeast(0)
        return intend(duel.copy(turn = duel.turn + 1, hp = hp, foeHp = foeHp, active = active, foe = foeAt, told = told))
    }
}
