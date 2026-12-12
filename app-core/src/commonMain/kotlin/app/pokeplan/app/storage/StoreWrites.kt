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
        var out: Result<T>? = null
        val lock = newStoreLock()
        queue.submit {
            out = runCatching { lock.withLock { try { replace() } finally { keys.forEach(SharedDocuments::replaced) } } }
        }
        check(queue.flush(timeoutMillis)) { "the restore did not finish in time" }
        return checkNotNull(out) { "the restore did not run" }.getOrThrow()
    }
}
