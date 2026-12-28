package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ContestStageTest {
    private val four = listOf(0, 1, 2, 3)
    private val plain = "mega-punch"

    private fun stage(
        kind: ContestKind = ContestKind.COOL, order: List<Int> = four, stands: Map<Int, ContestStand> = emptyMap(), crowd: Int = 0, last: Boolean = false, seed: Int = 1,
    ) = ContestStage(kind, order, four.map { stands[it] ?: ContestStand() }, crowd, last, Random(seed))

    private fun picks(vararg moves: String) = moves.map { ContestMoves.of(it) }

    private fun kindOf(move: String) = ContestMoves.of(move).kind

    private fun effectOf(move: String) = ContestMoves.of(move).effect

    @Test
    fun everyMoveHasItsContestRow() {
        assertEquals(Dex.moves.size, Dex.moves.map { ContestMoves.of(it) }.count { it.move.id > 0 })
        assertTrue(Dex.moves.all { ContestMoves.of(it).move == it })
        assertEquals(ContestKind.TOUGH to ContestEffect.HIGHLY_APPEALING, kindOf(plain) to effectOf(plain))
        assertEquals(ContestKind.BEAUTY to ContestEffect.IMPROVE_CONDITION_PREVENT_NERVOUSNESS, kindOf("swords-dance") to effectOf("swords-dance"))
        assertEquals(ContestKind.CUTE to ContestEffect.AVOID_STARTLE, kindOf("protect") to effectOf("protect"))
        assertEquals(ContestEffect.GREAT_APPEAL_BUT_NO_MORE_MOVES, effectOf("explosion"))
        assertTrue(ContestMoves.of("rest").comboAfter(ContestMoves.of("belly-drum")))
        assertFalse(ContestMoves.of("belly-drum").comboAfter(ContestMoves.of("rest")))
    }

    @Test
    fun theRivalsAreEmeraldsAndEveryRankHasEnoughOfThem() {
        assertEquals(96, Dex.contestRivals.size)
        ContestKind.entries.forEach { kind -> Contests.RANKS.indices.forEach { rank -> assertTrue(ContestRivals.at(rank, kind).size >= Contests.RIVALS + 1) } }
        assertTrue(Dex.contestRivals.all { rival -> rival.moves.size == 4 && rival.moves.all { Dex.move(it) != null } })
    }

    @Test
    fun aCrowdLikesItsOwnKindAndDislikesTheOppositeTwo() {
        assertEquals(listOf(1, 0, -1, -1, 0), ContestKind.entries.map { ContestKind.COOL.feels(it) })
        assertEquals(listOf(-1, 0, 1, 0, -1), ContestKind.entries.map { ContestKind.CUTE.feels(it) })
        ContestKind.entries.forEach { a -> ContestKind.entries.forEach { b -> assertEquals(a.feels(b), b.feels(a)) } }
    }

    @Test
    fun aMoveOfTheKindEarnsOneMoreAndTheFifthEarnsSixAndEmptiesTheMeter() {
        val tough = stage(ContestKind.TOUGH)
        assertEquals(listOf(5, 5, 5, 5), tough.turn(picks(plain, plain, plain, plain)).first.let { t -> four.map { t.hearts(it) } })
        assertEquals(4, tough.crowd)
        val full = stage(ContestKind.TOUGH, crowd = 4)
        val turn = full.turn(picks(plain, plain, plain, plain)).first
        assertTrue(turn.acts.first().burst)
        assertEquals(10, turn.hearts(0))
        assertEquals(3, full.crowd)
    }

    @Test
    fun aDislikedKindDrainsTheMeterButNeverBelowNothing() {
        val drained = stage(ContestKind.CUTE, crowd = 2)
        drained.turn(picks(plain, plain, plain, plain))
        assertEquals(0, drained.crowd)
    }

    @Test
    fun aComboDoublesTheMoveOnlyWhileTheJudgeWatches() {
        val (first, stands) = stage().turn(picks("belly-drum", plain, plain, plain))
        assertTrue(first.act(0)!!.watched && stands[0].watched)
        val combo = stage(stands = mapOf(0 to stands[0])).turn(picks("rest", plain, plain, plain))
        val alone = stage(stands = mapOf(0 to stands[0].copy(watched = false))).turn(picks("rest", plain, plain, plain))
        assertTrue(combo.first.act(0)!!.combo)
        assertFalse(alone.first.act(0)!!.combo)
        assertEquals(effectOf("rest").hearts, combo.first.hearts(0) - alone.first.hearts(0))
        assertFalse(combo.second[0].watched)
    }

    @Test
    fun repeatingCostsMoreEachTimeUnlessTheMoveAllowsIt() {
        fun after(move: String, repeats: Int) = stage(stands = mapOf(0 to ContestStand(last = move, repeats = repeats))).turn(picks(move, plain, plain, plain))
        assertEquals(4, stage().turn(picks(plain, plain, plain, plain)).first.hearts(0))
        assertEquals(2, after(plain, 0).first.hearts(0))
        assertEquals(1, after(plain, 1).first.hearts(0))
        val free = Dex.moves.first { effectOf(it.identifier) == ContestEffect.REPETITION_NOT_BORING && ContestKind.COOL.feels(kindOf(it.identifier)) == 0 }.identifier
        assertEquals(3, after(free, 0).first.hearts(0))
        assertFalse(after(free, 0).first.act(0)!!.repeated)
    }

    @Test
    fun jamsReachOnlyThoseWhoWentBeforeAndGuardsStopThem() {
        val all = Dex.moves.first { effectOf(it.identifier) == ContestEffect.BADLY_STARTLE_PREV_MONS && kindOf(it.identifier) != ContestKind.COOL }.identifier
        val turn = stage(order = listOf(1, 0, 2, 3)).turn(picks(all, plain, plain, plain)).first
        assertEquals(listOf(0, 3, 0, 0), turn.act(0)!!.jams)
        assertEquals(1, turn.hearts(1))
        assertEquals(4, turn.hearts(2))
        val guarded = stage(order = listOf(1, 2, 3, 0)).turn(picks(all, "protect", plain, plain)).first
        assertEquals(listOf(0, 0, 3, 3), guarded.act(0)!!.jams)
        val exposed = Dex.moves.first { effectOf(it.identifier) == ContestEffect.USER_MORE_EASILY_STARTLED }.identifier
        assertEquals(6, stage(order = listOf(1, 0, 2, 3)).turn(picks(all, exposed, plain, plain)).first.jammed(1))
    }

    @Test
    fun placeInLineDecidesTheMovesThatDependOnIt() {
        val first = Dex.moves.first { effectOf(it.identifier) == ContestEffect.BETTER_IF_FIRST && ContestKind.COOL.feels(kindOf(it.identifier)) == 0 }.identifier
        val last = Dex.moves.first { effectOf(it.identifier) == ContestEffect.BETTER_IF_LAST && ContestKind.COOL.feels(kindOf(it.identifier)) == 0 }.identifier
        assertEquals(6, stage().turn(picks(first, plain, plain, plain)).first.hearts(0))
        assertEquals(2, stage(order = listOf(1, 0, 2, 3)).turn(picks(first, plain, plain, plain)).first.hearts(0))
        assertEquals(6, stage(order = listOf(1, 2, 3, 0)).turn(picks(last, plain, plain, plain)).first.hearts(0))
        assertEquals(6, stage().forecast(0, ContestMoves.of(first)).hearts)
        assertEquals(2, stage().forecast(0, ContestMoves.of(last)).hearts)
    }

    @Test
    fun aStarCountsFromTheNextTurnAndGoesUpToThree() {
        val (turn, stands) = stage().turn(picks("swords-dance", plain, plain, plain))
        assertEquals(1, turn.hearts(0))
        assertEquals(1, stands[0].stars)
        assertEquals(5, stage(stands = mapOf(0 to stands[0])).turn(picks(plain, plain, plain, plain)).first.hearts(0))
        assertEquals(3, stage(stands = mapOf(0 to ContestStand(stars = 3))).turn(picks("swords-dance", plain, plain, plain)).second[0].stars)
    }

    @Test
    fun aGreatAppealEndsTheShowForItAndABigJamRestsOneTurn() {
        val ended = stage().turn(picks("explosion", plain, plain, plain)).second
        assertTrue(ended[0].finished && ended[0].idle)
        val (idle, still) = stage(stands = mapOf(0 to ended[0])).turn(picks(plain, plain, plain, plain))
        assertTrue(idle.act(0)!!.idle && still[0].idle)
        assertEquals(0, idle.hearts(0))
        val big = Dex.moves.first { effectOf(it.identifier) == ContestEffect.JAMS_OTHERS_BUT_MISS_ONE_TURN }.identifier
        val rested = stage().turn(picks(big, plain, plain, plain)).second
        assertTrue(rested[0].resting)
        assertFalse(stage(stands = mapOf(0 to rested[0])).turn(picks(plain, plain, plain, plain)).second[0].idle)
    }

    @Test
    fun theLeaderGoesFirstUnlessAMoveChangesTheLine() {
        val usual = stage()
        usual.turn(picks(plain, plain, plain, plain))
        assertEquals(listOf(2, 1, 3, 0), usual.nextOrder(listOf(1, 8, 9, 4)))
        val early = Dex.moves.first { effectOf(it.identifier) == ContestEffect.NEXT_APPEAL_EARLIER }.identifier
        val moved = stage()
        moved.turn(picks(early, plain, plain, plain))
        assertEquals(listOf(0, 2, 1, 3), moved.nextOrder(listOf(1, 8, 9, 4)))
    }

    @Test
    fun aCrowdHeldStillIgnoresEveryoneElse() {
        val hold = Dex.moves.first { effectOf(it.identifier) == ContestEffect.DONT_EXCITE_AUDIENCE }.identifier
        val held = stage(ContestKind.TOUGH, crowd = 4)
        val turn = held.turn(picks(hold, plain, plain, plain)).first
        assertEquals(4, turn.hearts(1))
        assertEquals(0, turn.act(1)!!.crowd)
    }

    @Test
    fun aNervousPokemonDoesNothing() {
        val scare = Dex.moves.first { effectOf(it.identifier) == ContestEffect.MAKE_FOLLOWING_MONS_NERVOUS }.identifier
        val turns = (0 until 200).map { stage(seed = it).turn(picks(scare, plain, plain, plain)).first }
        val share = turns.sumOf { t -> t.acts.count { it.nervous } } / 600.0
        assertTrue(share in 0.12..0.28, "nervous $share")
        assertTrue(turns.flatMap { it.acts }.filter { it.nervous }.all { it.hearts == 0 })
        assertEquals(0, (0 until 50).sumOf { seed -> stage(stands = (1..3).associateWith { ContestStand(stars = 3) }, seed = seed).turn(picks(scare, plain, plain, plain)).first.acts.count { it.nervous } })
    }
}
