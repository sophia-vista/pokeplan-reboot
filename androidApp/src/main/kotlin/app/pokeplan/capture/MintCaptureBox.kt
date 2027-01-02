package app.pokeplan.capture

import android.content.Context
import android.util.Log
import app.pokeplan.LiveStore
import app.pokeplan.app.storage.StoreWrites
import app.pokeplan.mint.CaptureCandidate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

internal object MintCaptureBox {
    private const val TAG = "MintCapture"
    private const val FILE = "mint-capture.sealed"
    private const val ASIDE = "mint-capture-aside-"
    private const val LIMIT = 40
    private const val KEEP_MILLIS = 7L * 86_400_000L
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class Box(val items: List<CaptureCandidate> = emptyList())

    @Synchronized
    fun add(context: Context, found: List<CaptureCandidate>): Int {
        if (found.isEmpty()) return 0
        val now = System.currentTimeMillis()
        val box = file(context)
        sweep(context, now)
        val held = read(context, box)
        val kept = (held.orEmpty() + found).filter { it.atMillis >= now - KEEP_MILLIS }.distinctBy { it.ref }.takeLast(LIMIT)
        if (kept.isEmpty()) {
            if (held != null) box.delete()
            return 0
        }
        val sealed = seal(context, kept) ?: return 0
        if (held == null && !box.renameTo(File(box.parentFile, "$ASIDE$now.sealed"))) return 0
        return if (write(box, sealed)) kept.size else 0
    }

    @Synchronized
    fun waiting(context: Context): List<CaptureCandidate> {
        val now = System.currentTimeMillis()
        sweep(context, now)
        return files(context).flatMap { read(context, it).orEmpty() }.filter { it.atMillis >= now - KEEP_MILLIS }.distinctBy { it.ref }
    }

    @Synchronized
    fun done(context: Context, refs: Set<String>) {
        for (f in files(context)) {
            val held = read(context, f) ?: continue
            leave(context, f, held, held.filter { it.ref !in refs })
        }
    }

    fun doneOnceSaved(context: Context, refs: Set<String>) {
        if (refs.isNotEmpty() && StoreWrites.flush() && !StoreWrites.failed && !LiveStore.writeFailed) done(context, refs)
    }

    private fun leave(context: Context, f: File, held: List<CaptureCandidate>, left: List<CaptureCandidate>) {
        when {
            left.isEmpty() -> f.delete()
            left.size < held.size -> seal(context, left)?.let { write(f, it) }
        }
    }

    private fun sweep(context: Context, now: Long) {
        temp(file(context)).delete()
        for (f in files(context)) {
            val held = read(context, f)
            if (held != null) leave(context, f, held, held.filter { it.atMillis >= now - KEEP_MILLIS })
            else if (f.lastModified() < now - KEEP_MILLIS) f.delete()
        }
    }

    @Synchronized
    fun clear(context: Context) {
        (files(context) + temp(file(context))).forEach { it.delete() }
    }

    private fun file(context: Context) = File(context.applicationContext.filesDir, FILE)

    private fun temp(box: File) = File(box.parentFile, "$FILE.tmp")

    private fun files(context: Context): List<File> =
        context.applicationContext.filesDir.listFiles { f -> f.name.startsWith(ASIDE) }.orEmpty().sortedBy { it.name } + file(context)

    private fun read(context: Context, f: File): List<CaptureCandidate>? = try {
        if (!f.isFile) emptyList() else LiveStore.mintKey(context).open(f.readText())?.let { json.decodeFromString(Box.serializer(), it).items }
    } catch (e: Exception) {
        null
    }

    private fun seal(context: Context, items: List<CaptureCandidate>): String? = try {
        LiveStore.mintKey(context).seal(json.encodeToString(Box.serializer(), Box(items)))
    } catch (e: Exception) {
        null
    }

    private fun write(box: File, sealed: String): Boolean {
        val temp = temp(box)
        val written = try {
            temp.writeText(sealed)
            Files.move(temp.toPath(), box.toPath(), StandardCopyOption.REPLACE_EXISTING)
            true
        } catch (e: Exception) {
            Log.w(TAG, "the alert box could not be written: ${e.javaClass.simpleName}")
            false
        }
        if (!written) temp.delete()
        return written
    }
}
