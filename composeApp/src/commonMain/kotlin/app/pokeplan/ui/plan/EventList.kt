package app.pokeplan.ui.plan

import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.screens.SwipeRow
import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.screens.Rule
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.integrations.AgendaInPlan
import app.pokeplan.integrations.LinkInPlan
import app.pokeplan.plan.CalendarEvent
import app.pokeplan.plan.DayTimeline
import app.pokeplan.plan.DeviceCalendar
import app.pokeplan.plan.Task
import app.pokeplan.plan.isDevice
import app.pokeplan.plan.isOpenable
import app.pokeplan.plan.isOwn
import app.pokeplan.plan.Countdown
import app.pokeplan.plan.Countdowns
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.screens.dayMonth
import app.pokeplan.ui.screens.dayNames
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.focusRing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

enum class EventsView(val label: String) { LIST("List"), DAY("Day"), WEEK("Week"), MONTH("Month") }

internal const val LIST_STEP_DAYS = 60

internal fun sourceOf(e: CalendarEvent, google: Set<Long>): EntrySource = when {
    e.isOwn -> EntrySource.EVENT
    e.isDevice -> if (e.calendarId in google) EntrySource.GOOGLE else EntrySource.PHONE
    e.calendarId == LinkInPlan.CALENDAR_ID -> EntrySource.LINK
    e.calendarId == AgendaInPlan.MINT_CALENDAR_ID -> EntrySource.BILL
    e.calendarId == AgendaInPlan.BASE_CALENDAR_ID -> EntrySource.CHORE
    else -> EntrySource.PHONE
}

@Composable
internal fun deviceCalendars(model: AppModel): List<DeviceCalendar>? {
    val source = model.calendars
    val revision = model.calendarRevision
    val foreground = rememberInForeground()
    var loaded by remember(source) { mutableStateOf<Pair<Int, List<DeviceCalendar>>?>(null) }
    LaunchedEffect(source, revision, foreground) {
        if (source == null || !foreground) return@LaunchedEffect
        val calendars = withContext(Dispatchers.Default) { source.calendars() }
        if (model.calendars == source && model.calendarRevision == revision) loaded = revision to calendars
    }
    return loaded?.takeIf { it.first == revision && source != null }?.second
}

@Composable
internal fun googleCalendars(model: AppModel): Set<Long> =
    deviceCalendars(model)?.filter { it.google }?.map { it.id }?.toSet().orEmpty()

internal class AgendaEntry(
    val key: String, val day: LocalDate, val rank: Int, val title: String, val detail: String, val color: Color,
    val taskId: String? = null, val eventId: String? = null,
)

private const val ALL_DAY_RANK = -1
private const val NO_TIME_RANK = 24 * 60

internal fun eventDetail(e: CalendarEvent, day: LocalDate, source: EntrySource): String {
    val time = when {
        e.allDay -> if (e.lastDay > day) "All day, to ${e.lastDay.short()}" else "All day"
        e.start.date < day -> if (e.end.date > day) "All day, to ${e.end.date.short()}" else "Until ${clock(e.end.time)}"
        e.end.date > e.start.date && !(e.end.time == LocalTime(0, 0) && e.end.date == e.start.date.plus(DatePeriod(days = 1))) ->
            "${clock(e.start.time)} to ${e.end.date.short()} ${clock(e.end.time)}"
        e.start == e.end -> clock(e.start.time)
        else -> "${clock(e.start.time)} to ${clock(e.end.time)}"
    }
    return "$time, ${source.label}"
}

private fun taskEntry(t: Task, day: LocalDate, deadline: Boolean, color: Color): AgendaEntry {
    val time = if (deadline) t.due?.time else t.plannedTime
    val words = when {
        deadline -> if (time == null) "Deadline" else "Deadline ${clock(time)}"
        time == null -> if (t.evening) "This evening" else "No time"
        t.estimateMinutes == null -> clock(time)
        else -> {
            val end = (time.hour * 60 + time.minute + DayTimeline.minutes(t)) % (24 * 60)
            "${clock(time)} to ${clock(LocalTime(end / 60, end % 60))}"
        }
    }
    val rank = time?.let { it.hour * 60 + it.minute } ?: NO_TIME_RANK
    return AgendaEntry("task:${t.id}:$deadline", day, rank, t.title, "$words, task", color, taskId = t.id)
}

internal fun agendaEntries(
    events: List<CalendarEvent>, tasks: List<Task>, from: LocalDate, to: LocalDate, google: Set<Long>,
    taskColor: (Task) -> Color, eventColor: (CalendarEvent) -> Color,
    who: (String) -> String? = { null },
): List<AgendaEntry> {
    val found = mutableListOf<AgendaEntry>()
    events.distinctBy { it.id to it.start }.forEach { e ->
        val last = if (e.allDay) e.lastDay else e.end.date
        if (e.start.date > to || last < from) return@forEach
        if (!e.allDay && e.start.date < from && e.end.date == from && e.end.time == LocalTime(0, 0)) return@forEach
        val day = maxOf(e.start.date, from)
        val rank = if (e.allDay || e.start.date < day) ALL_DAY_RANK else e.start.hour * 60 + e.start.minute
        found += AgendaEntry(
            "event:${e.id}", day, rank, e.shownTitle, eventDetail(e, day, sourceOf(e, google)) + who(e.id)?.let { ", $it" }.orEmpty(), eventColor(e),
            eventId = e.id.takeIf { e.isOpenable },
        )
    }
    tasks.filter { it.isOpen }.forEach { t ->
        val planned = t.planned
        val due = t.due?.date
        if (planned != null && planned in from..to) found += taskEntry(t, planned, deadline = false, taskColor(t))
        if (due != null && due != planned && due in from..to) found += taskEntry(t, due, deadline = true, taskColor(t))
    }
    return found.sortedWith(compareBy<AgendaEntry>({ it.day }, { it.rank }).thenBy { it.title.lowercase() })
}

internal const val COUNTDOWN_KEY = "countdown:"

internal fun withCountdowns(entries: List<AgendaEntry>, all: List<Countdown>, today: LocalDate, to: LocalDate, color: Color): List<AgendaEntry> {
    val coming = Countdowns.coming(all, today).filter { it.day <= to }.map {
        val left = when (it.days) { 0 -> "today"; 1 -> "tomorrow"; else -> "in ${it.days} days" }
        AgendaEntry(COUNTDOWN_KEY + it.countdown.id, it.day, ALL_DAY_RANK, it.countdown.title, "Countdown, $left", color)
    }
    return (entries + coming).sortedWith(compareBy<AgendaEntry>({ it.day }, { it.rank }).thenBy { it.title.lowercase() })
}

@Composable
internal fun AgendaRow(entry: AgendaEntry, open: (AgendaEntry) -> Unit) {
    val opens = entry.taskId != null || entry.eventId != null || entry.key.startsWith(COUNTDOWN_KEY)
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).focusRing(DialogueShape)
            .then(if (opens) Modifier.rowTap(null) { open(entry) } else Modifier)
            .semantics(mergeDescendants = true) { contentDescription = "${entry.day.short()}, ${entry.title}, ${entry.detail}" }
            .padding(vertical = Spacing.Tight),
        horizontalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        Box(Modifier.padding(top = Spacing.XS).size(10.dp).background(entry.color))
        Column(Modifier.weight(1f).clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Text(entry.title, style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
            Text(entry.detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
}

@Composable
internal fun AgendaItem(model: AppModel, entry: AgendaEntry, open: (AgendaEntry) -> Unit) {
    val delete = agendaDelete(model, entry)
    if (delete == null) AgendaRow(entry, open)
    else SwipeRow(delete, "Delete", model.stillMotion()) { AgendaRow(entry, open) }
}

private fun agendaDelete(model: AppModel, entry: AgendaEntry): (() -> Unit)? {
    if (entry.key.startsWith(COUNTDOWN_KEY)) {
        val countdown = model.data.dayCounts.firstOrNull { COUNTDOWN_KEY + it.id == entry.key }
        return countdown?.let { { deleteCountdown(model, it) } }
    }
    if (entry.taskId != null) {
        val task = model.data.tasks.firstOrNull { it.id == entry.taskId }
        return task?.let { { deleteTaskWithUndo(model, it) } }
    }
    val event = model.data.events.firstOrNull { it.id == entry.eventId && it.repeat == null }
    return event?.let { { deleteEventWithUndo(model, it, one = false) } }
}

@Composable
internal fun EventList(model: AppModel, entries: List<AgendaEntry>, today: LocalDate, open: (AgendaEntry) -> Unit, later: () -> Unit) {
    val dateWidth = 48.dp * LocalDensity.current.fontScale
    Column(Modifier.fillMaxWidth()) {
        if (entries.isEmpty()) Text("Nothing coming up.", Modifier.padding(vertical = Spacing.M), style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
        entries.groupBy { it.day }.forEach { (day, rows) ->
            Row(Modifier.fillMaxWidth().padding(vertical = Spacing.M), horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                Column(
                    Modifier.width(dateWidth).semantics(mergeDescendants = true) { heading(); contentDescription = (if (day == today) "Today, " else "") + day.short() },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS),
                ) {
                    val ink = if (day == today) Pixel.Tone else Pixel.Ink
                    Text(dayNames[day.dayOfWeek.ordinal], Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    Text("${day.day}", Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ink)
                    if (day.month != today.month || day.year != today.year) Text(
                        day.dayMonth().filter { it.isLetter() }.take(3), Modifier.clearAndSetSemantics {},
                        style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, textAlign = TextAlign.Center,
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    rows.forEach { androidx.compose.runtime.key(it.key) { AgendaItem(model, it, open) } }
                }
            }
            Rule()
        }
        PixelButton("Show later", later, Modifier.padding(top = Spacing.M), color = Pixel.InkSoft, compact = true)
    }
}
