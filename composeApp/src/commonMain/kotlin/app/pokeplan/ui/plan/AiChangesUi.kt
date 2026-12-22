package app.pokeplan.ui.plan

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
import androidx.compose.runtime.LaunchedEffect
import app.pokeplan.app.ai.AiEditable
import app.pokeplan.app.ai.AiChange
import app.pokeplan.app.ai.AiOutcome
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Toned
import app.pokeplan.ui.aiTargets
import app.pokeplan.ui.readable
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.uses
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.SettingsGroup
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton

/** What was added from a share or an AI file, by module in its colour, each with Undo or the reason it was not. */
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
    var exportingRoutines by remember { mutableStateOf(false) }
    val care = model.uses(Module.CARE)
    if (care) LaunchedEffect(Unit) { model.openModule(Module.CARE) }
    SettingsGroup("AI changes", "pencil") {
        Text(
            "Ask an AI app for a PokéLife file, then share it to PokéLife. To change what you already have, export it first.",
            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
        )
        PixelButton("Copy prompt for AI", { clipboard.setText(AnnotatedString(AiAnswers.prompt(model.aiTargets()))); model.say("Copied. Paste it to your AI.") }, Modifier.fillMaxWidth(), compact = true)
        if (model.files != null) PixelButton("Export tasks for AI", { exporting = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        // Its own key, so routine names never travel with the tasks by accident.
        if (model.files != null && care && model.careReady) PixelButton("Export routines for AI", {
            // A locked CARE asks for the screen lock first.
            val gate = model.gate
            if (gate != null && Module.CARE.name in model.data.settings.lockedModules) gate.authenticate { ok -> if (ok) exportingRoutines = true }
            else exportingRoutines = true
        }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
    if (exportingRoutines) NavSheet("Export routines for AI", { exportingRoutines = false }) {
        Confirm(
            "Your routine names, days and times go into a file that is not encrypted. The app you send it to can read them.", "Export", "Cancel",
            {
                exportingRoutines = false
                val records = model.aiTargets().filterIsInstance<AiEditable>()
                model.say(model.files?.save("pokelife-routines.json", AiAnswers.exportRecords(records, AiAnswers.prompt(model.aiTargets()), model.store.today.toString())).orEmpty())
            },
            { exportingRoutines = false },
        )
    }
    if (exporting) NavSheet("Export tasks for AI", { exporting = false }) {
        Confirm(
            "Your open tasks and their notes go into a file that is not encrypted. The app you send it to can read them.", "Export", "Cancel",
            { exporting = false; model.say(model.files?.save("pokelife-tasks.json", AiAnswers.export(model.store, AiAnswers.prompt(model.aiTargets()))).orEmpty()) }, { exporting = false },
        )
    }
}
