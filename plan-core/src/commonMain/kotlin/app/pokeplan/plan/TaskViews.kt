package app.pokeplan.plan

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

object TaskViews {
    val EVENING_START = LocalTime(18, 0)

    private val NO_TIME = LocalTime(23, 59)

    private fun open(tasks: List<Task>) = tasks.filter { it.isOpen }

    fun undated(tasks: List<Task>): List<Task> = open(tasks).filter { it.planned == null && it.due == null }

    fun inbox(tasks: List<Task>): List<Task> = open(tasks).filter { it.listId == null && it.planned == null && it.due == null }

    fun inList(tasks: List<Task>, listId: String): List<Task> = open(tasks).filter { it.listId == listId }

    /** [tasks] (already in their usual order) with the hand-ordered ones first by `manualOrder`; the rest keep their place (PLAN.md 4.8). */
    fun manualSorted(tasks: List<Task>): List<Task> = tasks.sortedBy { it.manualOrder ?: Int.MAX_VALUE }

    data class OutstandingGroup(val listId: String?, val tasks: List<Task>)

    fun outstanding(tasks: List<Task>, listOrder: List<String>, filter: TaskFilter = TaskFilter()): List<OutstandingGroup> {
        val found = onePerSeries(filter.copy(status = TaskFilter.Status.OPEN).apply(tasks))
        val known = listOrder.toSet()
        val byList = found.groupBy { t -> t.listId?.takeIf { it in known } }
        return (listOf<String?>(null) + listOrder).mapNotNull { id -> byList[id]?.let { OutstandingGroup(id, manualSorted(it)) } }
    }


    fun onePerSeries(tasks: List<Task>): List<Task> {
        val next = open(tasks).filter { it.seriesId != null }.groupBy { it.seriesId }.values.mapTo(HashSet()) { series ->
            series.minWith(compareBy<Task>({ it.planned ?: it.due?.date }, { it.plannedTime ?: it.due?.time }, { it.id })).id
        }
        return tasks.filter { !it.isOpen || it.seriesId == null || it.id in next }
    }

    /** Past due, or planned for an earlier day and not finished. */
    fun overdue(tasks: List<Task>, now: LocalDateTime): List<Task> = open(tasks).filter { isOverdue(it, now) }

    private fun isOverdue(t: Task, now: LocalDateTime): Boolean {
        val due = t.due
        return if (due != null) due < now else t.planned != null && t.planned < now.date
    }

    fun today(tasks: List<Task>, now: LocalDateTime): List<Task> {
        val day = now.date
        val overdue = overdue(tasks, now).toSet()
        return open(tasks).filter { it in overdue || it.planned == day || it.due?.date == day || (it.nudge != null && it.nudge <= now) }.sortedWith(order(now))
    }

    private fun timeOf(t: Task): LocalTime? = t.plannedTime ?: t.due?.time

    fun isEvening(t: Task): Boolean = t.evening || (timeOf(t)?.let { it >= EVENING_START && !(t.plannedTime == null && it == NO_TIME) } ?: false)

    fun todaySplit(tasks: List<Task>, now: LocalDateTime): Pair<List<Task>, List<Task>> =
        today(tasks, now).partition { !isEvening(it) }

    fun upcoming(tasks: List<Task>, now: LocalDateTime, days: Int? = null): List<Task> {
        val start = now.date
        val end = days?.let { start.plus(DatePeriod(days = it)) } ?: LocalDate(9999, 12, 31)
        val todays = today(tasks, now).toSet()
        return open(tasks).filter { t ->
            val day = t.planned ?: t.due?.date
            t !in todays && day != null && day > start && day <= end
        }.sortedWith(order(now))
    }

    /** Overdue first, then by time of day (untimed last), then harder ranks first. */
    private fun order(now: LocalDateTime): Comparator<Task> =
        // No list allocation per comparison: a sort calls this O(n log n) times and the old lambda built a list every time.
        compareBy<Task>({ if (isOverdue(it, now)) 0 else 1 }, { it.planned ?: it.due?.date ?: now.date }, { timeOf(it) ?: LocalTime(23, 59) }, { -it.rank.tier })
}
