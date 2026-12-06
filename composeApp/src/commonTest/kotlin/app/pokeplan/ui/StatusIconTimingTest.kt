package app.pokeplan.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class StatusIconTimingTest {
    @Test
    fun theAlertAndQuestionKeepTheGamesFrameLengths() {
        // Explorers of Sky effects 1-0 and 1-1, in 1/60 s: the "!" pops in fast and settles, the "?" is even.
        assertEquals(listOf(16L, 16, 16, 33, 33, 66, 66, 66, 66), List(9) { StatusKind.ALERT.millisAt(it) })
        assertEquals(List(10) { 66L }, List(10) { StatusKind.QUESTION.millisAt(it) })
        assertEquals(66L, StatusKind.ALERT.millisAt(40), "past the last frame it keeps the last length")
    }

    @Test
    fun anIconWithoutGameTimingKeepsItsSteadyBeat() {
        assertEquals(300L, StatusKind.SWEAT.millisAt(0))
        assertEquals(220L, StatusKind.SLEEP.millisAt(5))
    }
}
