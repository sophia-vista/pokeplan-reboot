package app.pokeplan.ui.plan.notes

import app.pokeplan.ui.screens.ScreenSwitch
import app.pokeplan.ui.screens.SwipeRow
import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.screens.Rule
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.style.TextOverflow
import app.pokeplan.app.notes.NotesStore
import app.pokeplan.app.platform.NoteFile
import app.pokeplan.core.reward.Reward
import app.pokeplan.plan.ListKind
import app.pokeplan.plan.notes.BlockKind
import app.pokeplan.plan.notes.Inline
import app.pokeplan.plan.notes.MarkdownBlocks
import app.pokeplan.plan.notes.Note
import app.pokeplan.plan.notes.NoteFields
import app.pokeplan.plan.notes.NoteFormat
import app.pokeplan.plan.notes.QuizRead
import app.pokeplan.plan.notes.Quizzes
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.BackHandler
import app.pokeplan.ui.FeedbackKind
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.key
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.pokeplan.kit.plural
import app.pokeplan.plan.notes.NoteSort
import app.pokeplan.plan.notes.NoteType
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.screens.FormLabel
import app.pokeplan.ui.screens.PageFoot
import app.pokeplan.ui.screens.PlanMenuKey
import app.pokeplan.ui.screens.PullRevealSlot
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.pullReveal
import app.pokeplan.ui.screens.rememberPullReveal
import app.pokeplan.ui.screens.stillMotion
import androidx.compose.foundation.lazy.rememberLazyListState
import app.pokeplan.ui.theme.KeyLabel
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.focusRing
import app.pokeplan.ui.theme.PixelKey
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

sealed interface NotesAt {
    data object Listing : NotesAt
    data class Reading(val id: String) : NotesAt
    data class Editing(val id: String, val type: NoteType? = null) : NotesAt
    data class Quizzing(val id: String, val overview: Boolean = false) : NotesAt
    data class Cards(val id: String, val overview: Boolean = false) : NotesAt
    data class Questions(val id: String) : NotesAt
    data class Viewing(val id: String, val file: String) : NotesAt
    data class Asking(val id: String, val at: Int) : NotesAt
}

private enum class NotesShelf(val label: String) { NOTES("Notes"), ARCHIVE("Archive"), TRASH("Trash") }

internal fun AppModel.rewarded(rewards: List<Reward>) {
    if (rewards.isNotEmpty()) say("1 Exp. Candy and 5 Poké", FeedbackKind.REWARD)
}

@Composable
fun NotesView(model: AppModel, onClose: (() -> Unit)? = null) {
    LaunchedEffect(Unit) { model.openNotes() }
    val close = onClose ?: { model.planSection = null }
    val store = model.notes
    if (store == null) {
        BackHandler(onBack = close)
        if (model.notesLocked) NotePage("Notes", close) { Text("Notes are locked on this run. Restart the phone.", Modifier.padding(Spacing.Page)) }
        return
    }
    val list = remember { ListState() }
    val back = { if (model.notesAt == NotesAt.Listing && list.shelf != NotesShelf.NOTES) list.shelf = NotesShelf.NOTES else if (model.notesAt == NotesAt.Listing && onClose != null) onClose() else model.notesBack() }
    BackHandler { back() }
    if (model.incomingNotes.isNotEmpty()) return ImportBox(model, store)
    ScreenSwitch(model.notesAt, depth = { it.depth }, key = { it.screen }, forgets = { it != NotesAt.Listing }) { at -> when (at) {
        NotesAt.Listing -> NoteList(model, store, list, back)
        is NotesAt.Reading -> key(at.id) { NoteScreen(model, store, at.id, fresh = false) }
        is NotesAt.Editing -> key(at.id) { NoteScreen(model, store, at.id, fresh = true, newType = at.type) }
        is NotesAt.Quizzing -> QuizScreen(model, store, at.id, at.overview)
        is NotesAt.Cards -> CardsScreen(model, store, at.id, at.overview)
        is NotesAt.Questions -> QuestionList(model, at.id)
        is NotesAt.Viewing -> key(at) { FileViewer(model, store, at.id, at.file) }
        is NotesAt.Asking -> key(at) { QuestionPage(model, store, at.id, at.at) }
    } }
}

private val NotesAt.depth: Int get() = when (this) {
    NotesAt.Listing -> 0
    is NotesAt.Reading, is NotesAt.Editing -> 1
    is NotesAt.Asking -> 3
    else -> 2
}

private val NotesAt.screen: Any get() = when (this) {
    is NotesAt.Quizzing -> "Quizzing $id"
    is NotesAt.Cards -> "Cards $id"
    else -> this
}

private class ListState {
    var query by mutableStateOf("")
    var folder by mutableStateOf<String?>(null)
    var shelf by mutableStateOf(NotesShelf.NOTES)
    var type by mutableStateOf<NoteType?>(null)
}

@Composable
private fun NoteList(model: AppModel, store: NotesStore, list: ListState, back: () -> Unit) {
    var exporting by remember { mutableStateOf(false) }
    var emptying by remember { mutableStateOf(false) }
    var choosingType by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val data = model.notesData
    val shelf = list.shelf
    val folders = data.folders
    val folder = list.folder?.takeIf { shelf == NotesShelf.NOTES && it in folders }
    val type = list.type
    val shown = data.listed(list.query, folder, archived = shelf == NotesShelf.ARCHIVE, trashed = shelf == NotesShelf.TRASH).filter { type == null || it.shownType == type }
    val checklists = model.data.lists.filter { it.kind == ListKind.CHECKLIST && !it.archived }
    val scroll = rememberLazyListState()
    val reveal = rememberPullReveal(scroll, keepOpen = { list.query.isNotBlank() }, onClose = { list.query = "" })
    LaunchedEffect(Unit) { if (list.query.isNotBlank()) reveal.show() }
    val reduce = model.stillMotion()
    NotePage(
        shelf.label, back,
        actions = {
            PlanMenuKey(model) { close ->
                MenuLine("Search") { close(); reveal.show() }
                MenuLine("New from a type") { close(); choosingType = true }
                FormLabel("Show")
                NotesShelf.entries.forEach { s -> MenuLine(if (s == NotesShelf.NOTES) "All notes" else s.label, selected = shelf == s) { close(); list.shelf = s; list.folder = null } }
                FormLabel("Type")
                (listOf<NoteType?>(null) + NoteType.entries).forEach { t -> MenuLine(t?.label ?: "All types", selected = type == t) { close(); list.type = t } }
                FormLabel("Sort by")
                NoteSort.entries.forEach { s -> MenuLine(sortName(s), selected = data.settings.sort == s) { close(); store.settings(data.settings.copy(sort = s)) } }
                FormLabel("Files")
                model.noteFiles?.let { files ->
                    MenuLine("Import a file") {
                        close()
                        files.pick { picked, problem -> if (problem != null) model.say(problem, FeedbackKind.ERROR) else model.incomingNotes = picked }
                    }
                    if (data.notes.any { !it.trashed }) MenuLine("Export all") { close(); exporting = true }
                }
                MenuLine("Copy format for AI") { close(); clipboard.setText(AnnotatedString(NoteFormat.prompt(data.settings.choiceOnly))); model.say("Copied. Paste it to your AI.") }
                if (checklists.isNotEmpty()) {
                    FormLabel("Checklists")
                    checklists.forEach { l -> MenuLine(l.name) { close(); model.openChecklist(l.id) } }
                }
            }
        },
        bottom = {
            if (shelf == NotesShelf.NOTES) PageFoot { PixelButton("New note", { model.notesAt = NotesAt.Editing(model.newNoteId()) }, Modifier.weight(1f), main = true) }
            else if (shelf == NotesShelf.TRASH && data.notes.any { it.trashed }) PageFoot { PixelButton("Empty the Trash", { emptying = true }, Modifier.weight(1f), Pixel.Danger) }
        },
    ) {
        if (reveal.open) UpTo { reveal.close() }
        PullRevealSlot(reveal, reduce) {
            PixelField(list.query, { list.query = it }, Modifier.fillMaxWidth().padding(start = Spacing.Page, end = Spacing.Page, top = Spacing.L), placeholder = "Search notes", singleLine = true)
        }
        if (shelf == NotesShelf.NOTES && folders.isNotEmpty()) Row(
            Modifier.fillMaxWidth().padding(top = Spacing.M).horizontalScroll(rememberScrollState()).padding(horizontal = Spacing.Page),
            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            (listOf<String?>(null) + folders).forEach { f -> FolderKey(f ?: "All", folder == f) { list.folder = f } }
        }
        if (type != null) PixelButton("${type.label} only. Show all types", { list.type = null }, Modifier.padding(start = Spacing.Page, end = Spacing.Page, top = Spacing.M), Pixel.InkSoft, compact = true, maxLines = 2)
        if (shown.isEmpty()) Text(
            if (list.query.isNotBlank()) "Nothing matches" else if (shelf == NotesShelf.NOTES && folder == null && type == null) "No notes yet" else "Nothing here",
            Modifier.padding(horizontal = Spacing.Page, vertical = Spacing.Section), style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft,
        ) else LazyColumn(Modifier.fillMaxWidth().weight(1f).padding(top = Spacing.S).pullReveal(reveal), state = scroll, contentPadding = PaddingValues(horizontal = Spacing.Page)) {
            val pinned = if (shelf == NotesShelf.TRASH) emptyList() else shown.filter { it.pinned }
            val rest = shown - pinned.toSet()
            val groups = listOf("Pinned" to pinned, (if (data.settings.sort == NoteSort.EDITED) "Recent" else "Notes") to rest)
            groups.filter { it.second.isNotEmpty() }.forEach { (heading, notes) ->
                if (shelf != NotesShelf.TRASH) item(key = "heading $heading") {
                    Text(heading, Modifier.padding(top = Spacing.M, bottom = Spacing.XS).semantics { heading() }, style = MaterialTheme.typography.titleSmall)
                }
                items(notes, key = { it.id }) { n ->
                    val row: @Composable () -> Unit = { NoteRow(n, onRestore = { store.restore(n.id) }) { model.notesAt = NotesAt.Reading(n.id) } }
                    if (n.trashed) row()
                    else SwipeRow({ trashNote(model, store, n.id) }, "Delete note", model.stillMotion()) { row() }
                }
            }
        }
    }
    if (choosingType) NavSheet("New from a type", { choosingType = false }) {
        NoteType.entries.filter { NoteFields.of(it).isNotEmpty() || NoteFields.starting(it).isNotEmpty() }.forEach { t ->
            SheetRow(t.label) { choosingType = false; model.notesAt = NotesAt.Editing(model.newNoteId(), t) }
        }
    }
    if (exporting) NavSheet("Export all", { exporting = false }) {
        Text("Exported files are not encrypted. Anyone who gets them can read them.", style = MaterialTheme.typography.bodyLarge)
        PixelButton("Export", { exporting = false; model.say(model.noteFiles?.export(noteExport(model, store.export())).orEmpty()) }, Modifier.fillMaxWidth(), Pixel.Danger)
    }
    if (emptying) NavSheet("Trash", { emptying = false }) {
        app.pokeplan.ui.screens.Confirm("Delete these notes for good? This cannot be undone.", "Delete", "Keep them", { store.emptyTrash(); emptying = false }, { emptying = false })
    }
}

internal fun trashNote(model: AppModel, store: NotesStore, id: String) {
    val pinned = store.note(id)?.pinned == true
    store.trash(id)
    model.offerUndo("Moved to the Trash.") { store.restore(id); if (pinned) store.pin(id, true) }
}

@Composable
internal fun MenuLine(text: String, selected: Boolean = false, glyph: String? = null, tint: Color = Pixel.Ink, enabled: Boolean = true, onClick: () -> Unit) {
    val shown = if (enabled) tint else Pixel.InkSoft.copy(alpha = 0.55f)
    Row(
        Modifier.fillMaxWidth().heightIn(min = Spacing.Target).focusRing(DialogueShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { this.selected = selected }.padding(horizontal = Spacing.S),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        if (glyph != null) app.pokeplan.ui.Glyph(glyph, shown, size = 20.dp)
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = shown)
        if (selected) Box(Modifier.size(Spacing.S).background(Pixel.Ink))
    }
}

@Composable
internal fun SheetRow(text: String, selected: Boolean = false, onClick: () -> Unit) =
    PixelKey(onClick, Modifier.fillMaxWidth().semantics { this.selected = selected }, key = if (selected) ModuleAccent.PLAN.accent else Pixel.InkSoft, selected = selected) { look -> KeyLabel(text, look) }

@Composable
private fun FolderKey(name: String, chosen: Boolean, onClick: () -> Unit) =
    PixelKey(onClick, Modifier.semantics { selected = chosen }, key = if (chosen) ModuleAccent.PLAN.accent else Pixel.InkSoft, main = chosen, compact = true) { look -> KeyLabel(name, look) }

@Composable
private fun NoteRow(n: Note, onRestore: () -> Unit, onOpen: () -> Unit) {
    val preview = remember(n.title, n.body) {
        val words = MarkdownBlocks.parse(n.body).filter { it.editable && it.text.isNotBlank() }
        words.drop(if (n.title.isBlank()) 1 else 0).firstOrNull()?.text?.let(Inline::plain).orEmpty()
    }
    val type = remember(n) { n.shownType }
    val ticks = remember(n.body) { n.ticks }
    val detail = remember(n) {
        val questions = (Quizzes.of(n.body) as? QuizRead.Ok)?.quiz?.questions?.size?.takeIf { type == NoteType.REVIEWER }
        listOfNotNull(dayWords(n.updatedAtMillis), n.folder.ifBlank { null }, questions?.let { plural(it, "question") }).joinToString(", ")
    }
    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().rowTap("Open the note", onClick = onOpen, enabled = !n.trashed).padding(vertical = Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.XS),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(n.shownTitle, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (type != NoteType.PLAIN) Text(
                    type.label, Modifier.border(1.dp, ModuleAccent.PLAN.accent).padding(horizontal = Spacing.S, vertical = Spacing.Tight),
                    style = MaterialTheme.typography.bodyMedium, color = ModuleAccent.PLAN.accent,
                )
            }
            val second = if (type == NoteType.CHECKLIST && ticks.second > 0) "${ticks.first} of ${ticks.second} ticked" else fieldSummary(type, n.fields).ifEmpty { preview }
            if (second.isNotEmpty()) Text(second, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        if (n.trashed) PixelButton("Restore", onRestore, Modifier.padding(bottom = Spacing.M), Pixel.InkSoft, compact = true)
        Rule()
    }
}

internal fun dayWords(millis: Long, now: Long = kotlin.time.Clock.System.now().toEpochMilliseconds()): String {
    val zone = TimeZone.currentSystemDefault()
    val date = kotlin.time.Instant.fromEpochMilliseconds(millis).toLocalDateTime(zone).date
    val today = kotlin.time.Instant.fromEpochMilliseconds(now).toLocalDateTime(zone).date
    return when {
        date == today -> "Today"
        date == today.minus(1, DateTimeUnit.DAY) -> "Yesterday"
        date.year == today.year -> app.pokeplan.ui.AppFormats.dayMonth(date)
        else -> app.pokeplan.ui.AppFormats.dayMonthYear(date)
    }
}

internal fun sortName(sort: NoteSort) = when (sort) { NoteSort.EDITED -> "Last edited"; NoteSort.CREATED -> "Date made"; NoteSort.TITLE -> "Title" }

@Composable
private fun ImportBox(model: AppModel, store: NotesStore) {
    if (model.incomingNotes.any { it.bytes != null }) {
        LaunchedEffect(Unit) {
            takeAttachments(model, model.incomingNotes)
            model.incomingNotes = model.incomingNotes.filter { it.bytes == null }
        }
        return
    }
    val file = model.incomingNotes.firstOrNull() ?: return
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

internal fun AppModel.notesBack() {
    when (val at = notesAt) {
        NotesAt.Listing -> planSection = null
        is NotesAt.Quizzing -> notesAt = if (at.overview) at.copy(overview = false) else NotesAt.Reading(at.id)
        is NotesAt.Cards -> notesAt = if (at.overview) at.copy(overview = false) else NotesAt.Reading(at.id)
        is NotesAt.Questions -> notesAt = NotesAt.Reading(at.id)
        is NotesAt.Viewing -> notesAt = NotesAt.Reading(at.id)
        is NotesAt.Asking -> notesAt = NotesAt.Questions(at.id)
        is NotesAt.Reading, is NotesAt.Editing -> notesAt = NotesAt.Listing
    }
}
