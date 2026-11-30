package app.pokeplan.platform

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import app.pokeplan.app.platform.ImageFormat
import app.pokeplan.app.platform.ImageWorkshop
import app.pokeplan.app.platform.Picture
import app.pokeplan.app.platform.PickedImage
import app.pokeplan.app.platform.VideoInfo
import java.io.ByteArrayOutputStream

/**
 * The Image Converter and GIF Maker's phone side (GEAR 5.19, 5.20). Pictures come from Android's photo picker (no storage
 * permission), are decoded one at a time at the size asked for, and are saved through MediaStore into Pictures/PokéLife
 * (Android 10 and newer, no permission). Nothing leaves the phone and no file name is remembered.
 */
class AndroidImageWorkshop(private val activity: ComponentActivity) : ImageWorkshop {
    private var waiting: ((List<PickedImage>?, String?) -> Unit)? = null
    private var limit = MAX_PICK

    private val pick = activity.registerForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MAX_PICK)) { uris: List<Uri> ->
        val done = waiting ?: return@registerForActivityResult
        waiting = null
        if (uris.isEmpty()) return@registerForActivityResult done(null, null)
        Thread {
            val picked = uris.take(limit).map { uri -> PickedImage(uri.toString(), nameOf(uri), sizeOf(uri)) }
            activity.runOnUiThread { done(picked, null) }
        }.start()
    }

    private var waitingVideo: ((PickedImage?, String?) -> Unit)? = null

    private val pickOneVideo = activity.registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        val done = waitingVideo ?: return@registerForActivityResult
        waitingVideo = null
        if (uri == null) return@registerForActivityResult done(null, null)
        Thread {
            val picked = PickedImage(uri.toString(), nameOf(uri), sizeOf(uri))
            activity.runOnUiThread { done(picked, null) }
        }.start()
    }

    override fun pickVideo(done: (PickedImage?, String?) -> Unit) {
        if (waitingVideo != null) return done(null, "A video is already being chosen.")
        waitingVideo = done
        runCatching { pickOneVideo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }
            .onFailure { waitingVideo = null; done(null, "This phone has no video picker.") }
    }

    override fun videoInfo(handle: String): VideoInfo? = try {
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(activity, Uri.parse(handle))
            fun meta(key: Int) = r.extractMetadata(key)?.toLongOrNull()
            val duration = meta(MediaMetadataRetriever.METADATA_KEY_DURATION) ?: 0L
            var w = meta(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toInt() ?: 0
            var h = meta(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toInt() ?: 0
            if ((meta(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION) ?: 0L).toInt() % 180 != 0) { val t = w; w = h; h = t }
            if (duration > 0 && w > 0 && h > 0) VideoInfo(duration, w, h) else null
        } finally { r.release() }
    } catch (e: Exception) {
        null
    }

    override fun videoFrames(handle: String, timesMs: List<Long>, maxEdge: Int, each: (Int, Picture?) -> Boolean) {
        val r = MediaMetadataRetriever()
        try {
            try { r.setDataSource(activity, Uri.parse(handle)) } catch (e: Exception) { each(0, null); return }
            for ((i, t) in timesMs.withIndex()) {
                val picture = try { frameAt(r, t, maxEdge) } catch (e: Exception) { null } catch (e: OutOfMemoryError) { null }
                if (!each(i, picture)) break
            }
        } finally { r.release() }
    }

    /** One frame: asked for at the final size where the phone allows (Android 8.1 and newer), so a 4K video is not decoded whole. */
    private fun frameAt(r: MediaMetadataRetriever, ms: Long, maxEdge: Int): Picture? {
        val us = ms * 1000
        val grabbed: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val (tw, th) = if (w > 0 && h > 0) fit(w, h, maxEdge) else maxEdge to maxEdge
            r.getScaledFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST, tw, th)
        } else r.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST)
        val bitmap = grabbed ?: return null
        val (w, h) = fit(bitmap.width, bitmap.height, maxEdge)
        val use = if (w == bitmap.width && h == bitmap.height) bitmap else Bitmap.createScaledBitmap(bitmap, w, h, true).also { bitmap.recycle() }
        val pixels = IntArray(use.width * use.height)
        use.getPixels(pixels, 0, use.width, 0, 0, use.width, use.height)
        return Picture(use.width, use.height, pixels).also { use.recycle() }
    }

    override fun pick(max: Int, done: (List<PickedImage>?, String?) -> Unit) {
        if (waiting != null) return done(null, "A picture is already being chosen.")
        waiting = done
        limit = max.coerceIn(1, MAX_PICK)
        runCatching { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            .onFailure { waiting = null; done(null, "This phone has no picture picker.") }
    }

    override fun decode(handle: String, maxEdge: Int): Picture? = try {
        val uri = Uri.parse(handle)
        val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) decodeModern(uri, maxEdge) else decodeLegacy(uri, maxEdge)
        bitmap?.let { b ->
            val pixels = IntArray(b.width * b.height)
            b.getPixels(pixels, 0, b.width, 0, 0, b.width, b.height)
            Picture(b.width, b.height, pixels).also { b.recycle() }
        }
    } catch (e: Exception) {
        null
    } catch (e: OutOfMemoryError) {
        null
    }

    /** ImageDecoder turns the picture upright from its orientation tag and reads HEIC where the phone can. */
    private fun decodeModern(uri: Uri, maxEdge: Int): Bitmap? {
        val source = ImageDecoder.createSource(activity.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val (w, h) = fit(info.size.width, info.size.height, maxEdge)
            if (w != info.size.width || h != info.size.height) decoder.setTargetSize(w, h)
        }
    }

    /** Android 8 and 9: no orientation tag is applied, so a sideways photo stays sideways. */
    private fun decodeLegacy(uri: Uri, maxEdge: Int): Bitmap? {
        val resolver = activity.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxEdge) sample *= 2
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return null
        val (w, h) = fit(decoded.width, decoded.height, maxEdge)
        return if (w == decoded.width && h == decoded.height) decoded else Bitmap.createScaledBitmap(decoded, w, h, true).also { decoded.recycle() }
    }

    override fun encode(picture: Picture, format: ImageFormat, quality: Int): ByteArray? = try {
        val bitmap = Bitmap.createBitmap(picture.argb, picture.width, picture.height, Bitmap.Config.ARGB_8888)
        val out = ByteArrayOutputStream()
        val kind = when (format) {
            ImageFormat.PNG -> Bitmap.CompressFormat.PNG
            ImageFormat.JPEG -> Bitmap.CompressFormat.JPEG
            ImageFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
        }
        val ok = bitmap.compress(kind, quality.coerceIn(1, 100), out)
        bitmap.recycle()
        if (ok) out.toByteArray() else null
    } catch (e: Exception) {
        null
    } catch (e: OutOfMemoryError) {
        null
    }

    override fun save(bytes: ByteArray, name: String, mime: String): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val resolver = activity.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PokéLife")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        return try {
            resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("no stream")
            resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            "Pictures/PokéLife"
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }

    private fun nameOf(uri: Uri): String = try {
        activity.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    } catch (e: Exception) {
        null
    } ?: "picture"

    private fun sizeOf(uri: Uri): Long = try {
        activity.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null }
    } catch (e: Exception) {
        null
    } ?: 0L

    private companion object {
        const val MAX_PICK = 60

        /** The size with the longest side at most [maxEdge], never enlarged. */
        fun fit(w: Int, h: Int, maxEdge: Int): Pair<Int, Int> {
            val longest = maxOf(w, h)
            if (longest <= maxEdge) return w to h
            val scale = maxEdge.toDouble() / longest
            return maxOf(1, Math.round(w * scale).toInt()) to maxOf(1, Math.round(h * scale).toInt())
        }
    }
}
