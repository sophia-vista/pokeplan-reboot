package app.pokeplan.ui.care

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.pokeplan.care.CareData
import app.pokeplan.care.CareTrends
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.dayNames
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.Spacing
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

private fun monthName(day: LocalDate) = day.month.name.lowercase().replaceFirstChar { it.uppercase() }

private fun many(n: Int, one: String, more: String) = if (n == 0) null else "$n ${if (n == 1) one else more}"

internal fun journalText(data: CareData): String = data.journal.sortedBy { it.atMillis }.joinToString("\n\n") { e ->
    val date = "${dayNames[e.day.dayOfWeek.ordinal]} ${e.day.dayOfMonth} ${monthName(e.day)} ${e.day.year}"
    val tags = if (e.tags.isEmpty()) "" else "\n" + e.tags.sorted().joinToString(", ")
    "$date$tags\n${e.text}"
} + "\n"

@Composable
internal fun CareHistoryView(model: AppModel) {
    val data = model.careData
    val today = model.care.today
    var back by remember { mutableStateOf(0) }
    val month = today.plus(DatePeriod(months = -back))
    val earliest = (data.diary.map { it.day } + data.journal.map { it.day } + data.breaks.map { it.day } + data.routines.flatMap { it.completions }).minOrNull() ?: today
    val more = month.year * 12 + month.month.ordinal > earliest.year * 12 + earliest.month.ordinal
    val rows = CareTrends.history(data, month, today)
    Row(verticalAlignment = Alignment.CenterVertically) {
        PixelIconButton("chevron-left", "Earlier month", { back++ }, Pixel.InkSoft, enabled = more)
        Text("${monthName(month)} ${month.year}", Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        PixelIconButton("chevron-right", "Later month", { back-- }, Pixel.InkSoft, enabled = back > 0)
    }
    if (rows.isEmpty()) Text("Nothing this month", style = MaterialTheme.typography.bodyLarge)
    Column {
        rows.forEach { r ->
            val parts = listOfNotNull(many(r.routines, "routine", "routines"), many(r.breaks, "break", "breaks"), many(r.entries, "entry", "entries"))
                .ifEmpty { listOf("Check in") }.joinToString(", ")
            val opens = r.entries > 0 || r.checkedIn
            Row(
                Modifier.fillMaxWidth()
                    .then(if (opens) Modifier.clickable(onClickLabel = "Open this day", role = Role.Button) { model.carePage = CarePage.Day(r.day) } else Modifier)
                    .semantics(mergeDescendants = true) {}.heightIn(min = Spacing.Target).padding(vertical = Spacing.S),
                horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("${dayNames[r.day.dayOfWeek.ordinal]} ${r.day.dayOfMonth}", style = MaterialTheme.typography.bodyLarge)
                    Text(parts, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
                r.mood?.let { Text(moodNames[it - 1], style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
            }
            HorizontalDivider(color = Pixel.Border)
        }
    }
}

@Composable
internal fun JournalExportFoot(model: AppModel) {
    val files = model.files ?: return
    if (model.careData.journal.isEmpty()) return
    var asking by remember { mutableStateOf(false) }
    PixelButton("Export journal as text", { asking = true }, Modifier.fillMaxWidth().padding(Spacing.Page), Pixel.InkSoft)
    if (asking) NavSheet("Export journal", { asking = false }) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            Text("This file is not locked. Anyone who has it can read what you wrote.", style = MaterialTheme.typography.bodyLarge)
            PixelButton("Save text file", { asking = false; model.say(files.save("pokelife-journal-${model.care.today}.txt", journalText(model.careData))) }, Modifier.fillMaxWidth(), ModuleAccent.CARE.accent, main = true)
            PixelButton("Cancel", { asking = false }, Modifier.fillMaxWidth(), Pixel.InkSoft)
        }
    }
}
