package app.pokeplan.core.reward

import app.pokeplan.core.dex.Region
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FocusPayTest {
    private fun candy(rewards: List<Reward>) = rewards.filterIsInstance<Reward.Candies>().filter { it.type == CandyType.RARE }.sumOf { it.amount }

    private fun session(minutes: Int): Int {
        val out = RewardEngine.effort(PlayerState(caught = (1..1025).toSet()), EffortEvent(minutes, false, Region.PLAN, epochDay = 1, newPokemonId = "s", nowMillis = 1_000), Random(1))
        return candy(out.rewards)
    }

    private fun tinyTask(seed: Int): Int {
        val out = RewardEngine.achievement(PlayerState(caught = (1..1025).toSet()), AchievementEvent(1, Region.PLAN, newPokemonId = "t", nowMillis = 1_000), Random(seed))
        return candy(out.rewards)
    }

    @Test
    fun fiftyMinutesOfFocusBeatThreeTinyTasks() {
        val threeTasks = (1..300).map { tinyTask(it) }.average() * 3
        assertTrue(session(50) > threeTasks, "${session(50)} against $threeTasks")
    }

    @Test
    fun focusPaysThreeCandiesForEveryFiveMinutesAndACutShortSessionTheSameRate() {
        assertEquals(listOf(3, 15, 30, 36, 108), listOf(5, 25, 50, 60, 180).map(::session))
        assertEquals(15, candy(RewardEngine.cutShort(PlayerState(), 25).rewards))
    }
}
