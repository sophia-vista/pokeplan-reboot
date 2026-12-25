package app.pokeplan.ui.gear

import app.pokeplan.ui.Sfx
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import app.pokeplan.app.platform.MediaInfo
import app.pokeplan.app.platform.MediaJob
import app.pokeplan.app.platform.MediaResult
import app.pokeplan.app.platform.PickedImage
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelSlider
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val LENGTHS_MS = listOf(0L, 5_000L, 10_000L, 30_000L, 60_000L, 300_000L)

private fun describe(i: MediaInfo): String = buildString {
    append(PictureMath.clock(i.durationMs)).append(" long")
    if (i.hasVideo) append(", ${i.width} x ${i.height}").append(if (i.fps > 0) ", ${i.fps.toInt()} fps" else "")
    append(", ").append(listOfNotNull(i.videoCodec.takeIf { i.hasVideo }, i.audioCodec).joinToString(" and ").ifEmpty { "unknown streams" })
    if (i.bytes > 0) append(", ").append(PictureMath.size(i.bytes))
}

@Composable
internal fun MediaConverterTool(model: AppModel, onUse: () -> Unit) {
    val media = model.services.media
    if (media == null) { ToolBody { Text("This phone has no converter, so this tool is not available here.", style = MaterialTheme.typography.bodyLarge) }; return }
    var ready by remember { mutableStateOf<Boolean?>(null) }
    var encoders by remember { mutableStateOf<Set<String>>(emptySet()) }
    LaunchedEffect(media) {
        withContext(Dispatchers.Default) { ready = media.available; if (ready == true) encoders = media.encoders() }
    }
    if (ready == null) { ToolBody { Text("Getting the converter ready", style = MaterialTheme.typography.bodyLarge) }; return }
    if (ready == false) { ToolBody { Text("The converter does not run on this kind of phone, so this tool is not available here.", style = MaterialTheme.typography.bodyLarge) }; return }

    var picked by remember { mutableStateOf<PickedImage?>(null) }
    var info by remember { mutableStateOf<MediaInfo?>(null) }
    var target by remember { mutableStateOf(MediaTarget.MP4) }
    var copy by remember { mutableStateOf(false) }
    var startMs by remember { mutableStateOf(0f) }
    var lengthMs by remember { mutableStateOf(0L) }
    var height by remember { mutableStateOf(0) }
    var fps by remember { mutableStateOf(0) }
    var quality by remember { mutableStateOf(MediaQuality.MEDIUM) }
    var targetMb by remember { mutableStateOf(0) }
    var mute by remember { mutableStateOf(false) }
    var turn by remember { mutableStateOf(MediaTurn.NONE) }
    var flip by remember { mutableStateOf(MediaFlip.NONE) }
    var speed by remember { mutableStateOf(1.0) }
    var note by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var finished by remember { mutableStateOf<MediaResult?>(null) }
    var saved by remember { mutableStateOf("") }
    var job by remember { mutableStateOf<MediaJob?>(null) }
    val scope = rememberCoroutineScope()

    DisposableEffect(media) { onDispose { job?.cancel(); finished?.outputPath?.let { media.discard(it) } } }
    val handle = picked?.handle
    LaunchedEffect(handle) {
        info = null
        if (handle != null) {
            val read = withContext(Dispatchers.Default) { media.probe(handle) }
            info = read
            if (read == null) note = "Could not read that file. Pick another." else {
                startMs = 0f
                if (!read.hasVideo && target.kind != MediaKind.AUDIO) target = MediaTarget.M4A
            }
        }
    }

    val i = info
    val options = MediaOptions(target, copy && target.kind == MediaKind.VIDEO, startMs.toLong(), lengthMs, height, fps, quality, targetMb, mute, turn, flip, speed)
    val outcome = if (i != null) MediaCommand.build(i, options, encoders) else null
    val kind = target.kind
    fun changed() { finished?.outputPath?.let { media.discard(it) }; finished = null; saved = ""; note = "" }

    ToolBody {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("Everything stays on this phone. The original file is never changed. Keep this screen open while it works.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            PixelButton(if (picked == null) "Choose a video or audio file" else "Choose a different file", {
                if (!busy) media.pick { p, problem -> if (p != null) { changed(); picked = p; onUse() } else if (problem != null) note = problem }
            }, Modifier.fillMaxWidth(), Pixel.Tone, enabled = !busy)
            picked?.let { Text(it.name, style = MaterialTheme.typography.titleSmall, maxLines = 1) }
            if (i != null) Text(describe(i), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
    if (i != null) {
        ToolBody {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                PixelDropdown(MediaTarget.entries.filter { it.kind == MediaKind.AUDIO || i.hasVideo }, target, { it?.label ?: "" }, { t -> if (t != null) { target = t; changed() } }, Modifier.fillMaxWidth(), label = "Make it a")
                Text("MP3, Opus and WebM files can be played and converted from, but this converter cannot make them.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                if (kind == MediaKind.VIDEO) SwitchRow("Copy, do not re-encode (fast, no loss)", copy) { copy = it; changed() }
                Text("Start at ${PictureMath.clock(startMs.toLong())}", style = MaterialTheme.typography.bodyLarge)
                PixelSlider(startMs, { startMs = it; changed() }, Modifier.fillMaxWidth(), valueRange = 0f..(i.durationMs - 1000L).coerceAtLeast(1L).toFloat())
                PixelDropdown(LENGTHS_MS, lengthMs, { if (it == null || it == 0L) "To the end" else "${PictureMath.clock(it)} long" }, { l -> if (l != null) { lengthMs = l; changed() } }, Modifier.fillMaxWidth(), label = "Length")
                if (!options.copy) {
                    if (kind != MediaKind.AUDIO) {
                        PixelDropdown(MediaCommand.HEIGHTS, height, { if (it == null || it == 0) "Keep the size" else "$it px high" }, { h -> if (h != null) { height = h; changed() } }, Modifier.fillMaxWidth(), label = "Picture size")
                        PixelDropdown(MediaCommand.FRAME_RATES, fps, { if (it == null || it == 0) "Keep the rate" else "$it pictures a second" }, { f -> if (f != null) { fps = f; changed() } }, Modifier.fillMaxWidth(), label = "Frame rate")
                        PixelDropdown(MediaTurn.entries, turn, { it?.label ?: "" }, { t -> if (t != null) { turn = t; changed() } }, Modifier.fillMaxWidth(), label = "Turn")
                        PixelDropdown(MediaFlip.entries, flip, { it?.label ?: "" }, { f -> if (f != null) { flip = f; changed() } }, Modifier.fillMaxWidth(), label = "Flip")
                    }
                    if (kind == MediaKind.VIDEO) {
                        PixelDropdown(MediaQuality.entries, quality, { it?.label ?: "" }, { q -> if (q != null) { quality = q; changed() } }, Modifier.fillMaxWidth(), label = "Quality")
                        PixelDropdown(MediaCommand.TARGET_SIZES_MB, targetMb, { if (it == null || it == 0) "Whatever the quality needs" else "About $it MB" }, { m -> if (m != null) { targetMb = m; changed() } }, Modifier.fillMaxWidth(), label = "Make it fit")
                    }
                    if (kind == MediaKind.AUDIO) PixelDropdown(MediaQuality.entries, quality, { it?.label ?: "" }, { q -> if (q != null) { quality = q; changed() } }, Modifier.fillMaxWidth(), label = "Quality")
                    PixelDropdown(MediaCommand.SPEEDS, speed, { "${it ?: 1.0}x speed" }, { s -> if (s != null) { speed = s; changed() } }, Modifier.fillMaxWidth(), label = "Speed")
                }
                if (kind == MediaKind.VIDEO && i.hasAudio) SwitchRow("Remove the sound", mute) { mute = it; changed() }
                when (outcome) {
                    is MediaOutcome.Refused -> Text(outcome.reason, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
                    is MediaOutcome.Ok -> {
                        val p = outcome.plan
                        Text("About ${PictureMath.size(p.estimatedBytes)}, ${PictureMath.clock(p.outDurationMs)} long" + if (p.outWidth > 0) ", ${p.outWidth} x ${p.outHeight}" else "", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        p.notes.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
                    }
                    null -> {}
                }
            }
        }
        ToolBody {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                if (busy) {
                    Text("Converting, ${(progress * 100).toInt()}%", style = MaterialTheme.typography.titleSmall)
                    PixelButton("Stop", { job?.cancel() }, Modifier.fillMaxWidth(), Pixel.InkSoft)
                } else if (outcome is MediaOutcome.Ok) PixelButton("Convert", {
                    changed(); progress = 0f; busy = true; onUse()
                    val plan = outcome.plan; val chosen = picked ?: return@PixelButton
                    job = media.run(chosen.handle, plan.args, target.extension, plan.outDurationMs, { progress = it.toFloat() }) { result ->
                        busy = false
                        if (result.ok) finished = result else if (result.cancelled) note = "Stopped." else note = (result.problem ?: "The conversion did not work.") + (result.detail?.let { " ($it)" } ?: "")
                    }
                }, Modifier.fillMaxWidth(), Pixel.Tone)
                if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodyMedium, color = if (note == "Stopped.") Pixel.InkSoft else Pixel.Danger)
                finished?.let { f ->
                    Text("Done: ${PictureMath.size(f.bytes)}", style = MaterialTheme.typography.titleSmall)
                    PixelButton("Save it", {
                        val path = f.outputPath ?: return@PixelButton
                        val base = (picked?.name ?: "media").substringBeforeLast('.').ifBlank { "media" }.take(60)
                        scope.launch {
                            val place = withContext(Dispatchers.Default) { media.save(path, "$base-converted.${target.extension}", target.mime) }
                            if (place != null) { saved = "Saved in $place."; finished = null; model.confirmFeel(Sfx.SELECT) } else saved = "Could not save it. Needs Android 10 or newer."
                        }
                    }, Modifier.fillMaxWidth(), Pixel.Tone, main = true)
                }
                if (saved.isNotEmpty()) Text(saved, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
