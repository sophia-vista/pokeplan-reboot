package app.pokeplan.ui.plan

import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.screens.SwipeRow
import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.titleCased
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.kit.Names
import app.pokeplan.ui.theme.TickButton
import app.pokeplan.ui.theme.crossOut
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
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.offset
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
import app.pokeplan.app.plan.seriesOf
import app.pokeplan.app.plan.setPlannedTime
import app.pokeplan.app.plan.setReminders
import app.pokeplan.app.plan.unarchiveTasks
import app.pokeplan.app.plan.updateTask
import app.pokeplan.app.plan.reopen

internal enum class AddTo { TODAY, NO_DATE }

/** The open rows of a task list; a tap opens the task's page. */
internal fun taskRows(model: AppModel, showList: Boolean = true, reorder: Boolean = false, nextOnly: Boolean = false): @Composable (Task, LocalDate?) -> Unit = { t, day ->
    TaskListRow(model, t, day, showList, reorder, nextOnly)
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
    if (section == PlanSection.TASKS) {
        TasksPage(model, onBack, onFocus)
        return
    }
    val pendingIds = model.data.pending.map { it.original.id }.toSet()
    // Events lays out its own page: tabs on top, its own scrolling body and a foot.
    if (section == PlanSection.CALENDAR) return EventsScreen(model, pendingIds, onBack, startWeek)
    SectionScaffold(
        section.label, null, onBack = onBack, icon = section.icon, color = ModuleAccent.PLAN.header, trailing = { app.pokeplan.ui.screens.PlanMenuKey(model) },
    ) {
        when (section) {
            PlanSection.SETTINGS -> app.pokeplan.ui.screens.SettingsFrame(model, app.pokeplan.ui.screens.Module.PLAN) { app.pokeplan.ui.screens.PlanSettings(model) }
            else -> {}
        }
    }
}

/** A heading (with its count where a list needs one) over open rows, a thin line under each. */
@Composable
internal fun TaskGroup(
    title: String?, tasks: List<Task>, color: Color = Pixel.Ink, dayOf: LocalDate? = null,
    action: Pair<String, () -> Unit>? = null, card: @Composable (Task, LocalDate?) -> Unit, count: Boolean = false,
    folded: Boolean = false, onFold: (() -> Unit)? = null,
) {
    Column {
        if (title != null) {
            val fold = if (onFold == null) Modifier else Modifier.defaultMinSize(minHeight = Spacing.Target)
                .clickable(role = Role.Button, onClickLabel = if (folded) "Show $title" else "Hide $title", onClick = onFold)
                .semantics(mergeDescendants = true) { stateDescription = if (folded) "Hidden" else "Shown" }
            Row(Modifier.fillMaxWidth().then(fold).padding(vertical = Spacing.XS), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = color, modifier = Modifier.semantics { heading() })
                if (count) Text("${tasks.size}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                Spacer(Modifier.weight(1f))
                if (action != null) PixelButton(action.first, action.second, color = Pixel.InkSoft, compact = true)
                if (onFold != null) Glyph(if (folded) "chevron-down" else "chevron-up", Pixel.InkSoft, size = 16.dp)
            }
        }
        val reduce = LocalReduceMotion.current
        val steps = if (reduce) Modifier else Modifier.animateContentSize(animationSpec = tween(app.pokeplan.ui.PixelGlide.ROW_IN_MS, easing = app.pokeplan.ui.Ease.Smooth))
        Column(Modifier.fillMaxWidth().then(steps)) {
            if (!folded && tasks.isNotEmpty()) app.pokeplan.ui.theme.GroupBox {
                tasks.forEachIndexed { index, t ->
                    if (index > 0) app.pokeplan.ui.theme.GroupLine()
                    androidx.compose.runtime.key(t.id) { card(t, dayOf) }
                }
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
    store.seriesOf(task)?.recurrence?.let { "repeats " + it.repeat.words(it.start, app.pokeplan.ui.AppFormats.weekStart) }

@Composable
internal fun TaskListRow(model: AppModel, task: Task, day: LocalDate?, showList: Boolean = true, reorder: Boolean = false, nextOnly: Boolean = false) {
    val store = model.store
    val list = task.listId?.takeIf { showList }?.let { id -> model.data.lists.firstOrNull { it.id == id } }
    SwipeRow({ deleteTaskWithUndo(model, task) }, "Delete task", model.stillMotion()) {
        Row(
            Modifier.fillMaxWidth().rowTap("Open task") { model.openTask(task.id, reorder) }
                .defaultMinSize(minHeight = Spacing.Target).padding(vertical = Spacing.XS),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            // The check square lines up with the headings.
            TaskCheck(model, task, Modifier.bleedStart(Spacing.M))
            Column(Modifier.weight(1f).offset(x = -Spacing.M)) {
                Text(task.title, Modifier.crossOut(), style = MaterialTheme.typography.bodyLarge, maxLines = 4, overflow = TextOverflow.Ellipsis, color = if (task.isOpen) Pixel.Ink else Pixel.InkSoft)
                val series = if (nextOnly && task.isOpen) store.seriesOf(task)?.recurrence else null
                val line = if (series != null) seriesLine(series.repeat.words(series.start, app.pokeplan.ui.AppFormats.weekStart), task, store.today) else rowMeta(
                    task, day, store.today, list?.name, if (task.isOpen) repeatsMarker(store, task) else null,
                    picked = task.id == model.data.pickedTaskId,
                )
                val late = task.isOpen && TaskViews.overdue(listOf(task), store.now).isNotEmpty()
                if (line.isNotEmpty()) Text(line, style = MaterialTheme.typography.bodyMedium, color = if (late) Pixel.Warning else Pixel.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

internal fun seriesLine(words: String, task: Task, today: LocalDate): String {
    val every = when (words) {
        "daily" -> "every day"
        "weekly" -> "every week"
        "monthly" -> "every month"
        "yearly" -> "every year"
        "on weekdays" -> "every weekday"
        else -> words.replaceFirst("weekly on", "every week on")
    }.replaceFirstChar { it.uppercase() }
    val day = task.planned ?: task.due?.date ?: return every
    val word = dayWord(day, today).let { if (it == "Today" || it == "Tomorrow") it.lowercase() else it }
    val at = (task.plannedTime ?: task.due?.time?.takeIf { it != LocalTime(23, 59) })?.let { " " + clock(it) }.orEmpty()
    return "$every, ${if (day < today) "planned" else "next"} $word$at"
}

/** The check key of a task in any state: done, reopen or restore. */
@Composable
internal fun TaskCheck(model: AppModel, task: Task, modifier: Modifier = Modifier, before: () -> Unit = {}) {
    val store = model.store
    when (task.state) {
        TaskState.OPEN -> TickButton("Mark ${task.title} done", { before(); model.completeTask(task.id) }, modifier = modifier)
        TaskState.WONT_DO -> TickButton("Reopen ${task.title}", { store.reopen(task.id) }, Pixel.InkSoft, done = true, modifier = modifier, glyph = "close")
        TaskState.ARCHIVED -> TickButton("Restore ${task.title}", { store.unarchiveTasks(setOf(task.id)) }, Pixel.InkSoft, done = true, modifier = modifier, glyph = "undo")
        else -> TickButton("Reopen ${task.title}", { store.reopen(task.id) }, done = true, modifier = modifier)
    }
}

/** Lets a touch target hang into the page's side padding, so the square drawn inside it lines up with the headings. */
internal fun Modifier.bleedStart(by: androidx.compose.ui.unit.Dp): Modifier = layout { measurable, constraints ->
    val placed = measurable.measure(constraints)
    val cut = by.roundToPx()
    layout((placed.width - cut).coerceAtLeast(0), placed.height) { placed.place(-cut, 0) }
}

internal fun dayWord(day: LocalDate, today: LocalDate): String = PlanDays.presets(today).firstOrNull { it.second < 2 && today.plus(it.second, kotlinx.datetime.DateTimeUnit.DAY) == day }?.first ?: day.short()

private const val ROW_FACTS = 2

private enum class RowFact { DEADLINE, PICKED, PLANNED, TIME, STEPS, LIST, MINUTES, REPEATS, REMINDER, FROM_BASE }

internal fun rowMeta(t: Task, day: LocalDate?, today: LocalDate, list: String? = null, repeats: String? = null, picked: Boolean = false): String {
    val facts = buildList {
        if (list != null) add(RowFact.LIST to list)
        fun dayWord(d: LocalDate, today: LocalDate) = app.pokeplan.ui.plan.dayWord(d, today).let { if (it == "Today" || it == "Tomorrow") it.lowercase() else it }
        if (t.isOpen) {
            t.planned?.takeIf { it != day }?.let { add(RowFact.PLANNED to "planned " + dayWord(it, today)) }
            t.plannedTime?.let { add(RowFact.TIME to clock(it)) }
            when {
                t.focusedMinutes > 0 && t.estimateMinutes != null -> add(RowFact.MINUTES to "focused ${t.focusedMinutes} of ${t.estimateMinutes} min")
                t.focusedMinutes > 0 -> add(RowFact.MINUTES to "focused ${t.focusedMinutes} min")
                else -> t.estimateMinutes?.let { add(RowFact.MINUTES to "$it min") }
            }
            t.due?.let { d ->
                val at = d.time.takeIf { it != LocalTime(23, 59) }?.let(::clock)
                add(RowFact.DEADLINE to listOfNotNull("deadline", d.date.takeIf { it != day }?.let { dayWord(it, today) }, at).joinToString(" "))
            }
            if (t.reminders.isNotEmpty() || t.nudge != null) add(RowFact.REMINDER to "reminder")
            if (t.ownedElsewhere) add(RowFact.FROM_BASE to "from Base")
            if (t.subtasks.isNotEmpty()) add(RowFact.STEPS to "${t.subtasks.count { it.done }} of ${t.subtasks.size} steps")
            if (repeats != null) add(RowFact.REPEATS to repeats)
            if (picked) add(RowFact.PICKED to "picked for you: +10% candies")
        }
    }
    val kept = facts.map { it.first }.sorted().take(ROW_FACTS).toSet()
    return facts.filter { it.first in kept }.joinToString(", ") { it.second }.replaceFirstChar { it.uppercase() }
}

@Composable
internal fun DeadlineField(model: AppModel, task: Task) {
    val store = model.store
    PixelDateTimeField(
        task.due?.date, task.due?.time?.takeIf { it != LocalTime(23, 59) }, store.today, Pixel.Tone,
        { d, t -> store.updateTask(task.copy(due = d?.let { LocalDateTime(it, t ?: LocalTime(23, 59)) })) },
        noDayLabel = "No deadline", timeNoneLabel = "End of day (23:59)", timePresets = TIME_PRESETS,
        dayPresets = PlanDays.presets(store.today), pickLabel = "Pick a day",
    )
}

@Composable
internal fun PlannedTime(model: AppModel, task: Task) {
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
            noDayLabel = "No reminder", timeNoneLabel = app.pokeplan.ui.AppFormats.time(Reminders.DEFAULT_TIME), timePresets = TIME_PRESETS,
            dayPresets = PlanDays.presets(store.today), pickLabel = "Pick a day",
        )
        if (!store.data.settings.reminders) Text("Task reminders are off in Me, Notifications.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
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
    if (!model.store.data.settings.reminders) Text("Task reminders are off in Me, Notifications.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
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
