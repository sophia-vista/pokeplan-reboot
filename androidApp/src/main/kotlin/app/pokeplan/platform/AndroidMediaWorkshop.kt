package app.pokeplan.platform

import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import app.pokeplan.app.platform.MediaInfo
import app.pokeplan.app.platform.MediaJob
import app.pokeplan.app.platform.MediaResult
import app.pokeplan.app.platform.MediaWorkshop
import app.pokeplan.app.platform.PickedImage
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.FFprobeKit
import com.arthenica.ffmpegkit.Level
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File
import java.util.concurrent.atomic.AtomicLong

/**
 * The Media Converter's phone side (GEAR 5.22): FFmpeg through the maintained FFmpegKit "min" build (LGPL-3.0, no external codecs).
 * The picked file is read through ffmpeg's own file-descriptor protocol, so nothing is copied first; the result is written to the
 * cache and then moved into MediaStore (Android 10 and newer, no permission). Nothing leaves the phone and no file name is remembered.
 * Only [FFmpegKit], [FFprobeKit] and [FFmpegKitConfig] are used; the library's other classes are never touched.
 */
class AndroidMediaWorkshop(private val activity: ComponentActivity) : MediaWorkshop {
    private var waiting: ((PickedImage?, String?) -> Unit)? = null
    private val counter = AtomicLong()

    /** Loading the native libraries fails on a phone the build does not cover (32-bit ARM); that is reported, not crashed on. */
    override val available: Boolean by lazy {
        try {
            FFmpegKitConfig.enableRedirection()
            FFmpegKitConfig.setLogLevel(Level.AV_LOG_ERROR)
            true
        } catch (t: Throwable) {
            false
        }
    }

    private val pick = activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val done = waiting ?: return@registerForActivityResult
        waiting = null
        if (uri == null) return@registerForActivityResult done(null, null)
        Thread {
            val picked = PickedImage(uri.toString(), nameOf(uri), sizeOf(uri))
            activity.runOnUiThread { done(picked, null) }
        }.start()
    }

    override fun pick(done: (PickedImage?, String?) -> Unit) {
        if (waiting != null) return done(null, "A file is already being chosen.")
        waiting = done
        runCatching { pick.launch(arrayOf("video/*", "audio/*")) }
            .onFailure { waiting = null; done(null, "This phone has no file picker.") }
    }

    private fun readable(handle: String): String? = try { FFmpegKitConfig.getSafParameterForRead(activity, Uri.parse(handle)) } catch (e: Exception) { null }

    override fun probe(handle: String): MediaInfo? = try {
        if (!available) null else {
            val path = readable(handle) ?: return null
            val info = FFprobeKit.getMediaInformation(path).mediaInformation ?: return null
            // Cover art in an audio file is a one-frame "video" stream with no frame rate; a real picture has one.
            val video = info.streams.firstOrNull { it.type == "video" && (rate(it.averageFrameRate) ?: rate(it.realFrameRate)) != null }
            val audio = info.streams.firstOrNull { it.type == "audio" }
            MediaInfo(
                name = nameOf(Uri.parse(handle)),
                bytes = sizeOf(Uri.parse(handle)),
                durationMs = ((info.duration?.toDoubleOrNull() ?: 0.0) * 1000).toLong(),
                container = info.format ?: "",
                width = video?.width?.toInt() ?: 0,
                height = video?.height?.toInt() ?: 0,
                fps = video?.let { rate(it.averageFrameRate) ?: rate(it.realFrameRate) } ?: 0.0,
                videoCodec = video?.codec,
                audioCodec = audio?.codec,
            )
        }
    } catch (e: Exception) {
        null
    }

    /** "30000/1001" or "25/1" as a number; null for "0/0". */
    private fun rate(text: String?): Double? {
        val parts = text?.split('/') ?: return null
        val a = parts.getOrNull(0)?.toDoubleOrNull() ?: return null
        val b = parts.getOrNull(1)?.toDoubleOrNull() ?: 1.0
        return if (b > 0 && a > 0) a / b else null
    }

    private var encoderNames: Set<String>? = null

    override fun encoders(): Set<String> {
        encoderNames?.let { return it }
        if (!available) return emptySet()
        val session = FFmpegKit.executeWithArguments(arrayOf("-hide_banner", "-encoders"))
        // Lines look like " V....D h264_mediacodec    H.264 Android MediaCodec encoder": flags, then the name.
        val names = session.allLogsAsString.orEmpty().lineSequence()
            .mapNotNull { Regex("^\\s*[VAS][A-Z.]{5}\\s+(\\S+)").find(it)?.groupValues?.get(1) }
            .toSet()
        // Log output is at the error level, which hides this listing: fall back to the session's own output.
        val found = if (names.isNotEmpty()) names else session.output.orEmpty().lineSequence()
            .mapNotNull { Regex("^\\s*[VAS][A-Z.]{5}\\s+(\\S+)").find(it)?.groupValues?.get(1) }
            .toSet()
        // If the listing could not be read, fall back to the software encoders this build is known to carry (read from the library on 30 November 2026).
        val result = found.ifEmpty { setOf("mpeg4", "aac", "ac3", "flac", "pcm_s16le", "mjpeg", "gif") }
        encoderNames = result
        return result
    }

    override fun run(handle: String, args: List<String>, extension: String, outputDurationMs: Long, progress: (Double) -> Unit, done: (MediaResult) -> Unit): MediaJob {
        val input = readable(handle)
        val dir = File(activity.cacheDir, "media").apply { mkdirs() }
        dir.listFiles()?.forEach { if (System.currentTimeMillis() - it.lastModified() > STALE_MS) it.delete() }
        val out = File(dir, "out-${counter.incrementAndGet()}.$extension")
        if (!available || input == null) {
            done(MediaResult(null, false, if (!available) "This phone cannot run the converter." else "That file could not be opened.", null))
            return object : MediaJob { override fun cancel() {} }
        }
        val full = args.map { when (it) { MediaWorkshop.IN -> input; MediaWorkshop.OUT -> out.absolutePath; else -> it } }.toTypedArray()
        val recent = ArrayDeque<String>()
        val session = FFmpegKit.executeWithArgumentsAsync(
            full,
            { s ->
                val code = s.returnCode
                when {
                    ReturnCode.isSuccess(code) && out.exists() && out.length() > 0 -> done(MediaResult(out.absolutePath, false, null, null, out.length()))
                    ReturnCode.isCancel(code) -> { out.delete(); done(MediaResult(null, true, null, null)) }
                    else -> {
                        out.delete()
                        val last = synchronized(recent) { recent.lastOrNull { it.isNotBlank() } }
                        done(MediaResult(null, false, reasonFor(last), last))
                    }
                }
            },
            { log -> synchronized(recent) { recent.addLast(log.message.orEmpty().trim()); while (recent.size > 6) recent.removeFirst() } },
            { stats -> if (outputDurationMs > 0) progress((stats.time / outputDurationMs).coerceIn(0.0, 1.0)) },
        )
        return object : MediaJob { override fun cancel() { FFmpegKit.cancel(session.sessionId) } }
    }

    /** A plain-words reason from the encoder's last message; the message itself is kept as the detail. */
    private fun reasonFor(last: String?): String {
        val m = last.orEmpty().lowercase()
        return when {
            "no space left" in m -> "The phone ran out of space."
            "invalid data found" in m || "moov atom not found" in m -> "That file looks damaged or is not a video or audio file."
            "could not find tag for codec" in m || "not currently supported in container" in m || "codec not currently supported" in m -> "Those streams cannot go into that kind of file. Turn off copying, or pick another format."
            "unknown encoder" in m || "encoder" in m && "not found" in m -> "This phone's converter does not have the encoder for that format."
            "permission denied" in m -> "The file could not be read or written."
            else -> "The conversion did not work."
        }
    }

    override fun save(outputPath: String, displayName: String, mime: String): String? {
        val file = File(outputPath)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || !file.exists()) return null
        val (collection, folder) = when {
            mime.startsWith("audio/") -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI to "Music/PokéLife"
            mime.startsWith("image/") -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI to "Pictures/PokéLife"
            else -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI to "Movies/PokéLife"
        }
        val resolver = activity.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, folder)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values) ?: return null
        return try {
            resolver.openOutputStream(uri)?.use { sink -> file.inputStream().use { it.copyTo(sink) } } ?: error("no stream")
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            file.delete()
            folder
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }

    override fun discard(outputPath: String) { runCatching { File(outputPath).delete() } }

    private fun nameOf(uri: Uri): String = try {
        activity.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    } catch (e: Exception) {
        null
    } ?: "file"

    private fun sizeOf(uri: Uri): Long = try {
        activity.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null }
    } catch (e: Exception) {
        null
    } ?: 0L

    private companion object { const val STALE_MS = 60 * 60 * 1000L }
}
