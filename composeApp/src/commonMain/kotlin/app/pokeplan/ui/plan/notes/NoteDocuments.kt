package app.pokeplan.ui.plan.notes

import app.pokeplan.ui.theme.PixelIconButton
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import app.pokeplan.app.notes.NotesStore
import app.pokeplan.app.platform.NoteFile
import app.pokeplan.kit.plural
import app.pokeplan.plan.notes.BlockKind
import app.pokeplan.plan.notes.MarkdownBlocks
import app.pokeplan.plan.notes.NoteDocs
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.PageFoot
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap

internal fun AppModel.noteRoom(): Long {
    val media = noteMedia ?: return 0
    return NoteDocs.MAX_TOTAL_BYTES - NoteDocs.fileIds(notesData.notes).sumOf { media.size(it) }
}

internal fun noteExport(model: AppModel, files: List<Pair<String, String>>): List<NoteFile> {
    val media = model.noteMedia
    val attached = files.flatMap { NoteDocs.fileIds(it.second) }.distinct()
        .mapNotNull { id -> media?.bytes(id)?.let { NoteFile("attachments/$id.${NoteDocs.extension(it)}", "", it) } }
    return files.map { NoteFile(it.first, it.second) } + attached
}

internal fun takeAttachments(model: AppModel, files: List<NoteFile>) {
    val media = model.noteMedia ?: return
    var room = model.noteRoom()
    files.forEach { f ->
        val bytes = f.bytes ?: return@forEach
        val id = f.name.substringAfterLast('/').substringBeforeLast('.')
        if (id.isEmpty() || !id.all { it.isLetterOrDigit() }) return@forEach
        if (media.size(id) == 0L && bytes.size <= room && media.put(id, bytes)) room -= bytes.size
    }
}

@Composable
private fun rememberBitmap(key: Any, load: () -> ByteArray?): Pair<Boolean, ImageBitmap?> {
    val state by produceState(false to (null as ImageBitmap?), key) {
        value = withContext(Dispatchers.Default) { true to runCatching { load()?.decodeToImageBitmap() }.getOrNull() }
    }
    return state
}

@Composable
internal fun PictureLine(model: AppModel, id: String, name: String, onOpen: () -> Unit) {
    val (read, image) = rememberBitmap(id) { model.noteMedia?.bytes(id) }
    val open = Modifier.fillMaxWidth().padding(vertical = Spacing.S).clickable(role = Role.Button, onClickLabel = "Open the picture $name", onClick = onOpen)
    if (image != null) Image(image, name, open.heightIn(max = Sizes.SpriteL * 2), contentScale = ContentScale.Fit)
    else FileCard(name, if (read) "This picture is not on this phone" else "Opening", open)
}

@Composable
private fun FileCard(name: String, detail: String, modifier: Modifier) {
    Column(modifier.border(Sizes.Hairline, Pixel.Border).background(Pixel.Panel).padding(Spacing.M)) {
        Text(name, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

private fun sizeWords(bytes: Long): String = if (bytes >= 1_048_576) "${bytes / 1_048_576}.${bytes % 1_048_576 * 10 / 1_048_576} MB" else "${(bytes + 1023) / 1024} KB"

@Composable
internal fun PdfLine(model: AppModel, id: String, name: String, onOpen: () -> Unit) {
    val detail by produceState("PDF", id) {
        value = withContext(Dispatchers.Default) {
            val size = model.noteMedia?.size(id) ?: 0
            val pages = model.noteMedia?.pages(id) ?: 0
            if (size == 0L) "This file is not on this phone" else "PDF, " + (if (pages > 0) "${plural(pages, "page")}, " else "") + sizeWords(size)
        }
    }
    FileCard(name, detail, Modifier.fillMaxWidth().padding(vertical = Spacing.S).clickable(role = Role.Button, onClickLabel = "Open $name", onClick = onOpen))
}

@Composable
internal fun TableLines(raw: String, onOpen: () -> Unit) {
    val rows = remember(raw) { NoteDocs.table(raw) }
    Column(Modifier.fillMaxWidth().padding(vertical = Spacing.S).border(Sizes.Hairline, Pixel.Border).clickable(role = Role.Button, onClickLabel = "Change the table", onClick = onOpen)) {
        rows.forEachIndexed { i, cells ->
            Row(Modifier.fillMaxWidth().background(if (i == 0) Pixel.Shade else Pixel.Panel)) {
                cells.forEach { Text(it, Modifier.weight(1f).padding(Spacing.S), style = if (i == 0) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium) }
            }
            if (i < rows.lastIndex) HorizontalDivider(color = Pixel.Border)
        }
    }
}

@Composable
internal fun NoteLinkLine(title: String, missing: Boolean, onOpen: () -> Unit, onRemove: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(
            if (missing) "$title, that note is gone" else "See also: $title",
            Modifier.weight(1f).heightIn(min = Spacing.Target).clickable(enabled = !missing, role = Role.Button, onClickLabel = "Open $title", onClick = onOpen).padding(vertical = Spacing.M),
            style = MaterialTheme.typography.bodyLarge, color = if (missing) Pixel.InkSoft else ModuleAccent.PLAN.accent,
        )
        PixelButton("Remove", onRemove, color = Pixel.InkSoft, compact = true)
    }
}

@Composable
internal fun TableSheet(raw: String, change: (String) -> Unit, remove: () -> Unit, close: () -> Unit) {
    var rows by remember { mutableStateOf(NoteDocs.table(raw)) }
    fun set(next: List<List<String>>) { rows = next; change(NoteDocs.tableText(next)) }
    NavSheet("Table", close) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            rows.forEachIndexed { r, cells ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    cells.forEachIndexed { c, text ->
                        PixelField(text, { typed -> set(rows.mapIndexed { i, row -> if (i != r) row else row.mapIndexed { j, cell -> if (j == c) typed else cell } }) }, Modifier.weight(1f), placeholder = if (r == 0) "Heading" else "", singleLine = true)
                    }
                }
            }
            val width = rows.firstOrNull()?.size ?: 0
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                PixelButton("Add row", { set(rows + listOf(List(width) { "" })) }, Modifier.weight(1f), Pixel.InkSoft, enabled = rows.size < NoteDocs.MAX_ROWS, compact = true)
                PixelButton("Add column", { set(rows.map { it + "" }) }, Modifier.weight(1f), Pixel.InkSoft, enabled = width < NoteDocs.MAX_COLUMNS, compact = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                PixelButton("Remove last row", { set(rows.dropLast(1)) }, Modifier.weight(1f), Pixel.InkSoft, enabled = rows.size > 1, compact = true)
                PixelButton("Remove last column", { set(rows.map { it.dropLast(1) }) }, Modifier.weight(1f), Pixel.InkSoft, enabled = width > 1, compact = true)
            }
            PixelButton("Delete the table", remove, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            PixelButton("Done", close, Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun NotePickSheet(model: AppModel, noteId: String, choose: (id: String, title: String) -> Unit, close: () -> Unit) {
    var query by remember { mutableStateOf("") }
    NavSheet("Link a note", close) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = "Search notes", singleLine = true)
            val found = model.notesData.listed(query).filter { it.id != noteId }.take(8)
            found.forEach { n -> SheetRow(n.shownTitle) { choose(n.id, n.shownTitle) } }
            if (found.isEmpty()) Text("No other note matches", style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
        }
    }
}

@Composable
private fun Zoomable(image: ImageBitmap, name: String, swipe: (Int) -> Unit) {
    var scale by remember(image) { mutableStateOf(1f) }
    var shift by remember(image) { mutableStateOf(Offset.Zero) }
    val turn by rememberUpdatedState(swipe)
    Box(
        Modifier.fillMaxSize().clipToBounds().pointerInput(image) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                var swept = 0f
                do {
                    val event = awaitPointerEvent()
                    scale = (scale * event.calculateZoom()).coerceIn(1f, 4f)
                    val pan = event.calculatePan()
                    if (scale > 1f) shift += pan else { shift = Offset.Zero; swept += pan.x }
                } while (event.changes.any { it.pressed })
                if (scale == 1f && kotlin.math.abs(swept) > size.width / 5) turn(if (swept < 0) 1 else -1)
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Image(image, name, Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale; translationX = shift.x; translationY = shift.y }, contentScale = ContentScale.Fit)
    }
}

@Composable
internal fun FileViewer(model: AppModel, store: NotesStore, noteId: String, fileId: String) {
    val back = { model.notesBack() }
    val note = model.notesData.notes.firstOrNull { it.id == noteId }
    val block = note?.let { n -> MarkdownBlocks.parse(n.body).firstOrNull { (it.kind == BlockKind.PICTURE || it.kind == BlockKind.FILE) && it.prefix == fileId } }
    val media = model.noteMedia
    if (note == null || block == null || media == null) return NotePage("File", back) { Text("That file is gone", Modifier.padding(Spacing.Page)) }
    val pdf = block.kind == BlockKind.FILE
    var page by remember(fileId) { mutableStateOf(0) }
    val count by produceState(0, fileId) { if (pdf) value = withContext(Dispatchers.Default) { media.pages(fileId) } }
    val (read, image) = rememberBitmap(fileId to page) { if (pdf) media.page(fileId, page, 1600) else media.bytes(fileId) }
    fun turn(by: Int) { if (pdf) page = (page + by).coerceIn(0, maxOf(0, count - 1)) }
    var sure by remember { mutableStateOf(false) }
    NotePage(
        block.text.removeSuffix(".pdf").ifBlank { "File" }, back,
        actions = {
            PixelIconButton("trash", if (sure) "Remove?" else "Remove", {
                if (!sure) sure = true
                else {
                    store.write(note.copy(body = note.body.split("\n").filterNot { "note-file:$fileId)" in it }.joinToString("\n")))
                    back()
                }
            }, color = if (sure) Pixel.Danger else Pixel.InkSoft)
        },
        bottom = {
            if (pdf && count > 1) PageFoot {
                PixelButton("Previous", { turn(-1) }, Modifier.weight(1f), Pixel.InkSoft, enabled = page > 0)
                Text("${page + 1} of $count", Modifier.align(Alignment.CenterVertically), style = MaterialTheme.typography.bodyLarge)
                PixelButton("Next", { turn(1) }, Modifier.weight(1f), Pixel.InkSoft, enabled = page < count - 1)
            }
        },
    ) {
        Box(Modifier.fillMaxSize().padding(Spacing.Page), contentAlignment = Alignment.Center) {
            if (image != null) Zoomable(image, block.text, ::turn)
            else Text(if (read) "This file could not be opened" else "Opening", style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
        }
    }
}
