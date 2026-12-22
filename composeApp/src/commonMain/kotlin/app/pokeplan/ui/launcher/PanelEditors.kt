package app.pokeplan.ui.launcher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.gear.Currencies
import app.pokeplan.ui.gear.WorldClock
import app.pokeplan.ui.theme.PmdText
import app.pokeplan.ui.theme.Spacing

@Composable
private fun Label(pe: PanelEnv, text: String) = PmdText(text, pe.pixel, Modifier.padding(top = Spacing.XS), alpha = 0.7f)

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun Chips(content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) { content() }
}

/** The layouts: pick one to show it. */
@Composable
internal fun LayoutSwitcher(pe: PanelEnv, onPick: (String) -> Unit) {
    PmdBox(pe.pixel, Modifier.fillMaxWidth(), compact = true) {
        Column(Modifier.fillMaxWidth()) {
            pe.state.layouts.forEach { l ->
                PmdMenuLine(l.name + if (l.schedule != null) "  (scheduled)" else "", pe.pixel, selected = l.id == pe.layoutId, onClick = { onPick(l.id) })
            }
        }
    }
}

private val DAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

/** Editing the layout being shown: its name, density, mode and schedule; copies, new layouts from presets, and deletion. */
@Composable
internal fun LayoutManager(pe: PanelEnv, onShown: (String) -> Unit) {
    val layout = pe.layout
    var name by remember(layout.id) { mutableStateOf(layout.name) }
    var confirmDelete by remember(layout.id) { mutableStateOf(false) }
    val full = pe.state.layouts.size >= PanelState.MAX_LAYOUTS
    PanelCard(pe) {
        PmdText("This layout", pe.pixel, alpha = 0.7f)
        PmdField(name, { name = it.take(PanelState.MAX_NAME); pe.edit { s -> s.rename(layout.id, it) } }, "Name")
        Label(pe, "Spacing")
        Chips { PanelDensity.entries.forEach { d -> PanelChip(pe, d.label, selected = layout.density == d) { pe.edit { it.setDensity(layout.id, d) } } } }
        Label(pe, "Kind of panel")
        Chips { PanelMode.entries.forEach { m -> PanelChip(pe, m.label, selected = layout.mode == m) { pe.edit { it.setMode(layout.id, m) } } } }
        Label(pe, "Show it by itself")
        val sched = layout.schedule
        Chips { PanelChip(pe, if (sched == null) "No schedule" else "Scheduled", selected = sched != null) { pe.edit { it.setSchedule(layout.id, if (sched == null) PanelSchedule(PanelSchedule.WORKDAYS, 9 * 60, 17 * 60) else null) } } }
        if (sched != null) {
            Chips {
                DAYS.forEachIndexed { i, d ->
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
        Label(pe, "New layout")
        if (full) PmdText("You have ${PanelState.MAX_LAYOUTS} layouts, the most there can be.", pe.pixel, alpha = 0.7f, maxLines = 2)
        else Chips {
            PanelPresets.offered.forEach { m -> PanelChip(pe, m.label) { pe.edit { it.addLayout(m) }; onShown("") } }
            PanelChip(pe, "Blank") { pe.edit { it.blankLayout("My panel") }; onShown("") }
            PanelChip(pe, "Copy this one") { pe.edit { it.duplicate(layout.id) }; onShown("") }
        }
        if (pe.state.layouts.size > 1) {
            if (confirmDelete) Chips {
                PanelChip(pe, "Delete ${layout.name}") { pe.edit { it.deleteLayout(layout.id) }; onShown("") }
                PanelChip(pe, "Keep it") { confirmDelete = false }
            } else PanelChip(pe, "Delete this layout") { confirmDelete = true }
        }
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

/** The settings of one component: its name, when it shows, and what it points at. */
@Composable
internal fun PanelEditor(c: PanelComponent, pe: PanelEnv) {
    PanelCard(pe) {
        PmdText(c.kind.label, pe.pixel, alpha = 0.7f)
        var label by remember(c.id) { mutableStateOf(c.label) }
        PmdField(label, { label = it.take(PanelState.MAX_LABEL); pe.edit { s -> s.setLabel(pe.layoutId, c.id, it) } }, "Name (optional)")
        Label(pe, "Show")
        Chips { PanelVisibility.entries.forEach { v -> PanelChip(pe, v.label, selected = c.visibility == v) { pe.edit { it.setVisibility(pe.layoutId, c.id, v) } } } }
        when (c.kind) {
            PanelKind.WORLD_CLOCK -> ClockEditor(c, pe)
            PanelKind.CURRENCY -> CurrencyEditor(c, pe)
            PanelKind.CHECKLIST -> ChecklistEditor(c, pe)
            PanelKind.LINK -> LinkEditor(c, pe)
            PanelKind.APP -> AppEditor(c, pe)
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
    // The text fields keep what was typed, spaces included; the saved copy is trimmed.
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
