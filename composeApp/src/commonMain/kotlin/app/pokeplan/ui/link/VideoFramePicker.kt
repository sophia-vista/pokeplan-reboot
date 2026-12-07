package app.pokeplan.ui.link

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.pokeplan.app.link.fitFrame
import app.pokeplan.app.platform.ImageFormat
import app.pokeplan.app.platform.ImageWorkshop
import app.pokeplan.app.platform.PickedImage
import app.pokeplan.app.platform.VideoInfo
import app.pokeplan.link.LinkRules
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.theme.Notice
import app.pokeplan.ui.theme.LoadingDots
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelSlider
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap

private const val PREVIEW_EDGE = 720
private const val FRAME_START_EDGE = 1600
private const val SCRUB_DEBOUNCE_MS = 150L

private fun clock(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

/**
 * Add a photo from a video: pick a video, scrub to a moment, keep that one frame as a JPEG. Only the frame is handed on
 * through [onFrame]; the video is never stored or remembered. Backing out of any step calls [onClose] with nothing staged.
 */
@Composable
internal fun VideoFramePicker(model: AppModel, images: ImageWorkshop, onFrame: (ByteArray) -> Unit, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var video by remember { mutableStateOf<PickedImage?>(null) }
    var info by remember { mutableStateOf<VideoInfo?>(null) }
    var at by remember { mutableStateOf(0f) }
    var preview by remember { mutableStateOf<ImageBitmap?>(null) }
    var working by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        images.pickVideo { picked, why ->
            if (picked == null) { if (why != null) problem = why else onClose(); return@pickVideo }
            scope.launch {
                val read = withContext(Dispatchers.Default) { images.videoInfo(picked.handle) }
                if (read == null || read.durationMs <= 0) { problem = "That video would not open. Try another."; return@launch }
                info = read; video = picked
            }
        }
    }

    // The frame at the slider position, a moment after the slider stops; a newer position replaces an older request.
    LaunchedEffect(video, at) {
        val v = video ?: return@LaunchedEffect
        delay(SCRUB_DEBOUNCE_MS)
        working = true
        try {
            val bitmap = withContext(Dispatchers.Default) {
                var frame: ImageBitmap? = null
                images.videoFrames(v.handle, listOf(at.toLong()), PREVIEW_EDGE) { _, picture ->
                    frame = picture?.let { images.encode(it, ImageFormat.JPEG, 80) }?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() }
                    false
                }
                frame
            }
            if (bitmap != null) { preview = bitmap; problem = null } else problem = "That moment would not load. Try a nearby one."
        } finally { working = false }
    }

    fun useFrame() {
        val v = video ?: return
        saving = true
        scope.launch {
            val bytes = withContext(Dispatchers.Default) {
                var picture: app.pokeplan.app.platform.Picture? = null
                images.videoFrames(v.handle, listOf(at.toLong()), FRAME_START_EDGE) { _, p -> picture = p; false }
                val first = picture ?: return@withContext null
                val longest = maxOf(first.width, first.height)
                fitFrame({ edge, quality ->
                    if (edge >= longest) images.encode(first, ImageFormat.JPEG, quality)
                    else {
                        var smaller: app.pokeplan.app.platform.Picture? = null
                        images.videoFrames(v.handle, listOf(at.toLong()), edge) { _, p -> smaller = p; false }
                        smaller?.let { images.encode(it, ImageFormat.JPEG, quality) }
                    }
                }, LinkRules.PHOTO_MAX_CHARS)
            }
            saving = false
            if (bytes == null) problem = "That frame was not saved. Try another moment." else onFrame(bytes)
        }
    }

    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().padding(Spacing.L), contentAlignment = Alignment.Center) {
            TextBox {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    val read = info
                    if (read == null) {
                        Text("Choose a video on your phone.", style = MaterialTheme.typography.bodyLarge)
                    } else {
                        Text("Move to the moment you want to keep.", style = MaterialTheme.typography.bodyLarge)
                        Box(Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 320.dp), contentAlignment = Alignment.Center) {
                            preview?.let { Image(it, "Frame from the video at ${clock(at.toLong())}", Modifier.fillMaxWidth().heightIn(max = 320.dp), contentScale = ContentScale.Fit) }
                            if (working || saving) LoadingDots()
                        }
                        PixelSlider(at, { at = it }, Modifier.fillMaxWidth(), valueRange = 0f..read.durationMs.toFloat())
                        Text("${clock(at.toLong())} of ${clock(read.durationMs)}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        if (read != null) PixelButton("Use this frame", { useFrame() }, Modifier.weight(1f), Pixel.Tone, compact = true, enabled = !saving && preview != null)
                        PixelButton("Cancel", onClose, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    }
                    problem?.let { Notice(it, tone = NoticeTone.WARNING) }
                }
            }
        }
    }
}
