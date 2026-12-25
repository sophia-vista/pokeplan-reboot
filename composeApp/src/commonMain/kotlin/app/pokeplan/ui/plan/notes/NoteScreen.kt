package app.pokeplan.ui.plan.notes

import app.pokeplan.ui.theme.GlyphKey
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
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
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
import app.pokeplan.ui.theme.longText
import app.pokeplan.app.notes.NotesStore
import app.pokeplan.app.platform.NoteFile
import app.pokeplan.kit.plural
import app.pokeplan.plan.notes.Block
import app.pokeplan.plan.notes.BlockKind
import app.pokeplan.plan.notes.Inline
import app.pokeplan.plan.notes.MarkdownBlocks
import app.pokeplan.plan.notes.Note
import app.pokeplan.ui.FeedbackKind
import app.pokeplan.plan.notes.NoteDocs
import app.pokeplan.plan.notes.NoteFields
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

private data class Line(val key: Int, val block: Block)

private fun styled(text: String): AnnotatedString {
    val found = Inline.read(text)
    fun shifted(at: Int) = at - found.marks.sumOf { m -> m.count { it < at } }
    return buildAnnotatedString {
        append(Inline.plain(text))
        found.spans.forEach { s -> addStyle(if (s.bold) SpanStyle(fontWeight = FontWeight.Bold) else SpanStyle(fontStyle = FontStyle.Italic), shifted(s.start), shifted(s.end)) }
    }
}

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

private const val LONG_ADDRESS = 30

private val webAddress = Regex("https?://[^\\s<>\"]+")

private fun siteName(address: String): String =
    address.substringAfter("://").takeWhile { it != '/' && it != '?' && it != '#' }.substringAfterLast('@').removePrefix("www.")

private fun withSiteNames(text: String): AnnotatedString? {
    val shown = styled(text)
    val long = webAddress.findAll(shown.text)
        .map { it.range.first to it.value.trimEnd('.', ',', ';', ':', '!', '?', ')', ']') }
        .filter { (_, address) -> address.length > LONG_ADDRESS && siteName(address).isNotEmpty() }
        .toList()
    if (long.isEmpty()) return null
    val look = TextLinkStyles(SpanStyle(color = app.pokeplan.ui.theme.ModuleAccent.PLAN.accent, textDecoration = TextDecoration.Underline))
    return buildAnnotatedString {
        var from = 0
        long.forEach { (start, address) ->
            append(shown.subSequence(from, start))
            withLink(LinkAnnotation.Url(address, look)) { append(siteName(address)) }
            from = start + address.length
        }
        append(shown.subSequence(from, shown.length))
    }
}

private fun tagsOf(text: String) = text.split(',').map { it.trim() }.filter { it.isNotEmpty() }

@Composable
internal fun NoteScreen(model: AppModel, store: NotesStore, id: String, fresh: Boolean, newType: NoteType? = null) {
    val back = { model.notesBack() }
    val stored = model.notesData.notes.firstOrNull { it.id == id && !it.trashed }
    if (stored == null && !fresh) return NotePage("Note", back) { Text("That note is gone", Modifier.padding(Spacing.Page)) }
    val start = remember(id) { store.note(id) ?: Note(id, type = newType, body = newType?.let(NoteFields::starting).orEmpty()) }
    var fields by remember(id) { mutableStateOf(start.fields) }
    var counting by remember(id) { mutableStateOf(start.counting) }
    var title by remember(id) { mutableStateOf(start.title) }
    var folder by remember(id) { mutableStateOf(start.folder) }
    var tags by remember(id) { mutableStateOf(start.tags.joinToString(", ")) }
    var next by remember(id) { mutableStateOf(0) }
    var lines by remember(id) { mutableStateOf(MarkdownBlocks.parse(start.body).map { Line(next++, it) }) }
    var focused by remember(id) { mutableStateOf<Int?>(null) }
    var selection by remember(id) { mutableStateOf(TextRange.Zero) }
    var wanted by remember(id) { mutableStateOf(if (fresh && start.body.isEmpty()) lines.firstOrNull()?.key else null) }
    var writing by remember(id) { mutableStateOf(fresh) }
    var opened by remember(id) { mutableStateOf<Int?>(null) }
    var touched by remember(id) { mutableStateOf(false) }

    fun body(): String {
        val last = lines.lastOrNull()
        val spare = last != null && last.key == opened && last.block.kind == BlockKind.TEXT && last.block.text.isEmpty()
        return MarkdownBlocks.write((if (spare) lines.dropLast(1) else lines).map { it.block })
    }

    fun save() {
        val words = body()
        if (!touched) touched = fields != start.fields || counting != start.counting || title != start.title || folder != start.folder || tags != start.tags.joinToString(", ") || words != start.body
        if (!touched) return
        val now = store.note(id) ?: start
        model.rewarded(store.write(now.copy(title = title.trim(), folder = folder.trim(), tags = tagsOf(tags), body = words, fields = fields, counting = counting)))
    }
    LaunchedEffect(title, folder, tags, lines, fields, counting) { delay(800); save() }
    DisposableEffect(id) { onDispose { save() } }

    fun replace(key: Int, block: Block) { lines = lines.map { if (it.key == key) it.copy(block = block) else it } }

    fun insertAfter(key: Int?, blocks: List<Block>) {
        val added = blocks.map { Line(next++, it) }
        val at = lines.indexOfFirst { it.key == key }.let { if (it < 0) lines.size else it + 1 }
        lines = lines.take(at) + added + lines.drop(at)
        wanted = added.last().key
    }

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

    val current = lines.firstOrNull { it.key == focused }?.takeIf { it.block.editable }

    fun turn(kind: BlockKind) {
        val line = current ?: return insertAfter(null, listOf(Block(BlockKind.TEXT).becomes(kind)))
        replace(line.key, line.block.becomes(if (line.block.kind == kind) BlockKind.TEXT else kind))
        val answer = line.block.answer.takeIf { line.block.kind == BlockKind.REVEAL && it.isNotBlank() } ?: return
        insertAfter(line.key, answer.trim('\n').split('\n').map { Block(BlockKind.TEXT, it) })
    }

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
    var linking by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var tabled by remember { mutableStateOf<Int?>(null) }
    val focusManager = LocalFocusManager.current

    fun append(markdown: String) {
        insertAfter(lines.lastOrNull()?.key, MarkdownBlocks.parse(markdown))
        wanted = null
        save()
    }

    fun attach(picture: Boolean) {
        val media = model.noteMedia ?: return
        save()
        media.add(picture, model.noteRoom()) { added, problem ->
            if (problem != null) model.say(problem, FeedbackKind.ERROR)
            if (added == null) return@add
            val now = store.note(id) ?: start
            val line = if (picture) NoteDocs.pictureLine(added.name, added.id) else NoteDocs.fileLine(added.name, added.id)
            model.rewarded(store.write(now.copy(body = if (now.body.isBlank()) line else now.body + "\n" + line)))
            lines = MarkdownBlocks.parse(store.note(id)?.body ?: line).map { Line(next++, it) }
        }
    }
    val quiz = remember(start.body) { Quizzes.of(start.body) }
    val type = stored?.shownType ?: start.shownType
    val reviewer = type == NoteType.REVIEWER
    val questions = { save(); model.notesAt = NotesAt.Questions(id) }
    var more by remember { mutableStateOf(false) }

    NotePage(
        "Note", { save(); back() },
        actions = {
            if (writing) GlyphKey("check", "Done", { focusManager.clearFocus(); writing = false; focused = null; save() })
            else {
                GlyphKey("more-horizontal", "More", { more = true })
                if (more) NavSheet("Note", { more = false }) {
                    val close = { more = false }
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        FormLabel("Add")
                        if (model.noteMedia != null) {
                            MenuLine("Add a picture", glyph = "eye") { close(); attach(true) }
                            MenuLine("Add a PDF", glyph = "upload") { close(); attach(false) }
                        }
                        MenuLine("Add a table", glyph = "grid-2x2-2") { close(); append(NoteDocs.tableText(listOf(listOf("", ""), listOf("", "")))); tabled = lines.lastOrNull()?.key }
                        if (model.notesData.notes.any { it.id != id && !it.trashed }) MenuLine("Link a note", glyph = "share") { close(); picking = true }
                        if (stored != null) MenuLine("Link a task or event", glyph = "calendar") { close(); save(); linking = true }
                        FormLabel("This note")
                        if (reviewer) MenuLine("Quiz questions", glyph = "info-box") { close(); questions() }
                        MenuLine("Folder and tags", glyph = "clipboard") { close(); filing = true }
                        if (stored != null) {
                            MenuLine(if (stored.pinned) "Unpin" else "Pin", glyph = "map-pin") { save(); store.pin(id, !stored.pinned); close() }
                            if (model.noteFiles != null) MenuLine("Export", glyph = "download") { close(); save(); exporting = true }
                            MenuLine(if (stored.archived) "Unarchive" else "Archive", glyph = "layout") { save(); store.archive(id, !stored.archived); close() }
                            MenuLine("Delete", glyph = "trash", tint = Pixel.Danger) {
                                close(); save()
                                val pinned = store.note(id)?.pinned == true
                                store.trash(id)
                                model.notesAt = NotesAt.Listing
                                model.offerUndo("Moved to the Trash.") { store.restore(id); if (pinned) store.pin(id, true) }
                            }
                            FormLabel("Type")
                            NoteType.entries.forEach { t -> MenuLine(t.label, selected = type == t) { save(); store.setType(id, t); close() } }
                        }
                    }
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
            NoteFieldLines(model, type, fields, counting, { key, value -> fields = if (value.isBlank()) fields - key else fields + (key to value) }) { key, on ->
                counting = if (on) counting + key else counting - key
            }
            lines.forEach { line ->
                key(line.key) {
                    if (line.block.kind == BlockKind.PICTURE) PictureLine(model, line.block.prefix, line.block.text) { save(); model.notesAt = NotesAt.Viewing(id, line.block.prefix) }
                    else if (line.block.kind == BlockKind.FILE) PdfLine(model, line.block.prefix, line.block.text) { save(); model.notesAt = NotesAt.Viewing(id, line.block.prefix) }
                    else if (line.block.kind == BlockKind.TABLE) TableLines(line.block.text) { tabled = line.key }
                    else if (line.block.kind == BlockKind.NOTE_LINK) {
                        val target = model.notesData.notes.firstOrNull { it.id == line.block.prefix && !it.trashed }
                        NoteLinkLine(target?.shownTitle ?: line.block.text, target == null, { save(); model.notesAt = NotesAt.Reading(line.block.prefix) }) { lines = lines.filterNot { it.key == line.key } }
                    } else NoteLine(
                        line.block, wanted == line.key, onWanted = { wanted = null },
                        onFocus = { focused = line.key; writing = true }, onSelect = { selection = it },
                        only = lines.size == 1, onText = { typed(line, it) }, onAnswer = { replace(line.key, line.block.withAnswer(it)) }, onToggle = { replace(line.key, line.block.toggled()) },
                        onQuiz = if (reviewer) questions else null,
                    )
                }
            }
            if (reviewer && quiz is QuizRead.Bad) Text(quiz.problem, style = MaterialTheme.typography.bodyLarge, color = Pixel.Warning)
            NoteLinks(model, id, stored?.links.orEmpty()) { save() }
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
    if (linking) LinkPicker(model, id) { linking = false }
    if (picking) NotePickSheet(model, id, { target, name -> picking = false; append(NoteDocs.linkLine(name, target)) }) { picking = false }
    lines.firstOrNull { it.key == tabled && it.block.kind == BlockKind.TABLE }?.let { line ->
        TableSheet(
            line.block.text, { text -> replace(line.key, Block(BlockKind.TABLE, text, raw = text)) },
            { lines = lines.filterNot { it.key == line.key }; tabled = null },
        ) { tabled = null; save() }
    }
    if (filing) NavSheet("Folder and tags", { filing = false; save() }) {
        PixelField(folder, { folder = it }, Modifier.fillMaxWidth(), placeholder = "Folder", singleLine = true)
        PixelField(tags, { tags = it }, Modifier.fillMaxWidth(), placeholder = "Tags, with commas", singleLine = true)
    }
    if (exporting) store.note(id)?.let { n ->
        NavSheet("Export", { exporting = false }) {
            Text("The exported file is not encrypted. Anyone who gets it can read it.", style = MaterialTheme.typography.bodyLarge)
            PixelButton("Export", { exporting = false; model.say(model.noteFiles?.export(noteExport(model, listOf(NoteFormat.fileName(n).substringAfterLast('/') to NoteFormat.write(n)))).orEmpty()) }, Modifier.fillMaxWidth(), Pixel.Danger)
        }
    }
}

@Composable
private fun FormatRow(signs: @Composable RowScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(Pixel.InkSoft.copy(alpha = 0.12f))) {
        HorizontalDivider(color = Pixel.Border)
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.S, vertical = Spacing.XS), content = signs)
    }
}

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
    val body = MaterialTheme.typography.bodyLarge.longText()
    val indent = Modifier.padding(start = Spacing.M * (block.prefix.takeWhile { it == ' ' }.length / 2))
    when (block.kind) {
        BlockKind.PICTURE, BlockKind.FILE, BlockKind.TABLE, BlockKind.NOTE_LINK -> {}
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
        BlockKind.RAW -> Text(block.text.lines().filterNot { it.startsWith("```") }.joinToString("\n"), style = MaterialTheme.typography.bodyMedium.longText(), color = Pixel.Ink)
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
    if (value.text != text) value = TextFieldValue(text, TextRange(value.selection.end.coerceAtMost(text.length)))
    val focus = remember { FocusRequester() }
    var editing by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val short = if (editing || wantsFocus) null else withSiteNames(text)
    if (short != null) {
        Text(
            short,
            Modifier.fillMaxWidth().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Edit line") { editing = true }
                .padding(vertical = Spacing.XS),
            style = style.copy(color = Pixel.Ink),
        )
        return
    }
    LaunchedEffect(wantsFocus, editing) {
        if (wantsFocus || (editing && !focused)) focus.requestFocus()
        if (wantsFocus) onWanted()
    }
    BasicTextField(
        value, { v ->
            val changed = v.text != value.text
            value = v
            onSelect(v.selection)
            if (changed) onText(v.text)
        },
        Modifier.fillMaxWidth().focusRequester(focus).onFocusChanged {
            if (it.isFocused) { focused = true; editing = true; onFocus(); onSelect(value.selection) }
            else if (focused) { focused = false; editing = false }
        }
            .padding(vertical = Spacing.XS),
        textStyle = style.copy(color = Pixel.Ink), cursorBrush = SolidColor(Pixel.Ink), visualTransformation = hideMarks,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        decorationBox = { inner -> Box { if (value.text.isEmpty()) Text(hint, style = style, color = Pixel.InkSoft); inner() } },
    )
}
