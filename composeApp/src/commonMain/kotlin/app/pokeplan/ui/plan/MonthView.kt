package app.pokeplan.ui.plan

import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.screens.Rule
import app.pokeplan.kit.Calendars
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.DialogueShape

import app.pokeplan.ui.theme.PixelShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.heightIn
import app.pokeplan.plan.CalendarEvent
import app.pokeplan.plan.DaySpan
import app.pokeplan.plan.SpanLayout
import app.pokeplan.plan.Task
import app.pokeplan.plan.isOwn
import app.pokeplan.plan.isOpenable
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import androidx.compose.foundation.layout.defaultMinSize
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.dayMonth
import app.pokeplan.ui.screens.dayNames
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.short

internal class MonthGrid(val first: LocalDate, val days: List<LocalDate>) {
    val weeks: List<List<LocalDate>> get() = days.chunked(7)
    val label: String get() = "${Calendars.monthName(first.monthNumber)} ${first.year}"
}

internal fun monthGrid(today: LocalDate, offset: Int, weekStart: DayOfWeek = app.pokeplan.ui.AppFormats.weekStart): MonthGrid {
    val shifted = LocalDate(today.year, today.monthNumber, 1).plus(DatePeriod(months = offset))
    val first = LocalDate(shifted.year, shifted.monthNumber, 1)
    val lead = (first.dayOfWeek.isoDayNumber - weekStart.isoDayNumber + 7) % 7
    val length = first.daysUntil(first.plus(DatePeriod(months = 1)))
    val weeks = (lead + length + 6) / 7
    val start = first.minus(DatePeriod(days = lead))
    return MonthGrid(first, (0 until weeks * 7).map { start.plus(DatePeriod(days = it)) })
}

private class MonthItem(val id: String, val title: String, val color: Color, val event: CalendarEvent? = null)

internal val MonthBarHeight = 20.dp
private const val MAX_DOTS = 4
private val MonthDot = 6.dp

@Composable
internal fun MonthView(
    model: AppModel, month: MonthGrid, tasks: List<Task>, events: List<CalendarEvent>,
    offset: Int, setOffset: (Int) -> Unit, chosenDay: LocalDate?, choose: (LocalDate) -> Unit,
    open: (AgendaEntry) -> Unit, openDay: (LocalDate) -> Unit,
) {
    val today = model.store.today
    val chosen = chosenDay ?: if (today.monthNumber == month.first.monthNumber && today.year == month.first.year) today else month.first
    val planned = tasks.filter { it.isOpen && (it.planned ?: it.due?.date) != null }

    val spans = events.filter { it.allDay }.map { DaySpan(MonthItem(it.id, it.shownTitle, eventColor(it), it), it.start.date, it.lastDay) } +
        events.filter { !it.allDay }.sortedBy { it.start }.map { DaySpan(MonthItem(it.id, it.shownTitle, eventColor(it), it), it.start.date, it.start.date) } +
        planned.map { t -> (t.planned ?: t.due!!.date).let { d -> DaySpan(MonthItem(t.id, t.title, taskColor(t)), d, d) } }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(month.label, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleSmall)
            if (offset != 0) PixelButton("Today", { setOffset(0) }, color = Pixel.InkSoft, compact = true)
            ArrowButton("‹", "Month before", enabled = true) { setOffset(offset - 1) }
            ArrowButton("›", "Next month", enabled = true) { setOffset(offset + 1) }
            TrackerPick(model)
        }
        val tracker = model.data.trackers.firstOrNull { it.id == model.data.settings.monthTracker }
        val titles = if (tracker == null) emptyMap() else titlesByDay(events, month.days.first(), month.days.last())
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Row(Modifier.fillMaxWidth()) {
                month.weeks.first().forEach { d ->
                    Text(dayNames[d.dayOfWeek.ordinal].take(2), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft, textAlign = TextAlign.Center)
                }
            }
            month.weeks.forEach { week ->
                if (tracker == null) MonthWeek(week, month.first.monthNumber, today, chosen, SpanLayout.lay(spans, week), choose)
                else TrackedWeek(tracker, week, month.first.monthNumber, today, chosen, titles, choose)
            }
        }
        if (tracker != null) {
            TrackedMonth(tracker, month.days.filter { it.monthNumber == month.first.monthNumber }, titles)
            return@Column
        }
        Rule()
        val google = googleCalendars(model)
        val lists = LocalTaskLists.current
        val tone = Pixel.Tone
        val entries = agendaEntries(
            events.filter { it.isOn(chosen) }, planned, chosen, chosen, google,
            { t -> lists.firstOrNull { it.id == t.listId }?.let { Color(it.color) } ?: tone }, ::eventColor,
            { app.pokeplan.ui.integrations.eventWith(model, it) },
        )
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (chosen == today) "Today, ${chosen.dayMonth()}" else chosen.short(), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleSmall)
                PixelButton("Open day", { openDay(chosen) }, color = Pixel.InkSoft, compact = true)
            }
            if (entries.isEmpty()) Text("Nothing planned", style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
            entries.forEach { androidx.compose.runtime.key(it.key) { AgendaItem(model, it, open) } }
        }
    }
}

@Composable
private fun MonthWeek(
    week: List<LocalDate>, monthNumber: Int, today: LocalDate, chosen: LocalDate, bars: List<SpanLayout.Bar<MonthItem>>,
    choose: (LocalDate) -> Unit,
) {
    Row(Modifier.fillMaxWidth()) {
        week.forEachIndexed { i, d ->
            val isToday = d == today
            val on = d == chosen
            val there = bars.filter { i in it.from..it.to }.sortedBy { it.lane }
            Column(
                Modifier.weight(1f).heightIn(min = Spacing.Target).clickable(role = Role.Button, onClickLabel = "Show ${d.short()}") { choose(d) }
                    .semantics(mergeDescendants = true) {
                        contentDescription = d.short() + (if (isToday) ", today" else "") + there.joinToString("") { ", ${it.item.title}" }
                    },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.Tight),
            ) {
                Box(
                    Modifier.defaultMinSize(26.dp, 26.dp).clip(DialogueShape)
                        .background(if (isToday) Pixel.Tone else if (on) Pixel.Shade else Color.Transparent)
                        .border(if (on && !isToday) 1.dp else 0.dp, if (on && !isToday) Pixel.Ink else Color.Transparent, DialogueShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "${d.day}", style = MaterialTheme.typography.labelMedium,
                        color = when { isToday -> app.pokeplan.ui.theme.onFill(Pixel.Tone); d.monthNumber != monthNumber -> Pixel.InkSoft; else -> Pixel.Ink },
                    )
                }
                Row(Modifier.height(MonthDot), horizontalArrangement = Arrangement.spacedBy(Spacing.Tight)) {
                    there.take(MAX_DOTS).forEach { Box(Modifier.size(MonthDot).background(it.item.color, PixelShape)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayAgenda(
    day: LocalDate, today: LocalDate, events: List<CalendarEvent>, tasks: List<Task>, picked: String?, pick: (String) -> Unit,
    canOpen: Boolean, newEvent: () -> Unit, open: () -> Unit,
) {
    GroupBox {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (day == today) "Today, ${day.dayMonth()}" else day.short(), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleSmall)
                if (canOpen) PixelButton("Open day", open, color = Pixel.InkSoft, compact = true)
            }
            val allDay = events.filter { it.allDay }
            val timed = events.filter { !it.allDay }.sortedBy { it.start }
            if (allDay.isEmpty() && timed.isEmpty() && tasks.isEmpty()) {
                Text("Nothing planned", style = MaterialTheme.typography.bodyLarge)
                PixelButton("Add event", newEvent, color = Pixel.InkSoft, compact = true)
                return@Column
            }
            if (allDay.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                allDay.forEach { AllDayBar(it, it.id == picked, pick) }
            }
            timed.forEach { e ->
                Row(
                    Modifier.fillMaxWidth().then(if (e.isOpenable) Modifier.defaultMinSize(minHeight = Spacing.Target).rowTap("${if (e.isOwn) "Edit" else "Open"} ${e.title}") { pick(e.id) } else Modifier),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    Box(Modifier.size(10.dp).background(eventColor(e)))
                    Text(if (e.start.date == day) clock(e.start.time) else "…", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    Text(e.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            tasks.forEach { t ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Box(Modifier.size(10.dp).border(Sizes.Line, taskColor(t)))
                    (t.plannedTime ?: t.due?.time)?.let { Text(clock(it), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
                    Text(t.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
