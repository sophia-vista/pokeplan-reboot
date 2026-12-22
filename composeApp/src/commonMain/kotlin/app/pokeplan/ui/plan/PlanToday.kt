package app.pokeplan.ui.plan

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import app.pokeplan.plan.Task
import app.pokeplan.plan.TaskViews
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox

/** At most this many of today's tasks sit on the module home; the rest are one "All tasks" tap away. */
private const val TODAY_ROWS = 3

/** At most this many pinned notes show under them. */
private const val PINNED_ROWS = 2

/**
 * PLAN's today screen below its scene (PLAN "Today screen"): today's tasks in one box, pinned notes, then **Add task** and
 * **Focus**. Pick for me and New note are in the menu.
 */
@Composable
internal fun PlanToday(model: AppModel, focusTab: Boolean) {
    val store = model.store
    val tasks = store.openTodayTasks()
    val done = store.doneToday()
    val late = TaskViews.overdue(tasks, store.now).toSet()
    var adding by rememberSaveable { mutableStateOf(false) }
    // A shortcut, a Home card or shared text asks for the add sheet from outside.
    LaunchedEffect(model.addTaskRequested, model.sharedText) { if (model.addTaskRequested || model.sharedText != null) adding = true }
    // The task picked for you, else the first one that is not from before, leads the box.
    val next = tasks.firstOrNull { it.id == model.data.pickedTaskId } ?: tasks.firstOrNull { it !in late && !TaskViews.isEvening(it) }
    val rows = listOfNotNull(next) + tasks.filter { it.id != next?.id }

    TextBox {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            if (tasks.isEmpty()) PixelTitle(if (done > 0) "All clear for today" else "Nothing planned for today")
            else {
                PixelTitle("Today")
                rows.take(TODAY_ROWS).forEach { TodayRow(model, it, it in late) }
                if (rows.size > TODAY_ROWS) PixelButton("All ${tasks.size} tasks", { model.tasksView = TasksView.TODAY; model.planSection = app.pokeplan.ui.screens.PlanSection.TASKS }, color = Pixel.InkSoft, compact = true)
            }
        }
    }
    PinnedNotes(model)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelButton("Add task", { model.addTaskRequested = true; adding = true }, Modifier.weight(1f), ModuleAccent.PLAN.accent, main = true)
        if (focusTab) PixelButton("Focus", { model.planSection = app.pokeplan.ui.screens.PlanSection.FOCUS }, Modifier.weight(1f), Pixel.InkSoft)
    }
    if (adding) {
        val close = { adding = false; model.addTaskRequested = false }
        NavSheet("Add a task", close) { QuickAddBox(model, AddTo.TODAY, boxed = false, onAdded = close) }
    }
}

@Composable
private fun TodayRow(model: AppModel, task: Task, late: Boolean) {
    Row(
        Modifier.fillMaxWidth().clickable(onClickLabel = "Open task", role = Role.Button) { model.openTask(task.id) },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        TaskCheck(model, task, Modifier.bleedStart(Spacing.M))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Text(task.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                if (late) "From before" else task.plannedTime?.let(::clock) ?: "Any time",
                style = MaterialTheme.typography.bodyMedium, color = if (late) Pixel.Warning else Pixel.InkSoft,
            )
        }
    }
}

/** Up to two pinned notes by name, and nothing when none is pinned. Notes are read from their sealed store only for this. */
@Composable
private fun PinnedNotes(model: AppModel) {
    LaunchedEffect(Unit) { model.openNotes() }
    if (model.notes == null) return
    val pinned = model.notesData.listed("", null, archived = false, trashed = false).filter { it.pinned }.take(PINNED_ROWS)
    if (pinned.isEmpty()) return
    Column(Modifier.fillMaxWidth()) {
        pinned.forEach { n ->
            Text(
                n.shownTitle,
                Modifier.fillMaxWidth().clickable(onClickLabel = "Open the note", role = Role.Button) {
                    model.notesAt = app.pokeplan.ui.plan.notes.NotesAt.Reading(n.id); model.planSection = app.pokeplan.ui.screens.PlanSection.NOTES
                }.padding(vertical = Spacing.M),
                style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
