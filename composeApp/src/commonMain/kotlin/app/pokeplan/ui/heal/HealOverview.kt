package app.pokeplan.ui.heal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import app.pokeplan.heal.HealData
import app.pokeplan.heal.HealRules
import app.pokeplan.heal.HealUnits
import app.pokeplan.heal.MeasureType
import app.pokeplan.ui.screens.SettingLine
import app.pokeplan.ui.theme.SectionLabel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.pokeplan.heal.HealTrends
import app.pokeplan.heal.ReadingGroup
import app.pokeplan.heal.ReadingGroups
import app.pokeplan.heal.SourceKind
import app.pokeplan.heal.HealImport
import app.pokeplan.heal.TrendSources
import app.pokeplan.heal.TrendView
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.screens.shortDate
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.degreeSafe
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import kotlinx.datetime.LocalDate

private class BodyLine(val title: String, val view: TrendView?, val group: ReadingGroup?, val open: () -> Unit)

@Composable
internal fun WellnessOverview(model: AppModel) {
    val data = model.healData
    val groups = ReadingGroups.withData(data)
    fun reading(g: ReadingGroup) = BodyLine(if (g == ReadingGroup.SKIN_TEMPERATURE) "Skin" else g.label, readingTrend(g), g) { model.healReadingGroup = g; model.healPeriodOpen = false; model.healWellnessTab = 3 }
    var choosing by remember { mutableStateOf(false) }
    var fromWatch by remember { mutableStateOf(false) }
    FootedPage(
        foot = {
            if (choosing) {
                PixelButton("Water", { model.openHealForm(HealSection.WELLNESS, 1) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                PixelButton("Sleep", { model.openHealForm(HealSection.WELLNESS, 4) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                PixelButton("Measure", { model.openHealForm(HealSection.WELLNESS, 2) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            } else PixelButton("Add", { choosing = true }, Modifier.weight(1f), Pixel.Tone, compact = true, main = true)
        },
    ) {
        HealScene(model, HealPlace.BODY)
        WaterWeek(model)
        val main = listOfNotNull(
            BodyLine("Water", TrendView.HYDRATION, null) { model.healWellnessTab = 1 },
            BodyLine("Sleep", TrendView.SLEEP, null) { model.healWellnessTab = 4 },
            BodyLine("Weight", TrendView.WEIGHT, null) { model.healWellnessTab = 2 },
            if (ReadingGroup.STEPS in groups) reading(ReadingGroup.STEPS) else null,
        )
        BodyLines(model, main)
        val watch = groups.filter { it != ReadingGroup.STEPS }.map(::reading)
        if (watch.isNotEmpty()) Column {
            if (!fromWatch) SettingLine("From your watch", "${watch.size} more", { fromWatch = true }, placeholder = "")
            else {
                SectionLabel("From your watch")
                BodyLines(model, watch)
            }
        }
        SettingLine(
            "Food", data.meals.maxByOrNull { it.atMillis }?.let { "Last ${it.day.short()}" }.orEmpty(),
            { model.healWellnessTab = 5 }, placeholder = "Not logged",
        )
        SettingLine(
            "Period", data.periods.maxByOrNull { it.day }?.let { "Started ${it.day.short()}" }.orEmpty(),
            { model.healReadingGroup = null; model.healPeriodOpen = true; model.healWellnessTab = 3 }, placeholder = "Not logged",
        )
    }
}

private fun iconOf(line: BodyLine): String = when {
    line.view == TrendView.HYDRATION -> "moomoo-milk"
    line.view == TrendView.SLEEP -> "heal-ball"
    line.view == TrendView.WEIGHT -> "leaf-stone"
    line.group == ReadingGroup.STEPS -> "bicycle"
    else -> "heart-scale"
}

@Composable
private fun WaterWeek(model: AppModel) {
    val data = model.healData
    val today = model.store.today
    val days = (6 downTo 0).map { LocalDate.fromEpochDays(today.toEpochDays() - it) }
    val drunk = days.map { HealRules.hydrationOn(data, it) }
    val logged = drunk.filterNotNull()
    if (logged.isEmpty()) return
    app.pokeplan.ui.theme.LeadBox {
        app.pokeplan.ui.theme.PixelTitle("Water this week")
        val average = HealRules.format(logged.average().toInt() / 1000.0)
        Text("Averaged $average L over ${logged.size} ${if (logged.size == 1) "day" else "days"} logged", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        WeekBars(days, drunk, today, "ml")
    }
}

@Composable
private fun BodyLines(model: AppModel, lines: List<BodyLine>) {
    val data = model.healData
    val today = model.store.today
    Column {
        lines.forEachIndexed { i, c ->
            if (i > 0) HorizontalDivider(color = Pixel.Border)
            val trend = remember(data, today, c.view, app.pokeplan.ui.AppFormats.fahrenheit) { c.view?.let { HealTrends.of(it, data, today, HealTrends.WINDOW, app.pokeplan.ui.AppFormats.fahrenheit) } }
            val index = trend?.lastIndex
            val value = index?.let { trend.values[it] }?.let(trend::valueLabel)
            val fallback = c.group?.let { ReadingGroups.latest(data, it, app.pokeplan.ui.AppFormats.fahrenheit) }
            val latest = latestOf(data, c.view)
            val shown = value ?: fallback?.line ?: latest?.first ?: "Not logged"
            val caption = if (index != null) dayName(trend.days[index], today) else (fallback?.day ?: latest?.second)?.let { dayName(it, today) }.orEmpty()
            Row(
                Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).clickable(onClickLabel = "Open ${c.title}", role = Role.Button, onClick = c.open).padding(vertical = Spacing.S),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
            ) {
                app.pokeplan.ui.ItemIcon(iconOf(c), description = null)
                Text(c.title, Modifier.weight(1.4f), style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
                Column(Modifier.weight(1.4f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    Text(degreeSafe(shown), style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
                    if (caption.isNotEmpty()) Text(caption, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                }
                Box(Modifier.weight(0.8f)) { if (trend != null) MiniTrend(trend, Modifier.fillMaxWidth().height(32.dp)) }
            }
        }
    }
}

internal fun latestOf(data: HealData, view: TrendView?): Pair<String, LocalDate>? = when (view) {
    TrendView.HYDRATION -> HealRules.lastDrink(data)?.let { d -> HealRules.hydrationOn(data, d.day)?.let { "$it ml" to d.day } }
    TrendView.SLEEP -> HealRules.latestSleep(data)?.let { HealRules.duration(it.minutes) to it.day }
    TrendView.WEIGHT -> HealRules.latestMeasurement(data, MeasureType.WEIGHT)?.let { HealUnits.show(it, data.settings.weightUnit) to it.day }
    else -> null
}

@Composable
internal fun CycleChart(model: AppModel) {
    val data = model.healData
    val cycles = remember(data) { HealTrends.cycles(data) } ?: return
    var picked by remember(cycles) { mutableStateOf<Int?>(null) }
    val selected = (picked ?: cycles.lastIndex).coerceIn(0, cycles.lastIndex)
    val top = ((cycles.maxOf { it.days } + 4) / 5 * 5).toFloat()
    val accent = ModuleAccent.HEAL.accent
    val soft = Pixel.InkSoft
    val grid = Pixel.Border
    val summary = "Cycle length, ${HealTrends.cycleCaption(cycles)}"
    val periods = data.periods
    val sources = TrendSources(
        manual = periods.count { it.source == SourceKind.MANUAL },
        imported = periods.count { it.source == SourceKind.IMPORTED },
        huawei = periods.count { it.source == SourceKind.IMPORTED && it.provenance?.provider == HealImport.PROVIDER_HUAWEI_SCREEN },
    )
    OpenSection {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("Cycle length")
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text("${cycles[selected].days} days", style = MaterialTheme.typography.headlineMedium, color = Pixel.Ink)
                Text("Cycle starting ${cycles[selected].start.short()}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Column(Modifier.width(52.dp).height(132.dp).clearAndSetSemantics { }, verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.End) {
                    Text(top.toInt().toString(), style = MaterialTheme.typography.bodySmall, color = soft)
                    Text("0", style = MaterialTheme.typography.bodySmall, color = soft)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    Canvas(
                        Modifier.fillMaxWidth().height(132.dp).semantics { contentDescription = summary }
                            .pointerInput(cycles) { detectTapGestures { at -> picked = (at.x / (size.width / cycles.size)).toInt().coerceIn(0, cycles.lastIndex) } },
                    ) {
                        val t = 1.dp.toPx().coerceAtLeast(1f)
                        val dash = 4.dp.toPx()
                        for (k in 0..2) {
                            val y = (size.height - t) * k / 2f
                            var x = 0f
                            while (x < size.width) { drawRect(grid, Offset(x, y), Size(minOf(dash, size.width - x), t)); x += dash * 2 }
                        }
                        val colW = size.width / cycles.size
                        val barW = (colW * 0.52f).coerceAtLeast(3.dp.toPx())
                        cycles.forEachIndexed { i, c ->
                            val left = (i * colW + colW / 2f - barW / 2f).toInt().toFloat()
                            if (i == selected) drawRect(soft.copy(alpha = 0.16f), Offset((i * colW).toInt().toFloat(), 0f), Size(colW, size.height))
                            val h = (size.height * c.days / top).coerceAtLeast(3.dp.toPx())
                            drawRect(accent, Offset(left, (size.height - h).toInt().toFloat()), Size(barW, h))
                        }
                    }
                    Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(cycles.first().start.short(), style = MaterialTheme.typography.bodySmall, color = soft)
                        Text(cycles.last().start.short(), style = MaterialTheme.typography.bodySmall, color = Pixel.Ink)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text(HealTrends.cycleCaption(cycles), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                Text("A cycle runs from one start to the next. The one now running has no length yet, and nothing is predicted.", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                val read = if (sources.huawei > 0 && data.settings.huaweiLastReadMillis > 0) ", last read ${data.settings.huaweiLastReadMillis.shortDate()}" else ""
                if (sources.line.isNotEmpty()) Text(sources.line + read, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            }
        }
    }
}
