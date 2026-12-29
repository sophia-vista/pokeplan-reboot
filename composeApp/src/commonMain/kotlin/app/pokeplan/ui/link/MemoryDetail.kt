package app.pokeplan.ui.link

import app.pokeplan.ui.theme.longText
import app.pokeplan.ui.integrations.aboutPrompt
import app.pokeplan.ui.integrations.startJournal
import app.pokeplan.ui.integrations.canStart
import app.pokeplan.ui.integrations.LinkedRecordsSection
import app.pokeplan.app.integrations.linksOf
import app.pokeplan.integrations.RecordRef
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.pokeplan.link.LinkRules
import app.pokeplan.link.Memory
import app.pokeplan.link.MemoryPhoto
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.integrations.linkMemoriesAvailable
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.theme.TextBox

private val accent get() = ModuleAccent.LINK.accent

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MemoryDetail(model: AppModel, memory: Memory, onEdit: () -> Unit, onPerson: (String) -> Unit, onChapter: (String) -> Unit) {
    val link = model.link
    val data = model.linkData
    val photos = link.photosOf(memory.id)
    val whenLine = listOf(if (memory.date.year != null) LinkRules.dateLabel(memory.date, app.pokeplan.ui.AppFormats.display) else "", memory.time).filter { it.isNotBlank() }.joinToString(", ")
    val people = memory.personIds.mapNotNull { id -> data.people.firstOrNull { it.id == id } }
    val chapters = memory.eraIds.mapNotNull { id -> data.eras.firstOrNull { it.id == id } }
    val events = if (linkMemoriesAvailable(model)) model.integrations.eventsOfMemory(memory.id).mapNotNull { k -> model.data.events.firstOrNull { it.id == k } } else emptyList()
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Text(link.memoryLabel(memory), style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
            Spacer(Modifier.height(Spacing.XS))
            if (whenLine.isNotBlank()) Text(whenLine, style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
            if (memory.place.isNotBlank()) Text(memory.place, style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
            if (memory.note.isNotBlank()) {
                Spacer(Modifier.height(Spacing.XS))
                Text(memory.note, style = MaterialTheme.typography.bodyMedium.longText(), color = Pixel.Ink)
            }
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(app.pokeplan.ui.theme.LocalOpenSections provides true) {
        if (photos.isNotEmpty()) GroupBox("Photos") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                PhotoGrid(photos) { openPhotos(model, photos, it) }
            }
        }
        if (people.isNotEmpty() || chapters.isNotEmpty() || events.isNotEmpty()) GroupBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                if (people.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    FieldLabel("People")
                    PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        people.forEach { p -> PixelButton(LinkRules.displayName(p), { onPerson(p.id) }, color = Pixel.InkSoft, compact = true) }
                    }
                }
                if (chapters.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    FieldLabel("Chapters")
                    PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        chapters.forEach { e -> PixelButton(e.title, { onChapter(e.id) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true) }
                    }
                }
                if (events.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    FieldLabel("Calendar events")
                    events.forEach { e -> RecordRow(e.title, e.day.short()) }
                }
            }
        }
        val tied = listOf(RecordRef.JOURNAL, RecordRef.BILL, RecordRef.CHORE, RecordRef.ACTIVITY)
        val self = RecordRef(RecordRef.MEMORY, memory.id)
        if (model.integrationData.linksOf(self).any { it.module in tied }) GroupBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) { LinkedRecordsSection(model, self, tied, editable = false) }
        }
        if (canStart(model, app.pokeplan.ui.screens.Module.CARE)) PixelButton(
            "Write about this", { startJournal(model, self, aboutPrompt(link.memoryLabel(memory))) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true,
        )
        PixelButton("Edit", onEdit, Modifier.fillMaxWidth(), accent, compact = true)
    }
}
