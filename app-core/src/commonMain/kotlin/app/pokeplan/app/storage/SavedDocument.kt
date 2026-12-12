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
    private val shareKey = storage.shareKey

    private var seen = 0L

    @Volatile
    var value: T = lock.withLock { open(empty).also { markCurrent() } }
        private set

    private val listeners = mutableListOf<(T) -> Unit>()

    private fun open(empty: () -> T): T {
        shareKey?.let { SharedDocuments.unsaved(it) }?.let(::decode)?.let { return it }
        val text = storage.load() ?: return empty()
        decode(text)?.let { return it }
        storage.keepAside(text)
        val backup = storage.loadBackup() ?: return empty()
        val restored = decode(backup) ?: return empty()
        storage.save(backup)
        return restored
    }

    fun observe(listener: (T) -> Unit): () -> Unit {
        lock.withLock { listeners += listener }
        return { lock.withLock { listeners -= listener } }
    }

    fun update(change: (T) -> T) {
        lock.withLock {
            catchUpLocked()
            writeLocked(change(value))
        }
        notifyListeners()
    }

    /**
     * Catches up with what another store in this process wrote. Called by the screen's tick on the main thread twice a
     * second, so it never waits: with nothing new it takes no lock at all, and while another thread holds the store lock
     * (a module opening, a widget loading the save, a restore) it skips this tick and the next one tries again. A
     * diagnostics report (12 December 2026, 0.376.0) showed 1 to 4 s freezes from this tick waiting on the lock.
     */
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

    private fun current(): T? = (shareKey?.let { SharedDocuments.unsaved(it) } ?: storage.load())?.let(::decode)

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
        // Anything else in this process that opens the document reads this text until it is on disk.
        shareKey?.let { SharedDocuments.keep(it, text); seen = SharedDocuments.written(it) }
        val slot = shareKey ?: this
        if (SharedDocuments.queue(slot, SharedDocuments.Job(storage, text))) StoreWrites.submit { drain(slot) }
    }

    /** Runs on the writer thread: writes the slot's newest text, again while newer ones keep arriving; the ones in between are coalesced. */
    private fun drain(slot: Any) {
        while (true) {
            val job = lock.withLock { SharedDocuments.next(slot) } ?: return
            val onDisk = writeWithRetry(job)
            lock.withLock { if (!SharedDocuments.hasQueued(slot)) shareKey?.let { SharedDocuments.keep(it, job.text.takeUnless { onDisk }) } }
        }
    }

    /**
     * A write that throws (an out-of-memory while encoding a big document, a database error) is tried again, because
     * the screen already shows the change and a lost write only shows after a restart or an update. A failure that
     * stays is put in the diagnostics report (the kind and where, never the content) and raises [StoreWrites.failed].
     */
    private fun writeWithRetry(job: SharedDocuments.Job): Boolean {
        var last: Throwable? = null
        repeat(WRITE_TRIES) {
            try { return job.storage.saved(job.text.value) } catch (e: Throwable) { last = e }
        }
        StoreWrites.failed = true
        last?.let { Diagnostics.note("save-failed", it::class.simpleName ?: "error", 0, PerfText.frames(it.stackTraceToString().lines().map { l -> l.trim() }.filter { l -> l.startsWith("at ") }.map { l -> l.removePrefix("at ") }, top = 4)) }
        return false
    }

    fun reload() {
        // Nothing another store in this process wrote: skip the whole read and deep comparison. This is what a resume does
        // for six documents, and almost every resume has nothing new in them.
        val key = shareKey
        if (key != null && SharedDocuments.revision(key) == seen) return
        val changed = lock.withLock {
            markCurrent()
            val fresh = current()
            if (fresh == null || fresh == value) false else { value = fresh; true }
        }
        if (changed) notifyListeners()
    }

    private fun notifyListeners() = lock.withLock { listeners.toList() }.forEach { it(value) }

    private fun decode(text: String): T? = try {
        tidy(json.decodeFromString(serializer, text))
    } catch (e: IllegalArgumentException) {
        null
    }

    private companion object {
        const val WRITE_TRIES = 3
    }
}
