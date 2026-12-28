package app.pokeplan.capture

import android.content.Context
import android.util.Log
import app.pokeplan.LiveStore
import app.pokeplan.mint.CaptureScope
import app.pokeplan.mint.CaptureSource
import kotlinx.serialization.json.Json
import java.io.File

internal object MintCaptureScopeBox {
    private const val TAG = "MintCaptureScope"
    private const val FILE = "mint-capture-scope.sealed"
    private val json = Json { ignoreUnknownKeys = true }

    private class Cached(val stamp: Long, val scope: CaptureScope)

    @Volatile
    private var cached: Cached? = null

    private val fixedList = CaptureScope(sources = CaptureSource.entries.filter { it != CaptureSource.APP }.map { it.name })

    private fun file(context: Context) = File(context.applicationContext.filesDir, FILE)

    fun scope(context: Context): CaptureScope {
        val f = file(context)
        if (!f.isFile) return fixedList
        val stamp = f.lastModified() * 31 + f.length()
        cached?.takeIf { it.stamp == stamp }?.let { return it.scope }
        val read = opened(context, f) ?: return cached?.scope ?: CaptureScope()
        cached = Cached(stamp, read)
        return read
    }

    private fun opened(context: Context, f: File): CaptureScope? = try {
        LiveStore.mintKey(context).open(f.readText())?.let { json.decodeFromString(CaptureScope.serializer(), it) }
    } catch (e: Exception) {
        null
    }

    @Synchronized
    fun write(context: Context, scope: CaptureScope): Boolean {
        val f = file(context)
        if (f.isFile && scope == opened(context, f)) return true
        val sealed = try {
            LiveStore.mintKey(context).seal(json.encodeToString(CaptureScope.serializer(), scope))
        } catch (e: Exception) {
            null
        }
        if (sealed == null) return false
        return try {
            val temp = File(f.parentFile, "$FILE.tmp")
            temp.writeText(sealed)
            if (!temp.renameTo(f)) {
                f.delete()
                temp.renameTo(f)
            }
            cached = null
            true
        } catch (e: Exception) {
            Log.w(TAG, "the capture scope could not be written: ${e.javaClass.simpleName}")
            false
        }
    }
}
