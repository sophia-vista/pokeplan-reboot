package app.pokeplan.plan

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TaskViewsTest {
    private val now = LocalDateTime(2026, 10, 19, 10, 0)
    private val today = now.date
    private fun day(offset: Int) = today.plus(DatePeriod(days = offset))

    private fun t(id: String, planned: LocalDate? = null, due: LocalDateTime? = null, time: LocalTime? = null, rank: Rank = Rank.C, state: TaskState = TaskState.OPEN, evening: Boolean = false, estimate: Int? = null) =
        Task(id = id, title = id, planned = planned, due = due, plannedTime = time, rank = rank, state = state, evening = evening, estimateMinutes = estimate, createdAtMillis = 0)

    private val tasks = listOf(
        t("inbox"),
        t("today", planned = today),
        t("dueToday", due = LocalDateTime(2026, 10, 19, 17, 0)),
        t("lateDue", due = LocalDateTime(2026, 10, 18, 9, 0)),
        t("oldPlan", planned = day(-2)),
        t("tomorrow", planned = day(1)),
        t("nextWeek", planned = day(6)),
        t("farAway", planned = day(30)),
        t("done", planned = today, state = TaskState.DONE),
        t("evening", planned = today, time = LocalTime(19, 0)),
    )

    @Test
    fun undatedHoldsOnlyUnscheduledOpenTasks() {
        assertEquals(listOf("inbox"), TaskViews.undated(tasks).map { it.id })
    }

    @Test
    fun theInboxHoldsOpenTasksWithNoListAndNoDate() {
        val filed = tasks.map { if (it.id == "today") it.copy(listId = "l1") else it }
        assertEquals(listOf("inbox"), TaskViews.inbox(filed).map { it.id })
        assertTrue(TaskViews.inbox(filed.map { if (it.id == "inbox") it.copy(listId = "l1") else it }).isEmpty())
        assertEquals(setOf("today"), TaskViews.inList(filed, "l1").map { it.id }.toSet())
    }

    @Test
    fun overdueIsPastDueOrPlannedEarlier() {
        assertEquals(setOf("lateDue", "oldPlan"), TaskViews.overdue(tasks, now).map { it.id }.toSet())
        val justNow = LocalDateTime(2026, 10, 19, 17, 1)
        assertTrue("dueToday" in TaskViews.overdue(tasks, justNow).map { it.id })
    }

    @Test
    fun todayHasPlannedDueAndOverdueTasksOverdueFirst() {
        val ids = TaskViews.today(tasks, now).map { it.id }
        assertEquals(setOf("today", "dueToday", "lateDue", "oldPlan", "evening"), ids.toSet())
        assertTrue(ids.indexOf("lateDue") < ids.indexOf("today") && ids.indexOf("oldPlan") < ids.indexOf("today"))
    }

    @Test
    fun theEveningIsSeparate() {
        val (main, evening) = TaskViews.todaySplit(tasks, now)
        assertEquals(listOf("evening"), evening.map { it.id })
        assertTrue("today" in main.map { it.id })
        val flagged = listOf(t("flag", planned = today, evening = true))
        assertEquals(listOf("flag"), TaskViews.todaySplit(flagged, now).second.map { it.id })
    }

    @Test
    fun upcomingLooksAWeekAheadExcludingToday() {
        assertEquals(listOf("tomorrow", "nextWeek"), TaskViews.upcoming(tasks, now, 7).map { it.id })
        assertEquals(listOf("tomorrow", "nextWeek", "farAway"), TaskViews.upcoming(tasks, now).map { it.id })
    }

    @Test
    fun harderRanksComeFirstWithinTheSameTime() {
        val two = listOf(t("easy", planned = today, rank = Rank.E), t("hard", planned = today, rank = Rank.A))
        assertEquals(listOf("hard", "easy"), TaskViews.today(two, now).map { it.id })
    }

    @Test
    fun aDeadlineWithoutATimeIsNotAnEveningTask() {
        fun due(h: Int, m: Int) = Task("t", "Pay", due = kotlinx.datetime.LocalDateTime(2026, 12, 22, h, m), createdAtMillis = 0)
        assertEquals(listOf(false, true, false), listOf(due(23, 59), due(18, 0), due(17, 59)).map(TaskViews::isEvening))
        assertEquals(true, TaskViews.isEvening(due(23, 59).copy(evening = true)))
    }

    @Test
    fun aRepeatingTaskShowsOnceWithItsNextOpenOccurrence() {
        val series = listOf(
            t("stretch-2", planned = day(1)).copy(seriesId = "stretch"),
            t("stretch-0", planned = today, state = TaskState.DONE).copy(seriesId = "stretch"),
            t("stretch-1", planned = today).copy(seriesId = "stretch"),
            t("bread", planned = today),
        )
        assertEquals(listOf("stretch-1", "bread"), TaskViews.outstanding(series, emptyList()).flatMap { it.tasks }.map { it.id })
        assertEquals(listOf("stretch-0", "stretch-1", "bread"), TaskViews.onePerSeries(series).map { it.id })
    }
}
