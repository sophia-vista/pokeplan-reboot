package app.pokeplan.ui.plan

import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.screens.SwipeRow
import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.screens.Rule
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.pokeplan.plan.CalendarEvent
import app.pokeplan.plan.isDevice
import app.pokeplan.plan.TrackedState
import app.pokeplan.plan.Tracker
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.LocalOverlayInset
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.PageFoot
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.dayMonth
import app.pokeplan.ui.screens.dayNames
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.onFill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import app.pokeplan.app.plan.deleteTracker
import app.pokeplan.app.plan.restoreTracker
import app.pokeplan.app.plan.saveTracker
import app.pokeplan.app.plan.setTracked

internal const val EVENTS_MONTH = "Events"

@Composable
internal fun TrackerPick(model: AppModel) {
    val trackers = model.data.trackers
    if (trackers.isEmpty()) return
    var picking by remember { mutableStateOf(false) }
    val name = trackers.firstOrNull { it.id == model.data.settings.monthTracker }?.name ?: EVENTS_MONTH
    Text(
        "$name v",
        Modifier.widthIn(max = 96.dp).heightIn(min = Spacing.Target).clickable(role = Role.Button, onClickLabel = "Choose what Month shows") { picking = true }
            .wrapContentHeight().padding(start = Spacing.XS),
        style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
    if (picking) NavSheet("Month shows", { picking = false }) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.Page, vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            (listOf<Pair<String?, String>>(null to EVENTS_MONTH) + trackers.map { it.id to it.name }).forEach { (id, label) ->
                PixelButton(label, { model.store.changeSettings { it.copy(monthTracker = id) }; picking = false }, Modifier.fillMaxWidth(), ModuleAccent.PLAN.accent)
            }
        }
    }
}

@Composable
internal fun TrackedWeek(tracker: Tracker, week: List<LocalDate>, monthNumber: Int, today: LocalDate, chosen: LocalDate, titles: Map<LocalDate, List<String>>, choose: (LocalDate) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        week.forEach { d ->
            val shown = d.monthNumber == monthNumber
            val found = tracker.on(d, titles[d].orEmpty())
            val words = found.state?.word ?: if (found.clash) "two matches" else "blank"
            Column(
                Modifier.weight(1f).clip(DialogueShape)
                    .then(if (d == chosen) Modifier.background(Pixel.Shade).border(1.dp, ModuleAccent.PLAN.accent, DialogueShape) else Modifier)
                    .clickable(role = Role.Button, onClickLabel = "Choose ${d.short()}") { choose(d) }
                    .semantics(mergeDescendants = true) { contentDescription = "${d.short()}, $words" + if (d == today) ", today" else "" }
                    .padding(vertical = Spacing.XS),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("${d.day}", Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.labelMedium, color = if (shown) Pixel.Ink else Pixel.InkSoft)
                val state = found.state.takeIf { shown }
                Box(
                    Modifier.fillMaxWidth().height(MonthBarHeight)
                        .then(if (state != null) Modifier.background(Color(state.color), PixelShape) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    val text = state?.word ?: if (shown && found.clash) "?" else ""
                    Text(
                        text, Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.labelSmall,
                        color = if (state != null) onFill(Color(state.color)) else Pixel.InkSoft, maxLines = 1, softWrap = false,
                        overflow = TextOverflow.Clip, textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
internal fun TrackedMonth(tracker: Tracker, days: List<LocalDate>, titles: Map<LocalDate, List<String>>) {
    Column {
        Text("This month", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
        val counts = tracker.counts(days, titles)
        if (counts.isEmpty()) Text("Nothing set yet.", Modifier.padding(vertical = Spacing.M), style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
        counts.forEach { (state, n) ->
            Row(Modifier.fillMaxWidth().padding(vertical = Spacing.M), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                Box(Modifier.size(12.dp).background(Color(state.color)))
                Text(state.word, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Text(if (n == 1) "1 day" else "$n days", style = MaterialTheme.typography.bodyLarge)
            }
            Rule()
        }
    }
}

@Composable
internal fun SetDaySheet(model: AppModel, tracker: Tracker, day: LocalDate, close: () -> Unit) {
    var days by remember { mutableStateOf(1) }
    val last = day.plus(DatePeriod(days = days - 1))
    NavSheet("${tracker.name}, ${day.dayMonth()}", close) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.Page, vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelDropdown(listOf<Int?>(1, 2, 3, 4, 5, 7, 14), days, { if (it == 1) "This day" else "$it days, to ${day.plus(DatePeriod(days = (it ?: 1) - 1)).short()}" }, { days = it ?: 1 }, Modifier.fillMaxWidth())
            tracker.states.forEach { state ->
                PixelButton(state.word, { model.store.setTracked(tracker.id, day, last, state.id); close() }, Modifier.fillMaxWidth(), Color(state.color))
            }
            PixelButton("Clear", { model.store.setTracked(tracker.id, day, last, null); close() }, Modifier.fillMaxWidth(), Pixel.InkSoft)
        }
    }
}

@Composable
internal fun TrackersPage(model: AppModel, editing: String?, edit: (String?) -> Unit) {
    val trackers = model.data.trackers
    if (editing != null) {
        UpTo { edit(null) }
        TrackerForm(model, trackers.firstOrNull { it.id == editing }) { edit(null) }
        return
    }
    val inset = LocalOverlayInset.current
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.Page, vertical = Spacing.M)) {
                if (trackers.isEmpty()) Text("Name what a day can be, such as Office or WFH, and see it in Month.", style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
                trackers.forEach { t ->
                    androidx.compose.runtime.key(t.id) {
                        SwipeRow({ deleteTracker(model, t.id) }, "Delete tracker", model.stillMotion()) {
                            Column(Modifier.fillMaxWidth().rowTap(null) { edit(t.id) }.semantics(mergeDescendants = true) {}.padding(vertical = Spacing.M)) {
                                Text(t.name, style = MaterialTheme.typography.bodyLarge)
                                Text(t.states.joinToString(", ") { it.word }, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                            }
                        }
                    }
                    Rule()
                }
            }
        }
        PageFoot { FormSave("New tracker", { edit(NEW_TRACKER) }, ModuleAccent.PLAN.accent, Modifier.weight(1f)) }
        if (inset > 0.dp) Spacer(Modifier.height(inset))
    }
}

private fun deleteTracker(model: AppModel, id: String) {
    val store = model.store
    val shown = store.data.settings.monthTracker == id
    val gone = store.data.trackers.firstOrNull { it.id == id }
    store.deleteTracker(id)
    gone?.let { model.offerUndo("Deleted: tracker") { store.restoreTracker(it, shown) } }
}

private const val NEW_TRACKER = "new"

private fun nextId(used: List<String>): String = generateSequence(1) { it + 1 }.map { "s$it" }.first { it !in used }

@Composable
private fun TrackerForm(model: AppModel, existing: Tracker?, done: () -> Unit) {
    val store = model.store
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    val states = remember { mutableStateListOf<TrackedState>().apply { addAll(existing?.states ?: listOf(TrackedState("s1", "", Tracker.COLORS[0]), TrackedState("s2", "", Tracker.COLORS[1]))) } }
    val pattern = remember { mutableStateOf(existing?.pattern.orEmpty()) }
    val words = remember { mutableStateListOf<Pair<String, String>>().apply { addAll(existing?.words?.toList().orEmpty()) } }
    val named = states.filter { it.word.isNotBlank() }
    val past = pastTitles(model, existing)
    val choices = listOf<String?>(null) + named.map { it.id }
    fun word(id: String?) = named.firstOrNull { it.id == id }?.word ?: "None"

    EventFormPage(
        save = {
            val kept = named.map { it.id }.toSet()
            store.saveTracker(
                Tracker(
                    existing?.id ?: "tracker-${store.nowMillis}", name.trim(), named.map { it.copy(word = it.word.trim()) }, store.today,
                    pattern.value.filterValues { it in kept },
                    words.filter { it.first.isNotBlank() && it.second in kept }.associate { it.first.trim() to it.second },
                ),
                past,
            )
            done()
        },
        canSave = name.isNotBlank() && named.isNotEmpty(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
            EventTitleField(name) { name = it }
            SectionLabel("States")
            states.forEachIndexed { i, state ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Box(
                        Modifier.size(Spacing.Target).clickable(role = Role.Button, onClickLabel = "Change colour") {
                            states[i] = state.copy(color = Tracker.COLORS[(Tracker.COLORS.indexOf(state.color) + 1) % Tracker.COLORS.size])
                        }.semantics { contentDescription = "Colour of state ${i + 1}" }.padding(Spacing.M).background(Color(state.color), PixelShape),
                    )
                    PixelField(state.word, { states[i] = state.copy(word = it.take(STATE_WORD_MAX)) }, Modifier.weight(1f), placeholder = "State ${i + 1}", singleLine = true)
                }
            }
            PixelButton("Add a state", { states.add(TrackedState(nextId(states.map { it.id }), "", Tracker.COLORS[states.size % Tracker.COLORS.size])) }, color = Pixel.InkSoft, compact = true)
            SectionLabel("Weekly pattern")
            app.pokeplan.ui.AppFormats.display.week().map { it.ordinal + 1 }.forEach { iso ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                    Text(dayNames[iso - 1], Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    PixelDropdown(choices, pattern.value[iso], ::word, { id -> pattern.value = if (id == null) pattern.value - iso else pattern.value + (iso to id) }, Modifier.width(160.dp))
                }
            }
            SectionLabel("Words in phone calendar events")
            words.forEachIndexed { i, (text, id) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelField(text, { words[i] = it to id }, Modifier.weight(1f), placeholder = "Word", singleLine = true)
                    PixelDropdown(choices, id.takeIf { it.isNotEmpty() }, ::word, { words[i] = text to it.orEmpty() }, Modifier.width(128.dp))
                }
            }
            PixelButton("Add a word", { words.add("" to "") }, color = Pixel.InkSoft, compact = true)
            if (existing != null) PixelButton("Delete tracker", {
                done()
                deleteTracker(model, existing.id)
            }, color = Pixel.InkSoft, compact = true)
        }
    }
}

private const val STATE_WORD_MAX = 8

@Composable
private fun pastTitles(model: AppModel, existing: Tracker?): Map<LocalDate, List<String>> {
    if (existing == null) return emptyMap()
    return deviceTitles(model, existing.since, model.store.today)
}

internal fun titlesByDay(events: List<CalendarEvent>, from: LocalDate, to: LocalDate): Map<LocalDate, List<String>> {
    val device = events.filter { it.isDevice }
    if (device.isEmpty()) return emptyMap()
    return generateSequence(from) { it.plus(DatePeriod(days = 1)) }.takeWhile { it <= to }
        .associateWith { day -> device.filter { it.isOn(day) }.map { it.title } }
}

@Composable
internal fun deviceTitles(model: AppModel, from: LocalDate, to: LocalDate): Map<LocalDate, List<String>> {
    val source = model.calendars
    val shown = model.data.shownCalendars
    var found by remember { mutableStateOf<Map<LocalDate, List<String>>>(emptyMap()) }
    LaunchedEffect(source, shown, from, to, model.calendarRevision) {
        found = if (source == null || shown.isEmpty()) emptyMap()
        else withContext(Dispatchers.Default) { titlesByDay(source.events(shown, from, to), from, to) }
    }
    return found
}
