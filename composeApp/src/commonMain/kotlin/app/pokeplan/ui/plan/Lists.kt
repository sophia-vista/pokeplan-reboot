package app.pokeplan.ui.plan

import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.screens.FormSetting
import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.DialogueShape

import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.ModuleAccent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import app.pokeplan.plan.Task
import app.pokeplan.plan.TaskList
import app.pokeplan.plan.ListKind
import app.pokeplan.plan.ChecklistReset
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.theme.FieldLabel
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import kotlinx.datetime.LocalDate
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.FormBox
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.app.plan.addList
import app.pokeplan.app.plan.deleteList
import app.pokeplan.app.plan.restoreList
import app.pokeplan.app.plan.saveTemplate
import app.pokeplan.app.plan.updateList
import app.pokeplan.app.plan.activeLists

@Composable
internal fun ListsSection(model: AppModel, tasks: List<Task>, onMade: ((String) -> Unit)? = null, open: (String) -> Unit) {
    val store = model.store
    var creating by rememberSaveable { mutableStateOf(false) }
    var showArchived by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Lists", Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleSmall)
            if (!creating) PixelButton("Add list", { creating = true }, color = Pixel.InkSoft, compact = true)
        }
        if (creating) ListEditor(model, null) { made -> creating = false; made?.let(onMade ?: open) }
        val lists = store.activeLists
        ListRows(lists, tasks, open = open)
        val archived = model.data.lists.filter { it.archived }
        if (archived.isNotEmpty()) {
            PixelButton(if (showArchived) "Hide archived" else "Archived (${archived.size})", { showArchived = !showArchived }, color = Pixel.InkSoft, compact = true)
            if (showArchived) ListRows(archived, tasks, open = open)
        }
    }
}

@Composable
internal fun ListRows(lists: List<TaskList>, tasks: List<Task>, selected: String? = null, open: (String) -> Unit) {
    if (lists.isEmpty()) return
    val shape = PixelShape
    Column(Modifier.fillMaxWidth().background(Pixel.Panel, shape).border(Sizes.Hairline, Pixel.Border, shape).clip(shape)) {
        lists.forEachIndexed { i, l ->
            if (i > 0) Rule(modifier = Modifier.padding(start = Spacing.M))
            val count = tasks.count { it.isOpen && it.listId == l.id }
            Row(
                Modifier.fillMaxWidth().background(if (l.id == selected) Color(l.color).copy(alpha = 0.16f) else Color.Transparent)
                    .rowTap("Open ${l.name}") { open(l.id) }
                    .semantics { if (l.id == selected) stateDescription = "Chosen" }
                    .defaultMinSize(minHeight = 56.dp).padding(horizontal = Spacing.M, vertical = Spacing.S),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
            ) {
                Box(Modifier.size(Sizes.IconL).background(Color(l.color).copy(alpha = 0.16f), app.pokeplan.ui.theme.PixelDisc), contentAlignment = Alignment.Center) {
                    ItemIcon(l.icon, size = Sizes.Icon, description = null)
                }
                Text(l.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (count > 0) Text("$count", style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
            }
        }
    }
}

@Composable
internal fun ListEditor(model: AppModel, list: TaskList?, done: (String?) -> Unit) {
    val store = model.store
    var name by rememberSaveable(list?.id) { mutableStateOf(list?.name ?: "") }
    var color by remember { mutableStateOf(list?.color ?: TaskList.COLORS.first()) }
    var icon by remember { mutableStateOf(list?.icon ?: TaskList.ICONS.first()) }
    var kind by remember { mutableStateOf(list?.kind ?: ListKind.TASKS) }
    var reset by remember { mutableStateOf(list?.reset ?: ChecklistReset.NEVER) }
    var startFrom by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<String?>(null) }
    val templates = model.data.lists.filter { it.template.isNotEmpty() && it.id != list?.id }
    FormBox {
        FormStack {
            PixelField(
                name, { name = it.take(TaskList.MAX_NAME) }, Modifier.fillMaxWidth(), singleLine = true,
                label = "Name", large = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            )
            GroupBox {
                FormSetting("Kind", kind.label, editing, { editing = it }) {
                    PixelChoice(ListKind.entries.toList(), kind, { it?.label ?: "" }, { k -> if (k != null) { kind = k; editing = null } }, label = "Kind")
                }
                if (kind == ListKind.CHECKLIST) {
                    FormSetting("Untick", reset.label, editing, { editing = it }) {
                        PixelChoice(ChecklistReset.entries.toList(), reset, { it?.label ?: "" }, { r -> if (r != null) { reset = r; editing = null } }, label = "Untick")
                    }
                    if (list == null && templates.isNotEmpty()) FormSetting("Start from", templates.firstOrNull { it.id == startFrom }?.let { "${it.name} (${it.template.size})" } ?: "Empty", editing, { editing = it }) {
                        PixelChoice(
                            listOf<String?>(null) + templates.map { it.id }, startFrom, { id -> templates.firstOrNull { it.id == id }?.let { "${it.name} (${it.template.size})" } ?: "Empty" },
                            { startFrom = it; editing = null }, label = "Start from",
                        )
                    }
                }
                FormSetting("Colour", taskColorNames.getOrNull(TaskList.COLORS.indexOf(color)).orEmpty(), editing, { editing = it }) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        TaskList.COLORS.forEachIndexed { i, c ->
                            val on = c == color
                            Box(
                                Modifier.size(Spacing.Target).clip(DialogueShape)
                                    .selectable(on, role = Role.RadioButton) { color = c; editing = null }
                                    .semantics { contentDescription = taskColorNames[i] },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(Modifier.size(Sizes.Icon).background(Color(c), DialogueShape).border(if (on) 3.dp else 0.dp, if (on) Pixel.Ink else Color.Transparent, DialogueShape))
                            }
                        }
                    }
                }
                FormSetting("Icon", icon.replace('-', ' '), editing, { editing = it }) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        TaskList.ICONS.forEach { id ->
                            val on = id == icon
                            Box(
                                Modifier.size(Spacing.Target).clip(PixelShape)
                                    .background(if (on) Color(color).copy(alpha = 0.2f) else Color.Transparent)
                                    .border(if (on) 2.dp else 0.dp, if (on) Color(color) else Color.Transparent, PixelShape)
                                    .selectable(on, role = Role.RadioButton) { icon = id; editing = null }
                                    .semantics { contentDescription = id.replace('-', ' ') },
                                contentAlignment = Alignment.Center,
                            ) { ItemIcon(id, size = 36.dp, description = null) }
                        }
                    }
                }
            }
            if (kind == ListKind.CHECKLIST && list != null) PixelButton(
                if (list.template.isEmpty()) "Save items as template" else "Update template (${list.template.size})",
                { store.saveTemplate(list.id); model.say("Template saved.") }, color = Pixel.InkSoft, compact = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                PixelButton(if (list == null) "Add list" else "Save", {
                    if (list == null) done(store.addList(name, color, icon, kind, startFrom)?.let { made -> if (made.kind == ListKind.CHECKLIST && reset != ChecklistReset.NEVER) store.updateList(made.copy(reset = reset)); made.id })
                    else { store.updateList(list.copy(name = name, color = color, icon = icon, kind = kind, reset = reset, resetOn = list.resetOn ?: model.store.today)); done(list.id) }
                }, Modifier.weight(1f), enabled = name.isNotBlank(), compact = true, main = true)
                PixelIconButton("close", "Cancel", { done(list?.id) }, Pixel.InkSoft)
            }
            if (list != null) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                PixelButton(if (list.archived) "Unarchive" else "Archive", { store.updateList(list.copy(archived = !list.archived)); done(list.id) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                PixelIconButton("trash", "Delete", { val ids = model.data.tasks.filter { it.listId == list.id }.map { it.id }.toSet(); store.deleteList(list.id); done(null); model.offerUndo("Deleted: ${list.name}") { store.restoreList(list, ids) } }, Pixel.InkSoft)
            }
        }
    }
}
