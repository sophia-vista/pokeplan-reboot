package app.pokeplan.ui.plan

import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.stillMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.pokeplan.plan.ListKind
import app.pokeplan.plan.Rank
import app.pokeplan.plan.Task
import app.pokeplan.plan.TaskFilter
import app.pokeplan.plan.TaskList
import app.pokeplan.plan.TaskState
import app.pokeplan.plan.TaskViews
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.plan.notes.MenuLine
import app.pokeplan.ui.screens.FormLabel
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.LocalReduceMotion
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.PageTabs
import app.pokeplan.ui.screens.PlanMenuKey
import app.pokeplan.ui.screens.PlanSection
import app.pokeplan.ui.screens.PullRevealSlot
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.dayNames
import app.pokeplan.ui.screens.pullReveal
import app.pokeplan.ui.screens.rememberPullReveal
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.onFill
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import app.pokeplan.app.plan.pickForMe
import app.pokeplan.app.plan.updateTask
import app.pokeplan.app.plan.activeLists
import app.pokeplan.app.plan.doneToday
import app.pokeplan.app.plan.openTodayTasks

enum class TasksView(val label: String) { TODAY("Today"), UPCOMING("Upcoming"), ALL("All"), DONE("Done") }

private const val SHOWN = 60

private const val STRIP_DAYS = 7

private val filterSaver = listSaver<TaskFilter, String>(
    save = { listOf(it.query, it.listId?.let { id -> "=$id" }.orEmpty(), it.rank?.name.orEmpty(), it.status.name) },
    restore = { (query, list, rank, status) ->
        TaskFilter(query, list.takeIf { it.isNotEmpty() }?.drop(1), Rank.entries.firstOrNull { it.name == rank }, TaskFilter.Status.valueOf(status))
    },
)



@Composable
internal fun TasksPage(model: AppModel, onBack: () -> Unit, onFocus: ((Task) -> Unit)?, startAdding: Boolean = false) {
    val store = model.store
    val live = planTasks(model)
    val view = model.tasksView
    val lists = store.activeLists
    val reduce = model.stillMotion()
    var filter by rememberSaveable(stateSaver = filterSaver) { mutableStateOf(TaskFilter()) }
    var filtering by rememberSaveable { mutableStateOf(false) }
    var selecting by rememberSaveable { mutableStateOf(false) }
    var ticked by remember { mutableStateOf(emptySet<String>()) }
    var reviewing by rememberSaveable { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf(startAdding) }
    var folded by rememberSaveable { mutableStateOf("") }
    val foldable = !selecting && !filter.isNarrowed
    fun isFolded(key: String) = foldable && key in folded.split('\n')
    fun fold(key: String): (() -> Unit)? = if (!foldable) null else ({
        val keys = folded.split('\n').filter { it.isNotEmpty() }
        folded = (if (key in keys) keys - key else keys + key).joinToString("\n")
    })
    val list = filter.listId?.let { id -> lists.firstOrNull { it.id == id } }
    LaunchedEffect(list, filter.listId) { if (filter.listId != null && filter.listId != TaskFilter.INBOX && list == null) filter = filter.copy(listId = null) }
    LaunchedEffect(model.checklistToShow) { model.checklistToShow?.let { filter = TaskFilter(listId = it); model.checklistToShow = null } }
    LaunchedEffect(model.addTaskRequested) { if (model.addTaskRequested) adding = true }
    if (view != TasksView.ALL && selecting) { selecting = false; ticked = emptySet() }

    val scroll = key(view) { rememberScrollState() }
    val reveal = rememberPullReveal(scroll, keepOpen = { filter.isNarrowed }, onClose = { filter = TaskFilter(); filtering = false })
    LaunchedEffect(filter.isNarrowed) { if (filter.isNarrowed) reveal.show() }

    fun go(to: TasksView) {
        model.tasksView = to
        if (to == TasksView.TODAY || to == TasksView.UPCOMING) filter = filter.copy(listId = null)
    }
    fun searchable() { if (model.tasksView != TasksView.DONE) model.tasksView = TasksView.ALL; reveal.show() }

    val today = if (view == TasksView.TODAY) store.openTodayTasks() else emptyList()
    val late = TaskViews.overdue(today, store.now)
    val movable = late.filter { it.due == null }
    val menu: @Composable (close: () -> Unit) -> Unit = { close ->
        fun pick(action: () -> Unit) { close(); action() }
        MenuLine("Search") { pick { searchable() } }
        MenuLine("Filter") { pick { searchable(); filtering = true } }
        if (live.any { it.isOpen }) MenuLine("Select") { pick { go(TasksView.ALL); selecting = true } }
        if (today.size > 1) MenuLine("Pick for me") { pick { store.pickForMe() } }
        if (late.isNotEmpty()) MenuLine("Review from before") { pick { reviewing = true } }
        if (movable.isNotEmpty()) MenuLine("Move to today") { pick { movable.forEach { store.updateTask(it.copy(planned = store.today)) } } }
        if (onFocus != null) MenuLine(if (model.data.focus != null) "Focus, running" else "Focus") { pick { model.planSection = PlanSection.FOCUS } }
        if (lists.isNotEmpty()) {
            FormLabel("Lists")
            fun show(id: String?) = pick {
                filter = filter.copy(listId = id)
                if (model.tasksView != TasksView.DONE) model.tasksView = TasksView.ALL
            }
            MenuLine("All lists", selected = filter.listId == null) { show(null) }
            val once = TaskViews.onePerSeries(live)
            lists.forEach { l ->
                val open = once.count { it.isOpen && it.listId == l.id }
                MenuLine(if (open > 0) "${l.name}, $open" else l.name, selected = filter.listId == l.id) { show(l.id) }
            }
        }
    }

    if (reviewing) {
        FromBeforePage(model) { reviewing = false }
        return
    }

    SectionScaffold(
        PlanSection.TASKS.label, null, onBack = onBack, color = ModuleAccent.PLAN.header,
        trailing = { PlanMenuKey(model, menu) }, scroll = false,
        foot = {
            PixelButton("Add task", { model.addTaskRequested = true; adding = true }, Modifier.weight(1f), ModuleAccent.PLAN.accent, main = true)
        },
    ) {
        if (selecting || reveal.open) UpTo {
            if (selecting) { selecting = false; ticked = emptySet() } else reveal.close()
        }
        Column(Modifier.fillMaxSize()) {
            PageTabs(TasksView.entries, view, { it.label }, app.pokeplan.ui.screens.TabsUnderHeader, ::go)
            val completed = remember(model.data.tasks, model.data.pending) {
                model.data.tasks.filter { it.state == TaskState.DONE }.mapTo(mutableSetOf()) { it.id }.apply {
                    model.data.pending.mapTo(this) { it.original.id }
                }
            }
            val (finishing, shown) = key(view, filter, selecting) {
                app.pokeplan.ui.theme.rememberFinishing(
                    if (view == TasksView.TODAY) today else live,
                    { it.id }, { it.isOpen },
                    { it.id in completed },
                )
            }
            val coming = if (view == TasksView.UPCOMING) TaskViews.upcoming(shown, store.now) else emptyList()
            val tops = remember { mutableStateMapOf<LocalDate, Int>() }
            if (view == TasksView.UPCOMING) {
                val scope = rememberCoroutineScope()
                var chosen by rememberSaveable { mutableStateOf(1) }
                WeekStrip(store.today, chosen) { ahead ->
                    chosen = ahead
                    val from = store.today.plus(DatePeriod(days = ahead))
                    val target = coming.map { it.planned ?: it.due!!.date }.filter { it >= from }.minOrNull()
                    val at = target?.let { tops[it] } ?: scroll.maxValue
                    scope.launch { if (reduce) scroll.scrollTo(at) else scroll.animateScrollTo(at) }
                }
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().pullReveal(reveal).verticalScroll(scroll).padding(start = Spacing.Page, end = Spacing.Page, top = Spacing.M, bottom = Spacing.S),
            ) {
                if (view == TasksView.ALL || view == TasksView.DONE) PullRevealSlot(reveal, reduce) {
                    TaskFilterBox(model, filter, { filter = it }, filtering, { filtering = it })
                }
                val rows = finishingTasks(finishing, taskRows(model))
                when (view) {
                    TasksView.TODAY -> {
                        TodayTasks(model, shown, TaskViews.overdue(shown, store.now).toSet(), rows)
                    }
                    TasksView.UPCOMING -> {
                        val before = TaskViews.overdue(shown, store.now)
                        if (before.isNotEmpty()) Group { TaskGroup("From before", before, color = Pixel.Warning, card = rows) }
                        coming.groupBy { it.planned ?: it.due!!.date }.forEach { (day, ts) ->
                            Column(Modifier.fillMaxWidth().onGloballyPositioned { tops[day] = it.positionInParent().y.toInt() }) {
                                Group { TaskGroup(dayHeading(store.today, day), ts, dayOf = day, card = rows) }
                            }
                        }
                        if (coming.isEmpty() && before.isEmpty()) EmptyState("Nothing coming up", icon = "timer-ball")
                    }
                    TasksView.ALL -> {
                        // Up and Down need the whole list in view, so they wait for a search or a difficulty filter to be cleared (PLAN.md 4.8).
                        val inList = finishingTasks(finishing, taskRows(model, showList = false, reorder = filter.query.isBlank() && filter.rank == null, nextOnly = true))
                        val pickable: @Composable (Task, LocalDate?) -> Unit = { t, _ ->
                            SelectableTaskRow(model, t, t.id in ticked) { on -> ticked = if (on) ticked + t.id else ticked - t.id }
                        }
                        if (list != null && list.kind != ListKind.TASKS) {
                            val items = shown.filter { it.listId == list.id && filter.copy(status = TaskFilter.Status.ANY).matches(it) }
                                .sortedWith(compareBy<Task>({ !it.isOpen }, { it.createdAtMillis }))
                            if (items.isEmpty()) EmptyState("Nothing in ${list.name}", icon = list.icon)
                            else Group { TaskGroup(checklistTitle(model, list), items, card = if (selecting) pickable else inList, folded = isFolded(list.id), onFold = fold(list.id)) }
                            if (selecting) BulkBar(model, items, ticked) { selecting = false; ticked = emptySet() }
                        } else {
                            val groups = TaskViews.outstanding(shown, lists.map { it.id }, filter)
                            if (groups.isEmpty()) EmptyState(
                                if (filter.isNarrowed) "Nothing matches" else "No open tasks",
                                icon = "journal",
                                action = if (filter.isNarrowed) "Clear filters" to { filter = TaskFilter() } else null,
                            ) else {
                                if (selecting) BulkBar(model, groups.flatMap { it.tasks }, ticked) { selecting = false; ticked = emptySet() }
                                groups.forEach { g ->
                                    val l = g.listId?.let { id -> lists.firstOrNull { it.id == id } }
                                    val title = if (l != null) checklistTitle(model, l) else if (lists.isEmpty() || list != null) null else "No list"
                                    val ids = g.tasks.map { it.id }.toSet()
                                    val all = ids.isNotEmpty() && ids.all { it in ticked }
                                    Group {
                                        TaskGroup(
                                            title, g.tasks, card = if (selecting) pickable else inList, count = true,
                                            action = if (selecting) (if (all) "None" else "All") to { ticked = if (all) ticked - ids else ticked + ids } else null,
                                            folded = title != null && isFolded(g.listId ?: TaskFilter.INBOX), onFold = fold(g.listId ?: TaskFilter.INBOX),
                                        )
                                    }
                                }
                            }
                            if (!selecting) ArchivedTasks(model, filter, rows)
                        }
                    }
                    TasksView.DONE -> {
                        val found = filter.copy(status = TaskFilter.Status.FINISHED).apply(live)
                        if (found.size > SHOWN) Text("Showing the first $SHOWN of ${found.size}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        if (found.isEmpty()) EmptyState(
                            if (filter.isNarrowed) "Nothing matches" else "Nothing finished yet", icon = "scope-lens",
                            action = if (filter.isNarrowed) "Clear filters" to { filter = TaskFilter() } else "Show today" to { go(TasksView.TODAY) },
                        )
                        else TaskGroup(null, found.take(SHOWN), card = rows)
                    }
                }
                val inset = app.pokeplan.ui.LocalOverlayInset.current
                if (inset > 0.dp) Spacer(Modifier.height(inset))
            }
        }
    }

    if (adding) {
        val close = { adding = false; model.addTaskRequested = false }
        NavSheet("Add task", close) {
            QuickAddBox(
                model, if (view == TasksView.TODAY) AddTo.TODAY else AddTo.NO_DATE, listId = if (view == TasksView.ALL) list?.id else null,
                boxed = false, onAdded = close,
            )
        }
    }
}

@Composable
private fun finishingTasks(
    finishing: app.pokeplan.ui.theme.Finishing<Task>,
    row: @Composable (Task, LocalDate?) -> Unit,
): @Composable (Task, LocalDate?) -> Unit = { task, day ->
    app.pokeplan.ui.theme.FinishingRow(finishing.holds(task) && task.isOpen, { finishing.gone(task) }) { row(task, day) }
}

@Composable
private fun Group(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = Spacing.L)) { content() }
}

@Composable
private fun TodayTasks(model: AppModel, tasks: List<Task>, late: Set<Task>, rows: @Composable (Task, LocalDate?) -> Unit) {
    val store = model.store
    val done = store.doneToday()
    if (tasks.isEmpty()) EmptyState(if (done > 0) "All clear for today" else "Nothing planned for today", icon = "oaks-parcel", sleeper = true)
    val (day, evening) = tasks.filter { it !in late }.partition { !TaskViews.isEvening(it) }
    if (late.isNotEmpty()) Group { TaskGroup("From before", late.toList(), color = Pixel.Warning, card = rows) }
    if (day.isNotEmpty()) Group { TaskGroup(if (late.isEmpty() && evening.isEmpty()) null else "Today", day, dayOf = store.today, card = rows) }
    if (evening.isNotEmpty()) Group { TaskGroup("This evening", evening, dayOf = store.today, card = rows) }
    if (done > 0) {
        var showDone by rememberSaveable { mutableStateOf(false) }
        FormDisclosure("Done today ($done)", showDone, { showDone = !showDone }) {
            TaskGroup(null, model.data.tasks.filter { it.state == TaskState.DONE && (it.completedAtMillis ?: 0L) >= store.startOfTodayMillis }.sortedByDescending { it.completedAtMillis }, card = rows)
        }
    }
}

@Composable
private fun WeekStrip(today: LocalDate, chosen: Int, onChoose: (Int) -> Unit) {
    val accent = Pixel.Tone
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.M, vertical = Spacing.S)) {
            (1..STRIP_DAYS).forEach { ahead ->
                val day = today.plus(DatePeriod(days = ahead))
                val on = ahead == chosen
                val ink = if (on) onFill(accent) else Pixel.Ink
                Column(
                    Modifier.weight(1f).defaultMinSize(minHeight = Spacing.Target).clip(PixelShape).then(if (on) Modifier.background(accent) else Modifier)
                        .selectable(on, role = Role.Tab) { onChoose(ahead) }
                        .semantics(mergeDescendants = true) { contentDescription = dayNames[day.dayOfWeek.ordinal] + " " + day.short() }
                        .padding(vertical = Spacing.S),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    DayCellText(day, ink)
                }
            }
        }
        Rule()
    }
}

private fun dayHeading(today: LocalDate, day: LocalDate): String =
    if (day == today.plus(DatePeriod(days = 1))) "Tomorrow, ${day.short()}" else day.short()

/** The archived tasks, closed until opened, at the foot of All (PLAN.md 4.8). */
@Composable
private fun ArchivedTasks(model: AppModel, filter: TaskFilter, rows: @Composable (Task, LocalDate?) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val archived = filter.copy(status = TaskFilter.Status.ARCHIVED).apply(model.data.tasks)
    if (archived.isEmpty()) return
    FormDisclosure("Archived (${archived.size})", open, { open = !open }) { TaskGroup(null, archived, card = rows) }
}

private fun checklistTitle(model: AppModel, l: TaskList): String {
    if (l.kind == ListKind.TASKS) return l.name
    val items = model.data.tasks.filter { it.listId == l.id && it.state != TaskState.DELETED && it.state != TaskState.ARCHIVED }
    return "${l.name}, ${items.count { it.state == TaskState.DONE }} of ${items.size} done"
}
