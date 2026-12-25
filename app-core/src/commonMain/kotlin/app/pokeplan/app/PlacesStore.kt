package app.pokeplan.app

import app.pokeplan.app.storage.Storage
import app.pokeplan.plan.PlacesData
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import app.pokeplan.app.plan.markPlaced

class PlacesStore(private val storage: Storage) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun read(): PlacesData = storage.load()?.let { json.decodeFromString(PlacesData.serializer(), it) } ?: PlacesData()

    fun change(to: (PlacesData) -> PlacesData): PlacesData {
        val old = read()
        val new = to(old)
        if (new != old) storage.save(json.encodeToString(PlacesData.serializer(), new))
        return new
    }

    fun noticed(placeId: String, arrive: Boolean, day: LocalDate, world: GameStore): List<Pair<String, String>> {
        val data = read()
        val place = data.place(placeId) ?: return emptyList()
        if (arrive) data.marks.filter { it.placeId == placeId }.forEach { world.markPlaced(it.trackerId, day, it.stateId) }
        var due = emptyList<String>()
        change { d -> d.fired(placeId, arrive).also { due = it.second }.first }
        return due.mapNotNull { id -> world.data.tasks.firstOrNull { it.id == id && it.state == app.pokeplan.plan.TaskState.OPEN && it.deletedAtMillis == null } }
            .map { it.title to (if (arrive) "You arrived at ${place.name}" else "You left ${place.name}") }
    }
}
