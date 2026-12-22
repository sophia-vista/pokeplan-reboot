package app.pokeplan.ui.screens


data class TodayFacts(
    val tasksDone: Int = 0, val tasksOpen: Int? = null,
    val eventsToday: Int? = null,
    val budget: String? = null,
    val billsDue: Int? = null, val incomeDue: Int? = null,
    val choresDue: Int? = null,
    val routinesDone: Int = 0, val routinesTotal: Int? = null,
    val journalWritten: Boolean? = null,
    val dreamers: Int? = null,
    val waterMl: Int? = null, val waterTargetMl: Int? = null,
    val followUps: Int? = null, val dates: Int? = null,
    val safariVisits: Int? = null,
    val teamsOut: Int? = null, val jobsReady: Int? = null,
)

data class TodayRow(val module: Module, val label: String, val value: String, val fraction: Float? = null, val done: Boolean = false)

object HomeToday {
    fun rows(f: TodayFacts): List<TodayRow> = buildList {
        f.tasksOpen?.let { open ->
            val total = f.tasksDone + open
            if (total > 0) add(progress(Module.PLAN, "Tasks", f.tasksDone, total))
        }
        f.eventsToday?.takeIf { it > 0 }?.let { add(TodayRow(Module.PLAN, "Calendar", count(it, "event", "events"))) }
        f.budget?.takeIf { it.isNotBlank() }?.let { add(TodayRow(Module.MINT, "Budget", it)) }
        val bills = f.billsDue ?: 0
        val income = f.incomeDue ?: 0
        if (bills > 0 || income > 0) {
            add(TodayRow(Module.MINT, "Bills", listOfNotNull(bills.takeIf { it > 0 }?.let { count(it, "bill", "bills") }, income.takeIf { it > 0 }?.let { "$it income" }).joinToString(", ")))
        }
        f.choresDue?.takeIf { it > 0 }?.let { add(TodayRow(Module.BASE, "Chores", "$it due")) }
        f.routinesTotal?.takeIf { it > 0 }?.let { add(progress(Module.CARE, "Routines", f.routinesDone, it)) }
        f.journalWritten?.let { add(TodayRow(Module.CARE, "Journal", if (it) "Written" else "Not yet", done = it)) }
        f.dreamers?.takeIf { it > 0 }?.let { add(TodayRow(Module.CARE, "Hot spring", count(it, "visitor", "visitors"))) }
        val ml = f.waterMl
        val target = f.waterTargetMl
        if (target != null && target > 0) {
            add(if (ml == null) TodayRow(Module.HEAL, "Water", "Not logged today")
            else TodayRow(Module.HEAL, "Water", "${litres(ml)} of ${litres(target)}", (ml.toFloat() / target).coerceIn(0f, 1f), ml >= target))
        } else if (ml != null && ml > 0) add(TodayRow(Module.HEAL, "Water", litres(ml)))
        val follow = f.followUps ?: 0
        val dates = f.dates ?: 0
        if (follow > 0 || dates > 0) {
            add(TodayRow(Module.LINK, "To do", listOfNotNull(follow.takeIf { it > 0 }?.let { "$it due" }, dates.takeIf { it > 0 }?.let { count(it, "date", "dates") + " this week" }).joinToString(", ")))
        }
        f.safariVisits?.takeIf { it > 0 }?.let { add(TodayRow(Module.LINK, "Friend Safari", count(it, "visit", "visits"))) }
        val out = f.teamsOut ?: 0
        val ready = f.jobsReady ?: 0
        if (out > 0 || ready > 0) {
            add(TodayRow(Module.WORLD, "Teams", listOfNotNull(out.takeIf { it > 0 }?.let { "$it out" }, ready.takeIf { it > 0 }?.let { "$it ready" }).joinToString(", ")))
        }
    }

    private fun progress(module: Module, label: String, done: Int, total: Int) =
        TodayRow(module, label, "$done/$total", (done.toFloat() / total).coerceIn(0f, 1f), done >= total)

    private fun count(n: Int, one: String, many: String) = if (n == 1) "1 $one" else "$n $many"

    private fun litres(ml: Int): String = if (ml >= 1000) "${ml / 1000}.${(ml % 1000) / 100} L" else "$ml ml"
}
