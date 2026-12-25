package app.pokeplan.ui.plan

import app.pokeplan.plan.TaskList
import app.pokeplan.app.plan.addList
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import app.pokeplan.plan.MonthlyRule
import app.pokeplan.plan.PlanDays
import app.pokeplan.plan.QuickAdd
import app.pokeplan.plan.Rank
import app.pokeplan.plan.Repeat
import app.pokeplan.plan.words
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.title
import app.pokeplan.ui.titleCased
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import app.pokeplan.app.plan.addTask
import app.pokeplan.app.plan.deleteTaskTemplate
import app.pokeplan.app.plan.listNamed
import app.pokeplan.app.plan.makeRepeating
import app.pokeplan.app.plan.useTaskTemplate
import app.pokeplan.app.plan.activeLists

private enum class QuickPanel(val label: String) { DATE("Date"), REPEAT("Repeat"), LIST("List"), MORE("More") }

@Composable
internal fun QuickAddBox(model: AppModel, addTo: AddTo, listId: String? = null, titled: Boolean = false, footer: (@Composable () -> Unit)? = null, templatesOpen: Boolean = false, optionsOpen: Boolean = false, boxed: Boolean = true, onAdded: () -> Unit = {}) {
    val draftKey = "$addTo:${listId.orEmpty()}"
    var text by rememberSaveable(draftKey) { mutableStateOf(model.quickAddDrafts[draftKey].orEmpty()) }
    LaunchedEffect(text) { if (text.isEmpty()) model.quickAddDrafts.remove(draftKey) else model.quickAddDrafts[draftKey] = text }
    var rank by remember { mutableStateOf(Rank.C) }
    var day by remember { mutableStateOf<LocalDate?>(null) }
    var noDate by remember { mutableStateOf(false) }
    var evening by remember { mutableStateOf(false) }
    var repeat by remember { mutableStateOf<Repeat?>(null) }
    var repeatAnchor by remember { mutableStateOf<LocalDate?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(model.addTaskRequested) {
        if (model.addTaskRequested) {
            focus.requestFocus()
            model.addTaskRequested = false
        }
    }
    var panel by rememberSaveable { mutableStateOf(if (optionsOpen || templatesOpen) QuickPanel.MORE else null) }
    var chosenList by remember { mutableStateOf<String?>(null) }
    val today = model.store.today
    fun add() {
        if (text.isNotBlank()) {
            val parsed = QuickAdd.parse(text, model.store.today)
            val planned: LocalDate? = when {
                noDate -> null
                evening -> model.store.today
                day != null -> day
                else -> parsed.planned ?: if (parsed.due == null && addTo == AddTo.TODAY) model.store.today else null
            }
            val made = model.store.addTask(
                title = parsed.title.ifBlank { text.trim() }, rank = parsed.rank ?: rank,
                planned = planned, due = parsed.due, estimateMinutes = parsed.estimateMinutes,
                listId = chosenList ?: listId ?: parsed.listName?.let { model.store.listNamed(it)?.id },
                plannedTime = if (evening) null else parsed.plannedTime, evening = evening || (day == null && parsed.evening),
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
            text = ""; day = null; noDate = false; evening = false; panel = null; repeat = null; repeatAnchor = null; chosenList = null
            model.quickAddDrafts.remove(draftKey)
            onAdded()
        }
    }
    val lists = model.store.activeLists
    val parsed = QuickAdd.parse(text, today)
    val understood = understoodLine(model, parsed, day, noDate, evening, chosenList ?: listId, repeat)
    val marks = QuickAdd.marks(text, today)
    val whenTint = ModuleAccent.PLAN.accent.copy(alpha = 0.25f)
    val listTint = Pixel.InkSoft.copy(alpha = 0.25f)
    val marked = remember(marks, whenTint, listTint) {
        VisualTransformation { typed ->
            TransformedText(
                buildAnnotatedString {
                    append(typed)
                    marks.filter { it.until <= typed.length }.forEach { m ->
                        addStyle(SpanStyle(background = if (m.kind == QuickAdd.Kind.WHEN) whenTint else listTint), m.from, m.until)
                    }
                },
                OffsetMapping.Identity,
            )
        }
    }
    val body: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            if (titled) PixelTitle("Quick actions")
            PixelField(
                text, { text = it }, Modifier.fillMaxWidth().focusRequester(focus), singleLine = true,
                placeholder = "Add a task (date, #list)", visualTransformation = marked,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
            )
            if (understood.isNotEmpty()) Text(understood, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                QuickPanel.entries.forEach { p ->
                    val set = when (p) {
                        QuickPanel.DATE -> day != null || noDate || evening
                        QuickPanel.REPEAT -> repeat != null
                        QuickPanel.LIST -> chosenList != null
                        QuickPanel.MORE -> rank != Rank.C
                    }
                    TabButton(p.label, set || panel == p, { panel = if (panel == p) null else p }, Modifier.weight(1f), role = Role.Checkbox, horizontal = Spacing.XS)
                }
            }
            when (panel) {
                QuickPanel.DATE -> PixelDateField(
                    day, today, Pixel.Tone,
                    { picked ->
                        day = if (picked == day && !evening) null else picked
                        if (picked == null) { day = null; noDate = !noDate } else noDate = false
                        evening = false
                    },
                    presets = PlanDays.presets(today), noneLabel = "No date", noneSelected = noDate, pickLabel = "Pick a day",
                    weekStart = model.store.data.settings.weekStart,
                    onEvening = { evening = !evening; day = if (evening) today else null; noDate = false }, evening = evening,
                )
                QuickPanel.REPEAT -> RepeatEditor(repeat, day ?: today, model.store.data.settings.weekStart, model.store, { repeatAnchor = null }) { r ->
                    val before = repeat
                    if (RepeatKind.of(r) != RepeatKind.of(before)) repeatAnchor = day ?: today
                    else if (r is Repeat.Monthly && before is Repeat.Monthly && r.rule != before.rule) repeatAnchor = null
                    repeat = r
                }
                QuickPanel.LIST -> Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    if (lists.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        (listOf<Pair<String?, String>>(null to "No list") + lists.map { it.id to it.name }).forEach { (id, name) ->
                            TabButton(name, (chosenList ?: listId) == id, { chosenList = id }, role = Role.RadioButton)
                        }
                    }
                    NewListRow(model) { chosenList = it }
                }
                QuickPanel.MORE -> {
                    DifficultyPicker(rank) { rank = it }
                    if (model.data.taskTemplates.isNotEmpty()) {
                        FieldLabel("Templates")
                    var deleting by remember { mutableStateOf<String?>(null) }
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        model.data.taskTemplates.forEach { tpl ->
                            if (deleting == tpl.id) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                app.pokeplan.ui.screens.Confirm("Delete ${tpl.name}?", "Delete", "Keep it", { model.store.deleteTaskTemplate(tpl.id); deleting = null }, { deleting = null })
                            } else Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                                PixelButton(tpl.name, {
                                    val planned = if (noDate) null else day ?: if (addTo == AddTo.TODAY) model.store.today else null
                                    val made = model.store.useTaskTemplate(tpl.id, planned)
                                    if (made != null) { model.say("Added ${tpl.name}"); panel = null; onAdded() }
                                }, Modifier.weight(1f), Pixel.Tone, compact = true)
                                PixelIconButton("trash", "Delete template ${tpl.name}", { deleting = tpl.id }, Pixel.InkSoft)
                            }
                        }
                    }
                    }
                }
                null -> {}
            }
            PixelButton("Add", ::add, Modifier.fillMaxWidth(), ModuleAccent.PLAN.accent, enabled = text.isNotBlank(), main = true)
            if (footer != null) {
                HorizontalDivider(Modifier.padding(top = Spacing.S), color = Pixel.Border)
                footer()
            }
        }
    }
    if (boxed) TextBox { body() } else body()
}

private fun understoodLine(model: AppModel, parsed: QuickAdd.Result, day: LocalDate?, noDate: Boolean, evening: Boolean, listId: String?, repeat: Repeat?): String {
    val today = model.store.today
    fun words(d: LocalDate) = when (d) {
        today -> "Today"
        today.plus(DatePeriod(days = 1)) -> "Tomorrow"
        else -> app.pokeplan.ui.AppFormats.dateShort(d)
    }
    val parts = buildList {
        val on = if (evening) today else day ?: parsed.planned
        when {
            noDate -> add("No date")
            evening || (day == null && parsed.evening && on == today) -> add("This evening")
            on != null -> add(words(on))
        }
        if (!noDate && !evening) parsed.plannedTime?.let { add(clock(it)) }
        parsed.due?.let { add("due ${words(it.date)} ${clock(it.time)}") }
        val filed = listId?.let { id -> model.data.lists.firstOrNull { it.id == id }?.name }
        val named = parsed.listName
        when {
            filed != null -> add("list $filed")
            named != null -> add(model.store.listNamed(named)?.let { "list ${it.name}" } ?: "no list called $named")
        }
        parsed.rank?.let { add("difficulty ${it.letter}") }
        parsed.estimateMinutes?.let { add(if (it % 60 == 0) "${it / 60} h" else if (it > 60) "${it / 60} h ${it % 60} min" else "$it min") }
        repeat?.let { add("repeats ${it.words(day ?: parsed.planned ?: today, app.pokeplan.ui.AppFormats.weekStart)}") }
    }
    return parts.joinToString(", ").replaceFirstChar { it.uppercase() }
}

@Composable
internal fun NewListRow(model: AppModel, onMade: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    fun add() {
        val made = model.store.addList(name) ?: return
        name = ""
        onMade(made.id)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
        PixelField(
            name, { name = it.take(TaskList.MAX_NAME) }, Modifier.weight(1f), label = "New list", singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { add() }),
        )
        PixelButton("Add", ::add, color = Pixel.InkSoft, enabled = name.isNotBlank(), compact = true)
    }
}

