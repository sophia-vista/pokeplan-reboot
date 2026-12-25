package app.pokeplan.ui.launcher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.gear.Currencies
import app.pokeplan.ui.gear.WorldClock
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PmdText
import app.pokeplan.ui.theme.Spacing

@Composable
private fun Label(pe: PanelEnv, text: String) = PmdText(text, pe.pixel, Modifier.padding(top = Spacing.XS), alpha = 0.7f)

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun Chips(content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) { content() }
}

private val DAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

@Composable
internal fun LayoutsPage(pe: PanelEnv, onShown: (String) -> Unit) {
    val layout = pe.layout
    var name by remember(layout.id) { mutableStateOf(layout.name) }
    var confirmDelete by remember(layout.id) { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var scheduling by remember(layout.id) { mutableStateOf(false) }
    val full = pe.state.layouts.size >= PanelState.MAX_LAYOUTS
    fun time(minute: Int) = AppFormats.time(minute / 60, minute % 60)
    pe.state.layouts.forEach { l ->
        val opens = l.schedule?.summary(::time, app.pokeplan.ui.AppFormats.weekStart.ordinal + 1) ?: "By hand"
        PanelLine(pe, l.name, if (l.id == layout.id) "Now" else opens, chevron = false) {
            val (day, iso, minute) = pe.clock()
            pe.edit { it.pick(l.id, day, iso, minute) }
            onShown(l.id)
        }
    }
    Box(Modifier.padding(horizontal = Spacing.BoxX, vertical = Spacing.M)) {
        PanelChip(pe, if (full) "You have ${PanelState.MAX_LAYOUTS} layouts, the most there can be" else "Add a layout", modifier = Modifier.fillMaxWidth()) { if (!full) adding = !adding }
    }
    if (adding && !full) {
        PanelPresets.offered.forEach { m -> PanelLine(pe, m.label, "") { pe.edit { it.addLayout(m) }; adding = false; onShown("") } }
        PanelLine(pe, "Empty", "") { pe.edit { it.blankLayout("My panel") }; adding = false; onShown("") }
    }
    Column(Modifier.padding(horizontal = Spacing.BoxX, vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        PmdText(layout.name, pe.pixel, alpha = 0.7f)
        PmdField(name, { name = it.take(PanelState.MAX_NAME); pe.edit { s -> s.rename(layout.id, it) } }, "Name")
    }
    val sched = layout.schedule
    PanelLine(pe, "Opens by itself", if (sched == null) "Never" else sched.summary(::time, app.pokeplan.ui.AppFormats.weekStart.ordinal + 1)) { scheduling = !scheduling }
    if (scheduling) Column(Modifier.padding(horizontal = Spacing.BoxX, vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Chips { PanelChip(pe, if (sched == null) "Set a time" else "Stop opening by itself") { pe.edit { it.setSchedule(layout.id, if (sched == null) PanelSchedule(PanelSchedule.WORKDAYS, 9 * 60, 17 * 60) else null) } } }
        if (sched != null) {
            Chips {
                app.pokeplan.ui.AppFormats.display.week().map { it.ordinal to DAYS[it.ordinal] }.forEach { (i, d) ->
                    val day = i + 1
                    PanelChip(pe, d, selected = day in sched.days) {
                        val next = if (day in sched.days) sched.days - day else sched.days + day
                        pe.edit { it.setSchedule(layout.id, PanelSchedule.clamp(next, sched.fromMinute, sched.toMinute)) }
                    }
                }
            }
            TimeStepper(pe, "From", sched.fromMinute) { m -> pe.edit { it.setSchedule(layout.id, PanelSchedule.clamp(sched.days, m, sched.toMinute)) } }
            TimeStepper(pe, "Until", sched.toMinute) { m -> pe.edit { it.setSchedule(layout.id, PanelSchedule.clamp(sched.days, sched.fromMinute, m)) } }
            PmdText("In this window the panel opens on this layout unless you pick another.", pe.pixel, alpha = 0.6f, maxLines = 3)
        }
    }
    PanelLine(pe, "Spacing", layout.density.label, chevron = false) {
        pe.edit { it.setDensity(layout.id, PanelDensity.entries[(layout.density.ordinal + 1) % PanelDensity.entries.size]) }
    }
    PanelLine(pe, "Copy", "", chevron = false) { pe.edit { it.duplicate(layout.id) }; onShown("") }
    if (pe.state.layouts.size > 1) PanelLine(pe, if (confirmDelete) "Delete ${layout.name}?" else "Delete", "", tint = Pixel.Yellow) {
        if (confirmDelete) { pe.edit { it.deleteLayout(layout.id) }; onShown("") } else confirmDelete = true
    }
}

@Composable
private fun TimeStepper(pe: PanelEnv, label: String, minute: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Box(Modifier.weight(1f)) { PmdText("$label  ${AppFormats.time(minute / 60, minute % 60)}", pe.pixel) }
        PanelChip(pe, "-30 min") { onChange((minute - 30 + 1440) % 1440) }
        PanelChip(pe, "+30 min") { onChange((minute + 30) % 1440) }
    }
}

@Composable
internal fun PanelEditor(c: PanelComponent, pe: PanelEnv) {
    PanelCard(pe) {
        var label by remember(c.id) { mutableStateOf(c.label) }
        PmdField(label, { label = it.take(PanelState.MAX_LABEL); pe.edit { s -> s.setLabel(pe.layoutId, c.id, it) } }, "Name (optional)")
        when (c.kind) {
            PanelKind.WORLD_CLOCK -> ClockEditor(c, pe)
            PanelKind.CURRENCY -> CurrencyEditor(c, pe)
            PanelKind.CHECKLIST -> ChecklistEditor(c, pe)
            PanelKind.LINK -> LinkEditor(c, pe)
            PanelKind.APP -> AppEditor(c, pe)
            PanelKind.APPS -> AppsEditor(c, pe)
            PanelKind.GROUP -> GroupEditor(c, pe)
            PanelKind.UNITS -> UnitsEditor(c, pe)
            PanelKind.TRIP -> TripEditor(c, pe)
            else -> {}
        }
        c.kind.widget?.let { PmdText("Also a home-screen widget: the $it widget (add it from Android's widget picker).", pe.pixel, Modifier.padding(top = Spacing.XS), alpha = 0.6f, maxLines = 3) }
    }
}

@Composable
private fun ClockEditor(c: PanelComponent, pe: PanelEnv) {
    val ids = c.arg.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    var query by remember(c.id) { mutableStateOf("") }
    fun set(next: List<String>) = pe.edit { it.setArg(pe.layoutId, c.id, next.joinToString(",")) }
    Label(pe, "Places (up to 4)")
    ids.forEach { id ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Box(Modifier.weight(1f)) { PmdText(if (id == "local") "Here" else if (id == PanelTrip.CLOCK_ID) "Destination" else WorldClock.place(id)?.name ?: id, pe.pixel) }
            PanelChip(pe, "Remove") { set(ids - id) }
        }
    }
    if (ids.size < 4) {
        PmdField(query, { query = it }, "Add a place")
        val q = foldedName(query)
        val options = (listOf(ClockPlaceOption("local", "Here"), ClockPlaceOption(PanelTrip.CLOCK_ID, "Destination")) + WorldClock.places.map { ClockPlaceOption(it.id, it.name) })
            .filter { it.id !in ids && (q.isEmpty() || foldedName(it.name).contains(q)) }.take(6)
        Chips { options.forEach { o -> PanelChip(pe, o.name) { set(ids + o.id); query = "" } } }
    }
}

@Composable
private fun TripEditor(c: PanelComponent, pe: PanelEnv) {
    val t = PanelTrip.decode(c.arg)
    var zoneQuery by remember(c.id) { mutableStateOf("") }
    var curQuery by remember(c.id) { mutableStateOf("") }
    var name by remember(c.id) { mutableStateOf(t.name) }
    var language by remember(c.id) { mutableStateOf(t.language) }
    var start by remember(c.id) { mutableStateOf(t.start) }
    var end by remember(c.id) { mutableStateOf(t.end) }
    fun set(next: PanelTrip) = pe.edit { it.setArg(pe.layoutId, c.id, next.copy(name = name, language = language, start = start, end = end).encode()) }
    Label(pe, "Destination")
    PmdField(name, { name = it.take(40); set(t) }, "City or country")
    Label(pe, "Dates (optional, like 2026-12-24)")
    PmdField(start, { start = it.take(10); set(t) }, "First day")
    PmdField(end, { end = it.take(10); set(t) }, "Last day")
    Label(pe, "Local currency" + if (t.currency.isNotEmpty()) ": ${t.currency}" else "")
    PmdField(curQuery, { curQuery = it }, "Search a currency")
    Chips {
        if (t.currency.isNotEmpty()) PanelChip(pe, "Clear") { set(t.copy(currency = "")) }
        Currencies.search(curQuery, pe.model.data.gearRates?.perUsd?.keys).take(6).forEach { cur -> PanelChip(pe, cur.code, selected = cur.code == t.currency) { set(t.copy(currency = cur.code)); curQuery = "" } }
    }
    Label(pe, "Local time" + (WorldClock.place(t.timeZone)?.name?.let { ": $it" } ?: if (t.timeZone.isNotEmpty()) ": ${t.timeZone}" else ""))
    PmdField(zoneQuery, { zoneQuery = it }, "Search a place")
    val q = foldedName(zoneQuery)
    Chips {
        if (t.timeZone.isNotEmpty()) PanelChip(pe, "Clear") { set(t.copy(timeZone = "")) }
        WorldClock.places.filter { q.isNotEmpty() && foldedName(it.name).contains(q) }.take(6).forEach { p -> PanelChip(pe, p.name, selected = p.id == t.timeZone) { set(t.copy(timeZone = p.id)); zoneQuery = "" } }
    }
    Label(pe, "Translate to")
    PmdField(language, { language = it.take(24); set(t) }, "Language")
}

private class ClockPlaceOption(val id: String, val name: String)

@Composable
private fun CurrencyEditor(c: PanelComponent, pe: PanelEnv) {
    val data = pe.model.data
    val parts = c.arg.split('>')
    val from = parts.getOrNull(0)?.trim().orEmpty().ifEmpty { data.gear.homeCurrency }
    val to = parts.getOrNull(1)?.trim().orEmpty().ifEmpty { data.gear.currencyBoard.firstOrNull { it != from } ?: "USD" }
    var which by remember(c.id) { mutableStateOf(0) }
    var query by remember(c.id) { mutableStateOf("") }
    Label(pe, "Convert")
    Chips {
        PanelChip(pe, "From $from", selected = which == 0) { which = 0 }
        PanelChip(pe, "To $to", selected = which == 1) { which = 1 }
    }
    PmdField(query, { query = it }, if (which == 0) "Change the first currency" else "Change the second currency")
    val known = data.gearRates?.perUsd?.keys
    if (query.isNotBlank()) Chips {
        Currencies.search(query, known).take(8).forEach { cur ->
            PanelChip(pe, cur.code) {
                val next = if (which == 0) "${cur.code}>$to" else "$from>${cur.code}"
                pe.edit { it.setArg(pe.layoutId, c.id, next) }
                query = ""
            }
        }
    }
    if (known == null) PmdText("Rates come from Gear. Open its currency converter once to fetch them.", pe.pixel, alpha = 0.6f, maxLines = 3)
}

@Composable
private fun ChecklistEditor(c: PanelComponent, pe: PanelEnv) {
    val lists = pe.model.data.lists.filter { !it.archived }
    val current = checklistOf(c, pe)?.first
    Label(pe, "Plan list")
    if (lists.isEmpty()) PmdText("No Plan lists yet. Make one in Plan and it will appear here.", pe.pixel, alpha = 0.7f, maxLines = 3)
    lists.forEach { l -> PmdMenuLine(l.name, pe.pixel, selected = current?.id == l.id, onClick = { pe.edit { it.setArg(pe.layoutId, c.id, l.id) } }) }
    if (current == null && c.arg.isNotBlank()) PmdText("Waiting for a Plan list called \"${c.arg}\".", pe.pixel, alpha = 0.6f, maxLines = 3)
}

@Composable
private fun LinkEditor(c: PanelComponent, pe: PanelEnv) {
    var typed by remember(c.id) { mutableStateOf("") }
    Label(pe, "Link")
    PmdText(PanelLinks.safe(c.arg)?.take(60) ?: "None yet", pe.pixel, alpha = 0.8f, maxLines = 2)
    PmdField(typed, { typed = it }, "A web address")
    Chips {
        PanelChip(pe, "Use this address") { PanelLinks.typed(typed)?.let { u -> pe.edit { it.setArg(pe.layoutId, c.id, u) }; typed = "" } }
        if (pe.host.canPickDocument) PanelChip(pe, "Choose a file") {
            pe.host.pickDocument { uri, name ->
                pe.edit { s -> s.setArg(pe.layoutId, c.id, uri).let { if (c.label.isBlank()) it.setLabel(pe.layoutId, c.id, name) else it } }
            }
        }
    }
    PmdText("PokéLife keeps only the link. It never stores or reads the document.", pe.pixel, alpha = 0.6f, maxLines = 3)
}

@Composable
private fun AppEditor(c: PanelComponent, pe: PanelEnv) {
    var query by remember(c.id) { mutableStateOf("") }
    Label(pe, "Open")
    Chips { PanelRole.entries.forEach { r -> PanelChip(pe, r.label, selected = c.arg == PanelRole.PREFIX + r.name.lowercase()) { pe.edit { it.setArg(pe.layoutId, c.id, PanelRole.PREFIX + r.name.lowercase()) } } } }
    PmdField(query, { query = it }, "Or search your apps")
    if (query.isNotBlank()) LauncherList.visible(pe.apps, pe.w.prefs, query).take(6).forEach { a ->
        PmdMenuLine(a.label, pe.pixel, selected = c.arg == a.key, onClick = { pe.edit { it.setArg(pe.layoutId, c.id, a.key) }; query = "" })
    }
}

@Composable
private fun AppsEditor(c: PanelComponent, pe: PanelEnv) {
    var query by remember(c.id) { mutableStateOf("") }
    val chosen = c.appKeys.toSet()
    val full = chosen.size >= PanelState.MAX_APPS
    Label(pe, "Apps ${chosen.size} of ${PanelState.MAX_APPS}")
    PmdField(query, { query = it }, "Search apps")
    val startedWith = remember(c.id) { chosen }
    val found = LauncherList.visible(pe.apps, pe.w.prefs, query)
    (if (query.isBlank()) found.sortedBy { it.key !in startedWith } else found).forEach { a ->
        val on = a.key in chosen
        Row(
            Modifier.fillMaxWidth().height(Spacing.Target)
                .toggleable(value = on, enabled = on || !full, role = Role.Checkbox) { pe.edit { it.toggleApp(pe.layoutId, c.id, a.key) } },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            AppIcon(pe.host, a.key, 32.dp)
            Box(Modifier.weight(1f)) { PmdText(a.label, pe.pixel, alpha = if (on || !full) 1f else 0.5f) }
            if (on) Glyph("check", Color.White, size = 24.dp)
        }
    }
}

@Composable
private fun GroupEditor(c: PanelComponent, pe: PanelEnv) {
    var type by remember(c.id) { mutableStateOf<PanelType?>(null) }
    var query by remember(c.id) { mutableStateOf("") }
    var typed by remember(c.id) { mutableStateOf("") }
    Label(pe, "In this group (${c.items.size} of ${PanelState.MAX_GROUP})")
    c.items.forEachIndexed { i, item ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Box(Modifier.weight(1f)) { PmdText(itemName(item, pe), pe.pixel) }
            PanelChip(pe, "Remove") { pe.edit { it.removeFromGroup(pe.layoutId, c.id, i) } }
        }
    }
    if (c.items.size < PanelState.MAX_GROUP) {
        Label(pe, "Add")
        val types = listOf(PanelType.QUICK_ACTION, PanelType.MODULE_SHORTCUT, PanelType.APP_SHORTCUT, PanelType.LINK)
        Chips { types.forEach { t -> PanelChip(pe, if (t == PanelType.LINK) "A link" else t.label, selected = type == t) { type = if (type == t) null else t } } }
        fun add(item: PanelItem) = pe.edit { it.addToGroup(pe.layoutId, c.id, item) }
        when (type) {
            PanelType.QUICK_ACTION, PanelType.MODULE_SHORTCUT -> PanelCatalog.ready.filter { it.kind.type == type }.forEach { ch ->
                PmdMenuLine(ch.label, pe.pixel, onClick = { add(PanelItem(ch.kind, ch.arg)) })
            }
            PanelType.APP_SHORTCUT -> {
                Chips { PanelRole.entries.forEach { r -> PanelChip(pe, r.label) { add(PanelItem(PanelKind.APP, PanelRole.PREFIX + r.name.lowercase())) } } }
                PmdField(query, { query = it }, "Or search your apps")
                if (query.isNotBlank()) LauncherList.visible(pe.apps, pe.w.prefs, query).take(6).forEach { a -> PmdMenuLine(a.label, pe.pixel, onClick = { add(PanelItem(PanelKind.APP, a.key)); query = "" }) }
            }
            PanelType.LINK -> {
                PmdField(typed, { typed = it }, "A web address")
                PanelChip(pe, "Add this address") { PanelLinks.typed(typed)?.let { u -> add(PanelItem(PanelKind.LINK, u, u.substringAfter("://").take(20))); typed = "" } }
            }
            else -> {}
        }
    }
}

private fun itemName(item: PanelItem, pe: PanelEnv): String = item.label.ifBlank {
    when (item.kind) {
        PanelKind.ACTION, PanelKind.MODULE -> PanelTarget.of(item.arg)?.label ?: item.kind.label
        PanelKind.APP -> PanelRole.of(item.arg)?.label ?: pe.apps.firstOrNull { it.key == item.arg }?.label ?: "App"
        else -> item.kind.label
    }
}

@Composable
private fun UnitsEditor(c: PanelComponent, pe: PanelEnv) {
    val (from, to) = unitPair(c.arg)
    val category = app.pokeplan.ui.gear.UnitCatalog.category(from.category)
    fun set(a: app.pokeplan.ui.gear.UnitInfo, b: app.pokeplan.ui.gear.UnitInfo) = pe.edit { it.setArg(pe.layoutId, c.id, "${a.id}>${b.id}") }
    Label(pe, "Kind of unit")
    Chips {
        app.pokeplan.ui.gear.UnitCatalog.categories.forEach { cat ->
            PanelChip(pe, cat.label, selected = cat.id == from.category) { if (cat.units.size >= 2) set(cat.units[0], cat.units[1]) }
        }
    }
    Label(pe, "From")
    Chips { category?.units.orEmpty().forEach { u -> PanelChip(pe, u.symbol, selected = u == from) { if (u != to) set(u, to) } } }
    Label(pe, "To")
    Chips { category?.units.orEmpty().forEach { u -> PanelChip(pe, u.symbol, selected = u == to) { if (u != from) set(from, u) } } }
}
