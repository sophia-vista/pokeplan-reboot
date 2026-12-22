package app.pokeplan.data

/**
 * Home projects and home notes left BASE (REP-199). Their rows are erased only after a backup that holds them has been written,
 * so a failed backup (no key, no room) deletes nothing and the next start tries again. A restored old backup is cleaned the same way.
 */
object RetiredBaseRecords {
    private val FIELDS = listOf("references", "projects")

    /** True when rows were erased. */
    fun erase(store: DataStore, backups: LiveBackup, nowMillis: Long): Boolean {
        if (!store.baseTables.isActive()) return false
        val held = FIELDS.filter { store.baseTables.readKind(it) != "[]" }
        if (held.isEmpty()) return false
        backups.take(store.live, nowMillis) ?: return false
        held.forEach { store.baseTables.erase(it) }
        return true
    }
}
