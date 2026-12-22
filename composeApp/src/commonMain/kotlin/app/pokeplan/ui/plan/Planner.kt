package app.pokeplan.ui.plan

import app.pokeplan.ui.titleCased
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.kit.Names
import app.pokeplan.ui.theme.TickButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.DialogueShape

import app.pokeplan.ui.theme.frameToneOf
import app.pokeplan.ui.theme.dialogueBox
import app.pokeplan.ui.theme.spoken
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.contentDescription
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.theme.ModuleAccent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.pokeplan.app.GameStore
import app.pokeplan.plan.MonthlyRule
import app.pokeplan.plan.PlanDays
import app.pokeplan.plan.PlanGoalStatus
import app.pokeplan.plan.instanceDay
import app.pokeplan.plan.movedOccurrence
import app.pokeplan.plan.words
import app.pokeplan.plan.QuickAdd
import app.pokeplan.plan.Rank
import app.pokeplan.plan.ReminderOffset
import app.pokeplan.plan.Reminders
import app.pokeplan.plan.RepeatPresets
import app.pokeplan.plan.Repeat
import app.pokeplan.plan.Task
import app.pokeplan.plan.TaskState
import app.pokeplan.plan.TaskViews
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.theme.FieldLabel
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.RankBadge
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.title
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import app.pokeplan.plan.TaskRules
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.datetime.minus
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.LocalBuddy
import app.pokeplan.ui.screens.LocalReduceMotion
import app.pokeplan.ui.screens.NextUp
import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.TypedValueField
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.PixelDatePicker
import app.pokeplan.ui.screens.PixelDateTimeField
import app.pokeplan.ui.screens.PixelDurationField
import app.pokeplan.ui.screens.PixelTimeField
import app.pokeplan.ui.screens.PlanSection
import app.pokeplan.ui.screens.ScreenSwitch
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.pullReveal
import app.pokeplan.plan.TaskFilter
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.TaskTitleLine
import app.pokeplan.ui.screens.dayNames
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.long
import app.pokeplan.ui.screens.short

internal enum class AddTo { TODAY, NO_DATE }

@androidx.compose.runtime.Stable
internal class CardHost { var expanded by mutableStateOf<String?>(null) }

internal fun taskCards(model: AppModel, host: CardHost, showList: Boolean = true, onFocus: ((Task) -> Unit)? = null, reorder: Boolean = false): @Composable (Task, LocalDate?) -> Unit = { t, day ->
    TaskCard(
        model, t, day, host.expanded == t.id, { host.expanded = if (host.expanded == t.id) null else t.id },
        onDeleted = { model.deletedTask = t; host.expanded = null }, showList = showList, onFocus = onFocus, reorder = reorder,
    )
}

internal fun planTasks(model: AppModel): List<Task> {
    val pending = model.data.pending.map { it.original.id }.toSet()
    return model.data.tasks.filter { it.state != TaskState.DELETED && it.state != TaskState.ARCHIVED && it.id !in pending }
}

@Composable
internal fun PlanView(model: AppModel, section: PlanSection, onBack: () -> Unit, open: (PlanSection) -> Unit, onFocus: ((Task) -> Unit)?, startWeek: Boolean = false) =
    app.pokeplan.ui.theme.ModuleTone(ModuleAccent.PLAN) { PlanViewBody(model, section, onBack, open, onFocus, startWeek) }

@Composable
private fun PlanViewBody(model: AppModel, section: PlanSection, onBack: () -> Unit, open: (PlanSection) -> Unit, onFocus: ((Task) -> Unit)?, startWeek: Boolean) {
    val pendingIds = model.data.pending.map { it.original.id }.toSet()
    val scroll = rememberScrollState()
    var filter by remember { mutableStateOf(TaskFilter()) }
    val reveal = app.pokeplan.ui.screens.rememberPullReveal(scroll, keepOpen = { filter.isNarrowed }, onClose = { filter = TaskFilter() })
    SectionScaffold(
        section.label, null, onBack = onBack, icon = section.icon, color = ModuleAccent.PLAN.header, trailing = null,
        scrollState = scroll, bodyModifier = if (section == PlanSection.TASKS) Modifier.pullReveal(reveal) else Modifier,
    ) {
        when (section) {
            PlanSection.CALENDAR -> DayView(model, pendingIds, startWeek)
            PlanSection.TASKS -> {
                app.pokeplan.ui.screens.TaskDomainPills(model, onFocus != null)
                LaunchedEffect(model.checklistToShow) { model.checklistToShow?.let { filter = TaskFilter(listId = it); model.checklistToShow = null } }
                TasksWorkspace(model, onFocus, filter, { filter = it }, reveal)
            }
            PlanSection.SETTINGS -> app.pokeplan.ui.screens.PlanSettings(model)
            else -> {}
        }
    }
}

private fun nextTask(model: AppModel, tasks: List<Task>, late: Set<Task>): Task? =
    tasks.firstOrNull { it.id == model.data.pickedTaskId } ?: tasks.firstOrNull { it !in late && !TaskViews.isEvening(it) } ?: tasks.firstOrNull { it !in late } ?: tasks.firstOrNull()

/** At most this many of today's tasks sit on the module home; the rest are one "All tasks" tap away. */
private const val HOME_TASK_ROWS = 3

@Composable
internal fun PlanOverview(model: AppModel) {
    val store = model.store
    val tasks = store.openTodayTasks()
    val done = store.doneToday()
    val late = TaskViews.overdue(tasks, store.now).toSet()
    val openToday = { model.tasksView = TasksView.TODAY; model.planSection = PlanSection.TASKS }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (tasks.isEmpty()) {
                // The quick add in Quick actions is the one capture action on this page (REP-065).
                PixelTitle(if (done > 0) "All clear for today" else "Nothing planned for today")
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                    Box(Modifier.weight(1f)) { PixelTitle("Today") }
                    Text("$done of ${tasks.size + done} done", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
                val next = nextTask(model, tasks, late)
                val rest = tasks.filter { it.id != next?.id }
                rest.take(HOME_TASK_ROWS).forEach { t ->
                    RecordRow(
                        t.title, if (t in late) "From before" else "", warn = t in late,
                        lead = { TickButton("Mark ${t.title} done", { model.completeTask(t.id) }, Pixel.Green) },
                        onClick = openToday, onClickLabel = "Open today's tasks",
                    )
                }
                if (rest.size > HOME_TASK_ROWS) PixelButton("All ${tasks.size} tasks", openToday, color = Pixel.InkSoft, compact = true)
            }
        }
    }
}

@Composable
internal fun PlanActionItems(model: AppModel, onFocus: ((Task) -> Unit)?) {
    val store = model.store
    val data = model.data
    val tasks = store.openTodayTasks()
    val late = TaskViews.overdue(tasks, store.now).toSet()
    val next = nextTask(model, tasks, late)
    // The overview above already lists the next tasks, so this row shows only the one the player had picked (REP-158).
    val nextFooter: (@Composable () -> Unit)? = if (next != null && next.id == data.pickedTaskId) {
        ({
            NextUp(
                task = next,
                onDone = { model.completeTask(next.id) },
                onFocus = onFocus?.let { f -> { f(next) } },
                onChoose = if (tasks.size > 1 || data.pickedTaskId != next.id) ({ store.pickForMe() }) else null,
                picked = next.id == data.pickedTaskId,
                day = store.today,
                boxed = false,
            )
        })
    } else if (tasks.size > 1) {
        ({ app.pokeplan.ui.theme.PixelButton("Pick for me", { store.pickForMe() }, Modifier.fillMaxWidth(), app.pokeplan.ui.theme.Pixel.InkSoft, compact = true) })
    } else {
        null
    }
    // Filed for today, so the task shows on the "today" card right above it (owner, 12 December 2026: 6A).
    QuickAddBox(model, AddTo.TODAY, titled = true, footer = {
        nextFooter?.invoke()
        app.pokeplan.ui.theme.PixelButton("New note", { model.notesAt = app.pokeplan.ui.plan.notes.NotesAt.Editing(model.newNoteId()); model.planSection = PlanSection.NOTES }, Modifier.fillMaxWidth(), app.pokeplan.ui.theme.Pixel.InkSoft, compact = true)
    })
}

@Composable
internal fun TodayList(model: AppModel, onFocus: ((Task) -> Unit)?, listId: String? = null) {
    val store = model.store
    val data = model.data
    val host = remember { CardHost() }
    // An open task card closes before the page does.
    host.expanded?.let { UpTo { host.expanded = null } }
    val card = taskCards(model, host, onFocus = onFocus)
    val tasks = store.openTodayTasks().filter { listId == null || it.listId == listId }
    val done = if (listId == null) store.doneToday()
    else data.tasks.count { it.listId == listId && it.state == TaskState.DONE && (it.completedAtMillis ?: 0L) >= store.startOfTodayMillis }
    if (tasks.isNotEmpty() || done > 0) {
        val total = tasks.size + done
        Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            Text("$done of $total done", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            app.pokeplan.ui.theme.PixelBar(done.toFloat() / total, Modifier.weight(1f), label = "$done of $total done")
        }
    }
    if (tasks.isEmpty()) {
        if (done > 0) EmptyState("All clear for today", icon = "oaks-parcel", sleeper = true, action = "Add another" to { model.addTaskRequested = true })
        else EmptyState("Nothing planned for today", icon = "oaks-parcel", sleeper = true, action = "Add a task" to { model.addTaskRequested = true })
    }
    val late = TaskViews.overdue(tasks, store.now).toSet()
    val next = tasks.firstOrNull { it.id == data.pickedTaskId } ?: tasks.firstOrNull { it !in late && !TaskViews.isEvening(it) } ?: tasks.firstOrNull { it !in late } ?: tasks.firstOrNull()
    if (next != null) NextUp(
        task = next,
        onDone = { model.completeTask(next.id) },
        onFocus = onFocus?.let { f -> { f(next) } },
        onChoose = if (tasks.size > 1 || data.pickedTaskId != next.id) ({ store.pickForMe() }) else null,
        picked = next.id == data.pickedTaskId,
        day = store.today,
    )
    val rest = tasks.filter { it.id != next?.id }
    val before = TaskViews.overdue(rest, store.now).toSet()
    val (day, evening) = rest.filter { it !in before }.partition { !TaskViews.isEvening(it) }
    val movable = late.filter { it.due == null }
    var reviewing by remember { mutableStateOf(false) }
    if (reviewing) OutstandingReviewBox(model) { reviewing = false }
    if (before.isNotEmpty()) TaskGroup(
        "From before", before.toList(), color = Pixel.Warning,
        action = if (movable.isEmpty()) null else "Move to today" to { movable.forEach { store.updateTask(it.copy(planned = store.today)) } },
        extraAction = if (reviewing) null else "Review" to { reviewing = true },
        card = card,
    )
    if (day.isNotEmpty()) TaskGroup(if (before.isEmpty() && evening.isEmpty()) null else "Today", day, dayOf = store.today, card = card)
    if (evening.isNotEmpty()) TaskGroup("This evening", evening, dayOf = store.today, card = card)
    if (done > 0) {
        var showDone by remember { mutableStateOf(false) }
        PixelButton(if (showDone) "Hide done" else "Done today ($done)", { showDone = !showDone }, color = Pixel.InkSoft, compact = true)
        if (showDone) TaskGroup(null, data.tasks.filter { it.state == TaskState.DONE && (it.completedAtMillis ?: 0L) >= store.startOfTodayMillis }.sortedByDescending { it.completedAtMillis }, card = card)
    }
}

@Composable
internal fun TaskGroup(
    title: String?, tasks: List<Task>, color: Color = Pixel.Ink, dayOf: LocalDate? = null,
    action: Pair<String, () -> Unit>? = null, card: @Composable (Task, LocalDate?) -> Unit, extraAction: Pair<String, () -> Unit>? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (title != null) {
            Row(Modifier.fillMaxWidth().padding(top = Spacing.S), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = color, modifier = Modifier.semantics { heading() })
                Text("${tasks.size}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                Spacer(Modifier.weight(1f))
                if (extraAction != null) PixelButton(extraAction.first, extraAction.second, color = Pixel.InkSoft, compact = true)
                if (action != null) PixelButton(action.first, action.second, color = Pixel.InkSoft, compact = true)
            }
        }
        val shape = PixelShape
        val reduce = LocalReduceMotion.current
        val steps = if (reduce) Modifier else Modifier.animateContentSize(animationSpec = tween(app.pokeplan.ui.theme.REVEAL_IN_MS, easing = app.pokeplan.ui.Ease.Smooth))
        Column(Modifier.fillMaxWidth().then(steps).background(Pixel.Panel, shape).border(Sizes.Hairline, Pixel.Border, shape).clip(shape)) {
            tasks.forEachIndexed { i, t ->
                if (i > 0) HorizontalDivider(Modifier.padding(start = Spacing.M), color = Pixel.Border)
                card(t, dayOf)
            }
        }
    }
}



@Composable
fun DifficultyPicker(selected: Rank, onSelect: (Rank) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        FieldLabel("How hard does it feel?")
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Rank.entries.forEach { r -> RankBadge(r, selected = r == selected, onClick = { onSelect(r) }) }
        }
    }
}

internal enum class RepeatKind(val label: String) {
    NEVER("Never"), DAILY("Daily"), WEEKDAYS("Weekdays"), WEEKLY("Weekly"), MONTHLY("Monthly"), YEARLY("Yearly"), CUSTOM("Custom");

    fun toRepeat(start: LocalDate): Repeat? = when (this) {
        NEVER, CUSTOM -> null
        DAILY -> Repeat.Daily()
        WEEKDAYS -> Repeat.Weekly(days = WORKDAYS)
        WEEKLY -> Repeat.Weekly()
        MONTHLY -> Repeat.Monthly(rule = MonthlyRule.DayOfMonth(start.day))
        YEARLY -> Repeat.Yearly()
    }

    companion object {
        private val WORKDAYS = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
        val PICKABLE = listOf(NEVER, DAILY, WEEKDAYS, WEEKLY, MONTHLY, YEARLY)

        fun of(repeat: Repeat?): RepeatKind = when {
            repeat == null -> NEVER
            repeat is Repeat.Daily -> DAILY
            repeat is Repeat.Weekly && repeat.every == 1 && repeat.days == WORKDAYS -> WEEKDAYS
            repeat is Repeat.Weekly -> WEEKLY
            repeat is Repeat.Monthly && (repeat.rule is MonthlyRule.DayOfMonth || repeat.rule is MonthlyRule.LastDay) -> MONTHLY
            repeat is Repeat.Yearly -> YEARLY
            else -> CUSTOM
        }
    }
}

internal fun repeatsMarker(store: GameStore, task: Task): String? =
    store.seriesOf(task)?.recurrence?.let { "repeats " + it.repeat.words(it.start) }

private const val QUICK_ADD_SHARED_MAX = 200

@Composable
private fun DuplicateButton(model: AppModel, task: Task) {
    if (task.link != null) return
    PixelButton("Duplicate", { if (model.store.duplicateTask(task.id) != null) model.say("Copy added.") }, color = Pixel.InkSoft, compact = true)
}

@Composable
internal fun QuickAddBox(model: AppModel, addTo: AddTo, listId: String? = null, titled: Boolean = false, footer: (@Composable () -> Unit)? = null, templatesOpen: Boolean = false, optionsOpen: Boolean = false) {
    val draftKey = "$addTo:${listId.orEmpty()}"
    var text by rememberSaveable(draftKey) { mutableStateOf(model.quickAddDrafts[draftKey].orEmpty()) }
    LaunchedEffect(text) { if (text.isEmpty()) model.quickAddDrafts.remove(draftKey) else model.quickAddDrafts[draftKey] = text }
    var rank by remember { mutableStateOf(Rank.C) }
    val defaultReward = model.data.settings.defaultReward
    var reward by remember(defaultReward) { mutableStateOf(defaultReward) }
    var day by remember { mutableStateOf<LocalDate?>(null) }
    var noDate by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var repeat by remember { mutableStateOf<Repeat?>(null) }
    // The day a monthly repeat was derived from; while it stands untouched the repeat follows the task's date.
    var repeatAnchor by remember { mutableStateOf<LocalDate?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(model.addTaskRequested) {
        if (model.addTaskRequested) {
            focus.requestFocus()
            model.addTaskRequested = false
        }
    }
    LaunchedEffect(model.sharedText) {
        model.sharedText?.let { shared ->
            text = Names.tidy(shared, QUICK_ADD_SHARED_MAX)
            focus.requestFocus()
            model.sharedText = null
        }
    }
    var more by rememberSaveable { mutableStateOf(optionsOpen) }
    var chosenList by remember { mutableStateOf<String?>(null) }
    var templates by rememberSaveable { mutableStateOf(templatesOpen) }
    fun add() {
        if (text.isNotBlank()) {
            val parsed = QuickAdd.parse(text, model.store.today)
            val planned: LocalDate? = when {
                noDate -> null
                day != null -> day
                else -> parsed.planned ?: if (parsed.due == null && addTo == AddTo.TODAY) model.store.today else null
            }
            val made = model.store.addTask(
                title = parsed.title.ifBlank { text.trim() }, rank = parsed.rank ?: rank,
                planned = planned, due = parsed.due, estimateMinutes = parsed.estimateMinutes, reward = reward,
                listId = chosenList ?: listId ?: parsed.listName?.let { model.store.listNamed(it)?.id },
                plannedTime = parsed.plannedTime, evening = parsed.evening,
            )
            repeat?.let { r ->
                val monthlyDay = (r as? Repeat.Monthly)?.rule as? MonthlyRule.DayOfMonth
                val start = planned ?: model.store.today
                val followed = if (r is Repeat.Monthly && monthlyDay != null && monthlyDay.day == repeatAnchor?.day) r.copy(rule = MonthlyRule.DayOfMonth(start.day)) else r
                model.store.makeRepeating(made.id, followed)
            }
            val filed = made.listId?.let { id -> model.data.lists.firstOrNull { it.id == id }?.name }
            model.say("Added to " + when {
                filed != null -> filed
                made.planned == model.store.today -> "Today"
                made.planned != null -> made.planned!!.short()
                else -> "Tasks"
            })
            text = ""; day = null; noDate = false; picking = false; more = false; repeat = null; repeatAnchor = null; reward = defaultReward; chosenList = null
        }
    }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            if (titled) PixelTitle("Quick actions")
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelField(
                    text, { text = it }, Modifier.weight(1f).focusRequester(focus), singleLine = true,
                    placeholder = "Add a task (date, #list)",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { add() }),
                )
                PixelIconButton("plus", "Add", ::add, ModuleAccent.PLAN.accent, enabled = text.isNotBlank())
            }
            val parsed = QuickAdd.parse(text, model.store.today)
            val understood = QuickAdd.hints(if (day != null || noDate) parsed.copy(planned = null) else parsed, model.store.today)
            if (understood.isNotEmpty()) Text("Understood: " + understood.joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            if (text.isNotBlank() || more) {
                val today = model.store.today
                val keyed = PlanDays.presets(today).map { (label, ahead) -> label to today.plus(DatePeriod(days = ahead)) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    keyed.forEach { (label, d) ->
                        TabButton(label, day == d, { day = if (day == d) null else d; noDate = false; picking = false }, role = Role.Checkbox)
                    }
                    val other = day?.takeIf { d -> keyed.none { it.second == d } }
                    TabButton(other?.short() ?: "Pick a day", other != null || picking, { picking = !picking }, role = Role.Checkbox)
                    TabButton("No date", noDate, { noDate = !noDate; day = null; picking = false }, role = Role.Checkbox)
                }
                if (picking) {
                    PixelDatePicker(
                        day ?: today, today, Pixel.Tone, { day = it; noDate = false; picking = false },
                        presets = emptyList(), max = null, weekStart = model.store.data.settings.weekStart, initiallyOpen = true,
                    )
                }
                PixelButton(if (more) "Fewer options" else "More options", { more = !more }, color = Pixel.InkSoft, compact = true)
                if (more) {
                    DifficultyPicker(rank) { rank = it }
                    RepeatEditor(repeat, day ?: today, model.store.data.settings.weekStart, model.store, { repeatAnchor = null }) { r ->
                        val before = repeat
                        if (RepeatKind.of(r) != RepeatKind.of(before)) repeatAnchor = day ?: today
                        else if (r is Repeat.Monthly && before is Repeat.Monthly && r.rule != before.rule) repeatAnchor = null
                        repeat = r
                    }
                    PixelChoice(app.pokeplan.core.reward.RewardFocus.entries.toList(), reward, { it?.label ?: "" }, { r -> if (r != null) reward = r }, label = "Reward")
                    val lists = model.store.activeLists
                    if (lists.isNotEmpty()) PixelDropdown(
                        listOf<String?>(null) + lists.map { it.id }, chosenList ?: listId,
                        { id -> if (id == null) "No list" else lists.firstOrNull { it.id == id }?.name ?: "" },
                        { chosenList = it }, Modifier.fillMaxWidth(), label = "List",
                    )
                }
            }
            if (text.isBlank() && model.data.taskTemplates.isNotEmpty()) {
                PixelButton(if (templates) "Hide templates" else "From a template", { templates = !templates }, color = Pixel.InkSoft, compact = true)
                var deleting by remember { mutableStateOf<String?>(null) }
                if (templates) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    model.data.taskTemplates.forEach { tpl ->
                        if (deleting == tpl.id) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            app.pokeplan.ui.screens.Confirm("Delete ${tpl.name}?", "Delete", "Keep it", { model.store.deleteTaskTemplate(tpl.id); deleting = null }, { deleting = null })
                        } else Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                            PixelButton(tpl.name, {
                                val planned = if (noDate) null else day ?: if (addTo == AddTo.TODAY) model.store.today else null
                                val made = model.store.useTaskTemplate(tpl.id, planned)
                                if (made != null) { model.say("Added ${tpl.name}"); templates = false }
                            }, Modifier.weight(1f), Pixel.Tone, compact = true)
                            PixelIconButton("trash", "Delete template ${tpl.name}", { deleting = tpl.id }, Pixel.InkSoft)
                        }
                    }
                }
            }
            if (footer != null) {
                HorizontalDivider(Modifier.padding(top = Spacing.S), color = Pixel.Border)
                footer()
            }
        }
    }
}

@Composable
internal fun TaskCard(
    model: AppModel, task: Task, day: LocalDate?, expanded: Boolean, toggle: () -> Unit, onDeleted: () -> Unit,
    showList: Boolean = true, startTab: CardTab = CardTab.SCHEDULE, onFocus: ((Task) -> Unit)? = null, reorder: Boolean = false,
) {
    val store = model.store
    val list = task.listId?.let { id -> model.data.lists.firstOrNull { it.id == id } }
    Column {
        Row(
            Modifier.fillMaxWidth()
                .clickable(onClickLabel = if (expanded) "Hide options" else "Show options", role = Role.Button, onClick = toggle)
                .defaultMinSize(minHeight = 64.dp)
                .padding(Spacing.M),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            when (task.state) {
                TaskState.OPEN -> TickButton("Done", { model.completeTask(task.id) }, Pixel.Green)
                TaskState.WONT_DO -> PixelIconButton("close", "Reopen", { store.reopen(task.id) }, Pixel.InkSoft)
                TaskState.ARCHIVED -> PixelIconButton("undo", "Restore", { store.unarchiveTasks(setOf(task.id)) }, Pixel.InkSoft)
                else -> TickButton("Reopen", { store.reopen(task.id) }, Pixel.Green, done = true)
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Text(task.title, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyLarge, maxLines = if (expanded) Int.MAX_VALUE else 4, overflow = TextOverflow.Ellipsis, color = if (task.isOpen) Pixel.Ink else Pixel.InkSoft)
                    RankTag(task.rank)
                }
                val line = if (task.isOpen) taskMeta(task, day, repeatsMarker(store, task)) else ""
                val shownList = list?.takeIf { showList }
                if (line.isNotEmpty() || shownList != null) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    // One flowing text, so a long line wraps under the list's name; the square sits on the first line.
                    if (shownList != null) Box(Modifier.padding(top = Spacing.S).size(8.dp).background(Color(shownList.color), PixelShape))
                    Text(listOfNotNull(shownList?.name, line.ifEmpty { null }).joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
            }
            if (task.state == TaskState.OPEN && onFocus != null) PixelIconButton("clock", "Focus on ${task.title}", { onFocus(task) }, Pixel.InkSoft)
            // The card opens on a tap; the chevron is the visible affordance for it.
            Glyph(if (expanded) "chevron-up" else "chevron-down", Pixel.InkSoft, size = 20.dp)
        }
        if (expanded) {
            var tab by remember(task.id) { mutableStateOf(startTab) }
            Box(Modifier.fillMaxWidth().background(Pixel.Shade.copy(alpha = 0.5f)).padding(Spacing.M)) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                    if (task.state != TaskState.OPEN) {
                        if (task.notes.isNotBlank() || task.subtasks.isNotEmpty()) TaskStepsTab(model, task)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                            if (task.state == TaskState.ARCHIVED) PixelButton("Restore", { store.unarchiveTasks(setOf(task.id)) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                            else PixelButton("Reopen", { store.reopen(task.id) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                            DuplicateButton(model, task)
                            PixelIconButton("trash", "Delete", { store.deleteTask(task.id); onDeleted() }, Pixel.InkSoft)
                        }
                    }
                    else {
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            CardTab.entries.forEach { t -> TabButton(t.label, tab == t, { tab = t }, Modifier.weight(1f)) }
                        }
                        when (tab) {
                            CardTab.SCHEDULE -> TaskWhenTab(model, task)
                            CardTab.DETAILS -> TaskEditTab(model, task, more = false, onDeleted = onDeleted, onFocus = onFocus)
                            CardTab.MORE -> TaskEditTab(model, task, more = true, onDeleted = onDeleted, onFocus = onFocus, onClose = toggle, reorder = reorder)
                        }
                    }
                }
            }
        }
    }
}

internal enum class CardTab(val label: String) { SCHEDULE("Schedule"), DETAILS("Details"), MORE("More") }

@Composable
private fun TaskWhenTab(model: AppModel, task: Task) {
    val store = model.store
    // One row each, saying what is set; a tap opens that row's choices and folds the others (owner, 22 December 2026: 4A).
    var open by remember(task.id) { mutableStateOf<String?>(null) }
    val timed = Reminders.baseTime(task) != null
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        ScheduleRow("Day", task.planned?.let { dayWord(it, store.today) } ?: "No date", open, { open = it }) {
            PixelDateField(
                task.planned, store.today, Pixel.Tone,
                { day -> store.updateTask(task.copy(planned = day, plannedTime = if (day == null) null else task.plannedTime)) },
                presets = PlanDays.presets(store.today), noneLabel = "No date", pickLabel = "Pick a day",
                weekStart = store.data.settings.weekStart,
            )
        }
        task.instanceDay()?.takeIf { task.movedOccurrence }?.let { from ->
            Text("Moved from ${from.short()}: this one only.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        ScheduleRow("Time", task.plannedTime?.let { clock(it) } ?: "Any time", open, { open = it }) { PlannedTime(model, task) }
        ScheduleRow(
            "Deadline",
            task.due?.let { d -> dayWord(d.date, store.today) + (d.time.takeIf { it != LocalTime(23, 59) }?.let { ", " + clock(it) } ?: "") } ?: "No deadline",
            open, { open = it },
        ) { DeadlineField(model, task) }
        ScheduleRow(
            "Reminder",
            if (timed) task.reminders.joinToString(", ") { it.label }.ifEmpty { "No reminder" }
            else task.nudge?.let { dayWord(it.date, store.today) + ", " + clock(it.time) } ?: "No reminder",
            open, { open = it },
        ) { RemindMe(model, task) }
        RepeatRow(model, task)
    }
}

private fun dayWord(day: LocalDate, today: LocalDate): String = PlanDays.presets(today).firstOrNull { it.second < 2 && today.plus(it.second, kotlinx.datetime.DateTimeUnit.DAY) == day }?.first ?: day.short()

@Composable
private fun ScheduleRow(label: String, value: String, openLabel: String?, onOpen: (String?) -> Unit, content: @Composable () -> Unit) {
    val open = openLabel == label
    Column {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target)
                .clickable(role = Role.Button, onClickLabel = if (open) "Close" else "Change") { onOpen(if (open) null else label) }
                .semantics(mergeDescendants = true) { stateDescription = if (open) "Open" else "Closed" },
            horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Text(value, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, textAlign = androidx.compose.ui.text.style.TextAlign.End)
            Glyph(if (open) "chevron-up" else "chevron-down", Pixel.InkSoft, size = 20.dp)
        }
        app.pokeplan.ui.theme.Reveal(open) { content() }
    }
}

@Composable
private fun DeadlineField(model: AppModel, task: Task) {
    val store = model.store
    PixelDateTimeField(
        task.due?.date, task.due?.time?.takeIf { it != LocalTime(23, 59) }, store.today, Pixel.Tone,
        { d, t -> store.updateTask(task.copy(due = d?.let { LocalDateTime(it, t ?: LocalTime(23, 59)) })) },
        noDayLabel = "No deadline", timeNoneLabel = "End of day (23:59)", timePresets = TIME_PRESETS,
        dayPresets = PlanDays.presets(store.today), pickLabel = "Pick a day",
    )
}

@Composable
private fun RankTag(rank: Rank) {
    Box(
        Modifier.border(Sizes.Hairline, Pixel.Border, PixelShape).padding(horizontal = Spacing.XS).semantics { contentDescription = rank.spoken },
        contentAlignment = Alignment.Center,
    ) { Text(rank.letter.toString(), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft) }
}

@Composable
private fun TaskStepsTab(model: AppModel, task: Task) {
    val store = model.store
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        var editing by remember(task.id) { mutableStateOf<String?>(null) }
        task.subtasks.forEach { sub ->
            if (editing == sub.id && task.state == TaskState.OPEN) {
                var text by remember(sub.id) { mutableStateOf(sub.title) }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    PixelField(text, { text = it }, Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                    PixelIconButton("check", "Save step", { store.renameSubtask(task.id, sub.id, text); editing = null }, Pixel.Green, enabled = text.isNotBlank())
                    PixelIconButton("trash", "Remove step", {
                        val before = task.subtasks
                        store.removeSubtask(task.id, sub.id); editing = null
                        model.offerUndo("Removed: ${sub.title}") { store.restoreSubtasks(task.id, before) }
                    }, Pixel.InkSoft)
                }
            } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                TickButton(
                    if (sub.done) "Untick step: ${sub.title}" else "Step done: ${sub.title}",
                    { if (sub.done) store.reopenSubtask(task.id, sub.id) else store.completeSubtask(task.id, sub.id) },
                    Pixel.Green, done = sub.done, enabled = task.state == TaskState.OPEN,
                )
                Text(sub.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = if (sub.done) Pixel.InkSoft else Pixel.Ink)
                if (task.state == TaskState.OPEN) PixelIconButton("pencil", "Edit step", { editing = sub.id }, Pixel.Tone)
            }
        }
        if (task.state == TaskState.OPEN && task.subtasks.size < GameStore.MAX_SUBTASKS) {
            var step by remember(task.id) { mutableStateOf("") }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelField(
                    step, { step = it }, Modifier.weight(1f), singleLine = true,
                    placeholder = "Add a small step",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (step.isNotBlank()) { store.addSubtask(task.id, step); step = "" } }),
                )
                PixelIconButton("plus", "Add", { store.addSubtask(task.id, step); step = "" }, Pixel.InkSoft, enabled = step.isNotBlank())
            }
        }
    }
}

@Composable
private fun TaskEditTab(model: AppModel, task: Task, more: Boolean, onDeleted: () -> Unit, onFocus: ((Task) -> Unit)? = null, onClose: () -> Unit = {}, reorder: Boolean = false) {
    val store = model.store
    var title by remember(task.id) { mutableStateOf(task.title) }
    var rank by remember(task.id) { mutableStateOf(task.rank) }
    var minutes by remember(task.id) { mutableStateOf(task.estimateMinutes ?: 0) }
    var notes by remember(task.id) { mutableStateOf(task.notes) }
    var reward by remember(task.id) { mutableStateOf(task.reward) }
    var saved by remember(task.id) { mutableStateOf(false) }
    FormStack {
        if (!more) {
            FormGroup {
                PixelField(title, { title = it }, Modifier.fillMaxWidth(), label = "Title", singleLine = true, placeholder = "Title")
                PixelField(
                    notes, { notes = it }, Modifier.fillMaxWidth(), label = "Notes", minLines = 2, maxLines = 6, placeholder = "Notes",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                PixelDurationField(minutes.takeIf { it > 0 }, { minutes = it ?: 0 }, Pixel.Tone, label = "Estimate", noneLabel = "No estimate", presets = listOf(15, 30, 45, 60, 90))
                if (store.activeLists.isNotEmpty()) {
                    PixelDropdown(
                        listOf<String?>(null) + store.activeLists.map { it.id }, task.listId,
                        { id -> if (id == null) "No list" else store.activeLists.firstOrNull { it.id == id }?.name ?: "" },
                        { store.moveToList(task.id, it) }, Modifier.fillMaxWidth(), label = "List",
                    )
                }
            }
            FieldLabel("Steps")
            TaskStepsTab(model, task)
        } else {
            FormGroup {
                DifficultyPicker(rank) { rank = it }
                PixelChoice(app.pokeplan.core.reward.RewardFocus.entries.toList(), reward, { it?.label ?: "" }, { r -> if (r != null) reward = r }, label = "Reward")
                GoalChoice(model, task)
            }
        }
        val commit by rememberUpdatedState {
            val live = store.data.tasks.firstOrNull { it.id == task.id }
            if (live != null && live.state == TaskState.OPEN) {
                val next = live.copy(
                    title = title.trim().ifEmpty { live.title }, rank = rank, estimateMinutes = minutes.takeIf { it > 0 },
                    notes = notes.trim(), reward = reward,
                )
                if (next != live) {
                    store.updateTask(next)
                    true
                } else false
            } else false
        }
        LaunchedEffect(title, notes, rank, minutes, reward) {
            saved = false
            kotlinx.coroutines.delay(600)
            if (commit()) {
                saved = true
                kotlinx.coroutines.delay(1_500)
                saved = false
            }
        }
        DisposableEffect(task.id) { onDispose { commit() } }
        if (saved) Text("Saved", style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft)
        if (more) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (onFocus != null) PixelButton("Focus on this", { onFocus(task) }, Modifier.fillMaxWidth(), Pixel.Tone, compact = true)
            if (task.link == null) PixelButton("Save as template", { if (store.saveTaskTemplate(task.id) != null) model.say("Template saved.") }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelButton("Won't do", { store.wontDo(task.id); model.offerUndo("Won't do: ${task.title}") { store.reopen(task.id) } }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                DuplicateButton(model, task)
                PixelIconButton("trash", "Delete", { store.deleteTask(task.id); onDeleted() }, Pixel.InkSoft)
            }
            val canArchive = TaskRules.canArchive(task)
            val canUp = reorder && store.canMoveTask(task.id, -1)
            val canDown = reorder && store.canMoveTask(task.id, +1)
            if (canArchive || reorder) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                if (canArchive) PixelButton("Archive", {
                    store.archiveTasks(setOf(task.id)); onClose()
                    model.offerUndo("Archived: ${task.title}") { store.unarchiveTasks(setOf(task.id)) }
                }, Modifier.weight(1f), Pixel.InkSoft, compact = true) else Spacer(Modifier.weight(1f))
                if (reorder) {
                    PixelIconButton("arrow-up", "Move up", { store.moveTaskInList(task.id, -1) }, Pixel.InkSoft, enabled = canUp)
                    PixelIconButton("arrow-down", "Move down", { store.moveTaskInList(task.id, +1) }, Pixel.InkSoft, enabled = canDown)
                }
            }
        }
    }
}

@Composable
private fun GoalChoice(model: AppModel, task: Task) {
    val store = model.store
    val linked = store.goalOf(task.id)
    val goals = model.data.goals.filter { (it.completedAtMillis == null && it.status != PlanGoalStatus.ARCHIVED) || it.id == linked?.id }
    if (goals.isEmpty()) return
    PixelDropdown(
        listOf<String?>(null) + goals.map { it.id }, linked?.id,
        { id -> if (id == null) "None" else goals.firstOrNull { it.id == id }?.title ?: "" },
        { store.linkTaskToGoal(task.id, it) }, Modifier.fillMaxWidth(), label = "Goal",
    )
}

private val Repeat.every: Int get() = when (this) {
    is Repeat.Daily -> every
    is Repeat.Weekly -> every
    is Repeat.Monthly -> every
    is Repeat.Yearly -> every
}

private fun Repeat.withEvery(n: Int): Repeat = when (this) {
    is Repeat.Daily -> copy(every = n)
    is Repeat.Weekly -> copy(every = n)
    is Repeat.Monthly -> copy(every = n)
    is Repeat.Yearly -> copy(every = n)
}

/** Every N units: the common intervals and a typed "Other" (a custom interval; 12A.10 keeps both on one line). */
@Composable
private fun IntervalRow(every: Int, presets: List<Int>, unit: String, max: Int, onChange: (Int) -> Unit) {
    var typing by remember { mutableStateOf(false) }
    val custom = typing || every !in presets
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        presets.forEach { n ->
            TabButton(
                if (n == 1) unit.replaceFirstChar { it.uppercase() } else "$n ${unit}s",
                every == n && !custom,
                { typing = false; if (every != n) onChange(n) },
            )
        }
        TabButton("Other", custom, { typing = !typing })
    }
    if (custom) TypedValueField(
        every, { n -> if (n != null && n in 1..max) onChange(n) },
        { it.trim().toIntOrNull() }, { it.toString() },
        placeholder = "Every", takes = "A number from 1 to $max",
        reject = { if (it !in 1..max) "A number from 1 to $max" else null },
    )
}

/**
 * The recurrence controls shared by the quick add (configured before the task is made) and a task card
 * (applied at once). It covers daily, weekdays, weekly, monthly and yearly with intervals and several
 * weekdays; a repeat the keys cannot show is said in words instead.
 */
@Composable
internal fun RepeatEditor(
    repeat: Repeat?, start: LocalDate, weekStart: DayOfWeek, store: GameStore? = null, onPreset: () -> Unit = {}, onChange: (Repeat?) -> Unit,
) {
    val kind = RepeatKind.of(repeat)
    val kinds = if (kind == RepeatKind.CUSTOM) RepeatKind.PICKABLE + RepeatKind.CUSTOM else RepeatKind.PICKABLE
    PixelChoice(kinds, kind, { it?.label ?: "" }, { k ->
        if (k != null && k != kind) onChange(if (k == RepeatKind.NEVER) null else k.toRepeat(start))
    }, label = "Repeat")
    if (store != null) SavedRepeats(store, repeat, start, onPreset, onChange)
    if (repeat == null) return
    if (kind == RepeatKind.CUSTOM) {
        Text("Repeats ${repeat.words(start)}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        return
    }
    FieldLabel("Every")
    when (kind) {
        RepeatKind.DAILY -> IntervalRow(repeat.every, listOf(1, 2, 3, 7), "day", 365) { onChange((repeat as Repeat.Daily).copy(every = it)) }
        RepeatKind.WEEKLY, RepeatKind.WEEKDAYS -> {
            IntervalRow(repeat.every, listOf(1, 2, 3, 4), "week", 52) { onChange(repeat.withEvery(it)) }
            if (repeat is Repeat.Weekly) WeekdayKeys(repeat, start, weekStart, onChange)
        }
        RepeatKind.MONTHLY -> {
            IntervalRow(repeat.every, listOf(1, 2, 3, 6), "month", 24) { onChange(repeat.withEvery(it)) }
            val monthly = repeat as Repeat.Monthly
            FieldLabel("On")
            val day = (monthly.rule as? MonthlyRule.DayOfMonth)?.day
            TypedValueField(
                day, { d -> if (d != null) onChange(monthly.copy(rule = MonthlyRule.DayOfMonth(d))) },
                { it.trim().toIntOrNull() }, { it.toString() },
                placeholder = "Day of the month", takes = "A day from 1 to 31",
                reject = { if (it !in 1..31) "A day from 1 to 31" else null },
            )
            TabButton("Last day", monthly.rule is MonthlyRule.LastDay, { if (monthly.rule !is MonthlyRule.LastDay) onChange(monthly.copy(rule = MonthlyRule.LastDay)) })
        }
        RepeatKind.YEARLY -> IntervalRow(repeat.every, listOf(1, 2, 3), "year", 10) { onChange(repeat.withEvery(it)) }
        RepeatKind.NEVER -> {}
    }
}

/** The saved repeats (PLAN 5.1A): a key each, then Save this repeat or Forget this repeat for the one on screen. */
@Composable
private fun SavedRepeats(store: GameStore, repeat: Repeat?, start: LocalDate, onPreset: () -> Unit, onChange: (Repeat?) -> Unit) {
    val all = store.data.repeatPresets
    val current = RepeatPresets.matching(all, repeat, start)
    if (all.isNotEmpty()) {
        FieldLabel("Saved")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            all.forEach { p ->
                TabButton(RepeatPresets.label(p.repeat), p == current, { if (p != current) { onChange(p.repeat); onPreset() } })
            }
        }
    }
    if (current != null) PixelButton("Forget this repeat", { store.forgetRepeatPreset(current.id) }, color = Pixel.InkSoft, compact = true)
    else if (repeat != null && all.size < RepeatPresets.MAX) PixelButton("Save this repeat", { store.saveRepeatPreset(repeat, start) }, color = Pixel.InkSoft, compact = true)
}

@Composable
private fun WeekdayKeys(weekly: Repeat.Weekly, start: LocalDate, weekStart: DayOfWeek, onChange: (Repeat?) -> Unit) {
    FieldLabel("On")
    val on = weekly.days.ifEmpty { setOf(start.dayOfWeek) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PlanDays.week(weekStart).forEach { d ->
            TabButton(dayNames[d.ordinal].take(2), d in on, {
                val next = if (d in on) on - d else on + d
                if (next.isNotEmpty()) onChange(weekly.copy(days = next))
            }, Modifier.semantics { contentDescription = d.titleCased })
        }
    }
}

@Composable
internal fun RepeatRow(model: AppModel, task: Task) {
    val store = model.store
    val recurrence = store.seriesOf(task)?.recurrence
    RepeatEditor(recurrence?.repeat, recurrence?.start ?: task.planned ?: store.today, store.data.settings.weekStart, store) { r ->
        if (r == null) store.stopRepeating(task.id) else store.makeRepeating(task.id, r)
    }
    if (recurrence != null && task.isOpen && task.link == null) {
        PixelButton(
            "Use this for future repeats", { if (store.applyToFutureRepeats(task.id)) model.say("Later repeats now match this one.") },
            color = Pixel.InkSoft, compact = true,
        )
        Text("Copies the title, notes, steps, list, time and the rest to the later repeats you haven't touched. Done ones stay as they were.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

@Composable
private fun PlannedTime(model: AppModel, task: Task) {
    PixelTimeField(
        task.plannedTime, { model.store.setPlannedTime(task.id, it) }, Pixel.Tone,
        presets = TIME_PRESETS, noneLabel = "Any time",
    )
}

private val TIME_PRESETS = listOf(LocalTime(9, 0), LocalTime(12, 0), LocalTime(15, 0), LocalTime(19, 0))

fun clock(t: LocalTime) = app.pokeplan.ui.AppFormats.time(t)

internal fun shifted(t: LocalTime, minutes: Int): LocalTime {
    val total = (t.hour * 60 + t.minute + minutes).coerceIn(0, 23 * 60 + 45)
    return LocalTime(total / 60, total % 60)
}

@Composable
internal fun RemindMe(model: AppModel, task: Task) {
    val base = Reminders.baseTime(task)
    if (base == null) {
        val store = model.store
        PixelDateTimeField(
            task.nudge?.date, task.nudge?.time, store.today, Pixel.Tone,
            { d, t -> store.updateTask(task.copy(nudge = d?.let { LocalDateTime(it, t ?: Reminders.DEFAULT_TIME) })) },
            noDayLabel = "No reminder", timeNoneLabel = "9:00", timePresets = TIME_PRESETS,
            dayPresets = PlanDays.presets(store.today), pickLabel = "Pick a day",
        )
        if (!store.data.settings.reminders) Text("Reminders are off in Plan's settings.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        return
    }
    val room = task.reminders.size < Reminders.MAX_PER_TASK
    var typing by remember(task.id) { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        (ReminderOffset.PRESETS + task.reminders).distinct().forEach { offset ->
            val on = offset in task.reminders
            TabButton(offset.label, on, {
                if (on) model.store.setReminders(task.id, task.reminders - offset)
                else if (room) model.store.setReminders(task.id, task.reminders + offset)
            }, enabled = on || room)
        }
        if (room) TabButton("Other", typing, { typing = !typing })
    }
    if (typing && room) {
        var minutes by remember(task.id) { mutableStateOf<Int?>(null) }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            PixelDurationField(minutes, { minutes = it }, Pixel.Tone, Modifier.weight(1f), presets = emptyList(), max = ReminderOffset.MAX_BEFORE_MINUTES)
            PixelButton("Add", {
                val offset = minutes?.let { ReminderOffset.Before(it) }
                if (offset != null && offset !in task.reminders) model.store.setReminders(task.id, task.reminders + offset)
                minutes = null; typing = false
            }, color = Pixel.Tone, compact = true, enabled = minutes != null)
        }
    }
    if (!model.store.data.settings.reminders) Text("Reminders are off in Plan's settings.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
}

fun taskMeta(t: Task, day: LocalDate? = null, repeats: String? = null): String = buildList {
    // The planned day and the deadline are two facts, so they are said apart (REP-092).
    t.planned?.let { p ->
        val bits = listOfNotNull(p.takeIf { it != day }?.short(), t.plannedTime?.let(::clock))
        if (bits.isNotEmpty()) add("planned " + bits.joinToString(" "))
    }
    t.due?.let { d ->
        // The deadline's day is said only when it is not already on screen as the planned day.
        val dayLabel = d.date.takeIf { it != day && it != t.planned }?.short()
        add("due " + listOfNotNull(dayLabel, clock(d.time)).joinToString(" "))
    }
    when {
        t.focusedMinutes > 0 && t.estimateMinutes != null -> add("focused ${t.focusedMinutes} of ${t.estimateMinutes} min")
        t.focusedMinutes > 0 -> add("focused ${t.focusedMinutes} min")
        else -> t.estimateMinutes?.let { add("$it min") }
    }
    if ((t.reminders.isNotEmpty() || t.nudge != null) && t.isOpen) add("reminder")
    if (t.ownedElsewhere) add("from Base")
    if (t.subtasks.isNotEmpty()) add("${t.subtasks.count { it.done }}/${t.subtasks.size} steps")
    if (repeats != null) add(repeats)
}.joinToString(", ")
