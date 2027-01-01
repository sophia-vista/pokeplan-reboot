package app.pokeplan.ui.link

import app.pokeplan.ui.screens.FormSetting
import app.pokeplan.ui.screens.SwipeRow
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.screens.saved
import app.pokeplan.ui.screens.kept
import app.pokeplan.ui.screens.formDraft
import app.pokeplan.ui.theme.longText
import app.pokeplan.ui.integrations.StartMemory
import app.pokeplan.ui.integrations.LinkedRecordsSection
import app.pokeplan.integrations.RecordRef
import app.pokeplan.app.platform.PhotoBatchChooser
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.kit.Calendars
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.PullRevealSlot
import app.pokeplan.ui.screens.SearchFieldRow
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.pullReveal
import app.pokeplan.ui.screens.rememberPullReveal
import app.pokeplan.ui.screens.Module
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import app.pokeplan.ui.media.MediaItem
import app.pokeplan.ui.media.MediaSource
import app.pokeplan.ui.media.MediaSources
import app.pokeplan.ui.media.PhotoViewerConfig
import app.pokeplan.ui.media.ViewerAction
import app.pokeplan.ui.media.decodePicture
import app.pokeplan.ui.media.fitted
import app.pokeplan.ui.BitmapCache
import app.pokeplan.ui.CacheBudget
import app.pokeplan.ui.rememberCachedImage
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import app.pokeplan.ui.media.turned
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.pokeplan.link.Era
import app.pokeplan.app.link.LinkStore
import app.pokeplan.link.LinkData
import app.pokeplan.link.GalleryOrder
import app.pokeplan.link.GallerySort
import app.pokeplan.link.orderPhotos
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.pokeplan.ui.integrations.MemoryEventLinks
import app.pokeplan.link.LinkRules
import app.pokeplan.link.Memory
import app.pokeplan.link.MemoryPhoto
import app.pokeplan.link.Person
import app.pokeplan.link.PartialDate
import app.pokeplan.link.TimelineFilter
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Report
import app.pokeplan.ui.screens.FormBox
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.PageTabs
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.ChoiceChip
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.DigitsField
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.theme.ToggleRow
import app.pokeplan.ui.theme.focusRing
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import org.jetbrains.compose.resources.decodeToImageBitmap

private val accent: Color @Composable get() = ModuleAccent.LINK.accent

private val wordKeys = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
private val sentenceKeys = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

internal const val MEMORIES_CHAPTERS = 1
private const val MEMORIES_GALLERY = 2

private const val NO_YEAR = "No year"
private const val NO_MONTH = "Month"

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChapterPage(model: AppModel, era: Era, openPokemon: (String) -> Unit, onBack: () -> Unit, onMemory: (String) -> Unit) {
    val link = model.link
    val data = model.linkData
    var adding by rememberSaveable(era.id) { mutableStateOf(false) }
    var editing by remember(era.id) { mutableStateOf(false) }
    val memories = link.memoriesInEra(era.id)
    SectionScaffold(
        era.title, null, onBack = onBack, icon = LinkSection.MEMORIES.icon, color = Module.LINK.look.header,
        trailing = { LinkMenuKey(model) },
        foot = if (adding || editing) null else { { PixelButton("Add memory", { adding = true }, Modifier.weight(1f), accent, main = true) } },
    ) {
        if (adding) {
            UpTo { adding = false }
            FormBox { MemoryForm(model, existing = null, presetEraId = era.id, onDone = { adding = false }) }
            return@SectionScaffold
        }
        if (editing) {
            UpTo { editing = false }
            FormBox { EraForm(model, era, onDone = { editing = false }) }
            return@SectionScaffold
        }
        val cover = memories.firstNotNullOfOrNull { LinkRules.coverOf(data, it.id) }
        if (cover != null) PhotoTile(cover, Modifier.fillMaxWidth().aspectRatio(1.8f)) { onMemory(cover.memoryId) }
        else LinkScene(model, LinkPlaceArt.MEMORIES, openPokemon)
        Text(eraLine(data, era), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        if (era.note.isNotBlank()) Text(era.note, style = MaterialTheme.typography.bodyMedium.longText())
        val who = memories.flatMap { it.personIds }.distinct().mapNotNull { id -> data.people.firstOrNull { it.id == id } }
        if (who.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            who.forEach { p ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    Avatar(p.avatar, 48.dp, "Open ${LinkRules.displayName(p)}") { openPerson(model, p.id) }
                    Text(LinkRules.displayName(p).substringBefore(' '), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        LinkRules.yearGroups(memories).forEach { (year, group) ->
            Heading(year?.toString() ?: "No year")
            LinkColumn {
                group.forEach { m ->
                    val label = link.memoryLabel(m)
                    androidx.compose.runtime.key(m.id) {
                        SwipeRow({ deleteMemory(model, m) }, "Delete memory", model.stillMotion()) {
                            RecordRow(label, LinkRules.memoryContext(data, m, app.pokeplan.ui.AppFormats.display), lead = { MemoryLead(data, m, label, 48.dp) }, onClick = { onMemory(m.id) }, onClickLabel = "Open the memory")
                        }
                    }
                }
            }
        }
        PixelButton("Edit chapter", { editing = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

internal fun deleteMemory(model: AppModel, memory: Memory) {
    val link = model.link
    val before = model.linkData
    val label = link.memoryLabel(memory)
    link.deleteMemory(memory.id)
    model.offerUndo("Deleted: $label", link.undoTo(before))
}

private fun deleteEra(model: AppModel, era: Era) {
    val before = model.linkData
    model.link.deleteEra(era.id)
    model.offerUndo("Deleted: ${era.title}", model.link.undoTo(before))
}

private fun eraLine(data: LinkData, era: Era): String {
    val count = LinkRules.memoriesInEra(data, era.id).size
    val range = LinkRules.eraRangeLabel(era, app.pokeplan.ui.AppFormats.display).replace(" - ", " to ")
    return listOf(range, if (count == 1) "1 memory" else "$count memories").joinToString(", ")
}

private fun photoMime(bytes: ByteArray): String = when {
    bytes.size > 4 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte() -> "image/png"
    bytes.size > 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte() -> "image/jpeg"
    bytes.size > 12 && bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() -> "image/webp"
    else -> "image/png"
}

@OptIn(ExperimentalEncodingApi::class)
private fun decodePhoto(data: String): ImageBitmap? =
    if (data.isEmpty()) null else runCatching { decodePicture(Base64.decode(data)) }.getOrNull()

private fun decodePhotoBytes(bytes: ByteArray?): ImageBitmap? = bytes?.let { runCatching { decodePicture(it) }.getOrNull() }

@OptIn(ExperimentalEncodingApi::class)
internal val LocalPhotoBytes = androidx.compose.runtime.staticCompositionLocalOf<(MemoryPhoto) -> ByteArray?> {
    { p -> if (p.data.isEmpty()) null else runCatching { Base64.decode(p.data) }.getOrNull() }
}

private const val THUMB_EDGE = 320
private const val GRID_EDGE = 512
private const val LARGE_EDGE = 960

private val decodeGate = Semaphore(2)

private val thumbs = BitmapCache(CacheBudget.PHOTO_THUMBS)

@Composable
private fun rememberPhotoThumb(photo: MemoryPhoto, edge: Int = THUMB_EDGE): ImageBitmap? {
    val bytesOf = LocalPhotoBytes.current
    return rememberCachedImage(thumbs, "${photo.id}:${photo.data.length}:${photo.rotation}:$edge") {
        decodeGate.withPermit {
            withContext(Dispatchers.Default) {
                val shrunk = decodePhotoBytes(bytesOf(photo))?.fitted(edge)
                shrunk?.let { runCatching { it.turned(photo.rotation) }.getOrDefault(it) }
            }
        }
    }
}

@Composable
internal fun PhotoThumb(photo: MemoryPhoto, size: Dp = 96.dp, onClick: (() -> Unit)? = null) {
    val bitmap = rememberPhotoThumb(photo)
    PhotoImage(bitmap, photo.caption.ifBlank { "Photo" }, Modifier.size(size), onClick, "Open the photo")
}

@Composable
internal fun PhotoTile(photo: MemoryPhoto, modifier: Modifier, onClick: (() -> Unit)? = null) {
    PhotoImage(rememberPhotoThumb(photo, LARGE_EDGE), photo.caption.ifBlank { "Photo" }, modifier, onClick, "Open the photo")
}

@Composable
private fun PhotoImage(bitmap: ImageBitmap?, description: String?, modifier: Modifier, onClick: (() -> Unit)? = null, onClickLabel: String? = null) {
    val base = modifier.clip(PixelShape)
    val box = if (onClick == null) base else base.focusRing(PixelShape).clickable(role = Role.Button, onClickLabel = onClickLabel) { onClick() }
    if (bitmap != null) Image(bitmap, description, box, contentScale = ContentScale.Crop)
    else Box(box.background(Pixel.Shade))
}

internal fun openPhotos(model: AppModel, photos: List<MemoryPhoto>, start: MemoryPhoto, onOpenMemory: ((String) -> Unit)? = null) {
    val link = model.link
    val items = photos.map { p ->
        val memory = model.linkData.memories.firstOrNull { it.id == p.memoryId }
        MediaItem(
            p.id, MediaSource { withContext(Dispatchers.Default) { model.linkPhotoBytes(p) } }, p.mime,
            title = memory?.let { link.memoryLabel(it) },
            description = listOfNotNull(p.caption.ifBlank { null }, LinkRules.photoPeople(model.linkData, p).takeIf { it.isNotEmpty() }?.joinToString(", ")).joinToString(", ").ifBlank { null },
            dateLabel = memory?.takeIf { it.date.year != null }?.let { LinkRules.dateLabel(it.date, app.pokeplan.ui.AppFormats.display) },
            rotation = p.rotation,
        )
    }
    val memoryOf = photos.associate { it.id to it.memoryId }
    val config = PhotoViewerConfig(
        showMetadata = true, module = ModuleAccent.LINK, shareLabel = "photo",
        onRotate = { item, turns -> link.setPhotoRotation(item.id, turns) },
        actions = if (onOpenMemory == null) emptyList() else listOf(ViewerAction("Open memory") { item -> memoryOf[item.id]?.let(onOpenMemory) }),
    )
    model.photoViewer.open(items, photos.indexOfFirst { it.id == start.id }.coerceAtLeast(0), config)
}

@Composable
internal fun InitialTile(text: String, size: Dp) {
    Box(Modifier.size(size).clip(PixelShape).background(Pixel.Shade), contentAlignment = Alignment.Center) {
        Text(text.trim().take(1).uppercase().ifEmpty { "?" }, style = MaterialTheme.typography.titleLarge, color = Pixel.InkSoft)
    }
}

@Composable
internal fun MemoryLead(data: LinkData, memory: Memory, title: String, size: Dp) {
    val photo = LinkRules.coverOf(data, memory.id)
    if (photo != null) PhotoThumb(photo, size) else InitialTile(title, size)
}

@Composable
private fun TimelineRow(data: LinkData, memory: Memory, title: String, onOpen: () -> Unit) {
    val cover = LinkRules.coverOf(data, memory.id)
    val photos = if (cover == null) emptyList() else (listOf(cover) + LinkRules.photosOf(data, memory.id).filter { it.id != cover.id }).take(2)
    Column(
        Modifier.fillMaxWidth().clip(PixelShape).focusRing(PixelShape).clickable(onClickLabel = "Open the memory", role = Role.Button, onClick = onOpen)
            .padding(vertical = Spacing.XS),
        verticalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        if (photos.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            photos.forEach { PhotoTile(it, Modifier.weight(1f).aspectRatio(if (photos.size == 1) 2.4f else 1.6f)) }
        }
        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        val line = memoryDayLine(data, memory)
        if (line.isNotEmpty()) Text(line, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

private fun memoryDayLine(data: LinkData, memory: Memory): String {
    val d = memory.date
    val full = if (d.year != null && d.month != null && d.day != null) runCatching { kotlinx.datetime.LocalDate(d.year!!, d.month!!, d.day!!) }.getOrNull() else null
    val day = full?.let { "${weekdayShort(it)} ${it.dayOfMonth}" }?.let { if (d.approximate) "Around $it" else it }
    val who = LinkRules.peopleNames(data, memory.personIds)
    return listOfNotNull(day, who.takeIf { it.isNotEmpty() }?.let { if (day == null) "With $it" else "with $it" }).joinToString(", ")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimelineList(model: AppModel, data: LinkData, shown: List<Memory>, years: Boolean, onOpen: (String) -> Unit) {
    val groups = remember(shown) { LinkRules.monthGroups(shown) }
    val scope = rememberCoroutineScope()
    val allYears = groups.map { it.first.first }.distinct()
    val jumps = remember(allYears) { allYears.associateWith { BringIntoViewRequester() } }
    var viewing by remember(allYears) { mutableStateOf(allYears.first()) }
    if (years && allYears.size > 1) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        allYears.forEach { year ->
            ChoiceChip(year?.toString() ?: NO_YEAR, viewing == year, { viewing = year; scope.launch { jumps[year]?.bringIntoView() } }, key = accent)
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        groups.forEachIndexed { i, (month, group) ->
            val (year, m) = month
            val first = i == 0 || groups[i - 1].first.first != year
            GroupBox(
                if (year == null) NO_YEAR else if (m == null) "$year" else "${Calendars.monthName(m)} $year",
                if (first) Modifier.bringIntoViewRequester(jumps.getValue(year)) else Modifier,
            ) {
                group.forEach { memory ->
                    androidx.compose.runtime.key(memory.id) {
                        SwipeRow({ deleteMemory(model, memory) }, "Delete memory", model.stillMotion()) {
                            TimelineRow(data, memory, model.link.memoryLabel(memory)) { onOpen(memory.id) }
                        }
                    }
                    Rule()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GalleryControls(
    columns: Int, titles: Boolean, sort: GallerySort, descending: Boolean,
    onColumns: (Int) -> Unit, onTitles: (Boolean) -> Unit, onSort: (GallerySort) -> Unit, onDescending: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            PixelButton(
                "−", { onColumns(columns - 1) },
                Modifier.semantics { contentDescription = "Fewer columns" }, Pixel.InkSoft, enabled = columns > GalleryOrder.MIN_COLUMNS, compact = true,
            )
            Text("$columns columns", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            PixelButton(
                "+", { onColumns(columns + 1) },
                Modifier.semantics { contentDescription = "More columns" }, Pixel.InkSoft, enabled = columns < GalleryOrder.MAX_COLUMNS, compact = true,
            )
            Spacer(Modifier.weight(1f))
            PixelButton(if (titles) "Titles on" else "Titles off", { onTitles(!titles) }, Modifier, Pixel.InkSoft, compact = true)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            GallerySort.entries.forEach { s -> ChoiceChip(s.label, sort == s, { onSort(s) }, key = accent) }
            PixelButton(if (descending) "Descending" else "Ascending", { onDescending(!descending) }, Modifier, Pixel.InkSoft, compact = true)
        }
    }
}

@Composable
private fun GalleryGrid(
    photos: List<MemoryPhoto>, columns: Int, titles: Boolean, onColumns: (Int) -> Unit,
    title: (MemoryPhoto) -> String, detail: (MemoryPhoto) -> String, onOpen: (MemoryPhoto) -> Unit,
) {
    val current = androidx.compose.runtime.rememberUpdatedState(columns)
    val change = androidx.compose.runtime.rememberUpdatedState(onColumns)
    Column(
        Modifier.fillMaxWidth().pinchColumns(current, change),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        photos.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                row.forEach { p ->
                    val bitmap = rememberPhotoThumb(p, if (columns <= 3) GRID_EDGE else THUMB_EDGE)
                    val name = title(p)
                    Column(
                        Modifier.weight(1f).clip(PixelShape).focusRing(PixelShape).clickable(role = Role.Button, onClickLabel = "Open the photo") { onOpen(p) },
                        verticalArrangement = Arrangement.spacedBy(Spacing.XS),
                    ) {
                        PhotoImage(bitmap, p.caption.ifBlank { name }, Modifier.fillMaxWidth().aspectRatio(1f))
                        if (titles) {
                            val text = if (columns >= 5) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall
                            Text(name, style = text, maxLines = if (columns >= 4) 1 else 2, overflow = TextOverflow.Ellipsis)
                            val d = detail(p)
                            if (d.isNotBlank()) Text(d, style = text, color = Pixel.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private fun Modifier.pinchColumns(columns: androidx.compose.runtime.State<Int>, onColumns: androidx.compose.runtime.State<(Int) -> Unit>): Modifier =
    pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            var zoom = 1f
            do {
                val event = awaitPointerEvent()
                if (event.changes.count { it.pressed } >= 2) {
                    zoom *= event.calculateZoom()
                    if (zoom > 1.25f) { onColumns.value(columns.value - 1); zoom = 1f }
                    else if (zoom < 0.8f) { onColumns.value(columns.value + 1); zoom = 1f }
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                }
            } while (event.changes.any { it.pressed })
        }
    }

@Composable
internal fun PhotoGrid(photos: List<MemoryPhoto>, onOpen: (MemoryPhoto) -> Unit) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 600.dp) 3 else 2
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            photos.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    row.forEach { ph ->
                        val bitmap = rememberPhotoThumb(ph, GRID_EDGE)
                        Column(
                            Modifier.weight(1f).clip(PixelShape).focusRing(PixelShape).clickable(role = Role.Button, onClickLabel = "Open the photo") { onOpen(ph) },
                            verticalArrangement = Arrangement.spacedBy(Spacing.XS),
                        ) {
                            PhotoImage(bitmap, ph.caption.ifBlank { "Photo" }, Modifier.fillMaxWidth().aspectRatio(1f))
                            Text(ph.caption, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    repeat(columns - row.size) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun PhotoRow(photo: MemoryPhoto, caption: String, onCaption: (String) -> Unit, onRemove: () -> Unit, candidates: List<Person>, tagged: List<String>, onTag: (List<String>) -> Unit, isCover: Boolean, onCover: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelField(caption, { onCaption(it.take(LinkRules.PHOTO_CAPTION_MAX)) }, Modifier.fillMaxWidth(), label = "Caption", singleLine = true, keyboardOptions = sentenceKeys)
        WhoIsIn(candidates, tagged, onTag)
        ChoiceChip("Cover photo", isCover, onCover, key = accent)
        PixelButton("Remove", { onRemove() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

@Composable
private fun PickTile(picked: Boolean, modifier: Modifier, content: @Composable (Modifier) -> Unit) {
    content(modifier.aspectRatio(1f).then(if (picked) Modifier.border(3.dp, accent, PixelShape) else Modifier))
}

@Composable
private fun StoredTile(photo: MemoryPhoto, modifier: Modifier, onClick: () -> Unit) {
    PhotoImage(rememberPhotoThumb(photo, GRID_EDGE), photo.caption.ifBlank { "Photo" }, modifier, onClick, "Edit the photo")
}

@Composable
private fun StagedTile(photo: StagedPhoto, modifier: Modifier, onClick: () -> Unit) {
    val bitmap by produceState<ImageBitmap?>(null, photo.data) {
        value = decodeGate.withPermit { withContext(Dispatchers.Default) { decodePhoto(photo.data)?.fitted(THUMB_EDGE) } }
    }
    PhotoImage(bitmap, "Photo to add", modifier, onClick, "Edit the photo")
}

private const val PHOTO_COLUMNS = 3

private class StagedPhoto(val mime: String, val data: String, caption: String = "") {
    var caption by mutableStateOf(caption)
    var people by mutableStateOf<List<String>>(emptyList())
    var cover by mutableStateOf(false)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WhoIsIn(candidates: List<Person>, tagged: List<String>, onTag: (List<String>) -> Unit) {
    if (candidates.isEmpty()) return
    FieldLabel("In this photo")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        candidates.forEach { p -> ChoiceChip(LinkRules.displayName(p), p.id in tagged, { onTag(if (p.id in tagged) tagged - p.id else tagged + p.id) }, key = accent) }
    }
}

@Composable
private fun StagedPhotoRow(photo: StagedPhoto, candidates: List<Person>, onCover: () -> Unit, onRemove: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelField(photo.caption, { photo.caption = it.take(LinkRules.PHOTO_CAPTION_MAX) }, Modifier.fillMaxWidth(), label = "Caption", singleLine = true, keyboardOptions = sentenceKeys)
        WhoIsIn(candidates, photo.people) { photo.people = it }
        ChoiceChip("Cover photo", photo.cover, onCover, key = accent)
        PixelButton("Remove", onRemove, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

private const val TIMELINE_PAGE = 30
private const val GALLERY_PAGE = 60

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MemoriesScreen(model: AppModel, openPokemon: (String) -> Unit = {}) {
    val link = model.link
    val data = model.linkData
    val memories = remember(data) { link.memories() }
    val eras = link.eras()
    val jump = remember { takeJump(LinkSection.MEMORIES) }
    var tab by remember { mutableStateOf(jump?.tab ?: 0) }
    var detailId by remember { mutableStateOf(jump?.id?.takeIf { jump.tab != MEMORIES_CHAPTERS }) }
    var editingDetail by remember { mutableStateOf(false) }
    var openEraId by remember { mutableStateOf(jump?.id?.takeIf { jump.tab == MEMORIES_CHAPTERS }) }
    val start = remember { model.startRequest as? StartMemory }
    var adding by rememberSaveable { mutableStateOf(model.addMemoryRequested || start != null) }
    androidx.compose.runtime.LaunchedEffect(Unit) { if (model.addMemoryRequested || start != null) adding = true; model.addMemoryRequested = false; if (start != null) model.startRequest = null }

    val detail = detailId?.let { id -> data.memories.firstOrNull { it.id == id } }
    if (detailId != null && detail == null) androidx.compose.runtime.LaunchedEffect(detailId) { detailId = null; editingDetail = false }
    val scroll = rememberScrollState()
    var filter by remember { mutableStateOf(TimelineFilter()) }
    var timelinePages by remember(filter) { mutableStateOf(1) }
    val reveal = rememberPullReveal(scroll, keepOpen = { !filter.isEmpty }, onClose = { filter = TimelineFilter() })
    val pullOn = (tab == 0 || tab == MEMORIES_GALLERY) && detail == null
    androidx.compose.runtime.LaunchedEffect(tab, pullOn) { reveal.close() }
    val era = openEraId?.takeIf { tab == MEMORIES_CHAPTERS && detail == null }?.let { id -> eras.firstOrNull { it.id == id } }
    if (era != null) {
        ChapterPage(model, era, openPokemon, onBack = { openEraId = null }, onMemory = { detailId = it })
        return
    }
    SectionScaffold(
        LinkSection.MEMORIES.label, null, onBack = { model.linkSection = null }, icon = LinkSection.MEMORIES.icon, color = Module.LINK.look.header,
        scrollState = scroll, bodyModifier = if (pullOn) Modifier.pullReveal(reveal) else Modifier,
        trailing = { LinkMenuKey(model) },
        foot = if (detail != null || adding || tab == MEMORIES_GALLERY) null else { {
            PixelButton(if (tab == 0) "Add memory" else "Add chapter", { adding = true }, Modifier.weight(1f), accent, main = true)
        } },
    ) {
        if (detail != null) {
            UpTo { if (editingDetail) editingDetail = false else detailId = null }
            if (editingDetail) FormBox { MemoryForm(model, existing = detail, onDone = { editingDetail = false }) }
            else MemoryDetail(
                model, detail, onEdit = { editingDetail = true },
                onPerson = { id -> openPerson(model, id) }, onChapter = { id -> detailId = null; tab = MEMORIES_CHAPTERS; openEraId = id },
            )
            return@SectionScaffold
        }

        if (adding && tab == 0) {
            UpTo { adding = false }
            FormBox {
                MemoryForm(
                    model, existing = null, preset = start?.preset,
                    onSaved = start?.from?.let { f -> { saved: Memory -> model.integrations.linkRecords(f, RecordRef(RecordRef.MEMORY, saved.id)); Unit } },
                    onDone = { adding = false },
                )
            }
            return@SectionScaffold
        }
        if (adding && tab == MEMORIES_CHAPTERS) {
            UpTo { adding = false }
            FormBox { EraForm(model, existing = null, onDone = { adding = false }) }
            return@SectionScaffold
        }
        if (!reveal.open) LinkScene(model, LinkPlaceArt.MEMORIES, openPokemon)
        PageTabs(listOf(0, MEMORIES_CHAPTERS, MEMORIES_GALLERY), tab, { listOf("Timeline", "Chapters", "Gallery")[it] }) { tab = it; openEraId = null; adding = false }
        if (tab == 0) {
            val filtered = remember(memories, filter, data) { LinkRules.filterTimeline(memories, filter, data) }
            val shown = remember(filtered, timelinePages) { filtered.take(timelinePages * TIMELINE_PAGE) }
            if (memories.size > 1) PullRevealSlot(reveal, model.stillMotion()) {
                SearchFieldRow(filter.query, { filter = filter.copy(query = it) }, reveal::close, "Search memories", 40)
                TimelineFilters(model, filter) { filter = it }
            }
            if (memories.isEmpty()) EmptyState("No memories yet")
            else if (filtered.isEmpty()) Text("No memory matches.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            else {
                TimelineList(model, data, shown, years = reveal.open) { detailId = it }
                if (filtered.size > shown.size) PixelButton("Show more (${filtered.size - shown.size} left)", { timelinePages++ }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            }
        } else if (tab == 1) {
            if (eras.isEmpty()) EmptyState("No chapters yet")
            else {
                LinkColumn {
                    eras.forEach { era ->
                        androidx.compose.runtime.key(era.id) {
                            SwipeRow({ deleteEra(model, era) }, "Delete chapter", model.stillMotion()) {
                                RecordRow(era.title, eraLine(data, era), onClick = { openEraId = era.id }, onClickLabel = "Open the chapter")
                            }
                        }
                    }
                }
            }
        } else {
            val gs = data.settings
            val columns = GalleryOrder.columns(gs.galleryColumns)
            val sort = GallerySort.from(gs.gallerySort)
            fun save(c: Int = columns, titles: Boolean = gs.galleryTitles, s: GallerySort = sort, desc: Boolean = gs.galleryDescending) =
                link.setGalleryView(c.coerceIn(GalleryOrder.MIN_COLUMNS, GalleryOrder.MAX_COLUMNS), titles, s.name, desc)
            val allPhotos = remember(data, sort, gs.galleryDescending) { orderPhotos(data, sort, gs.galleryDescending) }
            var galleryPages by remember(sort, gs.galleryDescending) { mutableStateOf(1) }
            val photos = remember(allPhotos, galleryPages) { allPhotos.take(galleryPages * GALLERY_PAGE) }
            if (allPhotos.isEmpty()) EmptyState("No photos yet")
            else {
                PullRevealSlot(reveal, model.stillMotion()) {
                    GalleryControls(
                        columns, gs.galleryTitles, sort, gs.galleryDescending,
                        onColumns = { save(c = it) }, onTitles = { save(titles = it) }, onSort = { save(s = it) }, onDescending = { save(desc = it) },
                    )
                }
                GroupBox {
                    GalleryGrid(
                        photos, columns, gs.galleryTitles, onColumns = { save(c = it) },
                        title = { p -> data.memories.firstOrNull { it.id == p.memoryId }?.let { link.memoryLabel(it) } ?: "Photo" },
                        detail = { p -> p.caption.ifBlank { data.memories.firstOrNull { it.id == p.memoryId }?.let { LinkRules.dateLabel(it.date, app.pokeplan.ui.AppFormats.display) }.orEmpty() } },
                    ) { p -> openPhotos(model, allPhotos, p) { id -> detailId = id } }
                }
                if (allPhotos.size > photos.size) PixelButton("Show more (${allPhotos.size - photos.size} left)", { galleryPages++ }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            }
        }
    }
}

private class DateInput(initial: PartialDate) {
    var year by mutableStateOf(initial.year?.toString().orEmpty())
    var month by mutableStateOf(initial.month)
    var day by mutableStateOf(initial.day?.toString().orEmpty())
    var approximate by mutableStateOf(initial.approximate)

    fun value(): PartialDate = PartialDate(
        year = year.toIntOrNull(),
        month = month,
        day = day.toIntOrNull(),
        approximate = approximate,
    )
}

private fun dateInputText(d: PartialDate): String = when {
    !d.known -> ""
    d.year != null -> LinkRules.dateLabel(d, app.pokeplan.ui.AppFormats.display)
    else -> listOfNotNull(d.month?.let { Calendars.monthName(it, short = true) }, d.day?.toString()).joinToString(" ")
}

@Composable
private fun PartialDateEditor(input: DateInput, label: String) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        FieldLabel(label)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
            DigitsField(
                input.year, { input.year = it }, 4, Modifier.weight(1f),
                label = "Year", placeholder = "unknown",
            )
            PixelDropdown(
                listOf<Int?>(null) + (1..12).toList(), input.month,
                { m -> if (m == null) NO_MONTH else Calendars.monthName(m, short = true) }, { m -> input.month = m },
                Modifier.weight(1.2f), key = accent, label = "Month",
            )
            DigitsField(
                input.day, { input.day = it }, 2, Modifier.weight(0.8f),
                label = "Day",
            )
        }
        ToggleRow("Around then", input.approximate) { input.approximate = it }
    }
}

internal data class MemoryPreset(val title: String, val date: PartialDate, val personIds: List<String> = emptyList(), val place: String = "")

@OptIn(ExperimentalLayoutApi::class, ExperimentalEncodingApi::class)
@Composable
internal fun MemoryForm(
    model: AppModel, existing: Memory?, presetPersonId: String? = null, preset: MemoryPreset? = null,
    onSaved: ((Memory) -> Unit)? = null, presetEraId: String? = null, onDone: () -> Unit,
) {
    val draft = model.formDraft("link:memory:${existing?.id}:$presetPersonId:$presetEraId")
    app.pokeplan.ui.screens.UpTo(onDone)
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    val link = model.link
    val data = model.linkData
    val key = existing?.id ?: "new"
    var title by draft.saved("title") { mutableStateOf(existing?.title ?: preset?.title.orEmpty()) }
    var note by draft.saved("note") { mutableStateOf(existing?.note.orEmpty()) }
    val date = draft.kept("date") { DateInput(existing?.date ?: preset?.date ?: PartialDate()) }
    var place by draft.saved("place") { mutableStateOf(existing?.place ?: preset?.place.orEmpty()) }
    var time by draft.saved("time") { mutableStateOf(existing?.time.orEmpty()) }
    var personIds by draft.kept("personIds") { mutableStateOf(existing?.personIds ?: preset?.personIds ?: listOfNotNull(presetPersonId)) }
    var eraIds by draft.kept("eraIds") { mutableStateOf(existing?.eraIds ?: listOfNotNull(presetEraId)) }
    var message by remember(key) { mutableStateOf<String?>(null) }


    val stored = existing?.let { link.photosOf(it.id) }.orEmpty()
    val staged = draft.kept("staged") { mutableStateListOf<StagedPhoto>() }
    var removed by draft.kept("removed") { mutableStateOf(setOf<String>()) }
    val captions = draft.kept("captions") { mutableStateMapOf<String, String>() }
    val photoPeople = draft.kept("photoPeople") { mutableStateMapOf<String, List<String>>() }
    var coverId by draft.kept("coverId") { mutableStateOf(existing?.coverId) }
    val inThisMemory = data.people.filter { it.id in personIds }
    val shown = stored.filter { it.id !in removed }
    var photoProblem by remember(key) { mutableStateOf<String?>(null) }
    fun pickPhoto() {
        val images = model.images ?: return
        images.choose { bytes, why ->
            if (bytes == null) { photoProblem = why; return@choose }
            staged += StagedPhoto(photoMime(bytes), Base64.encode(bytes)); photoProblem = null
        }
    }

    fun pickPhotos(chooser: PhotoBatchChooser?, max: Int) {
        if (chooser == null) return
        chooser.choose(max) { bytes, why ->
            if (bytes == null) { photoProblem = why; return@choose }
            bytes.forEach { staged += StagedPhoto(photoMime(it), Base64.encode(it)) }
            photoProblem = null
        }
    }
    val photoCount = shown.size + staged.size
    var picked by remember(key) { mutableStateOf<Any?>(null) }
    val workshop = model.services.images
    var fromVideo by draft.kept("fromVideo") { mutableStateOf(false) }
    FormStack {
        if (existing == null) app.pokeplan.ui.screens.FormHeadline("Add a memory")
        FormGroup {
            PixelField(title, { title = it.take(LinkRules.MEMORY_TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Title", singleLine = true, keyboardOptions = sentenceKeys)
            PixelField(note, { note = it.take(LinkRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note", minLines = 2, keyboardOptions = sentenceKeys, long = true)
            PartialDateEditor(date, "Date")
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                PixelField(place, { place = it.take(LinkRules.FIELD_MAX) }, Modifier.weight(1f), label = "Place", singleLine = true, keyboardOptions = wordKeys)
                PixelField(time, { time = it.take(32) }, Modifier.weight(0.7f), label = "Time", singleLine = true)
            }
        }
        if (photoCount > 0 || model.images != null || model.galleryPhotos != null || model.filePhotos != null || workshop != null) {
            if (photoCount > 0) FieldLabel("Photos")
            val tiles: List<Any> = shown + staged.toList()
            tiles.chunked(PHOTO_COLUMNS).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    row.forEach { tile ->
                        PickTile(picked == tile, Modifier.weight(1f)) { m ->
                            val pick = { picked = if (picked == tile) null else tile }
                            if (tile is MemoryPhoto) StoredTile(tile, m, pick) else if (tile is StagedPhoto) StagedTile(tile, m, pick)
                        }
                    }
                    repeat(PHOTO_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
                val open = row.firstOrNull { it == picked }
                if (open is MemoryPhoto) PhotoRow(
                    open, captions[open.id] ?: open.caption, { captions[open.id] = it }, { removed = removed + open.id; picked = null },
                    inThisMemory, (photoPeople[open.id] ?: open.personIds).filter { it in personIds }, { photoPeople[open.id] = it },
                    isCover = coverId == open.id, onCover = { staged.forEach { it.cover = false }; coverId = if (coverId == open.id) null else open.id },
                )
                if (open is StagedPhoto) StagedPhotoRow(open, inThisMemory, onCover = { val on = !open.cover; staged.forEach { it.cover = false }; open.cover = on; if (on) coverId = null }) { staged.remove(open); picked = null }
            }
            val room = (LinkRules.PHOTOS_PER_MEMORY_MAX - photoCount).coerceAtLeast(1)
            PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                if (model.images != null && model.galleryPhotos == null) PixelButton("Add a photo", { pickPhoto() }, color = Pixel.InkSoft, compact = true)
                if (model.galleryPhotos != null) PixelButton("Add photos", { pickPhotos(model.galleryPhotos, room) }, color = Pixel.InkSoft, compact = true)
                if (model.filePhotos != null) PixelButton("From files", { pickPhotos(model.filePhotos, room) }, color = Pixel.InkSoft, compact = true)
                if (workshop != null && LinkRules.PHOTOS_PER_MEMORY_MAX - photoCount > 0) PixelButton("From a video", { fromVideo = true }, color = Pixel.InkSoft, compact = true)
            }
            if (fromVideo && workshop != null) VideoFramePicker(model, workshop, { staged += StagedPhoto("image/jpeg", Base64.encode(it)); photoProblem = null; fromVideo = false }, { fromVideo = false })
            photoProblem?.let { Report(model, it, NoticeTone.WARNING) }
        }
        if (existing != null) {
            MemoryEventLinks(model, existing.id)
            LinkedRecordsSection(model, RecordRef(RecordRef.MEMORY, existing.id), listOf(RecordRef.JOURNAL, RecordRef.BILL, RecordRef.CHORE, RecordRef.ACTIVITY))
        }
        if (data.people.isNotEmpty()) {
            FieldLabel("People")
            MemoryPeople(data.people.filter { !it.archived || it.id in personIds }, link.memories().flatMap { it.personIds }, personIds) { id -> personIds = if (id in personIds) personIds - id else personIds + id }
        }
        if (data.eras.isNotEmpty()) {
            FieldLabel("Chapters")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                link.eras().forEach { e -> ChoiceChip(e.title, e.id in eraIds, { eraIds = if (e.id in eraIds) eraIds - e.id else eraIds + e.id }, key = accent) }
            }
        }
        FormSave("Save", {
            val out = link.saveMemory(
                existing?.id, title, date.value(), note, time, place, personIds, eraIds,
                addPhotos = staged.map { LinkStore.NewPhoto(it.data, it.mime, it.caption, it.people, it.cover) },
                removePhotoIds = removed, captions = captions.toMap(), photoPeople = photoPeople.toMap(), coverPhotoId = coverId.orEmpty(),
            )
            if (out.record == null) { message = out.refused; out.refused?.let(model::refused); return@FormSave }
            message = null; photoProblem = null; model.saved(); onSaved?.invoke(out.record!!); onDone()
        }, accent, enabled = title.isNotBlank() || note.isNotBlank() || date.value().year != null || photoCount > 0)
        if (existing != null) PixelButton("Delete", {
            onDone()
            deleteMemory(model, existing)
        }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

private const val PEOPLE_SHOWN = 6

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemoryPeople(people: List<Person>, recent: List<String>, chosen: List<String>, onToggle: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    val byId = people.associateBy { it.id }
    val picked = people.filter { it.id in chosen }
    val others = (recent.mapNotNull { byId[it] } + people).distinctBy { it.id }.filter { it.id !in chosen }
    val offered = if (query.isNotBlank()) others.filter { LinkRules.displayName(it).contains(query.trim(), ignoreCase = true) }.take(PEOPLE_SHOWN)
    else if (people.size <= PEOPLE_SHOWN) others else others.take(PEOPLE_SHOWN - 1)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (people.size > PEOPLE_SHOWN) PixelField(query, { query = it.take(30) }, Modifier.fillMaxWidth(), placeholder = "Search people", singleLine = true)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            (picked + offered).forEach { p -> ChoiceChip(LinkRules.displayName(p), p.id in chosen, { onToggle(p.id); query = "" }, key = accent) }
        }
    }
}

@Composable
internal fun EraForm(model: AppModel, existing: Era?, onDone: () -> Unit) {
    val draft = model.formDraft("link:era:${existing?.id}")
    app.pokeplan.ui.screens.UpTo(onDone)
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    val link = model.link
    val key = existing?.id ?: "new"
    var title by draft.saved("title") { mutableStateOf(existing?.title.orEmpty()) }
    var note by draft.saved("note") { mutableStateOf(existing?.note.orEmpty()) }
    val start = draft.kept("start") { DateInput(existing?.start ?: PartialDate()) }
    val end = draft.kept("end") { DateInput(existing?.end ?: PartialDate()) }
    var message by remember(key) { mutableStateOf<String?>(null) }
    var editing by draft.kept("editing") { mutableStateOf<String?>(null) }
    FormStack {
        if (existing == null) app.pokeplan.ui.screens.FormHeadline("Add a chapter")
        PixelField(title, { title = it.take(LinkRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Title", singleLine = true, large = true, keyboardOptions = wordKeys)
        GroupBox {
            FormSetting("Note", note, editing, { editing = it }) {
                PixelField(note, { note = it.take(LinkRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note", minLines = 2, keyboardOptions = sentenceKeys, long = true)
            }
            FormSetting("Start", dateInputText(start.value()), editing, { editing = it }) { PartialDateEditor(start, "Start") }
            FormSetting("End", dateInputText(end.value()), editing, { editing = it }) { PartialDateEditor(end, "End") }
        }
        FormSave("Save", {
            val out = if (existing == null) link.addEra(title, start.value(), end.value(), note)
            else link.updateEra(existing.copy(title = title, note = note, start = start.value(), end = end.value()))
            if (out.record == null) { message = out.refused; out.refused?.let(model::refused) } else { message = null; model.saved(); onDone() }
        }, accent, enabled = title.isNotBlank())
        if (existing != null) PixelButton("Delete", {
            onDone()
            deleteEra(model, existing)
        }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}
