package app.pokeplan.ui.plan.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import app.pokeplan.app.notes.NotesStore
import app.pokeplan.app.platform.NoteFile
import app.pokeplan.core.reward.Reward
import app.pokeplan.plan.notes.Note
import app.pokeplan.plan.notes.NoteFormat
import app.pokeplan.plan.notes.Quizzes
import app.pokeplan.plan.notes.QuizRead
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.BackHandler
import app.pokeplan.ui.FeedbackKind
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox

/** Where the Notes place is: the list, or one note being read, quizzed or edited. */
sealed interface NotesAt {
    data object Listing : NotesAt
    data class Reading(val id: String) : NotesAt
    data class Editing(val id: String) : NotesAt
    data class Quizzing(val id: String) : NotesAt
    data class Cards(val id: String) : NotesAt
}

private enum class NotesShelf(val label: String) { NOTES("Notes"), ARCHIVE("Archive"), TRASH("Trash") }

internal fun AppModel.rewarded(rewards: List<Reward>) {
    if (rewards.isNotEmpty()) say("1 Rare Candy and 5 Poké", FeedbackKind.REWARD)
}

@Composable
fun NotesView(model: AppModel) {
    LaunchedEffect(Unit) { model.openNotes() }
    val store = model.notes
    if (store == null) {
        if (model.notesLocked) EmptyState("Notes are locked on this run. Restart the phone.")
        return
    }
    BackHandler(enabled = model.notesAt != NotesAt.Listing) {
        val at = model.notesAt
        model.notesAt = when (at) {
            is NotesAt.Editing -> if (store.note(at.id) == null) NotesAt.Listing else NotesAt.Reading(at.id)
            is NotesAt.Quizzing -> NotesAt.Reading(at.id)
            is NotesAt.Cards -> NotesAt.Reading(at.id)
            else -> NotesAt.Listing
        }
    }
    if (model.incomingNotes.isNotEmpty()) return ImportBox(model, store)
    when (val at = model.notesAt) {
        NotesAt.Listing -> NoteList(model, store)
        is NotesAt.Reading -> NoteReader(model, store, at.id)
        is NotesAt.Editing -> NoteEditor(model, store, at.id)
        is NotesAt.Quizzing -> QuizScreen(model, store, at.id, cards = false)
        is NotesAt.Cards -> QuizScreen(model, store, at.id, cards = true)
    }
}

@Composable
private fun NoteList(model: AppModel, store: NotesStore) {
    var query by remember { mutableStateOf("") }
    var folder by remember { mutableStateOf<String?>(null) }
    var shelf by remember { mutableStateOf(NotesShelf.NOTES) }
    var exporting by remember { mutableStateOf(false) }
    var emptying by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val data = model.notesData
    val shown = data.listed(query, folder, archived = shelf == NotesShelf.ARCHIVE, trashed = shelf == NotesShelf.TRASH)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        TextBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelButton("New note", { model.notesAt = NotesAt.Editing(model.newNoteId()) }, compact = true)
                    model.noteFiles?.let { files ->
                        PixelButton("Import", {
                            files.pick { picked, problem -> if (problem != null) model.say(problem, FeedbackKind.ERROR) else model.incomingNotes = picked }
                        }, color = Pixel.InkSoft, compact = true)
                        PixelButton("Export all", { exporting = true }, color = Pixel.InkSoft, compact = true, enabled = data.notes.any { !it.trashed })
                    }
                    PixelButton("Copy format for AI", { clipboard.setText(AnnotatedString(NoteFormat.PROMPT)); model.say("Copied. Paste it to your AI.") }, color = Pixel.InkSoft, compact = true)
                }
                if (exporting) app.pokeplan.ui.screens.Confirm(
                    "Exported files are not encrypted. Anyone who gets them can read them.", "Export", "Cancel",
                    { exporting = false; model.say(model.noteFiles?.export(store.export().map { NoteFile(it.first, it.second) }).orEmpty()) }, { exporting = false },
                )
                PixelField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = "Search notes", singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelDropdown(NotesShelf.entries.toList(), shelf, { it?.label.orEmpty() }, { if (it != null) shelf = it })
                    if (data.folders.isNotEmpty()) PixelDropdown(listOf<String?>(null) + data.folders, folder, { it ?: "All folders" }, { folder = it })
                }
            }
        }
        if (shown.isEmpty()) EmptyState(
            if (query.isNotBlank() || folder != null) "Nothing matches" else if (shelf == NotesShelf.NOTES) "No notes yet" else "Nothing in ${shelf.label}",
            icon = "scope-lens",
        ) else TextBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                shown.forEach { n ->
                    RecordRow(
                        n.shownTitle, detail(n),
                        trail = {
                            if (n.trashed) PixelButton("Restore", { store.restore(n.id) }, color = Pixel.InkSoft, compact = true)
                        },
                        onClick = if (n.trashed) null else ({ model.notesAt = NotesAt.Reading(n.id) }), onClickLabel = "Open the note",
                    )
                }
                if (shelf == NotesShelf.TRASH) {
                    if (emptying) app.pokeplan.ui.screens.Confirm("Delete these notes for good? This cannot be undone.", "Delete", "Keep them", { store.emptyTrash(); emptying = false }, { emptying = false })
                    else PixelButton("Empty the Trash", { emptying = true }, color = Pixel.Danger, compact = true)
                }
            }
        }
    }
}

private fun detail(n: Note): String {
    val questions = (Quizzes.of(n.body) as? QuizRead.Ok)?.quiz?.questions?.size
    return listOfNotNull(
        "Pinned".takeIf { n.pinned }, n.folder.ifBlank { null }, n.tags.joinToString(", ") { "#$it" }.ifBlank { null },
        questions?.let { "$it questions" },
    ).joinToString(" · ")
}

/** One file at a time: a new note goes straight in; a known id asks; a broken file says why. */
@Composable
private fun ImportBox(model: AppModel, store: NotesStore) {
    val file = model.incomingNotes.first()
    val done = { model.incomingNotes = model.incomingNotes.drop(1) }
    val read = remember(file) { NoteFormat.read(file.name, file.text) }
    when (read) {
        is NoteFormat.Read.Bad -> TextBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text("${file.name} was not imported", style = MaterialTheme.typography.titleSmall)
                Text(read.problem, style = MaterialTheme.typography.bodyLarge)
                PixelButton("OK", done, compact = true)
            }
        }
        is NoteFormat.Read.Ok -> {
            // A zip names folders by path; a note that names none takes the path's.
            val note = read.note.copy(folder = read.note.folder.ifBlank { file.name.substringBeforeLast('/', "") })
            val take = { replace: Boolean ->
                val id = store.import(note, replace)
                done()
                if (model.incomingNotes.isEmpty()) { model.notesAt = NotesAt.Reading(id); model.say("Imported.") }
            }
            if (store.clashes(note)) TextBox {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    app.pokeplan.ui.screens.Confirm("\"${note.shownTitle}\" is already here.", "Replace", "Keep both", { take(true) }, { take(false) })
                }
            } else LaunchedEffect(file) { take(false) }
        }
    }
}
