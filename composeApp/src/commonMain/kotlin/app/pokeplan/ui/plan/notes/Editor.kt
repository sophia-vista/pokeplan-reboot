package app.pokeplan.ui.plan.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import app.pokeplan.app.notes.NotesStore
import app.pokeplan.plan.notes.Block
import app.pokeplan.plan.notes.BlockKind
import app.pokeplan.plan.notes.Inline
import app.pokeplan.plan.notes.MarkdownBlocks
import app.pokeplan.plan.notes.Note
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.delay

/** A block with a number that stays its own while lines are added and removed around it. */
private data class Line(val key: Int, val block: Block)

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

@Composable
internal fun NoteEditor(model: AppModel, store: NotesStore, id: String) {
    val start = remember(id) { store.note(id) ?: Note(id) }
    var title by remember(id) { mutableStateOf(start.title) }
    var folder by remember(id) { mutableStateOf(start.folder) }
    var tags by remember(id) { mutableStateOf(start.tags.joinToString(", ")) }
    var next by remember(id) { mutableStateOf(0) }
    var lines by remember(id) { mutableStateOf(MarkdownBlocks.parse(start.body).map { Line(next++, it) }) }
    var focused by remember(id) { mutableStateOf<Int?>(null) }
    var selection by remember(id) { mutableStateOf(TextRange.Zero) }
    var wanted by remember(id) { mutableStateOf(if (start.body.isEmpty()) lines.firstOrNull()?.key else null) }

    val draft by rememberUpdatedState(
        (store.note(id) ?: start).copy(
            title = title.trim(), folder = folder.trim(), tags = tags.split(',').map { it.trim() }.filter { it.isNotEmpty() },
            body = MarkdownBlocks.write(lines.map { it.block }),
        ),
    )
    // Saved a moment after the typing stops, and on leaving: each save seals the whole document.
    LaunchedEffect(draft) { delay(800); model.rewarded(store.write(draft)) }
    DisposableEffect(id) { onDispose { model.rewarded(store.write(draft)) } }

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

    val current = lines.firstOrNull { it.key == focused }

    fun turn(kind: BlockKind) {
        val line = current ?: return insertAfter(null, listOf(Block(BlockKind.TEXT).becomes(kind)))
        replace(line.key, line.block.becomes(if (line.block.kind == kind) BlockKind.TEXT else kind))
    }

    fun wrap(mark: String) {
        val line = current?.takeIf { it.block.kind != BlockKind.QUIZ && it.block.kind != BlockKind.RAW } ?: return
        val from = selection.min.coerceIn(0, line.block.text.length)
        val to = selection.max.coerceIn(0, line.block.text.length)
        if (from == to) return model.say("Select some words first.")
        val t = line.block.text
        replace(line.key, line.block.withText(t.substring(0, from) + mark + t.substring(from, to) + mark + t.substring(to)))
    }

    var more by remember { mutableStateOf(false) }
    var filing by remember { mutableStateOf(false) }
    NotePage(
        folder.ifBlank { "Notes" }, { model.rewarded(store.write(draft)); model.notesBack(store) },
        actions = {
            PixelButton("Folder", { filing = true }, color = Pixel.InkSoft, compact = true)
            PixelButton("More", { model.rewarded(store.write(draft)); more = store.note(id) != null }, color = Pixel.InkSoft, compact = true)
        },
        bottom = {
            Row(Modifier.fillMaxWidth().background(Pixel.InkSoft.copy(alpha = 0.1f)).horizontalScroll(rememberScrollState()).padding(Spacing.S), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                PixelButton("B", { wrap("**") }, color = Pixel.InkSoft, compact = true)
                PixelButton("I", { wrap("*") }, color = Pixel.InkSoft, compact = true)
                listOf("Heading" to BlockKind.HEADING, "Bullet" to BlockKind.BULLET, "Number" to BlockKind.NUMBER, "Check" to BlockKind.CHECK, "Reveal" to BlockKind.REVEAL).forEach { (label, kind) ->
                    PixelButton(label, { turn(kind) }, color = if (current?.block?.kind == kind) Pixel.Blue else Pixel.InkSoft, compact = true)
                }
                PixelButton("Remove line", { current?.let { c -> lines = lines.filterNot { it.key == c.key }; focused = null } }, color = Pixel.Danger, enabled = current != null, compact = true)
            }
        },
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            BasicTextField(
                title, { title = it.take(Note.MAX_TITLE).replace("\n", " ") }, Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.titleLarge.copy(color = Pixel.Ink), cursorBrush = SolidColor(Pixel.Ink),
                decorationBox = { inner -> if (title.isEmpty()) Text("Title", style = MaterialTheme.typography.titleLarge, color = Pixel.InkSoft); inner() },
            )
            lines.forEach { line ->
                key(line.key) {
                    EditLine(
                        line.block, wanted == line.key, onWanted = { wanted = null },
                        onFocus = { focused = line.key }, onSelect = { selection = it },
                        only = lines.size == 1, onText = { typed(line, it) }, onAnswer = { replace(line.key, line.block.withAnswer(it)) }, onToggle = { replace(line.key, line.block.toggled()) },
                    )
                }
            }
            // A tap on the empty page below carries on writing.
            Box(Modifier.fillMaxWidth().height(160.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Keep writing") {
                val last = lines.lastOrNull()
                if (last != null && last.block.kind == BlockKind.TEXT && last.block.text.isEmpty()) wanted = last.key else insertAfter(null, listOf(Block(BlockKind.TEXT)))
            })
        }
    }
    if (filing) NavSheet("Folder and tags", { filing = false }) {
        PixelField(folder, { folder = it }, Modifier.fillMaxWidth(), placeholder = "Folder", singleLine = true)
        PixelField(tags, { tags = it }, Modifier.fillMaxWidth(), placeholder = "Tags, with commas", singleLine = true)
    }
    if (more) store.note(id)?.let { n -> NoteMenu(model, store, n) { more = false } }
}

@Composable
private fun EditLine(
    block: Block, wantsFocus: Boolean, onWanted: () -> Unit, onFocus: () -> Unit, onSelect: (TextRange) -> Unit,
    onText: (String) -> Unit, onAnswer: (String) -> Unit, onToggle: () -> Unit, only: Boolean) {
    val body = MaterialTheme.typography.bodyLarge
    when (block.kind) {
        BlockKind.QUIZ -> Text("Quiz (kept as written; edit it in the exported file)", style = body, color = Pixel.InkSoft, modifier = Modifier.semantics { contentDescription = "Quiz block" })
        BlockKind.RAW -> Text(block.text, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        BlockKind.REVEAL -> Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Field(block.text, MaterialTheme.typography.titleSmall, "Question", wantsFocus, onWanted, onFocus, onSelect) { onText(it.replace("\n", " ")) }
            Field(block.answer, body, "Hidden answer", false, {}, onFocus, {}, onAnswer)
        }
        else -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            when (block.kind) {
                BlockKind.BULLET -> Text("•", style = body)
                BlockKind.NUMBER -> Text(block.prefix.trim(), style = body)
                BlockKind.CHECK -> app.pokeplan.ui.theme.PixelIconButton(if (block.done) "check" else "", if (block.done) "Untick" else "Tick", onToggle, if (block.done) Pixel.Green else Pixel.InkSoft)
                else -> {}
            }
            val style = if (block.kind == BlockKind.HEADING) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold) else body
            Field(block.text, style, if (block.kind == BlockKind.HEADING) "Heading" else if (only) "Write" else "", wantsFocus, onWanted, onFocus, onSelect, onText)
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
        decorationBox = { inner -> if (value.text.isEmpty()) Text(AnnotatedString(hint), style = style, color = Pixel.InkSoft); inner() },
    )
}
