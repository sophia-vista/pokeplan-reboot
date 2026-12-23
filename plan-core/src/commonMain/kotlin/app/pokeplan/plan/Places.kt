package app.pokeplan.plan

import kotlinx.serialization.Serializable

@Serializable
enum class PlaceSize(val label: String, val metres: Int) { SMALL("Small", 150), MEDIUM("Medium", 300), LARGE("Large", 800) }

@Serializable
data class Place(val id: String, val name: String, val latitude: Double, val longitude: Double, val size: PlaceSize = PlaceSize.MEDIUM)

@Serializable
data class PlaceMark(val placeId: String, val trackerId: String, val stateId: String)

@Serializable
data class PlaceReminder(val taskId: String, val placeId: String, val arrive: Boolean = true)

@Serializable
data class PlacesData(val places: List<Place> = emptyList(), val marks: List<PlaceMark> = emptyList(), val reminders: List<PlaceReminder> = emptyList()) {
    companion object {
        const val MAX_PLACES = 20
        const val MAX_NAME = 40
    }

    fun place(id: String) = places.firstOrNull { it.id == id }

    fun with(place: Place): PlacesData {
        val kept = place.copy(name = place.name.trim().take(MAX_NAME))
        return when {
            kept.name.isEmpty() -> this
            places.any { it.id == kept.id } -> copy(places = places.map { if (it.id == kept.id) kept else it })
            places.size >= MAX_PLACES -> this
            else -> copy(places = places + kept)
        }
    }

    fun without(id: String) = PlacesData(places.filterNot { it.id == id }, marks.filterNot { it.placeId == id }, reminders.filterNot { it.placeId == id })

    fun marking(placeId: String, trackerId: String, stateId: String?) = copy(
        marks = marks.filterNot { it.placeId == placeId && it.trackerId == trackerId } + listOfNotNull(stateId?.let { PlaceMark(placeId, trackerId, it) }),
    )

    fun reminding(taskId: String, arrive: Boolean, placeId: String?) = copy(
        reminders = reminders.filterNot { it.taskId == taskId && it.arrive == arrive } + listOfNotNull(placeId?.let { PlaceReminder(taskId, it, arrive) }),
    )

    fun reminder(taskId: String, arrive: Boolean): Place? = reminders.firstOrNull { it.taskId == taskId && it.arrive == arrive }?.let { place(it.placeId) }

    fun fired(placeId: String, arrive: Boolean): Pair<PlacesData, List<String>> {
        val due = reminders.filter { it.placeId == placeId && it.arrive == arrive }
        return copy(reminders = reminders - due.toSet()) to due.map { it.taskId }
    }
}
