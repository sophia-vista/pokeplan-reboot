package app.pokeplan.ui.screens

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
 * The day agenda under Today (REP-121 part 3; DESIGN_SYSTEM 12C): what is on today across PLAN, LINK, MINT and BASE, all-day first and
 * then by time, at most six rows and a way into the PLAN calendar, with a stepper for other days. It is built by the same function
 * as the calendar's bill and chore overlays. A row shows a title and a time, never an amount; a locked module adds nothing.
 */
@Composable
internal fun AgendaCard(model: AppModel) {
    val today = model.store.today
    var offset by remember { mutableStateOf(0) }
    val day = today.plus(offset, DateTimeUnit.DAY)
    val state = listOf(model.data, model.linkData, model.mintData, model.baseData, model.integrationData)
    val todays = remember(today, state) { agendaOn(model, today) }
    val entries = if (offset == 0) todays else remember(day, state) { agendaOn(model, day) }
    if (todays.isEmpty() && offset == 0) return
    val (shown, more) = DayAgenda.shown(entries)
    TextBox {
        Accordion("Agenda", count = entries.size, startOpen = true, memory = model.homeOpen) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    PixelButton("‹", { offset -= 1 }, color = Pixel.InkSoft, compact = true)
                    Text(dayLabel(offset, day.short()), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                    if (offset != 0) PixelButton("Today", { offset = 0 }, color = Pixel.InkSoft, compact = true)
                    PixelButton("›", { offset += 1 }, color = Pixel.InkSoft, compact = true)
                }
                if (shown.isEmpty()) Text("Nothing on this day.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                shown.forEachIndexed { i, e -> key(i, e.module, e.title) { AgendaLine(model, e, canTick = offset == 0) } }
                if (more > 0) Text("and $more more", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                PixelButton("Open the calendar", { model.open(Place.PLAN, false); model.planSection = PlanSection.CALENDAR }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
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
        if (canTick && e.kind == "chore") PixelIconButton("check", "Mark ${e.title} done", { completeChoreFromAgenda(model, e) }, ModuleAccent.BASE.accent)
    }
}
