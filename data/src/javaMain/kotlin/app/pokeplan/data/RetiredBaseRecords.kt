package app.pokeplan.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

object RetiredBaseRecords {
    private val FIELDS = listOf("references", "projects", "room")
    private const val DECORATIONS = "decorations"

    fun erase(store: DataStore, backups: LiveBackup, nowMillis: Long): Boolean {
        val held = if (!store.baseTables.isActive()) emptyList() else FIELDS.filter { store.baseTables.readKind(it) != "[]" }
        val save = store.live.read(LiveDocuments.SAVE)?.let { Json.parseToJsonElement(it) as? JsonObject }
        val decorated = (save?.get(DECORATIONS) as? JsonArray)?.isNotEmpty() == true
        if (held.isEmpty() && !decorated) return false
        backups.take(store.live, nowMillis) ?: return false
        held.forEach { store.baseTables.erase(it) }
        if (save != null && decorated) store.live.write(LiveDocuments.SAVE, JsonObject(save - DECORATIONS).toString(), nowMillis)
        return true
    }
}
