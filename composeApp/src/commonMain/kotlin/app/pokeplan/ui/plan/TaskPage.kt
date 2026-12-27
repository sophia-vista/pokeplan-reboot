package app.pokeplan.ui.plan

import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.screens.SwipeRow
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.theme.GlyphKey
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.pokeplan.app.GameStore
import app.pokeplan.plan.Rank
import app.pokeplan.plan.Reminders
import app.pokeplan.plan.PlanDays
import app.pokeplan.plan.Task
import app.pokeplan.plan.TaskRules
import app.pokeplan.plan.TaskState
import app.pokeplan.plan.instanceDay
import app.pokeplan.plan.movedOccurrence
import app.pokeplan.plan.words
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.plan.notes.MenuLine
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.PixelDurationField
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.PageTabs
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TickButton
import app.pokeplan.ui.theme.focusRing
import app.pokeplan.ui.theme.title
import kotlinx.datetime.LocalTime
import app.pokeplan.app.plan.addSubtask
import app.pokeplan.app.plan.applyToFutureRepeats
import app.pokeplan.app.plan.archiveTasks
import app.pokeplan.app.plan.canMakeEvent
import app.pokeplan.app.plan.canMoveTask
import app.pokeplan.app.plan.completeSubtask
import app.pokeplan.app.plan.deleteTask
import app.pokeplan.app.plan.duplicateTask
import app.pokeplan.app.plan.makeEvent
import app.pokeplan.app.plan.moveTaskInList
import app.pokeplan.app.plan.moveToList
import app.pokeplan.app.plan.removeSubtask
import app.pokeplan.app.plan.renameSubtask
import app.pokeplan.app.plan.reopenSubtask
import app.pokeplan.app.plan.restoreSubtasks
import app.pokeplan.app.plan.saveTaskTemplate
import app.pokeplan.app.plan.seriesOf
import app.pokeplan.app.plan.unarchiveTasks
import app.pokeplan.app.plan.undoMakeEvent
import app.pokeplan.app.plan.updateTask
import app.pokeplan.app.plan.wontDo
import app.pokeplan.app.plan.activeLists
import app.pokeplan.app.plan.reopen

internal enum class TaskSetting(val label: String) {
    PLANNED("Planned"), DEADLINE("Deadline"), REMINDER("Reminder"), REPEAT("Repeat"), LIST("List"),
    TIME("Time needed"), DIFFICULTY("Difficulty"),
}

private enum class TaskTab { TASK, STEPS, DETAILS }

private val TaskRowSettings = listOf(TaskSetting.PLANNED, TaskSetting.DEADLINE, TaskSetting.LIST)
private val RowLabelWidth = 100.dp
private val RowValueMinWidth = 140.dp

@Composable
internal fun TaskPage(model: AppModel, id: String, onFocus: ((Task) -> Unit)?, startEditing: TaskSetting? = null, startMore: Boolean = false) =
    app.pokeplan.ui.theme.ModuleTone(ModuleAccent.PLAN) {
        val task = model.data.tasks.firstOrNull { it.id == id && it.state != TaskState.DELETED }
        if (task == null) LaunchedEffect(id) { model.closeTask() }
        else TaskPageBody(model, task, onFocus, startEditing, startMore)
    }

@Composable
private fun TaskPageBody(model: AppModel, task: Task, onFocus: ((Task) -> Unit)?, startEditing: TaskSetting?, startMore: Boolean) {
    val store = model.store
    var editing by rememberSaveable(task.id) { mutableStateOf(startEditing) }
    var more by rememberSaveable(task.id) { mutableStateOf(startMore) }
    val open = task.state == TaskState.OPEN
    var chosen by rememberSaveable(task.id) { mutableStateOf(TaskTab.TASK) }
    var newStep by rememberSaveable(task.id) { mutableStateOf("") }
    if (open && editing == TaskSetting.REPEAT) {
        RepeatPage(model, task) { editing = null }
        return
    }
    val tabs = listOfNotNull(TaskTab.TASK, TaskTab.STEPS.takeIf { open || task.subtasks.isNotEmpty() }, TaskTab.DETAILS.takeIf { open })
    val tab = chosen.takeIf { it in tabs } ?: TaskTab.TASK
    SectionScaffold(
        "Task", null, onBack = model::closeTask, color = ModuleAccent.PLAN.header,
        trailing = { GlyphKey("more-horizontal", "More", { more = true }) },
        foot = when {
            task.state == TaskState.ARCHIVED -> ({ PixelButton("Restore", { store.unarchiveTasks(setOf(task.id)) }, Modifier.weight(1f), ModuleAccent.PLAN.accent, main = true) })
            !open -> ({ PixelButton("Reopen", { store.reopen(task.id) }, Modifier.weight(1f), ModuleAccent.PLAN.accent, main = true) })
            onFocus != null -> ({ PixelButton("Focus on this", { onFocus(task) }, Modifier.weight(1f), ModuleAccent.PLAN.accent, main = true) })
            else -> null
        },
    ) {
        UpTo(model::closeTask)
        TitleAndNote(model, task) { note ->
            if (tabs.size > 1) PageTabs(tabs, tab, { t ->
                when (t) {
                    TaskTab.TASK -> "Task"
                    TaskTab.STEPS -> if (task.subtasks.isEmpty()) "Steps" else "Steps ${task.subtasks.count { it.done }}/${task.subtasks.size}"
                    TaskTab.DETAILS -> "Details"
                }
            }) { chosen = it }
            when (tab) {
                TaskTab.TASK -> {
                    note()
                    if (task.ownedElsewhere) Text("From Base", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    if (open) TaskRows(model, task) { editing = it }
                }
                TaskTab.STEPS -> Steps(model, task, newStep) { newStep = it }
                TaskTab.DETAILS -> DetailRows(model, task) { editing = it }
            }
        }
    }
    editing?.takeIf { open }?.let { setting ->
        NavSheet(setting.label, { editing = null }) { SettingEditor(model, task, setting) }
    }
    if (more) NavSheet("More", { more = false }) { MoreActions(model, task) { more = false } }
}

@Composable
internal fun PlainField(
    value: String, onChange: (String) -> Unit, hint: String, style: TextStyle, modifier: Modifier = Modifier,
    enabled: Boolean = true, singleLine: Boolean = false, onDone: (() -> Unit)? = null,
) {
    BasicTextField(
        value, onChange, modifier.defaultMinSize(minHeight = Spacing.Target).padding(vertical = Spacing.M).semantics { contentDescription = hint },
        enabled = enabled, singleLine = singleLine, textStyle = style.copy(color = Pixel.Ink), cursorBrush = SolidColor(Pixel.Ink),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = if (onDone != null) ImeAction.Done else ImeAction.Default),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        decorationBox = { inner -> Box(contentAlignment = Alignment.CenterStart) { if (value.isEmpty()) Text(hint, style = style, color = Pixel.InkSoft); inner() } },
    )
}

@Composable
private fun FlatField(
    value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge, singleLine: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    BasicTextField(
        value, onChange,
        modifier.defaultMinSize(minHeight = Spacing.Target).clip(PixelShape).background(Pixel.Ink.copy(alpha = 0.08f)).focusRing(PixelShape)
            .semantics { contentDescription = hint },
        singleLine = singleLine, textStyle = style.copy(color = Pixel.Ink), cursorBrush = SolidColor(Pixel.Blue),
        keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
        decorationBox = { inner ->
            Box(Modifier.defaultMinSize(minHeight = Spacing.Target).padding(horizontal = Spacing.M, vertical = Spacing.S), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(hint, style = style, color = Pixel.InkSoft)
                inner()
            }
        },
    )
}

@Composable
private fun TitleAndNote(model: AppModel, task: Task, content: @Composable (note: @Composable () -> Unit) -> Unit) {
    val store = model.store
    val open = task.state == TaskState.OPEN
    var title by rememberSaveable(task.id) { mutableStateOf(task.title) }
    var notes by rememberSaveable(task.id) { mutableStateOf(task.notes) }
    var saved by remember(task.id) { mutableStateOf(false) }
    val commit by rememberUpdatedState {
        val live = store.data.tasks.firstOrNull { it.id == task.id }
        if (live == null || live.state != TaskState.OPEN) false
        else {
            val next = live.copy(title = title.trim().ifEmpty { live.title }, notes = notes.trim())
            if (next != live) store.updateTask(next)
            next != live
        }
    }
    LaunchedEffect(title, notes) {
        saved = false
        kotlinx.coroutines.delay(600)
        if (commit()) {
            saved = true
            kotlinx.coroutines.delay(1_500)
            saved = false
        }
    }
    DisposableEffect(task.id) { onDispose { commit() } }
    val note: @Composable () -> Unit = {
        if (open) FlatField(notes, { notes = it }, "Add a note", Modifier.fillMaxWidth())
        else if (task.notes.isNotBlank()) Column {
            Rule()
            PlainField(notes, {}, "Add a note", MaterialTheme.typography.bodyLarge, Modifier.fillMaxWidth(), enabled = false)
            Rule()
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (open || task.subtasks.isNotEmpty()) Spacing.L else Spacing.S)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TaskCheck(model, task, Modifier.bleedStart(Spacing.M)) { commit() }
            if (open) FlatField(title, { title = it.replace("\n", " ") }, "Title", Modifier.weight(1f), MaterialTheme.typography.titleMedium)
            else PlainField(title, {}, "Title", MaterialTheme.typography.titleMedium, Modifier.weight(1f), enabled = false)
        }
        content(note)
        if (saved) Text("Saved", style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft)
    }
}

internal fun settingValue(model: AppModel, task: Task, setting: TaskSetting): String {
    val store = model.store
    return when (setting) {
        TaskSetting.PLANNED -> listOfNotNull(task.planned?.let { if (task.evening && it == store.today) "This evening" else dayWord(it, store.today) }, task.plannedTime?.let(::clock)).joinToString(", ").ifEmpty { "No date" }
        TaskSetting.DEADLINE -> task.due?.let { d -> listOfNotNull(dayWord(d.date, store.today), d.time.takeIf { it != LocalTime(23, 59) }?.let(::clock)).joinToString(", ") } ?: "None"
        TaskSetting.REMINDER -> listOfNotNull(
            if (Reminders.baseTime(task) != null) task.reminders.joinToString(", ") { it.label }.ifEmpty { null }
            else task.nudge?.let { dayWord(it.date, store.today) + ", " + clock(it.time) },
            model.placesData.reminder(task.id, true)?.let { "at ${it.name}" },
            model.placesData.reminder(task.id, false)?.let { "leaving ${it.name}" },
        ).joinToString(", ").ifEmpty { "None" }
        TaskSetting.REPEAT -> store.seriesOf(task)?.recurrence?.let { it.repeat.words(it.start, app.pokeplan.ui.AppFormats.weekStart).replaceFirstChar { c -> c.uppercase() } } ?: "Never"
        TaskSetting.LIST -> task.listId?.let { id -> model.data.lists.firstOrNull { it.id == id }?.name } ?: "No list"
        TaskSetting.TIME -> listOfNotNull(task.estimateMinutes?.let { "$it min" }, task.focusedMinutes.takeIf { it > 0 }?.let { "focused $it min" })
            .joinToString(", ").ifEmpty { "Not set" }
        TaskSetting.DIFFICULTY -> "${task.rank.letter}, ${task.rank.title}"
    }
}

private fun isSet(model: AppModel, task: Task, setting: TaskSetting): Boolean = when (setting) {
    TaskSetting.PLANNED -> task.planned != null || task.plannedTime != null || task.movedOccurrence
    TaskSetting.DEADLINE -> task.due != null
    TaskSetting.REMINDER -> settingValue(model, task, setting) != "None"
    TaskSetting.REPEAT -> model.store.seriesOf(task)?.recurrence != null
    TaskSetting.LIST -> task.listId != null
    TaskSetting.TIME -> task.estimateMinutes != null || task.focusedMinutes > 0
    TaskSetting.DIFFICULTY -> task.rank != Rank.C
}

@Composable
private fun TaskRow(label: String, value: String, onClick: () -> Unit, placeholder: String = "") {
    val shown = value.ifEmpty { placeholder }
    val labelWidth = RowLabelWidth * LocalDensity.current.fontScale
    BoxWithConstraints(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).focusRing(PixelShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "$label, $shown" }
            .padding(vertical = Spacing.S),
        contentAlignment = Alignment.CenterStart,
    ) {
        val labelText: @Composable (Modifier) -> Unit = {
            Text(label, it.clearAndSetSemantics {}, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        val valueText: @Composable (Modifier) -> Unit = {
            Text(shown, it.clearAndSetSemantics {}, style = MaterialTheme.typography.bodyLarge, color = if (value.isEmpty()) Pixel.InkSoft else Pixel.Ink)
        }
        if (maxWidth - labelWidth < RowValueMinWidth) Column { labelText(Modifier); valueText(Modifier) }
        else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            labelText(Modifier.width(labelWidth))
            valueText(Modifier.weight(1f))
        }
    }
}

@Composable
private fun TaskRows(model: AppModel, task: Task, edit: (TaskSetting) -> Unit) {
    Column {
        TaskRowSettings.forEach { s ->
            TaskRow(s.label, settingValue(model, task, s), { edit(s) })
            if (s == TaskSetting.PLANNED) task.instanceDay()?.takeIf { task.movedOccurrence }?.let { from ->
                Text("Moved from ${from.short()}: this one only.", Modifier.padding(vertical = Spacing.S), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
    }
}

@Composable
private fun DetailRows(model: AppModel, task: Task, edit: (TaskSetting) -> Unit) {
    val (set, unset) = (TaskSetting.entries - TaskRowSettings.toSet()).partition { isSet(model, task, it) }
    var adding by remember(task.id) { mutableStateOf(false) }
    Column {
        set.forEach { s -> TaskRow(s.label, settingValue(model, task, s), { edit(s) }) }
        if (unset.isNotEmpty()) TaskRow("Add", "", { adding = true }, placeholder = unset.joinToString(", ") { it.label })
    }
    if (adding) NavSheet("Add", { adding = false }) {
        unset.forEach { s -> MenuLine(s.label, glyph = "plus") { adding = false; edit(s) } }
    }
}

@Composable
private fun SettingEditor(model: AppModel, task: Task, setting: TaskSetting) {
    val store = model.store
    when (setting) {
        TaskSetting.PLANNED -> {
            PixelDateField(
                task.planned, store.today, Pixel.Tone,
                { day -> store.updateTask(task.copy(planned = day, plannedTime = if (day == null) null else task.plannedTime, evening = false)) },
                onEvening = { store.updateTask(task.copy(planned = store.today, plannedTime = null, evening = true)) }, evening = task.evening,
                presets = PlanDays.presets(store.today), noneLabel = "No date", pickLabel = "Pick a day",
                weekStart = store.data.settings.weekStart,
            )
            FieldLabel("Time")
            PlannedTime(model, task)
        }
        TaskSetting.DEADLINE -> DeadlineField(model, task)
        TaskSetting.REMINDER -> Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) { RemindMe(model, task); PlaceReminderLines(model, task) }
        TaskSetting.REPEAT -> {}
        TaskSetting.LIST -> Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelDropdown(
                listOf<String?>(null) + store.activeLists.map { it.id }, task.listId,
                { id -> if (id == null) "No list" else store.activeLists.firstOrNull { it.id == id }?.name ?: "" },
                { store.moveToList(task.id, it) }, Modifier.fillMaxWidth(),
            )
            NewListRow(model) { store.moveToList(task.id, it) }
        }
        TaskSetting.TIME -> PixelDurationField(
            task.estimateMinutes, { store.updateTask(task.copy(estimateMinutes = it?.takeIf { m -> m > 0 })) }, Pixel.Tone,
            noneLabel = "No estimate", presets = listOf(15, 30, 45, 60, 90),
        )
        TaskSetting.DIFFICULTY -> DifficultyPicker(task.rank) { store.updateTask(task.copy(rank = it)) }
    }
}

@Composable
private fun Steps(model: AppModel, task: Task, step: String, onStep: (String) -> Unit) {
    val store = model.store
    val open = task.state == TaskState.OPEN
    var editing by remember(task.id) { mutableStateOf<String?>(null) }
    if (task.subtasks.isNotEmpty()) Column {
        task.subtasks.forEach { sub ->
            fun remove() {
                val before = task.subtasks
                store.removeSubtask(task.id, sub.id)
                if (editing == sub.id) editing = null
                model.offerUndo("Removed: ${sub.title}") { store.restoreSubtasks(task.id, before) }
            }
            val line: @Composable () -> Unit = {
                Row(
                    Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
                ) {
                    TickButton(
                        if (sub.done) "Untick step: ${sub.title}" else "Step done: ${sub.title}",
                        { if (sub.done) store.reopenSubtask(task.id, sub.id) else store.completeSubtask(task.id, sub.id) },
                        Pixel.Green, done = sub.done, enabled = open, modifier = Modifier.bleedStart(Spacing.M),
                    )
                    Text(
                        sub.title,
                        Modifier.weight(1f).offset(x = -Spacing.M)
                            .then(if (open) Modifier.clickable(role = Role.Button, onClickLabel = "Edit step") { editing = sub.id } else Modifier)
                            .padding(vertical = Spacing.M),
                        style = MaterialTheme.typography.bodyLarge, color = if (sub.done) Pixel.InkSoft else Pixel.Ink,
                    )
                }
            }
            if (editing == sub.id && open) {
                var text by remember(sub.id) { mutableStateOf(sub.title) }
                Row(Modifier.padding(vertical = Spacing.S), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    FlatField(text, { text = it }, "Step", Modifier.weight(1f), singleLine = true)
                    PixelIconButton("check", "Save step", { store.renameSubtask(task.id, sub.id, text); editing = null }, Pixel.Green, enabled = text.isNotBlank())
                    PixelIconButton("trash", "Remove step", { remove() }, Pixel.InkSoft)
                }
            } else androidx.compose.runtime.key(sub.id) {
                if (open) SwipeRow({ remove() }, "Remove step", model.stillMotion()) { line() }
                else line()
            }
            Rule()
        }
    }
    if (open && task.subtasks.size < GameStore.MAX_SUBTASKS) {
        fun add() { if (step.isNotBlank()) { store.addSubtask(task.id, step); onStep("") } }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            FlatField(
                step, onStep, "Add a step", Modifier.weight(1f), singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
            )
            if (step.isNotBlank()) PixelIconButton("plus", "Add step", ::add, Pixel.InkSoft)
        }
    }
}

internal fun deleteTaskWithUndo(model: AppModel, task: Task) {
    model.store.deleteTask(task.id)
    model.deletedTask = task
}

@Composable
private fun MoreActions(model: AppModel, task: Task, close: () -> Unit) {
    val store = model.store
    @Composable
    fun Action(label: String, glyph: String, enabled: Boolean = true, tint: Color = Pixel.Ink, onClick: () -> Unit) =
        MenuLine(label, glyph = glyph, tint = tint, enabled = enabled, onClick = onClick)
    fun leave() { close(); model.closeTask() }
    val open = task.state == TaskState.OPEN
    Column {
        if (open && TaskRules.canArchive(task)) Action("Archive", "layout") {
            store.archiveTasks(setOf(task.id)); leave()
            model.offerUndo("Archived: ${task.title}") { store.unarchiveTasks(setOf(task.id)) }
        }
        if (task.link == null) {
            Action("Duplicate", "copy") { if (store.duplicateTask(task.id) != null) model.say("Copy added."); close() }
            if (open) Action("Save as template", "download") { if (store.saveTaskTemplate(task.id) != null) model.say("Template saved."); close() }
        }
        if (store.canMakeEvent(task)) Action("Make an event", "calendar") {
            val event = store.makeEvent(task.id)
            if (event != null) { leave(); model.offerUndo("Made an event: ${task.title}") { store.undoMakeEvent(event.id, task.id) } }
        }
        if (open && model.openTaskReorder) {
            Action("Move up", "arrow-up", store.canMoveTask(task.id, -1)) { store.moveTaskInList(task.id, -1) }
            Action("Move down", "arrow-down", store.canMoveTask(task.id, +1)) { store.moveTaskInList(task.id, +1) }
        }
        if (open) Action("Won't do", "minus") {
            store.wontDo(task.id); leave()
            model.offerUndo("Won't do: ${task.title}") { store.reopen(task.id) }
        }
        store.seriesOf(task)?.recurrence?.let { rec ->
            KeepRepeat(store, rec.repeat, rec.start)
            if (open && task.link == null) {
                Action("Use this for future repeats", "repeat") { if (store.applyToFutureRepeats(task.id)) model.say("Later repeats now match this one."); close() }
                Text("Copies the title, notes, steps, list, time and the rest to the later repeats you haven't touched. Done ones stay as they were.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
        Action("Delete", "trash", tint = Pixel.Danger) { deleteTaskWithUndo(model, task); leave() }
    }
}
