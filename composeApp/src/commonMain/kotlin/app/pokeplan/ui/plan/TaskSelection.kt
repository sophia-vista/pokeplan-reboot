package app.pokeplan.ui.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.pokeplan.plan.PlanDays
import app.pokeplan.plan.Task
import app.pokeplan.plan.TaskRules
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus

/** A row of All while selecting: a tap ticks it and no card opens (PLAN.md 4.8). */
@Composable
internal fun SelectableTaskRow(model: AppModel, task: Task, on: Boolean, toggle: (Boolean) -> Unit) {
    val list = task.listId?.let { id -> model.data.lists.firstOrNull { it.id == id } }
    Row(
        Modifier.fillMaxWidth().toggleable(on, role = Role.Checkbox, onValueChange = toggle)
            .defaultMinSize(minHeight = 64.dp).padding(Spacing.M),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        Box(
            Modifier.size(Spacing.XL).background(if (on) Pixel.Green else Pixel.Panel, PixelShape).border(Sizes.Hairline, if (on) Pixel.Green else Pixel.InkSoft, PixelShape),
            contentAlignment = Alignment.Center,
        ) { if (on) Glyph("check", Color.White, size = 16.dp) }
        Column(Modifier.weight(1f)) {
            Text(task.title, style = MaterialTheme.typography.bodyLarge, maxLines = 4, overflow = TextOverflow.Ellipsis)
            if (list != null) Text(list.name, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private enum class BulkMenu { LIST, DAY }

/** The bar over All while selecting: the count and what can be done with the ticked tasks. Done completes each open ticked task as it does alone (PLAN.md 4.8). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BulkBar(model: AppModel, tasks: List<Task>, selected: Set<String>, onDone: () -> Unit) {
    val store = model.store
    var menu by remember { mutableStateOf<BulkMenu?>(null) }
    val chosen = tasks.filter { it.id in selected }
    val canArchive = chosen.any(TaskRules::canArchive)
    val canDone = chosen.any { it.isOpen }
    val canDelete = chosen.any { !it.ownedElsewhere }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(if (selected.isEmpty()) "Tick tasks" else "${selected.size} ticked", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                PixelButton("Cancel", onDone, color = Pixel.InkSoft, compact = true)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                TabButton("Move to list", menu == BulkMenu.LIST, { menu = if (menu == BulkMenu.LIST) null else BulkMenu.LIST }, enabled = chosen.isNotEmpty())
                TabButton("Plan for", menu == BulkMenu.DAY, { menu = if (menu == BulkMenu.DAY) null else BulkMenu.DAY }, enabled = chosen.isNotEmpty())
                PixelButton("Done", {
                    val ids = chosen.filter { it.isOpen }.map { it.id }
                    val did = store.completeTasks(ids).filter { it.done.state != it.original.state }.map { it.original.id }
                    if (did.isNotEmpty()) {
                        model.effect(app.pokeplan.ui.Sfx.SELECT)
                        model.offerUndo(if (did.size == 1) "1 task done" else "${did.size} tasks done") { store.undoCompletions(did) }
                    }
                    onDone()
                }, enabled = canDone, color = Pixel.Green, compact = true)
                PixelButton("Archive", {
                    val did = store.archiveTasks(selected)
                    if (did.isNotEmpty()) model.offerUndo("Archived ${did.size}") { store.unarchiveTasks(did) }
                    onDone()
                }, enabled = canArchive, color = Pixel.InkSoft, compact = true)
                PixelButton("Delete", {
                    val did = store.deleteTasks(selected)
                    if (did.isNotEmpty()) model.offerUndo("Deleted ${did.size}") { store.restoreTasks(did) }
                    onDone()
                }, enabled = canDelete, color = Pixel.InkSoft, compact = true)
            }
            when (menu) {
                BulkMenu.LIST -> FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    (store.activeLists.map { it.id to it.name } + (null to "No list")).forEach { (id, name) ->
                        TabButton(name, false, {
                            val before = chosen
                            store.moveTasksToList(selected, id)
                            model.offerUndo("Moved ${before.size} to $name") { store.restoreTaskStates(before) }
                            onDone()
                        })
                    }
                }
                BulkMenu.DAY -> FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    val today = store.today
                    val keys = PlanDays.presets(today).map { (name, days) -> Triple(name, today.plus(DatePeriod(days = days)), false) }
                    (keys.take(1) + Triple("This evening", today, true) + keys.drop(1) + Triple("No date", null, false)).forEach { (name, day, evening) ->
                        TabButton(name, false, {
                            val before = chosen
                            store.planTasksFor(selected, day)
                            store.data.tasks.filter { it.id in selected && it.isOpen }.forEach {
                                store.updateTask(it.copy(evening = evening, plannedTime = if (evening) null else it.plannedTime))
                            }
                            model.offerUndo("Planned ${before.size}: $name") { store.restoreTaskStates(before) }
                            onDone()
                        })
                    }
                }
                null -> {}
            }
        }
    }
}
