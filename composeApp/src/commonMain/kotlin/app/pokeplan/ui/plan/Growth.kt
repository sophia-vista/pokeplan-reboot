package app.pokeplan.ui.plan

import app.pokeplan.kit.plural
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Spacing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.roundToInt
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.pokeplan.plan.PlanInsights
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.pokemon.pct
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.dayMonth
import app.pokeplan.ui.screens.label
import app.pokeplan.app.plan.trend
import app.pokeplan.app.plan.wheel

private val growthRanges = listOf(7, 30, 90)

@Composable
internal fun GrowthView(model: AppModel) {
    var days by remember { mutableStateOf(7) }
    val wheel = model.store.wheel(days)
    val trend = model.store.trend(6)

    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        growthRanges.forEach { d -> TabButton("$d days", d == days, { days = d }, Modifier.weight(1f), role = androidx.compose.ui.semantics.Role.RadioButton) }
    }
    Accordion("Where your effort went", startOpen = true) {
    GroupBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            val lists = model.data.lists
            val busy = wheel.lists.filter { wheel.score(it) > 0 }.sortedByDescending { wheel.score(it) }
            fun nameOf(id: String?) = lists.firstOrNull { it.id == id }?.name ?: "No list"
            fun colorOf(id: String?) = lists.firstOrNull { it.id == id }?.let { Color(it.color) } ?: Pixel.Gray
            if (busy.isEmpty()) Text("Nothing finished in the last $days days yet.", style = MaterialTheme.typography.bodyLarge) // copy-ok: result
            busy.forEach { c ->
                val tasks = wheel.tasksDone[c] ?: 0
                val minutes = wheel.focusMinutes[c] ?: 0
                val share = (wheel.share(c) * 100).roundToInt()
                Column(Modifier.semantics(mergeDescendants = true) {
                    contentDescription = "${nameOf(c)}: ${plural(tasks, "task")}, $minutes minutes focused, $share percent of your effort"
                }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        Text(nameOf(c), Modifier.width(84.dp), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Box(Modifier.weight(1f)) { PixelBar(wheel.share(c).toFloat(), color = colorOf(c)) }
                        Text("$share%", Modifier.width(44.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("${plural(tasks, "task")}, $minutes min", Modifier.padding(start = 92.dp), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft)
                }
            }
        }
    }
    }
    PlanInsights.estimateAccuracy(model.data.tasks)?.let { acc ->
        Accordion("Your estimates") {
        GroupBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                val pct = (acc.averageRatio * 100).roundToInt()
                Text(
                    when (acc.bias) {
                        PlanInsights.Bias.UNDERESTIMATES -> "Tasks take longer: about $pct% of what you guess" // copy-ok: result
                        PlanInsights.Bias.OVERESTIMATES -> "Tasks take less: about $pct% of what you guess" // copy-ok: result
                        PlanInsights.Bias.ABOUT_RIGHT -> "Your guesses are about right ($pct% of the estimate)." // copy-ok: result
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
    }
    Accordion("Week by week") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            WeekBars(
                "Tasks finished per week",
                trend, { it.tasksDone }, { it.toString() }, Pixel.Tone,
            )
            WeekBars(
                "Focus per week",
                trend, { it.focusMinutes }, { if (it >= 60) "${it / 60}h ${it % 60}m" else "${it}m" }, Pixel.Tone,
            )
        }
    }
}

@Composable
private fun WeekBars(
    title: String, weeks: List<PlanInsights.WeekPoint>, value: (PlanInsights.WeekPoint) -> Int, label: (Int) -> String, color: Color,
) {
    GroupBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            val max = (weeks.maxOfOrNull(value) ?: 0).coerceAtLeast(1)
            Row(Modifier.fillMaxWidth().height(130.dp), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
                weeks.forEachIndexed { i, w ->
                    val v = value(w)
                    val week = if (i == weeks.lastIndex) "this week" else "week of ${w.weekStart.dayMonth()}"
                    Column(
                        Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = "$title, $week: ${label(v)}" },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(label(v), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        Box(Modifier.fillMaxWidth().height((80 * v / max + 4).dp).background(color, PixelShape))
                        Text(if (i == weeks.lastIndex) "now" else w.weekStart.dayMonth(), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ProgressView(model: AppModel) {
    app.pokeplan.ui.theme.ModuleTone(app.pokeplan.ui.theme.ModuleAccent.PLAN) { GrowthView(model) }
}
