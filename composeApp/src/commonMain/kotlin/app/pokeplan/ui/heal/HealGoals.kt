package app.pokeplan.ui.heal

import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.theme.GlyphKey
import app.pokeplan.ui.screens.kept
import app.pokeplan.ui.screens.formDraft
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.pokeplan.heal.FoodRules
import app.pokeplan.heal.GoalKind
import app.pokeplan.heal.GoalStatus
import app.pokeplan.heal.HealGoal
import app.pokeplan.heal.HealRules
import app.pokeplan.heal.Nutrient
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.FormSetting
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.theme.DigitsField
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import kotlin.math.roundToInt

private val GoalKind.title: String
    get() = if (this == GoalKind.DAILY_STEPS) "Steps today" else label

private val GoalKind.icon: String
    get() = if (this == GoalKind.DAILY_STEPS) "safari-ball" else "rage-candy-bar"

internal fun grouped(value: Int): String = value.toString().reversed().chunked(3).joinToString(",").reversed()

@Composable
internal fun GoalsPage(model: AppModel) {
    val data = model.healData
    val today = model.store.today
    var adding by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<String?>(null) }
    val goals = data.goals.filter { it.kind != GoalKind.DAILY_HYDRATION && it.status != GoalStatus.ARCHIVED }
    val close = { model.healGoalsOpen = false }
    SectionScaffold(
        "Goals", null, onBack = close, color = Module.HEAL.look.header,
        trailing = { GlyphKey("check", "Done", close) },
        foot = if (adding) null else ({ PixelButton("Add goal", { adding = true }, Modifier.weight(1f), Pixel.Tone, main = true) }),
    ) {
        if (adding) {
            GoalForm(model) { adding = false }
            return@SectionScaffold
        }
        if (goals.isEmpty()) Text("No goals yet.", style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
        else Column {
            goals.forEach { g ->
                fun delete() {
                    val before = model.healData
                    model.heal.deleteGoal(g.id)
                    model.offerUndo("Deleted: goal", model.heal.undoTo(before))
                    if (open == g.id) open = null
                }
                androidx.compose.runtime.key(g.id) {
                    app.pokeplan.ui.screens.SwipeRow(::delete, "Delete goal", model.stillMotion()) {
                        GoalRow(model, g) { open = if (open == g.id) null else g.id }
                    }
                }
                if (open == g.id) Row(Modifier.padding(vertical = Spacing.S), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelButton(if (g.status == GoalStatus.PAUSED) "Resume" else "Pause", { model.heal.setGoalStatus(g.id, if (g.status == GoalStatus.PAUSED) GoalStatus.ACTIVE else GoalStatus.PAUSED) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    PixelButton("Delete", ::delete, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                }
            }
        }
        val targets = data.settings.foodTargets
        if (targets.isNotEmpty()) Column {
            PixelTitle("Food today")
            val total = FoodRules.total(FoodRules.onDay(data, today).map { it.total })
            targets.entries.sortedBy { it.key.ordinal }.forEach { (nutrient, target) ->
                val done = total.known[nutrient]
                val figure = "${done?.let { grouped(it.roundToInt()) } ?: "nothing"} of ${grouped(target.roundToInt())} ${nutrient.unit}"
                Meter(if (nutrient == Nutrient.PROTEIN) "boiled-egg" else "rice", nutrient.label, figure, done?.let { (it / target).toFloat().coerceIn(0f, 1f) })
            }
        }
    }
}

@Composable
private fun GoalRow(model: AppModel, goal: HealGoal, onClick: () -> Unit) {
    val progress = HealRules.progress(goal, model.healData, model.store.today, model.data.settings.weekStart)
    val paused = goal.status == GoalStatus.PAUSED
    val figure = if (paused) "Paused" else "${grouped(progress.done ?: 0)} of ${grouped(goal.target)}"
    Meter(goal.kind.icon, goal.kind.title, figure, if (paused) null else progress.fraction, onClick)
}

@Composable
internal fun Meter(icon: String, label: String, figure: String, fraction: Float?, onClick: (() -> Unit)? = null) {
    Column {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target)
                .let { if (onClick != null) it.rowTap("Show options", onClick = onClick) else it }
                .padding(vertical = Spacing.S),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            ItemIcon(icon, size = 40.dp, description = null)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Text(figure, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
                if (fraction != null) PixelBar(fraction, color = Pixel.Tone, label = figure)
            }
        }
        Rule()
    }
}

@Composable
private fun GoalForm(model: AppModel, onDone: () -> Unit) {
    val draft = model.formDraft("heal:goal")
    app.pokeplan.ui.screens.UpTo(onDone)
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    var kind by draft.kept("kind") { mutableStateOf(GoalKind.WEEKLY_ACTIVE_MINUTES) }
    var target by draft.kept("target") { mutableStateOf("") }
    var editing by draft.kept("editing") { mutableStateOf<String?>(null) }
    FormStack {
        FormGroup {
            DigitsField(target, { target = it }, 6, Modifier.fillMaxWidth(), label = "Target (${kind.unit})", large = true)
        }
        Column {
            FormSetting("New goal", kind.label, editing, { editing = it }) {
                PixelDropdown(GoalKind.entries.filter { it != GoalKind.DAILY_HYDRATION }, kind, { it?.label ?: "" }, { k -> if (k != null) kind = k; editing = null }, Modifier.fillMaxWidth(), label = "New goal")
            }
        }
        FormSave("Add goal", { target.toIntOrNull()?.let { if (model.heal.addGoal(kind, it) == null) model.refusedSave(null) else { model.saved(); onDone() } } }, ModuleAccent.HEAL.accent, enabled = HealRules.goalTargetOk(kind, target.toIntOrNull() ?: 0))
    }
}
