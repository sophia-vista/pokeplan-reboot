package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.MoveInfo

enum class ContestEffect(val hearts: Int, val jam: Int, val help: String, val worth: Int = hearts) {
    HIGHLY_APPEALING(4, 0, "A strong appeal"),
    USER_MORE_EASILY_STARTLED(6, 0, "Jams hurt it double", 5),
    GREAT_APPEAL_BUT_NO_MORE_MOVES(8, 0, "Its last appeal", 1),
    REPETITION_NOT_BORING(3, 0, "Can be repeated"),
    AVOID_STARTLE_ONCE(2, 0, "Shrugs off one jam"),
    AVOID_STARTLE(1, 0, "Cannot be jammed"),
    AVOID_STARTLE_SLIGHTLY(3, 0, "Jams take 2 fewer"),
    USER_LESS_EASILY_STARTLED(3, 0, "Jams take only 1"),
    STARTLE_FRONT_MON(3, 2, "Jams the one before"),
    SLIGHTLY_STARTLE_PREV_MONS(3, 1, "Jams all before it"),
    STARTLE_PREV_MON(2, 3, "Jams the one before"),
    STARTLE_PREV_MONS(2, 2, "Jams all before it"),
    BADLY_STARTLE_FRONT_MON(1, 4, "Jams the one before"),
    BADLY_STARTLE_PREV_MONS(1, 3, "Jams all before it"),
    STARTLE_PREV_MON_2(3, 2, "Jams the one before"),
    STARTLE_PREV_MONS_2(3, 1, "Jams all before it"),
    SHIFT_JUDGE_ATTENTION(3, 0, "Breaks others' combos"),
    STARTLE_MON_WITH_JUDGES_ATTENTION(2, 1, "Jams combo starters most"),
    JAMS_OTHERS_BUT_MISS_ONE_TURN(4, 4, "Jams all before it, then rests", 1),
    STARTLE_MONS_SAME_TYPE_APPEAL(2, 1, "Jams its own kind most"),
    STARTLE_MONS_COOL_APPEAL(2, 1, "Jams Cool moves most"),
    STARTLE_MONS_BEAUTY_APPEAL(2, 1, "Jams Beauty moves most"),
    STARTLE_MONS_CUTE_APPEAL(2, 1, "Jams Cute moves most"),
    STARTLE_MONS_SMART_APPEAL(2, 1, "Jams Smart moves most"),
    STARTLE_MONS_TOUGH_APPEAL(2, 1, "Jams Tough moves most"),
    MAKE_FOLLOWING_MON_NERVOUS(2, 0, "May stop the next one"),
    MAKE_FOLLOWING_MONS_NERVOUS(2, 0, "May stop those after it"),
    WORSEN_CONDITION_OF_PREV_MONS(3, 0, "Takes stars from others"),
    BADLY_STARTLES_MONS_IN_GOOD_CONDITION(3, 1, "Jams those with stars most"),
    BETTER_IF_FIRST(2, 0, "6 when first", 3),
    BETTER_IF_LAST(2, 0, "6 when last", 3),
    APPEAL_AS_GOOD_AS_PREV_ONES(1, 0, "Adds half of all before it", 4),
    APPEAL_AS_GOOD_AS_PREV_ONE(1, 0, "Copies the one before", 4),
    BETTER_WHEN_LATER(1, 0, "More the later it goes", 3),
    QUALITY_DEPENDS_ON_TIMING(1, 0, "1 to 8, by luck", 3),
    BETTER_IF_SAME_TYPE(2, 0, "6 after its own kind", 4),
    BETTER_IF_DIFF_TYPE(2, 0, "6 after another kind", 3),
    AFFECTED_BY_PREV_APPEAL(3, 0, "Doubles if it beats the one before"),
    IMPROVE_CONDITION_PREVENT_NERVOUSNESS(1, 0, "Adds a star", 3),
    BETTER_WITH_GOOD_CONDITION(1, 0, "3 more for each star"),
    NEXT_APPEAL_EARLIER(3, 0, "Goes first next turn"),
    NEXT_APPEAL_LATER(3, 0, "Goes last next turn"),
    MAKE_SCRAMBLING_TURN_ORDER_EASIER(3, 0, "Mixes up the next turn"),
    SCRAMBLE_NEXT_TURN_ORDER(3, 0, "Mixes up the next turn"),
    EXCITE_AUDIENCE_IN_ANY_CONTEST(1, 0, "Stirs any crowd", 2),
    BADLY_STARTLE_MONS_WITH_GOOD_APPEALS(2, 1, "Halves the hearts before it"),
    BETTER_WHEN_AUDIENCE_EXCITED(1, 0, "More with a full crowd meter", 3),
    DONT_EXCITE_AUDIENCE(3, 0, "Holds the crowd's eye"),
}

data class ContestMove(val move: MoveInfo, val kind: ContestKind, val effect: ContestEffect, val starts: String?, val follows: Set<String>) {
    fun comboAfter(last: ContestMove?): Boolean = last?.starts != null && last.starts in follows
}

object ContestMoves {
    private val all: Map<String, ContestMove> by lazy {
        Dex.moves.associate { move ->
            val row = Dex.contestMove(move.id) ?: error("No contest row for ${move.identifier}")
            move.identifier to ContestMove(move, ContestKind.valueOf(row.kind), ContestEffect.valueOf(row.effect), row.starts, row.follows.toSet())
        }
    }
    val struggle: ContestMove by lazy { all.getValue("struggle") }

    fun of(move: MoveInfo): ContestMove = of(move.identifier)

    fun of(identifier: String): ContestMove = all[identifier] ?: struggle
}
