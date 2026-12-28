package app.pokeplan.ui.screens

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GoalSoundTest {
    @Test
    fun onlyAReachedGoalHasTheGoalSound() {
        assertTrue(reachesGoal("Goal: read twelve books"))
        assertTrue(reachesGoal("Mint: a target reached"))
        listOf("Task: water the plants", "Mint: Ledger Research", "Focus: 25 minutes", "Heal: Field Research").forEach { assertFalse(reachesGoal(it), it) }
    }
}
