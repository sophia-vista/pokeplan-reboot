package app.pokeplan.data

object RetiredBaseRecords {
    private val FIELDS = listOf("references", "projects")

    fun erase(store: DataStore, backups: LiveBackup, nowMillis: Long): Boolean {
        if (!store.baseTables.isActive()) return false
        val held = FIELDS.filter { store.baseTables.readKind(it) != "[]" }
        if (held.isEmpty()) return false
        backups.take(store.live, nowMillis) ?: return false
        held.forEach { store.baseTables.erase(it) }
        return true
    }
}
