package app.pokeplan.ui.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import app.pokeplan.ui.theme.PmdFont
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.pokeplan.app.gear.GearTimers
import app.pokeplan.app.gear.timerAdd
import app.pokeplan.app.gear.stopwatchLap
import app.pokeplan.app.gear.stopwatchPause
import app.pokeplan.app.gear.stopwatchReset
import app.pokeplan.app.gear.stopwatchStart
import app.pokeplan.app.gear.timerPause
import app.pokeplan.app.gear.timerStart
import app.pokeplan.app.gear.timersDismissFinished
import app.pokeplan.app.gear.timersTick
import app.pokeplan.plan.TaskState
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Place
import app.pokeplan.ui.gear.CalcEngine
import app.pokeplan.ui.gear.CalcResult
import app.pokeplan.ui.gear.Currencies
import app.pokeplan.ui.gear.WorldClock
import app.pokeplan.ui.gear.formatStopwatch
import app.pokeplan.ui.gear.formatTimer
import app.pokeplan.ui.gear.ratesFreshness
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.PmdText
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.delay
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlinx.datetime.toLocalDateTime
import app.pokeplan.app.plan.todayTasks

internal class Shortcut(val label: String, val dim: Boolean, val icon: @Composable () -> Unit, val hint: String = "", val onHold: (() -> Unit)? = null, val showLabel: Boolean = true, val onClick: () -> Unit)

private val ITEM_SIZE = 48.dp

private val APP_SIZE = 40.dp

@Composable
internal fun shortcutOf(kind: PanelKind, arg: String, label: String, pe: PanelEnv): Shortcut? = when (kind) {
    PanelKind.ACTION, PanelKind.MODULE -> PanelTarget.of(arg)?.let { t ->
        Shortcut(label.ifBlank { t.short }, false, { ItemIcon(t.icon, size = ITEM_SIZE, description = null) }) {
            if (t.place == null) { pe.close(); pe.allApps() } else { pe.host.openTarget(t); pe.close() }
        }
    }
    PanelKind.APP -> {
        val app = PanelRole.of(arg)?.resolve(pe.apps) ?: pe.apps.firstOrNull { it.key == arg }
        val name = label.ifBlank { PanelRole.of(arg)?.label ?: app?.label ?: "Choose an app" }
        if (app == null) Shortcut(name, true, { Glyph("layout", Color.White.copy(alpha = 0.6f), size = 32.dp) }, hint = if (arg.isBlank()) "" else "Not installed") {}
        else appShortcut(pe, app, name)
    }
    PanelKind.LINK -> {
        val safe = PanelLinks.safe(arg)
        Shortcut(label.ifBlank { if (safe == null) "Choose a link" else "Link" }, safe == null, { ItemIcon("oaks-parcel", size = ITEM_SIZE, description = null) }) { safe?.let { pe.host.openLink(it); pe.close() } }
    }
    else -> null
}

internal fun appShortcut(pe: PanelEnv, app: LauncherApp, name: String, item: String? = null, showLabel: Boolean = true, onRemove: (() -> Unit)? = null): Shortcut {
    val size = if (pe.w.prefs.bigIcons) ITEM_SIZE else APP_SIZE
    return Shortcut(
        name, false, { if (item != null) ItemIcon(item, size = size, description = null) else AppIcon(pe.host, app.key, size) },
        onHold = { pe.w.onHoldInPanel(app, onRemove) }, showLabel = showLabel,
    ) { pe.host.open(app.key); pe.close() }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun Modifier.shortcutClicks(pe: PanelEnv, s: Shortcut, onHeld: () -> Unit): Modifier = combinedClickable(
    role = Role.Button,
    onClick = { if (!pe.editing) s.onClick() },
    onLongClick = s.onHold?.let { hold -> { if (!pe.editing) { onHeld(); hold() } } },
)

@Composable
internal fun PanelButton(pe: PanelEnv, half: Boolean, s: Shortcut, modifier: Modifier = Modifier) {
    val sound = app.pokeplan.ui.LocalUiSound.current
    val held = { sound(app.pokeplan.ui.Sfx.LONG_PRESS) }
    PmdBox(pe.pixel, modifier.fillMaxWidth(), compact = half) {
        if (half) Column(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).shortcutClicks(pe, s, held).semantics(mergeDescendants = true) { contentDescription = s.label },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            s.icon()
            Spacer(Modifier.height(Spacing.XS))
            PmdText(s.label, pe.pixel, alpha = if (s.dim) 0.6f else 1f, maxLines = 2)
            if (s.hint.isNotEmpty()) PmdText(s.hint, pe.pixel, alpha = 0.5f)
        } else Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).shortcutClicks(pe, s, held).semantics(mergeDescendants = true) { contentDescription = s.label },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            s.icon()
            Column {
                PmdText(s.label, pe.pixel, alpha = if (s.dim) 0.6f else 1f)
                if (s.hint.isNotEmpty()) PmdText(s.hint, pe.pixel, alpha = 0.5f)
            }
        }
    }
}

@Composable
internal fun IconRow(items: List<Shortcut>, pe: PanelEnv, top: androidx.compose.ui.unit.Dp = Spacing.BoxY) {
    val flush = LocalFlushRows.current
    val sound = app.pokeplan.ui.LocalUiSound.current
    val labelHeight = (PmdFont.LINE * 2 * pe.pixel / LocalDensity.current.density).dp
    Column(Modifier.fillMaxWidth().padding(start = Spacing.L, end = Spacing.L, top = if (flush && top == Spacing.BoxY) 0.dp else top, bottom = if (flush) 0.dp else Spacing.BoxY), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        items.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { s ->
                    Column(
                        Modifier.weight(1f).defaultMinSize(minHeight = 56.dp).shortcutClicks(pe, s) { sound(app.pokeplan.ui.Sfx.LONG_PRESS) }.semantics(mergeDescendants = true) { contentDescription = s.label },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.S),
                    ) {
                        Box(Modifier.size(ITEM_SIZE), contentAlignment = Alignment.Center) { s.icon() }
                        if (s.showLabel) Box(Modifier.fillMaxWidth().then(if (flush) Modifier else Modifier.height(labelHeight)).padding(horizontal = Spacing.XS), contentAlignment = Alignment.TopCenter) {
                            PmdText(s.label, pe.pixel, modifier = if (flush) Modifier else Modifier.wrapContentHeight(Alignment.Top, unbounded = true), alpha = if (s.dim) 0.6f else 1f, maxLines = 2, center = true)
                        }
                    }
                }
                repeat(4 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
internal fun PanelCard(pe: PanelEnv, modifier: Modifier = Modifier, half: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val edge = if (LocalFlushRows.current) 0.dp else Spacing.XS
    PmdBox(pe.pixel, modifier.fillMaxWidth(), compact = half) { Column(Modifier.fillMaxWidth().padding(vertical = edge), verticalArrangement = Arrangement.spacedBy(Spacing.XS), content = content) }
}

@Composable
internal fun PanelChip(pe: PanelEnv, text: String, selected: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.defaultMinSize(minHeight = 40.dp).background(Color.White.copy(alpha = if (selected) 0.32f else 0.14f), PixelShape).clickable(role = Role.Button, onClick = onClick).padding(horizontal = Spacing.M),
        contentAlignment = Alignment.Center,
    ) { PmdText(text, pe.pixel) }
}

@Composable
internal fun PanelTile(c: PanelComponent, pe: PanelEnv) {
    val half = c.size == PanelSize.HALF
    when (c.kind) {
        PanelKind.ACTION, PanelKind.MODULE, PanelKind.APP, PanelKind.LINK -> shortcutOf(c.kind, c.arg, c.label, pe)?.let { PanelButton(pe, half, it) }
        PanelKind.GROUP -> GroupTile(c, pe)
        PanelKind.WORLD_CLOCK -> ClockTile(c, pe)
        PanelKind.CURRENCY -> CurrencyTile(c, pe)
        PanelKind.TRIP -> TripTile(c, pe)
        PanelKind.CALCULATOR -> CalculatorTile(c, pe)
        PanelKind.TIMER -> TimerTile(c, pe)
        PanelKind.NEXT -> NextTile(c, pe)
        PanelKind.ACTIVITY -> ActivityTile(c, pe)
        PanelKind.AGENDA -> WidgetBody(WidgetSlot(WidgetArea.TODAY, WidgetKind.AGENDA, "", if (c.size == PanelSize.TALL) WidgetSize.LARGE else WidgetSize.MEDIUM), pe.w)
        PanelKind.WEATHER -> if (c.size == PanelSize.TALL || pe.w.forecast == null) WidgetBody(WidgetSlot(WidgetArea.TODAY, WidgetKind.FORECAST, "", WidgetSize.LARGE), pe.w) else WeatherTile(c, pe)
        PanelKind.CHECKLIST -> ChecklistTile(c, pe)
        PanelKind.STOPWATCH -> StopwatchTile(c, pe)
        PanelKind.DICE -> DiceTile(c, pe)
        PanelKind.UNITS -> UnitsTile(c, pe)
        PanelKind.BATTERY -> BatteryTile(c, pe)
        PanelKind.FOCUS_NOW -> FocusTile(c, pe)
        PanelKind.CLOCK_CARD -> WidgetBody(WidgetSlot(WidgetArea.TODAY, WidgetKind.CLOCK), pe.w)
        PanelKind.BUDDY -> WidgetBody(WidgetSlot(WidgetArea.TODAY, WidgetKind.BUDDY), pe.w)
        PanelKind.DATES -> WidgetBody(WidgetSlot(WidgetArea.TODAY, WidgetKind.DATES, "", if (c.size == PanelSize.TALL) WidgetSize.LARGE else WidgetSize.MEDIUM), pe.w)
        PanelKind.CALENDAR -> WidgetBody(WidgetSlot(WidgetArea.TODAY, WidgetKind.CALENDAR, "", if (c.size == PanelSize.TALL) WidgetSize.LARGE else WidgetSize.MEDIUM), pe.w)
        PanelKind.APPS -> AppsTile(c, pe)
        PanelKind.FAVORITES -> FavoritesTile(c, pe)
        PanelKind.OFTEN -> WidgetBody(WidgetSlot(WidgetArea.TODAY, WidgetKind.OFTEN, "", if (c.size == PanelSize.TALL) WidgetSize.LARGE else WidgetSize.MEDIUM), pe.w)
    }
}

internal fun panelHasContent(c: PanelComponent, pe: PanelEnv): Boolean = when (c.kind) {
    PanelKind.NEXT -> nextUp(pe.model) != null
    PanelKind.AGENDA -> pe.todayCount() > 0
    PanelKind.WEATHER -> pe.w.forecast != null
    PanelKind.CHECKLIST -> checklistOf(c, pe)?.second?.isNotEmpty() == true
    PanelKind.LINK -> PanelLinks.safe(c.arg) != null
    PanelKind.APP -> (PanelRole.of(c.arg)?.resolve(pe.apps) ?: pe.apps.firstOrNull { it.key == c.arg }) != null
    PanelKind.GROUP -> c.items.isNotEmpty()
    PanelKind.BATTERY -> pe.w.battery != null
    PanelKind.FOCUS_NOW -> pe.model.data.focus != null
    PanelKind.TRIP -> PanelTrip.decode(c.arg).name.isNotBlank()
    PanelKind.FAVORITES -> LauncherList.pinned(pe.apps, pe.w.prefs).isNotEmpty()
    PanelKind.APPS -> true
    PanelKind.OFTEN -> pe.w.prefs.suggested(pe.apps).isNotEmpty()
    else -> true
}

@Composable
private fun TileHeading(pe: PanelEnv, text: String) =
    PmdText(text, pe.pixel, Modifier.padding(start = Spacing.BoxX, end = Spacing.BoxX, top = if (LocalFlushRows.current) 0.dp else Spacing.BoxY), alpha = 0.7f)

@Composable
private fun GroupTile(c: PanelComponent, pe: PanelEnv) {
    Column(Modifier.fillMaxWidth()) {
        TileHeading(pe, c.label.ifBlank { "Group" })
        if (c.items.isEmpty()) PmdText("Nothing in this group yet", pe.pixel, Modifier.padding(horizontal = Spacing.BoxX, vertical = Spacing.M), alpha = 0.7f)
        else IconRow(c.items.mapNotNull { shortcutOf(it.kind, it.arg, it.label, pe) }, pe, top = Spacing.S)
    }
}

internal fun panelApps(c: PanelComponent, pe: PanelEnv): List<LauncherApp> {
    val byKey = pe.apps.associateBy { it.key }
    return c.appKeys.mapNotNull { byKey[it] }.filter { it.key !in pe.w.prefs.hidden }
}

private fun gridShortcut(pe: PanelEnv, app: LauncherApp, onRemove: (() -> Unit)? = null) =
    appShortcut(pe, app, app.label, pe.w.prefs.icons[app.key], pe.w.prefs.appNames, onRemove)

@Composable
private fun AppsTile(c: PanelComponent, pe: PanelEnv) {
    Column(Modifier.fillMaxWidth()) {
        TileHeading(pe, c.label.ifBlank { PanelKind.APPS.label })
        val apps = panelApps(c, pe)
        val items = apps.map { a -> gridShortcut(pe, a) { pe.edit { it.toggleApp(pe.layoutId, c.id, a.key) } } }
        val add = Shortcut("Add apps", false, { Glyph("plus", Color.White, size = 32.dp) }) { pe.configure(c.id) }
        IconRow(items.ifEmpty { listOf(add) }, pe, top = Spacing.S)
    }
}

private const val FAVORITES_SHOWN = 8

@Composable
private fun FavoritesTile(c: PanelComponent, pe: PanelEnv) {
    var all by remember(c.id) { mutableStateOf(false) }
    val apps = LauncherList.pinned(pe.apps, pe.w.prefs)
    val shown = if (all || c.size == PanelSize.TALL) apps else apps.take(FAVORITES_SHOWN)
    Column(Modifier.fillMaxWidth()) {
        TileHeading(pe, c.label.ifBlank { PanelKind.FAVORITES.label })
        if (apps.isEmpty()) PmdText("Press and hold an app in All apps to pin it", pe.pixel, Modifier.padding(horizontal = Spacing.BoxX, vertical = Spacing.M), alpha = 0.7f, maxLines = 3)
        else IconRow(shown.map { gridShortcut(pe, it) }, pe, top = Spacing.S)
        if (apps.size > shown.size) Box(Modifier.padding(start = Spacing.BoxX, bottom = Spacing.S)) { PanelChip(pe, "${apps.size - shown.size} more") { all = true } }
    }
}

@Composable
private fun ClockTile(c: PanelComponent, pe: PanelEnv) {
    val now by produceState(pe.model.store.nowMillis) { while (true) { delay(15_000); value = pe.model.store.nowMillis } }
    val home = TimeZone.currentSystemDefault()
    val instant = Instant.fromEpochMilliseconds(now)
    val today = instant.toLocalDateTime(home).date
    val trip = pe.layout.trip
    val ids = c.arg.split(',').map { it.trim() }.filter { it.isNotEmpty() && (it != PanelTrip.CLOCK_ID || trip?.timeZone?.isNotBlank() == true) }.ifEmpty { listOf("local", "UTC") }.take(if (c.size == PanelSize.TALL) 4 else 2)
    PanelCard(pe) {
        PmdText(c.label.ifBlank { "World clock" }, pe.pixel, alpha = 0.7f)
        ids.forEach { id ->
            val zone = when (id) { "local" -> home.id; PanelTrip.CLOCK_ID -> trip?.timeZone?.takeIf { it.isNotBlank() } ?: return@forEach; else -> id }
            val r = WorldClock.reading(zone, instant) ?: return@forEach
            val day = WorldClock.dayWord(r.time.date, today)
            Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 32.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Box(Modifier.weight(1f)) { PmdText(when (id) { "local" -> "Here"; PanelTrip.CLOCK_ID -> trip?.name.orEmpty(); else -> r.name }, pe.pixel) }
                if (day != "today") PmdText(day, pe.pixel, alpha = 0.7f)
                PmdText(AppFormats.time(r.time.hour, r.time.minute), pe.pixel)
            }
        }
    }
}

@Composable
private fun TripTile(c: PanelComponent, pe: PanelEnv) {
    val t = PanelTrip.decode(c.arg)
    val now by produceState(pe.model.store.nowMillis) { while (true) { delay(15_000); value = pe.model.store.nowMillis } }
    val here = TimeZone.currentSystemDefault()
    val instant = Instant.fromEpochMilliseconds(now)
    val local = t.timeZone.takeIf { it.isNotBlank() }?.let { WorldClock.reading(it, instant) }
    val hereOffset = here.offsetAt(instant).totalSeconds / 60
    PanelCard(pe) {
        PmdText(c.label.ifBlank { "Trip" }, pe.pixel, alpha = 0.7f)
        if (t.name.isBlank()) PmdText("No trip set. Use the pencil to set a destination.", pe.pixel, alpha = 0.8f, maxLines = 3)
        else {
            PmdText(t.name, pe.pixel, maxLines = 2)
            t.dayLine(instant.toLocalDateTime(here).date).takeIf { it.isNotEmpty() }?.let { PmdText(it, pe.pixel, alpha = 0.8f) }
            local?.let {
                val d = it.offsetMinutes - hereOffset
                val gap = kotlin.math.abs(d).let { m -> "${m / 60}" + (if (m % 60 != 0) ":" + (m % 60).toString().padStart(2, '0') else "") + " h" }
                val ahead = if (d == 0) "same time as here" else if (d > 0) "$gap ahead" else "$gap behind"
                PmdText("Local ${AppFormats.time(it.time.hour, it.time.minute)}, $ahead", pe.pixel, alpha = 0.8f, maxLines = 2)
            }
            if (t.currency.isNotBlank()) PmdText("Money: ${t.currency}", pe.pixel, alpha = 0.8f)
            if (t.language.isNotBlank()) PmdText("Language: ${t.language}", pe.pixel, alpha = 0.8f)
        }
    }
}

@Composable
private fun CurrencyTile(c: PanelComponent, pe: PanelEnv) {
    val data = pe.model.data
    val rates = data.gearRates
    val home = data.gear.homeCurrency
    val parts = c.arg.split('>')
    val tripCurrency = pe.layout.trip?.currency?.takeIf { c.arg.isBlank() && it.isNotBlank() && it != home }
    val first = parts.getOrNull(0)?.trim().orEmpty().ifEmpty { home }
    val second = tripCurrency ?: parts.getOrNull(1)?.trim().orEmpty().ifEmpty { data.gear.currencyBoard.firstOrNull { it != first } ?: "USD" }
    var swapped by remember(c.id) { mutableStateOf(false) }
    var text by remember(c.id) { mutableStateOf("100") }
    val from = if (swapped) second else first
    val to = if (swapped) first else second
    PanelCard(pe) {
        PmdText(c.label.ifBlank { "Currency" }, pe.pixel, alpha = 0.7f)
        if (rates == null) {
            PmdText("No rates yet. Open Gear's currency converter once to fetch them.", pe.pixel, alpha = 0.8f, maxLines = 3)
            PanelChip(pe, "Open Gear") { if (!pe.editing) { pe.host.openTarget(PanelTarget.GEAR); pe.close() } }
        } else {
            val amount = (CalcEngine.evaluate(text.replace(',', '.')) as? CalcResult.Value)?.value
            val rate = Currencies.rate(from, to, rates, home, data.gear.manualRates)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Box(Modifier.weight(1f)) { PmdField(text, { text = it.take(20) }, from) }
                PanelChip(pe, "$from to $to") { swapped = !swapped }
            }
            PmdText(if (amount == null || rate == null) "$to: no rate" else "${Currencies.plain(amount * rate, to)} $to", pe.pixel)
            if (c.size == PanelSize.TALL && rate != null) {
                PmdText("1 $from = ${CalcEngine.formatSignificant(rate, 6)} $to", pe.pixel, alpha = 0.7f)
                val age = ratesFreshness(rates, pe.model.store.nowMillis)
                if (age.isNotBlank()) PmdText(age, pe.pixel, alpha = 0.7f, maxLines = 2)
            }
        }
    }
}

private val KEYS = listOf(
    listOf("C", "(", ")", "/"), listOf("7", "8", "9", "*"), listOf("4", "5", "6", "-"), listOf("1", "2", "3", "+"), listOf("0", ".", "<", "="),
)

@Composable
private fun CalculatorTile(c: PanelComponent, pe: PanelEnv) {
    var expr by remember(c.id) { mutableStateOf("") }
    val result = if (expr.isBlank()) null else (CalcEngine.evaluate(expr.replace(',', '.')) as? CalcResult.Value)?.value
    PanelCard(pe) {
        PmdText(c.label.ifBlank { "Calculator" }, pe.pixel, alpha = 0.7f)
        PmdField(expr, { expr = it.take(60) }, "Calculate")
        if (result != null) PmdText("= " + CalcEngine.format(result, group = true), pe.pixel)
        if (c.size == PanelSize.TALL) KEYS.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                row.forEach { k ->
                    PanelChip(pe, if (k == "<") "del" else k, modifier = Modifier.weight(1f)) {
                        expr = when (k) {
                            "C" -> ""
                            "<" -> expr.dropLast(1)
                            "=" -> result?.let { CalcEngine.format(it) } ?: expr
                            else -> (expr + k).take(60)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerTile(c: PanelComponent, pe: PanelEnv) {
    val store = pe.model.store
    val now by produceState(store.nowMillis) { while (true) { value = store.nowMillis; store.timersTick(); delay(1_000) } }
    val timers = pe.model.data.gear.timers
    val ringing = timers.filter { it.finished }
    PanelCard(pe) {
        PmdText(c.label.ifBlank { "Timer" }, pe.pixel, alpha = 0.7f)
        if (ringing.isNotEmpty()) {
            PmdText("Time is up: " + ringing.joinToString(", ") { it.label }, pe.pixel, maxLines = 2)
            PanelChip(pe, "Stop") { store.timersDismissFinished() }
        }
        timers.filter { !it.finished && (it.running || it.paused) }.forEach { t ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Box(Modifier.weight(1f)) { PmdText(t.label.ifBlank { "Timer" } + "  " + formatTimer(t.leftAt(now)), pe.pixel) }
                PanelChip(pe, if (t.running) "Pause" else "Resume") { if (t.running) store.timerPause(t.id) else store.timerStart(t.id) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            listOf(5, 10, 25).forEach { m ->
                PanelChip(pe, "$m min", modifier = Modifier.weight(1f)) { if (timers.size < GearTimers.MAX_TIMERS) store.timerAdd("", m * 60_000L)?.let { store.timerStart(it.id) } }
            }
        }
    }
}

internal class NextUp(val time: String, val title: String)

internal fun nextUp(model: AppModel): NextUp? {
    val store = model.store
    val today = store.today
    val at = Instant.fromEpochMilliseconds(store.nowMillis).toLocalDateTime(TimeZone.currentSystemDefault())
    val minute = at.hour * 60 + at.minute
    val event = model.data.events.flatMap { it.occurrences(today, today) }.filter { !it.allDay && it.start.hour * 60 + it.start.minute >= minute }.minByOrNull { it.start.hour * 60 + it.start.minute }
    val tasks = store.todayTasks().filter { it.state == TaskState.OPEN }
    val timed = tasks.filter { t -> t.plannedTime?.let { it.hour * 60 + it.minute >= minute } == true }.minByOrNull { it.plannedTime!!.hour * 60 + it.plannedTime!!.minute }
    val eventAt = event?.let { it.start.hour * 60 + it.start.minute }
    val taskAt = timed?.plannedTime?.let { it.hour * 60 + it.minute }
    return when {
        event != null && (taskAt == null || eventAt!! <= taskAt) -> NextUp(AppFormats.time(event.start.hour, event.start.minute), event.title)
        timed != null -> NextUp(AppFormats.time(timed.plannedTime!!.hour, timed.plannedTime!!.minute), timed.title)
        tasks.isNotEmpty() -> NextUp("Task", tasks.first().title)
        else -> null
    }
}

@Composable
private fun NextTile(c: PanelComponent, pe: PanelEnv) {
    val next = nextUp(pe.model)
    PanelCard(pe, half = c.size == PanelSize.HALF) {
        PmdText(c.label.ifBlank { "Next up" }, pe.pixel, alpha = 0.7f)
        if (next == null) PmdText("Nothing else today", pe.pixel, maxLines = 2)
        else if (c.size == PanelSize.HALF) {
            PmdText(next.time, pe.pixel, alpha = 0.8f)
            PmdText(next.title, pe.pixel, maxLines = 2)
        } else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            Box(Modifier.weight(1f)) { PmdText(next.title, pe.pixel, maxLines = 2) }
            PmdText(next.time, pe.pixel, alpha = 0.8f)
        }
    }
}

@Composable
private fun WeatherTile(c: PanelComponent, pe: PanelEnv) {
    val forecast = pe.w.forecast ?: return
    val now = "${degrees(forecast.temperature, pe.w.prefs.fahrenheit)}, ${WeatherCodes.label(forecast.code).lowercase()}"
    PanelCard(pe, Modifier.clickable(role = Role.Button, onClickLabel = "Open the forecast") { pe.close(); pe.w.onForecast() }, half = c.size == PanelSize.HALF) {
        PmdText(c.label.ifBlank { "Weather" }, pe.pixel, alpha = 0.7f)
        if (c.size == PanelSize.HALF) PmdText(now, pe.pixel, maxLines = 2)
        else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            Box(Modifier.weight(1f)) { PmdText(forecast.place.substringBefore(','), pe.pixel) }
            PmdText(now, pe.pixel)
        }
    }
}

@Composable
private fun ActivityTile(c: PanelComponent, pe: PanelEnv) {
    val store = pe.model.store
    val today = store.today
    val zone = TimeZone.currentSystemDefault()
    val done = pe.model.data.tasks.count { t -> t.completedAtMillis?.let { Instant.fromEpochMilliseconds(it).toLocalDateTime(zone).date == today } == true }
    val open = store.todayTasks().count { it.state == TaskState.OPEN }
    PanelCard(pe, half = c.size == PanelSize.HALF) {
        PmdText(c.label.ifBlank { "Today so far" }, pe.pixel, alpha = 0.7f)
        PmdText("$done done", pe.pixel)
        PmdText("$open to go", pe.pixel, alpha = 0.8f)
    }
}

internal fun checklistOf(c: PanelComponent, pe: PanelEnv): Pair<app.pokeplan.plan.TaskList, List<app.pokeplan.plan.Task>>? {
    val data = pe.model.data
    val list = data.lists.firstOrNull { !it.archived && it.id == c.arg } ?: data.lists.firstOrNull { !it.archived && c.arg.isNotBlank() && it.name.equals(c.arg, ignoreCase = true) } ?: return null
    return list to data.tasks.filter { it.listId == list.id && it.state == TaskState.OPEN }
}

@Composable
private fun ChecklistTile(c: PanelComponent, pe: PanelEnv) {
    val found = checklistOf(c, pe)
    val title = c.label.ifBlank { found?.first?.name ?: "Checklist" }
    PanelCard(pe, Modifier.clickable(role = Role.Button, enabled = !pe.editing) { pe.host.openApp(Place.PLANNER); pe.close() }) {
        if (found == null) {
            PmdText(title, pe.pixel, alpha = 0.7f)
            PmdText(if (c.arg.isBlank()) "Choose a Plan list" else "No Plan list called \"${c.arg}\"", pe.pixel, maxLines = 2)
        } else {
            PmdText("$title  ${found.second.size} open", pe.pixel, alpha = 0.8f)
            val shown = found.second.take(if (c.size == PanelSize.TALL) 8 else 3)
            if (shown.isEmpty()) PmdText("All done", pe.pixel)
            shown.forEach { PmdText("- " + it.title, pe.pixel, maxLines = 2) }
            if (found.second.size > shown.size) PmdText("${found.second.size - shown.size} more", pe.pixel, alpha = 0.7f)
        }
    }
}

@Composable
private fun StopwatchTile(c: PanelComponent, pe: PanelEnv) {
    val store = pe.model.store
    val watch = pe.model.data.gear.stopwatch
    val now by produceState(store.nowMillis, watch.running) { while (watch.running) { value = store.nowMillis; delay(100) }; value = store.nowMillis }
    PanelCard(pe) {
        PmdText(c.label.ifBlank { "Stopwatch" }, pe.pixel, alpha = 0.7f)
        PmdText(formatStopwatch(watch.elapsedAt(now)), pe.pixel)
        if (watch.laps.isNotEmpty()) PmdText("Lap ${watch.laps.size}  " + formatStopwatch(watch.laps.last()), pe.pixel, alpha = 0.7f)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PanelChip(pe, if (watch.running) "Pause" else if (watch.accumulatedMs > 0) "Resume" else "Start", modifier = Modifier.weight(1f)) { if (watch.running) store.stopwatchPause() else store.stopwatchStart() }
            PanelChip(pe, "Lap", modifier = Modifier.weight(1f)) { if (watch.running) store.stopwatchLap() }
            PanelChip(pe, "Reset", modifier = Modifier.weight(1f)) { if (!watch.running) store.stopwatchReset() }
        }
    }
}

@Composable
private fun DiceTile(c: PanelComponent, pe: PanelEnv) {
    var result by remember(c.id) { mutableStateOf("") }
    fun roll(spec: String) { result = app.pokeplan.ui.gear.Randomizer.roll(spec, kotlin.random.Random)?.let { r -> spec + ": " + (r.rolls.sum() + r.modifier) } ?: "" }
    PanelCard(pe, half = c.size == PanelSize.HALF) {
        PmdText(c.label.ifBlank { "Dice and coin" }, pe.pixel, alpha = 0.7f)
        PmdText(result.ifBlank { "Roll one" }, pe.pixel)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            PanelChip(pe, "d6", modifier = Modifier.weight(1f)) { roll("d6") }
            if (c.size != PanelSize.HALF) PanelChip(pe, "d20", modifier = Modifier.weight(1f)) { roll("d20") }
            if (c.size != PanelSize.HALF) PanelChip(pe, "d100", modifier = Modifier.weight(1f)) { roll("d100") }
            PanelChip(pe, "Coin", modifier = Modifier.weight(1f)) { result = if (kotlin.random.Random.nextBoolean()) "Heads" else "Tails" }
        }
    }
}

internal fun unitPair(arg: String): Pair<app.pokeplan.ui.gear.UnitInfo, app.pokeplan.ui.gear.UnitInfo> {
    val parts = arg.split('>')
    val a = parts.getOrNull(0)?.let { app.pokeplan.ui.gear.UnitCatalog.unit(it) }
    val b = parts.getOrNull(1)?.let { app.pokeplan.ui.gear.UnitCatalog.unit(it) }
    return if (a != null && b != null && a.category == b.category) a to b
    else app.pokeplan.ui.gear.UnitCatalog.unit("length:km")!! to app.pokeplan.ui.gear.UnitCatalog.unit("length:mi")!!
}

@Composable
private fun UnitsTile(c: PanelComponent, pe: PanelEnv) {
    val (first, second) = unitPair(c.arg)
    var swapped by remember(c.id) { mutableStateOf(false) }
    var text by remember(c.id) { mutableStateOf("1") }
    val from = if (swapped) second else first
    val to = if (swapped) first else second
    val amount = (CalcEngine.evaluate(text.replace(',', '.')) as? CalcResult.Value)?.value
    PanelCard(pe) {
        PmdText(c.label.ifBlank { "Units" }, pe.pixel, alpha = 0.7f)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Box(Modifier.weight(1f)) { PmdField(text, { text = it.take(20) }, from.symbol) }
            PanelChip(pe, "${from.symbol} to ${to.symbol}") { swapped = !swapped }
        }
        PmdText(if (amount == null) "-" else app.pokeplan.ui.gear.UnitCatalog.show(app.pokeplan.ui.gear.UnitCatalog.convert(amount, from, to), 4) + " " + to.symbol, pe.pixel)
        if (c.size == PanelSize.TALL && amount != null) {
            val others = app.pokeplan.ui.gear.UnitCatalog.category(from.category)?.units.orEmpty().filter { it != from && it != to }.take(3)
            others.forEach { u -> PmdText(app.pokeplan.ui.gear.UnitCatalog.show(app.pokeplan.ui.gear.UnitCatalog.convert(amount, from, u), 4) + " " + u.symbol, pe.pixel, alpha = 0.7f) }
        }
    }
}

@Composable
private fun BatteryTile(c: PanelComponent, pe: PanelEnv) {
    val b = pe.w.battery
    PanelCard(pe, half = c.size == PanelSize.HALF) {
        PmdText(c.label.ifBlank { "Battery" }, pe.pixel, alpha = 0.7f)
        if (b == null) PmdText("No reading", pe.pixel, alpha = 0.8f)
        else {
            PmdText("${b.percent} percent", pe.pixel)
            PmdText(if (b.charging) "Charging" else "On battery", pe.pixel, alpha = 0.8f)
        }
    }
}

@Composable
private fun FocusTile(c: PanelComponent, pe: PanelEnv) {
    val store = pe.model.store
    val session = pe.model.data.focus
    val now by produceState(store.nowMillis, session?.id) { while (session != null) { value = store.nowMillis; delay(1_000) }; value = store.nowMillis }
    PanelCard(pe, Modifier.clickable(role = Role.Button, enabled = !pe.editing) { pe.host.openApp(Place.FOCUS); pe.close() }, half = c.size == PanelSize.HALF) {
        PmdText(c.label.ifBlank { "Focus" }, pe.pixel, alpha = 0.7f)
        if (session == null) PmdText("No session. Tap to start one.", pe.pixel, maxLines = 2)
        else if (session.phase == app.pokeplan.plan.Phase.Running) {
            PmdText(if (session.countUp) formatTimer(session.focusedMillis(now)) + " so far" else formatTimer(session.startedAtMillis + session.durationMillis + session.pausedMillis - now) + " left", pe.pixel)
        } else PmdText("Paused", pe.pixel)
    }
}
