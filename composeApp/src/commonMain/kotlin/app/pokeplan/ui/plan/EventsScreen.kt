package app.pokeplan.ui.plan

import app.pokeplan.app.ExactInput
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.pokeplan.integrations.RecordRef
import app.pokeplan.kit.Periods
import app.pokeplan.plan.CalendarEvent
import app.pokeplan.plan.DayTimeline
import app.pokeplan.plan.PlanEvent
import app.pokeplan.plan.Task
import app.pokeplan.plan.isDevice
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.LocalOverlayInset
import app.pokeplan.ui.integrations.StartEvent
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.plan.notes.MenuLine
import app.pokeplan.ui.screens.PageFoot
import app.pokeplan.ui.screens.PageTabs
import app.pokeplan.ui.screens.PlanMenuKey
import app.pokeplan.ui.screens.PlanSection
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.dayMonth
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.math.roundToInt
import app.pokeplan.app.plan.moveEvent
import app.pokeplan.app.plan.scheduleTask
import app.pokeplan.app.plan.setEstimate
import app.pokeplan.app.plan.setPlannedTime
import app.pokeplan.app.plan.updateEvent

private fun overlays(model: AppModel, from: LocalDate, to: LocalDate): List<CalendarEvent> {
    val found = mutableListOf<CalendarEvent>()
    var start = from
    while (start <= to) {
        val end = minOf(to, start.plus(DatePeriod(days = LIST_STEP_DAYS - 1)))
        found += model.overlayEvents(start, end)
        start = end.plus(DatePeriod(days = 1))
    }
    return found.distinctBy { it.id to it.start }
}

private fun occurrenceOf(events: List<PlanEvent>, id: String): PlanEvent? {
    val series = events.firstOrNull { it.id == PlanEvent.seriesOf(id) } ?: return null
    val date = PlanEvent.occurrenceDate(id) ?: return series
    return series.occurrences(date, date).firstOrNull { it.id == id }
}

@Composable
internal fun EventsScreen(model: AppModel, hidden: Set<String>, onBack: () -> Unit, startWeek: Boolean = false, startView: EventsView? = null) {
    app.pokeplan.ui.integrations.OpenLinkForEventRows(model)
    val store = model.store
    var view by remember { mutableStateOf(startView ?: if (startWeek) EventsView.WEEK else model.eventsView) }
    var offset by remember { mutableStateOf(0) }
    var weekOffset by remember { mutableStateOf(0) }
    var monthOffset by remember { mutableStateOf(0) }
    var monthDay by remember { mutableStateOf<LocalDate?>(null) }
    var listDays by remember { mutableStateOf(LIST_STEP_DAYS) }
    var picked by remember { mutableStateOf<String?>(null) }
    var planOpen by remember { mutableStateOf(false) }
    var suggesting by remember { mutableStateOf(false) }
    val started = remember { model.startRequest as? StartEvent }
    var draft by rememberSaveable(stateSaver = DraftSaver) { mutableStateOf(started?.let { Draft(it.title, it.day, 9 * 60, PlanEvent.DEFAULT_MINUTES, allDay = it.allDay, people = it.personIds) }) }
    var draftFrom by remember { mutableStateOf(started?.from) }
    LaunchedEffect(Unit) { if (started != null) { model.startRequest = null; model.openIntegrations() } }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var countdowns by rememberSaveable { mutableStateOf(false) }
    var countdown by rememberSaveable { mutableStateOf<String?>(null) }
    var trackers by rememberSaveable { mutableStateOf(false) }
    var places by rememberSaveable { mutableStateOf(false) }
    var place by rememberSaveable { mutableStateOf<String?>(null) }
    var tracker by rememberSaveable { mutableStateOf<String?>(null) }
    var setting by remember { mutableStateOf<LocalDate?>(null) }
    var device by rememberSaveable { mutableStateOf<String?>(null) }

    fun show(next: EventsView) {
        view = next; model.eventsView = next
        picked = null; planOpen = false; suggesting = false
    }
    val wantedEvent = remember { model.openRequest?.takeIf { it.module == RecordRef.EVENT }?.id }
    LaunchedEffect(wantedEvent) {
        if (wantedEvent == null) return@LaunchedEffect
        model.openRequest = null
        val e = model.data.events.firstOrNull { it.id == wantedEvent } ?: return@LaunchedEffect
        val today = store.today
        val at = e.occurrences(today, today.plus(DatePeriod(years = 1))).firstOrNull() ?: e
        show(EventsView.DAY); offset = today.daysUntil(at.day); editing = at.id
    }

    val today = store.today
    val weekStart = model.data.settings.weekStart
    val narrow = LocalWindowInfo.current.containerSize.width < 600 * LocalDensity.current.density
    val span = if (narrow) 3 else 7
    val weekFirst = if (narrow) today.plus(DatePeriod(days = weekOffset * span))
    else Periods.weekStartOf(today, weekStart).plus(DatePeriod(days = weekOffset * 7))
    val month = monthGrid(today, monthOffset, weekStart)
    val days = if (view == EventsView.WEEK) (0 until span).map { weekFirst.plus(DatePeriod(days = it)) }
    else listOf(today.plus(DatePeriod(days = offset)))
    val from = when (view) { EventsView.LIST -> today; EventsView.MONTH -> month.days.first(); else -> days.first() }
    val to = when (view) { EventsView.LIST -> today.plus(DatePeriod(days = listDays - 1)); EventsView.MONTH -> month.days.last(); else -> days.last() }
    val tasks = model.data.tasks.filter { it.id !in hidden }
    val source = model.calendars
    val shownCalendars = model.data.shownCalendars
    var deviceEvents by remember { mutableStateOf<List<CalendarEvent>>(emptyList()) }
    LaunchedEffect(source, shownCalendars, from, to, model.calendarRevision) {
        deviceEvents = if (source == null || shownCalendars.isEmpty()) emptyList()
        else withContext(Dispatchers.Default) { source.events(shownCalendars, from, to) }.let { model.hideSynced(it) }
        if (source != null && shownCalendars.isNotEmpty()) withContext(Dispatchers.Default) { model.noteDeviceEvents(deviceEvents, from..to, shownCalendars) }
    }
    val own = model.data.events
    val ownShown = own.flatMap { it.occurrences(from, to) }
    val shownEvents = deviceEvents + overlays(model, from, to) + ownShown.map { it.toCalendarEvent() }

    val edited = editing?.let { occurrenceOf(own, it) }
    val opened = device?.let { id -> deviceEvents.firstOrNull { it.id == id && it.isDevice } }
    val form = draft != null || edited != null || opened != null

    fun newEvent(day: LocalDate, firstHour: Int = 0) {
        val start = if (day == today) ((store.now.hour + 1) * 60).coerceIn(firstHour * 60, DayTimeline.LAST_START) else 9 * 60
        val fresh = Draft("", day, start, PlanEvent.DEFAULT_MINUTES)
        draft = (model.formDrafts["plan:event"]?.get("draft") as? Draft)?.copy(day = day, start = start) ?: fresh
        picked = null
    }
    fun openEvent(id: String) {
        if (model.openCalendarEntry(id)) return
        picked = null
        if (own.any { it.id == PlanEvent.seriesOf(id) }) editing = id else device = id
    }
    fun openEntry(entry: AgendaEntry) {
        val task = entry.taskId
        if (task != null) {
            show(EventsView.DAY); offset = today.daysUntil(entry.day); picked = task
        } else entry.eventId?.let(::openEvent)
    }

    val timeline = view == EventsView.DAY || view == EventsView.WEEK
    val plans: List<DayTimeline.Plan>
    val tray: List<Task>
    val undated: List<Task>
    val firstHour: Int
    val endHour: Int
    if (view == EventsView.WEEK) {
        val w = DayTimeline.week(tasks, days.first(), store.now, days = span, events = shownEvents)
        plans = w.days; tray = w.tray; undated = w.undated; firstHour = w.firstHour; endHour = w.endHour
    } else {
        val p = DayTimeline.build(tasks, days.first(), store.now, events = shownEvents)
        plans = listOf(p); tray = p.tray; undated = p.undated; firstHour = p.firstHour; endHour = p.endHour
    }
    val chosen = tasks.firstOrNull { it.id == picked && it.isOpen }
    val waiting = tray.size + undated.size
    val barShown = timeline && (waiting > 0 || chosen != null)
    val grid = remember { Grid() }
    grid.days = days
    grid.firstMinute = firstHour * 60
    grid.hourPx = with(LocalDensity.current) { HourHeight.toPx() }
    fun drop(d: Drag) {
        val target = grid.target(d) ?: return
        val at = LocalTime(target.start / 60, target.start % 60)
        when {
            d.item.event && d.resize -> store.updateEvent(d.item.id, minutes = target.minutes)
            d.item.event -> store.moveEvent(d.item.id, target.day, at)
            d.resize -> store.setEstimate(d.item.id, target.minutes)
            else -> store.scheduleTask(d.item.id, target.day, at)
        }
        picked = null
    }

    val deviceDelete = remember(device) { mutableStateOf(false) }
    val deviceDeletable = opened != null && opened.id.substringBefore('@').toLongOrNull()?.let { model.planSync?.canEdit(opened.calendarId, it) } == true

    SectionScaffold(
        when { countdowns -> "Countdowns"; trackers -> "Tracked days"; places -> if (place == NEW_PLACE) "New place" else "Places"; draft != null -> "New event"; form -> "Event"; else -> PlanSection.CALENDAR.label }, null,
        onBack = when {
            countdowns -> ({ if (countdown != null) countdown = null else countdowns = false })
            trackers -> ({ if (tracker != null) tracker = null else trackers = false })
            places -> ({ if (place != null) place = null else places = false })
            else -> onBack
        },
        icon = null, color = ModuleAccent.PLAN.header, scroll = false,
        trailing = {
            if (draft == null && edited != null && !countdowns && !trackers && !places) EventDeleteKey(model, edited) { editing = null }
            if (draft == null && edited == null && deviceDeletable && !countdowns && !trackers && !places) app.pokeplan.ui.theme.GlyphKey("trash", "Delete event", { deviceDelete.value = true })
            if (!form && countdown == null && tracker == null && place == null) PlanMenuKey(model, if (countdowns || trackers || places) null else ({ close ->
                MenuLine("Countdowns") { close(); picked = null; planOpen = false; countdowns = true }
                MenuLine("Tracked days") { close(); picked = null; planOpen = false; trackers = true }
                MenuLine("Places") { close(); picked = null; planOpen = false; places = true }
                if (barShown) MenuLine("Add an event") { close(); newEvent(days.first(), firstHour) }
                if (view == EventsView.DAY) {
                    if (waiting > 0) MenuLine("Suggest times") { close(); picked = null; suggesting = true; planOpen = true }
                    MenuLine("Week before") { close(); offset -= 7 }
                    MenuLine("Week after") { close(); offset += 7 }
                }
            }))
        },
    ) {
        val d = draft
        when {
            countdowns -> {
                UpTo { countdowns = false }
                CountdownsPage(model, countdown) { countdown = it }
            }
            trackers -> {
                UpTo { trackers = false }
                TrackersPage(model, tracker) { tracker = it }
            }
            places -> {
                UpTo { places = false }
                PlacesPage(model, place) { place = it }
            }
            d != null -> {
                UpTo { model.formDrafts["plan:event"] = mutableMapOf("draft" to d); draft = null; draftFrom = null }
                NewEventPanel(d, { draft = it }, {
                    d.addTo(store) { e ->
                        if (d.people.isNotEmpty() && model.linkReady) model.integrations.setPeople(e.id, d.people)
                        draftFrom?.let { f -> if (model.integrationsReady) model.integrations.linkRecords(f, RecordRef(RecordRef.EVENT, PlanEvent.seriesOf(e.id))) }
                    }
                    model.formDrafts.remove("plan:event"); monthDay = d.day; draftFrom = null; draft = null
                }, today = today, party = model.data.player.partyOf(app.pokeplan.core.pokemon.PartyIds.PLAN), model = model)
            }
            edited != null -> {
                UpTo { editing = null }
                key(PlanEvent.seriesOf(edited.id)) { EventPanel(model, edited, { editing = it }) { editing = null } }
            }
            opened != null -> {
                UpTo { device = null }
                DeviceEventPanel(model, opened, deviceDelete) { device = null }
            }
            else -> {
                if (planOpen) UpTo { planOpen = false; suggesting = false } else if (chosen != null) UpTo { picked = null }
                Box(Modifier.fillMaxSize().onGloballyPositioned { grid.page = it }) {
                    Column(Modifier.fillMaxSize()) {
                        PageTabs(EventsView.entries, view, { it.label }) { show(it) }
                        when (view) {
                            EventsView.DAY -> DayHead(today, offset, weekStart, busy = { day -> tasks.any { it.isOpen && it.planned == day } || own.any { it.isOn(day) } }) { offset = it }
                            EventsView.WEEK -> WeekHead(days, today, weekOffset, narrow, { weekOffset = it }) { day -> show(EventsView.DAY); offset = today.daysUntil(day) }
                            else -> {}
                        }
                        key(view) {
                            Column(Modifier.weight(1f).fillMaxWidth().onGloballyPositioned { grid.viewport = it }.verticalScroll(rememberScrollState())) {
                                Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.Page, vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                                    when (view) {
                                        EventsView.LIST -> {
                                            val google = googleCalendars(model)
                                            val lists = LocalTaskLists.current
                                            val tone = Pixel.Tone
                                            val entries = agendaEntries(
                                                shownEvents, tasks, from, to, google,
                                                { t -> lists.firstOrNull { it.id == t.listId }?.let { androidx.compose.ui.graphics.Color(it.color) } ?: tone },
                                                ::eventColor, { app.pokeplan.ui.integrations.eventWith(model, it) },
                                            )
                                            EventList(withCountdowns(entries, model.data.dayCounts, today, to, tone), today, { e ->
                                                if (e.key.startsWith(COUNTDOWN_KEY)) countdowns = true else openEntry(e)
                                            }) { listDays += LIST_STEP_DAYS }
                                        }
                                        EventsView.MONTH -> MonthView(
                                            model, month, tasks, shownEvents, monthOffset, { monthOffset = it; monthDay = null },
                                            chosenDay = monthDay, choose = { monthDay = it }, open = ::openEntry,
                                            openDay = { day -> show(EventsView.DAY); offset = today.daysUntil(day) },
                                        )
                                        else -> Column {
                                            AllDayRow(model, plans, null) { openEvent(it) }
                                            Hours(
                                                model, plans, firstHour, endHour, compact = view == EventsView.WEEK, picked,
                                                { id -> if (tasks.any { it.id == id }) { picked = if (picked == id) null else id; planOpen = false } else openEvent(id) },
                                                ownShown.associateBy { it.id }, grid, ::drop, addAt = view == EventsView.DAY,
                                            ) { day, hour ->
                                                if (chosen != null) store.scheduleTask(chosen.id, day, LocalTime(hour, 0))
                                                else draft = Draft("", day, hour * 60, PlanEvent.DEFAULT_MINUTES)
                                                picked = null
                                            }
                                        }
                                    }
                                    KeptNotesBox(model)
                                }
                            }
                        }
                        val inset = LocalOverlayInset.current
                        when {
                            timeline && chosen != null -> PickedBar(model, chosen, days) { picked = null }
                            timeline && waiting > 0 -> ToPlanBar(
                                model, tray, undated, planOpen, { planOpen = it; if (!it) suggesting = false }, { picked = it; planOpen = false }, grid, ::drop,
                                instead = if (suggesting && view == EventsView.DAY) ({ PlanSuggestionsBox(model, tray + undated, plans.first(), days.first()) { suggesting = false } }) else null,
                            )
                            view == EventsView.MONTH && model.data.trackers.any { it.id == model.data.settings.monthTracker } -> PageFoot {
                                val day = monthDay ?: if (today.month == month.first.month && today.year == month.first.year) today else month.first
                                FormSave(if (day == today) "Set today" else "Set ${day.short()}", { setting = day }, ModuleAccent.PLAN.accent, Modifier.weight(1f))
                            }
                            else -> PageFoot {
                                FormSave("Add an event", {
                                    when (view) {
                                        EventsView.MONTH -> {
                                            val day = monthDay ?: if (today.month == month.first.month && today.year == month.first.year) today else month.first
                                            draft = Draft("", day, 9 * 60, 60, allDay = true)
                                        }
                                        EventsView.LIST -> newEvent(today)
                                        else -> newEvent(days.first(), firstHour)
                                    }
                                }, ModuleAccent.PLAN.accent, Modifier.weight(1f))
                            }
                        }
                        if (inset > 0.dp) Spacer(Modifier.height(inset))
                    }
                    grid.drag?.let { drag -> Carried(drag, grid) }
                }
            }
        }
    }
    val day = setting
    val shownTracker = model.data.trackers.firstOrNull { it.id == model.data.settings.monthTracker }
    if (day != null && shownTracker != null) SetDaySheet(model, shownTracker, day) { setting = null }
}

@Composable
private fun Carried(d: Drag, grid: Grid) {
    val origin = grid.page?.takeIf { it.isAttached }?.positionInRoot() ?: return
    val target = grid.target(d)
    val lift = with(LocalDensity.current) { 56.dp.toPx() }
    val shift = with(LocalDensity.current) { 24.dp.toPx() }
    val label = when {
        target == null -> d.item.title
        d.resize -> "${d.item.title}, ${ExactInput.formatMinutes(target.minutes)}"
        else -> "${d.item.title}, ${if (grid.days.size > 1) target.day.short() + " " else ""}${clock(LocalTime(target.start / 60, target.start % 60))}"
    }
    Text(
        if (label.length > 40) label.take(39).trimEnd() + "…" else label,
        Modifier
            .offset { IntOffset((d.pointer.x - origin.x - shift).roundToInt(), (d.pointer.y - origin.y - lift).roundToInt()) }
            .clip(blockShape)
            .background(Pixel.Ink, blockShape)
            .padding(horizontal = Spacing.S, vertical = Spacing.XS),
        style = MaterialTheme.typography.bodyMedium,
        color = Pixel.OnInk,
        maxLines = 1,
    )
}

@Composable
private fun FootPanel(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Pixel.Panel)) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(Pixel.Tone))
        Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.Page, vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) { content() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PickedBar(model: AppModel, task: Task, days: List<LocalDate>, close: () -> Unit) {
    val store = model.store
    val day = task.planned
    val time = task.plannedTime?.takeIf { day in days }
    val length = DayTimeline.minutes(task)
    FootPanel {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Column(Modifier.weight(1f)) {
                Text(task.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    if (time == null || day == null) "Tap an hour to plan it."
                    else "${if (days.size > 1) day.short() + ", " else "At "}${clock(time)} for ${ExactInput.formatMinutes(length)}",
                    style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                )
            }
            PixelIconButton("close", "Cancel", close, Pixel.InkSoft)
        }
        if (time != null && day != null) PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("-15", { store.scheduleTask(task.id, day, shifted(time, -15)) }, Modifier.semantics { contentDescription = "15 minutes earlier" }, Pixel.InkSoft, compact = true)
            PixelButton("+15", { store.scheduleTask(task.id, day, shifted(time, 15)) }, Modifier.semantics { contentDescription = "15 minutes later" }, Pixel.InkSoft, compact = true)
            PixelButton("Shorter", { store.setEstimate(task.id, length - DayTimeline.SNAP_MINUTES) }, color = Pixel.InkSoft, enabled = length > DayTimeline.SNAP_MINUTES, compact = true)
            PixelButton("Longer", { store.setEstimate(task.id, length + DayTimeline.SNAP_MINUTES) }, color = Pixel.InkSoft, compact = true)
            PixelButton("No time", { store.setPlannedTime(task.id, null); close() }, color = Pixel.InkSoft, compact = true)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ToPlanBar(
    model: AppModel, today: List<Task>, undated: List<Task>, open: Boolean, setOpen: (Boolean) -> Unit,
    pick: (String) -> Unit, grid: Grid, drop: (Drag) -> Unit, instead: (@Composable () -> Unit)? = null,
) {
    val count = today.size + undated.size
    val set by rememberUpdatedState(setOpen)
    val pull = with(LocalDensity.current) { 24.dp.toPx() }
    Column(Modifier.fillMaxWidth().background(Pixel.Panel)) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(Pixel.Tone))
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target + Spacing.S)
                .pointerInput(Unit) {
                    var moved = 0f
                    detectVerticalDragGestures(onDragStart = { moved = 0f }, onDragEnd = { if (moved < -pull) set(true) else if (moved > pull) set(false) }) { change, amount ->
                        change.consume(); moved += amount
                    }
                }
                .clickable(role = Role.Button, onClickLabel = if (open) "Close" else "Open") { setOpen(!open) }
                .semantics(mergeDescendants = true) { stateDescription = if (open) "Open" else "Closed" }
                .padding(horizontal = Spacing.Page, vertical = Spacing.S),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Text("To plan ($count)", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold), color = Pixel.Ink)
            Text(if (open) "Close" else "Open", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Glyph(if (open) "chevron-down" else "chevron-up", Pixel.InkSoft, size = 16.dp)
        }
        if (open) Column(
            Modifier.fillMaxWidth().heightIn(max = 280.dp).verticalScroll(rememberScrollState())
                .padding(start = Spacing.Page, end = Spacing.Page, bottom = Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            if (instead != null) { instead(); return@Column }
            if (!model.data.settings.calendarHintDismissed) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(
                    "Drag a task onto an hour, or tap it and then an hour. Drag a block's lower edge to change its length.",
                    Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                )
                PixelIconButton("close", "Hide the calendar guide", { model.store.changeSettings { it.copy(calendarHintDismissed = true) } }, Pixel.InkSoft)
            }
            TrayGroup("Today, no time", today, pick, grid, drop)
            TrayGroup("No day", undated, pick, grid, drop)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrayGroup(title: String, tasks: List<Task>, pick: (String) -> Unit, grid: Grid, drop: (Drag) -> Unit) {
    if (tasks.isEmpty()) return
    Text("$title (${tasks.size})", Modifier.semantics { heading() }, style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        tasks.forEach { t -> key(t.id) {
            val anchor = remember { Anchor() }
            TrayChip(
                t, false, { pick(t.id) },
                Modifier
                    .alpha(if (grid.drag?.item?.id == t.id) 0.4f else 1f)
                    .dragToPlan(
                        t, anchor,
                        onStart = { _, _ -> grid.drag = Drag(t.item(), resize = false, grabMinutes = 0, anchor.root(Offset.Zero)) },
                        onMove = { grid.drag?.pointer = it },
                        onEnd = { dropped -> grid.drag?.let { if (dropped) drop(it) }; grid.drag = null },
                    ),
            )
        } }
    }
}
