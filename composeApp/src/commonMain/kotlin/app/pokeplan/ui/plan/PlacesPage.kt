package app.pokeplan.ui.plan

import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.screens.SwipeRow
import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.saved
import app.pokeplan.ui.screens.kept
import app.pokeplan.ui.screens.formDraft
import app.pokeplan.ui.screens.UpTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import app.pokeplan.app.platform.Fix
import app.pokeplan.kit.plural
import app.pokeplan.plan.Place
import app.pokeplan.plan.PlaceSize
import app.pokeplan.plan.PlacesData
import app.pokeplan.plan.Task
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing

@Composable
private fun PlaceRow(name: String, detail: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().rowTap(null, onClick = onClick).padding(vertical = Spacing.M)) {
        Text(name, style = MaterialTheme.typography.bodyLarge)
        if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
    Rule()
}

private fun AppModel.about(place: Place): String {
    val marks = placesData.marks.filter { it.placeId == place.id }.mapNotNull { m ->
        val tracker = data.trackers.firstOrNull { it.id == m.trackerId } ?: return@mapNotNull null
        tracker.states.firstOrNull { it.id == m.stateId }?.let { "Marks ${it.word} in ${tracker.name}" }
    }
    val reminders = placesData.reminders.count { it.placeId == place.id }
    return (listOf(place.size.label) + marks + listOfNotNull(reminders.takeIf { it > 0 }?.let { plural(it, "reminder") })).joinToString(". ")
}

@Composable
internal fun PlacesPage(model: AppModel, open: String?, show: (String?) -> Unit) {
    LaunchedEffect(Unit) { model.openPlaces() }
    val place = open?.let { model.placesData.place(it) }
    if (open != null) UpTo { show(null) }
    if (open == NEW_PLACE) return NewPlace(model) { show(null) }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.Page), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (place != null) PlaceDetail(model, place) { show(null) }
            else {
                model.placesData.places.forEach { p ->
                    androidx.compose.runtime.key(p.id) {
                        SwipeRow({ deletePlace(model, p) }, "Delete place", model.stillMotion()) { PlaceRow(p.name, model.about(p)) { show(p.id) } }
                    }
                }
                Text(
                    if (model.placeServices?.available == false) "This phone has no Google services, so places cannot be noticed."
                    else if (model.placesData.places.isNotEmpty() && model.placeServices?.watching() == false) "Nothing is noticed until Location is set to Allow all the time. Open a place to allow it."
                    else "Only these places are kept. No route and no history.",
                    Modifier.padding(top = Spacing.M), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                )
            }
        }
        if (place == null && model.placesData.places.size < PlacesData.MAX_PLACES) Foot("Add this place", true) { show(NEW_PLACE) }
    }
}

@Composable
private fun Foot(words: String, enabled: Boolean, onClick: () -> Unit) =
    PixelButton(words, onClick, Modifier.fillMaxWidth().padding(Spacing.L), ModuleAccent.PLAN.accent, enabled = enabled)

internal const val NEW_PLACE = "new"

@Composable
private fun Sizes(chosen: PlaceSize, choose: (PlaceSize) -> Unit) {
    Text("Size", style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PlaceSize.entries.forEach { s -> PixelButton(s.label, { choose(s) }, Modifier.weight(1f), if (s == chosen) ModuleAccent.PLAN.accent else Pixel.InkSoft, compact = true) }
    }
}

@Composable
private fun NewPlace(model: AppModel, done: () -> Unit) {
    val draft = model.formDraft("plan:place")
    var name by draft.saved("name") { mutableStateOf("") }
    var size by draft.kept("size") { mutableStateOf(PlaceSize.MEDIUM) }
    var fix by remember { mutableStateOf<Fix?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }
    var tries by remember { mutableStateOf(0) }
    LaunchedEffect(tries) {
        problem = null
        val feed = model.services.location
        if (feed == null) problem = "This phone has no location service."
        else feed.fix { found, why -> fix = found; problem = why }
    }
    Column(Modifier.fillMaxSize()) {
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.Page), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
    PixelField(name, { name = it.take(PlacesData.MAX_NAME) }, Modifier.fillMaxWidth().padding(top = Spacing.M), placeholder = "Name", singleLine = true)
    Text(fix?.let { "Where you are now, within ${it.accuracyMeters.toInt()} m" } ?: problem ?: "Finding where you are", style = MaterialTheme.typography.bodyLarge)
    if (problem != null) PixelButton("Try again", { tries++ }, color = Pixel.InkSoft, compact = true)
    Sizes(size) { size = it }
    Text("To notice you arriving while the app is closed, Android needs Location set to Allow all the time.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
    Foot("Save", fix != null && name.isNotBlank()) {
        val at = fix ?: return@Foot
        model.changePlaces { it.with(Place(model.newNoteId(), name, at.latitude, at.longitude, size)) }
        model.placeServices?.ask { ok -> if (ok) model.placeServices?.watch(model.placesData.places) }
        draft.drop()
        done()
    }
    }
}

private fun deletePlace(model: AppModel, place: Place) {
    val before = model.placesData
    val at = before.places.indexOfFirst { it.id == place.id }
    model.changePlaces { it.without(place.id) }
    model.offerUndo("Deleted: ${place.name}") {
        model.changePlaces { now ->
            if (now.place(place.id) != null) now else now.copy(
                places = now.places.toMutableList().apply { add(at.coerceIn(0, size), before.places[at]) },
                marks = now.marks + before.marks.filter { it.placeId == place.id },
                reminders = now.reminders + before.reminders.filter { r -> r.placeId == place.id && now.reminders.none { it.taskId == r.taskId && it.arrive == r.arrive } },
            )
        }
    }
}

@Composable
private fun PlaceDetail(model: AppModel, place: Place, done: () -> Unit) {
    Text(place.name, Modifier.padding(top = Spacing.M), style = MaterialTheme.typography.titleMedium)
    Sizes(place.size) { size -> model.changePlaces { it.with(place.copy(size = size)) } }
    model.data.trackers.forEach { tracker ->
        Text("Arriving marks, in ${tracker.name}", style = MaterialTheme.typography.titleSmall)
        val chosen = model.placesData.marks.firstOrNull { it.placeId == place.id && it.trackerId == tracker.id }?.stateId
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            (listOf<Pair<String?, String>>(null to "Nothing") + tracker.states.map { it.id to it.word }).forEach { (id, word) ->
                PixelButton(word, { model.changePlaces { it.marking(place.id, tracker.id, id) } }, Modifier.weight(1f), if (id == chosen) ModuleAccent.PLAN.accent else Pixel.InkSoft, compact = true)
            }
        }
    }
    if (model.placeServices?.watching() == false) PixelButton("Allow all the time", { model.placeServices?.ask { ok -> if (ok) model.placeServices?.watch(model.placesData.places) } }, Modifier.fillMaxWidth(), Pixel.InkSoft)
    PixelButton("Delete", {
        deletePlace(model, place)
        done()
    }, Modifier.fillMaxWidth(), Pixel.InkSoft)
}

@Composable
internal fun PlaceReminderLines(model: AppModel, task: Task) {
    LaunchedEffect(Unit) { model.openPlaces() }
    var choosing by remember(task.id) { mutableStateOf<Boolean?>(null) }
    if (model.placesData.places.isEmpty()) {
        Text("To be reminded at a place, save one first in Events, Places.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        return
    }
    Column(Modifier.fillMaxWidth()) {
        listOf(true to "When I arrive", false to "When I leave").forEach { (arrive, words) ->
            PlaceRow(words, model.placesData.reminder(task.id, arrive)?.name ?: "Not set") { choosing = arrive }
        }
    }
    choosing?.let { arrive ->
        NavSheet(if (arrive) "When I arrive" else "When I leave", { choosing = null }) {
            Column {
                (listOf<Pair<String?, String>>(null to "Not set") + model.placesData.places.map { it.id to it.name }).forEach { (id, name) ->
                    PlaceRow(name, "") {
                        model.changePlaces { it.reminding(task.id, arrive, id) }
                        if (id != null && model.placeServices?.watching() == false) model.placeServices?.ask { ok -> if (ok) model.placeServices?.watch(model.placesData.places) }
                        choosing = null
                    }
                }
            }
        }
    }
}
