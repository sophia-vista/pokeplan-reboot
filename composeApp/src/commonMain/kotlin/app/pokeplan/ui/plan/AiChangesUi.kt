package app.pokeplan.ui.plan

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import app.pokeplan.app.ai.AiAnswers
import app.pokeplan.app.ai.AiChange
import app.pokeplan.app.ai.AiOutcome
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.SettingsGroup
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton

/** What an AI answer file did, each item with its own Undo. A mark as done waits here for a yes. */
@Composable
internal fun AiChangesSheet(model: AppModel) {
    val changes = model.aiChanges ?: return
    NavSheet("Changes from your AI", { model.aiChanges = null }) {
        changes.forEachIndexed { i, c ->
            if (i > 0) Rule()
            AiChangeRow(model, c)
        }
    }
}

@Composable
private fun AiChangeRow(model: AppModel, c: AiChange) {
    var undone by remember(c) { mutableStateOf(false) }
    var ticked by remember(c) { mutableStateOf(false) }
    Text(c.title, style = MaterialTheme.typography.bodyLarge)
    val what = when {
        undone -> "Undone"
        ticked -> "Marked done"
        c.asksDone && c.outcome == AiOutcome.CHANGED && c.before == c.after -> "Waits for your yes"
        c.outcome == AiOutcome.ADDED -> "Added"
        c.outcome == AiOutcome.CHANGED -> "Changed"
        else -> "Not applied"
    }
    Text(listOf(what, c.detail).filter { it.isNotEmpty() }.joinToString(": "), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    if (undone) return
    if (c.asksDone && !ticked) {
        PixelButton("Mark done", { c.taskId?.let { model.completeTask(it) }; ticked = true }, Modifier.fillMaxWidth(), compact = true)
    }
    val changedSomething = c.outcome == AiOutcome.ADDED || (c.outcome == AiOutcome.CHANGED && c.before != c.after)
    if (changedSomething && !ticked) {
        PixelButton("Undo", {
            if (AiAnswers.undo(model.store, c)) undone = true else model.say("You changed this task since, so it stays.")
        }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

@Composable
internal fun AiSettingsGroup(model: AppModel) {
    val clipboard = LocalClipboardManager.current
    var exporting by remember { mutableStateOf(false) }
    SettingsGroup("AI changes", "pencil") {
        Text(
            "Ask an AI app for a PokéLife file, then share it to PokéLife. To change tasks you already have, export them first.",
            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
        )
        PixelButton("Copy prompt for AI", { clipboard.setText(AnnotatedString(AiAnswers.PROMPT)); model.say("Copied. Paste it to your AI.") }, Modifier.fillMaxWidth(), compact = true)
        if (model.files != null) PixelButton("Export tasks for AI", { exporting = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
    if (exporting) NavSheet("Export tasks for AI", { exporting = false }) {
        Confirm(
            "Your open tasks and their notes go into a file that is not encrypted. The app you send it to can read them.", "Export", "Cancel",
            { exporting = false; model.say(model.files?.save("pokelife-tasks.json", AiAnswers.export(model.store)).orEmpty()) }, { exporting = false },
        )
    }
}
