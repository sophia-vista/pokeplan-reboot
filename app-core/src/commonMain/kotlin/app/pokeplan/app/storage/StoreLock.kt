package app.pokeplan.app.storage

internal interface StoreLock {
    fun <T> withLock(block: () -> T): T
    fun <T> tryWithLock(block: () -> T): T?
}

internal expect fun newStoreLock(): StoreLock

internal expect fun newListenerLock(): StoreLock

internal object SharedDocuments {
    private val revisions = mutableMapOf<Any, Long>()
    fun revision(key: Any): Long = revisions[key] ?: 0L
    fun written(key: Any): Long = (revision(key) + 1).also { revisions[key] = it }

    private val unsaved = mutableMapOf<Any, Lazy<String>>()
    fun unsaved(key: Any): String? = unsaved[key]?.value
    fun keep(key: Any, text: String?) = keep(key, text?.let { lazyOf(it) })
    fun keep(key: Any, text: Lazy<String>?) { if (text == null) unsaved.remove(key) else unsaved[key] = text }

    class Job(val storage: Storage, val text: Lazy<String>)
    private val queued = mutableMapOf<Any, Job>()
    private val draining = mutableSetOf<Any>()
    fun queue(slot: Any, job: Job): Boolean { queued[slot] = job; return draining.add(slot) }
    fun next(slot: Any): Job? = queued.remove(slot).also { if (it == null) draining.remove(slot) }
    fun hasQueued(slot: Any): Boolean = slot in queued

    fun replaced(key: Any) { queued.remove(key); unsaved.remove(key); written(key) }
}
