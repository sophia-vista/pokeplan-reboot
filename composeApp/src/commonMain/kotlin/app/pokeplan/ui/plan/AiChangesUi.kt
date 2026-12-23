package app.pokeplan.ui.plan

import androidx.compose.runtime.LaunchedEffect
import app.pokeplan.ui.screens.uses
import app.pokeplan.ui.theme.ToggleRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import app.pokeplan.app.ai.AiAnswers
import app.pokeplan.app.ai.AiChange
import app.pokeplan.app.ai.AiOutcome
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Toned
import app.pokeplan.ui.aiTargets
import app.pokeplan.ui.readable
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.SettingsGroup
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton

@Composable
internal fun AiChangesSheet(model: AppModel) {
    val changes = model.aiChanges ?: return
    val failed = changes.filter { it.outcome == AiOutcome.LEFT_OUT }
    val added = changes.count { it.outcome == AiOutcome.ADDED }
    val changed = changes.count { it.outcome == AiOutcome.CHANGED }
    val title = listOfNotNull(
        "$added added".takeIf { added > 0 }, "$changed changed".takeIf { changed > 0 }, "${failed.size} not added".takeIf { failed.isNotEmpty() },
    ).joinToString(", ")
    NavSheet(title, { model.aiChanges = null }) {
        changes.groupBy { it.module }.forEach { (name, rows) ->
            val module = Module.entries.firstOrNull { it.name == name }
            Toned(name) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    if (module != null) {
                        SectionLabel(module.label, icon = module.icon)
                        Rule(module.look.accent)
                    }
                    rows.forEach { AiChangeRow(model, it) }
                }
            }
        }
    }
}

@Composable
private fun AiChangeRow(model: AppModel, c: AiChange) {
    var undone by remember(c) { mutableStateOf(false) }
    val what = when {
        undone -> "Undone"
        c.outcome == AiOutcome.ADDED -> ""
        c.outcome == AiOutcome.CHANGED -> "Changed"
        else -> "Not added"
    }
    val detail = listOf(what, readable(c.detail)).filter { it.isNotEmpty() }.joinToString(": ")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(c.title, style = MaterialTheme.typography.bodyLarge)
            if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodyMedium, color = if (c.outcome == AiOutcome.LEFT_OUT) Pixel.Danger else Pixel.InkSoft)
        }
        val undo = c.undo
        if (undo != null && !undone) {
            PixelButton("Undo", { if (undo()) undone = true else model.say("It has changed since, so it stays.") }, color = Pixel.InkSoft, compact = true)
        }
    }
}

@Composable
internal fun AiSettingsGroup(model: AppModel) {
    val clipboard = LocalClipboardManager.current
    var exporting by remember { mutableStateOf(false) }
    SettingsGroup("AI changes", "pencil") {
        Text(
            "Ask an AI app for a PokéLife file, then share it to PokéLife. To change tasks, routines, chores or other records you already have, export them first.",
            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
        )
        PixelButton("Copy prompt for AI", { clipboard.setText(AnnotatedString(AiAnswers.prompt(model.aiTargets()))); model.say("Copied. Paste it to your AI.") }, Modifier.fillMaxWidth(), compact = true)
        if (model.files != null) PixelButton("Export for AI", { exporting = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
    if (exporting) NavSheet("Export for AI", { exporting = false }) { ExportForAi(model) { exporting = false } }
}

@Composable
internal fun ExportForAi(model: AppModel, close: () -> Unit) {
    var tasks by remember { mutableStateOf(true) }
    var todos by remember { mutableStateOf(false) }
    val linkOpen = Module.LINK.name !in model.data.settings.lockedModules
    ToggleRow("Plan tasks", tasks, detail = "Open tasks and their notes.") { tasks = it }
    var events by remember { mutableStateOf(false) }
    ToggleRow("Plan events", events, detail = "Coming ones that do not repeat, with places and notes.") { events = it }
    var routines by remember { mutableStateOf(false) }
    val care = model.uses(Module.CARE) && Module.CARE.name !in model.data.settings.lockedModules
    if (care) LaunchedEffect(Unit) { model.openModule(Module.CARE) }
    val careOpen = care && model.careReady
    if (careOpen) ToggleRow("Care routines", routines, detail = "Names, days and times. Never the journal or check-ins.") { routines = it }
    var shopping by remember { mutableStateOf(false) }
    var chores by remember { mutableStateOf(false) }
    val base = model.uses(Module.BASE) && Module.BASE.name !in model.data.settings.lockedModules
    if (base) LaunchedEffect(Unit) { model.openModule(Module.BASE) }
    val baseOpen = base && model.baseReady
    if (baseOpen) ToggleRow("Base shopping lines", shopping, detail = "Lines you wrote. Names only.") { shopping = it }
    if (baseOpen) ToggleRow("Base chores", chores, detail = "Names, days and repeats.") { chores = it }
    if (linkOpen) ToggleRow("Link to dos", todos, detail = "Open ones. People go as codes, with no phone, email or address.") { todos = it } // copy-ok: result
    Confirm(
        "The file is not encrypted. The app you send it to can read it.", "Save the file", "Cancel",
        {
            close()
            val targets = model.aiTargets()
            val others = targets.filter { (it.id == "plan.event" && events) || (it.id == "link.followup" && todos && linkOpen) || (it.id == "care.routine" && routines && careOpen) || (it.id == "base.shopping" && shopping && baseOpen) || (it.id == "base.chore" && chores && baseOpen) }.mapNotNull { it.edits }
            model.say(model.files?.save("pokelife-tasks.json", AiAnswers.export(model.store, AiAnswers.prompt(targets), tasks, others)).orEmpty())
        },
        close,
    )
}
