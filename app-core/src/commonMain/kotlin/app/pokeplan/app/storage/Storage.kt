package app.pokeplan.app.storage

interface Storage {
    fun load(): String?
    fun save(text: String)

    fun saved(text: String): Boolean { save(text); return true }

    fun keepAside(text: String)

    fun loadBackup(): String? = null

    val shareKey: Any? get() = null

    /** True when a write may finish a moment after the call returns (see [StoreWrites]); false writes before it shows. */
    val deferred: Boolean get() = false

    /** The bytes of a LINK photo kept as a file outside the document (`MODULES/LINK.md` 3.3A); null for a store that keeps photos inline. */
    fun photo(id: String): ByteArray? = null

    /** Removes photo files not in [keep] that are at least [graceMillis] old; a store with no photo files does nothing. */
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
