package app.pokeplan.ui.plan.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.pokeplan.integrations.RecordRef
import app.pokeplan.plan.notes.NoteLink
import app.pokeplan.plan.notes.NoteLinkKind
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.integrations.jump
import app.pokeplan.ui.integrations.openRecord
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.Place
import app.pokeplan.ui.screens.PlanSection
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing

private data class Linked(val link: NoteLink, val title: String, val detail: String)

private fun tasks(model: AppModel) = model.data.tasks.map {
    Linked(NoteLink(NoteLinkKind.TASK, it.id), it.title, listOfNotNull("Task", (it.planned ?: it.due?.date)?.short(), "done".takeUnless { _ -> it.isOpen }).joinToString(", "))
}

private fun events(model: AppModel) = model.data.events.map {
    Linked(NoteLink(NoteLinkKind.EVENT, it.id), it.title, "Event, ${it.day.short()}")
}

@Composable
internal fun NoteLinks(model: AppModel, noteId: String, links: List<NoteLink>, save: () -> Unit) {
    if (links.isEmpty()) return
    val byLink = (tasks(model) + events(model)).associateBy { it.link }
    val shown = links.mapNotNull { byLink[it] }
    if (shown.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(top = Spacing.L)) {
        shown.forEach { item ->
            HorizontalDivider(color = Pixel.Border)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                LinkedRow(item, Modifier.weight(1f)) { save(); open(model, item.link) }
                PixelButton("Unlink", { model.notes?.unlink(noteId, item.link) }, color = Pixel.InkSoft, compact = true)
            }
        }
    }
}

@Composable
private fun LinkedRow(item: Linked, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.heightIn(min = Spacing.Target).clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "${item.title}, ${item.detail}" }
            .padding(vertical = Spacing.S),
    ) {
        Text(item.title, style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
        Text(item.detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

private fun open(model: AppModel, link: NoteLink) {
    when (link.kind) {
        NoteLinkKind.EVENT -> openRecord(model, RecordRef(RecordRef.EVENT, link.ref))
        NoteLinkKind.TASK -> jump(model, null) {
            model.open(Place.PLAN, false)
            model.planSection = PlanSection.TASKS
            model.openTask(link.ref)
        }
    }
}

@Composable
internal fun LinkPicker(model: AppModel, noteId: String, close: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val today = model.store.today
    val open = tasks(model).filter { item -> model.data.tasks.any { it.id == item.link.ref && it.isOpen } }
    val coming = events(model).filter { item -> model.data.events.any { it.id == item.link.ref && (it.repeat != null || it.endDay >= today) } }
    val found = (open + coming).filter { it.title.contains(query.trim(), ignoreCase = true) }.take(30)
    NavSheet("Link a task or event", close) {
        PixelField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = "Search", singleLine = true)
        if (found.isEmpty()) Text("No open task or coming event matches.", style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
        found.forEach { item -> LinkedRow(item, Modifier.fillMaxWidth()) { model.notes?.link(noteId, item.link); close() } }
    }
}
