package app.pokeplan.ui.plan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import app.pokeplan.integrations.EventKeys
import app.pokeplan.integrations.ProviderEdit
import app.pokeplan.integrations.ProviderFields
import app.pokeplan.integrations.ProviderRow
import app.pokeplan.integrations.SourceSnapshot
import app.pokeplan.plan.CalendarEvent
import app.pokeplan.plan.PlanDays
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.integrations.EventMemoryDraft
import app.pokeplan.ui.FeedbackKind
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.PixelDurationField
import app.pokeplan.ui.screens.PixelTimeField
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.screens.FormHeadline
import androidx.compose.foundation.layout.padding
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

private enum class Scope(val label: String) { THIS("Only this event"), ALL("All events in the series") }

/**
 * An event from a phone calendar (PLAN 8.1B, 8.4, 8.5). It always shows where it comes from and what the calendar says, drawn as
 * read-only imported information, and "Your additions" below it. When the event is in the ONE calendar chosen for the sync it can
 * also be edited or deleted, and a repeating event asks whether the change is for one occurrence or the whole series; every other
 * calendar stays read-only.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DeviceEventPanel(model: AppModel, event: CalendarEvent, asking: MutableState<Boolean> = remember(event.id) { mutableStateOf(false) }, close: () -> Unit) {
    val sync = model.planSync
    val zone = remember { TimeZone.currentSystemDefault() }
    val providerId = event.id.substringBefore('@').toLongOrNull()
    val originalStart = event.id.substringAfter('@', "").toLongOrNull()
    val calendars = deviceCalendars(model)
    val calendar = remember(calendars, event.calendarId) { calendars?.firstOrNull { it.id == event.calendarId } }
    val source = if (calendar?.google == true) EntrySource.GOOGLE else EntrySource.PHONE
    val editable = providerId != null && sync?.canEdit(event.calendarId, providerId) == true
    val foreground = rememberInForeground()
    var loaded by remember(event.id, event.calendarId) { mutableStateOf<Pair<Int, ProviderRow?>?>(null) }
    LaunchedEffect(event.id, event.calendarId, model.calendarRevision, editable, foreground) {
        if (!foreground || !editable || sync == null || providerId == null) return@LaunchedEffect
        val revision = model.calendarRevision
        val found = withContext(Dispatchers.Default) { sync.open(event.calendarId, providerId) }
        if (model.calendarRevision == revision && sync.canEdit(event.calendarId, providerId)) loaded = revision to found
    }
    val row = loaded?.takeIf { it.first == model.calendarRevision }?.second
    val key = EventKeys.ofDeviceEvent(event.calendarId, event.id)
    val snapshot = SourceSnapshot(event.shownTitle, event.start.date.toString(), calendar?.name.orEmpty())
    val scope = rememberCoroutineScope()
    val today = model.store.today
    var which by remember(event.id) { mutableStateOf<Scope?>(null) }
    val live = row?.takeIf { editable }
    val repeating = live != null && ProviderEdit.repeats(live.event)
    val scopeChosen = which ?: if (repeating) Scope.THIS else Scope.ALL
    val start = remember(event.id, scopeChosen, live) { live?.let { fieldsFor(event, it, scopeChosen, zone) } }
    var fields by remember(event.id, scopeChosen, live) { mutableStateOf(start) }
    var confirming by asking
    var open by remember(event.id) { mutableStateOf<String?>(null) }
    val line: (String?) -> Unit = { open = it }
    val save: (() -> Unit)? = if (live == null || fields == null) null else {
        {
            val v = fields!!
            scope.launch {
                val ok = withContext(Dispatchers.Default) { save(sync!!, event, live, v, scopeChosen, repeating, originalStart, zone) }
                if (ok) { model.calendarChanged(); model.say("Saved to your calendar"); close() }
                else model.say("Couldn't save to your calendar. Check the calendar is switched on in Settings and try again.", FeedbackKind.ERROR)
            }
        }
    }
    EventFormPage(save, canSave = fields?.title?.isNotBlank() == true && !confirming, saveLabel = "Save to your calendar") {
        SourceTag(source, eventColor(event), calendar?.name)
        val v = fields
        if (live != null) {
            if (repeating) PixelChoice(Scope.entries.toList(), scopeChosen, { it?.label ?: "" }, { s -> if (s != null) which = s }, Modifier.padding(top = Spacing.M), label = "Change")
            if (v == null) {
                FormHeadline(event.shownTitle)
                Text("This event can't be edited here.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            } else {
                EventTitleField(v.title) { fields = v.copy(title = it) }
                val dayEditable = !repeating || scopeChosen == Scope.THIS
                if (dayEditable) EventLine("Day", daysText(v.day, if (v.allDay) v.last else v.day), open, line) {
                    if (v.allDay) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        DaySpanPicker(v.day, v.last, today, { d -> fields = v.copy(day = d, last = maxOf(v.last, d)) }) { l -> fields = v.copy(last = l) }
                    } else PixelDateField(v.day, today, Pixel.Tone, { it?.let { d -> fields = v.copy(day = d) } }, presets = PlanDays.presets(today), pickLabel = "Pick a day")
                }
                if (!v.allDay) {
                    val end = (v.start.hour * 60 + v.start.minute + v.minutes) % (24 * 60)
                    EventLine("Time", "${clock(v.start)} to ${clock(LocalTime(end / 60, end % 60))}", open, line) {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            PixelTimeField(v.start, { t -> t?.let { fields = v.copy(start = it) } }, Pixel.Tone, label = "Starts")
                            PixelDurationField(
                                v.minutes, { m -> m?.let { fields = v.copy(minutes = it) } }, Pixel.Tone, label = "Length",
                                presets = listOf(30, 60, 90, 120), min = 1,
                            )
                        }
                    }
                }
                EventLine("Place", v.location, open, line) {
                    PixelField(v.location, { fields = v.copy(location = it) }, Modifier.fillMaxWidth(), label = "Location", singleLine = true)
                }
                EventLine("Note", v.description, open, line) {
                    PixelField(
                        v.description, { fields = v.copy(description = it) }, Modifier.fillMaxWidth(), label = "Description", minLines = 2, maxLines = 6,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )
                }
            }
        } else {
            // Imported information: what the calendar says, with no edit control.
            Column(Modifier.padding(top = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                FormHeadline(event.shownTitle)
                Text(whenText(event), style = MaterialTheme.typography.bodyLarge)
                if (event.location.isNotBlank() && !event.private) Text(event.location, style = MaterialTheme.typography.bodyLarge)
                if (event.description.isNotBlank() && !event.private) Text(event.description, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 12)
                if (!editable) Text("Read-only here", style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft)
            }
        }
        Column(Modifier.padding(top = Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
            if (key != null) EventEnrichmentSection(model, key, snapshot, EventMemoryDraft(event.shownTitle, event.start.date, if (model.linkReady) model.integrations.peopleOf(key) else emptyList(), if (event.private) "" else event.location))
        }
    }
    if (confirming && live != null && fields != null) NavSheet("Delete event", { confirming = false }) {
        Text(
            "Delete " + (if (repeating) (if (scopeChosen == Scope.THIS) "this event" else "every event in the series") else "this event") + " from your calendar?",
            style = MaterialTheme.typography.bodyLarge,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Delete", {
                scope.launch {
                    val ok = withContext(Dispatchers.Default) {
                        if (repeating && scopeChosen == Scope.THIS && originalStart != null) sync!!.deleteOccurrence(event.calendarId, providerId!!, originalStart)
                        else sync!!.deleteEvent(event.calendarId, providerId!!)
                    }
                    if (ok) { model.calendarChanged(); model.say("Deleted from your calendar"); close() }
                    else { confirming = false; model.say("Couldn't delete it from your calendar. Try again in a moment.", FeedbackKind.ERROR) }
                }
            }, color = Pixel.Red, compact = true)
            PixelButton("Keep", { confirming = false }, color = Pixel.InkSoft, compact = true)
        }
    }
}

private fun whenText(e: CalendarEvent): String =
    if (e.allDay) e.start.date.short() + if (e.lastDay > e.start.date) " to ${e.lastDay.short()}" else ""
    else "${e.start.date.short()} ${clock(e.start.time)} to ${clock(e.end.time)}"

/** The editor's starting fields: one occurrence takes what the Calendar shows, the whole series what the provider holds. */
private fun fieldsFor(event: CalendarEvent, row: ProviderRow, scope: Scope, zone: TimeZone): ProviderFields? {
    val held = ProviderEdit.fields(row.event, zone) ?: return null
    if (scope == Scope.ALL) return held
    val minutes = if (event.allDay) 24 * 60 else ((event.end.toInstant(zone).toEpochMilliseconds() - event.start.toInstant(zone).toEpochMilliseconds()) / 60_000L).toInt().coerceAtLeast(1)
    return held.copy(
        allDay = event.allDay, day = event.start.date, last = event.lastDay, start = if (event.allDay) LocalTime(0, 0) else event.start.time, minutes = minutes,
    )
}

private fun kotlinx.datetime.LocalDateTime.toInstant(zone: TimeZone) = with(zone) { this@toInstant.toInstant() }

private fun save(
    sync: app.pokeplan.app.integrations.PlanCalendarSync, event: CalendarEvent, row: ProviderRow, f: ProviderFields, scope: Scope,
    repeating: Boolean, originalStart: Long?, zone: TimeZone,
): Boolean {
    val providerId = row.id
    return when {
        !repeating || scope == Scope.ALL -> sync.saveEvent(event.calendarId, providerId, ProviderEdit.series(row.event, f, zone))
        originalStart != null -> sync.saveOccurrence(event.calendarId, providerId, originalStart, ProviderEdit.occurrence(row.event, f, zone))
        else -> false
    }
}
