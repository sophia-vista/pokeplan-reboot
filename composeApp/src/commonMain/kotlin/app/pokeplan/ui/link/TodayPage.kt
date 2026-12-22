package app.pokeplan.ui.link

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

/** Side of the picture or portrait that leads a row on LINK's main page. */
private val HomeThumb = 48.dp

/**
 * LINK's Today under its scene (`MODULES/LINK.md`, "Today screen"): a memory from this day with its picture, what is coming up, then the
 * keys Memory, Person and To do. What was added lately follows. With nothing to show, one quiet line says so.
 */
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

    if (onThisDay.isNotEmpty()) LinkColumn {
        Heading("On this day")
        onThisDay.take(2).forEach { m ->
            val label = link.memoryLabel(m)
            RecordRow(label, LinkRules.onThisDayLine(data, m, today), lead = { MemoryLead(data, m, label, 72.dp) }, onClick = { openMemory(model, m.id) }, onClickLabel = "Open the memory")
        }
    }
    if (attention) LinkColumn {
        Heading("Coming up")
        due.take(5).forEach { f ->
            RecordRow(
                f.title, todoLine(data, f, today),
                lead = { TickButton("Mark ${f.title} done", { link.complete(f.id); model.haptic() }, accent) },
                onClick = { go(model, LinkSection.REMINDERS, f.id, 0) }, onClickLabel = "Open to do",
            )
            Rule()
        }
        if (due.size > 5) PixelButton("All ${due.size} due", { go(model, LinkSection.REMINDERS) }, color = Pixel.InkSoft, compact = true)
        soon.take(4).forEach { u ->
            val who = data.people.firstOrNull { it.id == u.date.personId }
            val years = u.years?.let { n -> if (u.date.kind == app.pokeplan.link.DateKind.BIRTHDAY) "turns $n" else "$n years" }
            RecordRow(
                LinkRules.dateTitle(data, u.date), listOfNotNull("${weekdayShort(u.day)} ${dayMonth(u.day)}", years).joinToString(", "),
                lead = { Avatar(who?.avatar ?: 0, HomeThumb, "Picture") },
                onClick = { go(model, LinkSection.REMINDERS, u.date.id, REMINDERS_DATES) }, onClickLabel = "Open the date",
            )
            Rule()
        }
    } else if (onThisDay.isEmpty() && !empty) Text("Nothing coming up", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    if (empty) Text("No people yet. Add your first person.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        PixelButton("Memory", { addMemoryNow(model) }, Modifier.weight(1f), accent, compact = true, main = true)
        PixelButton("Person", { addPersonNow(model) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        PixelButton("To do", { go(model, LinkSection.REMINDERS, tab = REMINDERS_ADD_TODO) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
    }

    val recentPeople = LinkRules.recentPeople(data)
    val recentMemories = LinkRules.recentMemories(data)
    if (recentPeople.isNotEmpty() || recentMemories.isNotEmpty()) LinkColumn {
        Heading("Recently added")
        recentMemories.forEach { m ->
            val label = link.memoryLabel(m)
            RecordRow(label, LinkRules.dateLabel(m.date), lead = { MemoryLead(data, m, label, HomeThumb) }, onClick = { openMemory(model, m.id) }, onClickLabel = "Open the memory")
        }
        recentPeople.forEach { p ->
            RecordRow(LinkRules.displayName(p), p.category.ifBlank { p.organization }, lead = { Avatar(p.avatar, HomeThumb, "Picture") }, onClick = { openPerson(model, p.id) }, onClickLabel = "Open the profile")
        }
    }
}
