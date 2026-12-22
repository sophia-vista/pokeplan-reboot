package app.pokeplan.ui.plan.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import app.pokeplan.app.notes.NotesStore
import app.pokeplan.app.platform.NoteFile
import app.pokeplan.kit.plural
import app.pokeplan.plan.notes.Block
import app.pokeplan.plan.notes.BlockKind
import app.pokeplan.plan.notes.Inline
import app.pokeplan.plan.notes.MarkdownBlocks
import app.pokeplan.plan.notes.Note
import app.pokeplan.plan.notes.NoteFormat
import app.pokeplan.plan.notes.NoteType
import app.pokeplan.ui.screens.FormLabel
import app.pokeplan.plan.notes.QuizRead
import app.pokeplan.plan.notes.Quizzes
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.PageFoot
import app.pokeplan.ui.screens.PlanMenuKey
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TickButton
import app.pokeplan.ui.theme.focusRing
import kotlinx.coroutines.delay

/** A block with a number that stays its own while lines are added and removed around it. */
private data class Line(val key: Int, val block: Block)

/** A line with its bold and italic shown and their marks gone. */
private fun styled(text: String): AnnotatedString {
    val found = Inline.read(text)
    fun shifted(at: Int) = at - found.marks.sumOf { m -> m.count { it < at } }
    return buildAnnotatedString {
        append(Inline.plain(text))
        found.spans.forEach { s -> addStyle(if (s.bold) SpanStyle(fontWeight = FontWeight.Bold) else SpanStyle(fontStyle = FontStyle.Italic), shifted(s.start), shifted(s.end)) }
    }
}

/** Bold and italic drawn as they look, with their marks out of sight. */
private val hideMarks = VisualTransformation { source ->
    val text = source.text
    val hidden = Inline.read(text).marks.flatMap { it.toList() }.toSet()
    val toShown = IntArray(text.length + 1)
    val toSource = mutableListOf<Int>()
    for (i in text.indices) {
        toShown[i] = toSource.size
        if (i !in hidden) toSource += i
    }
    toShown[text.length] = toSource.size
    toSource += text.length
    TransformedText(styled(text), object : OffsetMapping {
        override fun originalToTransformed(offset: Int) = toShown[offset.coerceIn(0, text.length)]
        override fun transformedToOriginal(offset: Int) = toSource[offset.coerceIn(0, toSource.lastIndex)]
    })
}

private fun tagsOf(text: String) = text.split(',').map { it.trim() }.filter { it.isNotEmpty() }

/**
 * One note, read and written on the same page (`MODULES/PLAN.md` "Notes"). Every line is a text box, so a tap starts writing where
 * it lands; check boxes and hidden answers take their own tap. [fresh] is a new note, which opens ready to type.
 * Only what the player changes is written back, and a line the page does not know keeps the text it was read from.
 */
@Composable
internal fun NoteScreen(model: AppModel, store: NotesStore, id: String, fresh: Boolean) {
    val back = { model.notesBack() }
    val stored = model.notesData.notes.firstOrNull { it.id == id && !it.trashed }
    if (stored == null && !fresh) return NotePage("Note", back) { Text("That note is gone", Modifier.padding(Spacing.Page)) }
    val start = remember(id) { store.note(id) ?: Note(id) }
    var title by remember(id) { mutableStateOf(start.title) }
    var folder by remember(id) { mutableStateOf(start.folder) }
    var tags by remember(id) { mutableStateOf(start.tags.joinToString(", ")) }
    var next by remember(id) { mutableStateOf(0) }
    var lines by remember(id) { mutableStateOf(MarkdownBlocks.parse(start.body).map { Line(next++, it) }) }
    var focused by remember(id) { mutableStateOf<Int?>(null) }
    var selection by remember(id) { mutableStateOf(TextRange.Zero) }
    var wanted by remember(id) { mutableStateOf(if (fresh && start.body.isEmpty()) lines.firstOrNull()?.key else null) }
    var writing by remember(id) { mutableStateOf(fresh) }
    // The empty line a tap under the text made: not part of the note until something is typed in it.
    var opened by remember(id) { mutableStateOf<Int?>(null) }
    var touched by remember(id) { mutableStateOf(false) }

    fun body(): String {
        val last = lines.lastOrNull()
        val spare = last != null && last.key == opened && last.block.kind == BlockKind.TEXT && last.block.text.isEmpty()
        return MarkdownBlocks.write((if (spare) lines.dropLast(1) else lines).map { it.block })
    }

    fun save() {
        val words = body()
        if (!touched) touched = title != start.title || folder != start.folder || tags != start.tags.joinToString(", ") || words != start.body
        if (!touched) return
        // Read at the moment of saving, so a pin or an archive made meanwhile is kept.
        val now = store.note(id) ?: start
        model.rewarded(store.write(now.copy(title = title.trim(), folder = folder.trim(), tags = tagsOf(tags), body = words)))
    }
    // Saved a moment after the typing stops, and on leaving: each save seals the whole document.
    LaunchedEffect(title, folder, tags, lines) { delay(800); save() }
    DisposableEffect(id) { onDispose { save() } }

    fun replace(key: Int, block: Block) { lines = lines.map { if (it.key == key) it.copy(block = block) else it } }

    fun insertAfter(key: Int?, blocks: List<Block>) {
        val added = blocks.map { Line(next++, it) }
        val at = lines.indexOfFirst { it.key == key }.let { if (it < 0) lines.size else it + 1 }
        lines = lines.take(at) + added + lines.drop(at)
        wanted = added.last().key
    }

    /** Enter starts the next line of the same kind; on an empty list line it ends the list. */
    fun typed(line: Line, text: String) {
        if ('\n' !in text) return replace(line.key, line.block.withText(text))
        val parts = text.split('\n')
        val b = line.block
        val listed = b.kind == BlockKind.BULLET || b.kind == BlockKind.NUMBER || b.kind == BlockKind.CHECK
        if (listed && text == "\n") return replace(line.key, b.becomes(BlockKind.TEXT))
        replace(line.key, b.withText(parts.first()))
        insertAfter(line.key, parts.drop(1).map { p ->
            when (b.kind) {
                BlockKind.BULLET -> Block(b.kind, p, b.prefix)
                BlockKind.CHECK -> Block(b.kind, p, b.prefix.replace("[x]", "[ ]").replace("[X]", "[ ]"))
                BlockKind.NUMBER -> Block(b.kind, p, b.prefix.filter { it.isDigit() }.toIntOrNull()?.let { b.prefix.replace(it.toString(), (it + 1).toString()) } ?: b.prefix)
                else -> Block(BlockKind.TEXT, p)
            }
        })
    }

    val current = lines.firstOrNull { it.key == focused }?.takeIf { it.block.kind != BlockKind.QUIZ && it.block.kind != BlockKind.RAW }

    fun turn(kind: BlockKind) {
        val line = current ?: return insertAfter(null, listOf(Block(BlockKind.TEXT).becomes(kind)))
        replace(line.key, line.block.becomes(if (line.block.kind == kind) BlockKind.TEXT else kind))
        // A hidden answer that stops being one keeps its answer, as lines below.
        val answer = line.block.answer.takeIf { line.block.kind == BlockKind.REVEAL && it.isNotBlank() } ?: return
        insertAfter(line.key, answer.trim('\n').split('\n').map { Block(BlockKind.TEXT, it) })
    }

    /** The bold or italic span the selection sits in, if any: its sign is lit, and a tap takes the marks away. */
    fun spanAt(bold: Boolean): Inline.Span? = current?.let { line -> Inline.read(line.block.text).spans.firstOrNull { it.bold == bold && selection.min >= it.start && selection.max <= it.end } }

    fun wrap(bold: Boolean) {
        val line = current ?: return
        val t = line.block.text
        val width = if (bold) 2 else 1
        spanAt(bold)?.let { s -> return replace(line.key, line.block.withText(t.substring(0, s.start - width) + t.substring(s.start, s.end) + t.substring(s.end + width))) }
        val from = selection.min.coerceIn(0, t.length)
        val to = selection.max.coerceIn(0, t.length)
        if (from == to) return model.say("Select some words first.")
        val mark = if (bold) "**" else "*"
        replace(line.key, line.block.withText(t.substring(0, from) + mark + t.substring(from, to) + mark + t.substring(to)))
    }

    var filing by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var studying by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val quiz = remember(start.body) { Quizzes.of(start.body) }
    // Study and quizzes are a Reviewer's alone; the type never touches the words.
    val type = stored?.shownType
    val reviewer = type == NoteType.REVIEWER
    val questions = { save(); model.notesAt = NotesAt.Questions(id) }

    NotePage(
        "Note", { save(); back() },
        actions = {
            if (writing) PixelButton("Done", { focusManager.clearFocus(); writing = false; focused = null; save() }, color = Pixel.InkSoft, compact = true)
            else PlanMenuKey(model) { close ->
                if (reviewer) MenuLine("Quiz questions") { close(); questions() }
                MenuLine("Folder and tags") { close(); filing = true }
                if (stored != null) {
                    MenuLine(if (stored.pinned) "Unpin" else "Pin") { save(); store.pin(id, !stored.pinned); close() }
                    if (model.noteFiles != null) MenuLine("Export") { close(); save(); exporting = true }
                    MenuLine(if (stored.archived) "Unarchive" else "Archive") { save(); store.archive(id, !stored.archived); close() }
                    MenuLine("Delete") { close(); save(); store.trash(id); model.notesAt = NotesAt.Listing; model.say("Moved to the Trash.") }
                    FormLabel("Type")
                    NoteType.entries.forEach { t -> MenuLine(t.label, selected = type == t) { save(); store.setType(id, t); close() } }
                }
            }
        },
        bottom = {
            if (writing) FormatRow {
                Sign("Bold", spanAt(true) != null, { wrap(true) }) { Text("B", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = it) }
                Sign("Italic", spanAt(false) != null, { wrap(false) }) { Text("I", style = MaterialTheme.typography.titleSmall.copy(fontStyle = FontStyle.Italic), color = it) }
                listOf("H" to ("Heading" to BlockKind.HEADING), "•" to ("Bullet" to BlockKind.BULLET), "1." to ("Number" to BlockKind.NUMBER)).forEach { (sign, what) ->
                    Sign(what.first, current?.block?.kind == what.second, { turn(what.second) }) { Text(sign, style = MaterialTheme.typography.titleSmall, color = it) }
                }
                Sign("Check line", current?.block?.kind == BlockKind.CHECK, { turn(BlockKind.CHECK) }) { Box(Modifier.size(16.dp).border(2.dp, it)) }
                Sign("Hidden answer", current?.block?.kind == BlockKind.REVEAL, { turn(BlockKind.REVEAL) }) { Text("?", style = MaterialTheme.typography.titleSmall, color = it) }
                Sign("Remove line", false, { current?.let { c -> lines = lines.filterNot { it.key == c.key }; focused = null } }) {
                    app.pokeplan.ui.Glyph("close", if (current == null) Pixel.Border else Pixel.Danger, size = 16.dp)
                }
            } else if (reviewer && quiz is QuizRead.Ok) PageFoot {
                PixelButton("Study, ${plural(quiz.quiz.questions.size, "question")}", { studying = true }, Modifier.weight(1f), main = true)
            }
        },
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.Page, vertical = Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            BasicTextField(
                title, { title = it.take(Note.MAX_TITLE).replace("\n", " ") },
                Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) { writing = true; focused = null } }.semantics { contentDescription = "Title" },
                textStyle = MaterialTheme.typography.titleLarge.copy(color = Pixel.Ink), cursorBrush = SolidColor(Pixel.Ink),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                decorationBox = { inner -> Box { if (title.isEmpty()) Text("Title", style = MaterialTheme.typography.titleLarge, color = Pixel.InkSoft); inner() } },
            )
            Text(
                listOf(folder.trim(), if (stored == null) "" else dayWords(stored.updatedAtMillis)).filter { it.isNotEmpty() }.joinToString(", "),
                Modifier.padding(bottom = Spacing.M), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
            )
            lines.forEach { line ->
                key(line.key) {
                    NoteLine(
                        line.block, wanted == line.key, onWanted = { wanted = null },
                        onFocus = { focused = line.key; writing = true }, onSelect = { selection = it },
                        only = lines.size == 1, onText = { typed(line, it) }, onAnswer = { replace(line.key, line.block.withAnswer(it)) }, onToggle = { replace(line.key, line.block.toggled()) },
                        onQuiz = if (reviewer) questions else null,
                    )
                }
            }
            if (reviewer && quiz is QuizRead.Bad) Text(quiz.problem, style = MaterialTheme.typography.bodyLarge, color = Pixel.Warning)
            // A tap on the empty page below carries on writing.
            Box(Modifier.fillMaxWidth().height(160.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Keep writing") {
                val last = lines.lastOrNull()
                writing = true
                if (last != null && last.block.kind == BlockKind.TEXT && last.block.text.isEmpty()) wanted = last.key
                else { insertAfter(null, listOf(Block(BlockKind.TEXT))); opened = lines.last().key }
            }.semantics { contentDescription = "Keep writing" })
        }
    }
    if (studying) NavSheet("Study", { studying = false }) {
        SheetRow("Take the quiz") { studying = false; model.notesAt = NotesAt.Quizzing(id) }
        SheetRow("Flashcards") { studying = false; model.notesAt = NotesAt.Cards(id) }
    }
    if (filing) NavSheet("Folder and tags", { filing = false; save() }) {
        PixelField(folder, { folder = it }, Modifier.fillMaxWidth(), placeholder = "Folder", singleLine = true)
        PixelField(tags, { tags = it }, Modifier.fillMaxWidth(), placeholder = "Tags, with commas", singleLine = true)
    }
    if (exporting) store.note(id)?.let { n ->
        NavSheet("Export", { exporting = false }) {
            app.pokeplan.ui.screens.Confirm(
                "The exported file is not encrypted. Anyone who gets it can read it.", "Export", "Cancel",
                { exporting = false; model.say(model.noteFiles?.export(listOf(NoteFile(NoteFormat.fileName(n).substringAfterLast('/'), NoteFormat.write(n)))).orEmpty()) }, { exporting = false },
            )
        }
    }
}

/** The one row of format signs above the keyboard. */
@Composable
private fun FormatRow(signs: @Composable RowScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(Pixel.InkSoft.copy(alpha = 0.12f))) {
        HorizontalDivider(color = Pixel.Border)
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.S, vertical = Spacing.XS), content = signs)
    }
}

/** One sign of the row. A tap leaves the cursor where it is; the lit one is filled and says so. */
@Composable
private fun RowScope.Sign(name: String, on: Boolean, onClick: () -> Unit, draw: @Composable (androidx.compose.ui.graphics.Color) -> Unit) {
    Box(
        Modifier.weight(1f).heightIn(min = Spacing.Target).background(if (on) Pixel.Panel else androidx.compose.ui.graphics.Color.Transparent)
            .focusRing(app.pokeplan.ui.theme.DialogueShape).clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = name; role = Role.Button; selected = on; onClick { onClick(); true } },
        contentAlignment = Alignment.Center,
    ) { draw(if (on) app.pokeplan.ui.theme.ModuleAccent.PLAN.accent else Pixel.Ink) }
}

@Composable
private fun NoteLine(
    block: Block, wantsFocus: Boolean, onWanted: () -> Unit, onFocus: () -> Unit, onSelect: (TextRange) -> Unit,
    onText: (String) -> Unit, onAnswer: (String) -> Unit, onToggle: () -> Unit, only: Boolean, onQuiz: (() -> Unit)?,
) {
    val body = MaterialTheme.typography.bodyLarge
    val indent = Modifier.padding(start = Spacing.M * (block.prefix.takeWhile { it == ' ' }.length / 2))
    when (block.kind) {
        // The block is kept as written; its questions are changed on their own pages.
        BlockKind.QUIZ -> {
            val count = remember(block.text) { (Quizzes.parse(block.text) as? QuizRead.Ok)?.quiz?.questions?.size }
            val words = if (count == null) "Quiz" else "Quiz, ${plural(count, "question")}"
            val open = if (onQuiz == null) Modifier else Modifier.clickable(role = Role.Button, onClickLabel = "Change the questions", onClick = onQuiz)
            Column(Modifier.fillMaxWidth().then(open).padding(top = Spacing.S)) {
                HorizontalDivider(color = Pixel.Border)
                Row(Modifier.fillMaxWidth().heightIn(min = Spacing.Target), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Text(words, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    if (onQuiz != null) app.pokeplan.ui.Glyph("chevron-right", Pixel.InkSoft, size = 16.dp)
                }
            }
        }
        BlockKind.RAW -> Text(block.text.lines().filterNot { it.startsWith("```") }.joinToString("\n"), style = MaterialTheme.typography.bodyMedium, color = Pixel.Ink)
        BlockKind.REVEAL -> {
            var open by remember { mutableStateOf(block.answer.isEmpty()) }
            Column(Modifier.fillMaxWidth().padding(top = Spacing.S)) {
                Field(block.text, MaterialTheme.typography.titleSmall, "Question", wantsFocus, onWanted, onFocus, onSelect) { onText(it.replace("\n", " ")) }
                if (open) Field(block.answer, body, "Hidden answer", false, {}, onFocus, {}, onAnswer)
                Box(Modifier.fillMaxWidth().heightIn(min = Spacing.Target).clickable(role = Role.Button) { open = !open }, contentAlignment = Alignment.CenterStart) {
                    Text(if (open) "Hide the answer" else "Tap to see the answer", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
            }
        }
        // A check box keeps its full touch target, drawn so its square lines up with the text above.
        else -> Row(
            if (block.kind == BlockKind.CHECK) indent.offset(x = -(Spacing.Target - Spacing.XL) / 2) else indent,
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (block.kind == BlockKind.CHECK) 0.dp else Spacing.S),
        ) {
            when (block.kind) {
                BlockKind.BULLET -> Text("•", style = body)
                BlockKind.NUMBER -> Text(block.prefix.trim(), style = body)
                BlockKind.CHECK -> TickButton(if (block.done) "Untick ${block.text}" else "Tick ${block.text}", onToggle, Pixel.Green, done = block.done)
                else -> {}
            }
            val heading = block.kind == BlockKind.HEADING
            val style = if (!heading) body else if (block.level <= 2) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall
            Field(block.text, style, if (heading) "Heading" else if (only) "Write" else "", wantsFocus, onWanted, onFocus, onSelect, onText)
        }
    }
}

@Composable
private fun Field(
    text: String, style: TextStyle, hint: String, wantsFocus: Boolean, onWanted: () -> Unit, onFocus: () -> Unit,
    onSelect: (TextRange) -> Unit, onText: (String) -> Unit,
) {
    var value by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    // The text also changes from outside (Bold, Enter): take it, keeping the cursor where it can stay.
    if (value.text != text) value = TextFieldValue(text, TextRange(value.selection.end.coerceAtMost(text.length)))
    val focus = remember { FocusRequester() }
    LaunchedEffect(wantsFocus) { if (wantsFocus) { focus.requestFocus(); onWanted() } }
    BasicTextField(
        value, { v ->
            val changed = v.text != value.text
            value = v
            onSelect(v.selection)
            if (changed) onText(v.text)
        },
        Modifier.fillMaxWidth().focusRequester(focus).onFocusChanged { if (it.isFocused) { onFocus(); onSelect(value.selection) } }
            .padding(vertical = Spacing.XS),
        textStyle = style.copy(color = Pixel.Ink), cursorBrush = SolidColor(Pixel.Ink), visualTransformation = hideMarks,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        decorationBox = { inner -> Box { if (value.text.isEmpty()) Text(hint, style = style, color = Pixel.InkSoft); inner() } },
    )
}
