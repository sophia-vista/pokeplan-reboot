package app.pokeplan.ui.plan.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import app.pokeplan.app.notes.NotesStore
import app.pokeplan.app.platform.NoteFile
import app.pokeplan.plan.notes.Block
import app.pokeplan.plan.notes.BlockKind
import app.pokeplan.plan.notes.Inline
import app.pokeplan.plan.notes.MarkdownBlocks
import app.pokeplan.plan.notes.Note
import app.pokeplan.plan.notes.NoteFormat
import app.pokeplan.plan.notes.QuizRead
import app.pokeplan.plan.notes.Quizzes
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing

/** A line with its bold and italic shown and their marks gone. */
internal fun styled(text: String): AnnotatedString {
    val found = Inline.read(text)
    val plain = Inline.plain(text)
    fun shifted(at: Int) = at - found.marks.sumOf { m -> m.count { it < at } }
    return buildAnnotatedString {
        append(plain)
        found.spans.forEach { s -> addStyle(if (s.bold) SpanStyle(fontWeight = FontWeight.Bold) else SpanStyle(fontStyle = FontStyle.Italic), shifted(s.start), shifted(s.end)) }
    }
}

@Composable
internal fun NoteReader(model: AppModel, store: NotesStore, id: String) {
    val back = { model.notesBack(store) }
    val note = model.notesData.notes.firstOrNull { it.id == id && !it.trashed }
    if (note == null) return NotePage("Notes", back) { Text("That note is gone", Modifier.padding(Spacing.L)) }
    var more by remember { mutableStateOf(false) }
    var studying by remember { mutableStateOf(false) }
    val blocks = remember(note.body) { MarkdownBlocks.parse(note.body) }
    val quiz = remember(note.body) { Quizzes.of(note.body) }
    fun put(i: Int, b: Block) = store.write(note.copy(body = MarkdownBlocks.write(blocks.toMutableList().also { it[i] = b })))
    NotePage(
        note.folder.ifBlank { "Notes" }, back,
        actions = {
            PixelButton("Edit", { model.notesAt = NotesAt.Editing(id) }, color = Pixel.InkSoft, compact = true)
            PixelButton("More", { more = true }, color = Pixel.InkSoft, compact = true)
        },
        bottom = {
            if (quiz is QuizRead.Ok) PixelButton("Study, ${quiz.quiz.questions.size} questions", { studying = true }, Modifier.fillMaxWidth().padding(Spacing.M))
        },
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(note.shownTitle, style = MaterialTheme.typography.titleLarge)
            blocks.forEachIndexed { i, b -> ReadBlock(b) { put(i, b.toggled()) } }
            if (quiz is QuizRead.Bad) Text(quiz.problem, style = MaterialTheme.typography.bodyLarge, color = Pixel.Warning)
        }
    }
    if (studying) NavSheet("Study", { studying = false }) {
        SheetRow("Take the quiz") { studying = false; model.notesAt = NotesAt.Quizzing(id) }
        SheetRow("Flashcards") { studying = false; model.notesAt = NotesAt.Cards(id) }
    }
    if (more) NoteMenu(model, store, note) { more = false }
}

/** Pin, export, archive and delete, the same from reading and from typing. */
@Composable
internal fun NoteMenu(model: AppModel, store: NotesStore, note: Note, onClose: () -> Unit) {
    var exporting by remember { mutableStateOf(false) }
    NavSheet("Note", onClose) {
        if (exporting) app.pokeplan.ui.screens.Confirm(
            "The exported file is not encrypted. Anyone who gets it can read it.", "Export", "Cancel",
            { onClose(); model.say(model.noteFiles?.export(listOf(NoteFile(NoteFormat.fileName(note).substringAfterLast('/'), NoteFormat.write(note)))).orEmpty()) }, { exporting = false },
        ) else {
            SheetRow(if (note.pinned) "Unpin" else "Pin") { store.pin(note.id, !note.pinned); onClose() }
            if (model.noteFiles != null) SheetRow("Export") { exporting = true }
            SheetRow(if (note.archived) "Unarchive" else "Archive") { store.archive(note.id, !note.archived); onClose() }
            SheetRow("Delete") { onClose(); store.trash(note.id); model.notesAt = NotesAt.Listing; model.say("Moved to the Trash.") }
        }
    }
}

@Composable
private fun ReadBlock(b: Block, onToggle: () -> Unit) {
    val body = MaterialTheme.typography.bodyLarge
    val indent = Modifier.padding(start = Spacing.M * (b.prefix.takeWhile { it == ' ' }.length / 2))
    when (b.kind) {
        BlockKind.TEXT -> Text(styled(b.text), style = body)
        BlockKind.HEADING -> Text(styled(b.text), style = if (b.level <= 2) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall)
        BlockKind.BULLET -> Row(indent, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) { Text("•", style = body); Text(styled(b.text), style = body) }
        BlockKind.NUMBER -> Row(indent, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) { Text(b.prefix.trim(), style = body); Text(styled(b.text), style = body) }
        BlockKind.CHECK -> Row(indent, horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            app.pokeplan.ui.theme.PixelIconButton(if (b.done) "check" else "", if (b.done) "Untick ${b.text}" else "Tick ${b.text}", onToggle, if (b.done) Pixel.Green else Pixel.InkSoft)
            Text(styled(b.text), style = body)
        }
        BlockKind.REVEAL -> {
            var open by remember(b) { mutableStateOf(false) }
            Column(Modifier.fillMaxWidth().clickable(onClickLabel = if (open) "Hide the answer" else "Show the answer") { open = !open }, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text(styled(b.text), style = MaterialTheme.typography.titleSmall)
                Text(if (open) styled(b.answer) else AnnotatedString("Tap to see the answer"), style = body, color = if (open) Pixel.Ink else Pixel.InkSoft)
            }
        }
        BlockKind.RAW -> Text(b.text.lines().filterNot { it.startsWith("```") }.joinToString("\n"), style = MaterialTheme.typography.bodyMedium)
        BlockKind.QUIZ -> {}
    }
}
