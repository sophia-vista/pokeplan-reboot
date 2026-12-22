package app.pokeplan.ui.heal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.text.style.TextOverflow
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
import app.pokeplan.ui.theme.TextBox

/*
 * The Wellness overview (owner, 8 December 2026; HEAL.md 2.4E): one compact card per metric with its newest value, the day it belongs to and a miniature of the last 28 days. A
 * card opens the metric's own page. Nothing is hidden by it: the Water, Body and Readings views are unchanged behind their tabs. A metric with too little logged shows "Not
 * enough yet" and still opens (the page is where it is logged); a day with nothing is never a zero.
 */

private class OverviewCard(val title: String, val view: TrendView?, val group: ReadingGroup?, val open: () -> Unit)

@Composable
internal fun WellnessOverview(model: AppModel) {
    val data = model.healData
    val today = model.store.today
    val groups = ReadingGroups.withData(data)
    fun reading(g: ReadingGroup): () -> Unit = { model.healReadingGroup = g; model.healPeriodOpen = false; model.healWellnessTab = 3 }
    val cards = buildList<OverviewCard> {
        add(OverviewCard("Water", TrendView.HYDRATION, null) { model.healWellnessTab = 1 })
        add(OverviewCard("Weight", TrendView.WEIGHT, null) { model.healWellnessTab = 2 })
        if (ReadingGroup.STEPS in groups) add(OverviewCard("Steps", TrendView.STEPS, ReadingGroup.STEPS, reading(ReadingGroup.STEPS)))
        if (ReadingGroup.HEART in groups) add(OverviewCard("Heart rate", TrendView.HEART, ReadingGroup.HEART, reading(ReadingGroup.HEART)))
        if (ReadingGroup.SPO2 in groups) add(OverviewCard("Blood oxygen", TrendView.SPO2, ReadingGroup.SPO2, reading(ReadingGroup.SPO2)))
        if (ReadingGroup.SKIN_TEMPERATURE in groups) add(OverviewCard("Skin temperature", TrendView.SKIN_TEMPERATURE, ReadingGroup.SKIN_TEMPERATURE, reading(ReadingGroup.SKIN_TEMPERATURE)))
        if (ReadingGroup.STRESS in groups) add(OverviewCard("Stress", TrendView.STRESS, ReadingGroup.STRESS, reading(ReadingGroup.STRESS)))
        add(OverviewCard("Sleep", TrendView.SLEEP, null) { model.healWellnessTab = 4; model.healSection = HealSection.WELLNESS })
        add(OverviewCard("Exercise", TrendView.ACTIVITY, null) { model.healSection = HealSection.ACTIVITY })
        if (data.periods.isNotEmpty()) add(OverviewCard("Period", null, null) { model.healReadingGroup = null; model.healPeriodOpen = true; model.healWellnessTab = 3 })
    }
    cards.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            pair.forEach { c -> if (c.view == null) PeriodCard(model, c, Modifier.weight(1f).fillMaxHeight()) else MetricCard(model, c, Modifier.weight(1f).fillMaxHeight()) }
            if (pair.size == 1) Column(Modifier.weight(1f)) {}
        }
    }
    SyncBox(model)
}

/** Where Huawei Health was last read from, and the key that reads it again; the only place the overview speaks of the source (each chart says its own). */
@Composable
private fun SyncBox(model: AppModel) {
    val s = model.healData.settings
    val reader = model.huawei != null
    if (!reader && s.huaweiLastReadMillis == 0L && s.healthLastSyncMillis == 0L) return
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(
                if (s.huaweiLastReadMillis > 0) "Huawei Health last read ${s.huaweiLastReadMillis.shortDate()}" else if (reader) "Huawei Health not read yet" else "Last read ${s.healthLastSyncMillis.shortDate()}",
                style = MaterialTheme.typography.bodyLarge,
            )
            if (s.huaweiLastReadMillis > 0 && s.healthLastSyncMillis > 0) Text("Health Connect last read ${s.healthLastSyncMillis.shortDate()}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            if (reader) PixelButton(if (s.huaweiLastReadMillis > 0) "Read Huawei Health again" else "Read Huawei Health", { model.healSection = HealSection.CONNECTIONS }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        }
    }
}

@Composable
private fun MetricCard(model: AppModel, c: OverviewCard, modifier: Modifier) {
    val data = model.healData
    val today = model.store.today
    val trend = remember(data, today, c.view) { c.view?.let { HealTrends.of(it, data, today, HealTrends.WINDOW) } }
    val index = trend?.lastIndex
    val day = index?.let { trend.values[it] }
    val fallback = c.group?.let { ReadingGroups.latest(data, it) }
    val value = day?.let(trend::valueLabel) ?: fallback?.line ?: "Not enough yet"
    val caption = if (index != null) dayName(trend.days[index], today) else fallback?.day?.short().orEmpty()
    CardFrame(c.title, value, caption, modifier, c.open) {
        if (trend != null) MiniTrend(trend, Modifier.fillMaxWidth().height(32.dp))
    }
}

@Composable
private fun PeriodCard(model: AppModel, c: OverviewCard, modifier: Modifier) {
    val data = model.healData
    val latest = data.periods.maxByOrNull { it.day } ?: return
    val finished = HealTrends.cycles(data)?.lastOrNull()
    CardFrame(c.title, "Started ${latest.day.short()}", finished?.let { "Last finished cycle: ${it.days} days" } ?: "", modifier, c.open) {}
}

@Composable
private fun CardFrame(title: String, value: String, caption: String, modifier: Modifier, open: () -> Unit, mini: @Composable () -> Unit) {
    TextBox(
        modifier.clickable(onClickLabel = "Open $title", role = Role.Button, onClick = open),
        contentPadding = PaddingValues(horizontal = Spacing.M, vertical = Spacing.M),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(degreeSafe(value), style = MaterialTheme.typography.titleMedium, color = Pixel.Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (caption.isNotEmpty()) Text(caption, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft, maxLines = 2, overflow = TextOverflow.Ellipsis)
            mini()
        }
    }
}

/**
 * The length of each finished cycle, one column each from zero, oldest to newest (HEAL.md 8.3, 2.4E). History only: the cycle still running has no length, and nothing is
 * predicted. The headline is the cycle tapped (the newest by default). Nothing below two finished cycles.
 */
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
    TextBox {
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
