package app.pokeplan

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.viewinterop.AndroidView
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import app.pokeplan.ui.media.ExternalMediaViewer
import app.pokeplan.ui.media.ExternalVideoFrame
import app.pokeplan.ui.media.MediaItem
import app.pokeplan.ui.media.MediaSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withContext

private const val MAX_EDGE = 4096
private const val MAX_PIXELS = 12_000_000L
private const val MAX_NAME = 120
private const val EXTERNAL_ID = "external"

class ViewMediaActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        val uri = viewable(intent, packageName)
        val declared = intent?.type
        setContent {
            val item by produceState(waitingItem(declared)) {
                value = withContext(Dispatchers.IO) { externalItem(applicationContext, uri, declared) }
            }
            ExternalMediaViewer(item, ::finish) { Video(uri, lifecycle) }
        }
    }
}

private fun waitingItem(type: String?) = MediaItem("waiting", MediaSource { awaitCancellation() }, type?.takeIf { it.startsWith("image/") })

internal fun viewable(intent: Intent?, ownPackage: String): Uri? {
    val uri = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.data ?: return null
    if (uri.scheme != ContentResolver.SCHEME_CONTENT) return null
    val authority = uri.authority?.substringAfterLast('@') ?: return null
    return uri.takeUnless { authority.isBlank() || authority.startsWith(ownPackage) }
}

internal fun externalItem(context: Context, uri: Uri?, declared: String?): MediaItem {
    val type = uri?.let { declared?.takeUnless { t -> t.endsWith("/*") } ?: runCatching { context.contentResolver.getType(it) }.getOrNull() ?: declared }
    val name = uri?.let { nameOf(context, it) }
    val video = type?.startsWith("video/") == true
    val size = if (uri == null || video) null else boundsOf(context, uri)?.let { (w, h) -> "$w x $h" }
    return MediaItem(
        EXTERNAL_ID, ExternalPicture(context, uri), type?.take(MAX_NAME), title = name, fileName = name,
        metadata = if (size == null) emptyMap() else mapOf("Size" to size),
    )
}

private fun nameOf(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0)?.take(MAX_NAME) else null
    }
}.getOrNull()

private fun boundsOf(context: Context, uri: Uri): Pair<Int, Int>? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    (bounds.outWidth to bounds.outHeight).takeIf { it.first > 0 && it.second > 0 }
}.getOrNull()

internal fun sampleFor(width: Int, height: Int, maxEdge: Int = MAX_EDGE, maxPixels: Long = MAX_PIXELS): Int {
    var sample = 1
    while (maxOf(width, height) / sample > maxEdge || (width.toLong() / sample) * (height.toLong() / sample) > maxPixels) sample *= 2
    return sample
}

private class ExternalPicture(private val context: Context, private val uri: Uri?) : MediaSource {
    override suspend fun read(): ByteArray? = null

    override suspend fun decode(maxEdge: Int): ImageBitmap? {
        val from = uri ?: return null
        return try {
            val (width, height) = boundsOf(context, from) ?: return null
            val options = BitmapFactory.Options().apply { inSampleSize = sampleFor(width, height) }
            val bitmap = context.contentResolver.openInputStream(from)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null
            upright(context, from, bitmap).asImageBitmap()
        } catch (e: Exception) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }
    }
}

private fun upright(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
    val orientation = runCatching {
        context.contentResolver.openInputStream(uri)?.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
    }.getOrNull() ?: return bitmap
    val turn = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> turn.setScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_180 -> turn.setRotate(180f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> turn.setScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> { turn.setRotate(90f); turn.postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_ROTATE_90 -> turn.setRotate(90f)
        ExifInterface.ORIENTATION_TRANSVERSE -> { turn.setRotate(270f); turn.postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_ROTATE_270 -> turn.setRotate(270f)
        else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, turn, true)
}

private class Playback {
    var position = 0
    var paused = false
}

private fun readable(context: Context, uri: Uri): Boolean =
    runCatching { context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } }.getOrNull() == true

@Composable
private fun Video(uri: Uri?, lifecycle: Lifecycle) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var failed by remember(uri) { mutableStateOf(false) }
    val found by produceState<Boolean?>(null, uri) { value = withContext(Dispatchers.IO) { uri != null && readable(context, uri) } }
    ExternalVideoFrame(failed || found == false) { if (found == true && uri != null) Player(uri, lifecycle) { failed = true } }
}

@Composable
private fun Player(uri: Uri, lifecycle: Lifecycle, onFailed: () -> Unit) {
    val playback = remember(uri) { Playback() }
    var view by remember(uri) { mutableStateOf<VideoView?>(null) }
    DisposableEffect(lifecycle, uri) {
        val observer = LifecycleEventObserver { _, event ->
            val video = view ?: return@LifecycleEventObserver
            if (event == Lifecycle.Event.ON_PAUSE) {
                playback.position = video.currentPosition
                playback.paused = !video.isPlaying
                video.pause()
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            view?.stopPlayback()
        }
    }
    AndroidView(
        factory = { context ->
            FrameLayout(context).also { frame ->
                frame.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                val video = VideoView(context)
                frame.addView(video, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.CENTER))
                video.setMediaController(MediaController(context).apply { setAnchorView(frame) })
                video.keepScreenOn = true
                video.setOnErrorListener { _, _, _ -> onFailed(); true }
                video.setOnPreparedListener {
                    video.seekTo(playback.position.coerceAtLeast(1))
                    if (!playback.paused) video.start()
                }
                runCatching { video.setVideoURI(uri) }.onFailure { onFailed() }
                view = video
            }
        },
    )
}
