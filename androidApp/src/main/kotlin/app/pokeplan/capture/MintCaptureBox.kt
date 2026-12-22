package app.pokeplan.capture

import android.content.Context
import android.util.Log
import app.pokeplan.data.KeystoreMintKey
import app.pokeplan.mint.CaptureCandidate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

internal object MintCaptureBox {
    private const val TAG = "MintCapture"
    private const val FILE = "mint-capture.sealed"
    private const val LIMIT = 40
    private const val KEEP_MILLIS = 7L * 86_400_000L
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class Box(val items: List<CaptureCandidate> = emptyList())

    @Synchronized
    fun add(context: Context, found: List<CaptureCandidate>): Int {
        if (found.isEmpty()) return 0
        val now = System.currentTimeMillis()
        val kept = (read(context) + found).filter { it.atMillis >= now - KEEP_MILLIS }.distinctBy { it.ref }.takeLast(LIMIT)
        return if (write(context, kept)) kept.size else 0
    }

    @Synchronized
    fun take(context: Context): List<CaptureCandidate> {
        val items = read(context)
        file(context).delete()
        return items
    }

    @Synchronized
    fun clear(context: Context) {
        file(context).delete()
    }

    private fun file(context: Context) = File(context.applicationContext.filesDir, FILE)

    private fun read(context: Context): List<CaptureCandidate> = try {
        val f = file(context)
        if (!f.isFile) emptyList()
        else {
            val plain = KeystoreMintKey.cipher().open(f.readText())
            if (plain == null) emptyList() else json.decodeFromString(Box.serializer(), plain).items
        }
    } catch (e: Exception) {
        emptyList()
    }

    private fun write(context: Context, items: List<CaptureCandidate>): Boolean {
        val f = file(context)
        val sealed = try {
            if (items.isEmpty()) null else KeystoreMintKey.cipher().seal(json.encodeToString(Box.serializer(), Box(items)))
        } catch (e: Exception) {
            null
        }
        if (sealed == null) {
            f.delete()
            return false
        }
        return try {
            val temp = File(f.parentFile, "$FILE.tmp")
            temp.writeText(sealed)
            if (!temp.renameTo(f)) {
                f.delete()
                temp.renameTo(f)
            }
            true
        } catch (e: Exception) {
            Log.w(TAG, "the alert box could not be written: ${e.javaClass.simpleName}")
            false
        }
    }
}
