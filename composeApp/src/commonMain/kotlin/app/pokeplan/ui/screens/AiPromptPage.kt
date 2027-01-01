package app.pokeplan.ui.screens

import app.pokeplan.ui.theme.GroupBox
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import app.pokeplan.app.ai.AiNames
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ModuleLocks
import app.pokeplan.ui.aiTargets
import app.pokeplan.ui.theme.CheckRow
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing

private val AI_MODULES = listOf(
    Module.PLAN to "Tasks, events",
    Module.MINT to "Expenses, income, bills",
    Module.HEAL to "Water, weight, sleep, activity",
    Module.CARE to "Routines",
    Module.BASE to "Shopping, chores, supplies",
    Module.LINK to "Memories, dates, follow-ups",
)

private fun AppModel.copyPrompt(set: (AnnotatedString) -> Unit, modules: Set<String>, names: AiNames.Mode) {
    set(AnnotatedString(AiAnswers.prompt(aiTargets().filter { it.module in modules }, names)))
    say("Copied. Paste it to your AI.")
}

@Composable
internal fun CopyModulePrompt(model: AppModel, module: Module) {
    val clipboard = LocalClipboardManager.current
    PixelButton("Copy AI prompt", { model.copyPrompt(clipboard::setText, setOf(module.name), AiNames.Mode.NONE) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
}

@Composable
internal fun AiPromptPage(model: AppModel, onBack: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    val locks = remember { ModuleLocks(model) }
    val shown = AI_MODULES.filter { model.uses(it.first) }
    var unticked by remember { mutableStateOf(emptySet<String>()) }
    var names by remember { mutableStateOf(false) }
    var censor by remember { mutableStateOf(true) }
    val chosen = shown.map { it.first.name }.filter { it !in unticked && !locks.locked(it) }.toSet()
    val mode = if (!names) AiNames.Mode.NONE else if (censor) AiNames.Mode.MASKED else AiNames.Mode.FULL
    val leftOut = if (mode == AiNames.Mode.MASKED) AiNames.listing(model.aiTargets().filter { it.module in chosen }, mode).leftOut else 0
    SectionScaffold(
        "AI prompt", null, onBack = onBack,
        foot = {
            Column(Modifier.weight(1f)) {
                FormSave("Copy prompt", { model.copyPrompt(clipboard::setText, chosen, mode) }, ModuleAccent.LINK.accent, enabled = chosen.isNotEmpty())
            }
        },
    ) {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("Paste once into your AI app.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            GroupBox {
                shown.forEach { (module, detail) ->
                    val locked = locks.locked(module.name)
                    CheckRow(module.label, module.name in chosen, detail = if (locked) "Locked. Tap to unlock." else detail, color = ModuleAccent.LINK.accent, icon = module.icon) { on ->
                        if (locked) locks.unlock(module.name)
                        unticked = if (on) unticked - module.name else unticked + module.name
                    }
                    Rule()
                }
                CheckRow("Include my own names", names, detail = "Accounts, categories, lists, people.", color = ModuleAccent.LINK.accent) { names = it }
                if (names) {
                    CheckRow("Censor them", censor, Modifier.padding(start = Spacing.XL), detail = "GCash shows as ${AiNames.mask("GCash")}.", color = ModuleAccent.LINK.accent) { censor = it }
                    if (leftOut > 0) Text("$leftOut too alike to censor. Left out.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
            }
        }
    }
}
