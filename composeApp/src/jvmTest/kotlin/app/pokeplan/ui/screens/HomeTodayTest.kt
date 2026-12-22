package app.pokeplan.ui.screens

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HomeTodayTest {
    @Test fun emptyFactsShowNoRows() = assertTrue(HomeToday.rows(TodayFacts()).isEmpty())

    @Test fun tasksShowDoneOverTotal() {
        val row = HomeToday.rows(TodayFacts(tasksDone = 2, tasksOpen = 3)).single()
        assertEquals(Module.PLAN, row.module)
        assertEquals("2/5", row.value)
        assertEquals(0.4f, row.fraction)
    }

    @Test fun rowsComeInModuleOrderAndSkipEmptyOnes() {
        val rows = HomeToday.rows(TodayFacts(
            tasksDone = 1, tasksOpen = 1, eventsToday = 0, billsDue = 1, routinesDone = 1, routinesTotal = 2,
            waterMl = 500, waterTargetMl = 2000, teamsOut = 2,
        ))
        assertEquals(listOf("Tasks", "Bills", "Routines", "Water", "Teams"), rows.map { it.label })
        assertEquals("500 ml of 2.0 L", rows.first { it.label == "Water" }.value)
    }

    @Test fun journalAndWaterGoalMarkDone() {
        val rows = HomeToday.rows(TodayFacts(journalWritten = true, waterMl = 2500, waterTargetMl = 2000))
        assertTrue(rows.all { it.done })
        assertEquals(1f, rows.first { it.label == "Water" }.fraction)
    }

    @Test fun waterWithATargetAndNothingLoggedIsNotZero() {
        val row = HomeToday.rows(TodayFacts(waterTargetMl = 2000)).single()
        assertEquals("Not logged today", row.value)
        assertEquals(null, row.fraction)
    }

    @Test fun aLoggedZeroIsAZero() {
        val row = HomeToday.rows(TodayFacts(waterMl = 0, waterTargetMl = 2000)).single()
        assertEquals(0f, row.fraction)
        assertTrue(row.value.startsWith("0 "))
    }

    @Test fun waterWithoutATargetIsAPlainLine() {
        val row = HomeToday.rows(TodayFacts(waterMl = 750)).single()
        assertEquals("750 ml", row.value)
        assertEquals(null, row.fraction)
        assertTrue(HomeToday.rows(TodayFacts(waterMl = 0)).isEmpty())
    }
}
