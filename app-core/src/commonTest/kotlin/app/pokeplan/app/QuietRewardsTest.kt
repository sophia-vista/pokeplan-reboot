package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.core.reward.Reward
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Quiet rewards (DESIGN_SYSTEM 12F.4): a toast may mark routine rewards seen, never a hatch nobody has watched. */
class QuietRewardsTest {
    @Test
    fun aHatchThatHasNotPlayedIsNeverMarkedSeen() {
        val s = GameStore(MemoryStorage(), FakeClock(), TimeZone.UTC, Random(5)).also { it.start("Sophia", 25); it.markRewardsSeen() }
        s.completeTutorial(Tutorials.PLAN_FOCUS)
        val task = s.addTask("Reply to mail", planned = s.today)
        s.completeTask(task.id)
        fun hatches() = s.data.rewardLog.filter { e -> e.rewards.any { it is Reward.Hatched } && !e.seen && !e.scenePlayed }
        val waiting = hatches()
        assertTrue(waiting.isNotEmpty(), "the test needs an unplayed hatch")
        s.markSeen(s.quietRewards())
        assertTrue(hatches() == waiting)
        assertFalse(s.quietRewards().isNotEmpty())
    }
}
