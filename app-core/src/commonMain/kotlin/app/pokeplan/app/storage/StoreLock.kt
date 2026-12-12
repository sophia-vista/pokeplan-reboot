package app.pokeplan.app.storage

internal interface StoreLock {
    fun <T> withLock(block: () -> T): T
    /** Runs [block] only if the lock is free right now; null when another thread holds it. */
    fun <T> tryWithLock(block: () -> T): T?
}

internal expect fun newStoreLock(): StoreLock

internal object SharedDocuments {
    private val revisions = mutableMapOf<Any, Long>()
    fun revision(key: Any): Long = revisions[key] ?: 0L
    fun written(key: Any): Long = (revision(key) + 1).also { revisions[key] = it }

    // Text not on disk yet (a write still queued, or one that failed). Lazy so a deferred save encodes off the calling thread.
    private val unsaved = mutableMapOf<Any, Lazy<String>>()
    fun unsaved(key: Any): String? = unsaved[key]?.value
    fun keep(key: Any, text: String?) = keep(key, text?.let { lazyOf(it) })
    fun keep(key: Any, text: Lazy<String>?) { if (text == null) unsaved.remove(key) else unsaved[key] = text }

    // The write-behind queue, one slot per file (every store opened on the same file shares it, so the newest text wins and two
    // stores can never write each other's older text over a newer one). All of it is used under the store lock.
    class Job(val storage: Storage, val text: Lazy<String>)
    private val queued = mutableMapOf<Any, Job>()
    private val draining = mutableSetOf<Any>()
    /** Replaces the slot's pending job; true when the caller must start the writer for this slot. */
    fun queue(slot: Any, job: Job): Boolean { queued[slot] = job; return draining.add(slot) }
    /** Takes the pending job; when there is none the writer for this slot is done. */
    fun next(slot: Any): Job? = queued.remove(slot).also { if (it == null) draining.remove(slot) }
    fun hasQueued(slot: Any): Boolean = slot in queued

    /** A restore put new text on disk behind the open stores: their queued and unsaved text is older, and the next read must see the disk. */
    fun replaced(key: Any) { queued.remove(key); unsaved.remove(key); written(key) }
}
