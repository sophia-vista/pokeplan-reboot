package app.pokeplan.app.storage

import kotlin.concurrent.Volatile

internal interface WriteQueue {
    fun submit(task: () -> Unit)
    fun flush(timeoutMillis: Long): Boolean
}

/** One background thread on the phone; inline where there are no threads (the browser build). */
internal expect fun newWriteQueue(): WriteQueue

/**
 * The write-behind writer (`ARCHITECTURE/DATA_AND_MIGRATIONS.md` 8.1, REP-120): every document whose [Storage.deferred] is true
 * hands its disk write to one queue, so a tap never waits for JSON encoding, an fsync, a backup copy or sealing. One queue keeps
 * one order across all documents.
 */
object StoreWrites {
    private val queue = newWriteQueue()

    /** True once a background write has failed; the next write that succeeds does not clear it, the owner of the signal does. */
    @Volatile var failed: Boolean = false
        internal set

    /** Takes the signal: true once per failure, so the screen can say so once instead of on every tick. */
    fun acknowledge(): Boolean { val was = failed; if (was) failed = false; return was }

    /** For tests of the screen's notice: raises the signal as a failed write would. */
    fun raiseForTest() { failed = true }

    internal fun submit(task: () -> Unit) = queue.submit(task)

    /** Waits until every write handed over before this call is on disk. Call before reading what was saved (a backup, an export, a restore). */
    fun flush(timeoutMillis: Long = 5_000): Boolean = queue.flush(timeoutMillis)

    /**
     * Swaps documents on disk behind the open stores (a restore). [replace] runs on the writer thread under the store lock,
     * so no store writes in between and nothing queued before it lands after it; then every document in [keys] (the
     * stores' share keys) drops its queued and unsaved text, so each open store reads the restored text on its next
     * update or reload instead of writing its older copy over it.
     */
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
        // Timed out: if it has not started it never will, so the caller can truly say nothing changed; if it was running,
        // taking the lock waits for it to finish.
        if (!queue.flush(timeoutMillis) && !lock.withLock { run.started.also { if (!it) run.gaveUp = true } }) error("the restore did not start in time")
        return checkNotNull(run.out) { "the restore did not run" }.getOrThrow()
    }
}

private class Replacing<T> {
    @Volatile var started = false
    @Volatile var gaveUp = false
    @Volatile var out: Result<T>? = null
}
