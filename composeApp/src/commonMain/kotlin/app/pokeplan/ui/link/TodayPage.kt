package app.pokeplan.ui.link

import app.pokeplan.app.special.onThisDayOpened
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.pokeplan.link.LinkRules
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TickButton


@Composable
internal fun LinkToday(model: AppModel) {
    val data = model.linkData
    val link = model.link
    val accent = ModuleAccent.LINK.accent
    val today = model.store.today
    val due = link.dueNow()
    val soon = LinkRules.upcoming(data, today, 14)
    val attention = due.isNotEmpty() || soon.isNotEmpty()
    val onThisDay = link.onThisDay()
    val empty = data.people.isEmpty() && data.followUps.isEmpty()

    app.pokeplan.ui.theme.LeadBox {
        app.pokeplan.ui.theme.SectionLabel("Today")
        if (onThisDay.isNotEmpty()) LinkColumn {
            Text("On this day", style = MaterialTheme.typography.titleSmall)
            onThisDay.take(2).forEach { m ->
                val label = link.memoryLabel(m)
                RecordRow(label, LinkRules.onThisDayLine(data, m, today), lead = { MemoryLead(data, m, label, 72.dp) }, onClick = { model.store.onThisDayOpened(); openMemory(model, m.id) }, onClickLabel = "Open the memory")
            }
        }
        if (attention) LinkColumn {
            Text("Coming up", style = MaterialTheme.typography.titleSmall)
            due.take(5).forEachIndexed { i, f ->
                if (i > 0) Rule()
                RecordRow(
                    f.title, todoLine(data, f, today),
                    lead = { TickButton("Mark ${f.title} done", { completeFollowUp(model, f.id, f.title) }) },
                    onClick = { go(model, LinkSection.REMINDERS, f.id, 0) }, onClickLabel = "Open to do",
                )
            }
            if (due.size > 5) PixelButton("All ${due.size} due", { go(model, LinkSection.REMINDERS) }, color = Pixel.InkSoft, compact = true)
            soon.take(4).forEachIndexed { i, u ->
                if (i > 0 || due.isNotEmpty()) Rule()
                val who = data.people.firstOrNull { it.id == u.date.personId }
                val years = u.years?.let { n -> if (u.date.kind == app.pokeplan.link.DateKind.BIRTHDAY) "turns $n" else "$n years" }
                RecordRow(
                    LinkRules.dateTitle(data, u.date), listOfNotNull("${weekdayShort(u.day)} ${dayMonth(u.day)}", years).joinToString(", "),
                    lead = { Avatar(who?.avatar ?: 0, ListPortrait, "Picture") },
                    onClick = { go(model, LinkSection.REMINDERS, u.date.id, REMINDERS_DATES) }, onClickLabel = "Open the date",
                )
            }
        } else if (onThisDay.isEmpty() && !empty) Text("Nothing coming up", style = MaterialTheme.typography.bodyLarge)
        if (empty) Text("No people yet.", style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
internal fun LinkKeys(model: AppModel) {
    val accent = ModuleAccent.LINK.accent
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        if (model.linkData.people.isEmpty()) PixelButton("Add person", { addPersonNow(model) }, Modifier.weight(1f), accent, main = true)
        else {
            PixelButton("Add to do", { go(model, LinkSection.REMINDERS, tab = REMINDERS_ADD_TODO) }, Modifier.weight(1f), Pixel.InkSoft)
            PixelButton("Add person", { addPersonNow(model) }, Modifier.weight(1f), Pixel.InkSoft)
            PixelButton("Add memory", { addMemoryNow(model) }, Modifier.weight(1f), accent, main = true)
        }
    }
}
