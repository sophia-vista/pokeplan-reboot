package app.pokeplan.ui.gear

import app.pokeplan.ui.Sfx
import app.pokeplan.ui.screens.stillMotion
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import app.pokeplan.app.platform.ImageFormat
import app.pokeplan.app.platform.ImageWorkshop
import app.pokeplan.app.platform.Picture
import app.pokeplan.app.platform.PickedImage
import app.pokeplan.app.platform.VideoInfo
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.PixelSlider
import app.pokeplan.ui.theme.PixelToggle
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToInt

private const val WHITE = 0xFFFFFF
private const val KEEP_SIDE_CAP = 4096

private const val NO_PICKER = "This phone has no picture picker, so this tool is not available here."

private fun baseName(name: String): String = name.substringBeforeLast('.').ifBlank { "picture" }.take(60)

/** A row that switches something on or off: the whole row is the target. */
@Composable
internal fun SwitchRow(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Switch, onClickLabel = label) { onChange(!on) },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        PixelToggle(on)
    }
}

/** A picture shown from PNG bytes; nothing if they cannot be read. */
@Composable
private fun PngView(png: ByteArray, description: String, modifier: Modifier = Modifier) {
    val bitmap = remember(png) { runCatching { png.decodeToImageBitmap() }.getOrNull() }
    if (bitmap != null) Image(bitmap, description, modifier, contentScale = ContentScale.Fit)
}

@Composable
internal fun ImageConverterTool(model: AppModel, onUse: () -> Unit) {
    val images = model.services.images
    if (images == null) { ToolBody { Text(NO_PICKER, style = MaterialTheme.typography.bodyLarge) }; return }
    val picked = remember { mutableStateListOf<PickedImage>() }
    val lines = remember { mutableStateListOf<String>() }
    var format by remember { mutableStateOf(ImageFormat.JPEG) }
    var quality by remember { mutableStateOf(85f) }
    var edge by remember { mutableStateOf(2048) }
    var note by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var stop by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    ToolBody {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("Pictures stay on this phone. Nothing is uploaded, and the originals are never changed.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            PixelButton(if (picked.isEmpty()) "Choose pictures" else "Choose different pictures", {
                if (!busy) images.pick(PictureMath.CONVERT_MAX_PICTURES) { list, problem ->
                    if (list != null) { picked.clear(); picked.addAll(list); lines.clear(); note = ""; onUse() } else if (problem != null) note = problem
                }
            }, Modifier.fillMaxWidth(), Pixel.Tone, enabled = !busy)
            if (picked.isNotEmpty()) {
                Text("${picked.size} chosen (up to ${PictureMath.CONVERT_MAX_PICTURES} at a time)", style = MaterialTheme.typography.titleSmall)
                picked.take(5).forEach { Text("${it.name}${if (it.bytes > 0) ", " + PictureMath.size(it.bytes) else ""}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 1) }
                if (picked.size > 5) Text("and ${picked.size - 5} more", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
    }
    ToolBody {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelDropdown(ImageFormat.entries, format, { it?.label ?: "" }, { f -> if (f != null) format = f }, Modifier.fillMaxWidth(), label = "Save as")
            if (format.lossy) {
                Text("Quality ${quality.roundToInt()}", style = MaterialTheme.typography.bodyLarge)
                PixelSlider(quality, { quality = it }, Modifier.fillMaxWidth(), valueRange = 30f..100f)
            } else Text("PNG keeps every pixel exactly, so the file can be large.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            if (format == ImageFormat.JPEG) Text("JPEG has no see-through parts: they are filled with white.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            PixelDropdown(
                PictureMath.EDGES, edge, { if (it == null || it == 0) "Keep the size (up to $KEEP_SIDE_CAP px)" else "Longest side $it px" }, { e -> if (e != null) edge = e },
                Modifier.fillMaxWidth(), label = "Size",
            )
            Text("Pictures are only ever made smaller, never enlarged. Location and camera details are left out of the new file.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
    ToolBody {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (busy) {
                Text("Converting $done of ${picked.size}", style = MaterialTheme.typography.titleSmall)
                PixelButton("Stop", { stop = true }, Modifier.fillMaxWidth(), Pixel.InkSoft)
            } else PixelButton("Convert and save", {
                if (picked.isEmpty()) { note = "Choose some pictures first."; return@PixelButton }
                lines.clear(); note = ""; stop = false; done = 0; busy = true; onUse()
                val jobs = picked.toList(); val fmt = format; val q = quality.roundToInt(); val side = if (edge == 0) KEEP_SIDE_CAP else edge
                scope.launch {
                    try {
                        withContext(Dispatchers.Default) {
                            for (item in jobs) {
                                ensureActive()
                                if (stop) { lines += "Stopped."; break }
                                lines += convertOne(images, item, fmt, q, side)
                                done++
                            }
                        }
                        if (lines.any { it != "Stopped." && "could not" !in it }) model.confirmFeel(Sfx.SELECT)
                    } finally { busy = false }
                }
            }, Modifier.fillMaxWidth(), Pixel.Tone, enabled = picked.isNotEmpty())
            if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
            lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

/** Reads, resizes, encodes and saves one picture; returns the line to show for it. Runs off the main thread. */
private fun convertOne(images: ImageWorkshop, item: PickedImage, format: ImageFormat, quality: Int, side: Int): String {
    val picture = images.decode(item.handle, side) ?: return "${item.name}: could not be read. Pick another."
    val ready = if (format == ImageFormat.JPEG) PictureMath.flatten(picture, WHITE) else picture
    val bytes = images.encode(ready, format, quality) ?: return "${item.name}: could not be converted."
    val place = images.save(bytes, "${baseName(item.name)}-converted.${format.extension}", format.mime) ?: return "${item.name}: could not be saved. Needs Android 10 or newer."
    val before = if (item.bytes > 0) PictureMath.size(item.bytes) else "?"
    return "${item.name}: $before to ${PictureMath.size(bytes.size.toLong())} (${picture.width} x ${picture.height}), saved in $place."
}

/** A finished GIF waiting to be saved. */
private class GifResult(val bytes: ByteArray, val previews: List<ByteArray>, val delayMs: Int, val width: Int, val height: Int, val note: String)

@Composable
internal fun GifMakerTool(model: AppModel, onUse: () -> Unit) {
    val images = model.services.images
    if (images == null) { ToolBody { Text(NO_PICKER, style = MaterialTheme.typography.bodyLarge) }; return }
    val picked = remember { mutableStateListOf<PickedImage>() }
    var fromVideo by remember { mutableStateOf(false) }
    var video by remember { mutableStateOf<PickedImage?>(null) }
    var videoInfo by remember { mutableStateOf<VideoInfo?>(null) }
    var startMs by remember { mutableStateOf(0f) }
    var clipMs by remember { mutableStateOf(3000L) }
    var fps by remember { mutableStateOf(10) }
    var delayMs by remember { mutableStateOf(300) }
    var plays by remember { mutableStateOf(0) }
    var wanted by remember { mutableStateOf(360) }
    var cover by remember { mutableStateOf(true) }
    var pingPong by remember { mutableStateOf(false) }
    var dither by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var stop by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(0) }
    var aspect by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var result by remember { mutableStateOf<GifResult?>(null) }
    var saved by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val firstHandle = picked.firstOrNull()?.handle
    LaunchedEffect(firstHandle) {
        if (!fromVideo) {
            aspect = null
            if (firstHandle != null) aspect = withContext(Dispatchers.Default) { images.decode(firstHandle, 64)?.let { it.width to it.height } }
        }
    }
    val videoHandle = video?.handle
    LaunchedEffect(videoHandle) {
        videoInfo = null
        if (videoHandle != null) {
            val info = withContext(Dispatchers.Default) { images.videoInfo(videoHandle) }
            videoInfo = info
            if (info == null) note = "Could not read that video. Pick another." else { aspect = info.width to info.height; startMs = 0f }
        }
    }
    val info = videoInfo
    val times = if (fromVideo && info != null) PictureMath.videoFrameTimes(startMs.toLong(), clipMs, info.durationMs, fps) else emptyList()
    val frames = if (fromVideo) times.size else picked.size
    val minFrames = PictureMath.GIF_MIN_FRAMES
    val ready = if (fromVideo) info != null else picked.isNotEmpty()
    val size = aspect?.takeIf { ready }?.let { (w, h) -> PictureMath.gifWidthFor(wanted, w, h, frames.coerceAtLeast(1))?.let { it to PictureMath.gifHeight(it, w, h) } }
    val frameDelay = if (fromVideo) PictureMath.videoDelayMs(fps) else delayMs

    ToolBody {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                PixelButton("Pictures", { if (!busy) { fromVideo = false; result = null; note = ""; aspect = null; firstHandle?.let { h -> scope.launch { aspect = withContext(Dispatchers.Default) { images.decode(h, 64)?.let { it.width to it.height } } } } } }, Modifier.weight(1f), if (!fromVideo) Pixel.Tone else Pixel.InkSoft)
                PixelButton("A video", { if (!busy) { fromVideo = true; result = null; note = ""; aspect = info?.let { it.width to it.height } } }, Modifier.weight(1f), if (fromVideo) Pixel.Tone else Pixel.InkSoft)
            }
            Text("Everything stays on this phone. GIFs are limited to 256 colours, so photos and video look a little rougher than they do in the gallery.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            if (!fromVideo) {
                PixelButton(if (picked.isEmpty()) "Choose pictures" else "Choose different pictures", {
                    if (!busy) images.pick(PictureMath.GIF_MAX_FRAMES) { list, problem ->
                        if (list != null) { picked.clear(); picked.addAll(list); result = null; saved = ""; note = ""; onUse() } else if (problem != null) note = problem
                    }
                }, Modifier.fillMaxWidth(), Pixel.Tone, enabled = !busy)
                if (picked.isNotEmpty()) {
                    Text("$frames frames, in this order (up to ${PictureMath.GIF_MAX_FRAMES})", style = MaterialTheme.typography.titleSmall)
                    picked.forEachIndexed { i, p ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                            Text("${i + 1}. ${p.name}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                            PixelIconButton("arrow-up", "Move picture ${i + 1} earlier", { picked.add(i - 1, picked.removeAt(i)); result = null }, Pixel.InkSoft, enabled = i > 0 && !busy)
                            PixelIconButton("arrow-down", "Move picture ${i + 1} later", { picked.add(i + 1, picked.removeAt(i)); result = null }, Pixel.InkSoft, enabled = i < picked.lastIndex && !busy)
                            PixelIconButton("trash", "Remove picture ${i + 1}", { picked.removeAt(i); result = null }, Pixel.InkSoft, enabled = !busy)
                        }
                    }
                    if (frames < minFrames) Text("Choose at least $minFrames pictures.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
                }
            } else {
                PixelButton(if (video == null) "Choose a video" else "Choose a different video", {
                    if (!busy) images.pickVideo { v, problem ->
                        if (v != null) { video = v; result = null; saved = ""; note = ""; onUse() } else if (problem != null) note = problem
                    }
                }, Modifier.fillMaxWidth(), Pixel.Tone, enabled = !busy)
                video?.let { v ->
                    Text(v.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    if (info != null) {
                        Text("${PictureMath.clock(info.durationMs)} long, ${info.width} x ${info.height}${if (v.bytes > 0) ", " + PictureMath.size(v.bytes) else ""}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        Text("Start at ${PictureMath.clock(startMs.toLong())}", style = MaterialTheme.typography.bodyLarge)
                        PixelSlider(startMs, { startMs = it; result = null }, Modifier.fillMaxWidth(), valueRange = 0f..(info.durationMs - 1000L).coerceAtLeast(1L).toFloat())
                        PixelDropdown(PictureMath.VIDEO_LENGTHS_MS, clipMs, { "${(it ?: 0L) / 1000} seconds long" }, { l -> if (l != null) { clipMs = l; result = null } }, Modifier.fillMaxWidth(), label = "Length of the clip")
                        PixelDropdown(PictureMath.VIDEO_FPS, fps, { "${it ?: 0} pictures a second" }, { f -> if (f != null) { fps = f; result = null } }, Modifier.fillMaxWidth(), label = "Smoothness")
                        if (frames < minFrames) Text("That clip is too short to make a GIF. Move the start earlier or make it longer.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
                        else Text("$frames pictures from ${PictureMath.clock(startMs.toLong())}; long, smooth clips make big files.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    }
                }
            }
        }
    }
    ToolBody {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (!fromVideo) PixelDropdown(listOf(100, 200, 300, 500, 1000, 2000), delayMs, { "${(it ?: 0) / 1000.0} seconds per picture" }, { d -> if (d != null) { delayMs = d; result = null } }, Modifier.fillMaxWidth(), label = "Speed")
            PixelDropdown(listOf(0, 1, 2, 3, 5), plays, { p -> if (p == null || p == 0) "Loop forever" else if (p == 1) "Play once" else "Play $p times" }, { p -> if (p != null) { plays = p; result = null } }, Modifier.fillMaxWidth(), label = "Looping")
            PixelDropdown(PictureMath.GIF_WIDTHS, wanted, { "${it ?: 0} px wide" }, { w -> if (w != null) { wanted = w; result = null } }, Modifier.fillMaxWidth(), label = "Size")
            if (!fromVideo) PixelDropdown(listOf(true, false), cover, { if (it == true) "Fill the frame (crop the edges)" else "Fit the whole picture (add bars)" }, { c -> if (c != null) { cover = c; result = null } }, Modifier.fillMaxWidth(), label = "Shape")
            SwitchRow("Play forward, then back", pingPong) { pingPong = it; result = null }
            SwitchRow("Smoother colours (dithering)", dither) { dither = it; result = null }
            if (size != null && frames >= minFrames) {
                val (w, h) = size
                Text(
                    "${w} x $h px" + (if (w != wanted) ", narrower than you asked so it stays within the size limit" else "") + ". Roughly ${PictureMath.size(PictureMath.gifEstimate(w, h, frames))}, but it can be quite different.",
                    style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                )
            } else if (aspect != null && ready && frames >= minFrames) Text("That is too many pixels even at the smallest size. Use fewer pictures or a shorter clip.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
        }
    }
    ToolBody {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (busy) {
                Text("Making the GIF: picture $done of $frames", style = MaterialTheme.typography.titleSmall)
                PixelButton("Stop", { stop = true }, Modifier.fillMaxWidth(), Pixel.InkSoft)
            } else PixelButton("Make the GIF", {
                val target = size ?: return@PixelButton
                note = ""; saved = ""; result = null; stop = false; done = 0; busy = true; onUse()
                val jobs = picked.toList(); val loops = plays; val wantPing = pingPong; val smooth = dither; val crop = cover; val count = frames
                val clip = video; val moments = times; val delay = frameDelay; val edge = maxOf(target.first, target.second)
                scope.launch {
                    try {
                        val made = withContext(Dispatchers.Default) {
                            if (fromVideo && clip != null) buildGif(
                                images, count, target.first, target.second, false, smooth, wantPing, delay, loops,
                                { consume -> images.videoFrames(clip.handle, moments, edge, consume) }, { i -> "frame ${i + 1}" }, { done = it }, { stop },
                            ) else buildGif(
                                images, count, target.first, target.second, crop, smooth, wantPing, delay, loops,
                                { consume -> for ((n, job) in jobs.withIndex()) { if (!consume(n, images.decode(job.handle, edge * 2))) break } }, { i -> jobs[i].name }, { done = it }, { stop },
                            )
                        }
                        if (made.second != null) note = made.second!! else result = made.first
                    } finally { busy = false }
                }
            }, Modifier.fillMaxWidth(), Pixel.Tone, enabled = size != null && frames >= minFrames)
            if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
        }
    }
    result?.let { r ->
        ToolBody {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                var shown by remember(r) { mutableStateOf(0) }
                val calm = model.stillMotion()
                LaunchedEffect(r, calm) { if (!calm) while (true) { delay(r.delayMs.toLong().coerceAtLeast(60)); shown = (shown + 1) % r.previews.size } }
                PngView(r.previews[shown.coerceIn(0, r.previews.lastIndex)], "Preview of the GIF, frame ${shown + 1}", Modifier.fillMaxWidth())
                if (calm) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    PixelIconButton("arrow-up", "Previous frame", { shown = (shown - 1 + r.previews.size) % r.previews.size }, Pixel.InkSoft)
                    Text("Frame ${shown + 1} of ${r.previews.size}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    PixelIconButton("arrow-down", "Next frame", { shown = (shown + 1) % r.previews.size }, Pixel.InkSoft)
                }
                Text("${r.width} x ${r.height} px, ${PictureMath.size(r.bytes.size.toLong())}", style = MaterialTheme.typography.titleSmall)
                if (r.note.isNotEmpty()) Text(r.note, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                PixelButton("Save to Pictures", {
                    scope.launch {
                        val place = withContext(Dispatchers.Default) { images.save(r.bytes, "PokeLife-animation.gif", "image/gif") }
                        saved = if (place != null) "Saved in $place." else "Could not save it. Needs Android 10 or newer."
                        if (place != null) model.confirmFeel(Sfx.SELECT)
                    }
                }, Modifier.fillMaxWidth(), Pixel.Tone, main = true)
                if (saved.isNotEmpty()) Text(saved, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/**
 * Builds the GIF one picture at a time so only the finished, compressed frames are kept. [source] hands it the pictures (decoded
 * pictures or video frames) through a callback that returns false to stop; [label] names picture number i for a "could not be read" note.
 * Returns the result, or null and the reason a person should read. Runs off the main thread; [progress] reports how many are done.
 */
private suspend fun buildGif(
    images: ImageWorkshop, count: Int, width: Int, height: Int, cover: Boolean, dither: Boolean, pingPong: Boolean, delayMs: Int, plays: Int,
    source: ((Int, Picture?) -> Boolean) -> Unit, label: (Int) -> String, progress: (Int) -> Unit, stopped: () -> Boolean,
): Pair<GifResult?, String?> {
    val context = coroutineContext
    val frames = ArrayList<GifEncoder.Frame>(count)
    val previews = ArrayList<ByteArray>(count)
    val unreadable = ArrayList<String>()
    var stoppedByPerson = false
    source(fun(index: Int, picture: Picture?): Boolean {
        context.ensureActive()
        if (stopped()) { stoppedByPerson = true; return false }
        if (picture == null) { unreadable += label(index); progress(index + 1); return true }
        val canvas = PictureMath.compose(picture, width, height, cover, WHITE)
        frames += GifEncoder.frame(canvas, width, height, dither)
        images.encode(Picture(width, height, canvas), ImageFormat.PNG, 100)?.let { previews += it }
        progress(index + 1)
        return true
    })
    if (stoppedByPerson) return null to "Stopped."
    if (frames.size < PictureMath.GIF_MIN_FRAMES || previews.size != frames.size) return null to "Fewer than ${PictureMath.GIF_MIN_FRAMES} of those pictures could be read."
    val order = if (pingPong) PictureMath.pingPong(frames.size) else frames.indices.toList()
    val bytes = GifEncoder.assemble(width, height, frames, order, order.map { delayMs }, plays)
    val note = if (unreadable.isEmpty()) "" else "Left out because they could not be read: ${unreadable.joinToString(", ")}."
    return GifResult(bytes, if (pingPong) order.map { previews[it] } else previews, delayMs, width, height, note) to null
}
