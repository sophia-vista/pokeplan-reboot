package app.pokeplan.app.storage

import kotlin.concurrent.Volatile

internal interface WriteQueue {
    fun submit(task: () -> Unit)
    fun flush(timeoutMillis: Long): Boolean
}

internal expect fun newWriteQueue(): WriteQueue

object StoreWrites {
    private val queue = newWriteQueue()

    @Volatile var failed: Boolean = false
        internal set

    fun acknowledge(): Boolean { val was = failed; if (was) failed = false; return was }

    fun raiseForTest() { failed = true }

    internal fun submit(task: () -> Unit) = queue.submit(task)

    fun flush(timeoutMillis: Long = 5_000): Boolean = queue.flush(timeoutMillis)

    fun <T> replacing(keys: Collection<Any>, timeoutMillis: Long = 60_000, replace: () -> T): T {
        val run = Replacing<T>()
        val lock = newStoreLock()
        queue.submit {
            lock.withLock {
                if (run.gaveUp) return@withLock
                run.started = true
                run.out = runCatching { try { replace() } finally { keys.forEach(SharedDocuments::replaced) } }
            }
        }
        if (!queue.flush(timeoutMillis) && !lock.withLock { run.started.also { if (!it) run.gaveUp = true } }) error("the restore did not start in time")
        return checkNotNull(run.out) { "the restore did not run" }.getOrThrow()
    }
}

private class Replacing<T> {
    @Volatile var started = false
    @Volatile var gaveUp = false
    @Volatile var out: Result<T>? = null
}
