package app.pokeplan.ui.heal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.pokeplan.heal.HealInsights
import app.pokeplan.heal.HealRules
import app.pokeplan.heal.HealTrends
import app.pokeplan.heal.SleepDay
import app.pokeplan.heal.Trend
import app.pokeplan.heal.TrendKind
import app.pokeplan.heal.TrendView
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.ChartEnds
import app.pokeplan.ui.screens.ChartLabels
import app.pokeplan.ui.screens.ChartPlot
import app.pokeplan.ui.screens.Headline
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.chartDot
import app.pokeplan.ui.screens.chartDotted
import app.pokeplan.ui.screens.chartGap
import app.pokeplan.ui.screens.chartLine
import app.pokeplan.ui.screens.chartPicked
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.screens.shortDate
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

private const val WEEK = 7

@Composable
internal fun MetricChart(
    model: AppModel, view: TrendView, sharedRange: Int? = null,
    bare: Boolean = false, note: String = "", onRange: ((Int) -> Unit)? = null, long: Boolean = true,
) {
    val data = model.healData
    val today = model.store.today
    val range = sharedRange ?: model.healChartRange ?: view.defaultDays
    val trend = remember(data, today, view, range, app.pokeplan.ui.AppFormats.fahrenheit) { HealTrends.of(view, data, today, range, app.pokeplan.ui.AppFormats.fahrenheit) } ?: return
    TrendChart(model, trend, range, sharedRange != null, bare, note, onRange, long)
}

@Composable
internal fun TrendChart(
    model: AppModel, trend: Trend, range: Int, shared: Boolean = false,
    bare: Boolean = false, note: String = "", onRange: ((Int) -> Unit)? = null, long: Boolean = true,
) {
    val view = trend.view
    val today = model.store.today
    var picked by remember(trend) { mutableStateOf<Int?>(null) }
    val selected = picked ?: trend.lastIndex
    ChartFrame(bare) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            if (!bare) PixelTitle(trend.name)
            val day = selected?.let { trend.values[it] }
            Headline(
                value = day?.let(trend::valueLabel) ?: "Not logged",
                caption = (selected?.let { dayName(trend.days[it], today) + partsNote(view, day) } ?: "Nothing logged in these ${trend.days.size} days") + note,
                large = bare,
            )
            day?.let(trend::versusAverage)?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
            val ink = Pixel.Ink
            val soft = Pixel.InkSoft
            val accent = ModuleAccent.HEAL.accent
            val empty = trend.logged.isEmpty()
            ChartPlot(
                if (empty) "" else trend.numberLabel(trend.axisHigh), if (empty) "" else trend.numberLabel(trend.axisLow), trend.values.size, trend.summary,
                onPick = { picked = it }, under = { DayAxis(trend, today) },
            ) { drawTrend(trend, selected, accent, ink, soft, dense = false) }
            if (bare) RangeKeys(range, long) { onRange?.invoke(it) ?: run { model.healChartRange = it } }
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text(trend.caption, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                trend.comparison?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
                if (trend.moving != null) Text("Thin line: the average of your weigh-ins over 7 days", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                if (trend.baseline != null) Text("Dotted line: your own average for these ${trend.days.size} days, not a medical baseline. This is skin temperature, not core temperature", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            }
            SourceLine(trend, model.healData.settings.huaweiLastReadMillis)
            if (!bare && !shared) RangeKeys(range) { model.healChartRange = it }
        }
    }
}

@Composable
private fun ChartFrame(bare: Boolean, content: @Composable () -> Unit) = if (bare) content() else OpenSection(content)

@Composable
internal fun RangeKeys(range: Int, long: Boolean = true, onPick: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        listOfNotNull(WEEK, HealTrends.WINDOW, HealTrends.LONG.takeIf { long }).forEach { n ->
            TabButton("$n days", range == n, { onPick(n) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SourceLine(trend: Trend, lastReadMillis: Long) {
    val line = trend.sources.line
    if (line.isEmpty()) return
    val read = if (trend.sources.huawei > 0 && lastReadMillis > 0) ", last read ${lastReadMillis.shortDate()}" else ""
    Text(line + read, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
}

private fun partsNote(view: TrendView, d: app.pokeplan.heal.TrendDay?): String {
    val n = d?.parts?.size ?: 0
    if (n < 2) return ""
    return ", $n " + if (view == TrendView.HYDRATION) "drinks" else "sessions"
}

@Composable
private fun DayAxis(trend: Trend, today: LocalDate) {
    if (trend.days.size <= WEEK) ChartLabels(trend.days.map { initial(it.dayOfWeek) }, trend.days.indexOf(today))
    else ChartEnds(trend.days.first().short(), trend.days[trend.days.size / 2].short(), "Today")
}

private fun initial(d: DayOfWeek): String = d.name.first().toString()

internal fun dayName(d: LocalDate, today: LocalDate): String = when (d.toEpochDays() - today.toEpochDays()) {
    0L -> "Today"
    -1L -> "Yesterday"
    else -> d.short()
}

internal fun DrawScope.drawTrend(trend: Trend, selected: Int?, accent: Color, ink: Color, soft: Color, dense: Boolean) {
    val n = trend.values.size
    val w = size.width; val h = size.height
    val colW = w / n
    val pad = (if (dense) 1.dp else 3.dp).toPx()
    val low = trend.axisLow; val span = (trend.axisHigh - low).takeIf { it > 0 } ?: 1.0
    fun x(i: Int) = i * colW + colW / 2f
    fun y(v: Double): Float = (h - pad - ((v - low) / span).toFloat() * (h - 2 * pad)).coerceIn(pad, h - pad)
    val barW = (colW * (if (n <= WEEK) 0.52f else if (dense) 0.7f else 0.66f)).coerceAtLeast(if (dense) 2.dp.toPx() else 3.dp.toPx())
    val tick = (if (dense) 1.dp else 2.dp).toPx()
    if (selected != null && !dense) chartPicked(selected, n, soft)
    if (!dense) trend.baseline?.let { chartDotted(y(it), ink) }
    when (trend.view.kind) {
        TrendKind.BARS -> trend.values.forEachIndexed { i, d ->
            val left = (x(i) - barW / 2f).toInt().toFloat()
            if (d == null) { chartGap(left, barW, soft, dense); return@forEachIndexed }
            val top = y(d.high).coerceAtMost(h - tick * 2)
            if (!dense && d.parts.size > 1) {
                val gap = 1.dp.toPx().coerceAtLeast(1f)
                val total = d.parts.sum()
                var bottom = h
                d.parts.forEach { part ->
                    val seg = (h - top) * (part / total).toFloat()
                    val y0 = bottom - seg
                    drawRect(accent, Offset(left, y0.toInt().toFloat()), Size(barW, if (seg > gap * 3) seg - gap else seg))
                    bottom = y0
                }
            } else drawRect(accent, Offset(left, top.toInt().toFloat()), Size(barW, h - top))
        }
        TrendKind.RANGE -> trend.values.forEachIndexed { i, d ->
            val left = (x(i) - barW / 2f).toInt().toFloat()
            if (d == null) { chartGap(left, barW, soft, dense); return@forEachIndexed }
            val hi = y(d.high); val lo = y(d.low)
            drawRect(accent, Offset(left, hi.toInt().toFloat()), Size(barW, (lo - hi).coerceAtLeast(if (dense) 4.dp.toPx() else 4.dp.toPx())))
        }
        TrendKind.LINE -> {
            val points = trend.values.mapIndexed { i, d -> d?.let { Offset(x(i), y(it.high)) } }
            chartLine(points, accent, dense)
            if (!dense) trend.moving?.let { m ->
                for (i in 1 until n) {
                    val a = m[i - 1]; val b = m[i]
                    if (a != null && b != null) drawLine(ink.copy(alpha = 0.7f), Offset(x(i - 1), y(a)), Offset(x(i), y(b)), strokeWidth = 1.dp.toPx().coerceAtLeast(1f))
                }
            }
            points.forEachIndexed { i, at -> if (at == null) chartGap(x(i) - barW / 2f, barW, soft, dense) else chartDot(at, i == selected && !dense, accent, ink, dense) }
        }
    }
}

@Composable
internal fun MiniTrend(trend: Trend, modifier: Modifier = Modifier) {
    val accent = ModuleAccent.HEAL.accent
    val ink = Pixel.Ink
    val soft = Pixel.InkSoft
    Canvas(modifier.clearAndSetSemantics { }) { drawTrend(trend, null, accent, ink, soft, dense = true) }
}

@Composable
internal fun SleepChart(model: AppModel, range: Int) {
    val today = model.store.today
    val all = remember(model.healData, today) { HealTrends.sleepDays(model.healData, today, TimeZone.currentSystemDefault(), HealTrends.WINDOW) } ?: return
    val rows = all.take(range)
    var picked by remember(rows) { mutableStateOf<LocalDate?>(null) }
    val selected: SleepDay? = rows.firstOrNull { it.day == picked } ?: rows.firstOrNull { it.spans.isNotEmpty() }
    val accent = ModuleAccent.HEAL.accent
    val grid = Pixel.Border
    val soft = Pixel.InkSoft
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("Sleep by day")
            Headline(
                value = selected?.takeIf { it.spans.isNotEmpty() }?.let { HealRules.duration(it.spans.sumOf { s -> s.to - s.from }) } ?: "Not logged",
                caption = selected?.let { dayName(it.day, today) + if (it.spans.isEmpty()) "" else ", " + it.summary(app.pokeplan.ui.AppFormats.display).removePrefix("asleep ") } ?: "",
            )
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Spacer(Modifier.width(DAY_LABEL))
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
                        (if (app.pokeplan.ui.AppFormats.hour12) listOf("12a", "6a", "12p", "6p", "12a") else listOf("0", "6", "12", "18", "24")).forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = soft) }
                    }
                }
                rows.forEach { d ->
                    Row(
                        Modifier.fillMaxWidth().clickable(onClickLabel = "Show " + d.day.short()) { picked = d.day },
                        horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stripLabel(d.day), Modifier.width(DAY_LABEL).clearAndSetSemantics { }, style = MaterialTheme.typography.bodySmall,
                            color = if (d.day == selected?.day) Pixel.Ink else soft, maxLines = 1, softWrap = false,
                        )
                        Canvas(Modifier.weight(1f).height(STRIP_HEIGHT).semantics { contentDescription = d.day.short() + ": " + d.summary(app.pokeplan.ui.AppFormats.display) }) {
                            val w = size.width; val h = size.height
                            drawRect(grid.copy(alpha = 0.4f), Offset.Zero, size)
                            for (q in 1..3) drawRect(grid, Offset((w * q / 4f).toInt().toFloat(), 0f), Size(1.dp.toPx().coerceAtLeast(1f), h))
                            d.spans.forEach { sp ->
                                val x0 = (w * sp.from / HealTrends.MINUTES_IN_DAY).toInt().toFloat()
                                val x1 = (w * sp.to / HealTrends.MINUTES_IN_DAY).toInt().toFloat()
                                drawRect(accent, Offset(x0, 0f), Size((x1 - x0).coerceAtLeast(2.dp.toPx()), h))
                            }
                        }
                    }
                }
            }
    }
}

private fun stripLabel(d: LocalDate): String = AppFormats.weekdayShort(d) + " " + d.dayOfMonth

private val DAY_LABEL = 68.dp
private val STRIP_HEIGHT = 18.dp
