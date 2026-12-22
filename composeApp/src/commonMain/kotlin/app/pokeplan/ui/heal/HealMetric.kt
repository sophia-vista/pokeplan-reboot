package app.pokeplan.ui.heal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.pokeplan.heal.HealRules
import app.pokeplan.heal.HealTrends
import app.pokeplan.heal.TrendView
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.long
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import androidx.compose.material3.HorizontalDivider
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * The top of a metric's own page (HEAL.md "A metric's own page"): the latest value in large figures, the chart and its ranges. With too little
 * to draw, or charts switched off, the newest record stands alone.
 */
@Composable
internal fun MetricPage(
    model: AppModel, view: TrendView, note: String = "", range: Int? = null, onRange: ((Int) -> Unit)? = null, long: Boolean = true,
    fallback: Pair<String, LocalDate>? = null,
) {
    val data = model.healData
    val today = model.store.today
    val drawn = remember(data, today, view) { HealTrends.of(view, data, today, HealTrends.WINDOW) != null }
    if (drawn) MetricChart(model, view, sharedRange = range, bare = true, note = note, onRange = onRange, long = long)
    else {
        val latest = fallback ?: latestOf(data, view)
        Headline(latest?.first ?: "Not logged", latest?.let { dayName(it.second, today) + note }.orEmpty(), large = true)
    }
}

/**
 * The period calendar (HEAL.md "Period"): two months with the first days marked, a tap to mark or unmark one, and Started today at the foot.
 * No flow, no prediction and no word about a length.
 */
@Composable
internal fun PeriodPage(model: AppModel) {
    val data = model.healData
    val today = model.store.today
    val starts = data.periods.mapTo(HashSet()) { it.day }
    val inside = HealRules.periodDaysMarked(data.periods)
    var back by remember { mutableStateOf(0) }
    fun toggle(day: LocalDate) {
        val before = model.healData
        if (day in starts) { model.heal.unmarkPeriodStart(day); model.offerUndo("Removed: ${day.short()}") { model.heal.restore(before) } }
        else { model.heal.markPeriodStart(day); model.haptic(); model.offerUndo("Marked: ${day.short()}") { model.heal.restore(before) } }
    }
    FootedPage(
        foot = {
            PixelButton("Started today", { toggle(today) }, Modifier.weight(1f), Pixel.Tone, enabled = today !in starts, compact = true, main = true)
        },
    ) {
        val cycleDay = HealRules.cycleDay(data.periods, today)
        val cycles = HealTrends.cycles(data)
        val latest = starts.filter { it <= today }.maxOrNull()
        Headline(
            cycleDay?.let { "Day $it" } ?: "Not logged",
            latest?.let { "Started ${it.long()}" + cycles?.let { c -> ". Cycles ${c.minOf { it.days }} to ${c.maxOf { it.days }} days" }.orEmpty() } ?: "Tap the first day of a period",
            large = true,
        )
        val first = LocalDate(today.year, today.month, 1)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            Weekdays(model)
            listOf(back + 1, back).forEach { ago -> Month(model, first.minus(DatePeriod(months = ago)), starts, inside, ::toggle) }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                PixelButton("Earlier months", { back += 2 }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                if (back > 0) PixelButton("Later months", { back -= 2 }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            }
        }
        latest?.let { PeriodDaysRow(model, it) }
        CycleChart(model)
        if (data.periods.isNotEmpty()) Accordion("All starts", summary = "${starts.size} ${if (starts.size == 1) "start" else "starts"}") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) { PeriodStartsList(model) }
        }
    }
}

@Composable
private fun Weekdays(model: AppModel) {
    val weekStart = model.data.settings.weekStart
    Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        (0..6).forEach { i ->
            val d = kotlinx.datetime.DayOfWeek.entries[(weekStart.ordinal + i) % 7]
            Text(d.name.take(2).lowercase().replaceFirstChar { it.uppercase() }, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        }
    }
}

@Composable
private fun Month(model: AppModel, first: LocalDate, starts: Set<LocalDate>, inside: Set<LocalDate>, toggle: (LocalDate) -> Unit) {
    val today = model.store.today
    val weekStart = model.data.settings.weekStart
    val length = first.plus(DatePeriod(months = 1)).toEpochDays() - first.toEpochDays()
    val blank = (first.dayOfWeek.ordinal - weekStart.ordinal + 7) % 7
    val name = first.month.name.lowercase().replaceFirstChar { it.uppercase() }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Text(if (first.year == today.year) name else "$name ${first.year}", style = MaterialTheme.typography.titleMedium)
        val cells = List(blank) { null } + (0 until length.toInt()).map { LocalDate.fromEpochDays(first.toEpochDays() + it) }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                week.forEach { day ->
                    if (day == null) Box(Modifier.weight(1f)) else {
                        val marked = day in starts
                        val within = !marked && day in inside && day <= today
                        val open = day <= today
                        Box(
                            Modifier.weight(1f).defaultMinSize(minHeight = Spacing.Target)
                                .background(if (marked) Pixel.Rose else if (within) Pixel.Rose.copy(alpha = 0.3f) else Pixel.Panel)
                                .clickable(enabled = open, role = Role.Button) { toggle(day) }
                                .semantics { contentDescription = day.short() + if (marked) ", first day" else if (within) ", period day" else ""; selected = marked },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                day.dayOfMonth.toString(), Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.bodyMedium,
                                color = when { marked -> Color.White; !open -> Pixel.InkSoft; else -> Pixel.Ink },
                            )
                        }
                    }
                }
                repeat(7 - week.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

/** How many days the period that began on [start] lasted, as a stepper. Unset until the player says. */
@Composable
private fun PeriodDaysRow(model: AppModel, start: LocalDate) {
    val days = HealRules.cycleStarts(model.healData.periods).firstOrNull { it.day == start }?.periodDays
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(
            days?.let { "Lasted $it ${if (it == 1) "day" else "days"}" } ?: "Days it lasted",
            Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
        )
        PixelButton(
            "Less", { model.heal.setPeriodDays(start, days?.takeIf { it > 1 }?.minus(1)) },
            color = Pixel.InkSoft, enabled = days != null, compact = true,
        )
        PixelButton("More", { model.heal.setPeriodDays(start, (days ?: 0) + 1) }, color = Pixel.Tone, enabled = (days ?: 0) < HealRules.PERIOD_DAYS.last, compact = true)
    }
}

/** Every first day, newest first, with the cycle's length once the next has started. Dates only; a wrong one is removed, with Undo. */
@Composable
private fun PeriodStartsList(model: AppModel) {
    var shown by remember { mutableStateOf(30) }
    val starts = HealRules.cycleStarts(model.healData.periods).asReversed()
    var open by remember { mutableStateOf<LocalDate?>(null) }
    Column {
        starts.take(shown).forEach { p ->
            HistoryRow(onClick = { open = if (open == p.day) null else p.day }, onClickLabel = "Show options") {
                Text(p.day.short(), style = MaterialTheme.typography.bodyLarge)
                Text(p.cycleDays?.let { "Cycle of $it days" } ?: "Length not known", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            if (open == p.day) PeriodDaysRow(model, p.day)
            if (open == p.day) RowKeys(null) {
                val before = model.healData
                model.heal.unmarkPeriodStart(p.day)
                model.offerUndo("Deleted: period start") { model.heal.restore(before) }
                open = null
            }
            HorizontalDivider(color = Pixel.Border)
        }
    }
    if (starts.size > shown) PixelButton("Show older", { shown += 30 }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
}
