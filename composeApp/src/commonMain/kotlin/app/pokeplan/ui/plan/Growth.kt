package app.pokeplan.ui.plan

import app.pokeplan.integrations.RecordRef
import app.pokeplan.ui.integrations.goalMemoryPreset
import app.pokeplan.ui.integrations.startMemory
import app.pokeplan.ui.integrations.canStart
import app.pokeplan.kit.plural
import app.pokeplan.ui.screens.FormBox
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.theme.TickButton
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Spacing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import app.pokeplan.ui.theme.FieldLabel
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.roundToInt
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.BadgeImage
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.plan.PlanInsights
import app.pokeplan.plan.Goal
import app.pokeplan.plan.GoalRules
import app.pokeplan.plan.PlanGoalStatus
import app.pokeplan.plan.TaskState
import androidx.compose.runtime.mutableStateMapOf
import app.pokeplan.plan.Reviews
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.TextBox
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.semantics.heading
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.pokemon.pct
import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.TaskTitleLine
import app.pokeplan.ui.screens.dayMonth
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.short

private val growthRanges = listOf(7, 30, 90)

@Composable
internal fun GrowthView(model: AppModel) {
    var days by remember { mutableStateOf(7) }
    val wheel = model.store.wheel(days)
    val trend = model.store.trend(6)

    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        growthRanges.forEach { d -> TabButton("$d days", d == days, { days = d }, Modifier.weight(1f), role = androidx.compose.ui.semantics.Role.RadioButton) }
    }
    Accordion("Where your effort went", startOpen = true) {
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            val lists = model.data.lists
            val busy = wheel.lists.filter { wheel.score(it) > 0 }.sortedByDescending { wheel.score(it) }
            fun nameOf(id: String?) = lists.firstOrNull { it.id == id }?.name ?: "No list"
            fun colorOf(id: String?) = lists.firstOrNull { it.id == id }?.let { Color(it.color) } ?: Pixel.Gray
            if (busy.isEmpty()) Text("Nothing finished in the last $days days yet.", style = MaterialTheme.typography.bodyLarge) // copy-ok: result
            busy.forEach { c ->
                val tasks = wheel.tasksDone[c] ?: 0
                val minutes = wheel.focusMinutes[c] ?: 0
                val share = (wheel.share(c) * 100).roundToInt()
                Column(Modifier.semantics(mergeDescendants = true) {
                    contentDescription = "${nameOf(c)}: ${plural(tasks, "task")}, $minutes minutes focused, $share percent of your effort"
                }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        Text(nameOf(c), Modifier.width(84.dp), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Box(Modifier.weight(1f)) { PixelBar(wheel.share(c).toFloat(), color = colorOf(c)) }
                        Text("$share%", Modifier.width(44.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("${plural(tasks, "task")}, $minutes min", Modifier.padding(start = 92.dp), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft)
                }
            }
        }
    }
    }
    PlanInsights.estimateAccuracy(model.data.tasks)?.let { acc ->
        Accordion("Your estimates") {
        TextBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                val pct = (acc.averageRatio * 100).roundToInt()
                Text(
                    when (acc.bias) {
                        PlanInsights.Bias.UNDERESTIMATES -> "Tasks take longer: about $pct% of what you guess" // copy-ok: result
                        PlanInsights.Bias.OVERESTIMATES -> "Tasks take less: about $pct% of what you guess" // copy-ok: result
                        PlanInsights.Bias.ABOUT_RIGHT -> "Your guesses are about right ($pct% of the estimate)." // copy-ok: result
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
    }
    Accordion("Week by week") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            WeekBars(
                "Tasks finished per week",
                trend, { it.tasksDone }, { it.toString() }, Pixel.Tone,
            )
            WeekBars(
                "Focus per week",
                trend, { it.focusMinutes }, { if (it >= 60) "${it / 60}h ${it % 60}m" else "${it}m" }, Pixel.Tone,
            )
        }
    }
    GoalsSummary(model)
}

@Composable
private fun WeekBars(
    title: String, weeks: List<PlanInsights.WeekPoint>, value: (PlanInsights.WeekPoint) -> Int, label: (Int) -> String, color: Color,
) {
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            val max = (weeks.maxOfOrNull(value) ?: 0).coerceAtLeast(1)
            Row(Modifier.fillMaxWidth().height(130.dp), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
                weeks.forEachIndexed { i, w ->
                    val v = value(w)
                    val week = if (i == weeks.lastIndex) "this week" else "week of ${w.weekStart.dayMonth()}"
                    Column(
                        Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = "$title, $week: ${label(v)}" },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(label(v), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        Box(Modifier.fillMaxWidth().height((80 * v / max + 4).dp).background(color, PixelShape))
                        Text(if (i == weeks.lastIndex) "now" else w.weekStart.dayMonth(), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalsSummary(model: AppModel) {
    val goals = model.data.goals
    if (goals.isEmpty()) return
    val live = GoalRules.inProgress(goals)
    if (live.isEmpty()) return
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("Goal progress")
            live.take(5).forEach { g ->
                val pct = (GoalRules.progress(g, model.data.tasks) * 100).roundToInt()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Text(g.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                    Box(Modifier.width(96.dp)) { PixelBar(pct / 100f, color = Pixel.Tone) }
                    Text("$pct%", Modifier.width(44.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GoalsView(model: AppModel) {
    val store = model.store
    var title by rememberSaveable { mutableStateOf("") }
    var more by rememberSaveable { mutableStateOf(false) }
    var targetDate by remember { mutableStateOf<LocalDate?>(null) }
    fun add() {
        if (title.isBlank()) return
        store.addGoal(title, targetDate)
        title = ""; more = false; targetDate = null
    }
    val (done, notDone) = model.data.goals.partition { it.completedAtMillis != null }
    val (archived, open) = notDone.partition { it.status == PlanGoalStatus.ARCHIVED }
    app.pokeplan.ui.screens.SectionGroup {
    FormBox {
        FormStack {
            PixelField(
                title, { title = it }, Modifier.fillMaxWidth(), singleLine = true,
                label = "Goal", placeholder = "e.g. Learn guitar",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
            )
            FormDisclosure("Additional details", more, { more = !more }) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    FieldLabel("Target date")
                    PixelDateField(
                        targetDate, store.today, Pixel.Tone, { targetDate = it },
                        presets = listOf("In a month" to 30, "In 3 months" to 91, "In 6 months" to 182), noneLabel = "No date",
                    )
                }
            }
            FormSave("Add goal", ::add, Pixel.Tone, enabled = title.isNotBlank())
        }
    }
    open.sortedBy { it.status == PlanGoalStatus.ON_HOLD }.forEach { g -> GoalCard(model, g) }
    }
    if (archived.isNotEmpty()) {
        var showArchived by remember { mutableStateOf(false) }
        TextBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                PixelTitle("Archived")
                PixelButton(if (showArchived) "Hide ${archived.size}" else "Show ${archived.size}", { showArchived = !showArchived }, color = Pixel.InkSoft, compact = true)
            }
        }
        if (showArchived) archived.forEach { g -> GoalCard(model, g) }
    }
    if (done.isNotEmpty()) {
        TextBox { PixelTitle("Hall of Fame") }
        GoalRules.hallOfFame(done).forEach { g -> GoalCard(model, g) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalCard(model: AppModel, g: Goal) {
    val store = model.store
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            var editing by remember(g.id) { mutableStateOf(false) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                Text(g.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                if (g.status == PlanGoalStatus.ON_HOLD) Text("On hold", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                PixelIconButton("pencil", if (editing) "Close edit" else "Edit goal", { editing = !editing }, Pixel.InkSoft)
            }
            if (editing) GoalEditor(model, g) { editing = false }
            g.targetDate?.let { Text("aiming for ${it.short()}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
            val linked = model.data.tasks.filter { it.id in g.linkedTaskIds && it.state != TaskState.DELETED && it.state != TaskState.WONT_DO && it.state != TaskState.ARCHIVED }
            val progress = if (g.milestones.isEmpty() && linked.isNotEmpty()) "${linked.count { it.state == TaskState.DONE }} of ${linked.size} tasks"
                else "${g.milestones.count { it.isDone }} of ${g.milestones.size} milestones"
            PixelBar(GoalRules.progress(g, model.data.tasks).toFloat(), color = Pixel.Tone, label = progress)
            BadgeCase(g)
            g.completedAtMillis?.let { done ->
                val day = store.dayOf(done).dayMonth()
                // A memory started from a finished goal: its title and the day it was finished, linked when saved (REP-122).
                if (canStart(model, app.pokeplan.ui.screens.Module.LINK)) PixelButton(
                    "Remember this", { startMemory(model, RecordRef(RecordRef.GOAL, g.id), goalMemoryPreset(g.title, store.dayOf(done))) },
                    Modifier.fillMaxWidth(), app.pokeplan.ui.theme.ModuleAccent.LINK.accent, compact = true,
                )
                Text(if (g.hallOfFameParty.isEmpty()) "Finished $day" else "Finished $day, with", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    g.hallOfFameParty.forEach { Sprite(it.formId, it.shiny, "Level ${it.level} Pokémon", size = Sizes.SpriteS) }
                }
            }
            g.milestones.forEach { m ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    Text(m.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = if (m.isDone) Pixel.InkSoft else Pixel.Ink)
                    if (!GoalRules.canTick(g)) Unit
                    else if (m.isDone) PixelIconButton("undo", "Untick ${m.title}", { store.reopenMilestone(g.id, m.id) }, Pixel.InkSoft)
                    else TickButton("Done", { store.completeMilestone(g.id, m.id) }, Pixel.Green)
                }
            }
            var step by remember(g.id) { mutableStateOf("") }
            if (g.status == PlanGoalStatus.ARCHIVED) PixelButton("Restore", { store.setGoalStatus(g.id, PlanGoalStatus.ACTIVE) }, Modifier.fillMaxWidth(), color = Pixel.Tone)
            else if (g.status == PlanGoalStatus.ON_HOLD) PixelButton("Resume", { store.setGoalStatus(g.id, PlanGoalStatus.ACTIVE) }, Modifier.fillMaxWidth(), color = Pixel.Tone)
            if (g.status != PlanGoalStatus.ARCHIVED) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelField(
                    step, { step = it }, Modifier.weight(1f), singleLine = true,
                    placeholder = "Add a milestone",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (step.isNotBlank()) { store.addMilestone(g.id, step); step = "" } }),
                )
                PixelIconButton("plus", "Add", { store.addMilestone(g.id, step); step = "" }, Pixel.InkSoft, enabled = step.isNotBlank())
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BadgeCase(g: Goal) {
    val slots = GoalRules.badgeCase(g)
    val earned = slots.count { it.earned }
    FlowRow(
        Modifier.semantics { contentDescription = "Badges: $earned of ${slots.size}" },
        horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        slots.forEach { BadgeImage(it.badgeId, size = Sizes.Icon, silhouette = if (it.earned) null else Pixel.InkSoft.copy(alpha = 0.35f)) }
    }
}

@Composable
private fun GoalEditor(model: AppModel, g: Goal, onClose: () -> Unit) {
    val store = model.store
    var title by remember(g.id) { mutableStateOf(g.title) }
    var target by remember(g.id) { mutableStateOf(g.targetDate) }
    val names = remember(g.id) { mutableStateMapOf<String, String>().apply { g.milestones.forEach { put(it.id, it.title) } } }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        PixelField(title, { title = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = "Title")
        FieldLabel("Target date")
        PixelDateField(
            target, store.today, Pixel.Tone, { target = it },
            presets = listOf("In a month" to 30, "In 3 months" to 91, "In 6 months" to 182), noneLabel = "No date",
        )
        g.milestones.forEach { m ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelField(names[m.id].orEmpty(), { names[m.id] = it }, Modifier.weight(1f), singleLine = true, placeholder = "Milestone")
                PixelIconButton("trash", "Delete milestone", {
                    val before = model.data.goals
                    store.deleteMilestone(g.id, m.id); names.remove(m.id)
                    model.offerUndo("Deleted: ${m.title}") { store.restoreGoals(before); names[m.id] = m.title }
                }, Pixel.InkSoft)
            }
        }
        PixelButton("Save", {
            store.editGoal(g.id, title, target)
            g.milestones.forEach { m -> names[m.id]?.let { n -> if (n.trim() != m.title) store.renameMilestone(g.id, m.id, n) } }
            model.say("Saved.")
            onClose()
        }, Modifier.fillMaxWidth(), main = true)
        if (g.completedAtMillis == null) {
            if (g.status == PlanGoalStatus.ACTIVE) PixelButton("Put on hold", { store.setGoalStatus(g.id, PlanGoalStatus.ON_HOLD); onClose() }, color = Pixel.InkSoft, compact = true)
            PixelButton("Archive this goal", { store.setGoalStatus(g.id, PlanGoalStatus.ARCHIVED); onClose() }, color = Pixel.InkSoft, compact = true)
        }
        PixelButton("Delete this goal", { val before = model.data.goals; store.deleteGoal(g.id); model.offerUndo("Deleted: ${g.title}") { store.restoreGoals(before) } }, color = Pixel.InkSoft, compact = true)
    }
}

@Composable
internal fun ProgressView(model: AppModel) {
    app.pokeplan.ui.theme.ModuleTone(app.pokeplan.ui.theme.ModuleAccent.PLAN) { GrowthView(model) }
}
