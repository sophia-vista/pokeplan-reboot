package app.pokeplan.ui.plan

import app.pokeplan.ui.integrations.StartEvent
import app.pokeplan.ui.integrations.eventWith
import app.pokeplan.integrations.RecordRef
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.kit.Periods
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.PixelShape
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.pokeplan.plan.CalendarEvent
import app.pokeplan.plan.SpanLayout
import app.pokeplan.plan.DaySpan
import app.pokeplan.plan.TaskList
import app.pokeplan.plan.DayTimeline
import app.pokeplan.plan.EventRepeat
import app.pokeplan.plan.PlanEvent
import app.pokeplan.plan.isOwn
import app.pokeplan.plan.isOpenable
import app.pokeplan.plan.isDevice
import app.pokeplan.plan.Task
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelKey
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.math.roundToInt
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.dayMonth
import app.pokeplan.ui.screens.dayNames
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.long
import app.pokeplan.ui.screens.short

internal val HourHeight = 64.dp

/** The column of the hours, as wide as "08:00" needs at the player's text size. */
internal val LabelWidth: androidx.compose.ui.unit.Dp
    @Composable get() = 54.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)

internal val blockShape = PixelShape

val LocalTaskLists = androidx.compose.runtime.staticCompositionLocalOf<List<TaskList>> { emptyList() }

@Composable
internal fun taskColor(t: Task): Color = LocalTaskLists.current.firstOrNull { it.id == t.listId }?.let { Color(it.color) } ?: Pixel.Tone

@Composable
private fun taskIcon(t: Task): String = t.icon ?: LocalTaskLists.current.firstOrNull { it.id == t.listId }?.icon ?: "heart-scale"

internal fun duration(minutes: Int): String = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0 -> "${minutes / 60} h"
    else -> "${minutes / 60} h ${minutes % 60} min"
}

internal fun eventColor(e: CalendarEvent): Color = e.color?.let { Color(it or 0xFF000000L) } ?: if (e.isOwn) OwnEventColor else Pixel.Gray

internal val OwnEventColor get() = Pixel.Teal

internal data class GridItem(val id: String, val title: String, val event: Boolean, val day: LocalDate?, val start: Int?, val minutes: Int)

internal fun Task.item() = GridItem(id, title, false, planned, plannedTime?.let { it.hour * 60 + it.minute }, DayTimeline.minutes(this))

internal fun PlanEvent.item() = GridItem(id, title, true, day, startMinute, minutes)

internal class Drag(val item: GridItem, val resize: Boolean, val grabMinutes: Int, pointer: Offset) {
    var pointer by mutableStateOf(pointer)
}

/** Keeps an open event form across process death: primitives only (no ids of records, no lists). */
internal val DraftSaver: androidx.compose.runtime.saveable.Saver<Draft?, Any> = androidx.compose.runtime.saveable.Saver(
    save = { d ->
        if (d == null) emptyList<Any>()
        else listOf(d.title, d.day.toString(), d.start, d.minutes, d.allDay, d.lastDay.toString(), d.description, d.location, d.reminder ?: -1)
    },
    restore = { v ->
        val l = v as List<*>
        if (l.isEmpty()) null
        else Draft(
            l[0] as String, LocalDate.parse(l[1] as String), l[2] as Int, l[3] as Int, allDay = l[4] as Boolean,
            lastDay = LocalDate.parse(l[5] as String), description = l[6] as String, location = l[7] as String,
            reminder = (l[8] as Int).takeIf { it >= 0 },
        )
    },
)

internal data class Draft(
    val title: String, val day: LocalDate, val start: Int, val minutes: Int,
    val allDay: Boolean = false, val lastDay: LocalDate = day, val color: Long? = null, val repeat: EventRepeat? = null,
    val companion: String? = null,
    /** LINK people tied to the new event (opaque ids; the integration keeps them, not PLAN). */
    val people: List<String> = emptyList(),
    val description: String = "", val location: String = "", val reminder: Int? = null,
) {
    fun movedTo(first: LocalDate): Draft = copy(day = first, lastDay = first.plus(DatePeriod(days = day.daysUntil(lastDay))))

    fun addTo(store: app.pokeplan.app.GameStore, added: (PlanEvent) -> Unit = {}) {
        val event = if (allDay) store.addAllDayEvent(title, day, lastDay, color, repeat)
        else store.addEvent(title, day, LocalTime(start / 60, start % 60), minutes, color, repeat).also { e -> companion?.let { store.setEventCompanion(e.id, it) } }
        if (description.isNotBlank() || location.isNotBlank() || reminder != null) store.setEventDetails(event.id, description, location, reminder)
        added(event)
    }
}

internal data class DropTarget(val day: LocalDate, val start: Int, val minutes: Int)

internal class Anchor {
    var coords: LayoutCoordinates? = null
    fun root(local: Offset): Offset = coords?.takeIf { it.isAttached }?.localToRoot(local) ?: local
}

internal class Grid {
    var coords: LayoutCoordinates? = null
    var page: LayoutCoordinates? = null
    /** The part of the hours that is on screen: nothing is dropped on an hour hidden under the foot or above the head. */
    var viewport: LayoutCoordinates? = null
    var days: List<LocalDate> = emptyList()
    var firstMinute = 0
    var hourPx = 1f
    var drag by mutableStateOf<Drag?>(null)

    var scrolled by mutableStateOf(0)

    fun place(c: LayoutCoordinates) {
        coords = c
        if (drag != null) scrolled++
    }

    fun local(pointer: Offset): Offset? = coords?.takeIf { it.isAttached }?.let { pointer - it.positionInRoot() }

    fun minuteAt(y: Float): Int = firstMinute + (y / hourPx * 60).roundToInt()

    fun onScreen(pointer: Offset): Boolean {
        val v = viewport?.takeIf { it.isAttached } ?: return true
        val y = pointer.y - v.positionInRoot().y
        return y >= 0 && y <= v.size.height
    }

    fun target(d: Drag): DropTarget? {
        scrolled
        val c = coords?.takeIf { it.isAttached } ?: return null
        val p = local(d.pointer) ?: return null
        if (d.resize) {
            val day = d.item.day ?: return null
            val start = d.item.start ?: return null
            return DropTarget(day, start, DayTimeline.resized(start, minuteAt(p.y) - d.grabMinutes))
        }
        if (!onScreen(d.pointer)) return null
        if (p.x < 0 || p.x > c.size.width || p.y < -hourPx / 2 || p.y > c.size.height + hourPx / 2) return null
        val column = (p.x / (c.size.width.toFloat() / days.size)).toInt().coerceIn(0, days.lastIndex)
        return DropTarget(days[column], DayTimeline.snap(minuteAt(p.y) - d.grabMinutes), d.item.minutes)
    }
}

internal fun Modifier.dragToPlan(
    key: Any,
    anchor: Anchor,
    onStart: (local: Offset, size: IntSize) -> Unit,
    onMove: (root: Offset) -> Unit,
    onEnd: (dropped: Boolean) -> Unit,
): Modifier = onGloballyPositioned { anchor.coords = it }.pointerInput(key) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val start = if (down.type == PointerType.Mouse) awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
        else awaitLongPressOrCancellation(down.id)
        if (start == null) return@awaitEachGesture
        onStart(down.position, size)
        onMove(anchor.root(start.position))
        var moved = down.type == PointerType.Mouse
        val released = drag(start.id) { change ->
            change.consume()
            moved = true
            onMove(anchor.root(change.position))
        }
        onEnd(released && moved)
    }
}

@Composable
internal fun ArrowButton(symbol: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    PixelKey(onClick, Modifier.semantics { contentDescription = label }, key = Pixel.InkSoft, enabled = enabled, fill = true, sound = app.pokeplan.ui.Sfx.CURSOR, horizontal = Spacing.S) { look ->
        Text(symbol, style = MaterialTheme.typography.titleMedium, color = if (enabled) Pixel.Ink else look.ink)
    }
}

@Composable
internal fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        options.forEachIndexed { i, label -> app.pokeplan.ui.screens.TabButton(label, i == selected, { onSelect(i) }) }
    }
}

@Composable
private fun DayCell(day: LocalDate, today: LocalDate, chosen: Boolean, busy: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val isToday = day == today
    val accent = Pixel.Tone
    val ink = when { chosen -> app.pokeplan.ui.theme.onFill(accent); isToday -> accent; else -> Pixel.Ink }
    Column(
        modifier
            .defaultMinSize(minHeight = Spacing.Target)
            .clip(PixelShape)
            .background(if (chosen) accent else Color.Transparent)
            .clickable(role = Role.Button, onClickLabel = "Open the day", onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = (if (isToday) "Today, " else "") + day.short() + if (busy) ", has plans" else ""
                selected = chosen
            }
            .drawBehind { if (busy) dot(ink) }
            .padding(vertical = Spacing.S),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { DayCellText(day, ink) }
}

/** The mark of a day with plans: a small square under the number, inside the cell's own margin, so it never moves the text. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.dot(color: Color) {
    val side = 4.dp.toPx()
    drawRect(color, Offset((size.width - side) / 2, size.height - side - 2.dp.toPx()), androidx.compose.ui.geometry.Size(side, side))
}

/** The weekday over its number, the same in every strip of days. */
@Composable
internal fun ColumnScope.DayCellText(day: LocalDate, ink: Color) {
    Text(dayNames[day.dayOfWeek.ordinal], style = MaterialTheme.typography.bodyMedium, color = ink, maxLines = 1, softWrap = false)
    Spacer(Modifier.height(Spacing.XS))
    Text("${day.day}", style = MaterialTheme.typography.titleSmall, color = ink, maxLines = 1, softWrap = false)
}

/** The week strip above the Day view's hours. A sideways swipe (or the Menu) moves by a week. */
@Composable
internal fun DayHead(today: LocalDate, offset: Int, weekStart: kotlinx.datetime.DayOfWeek, busy: (LocalDate) -> Boolean, open: (Int) -> Unit) {
    val first = today.daysUntil(Periods.weekStartOf(today.plus(DatePeriod(days = offset)), weekStart))
    val current by androidx.compose.runtime.rememberUpdatedState(offset)
    val go by androidx.compose.runtime.rememberUpdatedState(open)
    val swipe = with(LocalDensity.current) { 48.dp.toPx() }
    Column(
        Modifier.fillMaxWidth().pointerInput(Unit) {
            var moved = 0f
            detectHorizontalDragGestures(onDragStart = { moved = 0f }, onDragEnd = { if (moved > swipe) go(current - 7) else if (moved < -swipe) go(current + 7) }) { change, amount ->
                change.consume(); moved += amount
            }
        },
    ) {
        // Away from this week the numbers alone would not say which one it is.
        val from = today.plus(DatePeriod(days = first))
        if (Periods.weekStartOf(today, weekStart) != from) Row(
            Modifier.fillMaxWidth().padding(start = Spacing.Page, end = Spacing.Page, top = Spacing.S),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Text("${from.dayMonth()} to ${from.plus(DatePeriod(days = 6)).dayMonth()}", Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleSmall)
            PixelButton("Today", { open(0) }, color = Pixel.InkSoft, compact = true)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.S, vertical = Spacing.S)) {
            (first until first + 7).forEach { i ->
                val day = today.plus(DatePeriod(days = i))
                DayCell(day, today, chosen = i == offset, busy = busy(day), { open(i) }, Modifier.weight(1f))
            }
        }
        HorizontalDivider(color = Pixel.Border)
    }
}

/** The Week view's days, its range in words and the keys that move it. */
@Composable
internal fun WeekHead(days: List<LocalDate>, today: LocalDate, offset: Int, narrow: Boolean, move: (Int) -> Unit, open: (LocalDate) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(start = Spacing.Page, end = Spacing.Page, top = Spacing.S),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Text("${days.first().dayMonth()} to ${days.last().dayMonth()}", Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleSmall)
            if (offset != 0) PixelButton("Today", { move(0) }, color = Pixel.InkSoft, compact = true)
            ArrowButton("‹", if (narrow) "Earlier days" else "Earlier week", enabled = true) { move(offset - 1) }
            ArrowButton("›", if (narrow) "Later days" else "Later week", enabled = true) { move(offset + 1) }
        }
        Row(Modifier.fillMaxWidth().padding(start = Spacing.Page + LabelWidth, end = Spacing.Page, top = Spacing.S, bottom = Spacing.S)) {
            days.forEach { day -> DayCell(day, today, chosen = day == today, busy = false, { open(day) }, Modifier.weight(1f)) }
        }
        HorizontalDivider(color = Pixel.Border)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AllDayRow(model: AppModel, plans: List<DayTimeline.Plan>, picked: String?, pick: (String) -> Unit) {
    if (plans.none { it.allDay.isNotEmpty() }) return
    val google = googleCalendars(model)
    Row(Modifier.fillMaxWidth().padding(bottom = Spacing.S), verticalAlignment = Alignment.Top) {
        Text(
            "all day", Modifier.width(LabelWidth).height(BarHeight).wrapContentHeight().padding(end = Spacing.S),
            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, textAlign = TextAlign.End, maxLines = 1, softWrap = false,
        )
        if (plans.size == 1) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BarGap)) {
                plans.single().allDay.forEach { e -> AllDayBar(e, e.id == picked, pick, Modifier.fillMaxWidth(), source = eventWith(model, e.id) ?: sourceOf(e, google).label) }
            }
        } else {
            val spans = plans.flatMap { it.allDay }.distinctBy { it.id }.map { DaySpan(it, it.start.date, it.lastDay) }
            val bars = SpanLayout.lay(spans, plans.map { it.day })
            val lanes = (bars.maxOfOrNull { it.lane } ?: -1) + 1
            BoxWithConstraints(Modifier.weight(1f).height(BarHeight * lanes + BarGap * (lanes - 1))) {
                val column = maxWidth / plans.size
                bars.forEach { b ->
                    AllDayBar(
                        b.item, b.item.id == picked, pick,
                        Modifier.offset(x = column * b.from, y = (BarHeight + BarGap) * b.lane).width(column * (b.to - b.from + 1) - 2.dp),
                        source = eventWith(model, b.item.id),
                    )
                }
            }
        }
    }
}

internal val BarHeight: androidx.compose.ui.unit.Dp
    @Composable get() = 32.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)

internal val BarGap = Spacing.XS

/** An event of whole days: a band of its colour with a solid edge, like the blocks among the hours. [small] is Month's, a solid bar. */
@Composable
internal fun AllDayBar(e: CalendarEvent, selected: Boolean, pick: (String) -> Unit, modifier: Modifier = Modifier, small: Boolean = false, source: String? = null) {
    val color = eventColor(e)
    val tap = Modifier.then(if (e.isOpenable) Modifier.clickable(role = Role.Button, onClickLabel = "${if (e.isOwn) "Edit" else "Open"} ${e.shownTitle}") { pick(e.id) } else Modifier)
        .semantics(mergeDescendants = true) { contentDescription = "All day: ${e.shownTitle}" + source?.let { ", $it" }.orEmpty() }
    if (small) {
        Text(
            e.shownTitle, modifier.height(MonthBarHeight).clip(PixelShape).background(color, PixelShape).then(tap).padding(horizontal = Spacing.Tight),
            style = MonthTextStyle, color = app.pokeplan.ui.theme.onFill(color), maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
        )
        return
    }
    Row(
        modifier.height(BarHeight).blockLook(color, fill = 0.18f, accent = 1f, selected).then(tap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(color))
        Text(
            e.shownTitle, Modifier.padding(start = Spacing.S), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Pixel.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        // With room for it, the bar says where the event comes from; a narrow one says it to a screen reader.
        // The title is measured first, so a long one is never cut short to make room for the source.
        if (source != null) Text(source, Modifier.weight(1f).padding(horizontal = Spacing.S), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun TrayChip(t: Task, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape = PixelShape
    val color = taskColor(t)
    Row(
        modifier
            .defaultMinSize(minHeight = Spacing.Target)
            .widthIn(max = 260.dp)
            .clip(shape)
            .background(if (selected) Pixel.Ink else color.copy(alpha = 0.12f), shape)
            .border(Sizes.Hairline, if (selected) Pixel.Ink else color.copy(alpha = 0.45f), shape)
            .clickable(role = Role.Button, onClickLabel = "Pick", onClick = onClick)
            .semantics { this.selected = selected }
            .padding(start = Spacing.S, end = Spacing.M),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        ItemIcon(taskIcon(t), size = Sizes.IconS, description = null)
        Text(
            t.title, style = MaterialTheme.typography.labelMedium, color = if (selected) Pixel.OnInk else Pixel.Ink,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        t.estimateMinutes?.let { Text("${it}m", style = MaterialTheme.typography.labelMedium, color = if (selected) Pixel.OnInk else Pixel.InkSoft) }
    }
}

@Composable
internal fun Hours(
    model: AppModel,
    plans: List<DayTimeline.Plan>,
    firstHour: Int,
    endHour: Int,
    compact: Boolean,
    picked: String?,
    pick: (String) -> Unit,
    own: Map<String, PlanEvent>,
        grid: Grid,
    drop: (Drag) -> Unit,
    /** An empty hour can be tapped with nothing picked too, to add an event there. */
    addAt: Boolean,
    onHour: (LocalDate, Int) -> Unit,
) {
    val hours = (firstHour until endHour).toList()
    val line = Pixel.Border
    val labelWidth = LabelWidth
    val google = googleCalendars(model)
    val picking = picked != null
    val origin = firstHour * 60
    val requester = remember { BringIntoViewRequester() }
    val margin = with(LocalDensity.current) { 48.dp.toPx() }
    val dragging = grid.drag != null
    LaunchedEffect(dragging) {
        while (dragging) {
            val d = grid.drag ?: break
            val c = grid.coords
            val p = grid.local(d.pointer)
            if (c != null && p != null && grid.onScreen(d.pointer)) requester.bringIntoView(Rect(0f, p.y - margin, c.size.width.toFloat(), p.y + margin))
            withFrameNanos { }
        }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = LabelLift)
            .height(HourHeight * hours.size)
            .drawBehind {
                val left = labelWidth.toPx()
                val hourPx = HourHeight.toPx()
                hours.indices.forEach { i ->
                    val y = hourPx * i
                    drawLine(line, Offset(left - Spacing.XS.toPx(), y), Offset(size.width, y), 1.dp.toPx())
                }
                drawLine(line, Offset(left, size.height), Offset(size.width, size.height), 1.dp.toPx())
            },
    ) {
        hours.forEachIndexed { i, h ->
            Text(
                clock(LocalTime(h, 0)),
                Modifier.offset(y = HourHeight * i - LabelLift).width(LabelWidth - Spacing.S),
                style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, textAlign = TextAlign.End, maxLines = 1,
            )
        }
        BoxWithConstraints(
            Modifier
                .padding(start = LabelWidth)
                .fillMaxSize()
                .bringIntoViewRequester(requester)
                .onGloballyPositioned { grid.place(it) },
        ) {
            val columnWidth = maxWidth / plans.size
            plans.forEachIndexed { column, plan ->
                val x = columnWidth * column
                Box(Modifier.offset(x = x).width(1.dp).fillMaxHeight().background(line))
                if (picking || addAt) {
                    hours.forEachIndexed { i, h ->
                        val label = (if (plans.size > 1) plan.day.short() + " " else "") + clock(LocalTime(h, 0))
                        Box(
                            Modifier
                                .offset(x = x, y = HourHeight * i)
                                .width(columnWidth)
                                .height(HourHeight)
                                .then(if (picking) Modifier.background(Pixel.Tone.copy(alpha = 0.06f)) else Modifier)
                                .clickable(role = Role.Button, onClickLabel = if (picking) "Plan at $label" else "Add an event at $label") { onHour(plan.day, h) }
                                .semantics { contentDescription = label },
                        )
                    }
                }
                plan.blocks.forEach { b -> key(b.task.id) {
                    val laneWidth = columnWidth / b.lanes
                    val height = (HourHeight * ((b.endMinute - b.startMinute) / 60f)).coerceAtLeast(28.dp)
                    TimelineBlock(
                        b, picked == b.task.id, compact || laneWidth < TwoColumnWidth, laneWidth >= MinTitleWidth, grid.drag?.item?.id == b.task.id, { pick(b.task.id) }, grid, drop,
                        Modifier
                            .offset(x = x + laneWidth * b.lane, y = HourHeight * ((b.startMinute - origin) / 60f))
                            .width(laneWidth)
                            .height(height)
                            .padding(end = Spacing.Tight, bottom = Spacing.Tight),
                    )
                } }
                plan.events.forEach { b -> key(b.event.id) {
                    val laneWidth = columnWidth / b.lanes
                    val height = (HourHeight * ((b.endMinute - b.startMinute) / 60f)).coerceAtLeast(28.dp)
                    val mine = own[b.event.id]?.takeIf { b.event.isOwn }
                    EventBlock(
                        b, sourceOf(b.event, google), eventWith(model, b.event.id), compact, laneWidth >= MinTitleWidth, mine, picked == b.event.id, grid.drag?.item?.id == b.event.id, { pick(b.event.id) }, grid, drop,
                        Modifier
                            .offset(x = x + laneWidth * b.lane, y = HourHeight * ((b.startMinute - origin) / 60f))
                            .width(laneWidth)
                            .height(height)
                            .padding(end = Spacing.Tight, bottom = Spacing.Tight),
                    )
                } }
                if (plan.day == model.store.today) {
                    val now = model.store.now.time.let { it.hour * 60 + it.minute }
                    if (now >= origin && now < endHour * 60) {
                        val y = HourHeight * ((now - origin) / 60f)
                        Box(Modifier.offset(x = x, y = y - 1.dp).width(columnWidth).height(2.dp).background(Pixel.Red))
                        Box(Modifier.offset(x = x - 5.dp, y = y - 5.dp).size(10.dp).background(Pixel.Red, PixelShape))
                    }
                }
            }
            grid.drag?.let { grid.target(it) }?.let { target ->
                val column = grid.days.indexOf(target.day).takeIf { it >= 0 } ?: return@let
                if (target.start < origin || target.start >= endHour * 60) return@let
                Box(
                    Modifier
                        .offset(x = columnWidth * column, y = HourHeight * ((target.start - origin) / 60f))
                        .width(columnWidth)
                        .height((HourHeight * (target.minutes / 60f)).coerceAtLeast(28.dp))
                        .padding(end = Spacing.Tight, bottom = Spacing.Tight)
                        .background(Pixel.Ink.copy(alpha = 0.08f), blockShape)
                        .border(Sizes.Line, Pixel.Ink, blockShape),
                )
            }
        }
    }
}

private val MinTitleWidth = 36.dp
private val TwoColumnWidth = 80.dp

private val ResizeEdge = 12.dp

@Composable
private fun TimelineBlock(
    block: DayTimeline.Block,
    selected: Boolean,
    compact: Boolean,
    wide: Boolean,
    lifted: Boolean,
    onClick: () -> Unit,
    grid: Grid,
    drop: (Drag) -> Unit,
    modifier: Modifier,
) {
    val t = block.task
    val color = taskColor(t)
    val start = LocalTime(block.startMinute / 60, block.startMinute % 60)
    val anchor = remember { Anchor() }
    val edge = with(LocalDensity.current) { ResizeEdge.toPx() }
    Box(
        modifier
            .alpha(if (lifted) 0.4f else 1f)
            .blockLook(color, fill = if (t.isOpen) 0.2f else 0.08f, accent = if (t.isOpen) 1f else 0.4f, selected)
            .semantics(mergeDescendants = true) {
                contentDescription = "${clock(start)} ${t.title}, ${duration(block.endMinute - block.startMinute)}" + if (t.isOpen) "" else ", done"
            }
            .let { if (t.isOpen) it.clickable(role = Role.Button, onClickLabel = "Pick", onClick = onClick) else it }
            .let {
                if (!t.isOpen) it
                else it.dragToPlan(
                    t, anchor,
                    onStart = { local, size ->
                        val resize = local.y >= size.height - edge
                        val reference = if (resize) block.endMinute else block.startMinute
                        val grab = grid.local(anchor.root(local))?.let { p -> grid.minuteAt(p.y) - reference } ?: 0
                        grid.drag = Drag(t.item(), resize, grab, anchor.root(local))
                    },
                    onMove = { grid.drag?.pointer = it },
                    onEnd = { dropped -> grid.drag?.let { if (dropped) drop(it) }; grid.drag = null },
                )
            }
            .padding(start = if (compact) 2.dp else Spacing.S, end = if (compact) 1.dp else Spacing.XS, top = 2.dp, bottom = 2.dp),
    ) {
        val minutes = block.endMinute - block.startMinute
        val strike = if (t.isOpen) TextDecoration.None else TextDecoration.LineThrough
        if (compact) {
            Column {
                ItemIcon(taskIcon(t), size = 18.dp, description = null)
                if (minutes >= 45 && wide) BlockTitle(t.title, if (t.isOpen) Pixel.Ink else Pixel.InkSoft, lines = 1, strike, small = true)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                ItemIcon(taskIcon(t), size = Sizes.IconS, description = null)
                Column {
                    BlockTitle(t.title, if (t.isOpen) Pixel.Ink else Pixel.InkSoft, lines = if (minutes >= 60) 2 else 1, strike)
                    if (minutes >= 45) BlockTime(start, block.endMinute)
                }
            }
        }
        if (selected && t.isOpen) {
            Box(Modifier.align(Alignment.BottomCenter).width(16.dp).height(3.dp).background(Pixel.Ink, androidx.compose.ui.graphics.RectangleShape))
        }
    }
}

@Composable
private fun EventBlock(
    block: DayTimeline.EventBlock,
    source: EntrySource,
    /** The people tied to it, named in place of its source. */
    with: String?,
    compact: Boolean,
    wide: Boolean,
    own: PlanEvent?,
    selected: Boolean,
    lifted: Boolean,
    onClick: () -> Unit,
    grid: Grid,
    drop: (Drag) -> Unit,
    modifier: Modifier,
) {
    val e = block.event
    val color = eventColor(e)
    val start = LocalTime(block.startMinute / 60, block.startMinute % 60)
    val end = if (block.endMinute >= 24 * 60) LocalTime(0, 0) else LocalTime(block.endMinute / 60, block.endMinute % 60)
    val anchor = remember { Anchor() }
    val edge = with(LocalDensity.current) { ResizeEdge.toPx() }
    Box(
        modifier
            .alpha(if (lifted) 0.4f else 1f)
            .blockLook(color, fill = if (own != null) 0.18f else 0.12f, accent = if (own != null) 1f else 0.7f, selected)
            .semantics(mergeDescendants = true) {
                contentDescription = "${source.label}: ${e.shownTitle}, ${clock(start)} to ${clock(end)}" +
                    (own?.repeat?.let { ", repeats ${it.label.lowercase()}" } ?: "") + with?.let { ", $it" }.orEmpty()
            }
            .let {
                if (own == null) { if (e.isDevice) it.clickable(role = Role.Button, onClickLabel = "Open ${e.shownTitle}", onClick = onClick) else it }
                else it.clickable(role = Role.Button, onClickLabel = "Open ${e.shownTitle}", onClick = onClick).dragToPlan(
                    own, anchor,
                    onStart = { local, size ->
                        val resize = local.y >= size.height - edge
                        val reference = if (resize) block.endMinute else block.startMinute
                        val grab = grid.local(anchor.root(local))?.let { p -> grid.minuteAt(p.y) - reference } ?: 0
                        grid.drag = Drag(own.item(), resize, grab, anchor.root(local))
                    },
                    onMove = { grid.drag?.pointer = it },
                    onEnd = { dropped -> grid.drag?.let { if (dropped) drop(it) }; grid.drag = null },
                )
            }
            .padding(start = if (compact) 2.dp else Spacing.S, end = if (compact) 1.dp else Spacing.XS, top = 2.dp, bottom = 2.dp),
    ) {
        val minutes = block.endMinute - block.startMinute
        val ink = if (own != null) Pixel.Ink else Pixel.InkSoft
        if (compact) {
            if (minutes >= 30 && wide) BlockTitle(e.shownTitle, ink, lines = 1, TextDecoration.None, small = true)
        } else {
            Column {
                BlockTitle(e.shownTitle, ink, lines = if (minutes >= 90) 2 else 1, TextDecoration.None)
                if (minutes >= 45) BlockTime(start, block.endMinute, with ?: source.label)
            }
        }
        if (selected) {
            Box(Modifier.align(Alignment.BottomCenter).width(16.dp).height(3.dp).background(Pixel.Ink, androidx.compose.ui.graphics.RectangleShape))
        }
    }
}

private val LabelLift = 9.dp

private fun Modifier.blockLook(color: Color, fill: Float, accent: Float, selected: Boolean): Modifier = this
    .clip(blockShape)
    .background(color.copy(alpha = fill), blockShape)
    .border(if (selected) Sizes.Line else Sizes.Hairline, if (selected) Pixel.Ink else color.copy(alpha = accent), blockShape)

@Composable
private fun BlockTitle(title: String, color: Color, lines: Int, decoration: TextDecoration, small: Boolean = false) {
    Text(
        title,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.SemiBold, textDecoration = decoration, lineHeight = 18.sp,
        ),
        color = color,
        maxLines = lines.coerceAtLeast(1),
        softWrap = !small,
        overflow = if (small) TextOverflow.Clip else TextOverflow.Ellipsis,
    )
}

@Composable
private fun BlockTime(start: LocalTime, endMinute: Int, source: String? = null) {
    val end = if (endMinute >= 24 * 60) LocalTime(0, 0) else LocalTime(endMinute / 60, endMinute % 60)
    Text(
        "${clock(start)} to ${clock(end)}" + source?.let { ", $it" }.orEmpty(),
        style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}
