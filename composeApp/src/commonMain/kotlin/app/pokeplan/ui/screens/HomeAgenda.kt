package app.pokeplan.ui.screens

import kotlinx.datetime.daysUntil
import app.pokeplan.ui.integrations.openRecord
import app.pokeplan.base.BaseRules
import app.pokeplan.base.ChoreState
import app.pokeplan.ui.base.BaseSection
import app.pokeplan.ui.integrations.onThisDayItems
import app.pokeplan.ui.integrations.agendaRange
import app.pokeplan.integrations.RecordRef
import app.pokeplan.integrations.OnThisDay
import app.pokeplan.ui.theme.TickButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.integrations.completeChoreFromAgenda
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.pokeplan.integrations.AgendaEntry
import app.pokeplan.integrations.DayAgenda
import app.pokeplan.integrations.Links
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.AppModel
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
import app.pokeplan.ui.theme.TextBox
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

/**
 * The day agenda under Today (REP-121 part 3, DESIGN_SYSTEM 12C; a week view from REP-122): what is on across PLAN, LINK, MINT and BASE, all-day
 * first and then by time. A day shows at most six rows and the week at most four a day, then a count. It is built by the same gather as the
 * calendar's bill and chore overlays. A row shows a title and a time, never an amount; a locked module adds nothing.
 */
@Composable
internal fun rememberAgendaAhead(model: AppModel): Map<kotlinx.datetime.LocalDate, List<AgendaEntry>> {
    val today = model.store.today
    val state = listOf(model.data, model.linkData, model.mintData, model.baseData, model.integrationData)
    return remember(today, state) { agendaRange(model, today, today.plus(6, DateTimeUnit.DAY)) }
}

/** The agenda part of the merged Today card (owner, 7 December 2026): rendered inside TodayCard's box, no box of its own. */
@Composable
internal fun AgendaContent(model: AppModel, ahead: Map<kotlinx.datetime.LocalDate, List<AgendaEntry>>) {
    val today = model.store.today
    var offset by remember { mutableStateOf(0) }
    var week by remember { mutableStateOf(false) }
    val first = today.plus(offset, DateTimeUnit.DAY)
    val state = listOf(model.data, model.linkData, model.mintData, model.baseData, model.integrationData)
    if (offset == 0 && !week && ahead.values.all { it.isEmpty() }) return
    val byDay = if (week) (if (offset == 0) ahead else remember(first, state) { agendaRange(model, first, first.plus(6, DateTimeUnit.DAY)) }) else mapOf(first to (ahead[first] ?: remember(first, state) { agendaOn(model, first) }))
    val total = byDay.values.sumOf { it.size }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            PixelButton("‹", { offset -= if (week) 7 else 1 }, color = Pixel.InkSoft, compact = true)
            Text(
                if (week) (if (offset == 0) "This week" else "${first.short()} on") else dayLabel(offset, first.short()),
                Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center,
            )
            if (offset != 0) PixelButton("Today", { offset = 0 }, color = Pixel.InkSoft, compact = true)
            PixelButton("›", { offset += if (week) 7 else 1 }, color = Pixel.InkSoft, compact = true)
        }
        if (total == 0) Text(if (week) "Nothing this week." else "Nothing on this day.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        byDay.forEach { (day, entries) ->
            if (entries.isEmpty()) return@forEach
            val (shown, more) = DayAgenda.shown(entries, if (week) WEEK_ROWS else DayAgenda.SHOWN)
            if (week) Text(dayLabel(today.daysUntil(day), day.short()), style = MaterialTheme.typography.titleSmall, color = Pixel.InkSoft)
            shown.forEachIndexed { i, e -> key(day, i, e.module, e.title) { AgendaLine(model, e, canTick = day == today) } }
            if (more > 0) Text("and $more more", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton(if (week) "Show one day" else "Show the week", { week = !week; offset = 0 }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Calendar", { model.open(Place.PLAN, false); model.planSection = PlanSection.CALENDAR }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
    }
}

private const val WEEK_ROWS = 4

/**
 * "On this day" (REP-122): what the player kept on today's date in earlier years, from LINK, CARE and PLAN, by title and year only. A memory
 * shows its own title and never its note; a journal entry shows "Journal entry" and never its text. Nothing when nothing matches or the
 * modules are locked; never on a widget or the launcher.
 */
@Composable
internal fun OnThisDayCard(model: AppModel) {
    val state = listOf(model.data, model.linkData, model.careData, model.integrationData)
    val all = remember(model.store.today, state) { onThisDayItems(model) }
    if (all.isEmpty()) return
    val (shown, more) = OnThisDay.shown(all)
    TextBox {
        Accordion("On this day", count = all.size, startOpen = false, memory = model.homeOpen) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                shown.forEachIndexed { i, it ->
                    key(i, it.module, it.title, it.day.year) {
                        val accent = when (it.module) { RecordRef.MEMORY -> ModuleAccent.LINK; RecordRef.JOURNAL -> ModuleAccent.CARE; else -> ModuleAccent.PLAN }
                        Row(
                            Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).clip(PixelShape)
                                .clickable(onClickLabel = "Open ${it.title}", role = Role.Button) { it.ref?.let { r -> openRecord(model, r) } },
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
private fun AgendaLine(model: AppModel, e: AgendaEntry, canTick: Boolean) {
    val module = Module.valueOf(e.module)
    val linked = e.ref?.let { Links.count(model.integrationData.links, it) } ?: 0
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).clip(PixelShape)
            .clickable(onClickLabel = "Open ${e.title}", role = Role.Button) { openAgendaEntry(model, e) },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        ItemIcon(module.icon, size = Sizes.IconS, description = null)
        Column(Modifier.weight(1f)) {
            Text(e.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (linked > 0) Text("$linked linked", style = MaterialTheme.typography.bodyMedium, color = ModuleAccent.valueOf(e.module).accent)
        }
        Text(e.startMinute?.let { AppFormats.time(LocalTime(it / 60, it % 60)) } ?: "All day", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, textAlign = TextAlign.End)
        // A chore due today can be ticked here (REP-122); a bill opens in MINT, because paying needs an amount.
        if (canTick && e.kind == "chore") TickButton("Mark ${e.title} done", { completeChoreFromAgenda(model, e) }, ModuleAccent.BASE.accent)
    }
}
