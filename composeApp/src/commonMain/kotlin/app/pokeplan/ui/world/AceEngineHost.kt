package app.pokeplan.ui.world

import app.pokeplan.world.AceEngine
import com.dokar.quickjs.QuickJs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import res.Res

internal object ShowdownEngine : AceEngine {
    private const val BUNDLE = "files/paldea/showdown.js"
    private val lane = Dispatchers.Default.limitedParallelism(1)
    private val lock = Mutex()
    private var js: QuickJs? = null

    private suspend fun loaded(): QuickJs = js ?: run {
        val code = Res.readBytes(BUNDLE).decodeToString()
        val fresh = QuickJs.create(lane)
        try {
            fresh.evaluate<Any?>(code)
        } catch (e: Throwable) {
            fresh.close()
            throw e
        }
        js = fresh
        fresh
    }

    override suspend fun run(request: String): String = withContext(lane) {
        lock.withLock { loaded().evaluate<String>("paldea(${JsonPrimitive(request)})") }
    }

    fun release() {
        CoroutineScope(lane).launch {
            lock.withLock {
                js?.close()
                js = null
            }
        }
    }
}
