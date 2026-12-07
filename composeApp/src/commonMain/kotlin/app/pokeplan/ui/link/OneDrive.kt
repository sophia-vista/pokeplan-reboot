package app.pokeplan.ui.link

import app.pokeplan.ui.screens.EmptyState
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.pokeplan.link.LinkRules
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.OneDrive
import app.pokeplan.ui.OneDriveItem
import app.pokeplan.ui.OneDriveSource
import app.pokeplan.ui.OneDriveState
import app.pokeplan.ui.Report
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.PixelToggle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.focusRing
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import org.jetbrains.compose.resources.decodeToImageBitmap

private val accent: Color @Composable get() = ModuleAccent.LINK.accent

/** One photo tile's side: big enough to see a photo, small enough to keep two in a row at 540 px. */
private const val TILE = 112

/** The one or two words the Sections menu shows for the optional OneDrive source. */
internal fun oneDriveDetail(state: OneDriveState): String = when (state) {
    OneDriveState.CONNECTED -> "connected"
    OneDriveState.CONNECTING -> "waiting"
    OneDriveState.NEEDS_SIGN_IN -> "check sign-in"
    OneDriveState.NOT_SET_UP, OneDriveState.DISCONNECTED -> "connect"
    OneDriveState.UNAVAILABLE -> "unavailable"
}

/** The MIME type a picture's first bytes say it is; OneDrive gives PNG, JPEG or WebP. */
private fun photoMime(bytes: ByteArray): String = when {
    bytes.size > 4 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte() -> "image/png"
    bytes.size > 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte() -> "image/jpeg"
    bytes.size > 12 && bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() -> "image/webp"
    else -> "image/png"
}

/**
 * LINK's optional OneDrive place: connect the read-only source, walk its folders and photos, and add a photo to a
 * memory the player already keeps. Nothing here writes, moves or deletes on OneDrive.
 */
@Composable
internal fun OneDriveScreen(model: AppModel) {
    val source = model.oneDrive
    if (source == null) {
        // The Sections entry is hidden without a source; this is only the desktop and web fallback.
        EmptyState("OneDrive isn't available here")
        return
    }
    var state by remember(source) { mutableStateOf(source.state()) }
    var problem by remember(source) { mutableStateOf<String?>(null) }
    val connect = {
        problem = null
        state = OneDriveState.CONNECTING
        source.connect { next, why ->
            state = next
            problem = why
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        when (state) {
            OneDriveState.NOT_SET_UP -> EmptyState("OneDrive isn't set up on this build")
            OneDriveState.DISCONNECTED, OneDriveState.NEEDS_SIGN_IN -> PixelButton("Connect OneDrive", connect, Modifier.fillMaxWidth(), accent, compact = true)
            OneDriveState.CONNECTING -> {
                Text("Waiting for Microsoft…", style = MaterialTheme.typography.bodyLarge)
                PixelButton("Connect again", connect, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            }
            OneDriveState.CONNECTED -> {
                TextBox {
                    RecordRow(
                        "Connected", "",
                        trail = { PixelButton("Disconnect", { problem = null; source.disconnect { next, why -> state = next; problem = why } }, color = Pixel.InkSoft, compact = true) },
                    )
                }
                OneDriveBrowser(model, source)
            }
            OneDriveState.UNAVAILABLE -> {
                EmptyState("OneDrive isn't available right now")
                PixelButton("Connect again", connect, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            }
        }
        problem?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

/** The folders and photos of the connected drive, one folder at a time; tapping a photo opens the add-to-memory panel. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OneDriveBrowser(model: AppModel, source: OneDriveSource) {
    var folderId by remember { mutableStateOf<String?>(null) }
    var folderName by remember { mutableStateOf<String?>(null) }
    var items by remember { mutableStateOf<List<OneDriveItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var problem by remember { mutableStateOf<String?>(null) }
    // The photos the panel is about to add: one tapped photo, or every marked photo in select mode.
    var panel by remember { mutableStateOf<List<OneDriveItem>?>(null) }
    var selecting by remember { mutableStateOf(false) }
    val marked = remember { mutableStateMapOf<String, OneDriveItem>() }
    val thumbs = remember { mutableStateMapOf<String, ImageBitmap>() }
    val tried = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(folderId) {
        loading = true
        problem = null
        source.children(folderId) { list, why ->
            items = list.orEmpty()
            problem = why
            loading = false
        }
    }

    val folder = folderId
    if (folder != null) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            PixelButton("Up", { panel = null; folderId = null; folderName = null }, color = accent, compact = true)
            Text(folderName.orEmpty(), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    val trouble = problem
    val folders = items.filter { it.folder }
    val photos = items.filterNot { it.folder }
    when {
        trouble != null -> Report(model, trouble, NoticeTone.WARNING)
        loading -> Text("Loading…", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        items.isEmpty() -> EmptyState("Nothing here")
        else -> TextBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                folders.forEach { item ->
                    RecordRow(
                        item.name, if (item.childCount == 1) "1 item" else "${item.childCount} items",
                        onClick = { panel = null; folderId = item.id; folderName = item.name },
                        onClickLabel = "Open the folder",
                    )
                }
                if (photos.isNotEmpty()) {
                    PixelButton(
                        if (selecting) "Done selecting" else "Select several photos",
                        { selecting = !selecting; panel = null; if (!selecting) marked.clear() },
                        Modifier.fillMaxWidth(), if (selecting) Pixel.InkSoft else accent, compact = true,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                        verticalArrangement = Arrangement.spacedBy(Spacing.S),
                    ) {
                        photos.forEach { item ->
                            PhotoTile(item, source, thumbs, tried, selecting, marked.containsKey(item.id)) {
                                if (selecting) {
                                    panel = null
                                    if (marked.containsKey(item.id)) marked.remove(item.id) else marked[item.id] = item
                                } else panel = if (panel?.singleOrNull()?.id == item.id) null else listOf(item)
                            }
                        }
                    }
                    if (selecting) {
                        Text(
                            if (marked.isEmpty()) "Tap photos to select them; they stay selected across folders." else "${marked.size} selected",
                            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                        )
                        if (marked.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            PixelButton("Add ${marked.size} to a memory", { panel = marked.values.sortedBy { it.name.lowercase() } }, Modifier.weight(1f), accent, compact = true)
                            PixelButton("Clear", { marked.clear(); panel = null }, color = Pixel.InkSoft, compact = true)
                        }
                    }
                }
            }
        }
    }
    panel?.let { chosen ->
        AddToMemoryPanel(model, source, chosen, thumbs, onAdded = { ids -> ids.forEach { marked.remove(it) }; if (marked.isEmpty()) selecting = false }) { panel = null }
    }
}

/** One OneDrive photo: its thumbnail once it is fetched (and never twice), or a blank tile, with its name under it. */
@Composable
private fun PhotoTile(
    item: OneDriveItem,
    source: OneDriveSource,
    thumbs: MutableMap<String, ImageBitmap>,
    tried: MutableMap<String, Boolean>,
    selecting: Boolean,
    selected: Boolean,
    onOpen: () -> Unit,
) {
    val bitmap = thumbs[item.id]
    LaunchedEffect(item.id) {
        if (thumbs.containsKey(item.id) || tried[item.id] == true) return@LaunchedEffect
        tried[item.id] = true
        source.thumbnail(item.id) { bytes, _ ->
            if (bytes != null) runCatching { bytes.decodeToImageBitmap() }.getOrNull()?.let { thumbs[item.id] = it }
        }
    }
    Column(
        Modifier.width(TILE.dp).clip(PixelShape).focusRing(PixelShape)
            .semantics { if (selecting) stateDescription = if (selected) "Selected" else "Not selected" }
            .clickable(role = if (selecting) Role.Checkbox else Role.Button, onClickLabel = if (selecting) "Select the photo" else "Open the photo") { onOpen() },
        verticalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(PixelShape)) {
            if (bitmap != null) Image(bitmap, item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Box(Modifier.fillMaxSize().background(Pixel.Shade))
            if (selecting) Box(Modifier.align(Alignment.TopEnd).padding(Spacing.XS)) { PixelToggle(selected) }
        }
        Text(item.name, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** How many memories the destination list shows before "Show all"; a long archive is not walked in one scroll. */
private const val DESTINATIONS_SHOWN = 6

/**
 * Photos chosen from the drive (one tapped, or every one marked in select mode), waiting for the memory they join. No
 * memory is chosen for the player: the list shows each one's name, date and people, nothing is selected until one is
 * tapped, and the add key stays off until then (owner's Sprint 1 list: the newest memory used to be picked silently).
 * A memory keeps up to 9 photos: more than fit is said before adding, and the rest stay selected.
 */
@OptIn(ExperimentalEncodingApi::class, ExperimentalLayoutApi::class)
@Composable
private fun AddToMemoryPanel(
    model: AppModel,
    source: OneDriveSource,
    items: List<OneDriveItem>,
    thumbs: MutableMap<String, ImageBitmap>,
    onAdded: (List<String>) -> Unit,
    onClose: () -> Unit,
) {
    val link = model.link
    val memories = link.memories()
    val key = items.map { it.id }
    var memoryId by remember(key) { mutableStateOf<String?>(null) }
    var showAll by remember(key) { mutableStateOf(false) }
    var find by remember(key) { mutableStateOf("") }
    var message by remember(key) { mutableStateOf<String?>(null) }
    var busy by remember(key) { mutableStateOf(false) }
    val chosen = memories.firstOrNull { it.id == memoryId }
    val room = chosen?.let { OneDrive.photoRoom(link.photosOf(it.id).size, items.size) }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle(if (items.size == 1) "Add to a memory" else "Add ${items.size} photos to a memory", small = true)
            val single = items.singleOrNull()
            if (single != null) {
                val bitmap = thumbs[single.id]
                if (bitmap != null) Image(bitmap, single.name, Modifier.fillMaxWidth().aspectRatio(bitmap.width.toFloat() / bitmap.height), contentScale = ContentScale.Fit)
                else Box(Modifier.fillMaxWidth().height(160.dp).clip(PixelShape).background(Pixel.Shade))
                Text(single.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                items.forEach { item ->
                    val bitmap = thumbs[item.id]
                    if (bitmap != null) Image(bitmap, item.name, Modifier.width(56.dp).aspectRatio(1f).clip(PixelShape), contentScale = ContentScale.Crop)
                    else Box(Modifier.width(56.dp).aspectRatio(1f).clip(PixelShape).background(Pixel.Shade))
                }
            }
            if (memories.isEmpty()) Text("No memories yet.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            else {
                // A chosen memory stays on the list even past the short cut.
                if (memories.size > DESTINATIONS_SHOWN) PixelField(find, { find = it.take(40) }, Modifier.fillMaxWidth(), label = "Find a memory", singleLine = true)
                val found = if (find.isBlank()) null else link.search(find, app.pokeplan.link.SearchFilter(kinds = setOf(app.pokeplan.link.HitKind.MEMORY))).map { it.id }.toSet()
                val visible = if (found != null) memories.filter { it.id in found } else if (showAll) memories else memories.take(DESTINATIONS_SHOWN).let { top -> if (chosen != null && chosen !in top) top + chosen else top }
                if (found != null && visible.isEmpty()) Text("No memory matches.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                visible.forEach { m ->
                    val people = m.personIds.mapNotNull { id -> link.data.people.firstOrNull { it.id == id }?.let(LinkRules::displayName) }
                    RecordRow(
                        link.memoryLabel(m), listOf(LinkRules.dateLabel(m.date), people.joinToString(", ")).filter { it.isNotBlank() }.joinToString(" · "),
                        trail = { Box(Modifier.semantics { stateDescription = if (m.id == memoryId) "Selected" else "Not selected" }) { PixelToggle(m.id == memoryId) } },
                        onClick = { memoryId = m.id; message = null },
                        onClickLabel = "Choose this memory",
                    )
                }
                if (found == null && !showAll && memories.size > DESTINATIONS_SHOWN) PixelButton("Show all ${memories.size}", { showAll = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                if (room != null && room < items.size) Text(
                    if (room == 0) "That memory already keeps ${LinkRules.PHOTOS_PER_MEMORY_MAX} photos." else "Only $room more fit in that memory; the rest stay selected.",
                    style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                )
                PixelButton(
                    when {
                        chosen == null -> "Choose a memory first"
                        items.size == 1 -> "Add to this memory"
                        else -> "Add ${room ?: items.size} to this memory"
                    },
                    {
                        val id = memoryId ?: return@PixelButton
                        val batch = items.take(room ?: items.size)
                        busy = true
                        message = null
                        val added = mutableListOf<String>()
                        var firstProblem: String? = null
                        fun finish() {
                            busy = false
                            if (added.isNotEmpty()) { model.haptic(); model.say(if (added.size == 1) "Added." else "Added ${added.size} photos.") }
                            onAdded(added.toList())
                            if (firstProblem == null && added.size == items.size) onClose()
                            else message = firstProblem?.let { "Added ${added.size} of ${items.size}. $it" } ?: "Added ${added.size} of ${items.size}."
                        }
                        fun next(index: Int) {
                            if (index >= batch.size) { finish(); return }
                            val item = batch[index]
                            source.download(item.id) { bytes, why ->
                                if (bytes == null) {
                                    firstProblem = firstProblem ?: "${item.name}: ${why ?: "That photo could not be read."}"
                                    next(index + 1)
                                    return@download
                                }
                                val out = link.addPhoto(id, Base64.encode(bytes), mime = photoMime(bytes), caption = "")
                                if (out.record == null) firstProblem = firstProblem ?: "${item.name}: ${out.refused ?: "That photo could not be saved."}"
                                else added += item.id
                                next(index + 1)
                            }
                        }
                        next(0)
                    },
                    Modifier.fillMaxWidth(), accent, enabled = memoryId != null && !busy && room != 0,
                )
            }
            message?.let { Report(model, it, NoticeTone.WARNING) }
            PixelButton("Close", onClose, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        }
    }
}
