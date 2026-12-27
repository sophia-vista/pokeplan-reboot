package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StadiumTest {
    private val six = Stadium.unlocked(StadiumState()).take(Stadium.SUPPORTERS)

    private fun begun(seed: Long, trainee: StadiumTrainee = StadiumTrainee.GROOKEY) =
        Stadium.start(StadiumState(), seed, trainee, six, emptyList())

    private fun fought(state: StadiumState, dynamaxAt: Int? = null): StadiumState {
        var out = state
        var round = 0
        while (true) {
            if (round == dynamaxAt) out = Stadium.dynamax(out)
            val next = Stadium.step(out)
            if (next == out) return Stadium.finish(out)
            out = next
            round++
        }
    }

    private fun season(seed: Long, train: Boolean): StadiumCareer {
        var state = begun(seed, StadiumTrainee.entries[(seed % 4).toInt()])
        repeat(200) {
            val career = state.career!!
            if (career.over) return career
            state = when {
                career.event != null -> Stadium.choose(state, false)
                career.battle != null -> fought(state, 2)
                Stadium.goalDue(career) -> Stadium.enter(state, false, StadiumTactic.STEADY)
                !train || career.stamina < Stadium.SAFE_STAMINA -> Stadium.rest(state)
                career.mood < Stadium.MOOD_START -> Stadium.outing(state)
                else -> {
                    val lowest = StadiumSkill.entries.minOf { career.stat(it) }
                    Stadium.train(state, StadiumSkill.entries.maxBy { Stadium.gain(career, it) * if (career.stat(it) < lowest + 20) 14 else 10 })
                }
            }
        }
        error("The season never ended")
    }

    @Test
    fun aTrainedSeasonCanBeWonAndAnIdleOneIsLost() {
        val trained = (1L..60L).map { season(it, train = true) }
        val idle = (1L..60L).map { season(it, train = false) }
        assertTrue(trained.any { it.champion }, "badges reached: ${trained.map { it.badges }}")
        assertTrue(idle.none { it.champion })
        assertTrue(idle.all { it.over && it.turn < Stadium.TURNS })
        assertTrue(trained.filter { it.champion }.all { it.turn == Stadium.TURNS && it.badges == Stadium.GYMS })
    }

    @Test
    fun setUpNeedsSixUnlockedSupporters() {
        assertNull(Stadium.start(StadiumState(), 1, StadiumTrainee.SOBBLE, six.take(5), emptyList()).career)
        assertNull(Stadium.start(StadiumState(), 1, StadiumTrainee.SOBBLE, six.take(5) + StadiumSupporter.DREEPY, emptyList()).career)
        assertNotNull(begun(1).career)
        assertEquals(10, Stadium.unlocked(StadiumState(bestBadges = 8)).size)
    }

    @Test
    fun aGymWaitsAfterEveryFourTurns() {
        var state = begun(7)
        while (!Stadium.goalDue(state.career!!)) state = if (state.career!!.event != null) Stadium.choose(state, true) else Stadium.rest(state)
        assertEquals(Stadium.TURNS_A_GOAL, state.career!!.turn)
        assertEquals(StadiumGym.GRASS, Stadium.gym(state.career!!))
        if (state.career!!.event != null) state = Stadium.choose(state, true)
        assertEquals(state, Stadium.rest(state))
        assertEquals(state, Stadium.enter(state, true, StadiumTactic.STEADY))
    }

    @Test
    fun aDynamaxCallLeavesEarlierRoundsAsTheyWere() {
        val career = begun(3).career!!.copy(turn = Stadium.TURNS_A_GOAL, battle = StadiumBattle())
        val held = Stadium.fight(career)!!
        val called = Stadium.fight(career.copy(battle = StadiumBattle(dynamaxAt = 2)))!!
        assertEquals(held.rounds.take(2), called.rounds.take(2))
        assertTrue(called.rounds[2].dynamaxed)
        assertTrue(called.rounds[2].hpMax > held.rounds[2].hpMax)
    }

    @Test
    fun aGraduateMentorsTheNextSeason() {
        val over = begun(5).let { it.copy(career = it.career!!.copy(over = true, badges = 3, knacks = listOf(StadiumKnack.ICE_FANG), stats = mapOf(StadiumSkill.SPEED to 200))) }
        val club = Stadium.graduate(over)
        val graduate = club.graduates.single()
        assertNull(club.career)
        assertEquals(StadiumSkill.SPEED, graduate.best)
        assertEquals(StadiumTrainee.GROOKEY.stages[1], graduate.species)
        val next = Stadium.start(club, 9, StadiumTrainee.TOXEL, six, listOf(graduate.id)).career!!
        assertEquals(Stadium.START + graduate.grade.mentor, next.stat(StadiumSkill.SPEED))
        assertEquals(listOf(StadiumKnack.ICE_FANG), next.knacks)
    }
}
