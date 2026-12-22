package app.pokeplan.ui.plan.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.pokeplan.app.notes.NotesStore
import app.pokeplan.app.platform.NoteFile
import app.pokeplan.core.reward.Reward
import androidx.compose.foundation.layout.fillMaxSize
import app.pokeplan.plan.ListKind
import app.pokeplan.plan.notes.BlockKind
import app.pokeplan.plan.notes.Inline
import app.pokeplan.plan.notes.MarkdownBlocks
import app.pokeplan.plan.notes.Note
import app.pokeplan.plan.notes.NoteFormat
import app.pokeplan.plan.notes.QuizRead
import app.pokeplan.plan.notes.Quizzes
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.BackHandler
import app.pokeplan.ui.FeedbackKind
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.FormLabel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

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
        BackHandler { model.planSection = null }
        if (model.notesLocked) NotePage("Notes", { model.planSection = null }) { Text("Notes are locked on this run. Restart the phone.", Modifier.padding(Spacing.L)) }
        return
    }
    BackHandler { model.notesBack(store) }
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
    var searching by remember { mutableStateOf(false) }
    var folder by remember { mutableStateOf<String?>(null) }
    var shelf by remember { mutableStateOf(NotesShelf.NOTES) }
    var sheet by remember { mutableStateOf<ListSheet?>(null) }
    var asking by remember { mutableStateOf<ListSheet?>(null) }
    val clipboard = LocalClipboardManager.current
    val data = model.notesData
    val shown = data.listed(query, folder, archived = shelf == NotesShelf.ARCHIVE, trashed = shelf == NotesShelf.TRASH)
    val checklists = model.data.lists.filter { it.kind == ListKind.CHECKLIST && !it.archived }
    NotePage(
        folder ?: if (shelf == NotesShelf.NOTES) "Notes" else shelf.label,
        onBack = { model.planSection = null },
        actions = { app.pokeplan.ui.screens.PlanMenuKey(model) },
        floating = {
            if (shelf != NotesShelf.TRASH) PixelButton("+ New", { model.notesAt = NotesAt.Editing(model.newNoteId()) }, Modifier.align(Alignment.BottomEnd).padding(Spacing.L))
        },
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.M, vertical = Spacing.XS), horizontalArrangement = Arrangement.spacedBy(Spacing.S, Alignment.End)) {
            PixelButton("Folders", { sheet = ListSheet.FOLDERS }, color = Pixel.InkSoft, compact = true)
            PixelButton("Search", { searching = !searching; if (!searching) query = "" }, color = Pixel.InkSoft, compact = true)
            PixelButton("More", { sheet = ListSheet.MORE }, color = Pixel.InkSoft, compact = true)
        }
        if (searching) PixelField(query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = Spacing.M, vertical = Spacing.S), placeholder = "Search notes", singleLine = true)
        if (shelf == NotesShelf.TRASH && shown.isNotEmpty()) PixelButton("Empty the Trash", { asking = ListSheet.FOLDERS }, Modifier.padding(Spacing.M), Pixel.Danger, compact = true)
        if (shown.isEmpty()) Box(Modifier.padding(Spacing.L)) {
            Text(
                if (query.isNotBlank()) "Nothing matches" else if (shelf == NotesShelf.NOTES && folder == null) "No notes yet" else "Nothing here",
                style = MaterialTheme.typography.titleSmall, color = Pixel.InkSoft,
            )
        } else LazyVerticalGrid(
            if (data.settings.grid) GridCells.Adaptive(150.dp) else GridCells.Fixed(1), Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Spacing.M, end = Spacing.M, top = Spacing.M, bottom = 80.dp),
            horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            items(shown, key = { it.id }) { n -> NoteCard(n, onRestore = { store.restore(n.id) }) { model.notesAt = model.opening(n) } }
        }
    }
    val close = { sheet = null }
    when (sheet) {
        ListSheet.FOLDERS -> NavSheet("Folders", close) {
            val choose = { s: NotesShelf, f: String? -> shelf = s; folder = f; close() }
            SheetRow("All notes") { choose(NotesShelf.NOTES, null) }
            data.folders.forEach { f -> SheetRow(f) { choose(NotesShelf.NOTES, f) } }
            SheetRow("Archive") { choose(NotesShelf.ARCHIVE, null) }
            SheetRow("Trash") { choose(NotesShelf.TRASH, null) }
            if (checklists.isNotEmpty()) {
                FormLabel("Checklists")
                checklists.forEach { l -> SheetRow(l.name) { close(); model.openChecklist(l.id) } }
            }
        }
        ListSheet.MORE -> NavSheet("More", close) {
            model.noteFiles?.let { files ->
                SheetRow("Import a file") {
                    close()
                    files.pick { picked, problem -> if (problem != null) model.say(problem, FeedbackKind.ERROR) else model.incomingNotes = picked }
                }
                if (data.notes.any { !it.trashed }) SheetRow("Export all") { close(); asking = ListSheet.MORE }
            }
            SheetRow("Copy format for AI") { close(); clipboard.setText(AnnotatedString(NoteFormat.prompt(data.settings.choiceOnly))); model.say("Copied. Paste it to your AI.") }
        }
        null -> {}
    }
    if (asking == ListSheet.MORE) NavSheet("Export all", { asking = null }) {
        app.pokeplan.ui.screens.Confirm(
            "Exported files are not encrypted. Anyone who gets them can read them.", "Export", "Cancel",
            { asking = null; model.say(model.noteFiles?.export(store.export().map { NoteFile(it.first, it.second) }).orEmpty()) }, { asking = null },
        )
    }
    if (asking == ListSheet.FOLDERS) NavSheet("Trash", { asking = null }) {
        app.pokeplan.ui.screens.Confirm("Delete these notes for good? This cannot be undone.", "Delete", "Keep them", { store.emptyTrash(); asking = null }, { asking = null })
    }
}

private enum class ListSheet { FOLDERS, MORE }

@Composable
internal fun SheetRow(text: String, onClick: () -> Unit) = PixelButton(text, onClick, Modifier.fillMaxWidth(), Pixel.InkSoft)

/** A note as a card: a peek at its words, then its name and day. */
@Composable
private fun NoteCard(n: Note, onRestore: () -> Unit, onOpen: () -> Unit) {
    val preview = remember(n.body) {
        MarkdownBlocks.parse(n.body).filter { it.kind != BlockKind.QUIZ && it.kind != BlockKind.RAW && it.text.isNotBlank() }.take(6).joinToString("\n") { Inline.plain(it.text) }
    }
    Column(Modifier.clickable(enabled = !n.trashed, onClickLabel = "Open the note", onClick = onOpen), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Box(Modifier.fillMaxWidth().height(132.dp).background(Pixel.InkSoft.copy(alpha = 0.08f)).border(1.dp, Pixel.Border.copy(alpha = 0.6f)).padding(Spacing.S)) {
            Text(preview, style = MaterialTheme.typography.bodySmall, overflow = TextOverflow.Ellipsis)
        }
        Text(n.shownTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(listOf(day(n.updatedAtMillis), detail(n)).filter { it.isNotEmpty() }.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (n.trashed) PixelButton("Restore", onRestore, color = Pixel.InkSoft, compact = true)
    }
}

private fun day(millis: Long): String =
    kotlin.time.Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.currentSystemDefault()).date.let { "${it.day} ${it.month.name.take(3).lowercase().replaceFirstChar(Char::uppercase)}" }

/** A plain note opens ready to type; one with hidden answers or a quiz opens to read, so nothing shows by accident. */
internal fun AppModel.opening(n: Note): NotesAt =
    if (!notesData.settings.openToType || MarkdownBlocks.parse(n.body).any { it.kind == BlockKind.QUIZ || it.kind == BlockKind.REVEAL }) NotesAt.Reading(n.id) else NotesAt.Editing(n.id)

private fun detail(n: Note): String {
    val questions = (Quizzes.of(n.body) as? QuizRead.Ok)?.quiz?.questions?.size
    return listOfNotNull(
        "Pinned".takeIf { n.pinned }, n.folder.ifBlank { null }, questions?.let { "$it questions" },
    ).joinToString(", ")
}

/** One file at a time: a new note goes straight in; a known id asks; a broken file says why. */
@Composable
private fun ImportBox(model: AppModel, store: NotesStore) {
    val file = model.incomingNotes.first()
    val done = { model.incomingNotes = model.incomingNotes.drop(1) }
    val read = remember(file) { NoteFormat.read(file.name, file.text) }
    NotePage("Import", { done() }) { Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
    when (read) {
        is NoteFormat.Read.Bad -> {
                Text("${file.name} was not imported", style = MaterialTheme.typography.titleSmall)
                Text(read.problem, style = MaterialTheme.typography.bodyLarge)
                PixelButton("OK", done, compact = true)
        }
        is NoteFormat.Read.Ok -> {
            // A zip names folders by path; a note that names none takes the path's.
            val note = read.note.copy(folder = read.note.folder.ifBlank { file.name.substringBeforeLast('/', "") })
            val take = { replace: Boolean ->
                val id = store.import(note, replace)
                done()
                if (model.incomingNotes.isEmpty()) { model.notesAt = NotesAt.Reading(id); model.say("Imported.") }
            }
            if (store.clashes(note)) app.pokeplan.ui.screens.Confirm("\"${note.shownTitle}\" is already here.", "Replace", "Keep both", { take(true) }, { take(false) })
            else LaunchedEffect(file) { take(false) }
        }
    }
    } }
}

internal fun AppModel.notesBack(store: NotesStore) {
    when (val at = notesAt) {
        NotesAt.Listing -> planSection = null
        is NotesAt.Editing -> notesAt = store.note(at.id)?.let { n -> opening(n).takeIf { it is NotesAt.Reading } } ?: NotesAt.Listing
        is NotesAt.Quizzing -> notesAt = NotesAt.Reading(at.id)
        is NotesAt.Cards -> notesAt = NotesAt.Reading(at.id)
        is NotesAt.Reading -> notesAt = NotesAt.Listing
    }
}
