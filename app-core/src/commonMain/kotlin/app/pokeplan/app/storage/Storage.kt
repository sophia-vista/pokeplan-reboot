package app.pokeplan.app.storage

import kotlin.concurrent.Volatile

interface Storage {
    fun load(): String?
    fun save(text: String)

    fun saved(text: String): Boolean { save(text); return true }

    fun keepAside(text: String)

    fun loadBackup(): String? = null

    val shareKey: Any? get() = null
    val decoded: DecodedCache? get() = null

    val deferred: Boolean get() = false

    fun photo(id: String): ByteArray? = null

    fun sweepPhotos(keep: Set<String>, graceMillis: Long) {}

    val locked: Boolean get() = false
}

class GuardedStorage(private val inner: Storage, private val readable: () -> Boolean) : Storage {
    @Volatile private var refused = false
    private val held: Storage by lazy { if (readable()) inner else MemoryStorage().also { refused = true } }

    override val locked: Boolean get() = refused
    override val shareKey: Any? get() = held.shareKey
    override val decoded: DecodedCache? get() = held.decoded
    override val deferred: Boolean get() = held.deferred
    override fun load(): String? = held.load()
    override fun save(text: String) = held.save(text)
    override fun saved(text: String): Boolean = held.saved(text)
    override fun keepAside(text: String) = held.keepAside(text)
    override fun loadBackup(): String? = held.loadBackup()
    override fun photo(id: String): ByteArray? = held.photo(id)
    override fun sweepPhotos(keep: Set<String>, graceMillis: Long) = held.sweepPhotos(keep, graceMillis)
}

class MemoryStorage(var text: String? = null, override val shareKey: Any? = null) : Storage {
    var keptAside: String? = null
        private set

    var backup: String? = null

    override fun load(): String? = text
    var full = false

    override fun save(text: String) {
        if (!full) this.text = text
    }
    override fun saved(text: String): Boolean { save(text); return !full }
    override fun keepAside(text: String) {
        keptAside = text
    }
    override fun loadBackup(): String? = backup
}

fun interface Clock {
    fun nowMillis(): Long
}

class DecodedCache {
    @Volatile private var held: Pair<Long, Any>? = null

    internal fun get(at: Long): Any? = held?.takeIf { it.first == at }?.second

    internal fun keep(at: Long, decoded: Any) { held = at to decoded }

    fun clear() { held = null }
}
