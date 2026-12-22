package app.pokeplan.ui.base

import app.pokeplan.ui.integrations.choreMemoryPreset
import app.pokeplan.ui.integrations.startMemory
import app.pokeplan.ui.integrations.canStart
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.pokeplan.base.BaseRules
import app.pokeplan.base.Project
import app.pokeplan.base.ProjectStatus
import app.pokeplan.base.Recurrence
import app.pokeplan.base.RepeatKind
import app.pokeplan.mint.Transaction
import app.pokeplan.mint.TxType
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Report
import app.pokeplan.ui.screens.Actions
import app.pokeplan.ui.screens.ChoiceChip
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.screens.DateField
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.FormLabel
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox

/** The "Add as an asset" offer's maintenance choices (`MODULES/BASE.md` 4.4A): none, the default, every six months, or every year. */
private val scheduleChoices: List<Pair<String, Recurrence?>> = listOf(
    "No schedule" to null,
    "Every 6 months" to Recurrence(RepeatKind.MONTHLY, 6),
    "Every year" to Recurrence(RepeatKind.YEARLY),
)

private fun projectLine(model: AppModel, p: Project): String = listOfNotNull(
    p.status.label, p.budget.takeIf { it.isNotBlank() }, p.targetDay?.let { "by ${it.short()}" }, areaName(model.baseData, p.areaId),
).joinToString(", ")

/** The household projects (`MODULES/BASE.md` 4.4A): a name and, at most, a typed rough budget on create; everything else sits behind a row. */
@Composable
internal fun ProjectsView(model: AppModel) {
    val home = model.base
    val data = model.baseData
    var name by rememberSaveable { mutableStateOf("") }
    var budget by rememberSaveable { mutableStateOf("") }
    var openId by remember { mutableStateOf(takeProjectJump()) }
    var message by remember { mutableStateOf<String?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }
    val showForm = adding || data.projects.isEmpty()
    val projects = data.projects.sortedWith(compareBy<Project> { it.status.ordinal >= ProjectStatus.DONE.ordinal }.thenByDescending { it.updatedMillis })
    fun delete(id: String) {
        val before = model.baseData
        home.deleteProject(id)
        model.offerUndo("Deleted: project") { home.restore(before) }
    }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (showForm) FormGroup {
                PixelField(name, { name = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Project", placeholder = "Add a project", singleLine = true, keyboardOptions = sentenceKeys)
                PixelField(budget, { budget = it.take(BaseRules.BUDGET_MAX) }, Modifier.fillMaxWidth(), label = "Rough budget, optional", singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    if (data.projects.isNotEmpty()) PixelButton("Cancel", { adding = false; name = ""; budget = ""; message = null }, Modifier.weight(1f), Pixel.InkSoft)
                    FormSave("Add", {
                        val out = home.addProject(name, budget)
                        if (out.record == null) message = out.refused else { name = ""; budget = ""; message = null; adding = false; openId = null; model.haptic() }
                    }, accent, Modifier.weight(1f), enabled = name.isNotBlank())
                }
            } else PixelButton("Add a project", { adding = true }, Modifier.fillMaxWidth(), accent, main = true)
            message?.let { Report(model, it, NoticeTone.WARNING) }
            if (showForm && data.projects.isEmpty() && name.isEmpty()) ExampleChips(listOf("Air conditioner", "Paint the hall", "New sofa")) { name = it }
            projects.forEachIndexed { i, p ->
                if (i > 0) Rule()
                androidx.compose.runtime.key(p.id) {
                    app.pokeplan.ui.screens.SwipeRow({ delete(p.id) }, "Delete project", model.data.settings.reduceMotion) {
                        RecordRow(
                            p.name, projectLine(model, p), onClick = { openId = if (openId == p.id) null else p.id },
                            onClickLabel = if (openId == p.id) "Close the project" else "Open the project",
                        )
                    }
                    if (openId == p.id) ProjectEditor(model, p) { openId = null }
                    else if (home.assetOffered(p)) AssetOffer(model, p)
                }
            }
        }
    }
}

/** Shown once under a Done project: add it as an asset, optionally with a maintenance schedule, or leave it as a record. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssetOffer(model: AppModel, p: Project) {
    val home = model.base
    var choice by remember(p.id) { mutableStateOf(0) }
    var message by remember(p.id) { mutableStateOf<String?>(null) }
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        Text("Add ${p.name} as an asset?", style = MaterialTheme.typography.bodyLarge)
        FormLabel("Maintenance, optional")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            scheduleChoices.forEachIndexed { i, (label, _) -> ChoiceChip(label, choice == i, { choice = i }, key = accent) }
        }
        Actions {
            PixelButton("Not now", { home.declineAsset(p.id) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Add as an asset", {
                val out = home.addProjectAsset(p.id, scheduleChoices[choice].second)
                if (out.record == null) message = out.refused ?: "Could not add. Try again." else model.haptic()
            }, Modifier.weight(1f), accent, compact = true)
        }
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProjectEditor(model: AppModel, p: Project, onDone: () -> Unit) {
    val home = model.base
    val data = model.baseData
    var name by rememberSaveable(p.id) { mutableStateOf(p.name) }
    var budget by rememberSaveable(p.id) { mutableStateOf(p.budget) }
    var status by remember(p.id) { mutableStateOf(p.status) }
    var areaId by remember(p.id) { mutableStateOf(p.areaId) }
    var target by remember(p.id) { mutableStateOf(p.targetDay) }
    var note by rememberSaveable(p.id) { mutableStateOf(p.note) }
    var mintRef by remember(p.id) { mutableStateOf(p.mintRef) }
    var asking by remember(p.id) { mutableStateOf(false) }
    var message by remember(p.id) { mutableStateOf<String?>(null) }
    var more by rememberSaveable(p.id) { mutableStateOf(p.areaId != null || p.targetDay != null || p.note.isNotBlank() || p.mintRef != null) }
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        if (asking) {
            Confirm("Delete this project?", "Delete", onConfirm = { val before = model.baseData; home.deleteProject(p.id); model.offerUndo("Deleted: project") { home.restore(before) }; onDone() }, onKeep = { asking = false })
            return@FormStack
        }
        FormGroup {
            PixelField(name, { name = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Project", singleLine = true, keyboardOptions = sentenceKeys)
            PixelField(budget, { budget = it.take(BaseRules.BUDGET_MAX) }, Modifier.fillMaxWidth(), label = "Rough budget, optional", singleLine = true)
            FormLabel("Status")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                ProjectStatus.entries.forEach { s -> ChoiceChip(s.label, status == s, { status = s }, key = accent) }
            }
        }
        FormDisclosure("More", more, { more = !more }) {
            FormGroup {
                AreaChips(data.areas, areaId) { areaId = it }
                DateField("Target date, optional", target, { target = it }, model.store.today, accent, optional = true)
                PixelField(note, { note = it.take(BaseRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note, optional", minLines = 2, keyboardOptions = sentenceKeys)
                MintLink(model, mintRef) { mintRef = it }
            }
        }
        FormSave("Save", {
            val out = home.updateProject(p.copy(name = name, budget = budget, status = status, areaId = areaId, targetDay = target, note = note, mintRef = mintRef))
            if (out.record == null) message = out.refused ?: "Could not save. Try again." else onDone()
        }, accent, enabled = name.isNotBlank())
        // A memory started from a finished project: its name and today; a project is not a link end, so nothing is linked (REP-122).
        if (p.status == ProjectStatus.DONE && canStart(model, app.pokeplan.ui.screens.Module.LINK)) PixelButton(
            "Remember this", { startMemory(model, null, choreMemoryPreset(p.name, model.store.today)) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true,
        )
        Actions {
            PixelButton("Cancel", onDone, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Delete", { asking = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

/** What the picker and the linked line say about a MINT transaction: its day and, with MINT's lock off, its payee. Never an amount. */
private fun transactionLabel(model: AppModel, t: Transaction): String =
    listOfNotNull(t.day.short(), t.payee.takeIf { it.isNotBlank() && !model.mintData.settings.gate }).joinToString(", ")

/** The optional link to one MINT transaction (4.4A): only its id is kept, chosen from the latest few, set and cleared by the player. */
@Composable
private fun MintLink(model: AppModel, ref: String?, onChange: (String?) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    val all = model.mintData.transactions
    FormLabel("Purchase in MINT, optional")
    if (ref != null) {
        RecordRow(all.firstOrNull { it.id == ref }?.let { transactionLabel(model, it) } ?: "No longer in MINT", trail = {
            PixelButton("Unlink", { onChange(null); choosing = false }, color = Pixel.InkSoft, compact = true)
        })
        return
    }
    if (!choosing) { PixelButton("Link a MINT entry", { choosing = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true); return }
    val recent = all.filter { it.type == TxType.EXPENSE }.sortedByDescending { it.atMillis }.take(5)
    if (recent.isEmpty()) Text("No MINT expenses yet.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    recent.forEach { t -> RecordRow(transactionLabel(model, t), onClick = { onChange(t.id); choosing = false }, onClickLabel = "Link this entry") }
    PixelButton("Cancel", { choosing = false }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
}
