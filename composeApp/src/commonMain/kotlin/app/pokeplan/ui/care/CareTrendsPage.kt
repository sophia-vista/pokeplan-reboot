package app.pokeplan.ui.care

import app.pokeplan.ui.theme.SectionLabel
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.pokeplan.care.CareTrends
import app.pokeplan.care.Emotion
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.dayMonth
import app.pokeplan.ui.screens.dayNames
import app.pokeplan.ui.theme.focusRing
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.math.roundToInt

@Composable
internal fun CareTrendsView(model: AppModel) = app.pokeplan.ui.theme.ModuleTone(ModuleAccent.CARE) { TrendsView(model) }

@Composable
private fun TrendsView(model: AppModel) {
    val care = model.care
    val data = model.careData
    var back by remember { mutableStateOf(0) }
    val month = care.month(care.today.plus(DatePeriod(months = -back)))
    val name = month.first.month.name.lowercase().replaceFirstChar { it.uppercase() } + " " + month.first.year
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                    PixelIconButton("chevron-left", "Earlier month", { back++ }, Pixel.InkSoft)
                    Text(name, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    PixelIconButton("chevron-right", "Later month", { back-- }, Pixel.InkSoft, enabled = back > 0)
                }
                MoodMonth(month)
                Legend()
        }
        val days = month.routineDaysPlanned
        Line("oaks-parcel", "Routines", if (days == 0) "Nothing planned" else "Done on ${month.routineDaysDone} of ${count(days, "day")}") {
            val last = month.days.last()
            val each = data.routines.map { r -> r.title to r.completions.count { it >= month.first && it <= last } }.filter { it.second > 0 }
            if (each.isEmpty()) Text("Nothing ticked this month", style = MaterialTheme.typography.bodyLarge)
            each.forEach { (title, n) -> Figure(title, count(n, "time")) }
            Figure("Best week so far", "${care.bestWeek()}")
        }
        Line("soothe-bell", "Calm", "${count(month.calmTimes, "time")}, ${count(month.calmMinutes, "minute")}") {
            Figure("Skills practised in the last 7 days", "${care.skillsLast7Days()}")
        }
        Line("tropic-mail", "Journal", count(month.entries, "entry", "entries")) {
            val tags = data.journal.filter { it.day >= month.first && it.day <= month.days.last() }.flatMap { it.tags }.groupingBy { it }.eachCount()
            if (tags.isEmpty()) Text("No tags this month", style = MaterialTheme.typography.bodyLarge)
            tags.entries.sortedByDescending { it.value }.forEach { Figure(it.key, "${it.value}") }
        }
        Line("heart-scale", "Feelings and urges", "Each one over time") { OverTime(model) }
        TagMoodList(model, month.first)
    }
}

@Composable
private fun TagMoodList(model: AppModel, month: LocalDate) {
    val data = model.careData
    if (CareTrends.tagsByDay(data).isEmpty()) return
    val name = month.month.name.lowercase().replaceFirstChar { it.uppercase() }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        SectionLabel("Tags and mood, $name")
        CareTrends.tagMoods(data, month).forEach { Figure(it.tag, "Mostly ${moodNames[it.mood - 1].lowercase()}, ${count(it.days, "day")}") }
        Text("A tag shows here after ${CareTrends.TAG_DAYS_NEEDED} days with a mood.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

private fun count(n: Int, one: String, many: String = one + "s") = "$n ${if (n == 1) one else many}"

@Composable
private fun MoodMonth(month: CareTrends.Month) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            app.pokeplan.ui.AppFormats.display.week().map { dayNames[it.ordinal] }.forEach { Text(it.take(2), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
        }
        val cells: List<LocalDate?> = List(app.pokeplan.ui.AppFormats.display.leadingBlanks(month.first)) { null } + month.days
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                for (i in 0 until 7) {
                    val day = week.getOrNull(i)
                    if (day == null) Box(Modifier.weight(1f)) else {
                        val mood = month.moods[day]
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).clip(PixelShape)
                                .let { if (mood == null) it.border(Sizes.Hairline, Pixel.Border, PixelShape) else it.background(Pixel.MoodScale[mood - 1]) }
                                .clearAndSetSemantics { contentDescription = day.dayMonth() + ", " + (mood?.let { moodNames[it - 1] } ?: "no mood") },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("${day.dayOfMonth}", style = MaterialTheme.typography.labelMedium, color = when (mood) { null -> Pixel.InkSoft; 5 -> Color.White; else -> Pixel.MoodInk })
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend() {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        moodNames.forEachIndexed { i, mood ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(Spacing.M).background(Pixel.MoodScale[i]))
                Text(mood, style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft)
            }
        }
    }
}

@Composable
private fun Line(icon: String, title: String, summary: String, content: @Composable () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = Spacing.Target).focusRing(PixelShape)
                    .clickable(onClickLabel = if (open) "Close" else "Open", role = Role.Button) { open = !open }
                    .semantics(mergeDescendants = true) { contentDescription = "$title, $summary" },
                horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically,
            ) {
                ItemIcon(icon, Modifier.size(Sizes.IconL), size = Sizes.IconL, description = null)
                Column(Modifier.weight(1f).clearAndSetSemantics {}) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
                    Text(summary, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
                Glyph(if (open) "chevron-up" else "chevron-down", Pixel.InkSoft, size = Spacing.L)
            }
            if (open) content()
            HorizontalDivider(color = Pixel.Border)
        }
    }
}

@Composable
private fun Figure(label: String, value: String) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun OverTime(model: AppModel) {
    val care = model.care
    val data = model.careData
    val weeks = care.feelingWeeks(8)
    val urges = (data.settings.urges + data.diary.flatMap { it.urges.keys }).distinct()
    val feelings = Emotion.entries.map { it.label }
    var picked by remember { mutableStateOf(Emotion.JOY.label) }
    PixelDropdown(feelings + urges.map { "Urge: $it" }, picked, { it ?: "" }, { p -> if (p != null) picked = p }, Modifier.fillMaxWidth(), label = "Feeling or urge")
    val emotion = Emotion.entries.firstOrNull { it.label == picked }
    val urge = picked.removePrefix("Urge: ")
    val rows = weeks.mapNotNull { w ->
        val average = if (emotion != null) w.averages[emotion] else {
            val end = w.weekStart.plus(DatePeriod(days = 7))
            data.diary.filter { it.day >= w.weekStart && it.day < end }.mapNotNull { it.urges[urge] }.takeIf { it.isNotEmpty() }?.average()
        }
        average?.let { w.weekStart to it }
    }
    if (rows.isEmpty()) Text("No ratings yet", style = MaterialTheme.typography.bodyLarge)
    rows.asReversed().forEach { (start, average) ->
        val label = "${emotion?.label ?: urge} ${(average * 10).roundToInt() / 10.0} of 5"
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text("Week of ${start.dayMonth()}: $label", style = MaterialTheme.typography.bodyMedium)
            PixelBar((average / 5).toFloat(), Modifier.fillMaxWidth(), Pixel.Tone, label = label)
        }
    }
}
