package app.pokeplan.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class StatusIconTimingTest {
    @Test
    fun theAlertAndQuestionKeepTheGamesFrameLengths() {
        assertEquals(listOf(16L, 16, 16, 33, 33, 66, 66, 66, 66), List(9) { StatusKind.ALERT.millisAt(it) })
        assertEquals(List(10) { 66L }, List(10) { StatusKind.QUESTION.millisAt(it) })
        assertEquals(66L, StatusKind.ALERT.millisAt(40), "past the last frame it keeps the last length")
    }

    @Test
    fun theRescueTeamStatusStripsStepEveryFourthEngineFrame() {
        for (kind in listOf(StatusKind.DUCKS, StatusKind.FLAME, StatusKind.SHIELD, StatusKind.FIST, StatusKind.ICE)) assertEquals(67L, kind.millisAt(0), kind.name)
    }

    @Test
    fun anIconWithoutGameTimingKeepsItsSteadyBeat() {
        assertEquals(300L, StatusKind.SWEAT.millisAt(0))
        assertEquals(220L, StatusKind.SLEEP.millisAt(5))
    }
}
