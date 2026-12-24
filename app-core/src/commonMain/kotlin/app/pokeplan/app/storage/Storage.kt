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
