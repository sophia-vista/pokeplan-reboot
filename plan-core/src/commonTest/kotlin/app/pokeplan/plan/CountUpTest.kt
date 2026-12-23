package app.pokeplan.plan

import app.pokeplan.core.dex.Region
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CountUpTest {
    private val start = FocusRules.start("f", FocusRules.MAX_MINUTES, 0, false, Region.PLAN, null, countUp = true)

    @Test
    fun stoppingAfterFiveMinutesCompletesTheWholeMinutesDone() {
        val done = start.apply(FocusEvent.Stopped, 12 * 60_000L + 40_000L)
        assertTrue(done.phase is Phase.Completed)
        assertEquals(12 * 60_000L, done.durationMillis)
        assertNull(start.halfwayAtMillis)
    }

    @Test
    fun stoppingEarlierOrStoppingATimerEndsIt() {
        assertTrue(start.apply(FocusEvent.Stopped, 4 * 60_000L).phase is Phase.Failed)
        val timer = FocusRules.start("t", 25, 0, false, Region.PLAN, null)
        assertTrue(timer.apply(FocusEvent.Stopped, 12 * 60_000L).phase is Phase.Failed)
    }

    @Test
    fun itEndsByItselfAtTheLongestLength() {
        assertTrue(start.tick(FocusRules.MAX_MINUTES * 60_000L).phase is Phase.Completed)
    }
}
