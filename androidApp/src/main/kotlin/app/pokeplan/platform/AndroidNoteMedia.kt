package app.pokeplan.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.ParcelFileDescriptor
import android.os.ProxyFileDescriptorCallback
import android.os.storage.StorageManager
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import app.pokeplan.LiveStore
import app.pokeplan.app.platform.AddedFile
import app.pokeplan.app.platform.NoteMedia
import app.pokeplan.data.BlobCipher
import app.pokeplan.data.PhotoFiles
import app.pokeplan.plan.notes.NoteDocs
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import kotlin.random.Random

private const val GONE = ".gone"
private const val GRACE_MILLIS = 35 * 24 * 60 * 60 * 1000L

internal fun sweepWithGrace(files: PhotoFiles, keep: Set<String>, nowMillis: Long) {
    val all = files.list().toMap()
    for (id in all.keys.filterNot { it.endsWith(GONE) }) {
        val marker = id + GONE
        val since = all[marker]
        if (id in keep) { if (since != null) files.delete(marker) }
        else if (since == null) files.put(marker, ByteArray(0))
        else if (nowMillis - since > GRACE_MILLIS) { files.delete(id); files.delete(marker) }
    }
}

class NoteFileBox(private val files: PhotoFiles, private val cipher: BlobCipher) {
    fun put(id: String, bytes: ByteArray) = files.put(id, cipher.sealBytes(bytes))

    fun bytes(id: String): ByteArray? = files.get(id)?.let(cipher::openBytes)

    fun size(id: String): Long = files.size(id) ?: 0

    fun sweep(keep: Set<String>, nowMillis: Long) = sweepWithGrace(files, keep, nowMillis)

    fun eraseAll() = files.list().forEach { files.delete(it.first) }
}

class AndroidNoteMedia(private val activity: ComponentActivity) : NoteMedia {
    private var waiting: Pair<Long, (AddedFile?, String?) -> Unit>? = null

    private val pictures = activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { take(it, true) }
    private val documents = activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { take(it, false) }

    private fun box(): NoteFileBox? {
        val store = LiveStore.get(activity) ?: return null
        val files = store.noteFiles ?: return null
        val cipher = store.notesCipher as? BlobCipher ?: return null
        return NoteFileBox(files, cipher)
    }

    override fun add(picture: Boolean, room: Long, done: (added: AddedFile?, problem: String?) -> Unit) {
        if (waiting != null) return done(null, "A file is already being chosen.")
        waiting = room to done
        runCatching { if (picture) pictures.launch(arrayOf("image/*")) else documents.launch(arrayOf("application/pdf")) }
            .onFailure { waiting = null; done(null, "This phone has no file picker.") }
    }

    private fun take(uri: Uri?, picture: Boolean) {
        val (room, done) = waiting ?: return
        waiting = null
        if (uri == null) return done(null, null)
        Thread {
            val result = runCatching { keep(uri, picture, room) }.getOrElse { null to "That file could not be added." }
            activity.runOnUiThread { done(result.first, result.second) }
        }.start()
    }

    private fun keep(uri: Uri, picture: Boolean, room: Long): Pair<AddedFile?, String?> {
        require(uri.scheme == "content")
        val box = box() ?: return null to "Notes are locked on this run."
        val name = activity.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: if (picture) "Picture" else "Document.pdf"
        val bytes = if (picture) shrunk(activity, uri) else activity.contentResolver.openInputStream(uri)?.use { it.readNBytes(NoteDocs.MAX_FILE_BYTES.toInt() + 1) }
        if (bytes == null) return null to "That file could not be opened."
        if (bytes.size > NoteDocs.MAX_FILE_BYTES) return null to "That file is over 5 MB."
        if (bytes.size > room) return null to "Notes have no room left for that file. Delete a picture or PDF first."
        if (!picture && !NoteDocs.extension(bytes).equals("pdf")) return null to "That is not a PDF."
        val id = newId()
        box.put(id, bytes)
        return AddedFile(id, name) to null
    }

    override fun bytes(id: String): ByteArray? = box()?.bytes(id)

    override fun size(id: String): Long = box()?.size(id) ?: 0

    override fun put(id: String, bytes: ByteArray): Boolean {
        val box = box() ?: return false
        if (bytes.size > NoteDocs.MAX_FILE_BYTES) return false
        box.put(id, bytes)
        return true
    }

    override fun pages(id: String): Int = bytes(id)?.let { pdf -> runCatching { PdfPages.count(activity, pdf) }.getOrDefault(0) } ?: 0

    override fun page(id: String, index: Int, width: Int): ByteArray? = bytes(id)?.let { pdf -> runCatching { PdfPages.png(activity, pdf, index, width) }.getOrNull() }

    override fun sweep(keep: Set<String>) { box()?.sweep(keep, System.currentTimeMillis()) }

    override fun eraseAll() { box()?.eraseAll() }

    private fun newId() = Random.nextLong().toULong().toString(16)
}

private const val MAX_SIDE = 2048

internal fun shrunk(context: Context, uri: Uri): ByteArray? {
    val bitmap = if (Build.VERSION.SDK_INT >= 28) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > MAX_SIDE) decoder.setTargetSize(info.size.width * MAX_SIDE / longest, info.size.height * MAX_SIDE / longest)
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE) sample *= 2
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
    } ?: return null
    return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
}

internal object PdfPages {
    private val thread by lazy { HandlerThread("note-pdf").apply { start() } }

    private fun <T> open(context: Context, pdf: ByteArray, use: (PdfRenderer) -> T): T {
        val storage = context.getSystemService(StorageManager::class.java)
        val callback = object : ProxyFileDescriptorCallback() {
            override fun onGetSize(): Long = pdf.size.toLong()

            override fun onRead(offset: Long, size: Int, data: ByteArray): Int {
                val count = minOf(size.toLong(), pdf.size - offset).toInt().coerceAtLeast(0)
                ByteBuffer.wrap(data).put(pdf, offset.toInt(), count)
                return count
            }

            override fun onRelease() {}
        }
        val descriptor = storage.openProxyFileDescriptor(ParcelFileDescriptor.MODE_READ_ONLY, callback, Handler(thread.looper))
        return descriptor.use { PdfRenderer(it).use(use) }
    }

    fun count(context: Context, pdf: ByteArray): Int = open(context, pdf) { it.pageCount }

    fun png(context: Context, pdf: ByteArray, index: Int, width: Int): ByteArray =
        ByteArrayOutputStream().also { bitmap(context, pdf, index, width).compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()

    fun bitmap(context: Context, pdf: ByteArray, index: Int, width: Int): Bitmap = open(context, pdf) { renderer ->
        renderer.openPage(index).use { page ->
            val wide = width.coerceIn(200, 2048)
            val bitmap = Bitmap.createBitmap(wide, (wide.toLong() * page.height / page.width).toInt().coerceIn(1, 4096), Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap
        }
    }
}
