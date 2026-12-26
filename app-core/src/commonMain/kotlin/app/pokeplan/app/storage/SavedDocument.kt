package app.pokeplan.app.storage

import app.pokeplan.app.diag.PerfText
import app.pokeplan.app.diag.Diagnostics
import kotlin.concurrent.Volatile
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

internal class SavedDocument<T>(
    private val storage: Storage,
    private val serializer: KSerializer<T>,
    private val json: Json,
    private val tidy: (T) -> T = { it },
    empty: () -> T,
) {
    private val lock = newStoreLock()
    private val listenerLock = newListenerLock()
    private val shareKey = storage.shareKey
    private val timedAs = serializer.descriptor.serialName.substringAfterLast('.')

    private var seen = 0L

    @Volatile
    var value: T = lock.withLock { Diagnostics.span("lock open $timedAs") { open(empty).also { markCurrent() } } }
        private set

    private val listeners = mutableListOf<(T) -> Unit>()

    private fun open(empty: () -> T): T {
        cached()?.let { return it }
        shareKey?.let { SharedDocuments.unsaved(it) }?.let(::decode)?.let { return remember(it) }
        val text = storage.load() ?: return empty()
        decode(text)?.let { return remember(it) }
        storage.keepAside(text)
        val backup = storage.loadBackup() ?: return empty()
        val restored = decode(backup) ?: return empty()
        storage.save(backup)
        return restored
    }

    fun observe(listener: (T) -> Unit): () -> Unit {
        listenerLock.withLock { listeners += listener }
        return { listenerLock.withLock { listeners -= listener } }
    }

    fun update(change: (T) -> T) {
        lock.withLock {
            Diagnostics.span("lock update $timedAs") {
                catchUpLocked()
                writeLocked(change(value))
            }
        }
        notifyListeners()
    }

    fun sync(): Boolean {
        val key = shareKey ?: return false
        if (SharedDocuments.revision(key) == seen) return false
        val changed = lock.tryWithLock { catchUpLocked() } ?: false
        if (changed) notifyListeners()
        return changed
    }

    private fun catchUpLocked(): Boolean {
        val key = shareKey ?: return false
        if (SharedDocuments.revision(key) == seen) return false
        markCurrent()
        val fresh = current() ?: return false
        if (fresh == value) return false
        value = fresh
        return true
    }

    private fun current(): T? = cached() ?: (shareKey?.let { SharedDocuments.unsaved(it) } ?: storage.load())?.let(::decode)?.let(::remember)

    @Suppress("UNCHECKED_CAST")
    private fun cached(): T? {
        val key = shareKey ?: return null
        return storage.decoded?.get(SharedDocuments.revision(key)) as T?
    }

    private fun remember(decoded: T): T {
        val key = shareKey
        if (key != null && decoded != null) storage.decoded?.keep(SharedDocuments.revision(key), decoded)
        return decoded
    }

    private fun markCurrent() { shareKey?.let { seen = SharedDocuments.revision(it) } }

    fun write(next: T) = update { next }

    private fun writeLocked(next: T) {
        if (storage.deferred) { queueLocked(next); return }
        val text = json.encodeToString(serializer, next)
        val onDisk = storage.saved(text)
        value = next
        shareKey?.let { SharedDocuments.keep(it, text.takeUnless { onDisk }); seen = SharedDocuments.written(it) }
    }

    private fun queueLocked(next: T) {
        val text = lazy { json.encodeToString(serializer, next) }
        value = next
        shareKey?.let { SharedDocuments.keep(it, text); seen = SharedDocuments.written(it) }
        val slot = shareKey ?: this
        if (SharedDocuments.queue(slot, SharedDocuments.Job(storage, text))) StoreWrites.submit { drain(slot) }
    }

    private fun drain(slot: Any) {
        while (true) {
            val job = lock.withLock { SharedDocuments.next(slot) } ?: return
            val onDisk = writeWithRetry(job)
            lock.withLock { if (!SharedDocuments.hasQueued(slot)) shareKey?.let { SharedDocuments.keep(it, job.text.takeUnless { onDisk }) } }
        }
    }

    private fun writeWithRetry(job: SharedDocuments.Job): Boolean {
        var last: Throwable? = null
        repeat(WRITE_TRIES) {
            try { return job.storage.saved(job.text.value).also { if (!it) StoreWrites.failed = true } } catch (e: Throwable) { last = e }
        }
        StoreWrites.failed = true
        last?.let { Diagnostics.note("save-failed", it::class.simpleName ?: "error", 0, PerfText.frames(it.stackTraceToString().lines().map { l -> l.trim() }.filter { l -> l.startsWith("at ") }.map { l -> l.removePrefix("at ") }, top = 4)) }
        return false
    }

    fun reload() {
        val key = shareKey
        if (key != null && SharedDocuments.revision(key) == seen) return
        val changed = lock.withLock {
            Diagnostics.span("lock reload $timedAs") {
                markCurrent()
                val fresh = current()
                if (fresh == null || fresh == value) false else { value = fresh; true }
            }
        }
        if (changed) notifyListeners()
    }

    private fun notifyListeners() = listenerLock.withLock { listeners.toList() }.forEach { it(value) }

    private fun decode(text: String): T? = try {
        tidy(json.decodeFromString(serializer, text))
    } catch (e: IllegalArgumentException) {
        null
    }

    private companion object {
        const val WRITE_TRIES = 3
    }
}
