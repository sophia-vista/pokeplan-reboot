package app.pokeplan.ui.plan

import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.plan.PlanDays
import app.pokeplan.ui.theme.DialogueShape

import app.pokeplan.ui.theme.PixelShape
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.datetime.minus
import androidx.compose.foundation.selection.selectable
import app.pokeplan.plan.TaskList
import app.pokeplan.plan.DayTimeline
import app.pokeplan.plan.EventRepeat
import app.pokeplan.plan.PlanEvent
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.integrations.EventMemoryDraft
import app.pokeplan.ui.integrations.peopleOfEvent
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.GlyphKey
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.PixelDurationField
import app.pokeplan.ui.screens.PixelTimeField
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.long
import app.pokeplan.ui.integrations.linkPeopleAvailable
import androidx.compose.ui.platform.LocalDensity
import app.pokeplan.ui.screens.short
import app.pokeplan.app.plan.deleteEvent
import app.pokeplan.app.plan.deleteOccurrence
import app.pokeplan.app.plan.endEventOn
import app.pokeplan.app.plan.repeatEvent
import app.pokeplan.app.plan.restoreEvents
import app.pokeplan.app.plan.setEventCompanion
import app.pokeplan.app.plan.setEventDetails
import app.pokeplan.app.plan.updateEvent

private fun timeText(allDay: Boolean, startMinute: Int, minutes: Int): String {
    if (allDay) return "All day"
    val end = (startMinute + minutes) % (24 * 60)
    return "${clock(LocalTime(startMinute / 60, startMinute % 60))} to ${clock(LocalTime(end / 60, end % 60))}"
}

internal fun daysText(first: LocalDate, last: LocalDate): String =
    if (last > first) "${first.short()} to ${last.short()}" else first.long()

private fun reminderText(minutes: Int?): String = if (minutes == null) "None" else app.pokeplan.plan.EventReminders.label(minutes)

private fun peopleText(model: AppModel, ids: List<String>): String =
    ids.mapNotNull { id -> model.linkData.people.firstOrNull { it.id == id }?.let { app.pokeplan.link.LinkRules.displayName(it) } }.joinToString(", ")

@Composable
private fun ColorLine(selected: Long?, pick: (Long) -> Unit) {
    val labelWidth = 100.dp * LocalDensity.current.fontScale
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("Colour", Modifier.width(labelWidth), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Box(Modifier.weight(1f)) { EventColors(selected, pick) }
        }
        Rule()
    }
}

private fun companionName(party: List<app.pokeplan.core.pokemon.OwnedPokemon>, id: String?): String =
    party.firstOrNull { it.id == id }?.nickname ?: "None"

@Composable
internal fun NewEventPanel(draft: Draft, change: (Draft) -> Unit, add: () -> Unit, today: LocalDate = draft.day, party: List<app.pokeplan.core.pokemon.OwnedPokemon> = emptyList(), model: AppModel? = null, startOpen: String? = null) {
    val at = LocalTime(draft.start / 60, draft.start % 60)
    var open by remember { mutableStateOf(startOpen) }
    val line: (String?) -> Unit = { open = it }
    if (model != null) app.pokeplan.ui.integrations.OpenLinkForCalendar(model)
    EventFormPage(add, canSave = draft.title.isNotBlank()) {
        EventTitleField(draft.title) { change(draft.copy(title = it)) }
        EventLine("Day", daysText(draft.day, if (draft.allDay) draft.lastDay else draft.day), open, line) {
            if (draft.allDay) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                DaySpanPicker(draft.day, draft.lastDay, today, { change(draft.movedTo(it)) }) { change(draft.copy(lastDay = it)) }
            } else PixelDateField(draft.day, today, Pixel.Tone, { it?.let { d -> change(draft.copy(day = d, lastDay = d)) } }, presets = PlanDays.presets(today), pickLabel = "Pick a day")
        }
        EventLine("Time", timeText(draft.allDay, draft.start, draft.minutes), open, line) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Segmented(listOf("At a time", "All day"), if (draft.allDay) 1 else 0) { change(draft.copy(allDay = it == 1, lastDay = draft.day)) }
                if (!draft.allDay) {
                    PixelTimeField(
                        at, { t -> t?.let { change(draft.copy(start = it.hour * 60 + it.minute).let { d -> d.copy(minutes = PlanEvent.fit(d.start, d.minutes)) }) } },
                        Pixel.Tone, label = "Starts",
                    )
                    PixelDurationField(
                        draft.minutes, { m -> m?.let { change(draft.copy(minutes = PlanEvent.fit(draft.start, it))) } }, Pixel.Tone, label = "Length",
                        presets = listOf(30, 60, 90, 120), max = 24 * 60 - draft.start, min = 1,
                    )
                }
            }
        }
        EventLine("Repeats", draft.repeat?.label ?: "Once", open, line) { RepeatPicker(draft.repeat) { change(draft.copy(repeat = it)) } }
        EventLine("Place", draft.location, open, line) {
            PixelField(draft.location, { change(draft.copy(location = it)) }, Modifier.fillMaxWidth(), label = "Location", singleLine = true)
        }
        if (model != null && (linkPeopleAvailable(model) || draft.people.isNotEmpty())) EventLine("People", peopleText(model, draft.people), open, line) {
            app.pokeplan.ui.integrations.EventPeoplePicker(model, draft.people) { change(draft.copy(people = it)) }
        }
        EventLine("Reminder", reminderText(draft.reminder), open, line) { ReminderPicker(draft.reminder) { change(draft.copy(reminder = it)) } }
        ColorLine(draft.color) { change(draft.copy(color = it)) }
        if (!draft.allDay && party.isNotEmpty()) EventLine("Companion", companionName(party, draft.companion), open, line) {
            CompanionPicker(party, draft.companion) { change(draft.copy(companion = it)) }
        }
        EventLine("Note", draft.description, open, line) {
            PixelField(
                draft.description, { change(draft.copy(description = it)) }, Modifier.fillMaxWidth(), label = "Description", minLines = 2, maxLines = 6,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EventPanel(model: AppModel, event: PlanEvent, follow: (String) -> Unit, close: () -> Unit) {
    val store = model.store
    var title by remember(PlanEvent.seriesOf(event.id)) { mutableStateOf(event.title) }
    val series = model.data.events.firstOrNull { it.id == PlanEvent.seriesOf(event.id) } ?: event
    val repeats = event.repeat != null
    var description by remember(series.id) { mutableStateOf(series.description) }
    var location by remember(series.id) { mutableStateOf(series.location) }
    var open by remember { mutableStateOf<String?>(null) }
    val line: (String?) -> Unit = { open = it }
    fun keep() {
        val live = model.data.events.firstOrNull { it.id == series.id } ?: return
        if (title.isNotBlank() && title.trim() != live.title) store.updateEvent(event.id, title = title)
        if (live.description != description.trim() || live.location != location.trim()) store.setEventDetails(series.id, description, location, live.reminderMinutes)
    }
    val latest by rememberUpdatedState(::keep)
    LaunchedEffect(title, description, location) {
        kotlinx.coroutines.delay(600)
        latest()
    }
    DisposableEffect(series.id) { onDispose { latest() } }
    val synced = model.integrationData.calendarSync.takeIf { s -> s.enabled && s.links.any { it.eventId == series.id } }
    app.pokeplan.ui.integrations.OpenLinkForCalendar(model)
    val party = model.data.player.partyOf(app.pokeplan.core.pokemon.PartyIds.PLAN)
    val people = if (model.linkReady) model.integrationData.eventPeople.firstOrNull { it.eventId == series.id }?.personIds.orEmpty()
        .filter { id -> model.linkData.people.any { it.id == id } } else emptyList()
    EventFormPage({ keep(); close() }, canSave = title.isNotBlank()) {
        SourceTag(EntrySource.EVENT, OwnEventColor, synced?.let { "kept in step with ${it.calendarName}" })
        EventTitleField(title) { title = it }
        EventLine("Day", daysText(event.day, event.endDay), open, line) {
            if (event.allDay) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                DaySpanPicker(event.day, event.endDay, store.today, { follow(store.updateEvent(event.id, day = it)) }) { follow(store.updateEvent(event.id, lastDay = it)) }
            } else PixelDateField(event.day, store.today, Pixel.Tone, { it?.let { d -> follow(store.updateEvent(event.id, day = d)) } }, presets = PlanDays.presets(store.today), pickLabel = "Pick a day")
        }
        EventLine("Time", timeText(event.allDay, event.startMinute, event.minutes), open, line) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Segmented(listOf("At a time", "All day"), if (event.allDay) 1 else 0) { follow(store.updateEvent(event.id, allDay = it == 1)) }
                if (!event.allDay) {
                    PixelTimeField(event.start, { t -> t?.let { follow(store.updateEvent(event.id, start = it)) } }, Pixel.Tone, label = "Starts")
                    PixelDurationField(
                        event.minutes, { m -> m?.let { follow(store.updateEvent(event.id, minutes = it)) } }, Pixel.Tone, label = "Length",
                        presets = listOf(30, 60, 90, 120), max = 24 * 60 - event.startMinute, min = 1,
                    )
                }
            }
        }
        EventLine("Repeats", (event.repeat?.label ?: "Once") + series.until?.takeIf { repeats }?.let { ", to ${it.short()}" }.orEmpty(), open, line) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                RepeatPicker(event.repeat) { keep(); follow(store.repeatEvent(event.id, it)) }
                if (repeats) RepeatEnd(series, event) { store.endEventOn(event.id, it) }
            }
        }
        EventLine("Place", location, open, line) {
            PixelField(location, { location = it }, Modifier.fillMaxWidth(), label = "Location", singleLine = true)
        }
        if (model.linkReady && (linkPeopleAvailable(model) || people.isNotEmpty())) EventLine("People", peopleText(model, people), open, line) {
            app.pokeplan.ui.integrations.EventPeoplePicker(model, people) { model.integrations.setPeople(series.id, it) }
        }
        EventLine("Reminder", reminderText(series.reminderMinutes), open, line) {
            ReminderPicker(series.reminderMinutes) { store.setEventDetails(series.id, description, location, it) }
        }
        ColorLine(event.color) { follow(store.updateEvent(event.id, color = it)) }
        if (!event.allDay && party.isNotEmpty()) EventLine("Companion", companionName(party, series.companionId), open, line) {
            CompanionPicker(party, series.companionId) { store.setEventCompanion(event.id, it) }
        }
        EventLine("Note", description, open, line) {
            PixelField(
                description, { description = it }, Modifier.fillMaxWidth(), label = "Description", minLines = 2, maxLines = 6,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences),
            )
        }
        Column(Modifier.padding(top = Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
            EventEnrichmentSection(model, series.id, null, EventMemoryDraft(title.ifBlank { event.title }, event.day, peopleOfEvent(model, series.id), location), showPeople = false)
        }
    }
}

internal fun deleteEventWithUndo(model: AppModel, event: PlanEvent, one: Boolean) {
    val store = model.store
    val before = model.data.events
    if (one) store.deleteOccurrence(event.id) else store.deleteEvent(event.id)
    model.offerUndo("Deleted: ${event.title}") { store.restoreEvents(before) }
}

@Composable
internal fun EventDeleteKey(model: AppModel, event: PlanEvent, close: () -> Unit) {
    var asking by remember(event.id) { mutableStateOf(false) }
    fun delete(one: Boolean) {
        close()
        deleteEventWithUndo(model, event, one)
    }
    GlyphKey("trash", "Delete event", { if (event.repeat != null) asking = true else delete(false) })
    if (asking) NavSheet("Delete event", { asking = false }) {
        PixelButton("Delete this one", { delete(true) }, Modifier.fillMaxWidth(), Pixel.Red, compact = true)
        PixelButton("Delete all", { delete(false) }, Modifier.fillMaxWidth(), Pixel.Red, compact = true)
    }
}

@Composable
private fun ReminderPicker(minutes: Int?, pick: (Int?) -> Unit) {
    val options = listOf<Int?>(null) + app.pokeplan.plan.EventReminders.PRESETS + listOfNotNull(minutes?.takeIf { it !in app.pokeplan.plan.EventReminders.PRESETS })
    PixelChoice(options, minutes, { if (it == null) "None" else app.pokeplan.plan.EventReminders.label(it) }, pick, label = "Reminder")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RepeatPicker(selected: EventRepeat?, pick: (EventRepeat?) -> Unit) {
    PixelChoice(listOf<EventRepeat?>(null) + EventRepeat.entries, selected, { it?.label ?: "Once" }, pick, label = "Repeats")
}

private const val END_AFTER = 10

@Composable
private fun RepeatEnd(series: PlanEvent, shown: PlanEvent, set: (LocalDate?) -> Unit) {
    val until = series.until
    val open = series.copy(until = null)
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (until == null) {
            Text("Never ends.", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            PixelButton("Set an end", {
                set(open.startDates(shown.day, shown.day.plus(DatePeriod(years = 20))).filter { it >= shown.day }.take(END_AFTER).lastOrNull())
            }, color = Pixel.InkSoft, compact = true)
            return@Row
        }
        val times = series.startDates(series.day, until).size
        Text("Ends ${until.short()}, $times in all.", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        val earlier = series.startDates(shown.day, until.minus(DatePeriod(days = 1))).lastOrNull { it >= shown.day }
        val later = open.startDates(until.plus(DatePeriod(days = 1)), until.plus(DatePeriod(years = 2))).firstOrNull { it > until }
        ArrowButton("‹", "End one earlier", enabled = earlier != null) { set(earlier) }
        ArrowButton("›", "End one later", enabled = later != null) { set(later) }
        PixelButton("Never", { set(null) }, color = Pixel.InkSoft, compact = true)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventColors(selected: Long?, pick: (Long) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        TaskList.COLORS.forEachIndexed { i, c ->
            val on = c == (selected ?: TaskList.COLORS[4])
            Box(
                Modifier.size(Spacing.Target).clip(DialogueShape).selectable(on, role = Role.RadioButton) { pick(c) }
                    .semantics { contentDescription = taskColorNames[i] },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(26.dp).background(Color(c), DialogueShape).border(if (on) 3.dp else 0.dp, if (on) Pixel.Ink else Color.Transparent, DialogueShape))
            }
        }
    }
}

@Composable
internal fun DaySpanPicker(first: LocalDate, last: LocalDate, today: LocalDate, setFirst: (LocalDate) -> Unit, setLast: (LocalDate) -> Unit) {
    FieldLabel("Starts")
    PixelDateField(first, today, Pixel.Tone, { it?.let(setFirst) }, presets = PlanDays.presets(today), pickLabel = "Pick a day")
    FieldLabel("Ends")
    PixelDateField(last, today, Pixel.Tone, { it?.let(setLast) }, presets = emptyList(), min = first)
}

@Composable
internal fun CompanionPicker(party: List<app.pokeplan.core.pokemon.OwnedPokemon>, chosen: String?, onChange: (String?) -> Unit) {
    if (party.isEmpty()) return
    PixelDropdown(
        listOf<String?>(null) + party.map { it.id }, chosen?.takeIf { id -> party.any { it.id == id } },
        { id -> party.firstOrNull { it.id == id }?.nickname ?: "None" }, onChange, Modifier.fillMaxWidth(), label = "Companion",
    )
}
