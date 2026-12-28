package app.pokeplan.ui.screens

import app.pokeplan.app.special.onThisDayOpened
import app.pokeplan.app.ModulesInUse
import app.pokeplan.link.FollowUpState
import app.pokeplan.link.LinkRules
import app.pokeplan.ui.integrations.OpenLinkForEventRows
import app.pokeplan.ui.integrations.eventWith
import kotlinx.datetime.daysUntil
import app.pokeplan.ui.integrations.openRecord
import app.pokeplan.base.BaseRules
import app.pokeplan.base.ChoreState
import app.pokeplan.ui.base.BaseSection
import app.pokeplan.ui.integrations.onThisDayItems
import app.pokeplan.ui.integrations.agendaRange
import app.pokeplan.integrations.RecordRef
import app.pokeplan.integrations.OnThisDay
import app.pokeplan.ui.theme.FinishingRow
import app.pokeplan.ui.theme.GroupLine
import app.pokeplan.ui.theme.TickButton
import app.pokeplan.ui.theme.crossOut
import app.pokeplan.ui.theme.rememberFinishing
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.integrations.completeChoreFromAgenda
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.pokeplan.integrations.AgendaEntry
import app.pokeplan.integrations.DayAgenda
import app.pokeplan.integrations.Links
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Place
import app.pokeplan.ui.integrations.agendaOn
import app.pokeplan.ui.integrations.openAgendaEntry
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import app.pokeplan.app.plan.openTodayTasks

@Composable
internal fun rememberAgendaAhead(model: AppModel): Map<kotlinx.datetime.LocalDate, List<AgendaEntry>> {
    val today = model.store.today
    val state = listOf(model.data, model.linkData, model.mintData, model.baseData, model.integrationData)
    return remember(today, state) { agendaRange(model, today, today.plus(6, DateTimeUnit.DAY)) }
}

@Composable
internal fun AgendaContent(model: AppModel, ahead: Map<kotlinx.datetime.LocalDate, List<AgendaEntry>>) {
    OpenLinkForEventRows(model)
    val today = model.store.today
    var offset by remember { mutableStateOf(0) }
    var week by remember { mutableStateOf(false) }
    val first = today.plus(offset, DateTimeUnit.DAY)
    val state = listOf(model.data, model.linkData, model.mintData, model.baseData, model.integrationData)
    var others by remember { mutableStateOf(false) }
    var all by remember { mutableStateOf(false) }
    val gathered = if (week) (if (offset == 0) ahead else remember(first, state) { agendaRange(model, first, first.plus(6, DateTimeUnit.DAY)) }) else mapOf(first to (ahead[first] ?: remember(first, state) { agendaOn(model, first) }).let { if (offset == 0) homeToday(model, it) else it })
    val byDay = gathered.mapValues { (_, list) -> list.filter { model.uses(Module.valueOf(it.module)) } }
    val total = byDay.values.sumOf { it.size }
    Column {
        if (others) Row(Modifier.fillMaxWidth().padding(bottom = Spacing.S), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            PixelButton("‹", { offset -= if (week) 7 else 1 }, color = Pixel.InkSoft, compact = true)
            Text(
                if (week) (if (offset == 0) "This week" else "${first.short()} on") else dayLabel(offset, first.short()),
                Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center,
            )
            if (offset != 0) PixelButton("Today", { offset = 0 }, color = Pixel.InkSoft, compact = true)
            PixelButton("›", { offset += if (week) 7 else 1 }, color = Pixel.InkSoft, compact = true)
        }
        if (week && total == 0) Text("Nothing this week.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        byDay.forEach { (day, entries) ->
            if (week && entries.isEmpty()) return@forEach
            val ordered = DayAgenda.ordered(entries).let { list -> if (day == today) list.sortedBy { if (tickable(it)) 0 else 1 } else list }
            val max = if (week) WEEK_ROWS else if (all) ordered.size else DayAgenda.SHOWN
            val shown = ordered.take(max)
            val more = ordered.size - shown.size
            if (week) Text(dayLabel(today.daysUntil(day), day.short()), Modifier.padding(top = Spacing.S), style = MaterialTheme.typography.titleSmall, color = Pixel.InkSoft)
            key(day) {
                AgendaRows(model, shown, canTick = day == today) {
                    if (day == today) Text("Nothing planned for today", Modifier.padding(vertical = Spacing.S), style = MaterialTheme.typography.bodyLarge)
                    else Text("Nothing on this day.", Modifier.padding(vertical = Spacing.S), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
            }
            if (more > 0 && week) Text("and $more more", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            else if (more > 0) { GroupLine(); GroupAction("Show $more more") { all = true } }
        }
        if (!others) { GroupLine(); GroupAction("Other days") { others = true } }
        else Row(Modifier.fillMaxWidth().padding(top = Spacing.S), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton(if (week) "Show one day" else "Show the week", { week = !week; offset = 0 }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            if (model.uses(Module.PLAN)) PixelButton("Calendar", { model.open(Place.PLAN, false); model.planSection = PlanSection.CALENDAR }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
    }
}

@Composable
private fun AgendaRows(model: AppModel, entries: List<AgendaEntry>, canTick: Boolean, nothing: @Composable () -> Unit) {
    val ticked = remember { mutableSetOf<String>() }
    val (finishing, rows) = rememberFinishing(entries, ::rowId, open = { canTick && tickable(it) }, done = { old -> rowId(old) in ticked && entries.none { rowId(it) == rowId(old) } })
    if (rows.isEmpty()) nothing()
    else Column {
        rows.forEachIndexed { i, e ->
            key(rowId(e)) {
                FinishingRow(finishing.holds(e), { ticked -= rowId(e); finishing.gone(e) }) {
                    Column {
                        if (i > 0) GroupLine(ROW_WORDS)
                        AgendaLine(model, e, canTick) { ticked += rowId(e) }
                    }
                }
            }
        }
    }
}

private fun rowId(e: AgendaEntry) = listOf(e.module, e.kind, e.id ?: e.ref?.id, e.title, e.startMinute).joinToString("/")

private val ROW_WORDS = Spacing.Target - Spacing.M + Spacing.S
private const val WEEK_ROWS = 4

private fun tickable(e: AgendaEntry) = e.kind == "chore" || ((e.kind == "task" || e.kind == "routine" || e.kind == "follow") && e.id != null)

internal fun homeToday(model: AppModel, entries: List<AgendaEntry>): List<AgendaEntry> {
    val off = model.data.settings.lockedModules + ModulesInUse.hidden(model.data.settings.hiddenModules)
    val tasks = if (Module.PLAN.name in off) emptyList() else model.store.openTodayTasks().map {
        AgendaEntry("PLAN", it.title, null, it.plannedTime?.let { t -> t.hour * 60 + t.minute }, "task", it.id)
    }
    val routines = if (Module.CARE.name in off || !model.careReady) emptyList() else model.care.todayRoutines().filter { !it.doneOn(model.care.today) }.map {
        AgendaEntry("CARE", it.title, null, null, "routine", it.id)
    }
    val follows = if (Module.LINK.name in off || !model.linkReady) emptyList() else LinkRules.open(model.linkData, model.store.today)
        .filter { !it.converted && LinkRules.state(it, model.store.today) == FollowUpState.DUE }
        .map { AgendaEntry("LINK", it.title, null, null, "follow", it.id) }
    return entries.filter { it.kind != "task" && it.kind != "follow" && model.uses(Module.valueOf(it.module)) } + tasks + routines + follows
}

internal fun completeRoutineFromHome(model: AppModel, id: String, title: String) {
    if (!model.careReady) return
    model.confirmFeel(Sfx.SELECT)
    model.care.completeRoutine(id)
    model.offerUndo("Done: $title") { model.care.undoRoutine(id) }
}

@Composable
internal fun OnThisDayCard(model: AppModel) {
    val state = listOf(model.data, model.linkData, model.careData, model.integrationData)
    val all = remember(model.store.today, state) { onThisDayItems(model) }.filter {
        model.uses(when (it.module) { RecordRef.MEMORY -> Module.LINK; RecordRef.JOURNAL -> Module.CARE; else -> Module.PLAN })
    }
    if (all.isEmpty()) return
    val (shown, more) = OnThisDay.shown(all)
    HomeSection {
        Accordion("On this day", count = all.size, startOpen = false, memory = model.homeOpen) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                shown.forEachIndexed { i, it ->
                    key(i, it.module, it.title, it.day.year) {
                        val accent = when (it.module) { RecordRef.MEMORY -> ModuleAccent.LINK; RecordRef.JOURNAL -> ModuleAccent.CARE; else -> ModuleAccent.PLAN }
                        Row(
                            Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).clip(PixelShape)
                                .rowTap("Open ${it.title}") {
                                    if (it.module == RecordRef.MEMORY) model.store.onThisDayOpened()
                                    it.ref?.let { r -> openRecord(model, r) }
                                },
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                        ) {
                            Text("${it.day.year}", style = MaterialTheme.typography.titleSmall, color = accent.accent)
                            Text(it.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (more > 0) Text("and $more more", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
    }
}

private fun dayLabel(offset: Int, short: String) = when (offset) {
    0 -> "Today"
    1 -> "Tomorrow"
    -1 -> "Yesterday"
    else -> short
}

@Composable
private fun AgendaLine(model: AppModel, e: AgendaEntry, canTick: Boolean, onTick: () -> Unit) {
    val module = Module.valueOf(e.module)
    val linked = e.ref?.let { Links.count(model.integrationData.links, it) } ?: 0
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).clip(PixelShape)
            .rowTap("Open ${e.title}") { openAgendaEntry(model, e) },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        if (canTick && tickable(e)) TickButton("Mark ${e.title} done", {
            onTick()
            when (e.kind) {
                "task" -> e.id?.let(model::completeTask)
                "routine" -> e.id?.let { completeRoutineFromHome(model, it, e.title) }
                "follow" -> e.id?.let { app.pokeplan.ui.link.completeFollowUp(model, it, e.title) }
                else -> completeChoreFromAgenda(model, e)
            }
        }, ModuleAccent.valueOf(e.module).accent, modifier = Modifier.bleedStart(Spacing.M))
        else Box(Modifier.bleedStart(Spacing.M).size(Spacing.Target), contentAlignment = Alignment.Center) { ItemIcon(module.icon, size = Sizes.IconS, description = null) }
        Column(Modifier.weight(1f).padding(vertical = Spacing.XS)) {
            Text(e.title, Modifier.crossOut(), style = MaterialTheme.typography.bodyLarge, maxLines = if (LocalDensity.current.fontScale > 1.3f) 4 else 2, overflow = TextOverflow.Ellipsis)
            e.ref?.takeIf { it.module == RecordRef.EVENT }?.let { eventWith(model, it.id) }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
            if (linked > 0) Text("$linked linked", style = MaterialTheme.typography.bodyMedium, color = ModuleAccent.valueOf(e.module).accent)
        }
        e.startMinute?.let { Text(AppFormats.time(LocalTime(it / 60, it % 60)), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, textAlign = TextAlign.End) }
    }
}
