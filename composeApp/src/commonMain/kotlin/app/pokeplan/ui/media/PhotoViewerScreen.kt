package app.pokeplan.ui.media

import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.focusRing
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.contentDescription
import app.pokeplan.app.platform.ImageViewer
import app.pokeplan.ui.rememberCachedImage
import app.pokeplan.ui.theme.PixelTheme
import kotlinx.coroutines.delay
import app.pokeplan.ui.BitmapCache
import app.pokeplan.ui.theme.LoadingState
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val VIEWER_CACHE_BYTES = 64L * 1024 * 1024
private const val ZOOM_STEP = 1.5f
private const val SLIDE_MILLIS = 4_000L
private const val THUMB_EDGE = 192
private const val THUMB_CACHE_BYTES = 8L * 1024 * 1024

@Composable
fun PhotoViewerHost(model: AppModel) {
    val state = model.photoViewer.session ?: return
    val viewer = model.imageViewer
    if (state.config.brightScreen) DisposableEffect(state) {
        viewer?.bright(true)
        onDispose { viewer?.bright(false) }
    }
    if (state.playing) DisposableEffect(state) {
        viewer?.awake(true)
        onDispose { viewer?.awake(false) }
    }
    val close = model.photoViewer::close
    Dialog(close, DialogProperties(usePlatformDefaultWidth = false)) {
        BackHandler(true) { if (!state.backClosesInfo()) close() }
        PhotoViewerScreen(state, close, viewer)
    }
}

@Composable
fun ExternalMediaViewer(item: MediaItem, onClose: () -> Unit, video: @Composable (MediaItem) -> Unit) {
    PixelTheme(dark = Pixel.dark) {
        val state = remember(item) { PhotoViewerState(listOf(item), 0, PhotoViewerConfig(showMetadata = true, allowRotation = item.mimeType?.startsWith("video/") != true, allowZoom = item.mimeType?.startsWith("video/") != true)) }
        BackHandler(state.infoOpen) { state.backClosesInfo() }
        PhotoViewerScreen(state, onClose, null, video)
    }
}

@Composable
fun ExternalVideoFrame(failed: Boolean, player: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (failed) Text(
            "That video can't be played", Modifier.padding(Spacing.L), style = MaterialTheme.typography.bodyLarge, color = Color.White, textAlign = TextAlign.Center,
        ) else player()
    }
}

private sealed interface Load {
    data object Loading : Load
    data object Failed : Load
    class Ready(val bitmap: ImageBitmap) : Load
}

private fun extensionOf(item: MediaItem, bytes: ByteArray): String = when {
    item.fileName?.substringAfterLast('.', "")?.isNotBlank() == true -> item.fileName.substringAfterLast('.').lowercase()
    item.mimeType == "image/jpeg" || (bytes.size > 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) -> "jpg"
    item.mimeType == "image/webp" || (bytes.size > 12 && bytes[0] == 'R'.code.toByte() && bytes[8] == 'W'.code.toByte()) -> "webp"
    else -> "png"
}

private fun fitOf(item: MediaItem, state: PhotoViewerState): ImageFitMode = item.fitMode ?: state.fit

@Composable
internal fun PhotoViewerScreen(
    state: PhotoViewerState, onClose: () -> Unit, viewer: ImageViewer?, video: (@Composable (MediaItem) -> Unit)? = null,
) {
    val config = state.config
    val light = config.backdrop == ViewerBackdrop.LIGHT
    val scope = rememberCoroutineScope()
    val cache = remember(state) { BitmapCache(VIEWER_CACHE_BYTES) }
    val zooms = remember(state) { HashMap<String, ZoomState>() }
    fun zoomOf(item: MediaItem) = zooms.getOrPut(item.id) { ZoomState() }
    val pager = rememberPagerState(state.index) { state.items.size }
    LaunchedEffect(pager, state) {
        snapshotFlow { pager.settledPage }.collect { page ->
            zooms.values.forEach { it.reset() }
            state.show(page)
            cache.keep((page - 1..page + 1).mapNotNull { state.items.getOrNull(it)?.id }.toSet())
        }
    }
    LaunchedEffect(state.playing, state.index) {
        if (!state.playing) return@LaunchedEffect
        delay(SLIDE_MILLIS)
        pager.scrollToPage(state.nextSlide)
    }
    val thumbs = remember(state) { BitmapCache(THUMB_CACHE_BYTES) }
    val viewport = remember { mutableStateOf(Offset.Zero) }
    val item = state.current
    fun stepZoom(it: MediaItem, factor: Float) {
        val bitmap = cache[it.id] ?: return
        val (vw, vh) = viewport.value.let { v -> v.x to v.y }
        val (cw, ch) = ViewerMath.drawnSize(vw, vh, bitmap.width.toFloat(), bitmap.height.toFloat(), fitOf(it, state), state.rotationOf(it))
        zoomOf(it).transform(0f, 0f, factor, 0f, 0f, cw, ch, vw, vh)
        state.markZoomed(zoomOf(it).zoomed)
    }
    val takeOut = viewer?.takeIf { config.allowShare }
    val hasMenu = config.showMetadata || config.allowFitToggle || config.allowZoom || takeOut != null || (item != null && state.items.size > 1)
    fun withBytes(it: MediaItem, failed: String, use: (ByteArray, String) -> Unit) {
        scope.launch {
            val bytes = withContext(Dispatchers.Default) { runCatching { it.source.read() }.getOrNull() }
            if (bytes == null) state.notice = failed
            else use(bytes, it.fileName ?: "${config.shareLabel.replace(' ', '-')}.${extensionOf(it, bytes)}")
        }
    }
    val empty = state.items.isEmpty()
    val ink = if (light) Color.Black else Color.White
    Column(Modifier.fillMaxSize().background(if (light) Color.White else Color.Black).safeDrawingPadding()) {
        if (state.controlsVisible || empty) Row(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.M),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ViewerWord("Back", ink, onClick = onClose)
            val counter = if (config.showImageCounter && state.items.size > 1) "${state.index + 1} of ${state.items.size}" else ""
            Text(
                counter, if (counter.isEmpty()) Modifier.weight(1f) else Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.bodyLarge, color = ink, textAlign = TextAlign.Center,
            )
            if (hasMenu) ViewerWord(if (state.infoOpen) "Less" else "More", ink) { state.toggleInfo() }
            else Spacer(Modifier.width(Spacing.Target))
        }
        if (state.infoOpen && item != null && hasMenu) Column(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.XS),
        ) {
            if (config.showMetadata) InfoRows(item, cache[item.id], ink)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.L)) {
                if (state.items.size > 1) {
                    ViewerWord("Previous", ink, enabled = state.hasPrevious) { scope.launch { pager.scrollToPage(state.index - 1) } }
                    ViewerWord("Next", ink, enabled = state.hasNext) { scope.launch { pager.scrollToPage(state.index + 1) } }
                }
                if (config.allowZoom) {
                    ViewerWord("Zoom in", ink, enabled = zoomOf(item).scale < ViewerMath.MAX_SCALE) { stepZoom(item, ZOOM_STEP) }
                    ViewerWord("Zoom out", ink, enabled = zoomOf(item).zoomed) { stepZoom(item, 1f / ZOOM_STEP) }
                }
                if (config.allowFitToggle) ViewerWord(if (state.fit == ImageFitMode.FIT_CENTER) "Fill the screen" else "Fit the screen", ink) { state.toggleFit() }
                if (state.items.size > 1) ViewerWord("Slideshow", ink) { state.startSlideshow() }
                if (takeOut != null) {
                    ViewerWord("Save a copy", ink) {
                        withBytes(item, "That ${config.shareLabel} could not be saved.") { bytes, name -> takeOut.save(bytes, name) { state.notice = it.ifBlank { null } } }
                    }
                    ViewerWord("Open in another app", ink) {
                        withBytes(item, "That ${config.shareLabel} could not be opened.") { bytes, name -> state.notice = takeOut.open(bytes, name).ifBlank { null } }
                    }
                }
            }
            if (state.items.size > 1) Thumbnails(state, thumbs, ink) { scope.launch { pager.scrollToPage(it) } }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (empty) Text(
                "Nothing to show", Modifier.align(Alignment.Center).padding(Spacing.L), style = MaterialTheme.typography.bodyLarge,
                color = ink, textAlign = TextAlign.Center,
            ) else HorizontalPager(
                pager, Modifier.fillMaxSize(), beyondViewportPageCount = 1, userScrollEnabled = !state.zoomed, key = { state.items[it].id },
            ) { page ->
                val it = state.items[page]
                if (video != null && it.mimeType?.startsWith("video/") == true) video(it)
                else ViewerPage(it, state, zoomOf(it), cache, light, active = page == pager.currentPage) { v -> viewport.value = v }
            }
        }
        if (state.controlsVisible && item != null) Column(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.L, vertical = Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.XS),
        ) {
            item.title?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.titleLarge, color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis) }
            item.description?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis) }
            item.dateLabel?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = ink) }
            state.notice?.let { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyMedium, color = ink) }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                config.actions.forEach { a -> ViewerWord(a.label, ink) { if (a.closesViewer) onClose(); a.onClick(item) } }
                if (config.allowRotation) ViewerWord("Turn", ink) {
                    val turns = state.rotate(item)
                    config.onRotate?.invoke(item, turns)
                    zoomOf(item).reset()
                    state.markZoomed(false)
                }
                if (takeOut != null) ViewerWord("Share", ink) {
                    withBytes(item, "That ${config.shareLabel} could not be shared.") { bytes, name -> state.notice = takeOut.share(bytes, name) }
                }
            }
        }
    }
}

@Composable
private fun ViewerWord(label: String, ink: Color, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.focusRing(PixelShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick).defaultMinSize(Spacing.Target, Spacing.Target),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, Modifier.alpha(if (enabled) 1f else 0.4f), style = MaterialTheme.typography.bodyLarge, color = ink)
    }
}

@Composable
private fun Thumbnails(state: PhotoViewerState, cache: BitmapCache, ink: Color, onPick: (Int) -> Unit) {
    val list = rememberLazyListState(state.index)
    LaunchedEffect(state.index) {
        val shown = list.layoutInfo.visibleItemsInfo
        if (shown.isNotEmpty() && (state.index <= shown.first().index || state.index >= shown.last().index)) list.scrollToItem(maxOf(0, state.index - 2))
    }
    LazyRow(Modifier.fillMaxWidth(), list, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        items(state.items.size, key = { state.items[it].id }) { n ->
            val item = state.items[n]
            val bitmap = rememberCachedImage(cache, item.id) { withContext(Dispatchers.Default) { item.source.decode(THUMB_EDGE) } }
            Box(
                Modifier.size(Spacing.Target).focusRing(PixelShape)
                    .border(2.dp, if (n == state.index) ink else Color.Transparent)
                    .selectable(n == state.index, role = Role.Button) { onPick(n) }
                    .semantics { contentDescription = "Picture ${n + 1} of ${state.items.size}" },
                contentAlignment = Alignment.Center,
            ) {
                if (bitmap != null) Image(bitmap, null, Modifier.fillMaxSize().padding(Spacing.XS), contentScale = ContentScale.Crop)
            }
        }
    }
}

@Composable
private fun InfoRows(item: MediaItem, bitmap: ImageBitmap?, ink: Color) {
    val rows = buildList {
        item.fileName?.let { add("File" to it) }
        if (bitmap != null && "Size" !in item.metadata) add("Size" to "${bitmap.width} x ${bitmap.height}")
        item.mimeType?.let { add("Type" to it) }
        item.metadata.forEach { (k, v) -> add(k to v) }
    }
    if (rows.isEmpty()) Text("No details", style = MaterialTheme.typography.bodyMedium, color = ink)
    else Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        rows.forEach { (k, v) -> Text("$k: $v", style = MaterialTheme.typography.bodyMedium, color = ink) }
    }
}

@Composable
private fun ViewerPage(
    item: MediaItem, state: PhotoViewerState, zoom: ZoomState, cache: BitmapCache, light: Boolean, active: Boolean, onViewport: (Offset) -> Unit,
) {
    val load by produceState<Load>(cache[item.id]?.let { Load.Ready(it) } ?: Load.Loading, item.id) {
        if (value is Load.Ready) return@produceState
        val bitmap = withContext(Dispatchers.Default) { runCatching { item.source.decode(0) }.getOrNull() }
        value = if (bitmap == null) Load.Failed else { cache[item.id] = bitmap; Load.Ready(bitmap) }
    }
    val ink = if (light) Color.Black else Color.White
    LaunchedEffect(active, zoom.zoomed) { if (active) state.markZoomed(zoom.zoomed) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (val l = load) {
            Load.Loading -> LoadingState("Opening the picture", Modifier.padding(Spacing.L), color = ink)
            Load.Failed -> Text("That picture is not available", Modifier.padding(Spacing.L), style = MaterialTheme.typography.bodyLarge, color = ink, textAlign = TextAlign.Center)
            is Load.Ready -> ZoomableImage(l.bitmap, item, state, zoom, state.rotationOf(item), onViewport)
        }
    }
}

@Composable
private fun ZoomableImage(bitmap: ImageBitmap, item: MediaItem, state: PhotoViewerState, zoom: ZoomState, turns: Int, onViewport: (Offset) -> Unit) {
    val config = state.config
    val fit = fitOf(item, state)
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val vw = constraints.maxWidth.toFloat()
        val vh = constraints.maxHeight.toFloat()
        val (cw, ch) = ViewerMath.drawnSize(vw, vh, bitmap.width.toFloat(), bitmap.height.toFloat(), fit, turns)
        val centre = Offset(vw / 2f, vh / 2f)
        SideEffect { onViewport(Offset(vw, vh)) }
        val odd = turns % 2 != 0
        val boxW = if (odd) maxHeight else maxWidth
        val boxH = if (odd) maxWidth else maxHeight
        val description = listOfNotNull(item.title, item.description).joinToString(". ").ifBlank { "Picture ${state.items.indexOf(item) + 1} of ${state.items.size}" }
        Box(
            Modifier.fillMaxSize()
                .pointerInput(item.id, fit, turns, vw, vh, config.allowZoom) {
                    if (!config.allowZoom) return@pointerInput
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        do {
                            val event = awaitPointerEvent()
                            val fingers = event.changes.count { it.pressed }
                            if (fingers > 1 || zoom.zoomed) {
                                val c = event.calculateCentroid(useCurrent = false)
                                if (c.isSpecified) {
                                    val pan = event.calculatePan()
                                    zoom.transform(c.x - centre.x, c.y - centre.y, event.calculateZoom(), pan.x, pan.y, cw, ch, vw, vh)
                                    state.markZoomed(zoom.zoomed)
                                }
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
                .pointerInput(item.id, fit, turns, vw, vh, config.allowZoom) {
                    detectTapGestures(
                        onTap = { state.toggleControls() },
                        onDoubleTap = { p -> if (config.allowZoom) { zoom.toggle(p.x - centre.x, p.y - centre.y, cw, ch, vw, vh); state.markZoomed(zoom.zoomed) } },
                    )
                }
                .graphicsLayer { scaleX = zoom.scale; scaleY = zoom.scale; translationX = zoom.tx; translationY = zoom.ty },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap, description,
                Modifier.requiredSize(boxW, boxH).graphicsLayer { rotationZ = turns * 90f },
                contentScale = if (fit == ImageFitMode.FIT_CENTER) ContentScale.Fit else ContentScale.Crop,
                filterQuality = if (config.crisp) FilterQuality.None else FilterQuality.Medium,
            )
        }
    }
}
