package app.pokeplan.app.storage

internal interface StoreLock {
    fun <T> withLock(block: () -> T): T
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
}
