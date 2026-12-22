package app.pokeplan.ui.heal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.pokeplan.heal.HealInsights
import app.pokeplan.heal.HealRules
import app.pokeplan.heal.HealTrends
import app.pokeplan.heal.SleepDay
import app.pokeplan.heal.Trend
import app.pokeplan.heal.TrendKind
import app.pokeplan.heal.TrendView
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.screens.shortDate
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.degreeSafe
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/*
 * HEAL's charts (owner, 8 December 2026: "charts default, list secondary"; HEAL.md 2.4D, REP-064). Each metric opens on a dialogue box with its chart: a headline number
 * (the newest logged day, or the day the player taps), the chart drawn in code, a fact under it, and a 7 or 28 day switch. The list of entries sits behind a pull-down under it.
 * A day with nothing logged is a small tick, never a zero column and never joined across. Neutral ink and the HEAL accent: no red or green, no target, no arrow. The text
 * alternative is `Trend.summary`; the entries behind the pull-down are the table.
 */

private val PLOT_HEIGHT = 132.dp
private val AXIS_WIDTH = 52.dp
private const val WEEK = 7

/**
 * The card for one metric: title, headline, chart, the facts under it (the window, the period before it, what a drawn line means), where the data is from and the last read
 * time, and a 7, 28 or 90 day switch; nothing at all below three logged days (no placeholder). HEAL.md 2.4D, 2.4E.
 */
@Composable
internal fun MetricChart(
    model: AppModel, view: TrendView, sharedRange: Int? = null,
    /** On the metric's own page: no box and no title, the figures large, and [note] after the day. */
    bare: Boolean = false, note: String = "", onRange: ((Int) -> Unit)? = null, long: Boolean = true,
) {
    val data = model.healData
    val today = model.store.today
    val range = sharedRange ?: model.healChartRange ?: view.defaultDays
    val trend = remember(data, today, view, range) { HealTrends.of(view, data, today, range) } ?: return
    var picked by remember(trend) { mutableStateOf<Int?>(null) }
    val selected = picked ?: trend.lastIndex
    ChartFrame(bare) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            if (!bare) PixelTitle(view.title)
            val day = selected?.let { trend.values[it] }
            Headline(
                value = day?.let(trend::valueLabel) ?: "Not logged",
                caption = (selected?.let { dayName(trend.days[it], today) + partsNote(view, day) } ?: "Nothing logged in these ${trend.days.size} days") + note,
                large = bare,
            )
            day?.let(trend::versusAverage)?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                AxisLabels(trend)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    TrendPlot(trend, selected, { picked = it }, Modifier.fillMaxWidth().height(PLOT_HEIGHT))
                    DayAxis(trend, today)
                }
            }
            if (bare) RangeKeys(range, long) { onRange?.invoke(it) ?: run { model.healChartRange = it } }
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text(trend.caption, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                trend.comparison?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
                // What a drawn line is, in a line of text, so the chart needs no legend (2.4E): derived values are named as derived.
                if (trend.moving != null) Text("Thin line: the average of your weigh-ins over 7 days", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                if (trend.baseline != null) Text("Dotted line: your own average for these ${trend.days.size} days, not a medical baseline. This is skin temperature, not core temperature", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            }
            SourceLine(trend, model.healData.settings.huaweiLastReadMillis)
            if (!bare && sharedRange == null) RangeKeys(range) { model.healChartRange = it }
        }
    }
}

@Composable
private fun ChartFrame(bare: Boolean, content: @Composable () -> Unit) = if (bare) content() else TextBox(content = content)

/** The big number and the day it belongs to. */
@Composable
internal fun Headline(value: String, caption: String, large: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Text(degreeSafe(value), style = if (large) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium, color = Pixel.Ink)
        Text(caption, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

@Composable
internal fun RangeKeys(range: Int, long: Boolean = true, onPick: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        listOfNotNull(WEEK, HealTrends.WINDOW, HealTrends.LONG.takeIf { long }).forEach { n ->
            TabButton("$n days", range == n, { onPick(n) }, Modifier.weight(1f))
        }
    }
}

/** Where the window's records came from, and when Huawei Health was last read where any of them were (HEAL.md 2.4E). Nothing when the window holds no records. */
@Composable
private fun SourceLine(trend: Trend, lastReadMillis: Long) {
    val line = trend.sources.line
    if (line.isEmpty()) return
    val read = if (trend.sources.huawei > 0 && lastReadMillis > 0) ", last read ${lastReadMillis.shortDate()}" else ""
    Text(line + read, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
}

/** ", 3 drinks" or ", 2 sessions" for a day made of several entries. */
private fun partsNote(view: TrendView, d: app.pokeplan.heal.TrendDay?): String {
    val n = d?.parts?.size ?: 0
    if (n < 2) return ""
    return ", $n " + if (view == TrendView.HYDRATION) "drinks" else "sessions"
}

/** The top and bottom value of the plot, in the soft ink at its left. */
@Composable
private fun AxisLabels(trend: Trend, height: Dp = PLOT_HEIGHT) {
    Column(Modifier.width(AXIS_WIDTH).height(height).clearAndSetSemantics { }, verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.End) {
        Text(if (trend.logged.isEmpty()) "" else trend.numberLabel(trend.axisHigh), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        Text(if (trend.logged.isEmpty()) "" else trend.numberLabel(trend.axisLow), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
    }
}

/** The plot: gridlines, the marks, and a tap that picks a day. */
@Composable
private fun TrendPlot(trend: Trend, selected: Int?, onPick: (Int) -> Unit, modifier: Modifier) {
    val ink = Pixel.Ink
    val soft = Pixel.InkSoft
    val grid = Pixel.Border
    val accent = ModuleAccent.HEAL.accent
    Canvas(
        modifier
            .semantics { contentDescription = trend.summary }
            .pointerInput(trend) { detectTapGestures { at -> onPick((at.x / (size.width / trend.values.size)).toInt().coerceIn(0, trend.values.size - 1)) } },
    ) {
        drawGrid(grid)
        drawTrend(trend, selected, accent, ink, soft, dense = false)
    }
}

/** Weekday initials under each column for a week; the first date, the middle one and Today for a month. */
@Composable
private fun DayAxis(trend: Trend, today: LocalDate) {
    Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, horizontalArrangement = if (trend.days.size <= WEEK) Arrangement.Start else Arrangement.SpaceBetween) {
        if (trend.days.size <= WEEK) trend.days.forEach { d ->
            Text(
                initial(d.dayOfWeek), Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall,
                color = if (d == today) Pixel.Ink else Pixel.InkSoft,
            )
        } else {
            Text(trend.days.first().short(), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            Text(trend.days[trend.days.size / 2].short(), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            Text("Today", style = MaterialTheme.typography.bodySmall, color = Pixel.Ink)
        }
    }
}

private fun initial(d: DayOfWeek): String = d.name.first().toString()

internal fun dayName(d: LocalDate, today: LocalDate): String = when (d.toEpochDays() - today.toEpochDays()) {
    0L -> "Today"
    -1L -> "Yesterday"
    else -> d.short()
}

/** Three dashed lines (top, middle, bottom) behind the marks, a pixel at a time. */
private fun DrawScope.drawGrid(color: Color) {
    val dash = 4.dp.toPx()
    val t = 1.dp.toPx().coerceAtLeast(1f)
    for (k in 0..2) {
        val y = (size.height - t) * k / 2f
        var x = 0f
        while (x < size.width) { drawRect(color, Offset(x, y), Size(minOf(dash, size.width - x), t)); x += dash * 2 }
    }
}

/**
 * The marks of one trend, shared by the big plot and the small one on the Readings tiles. Columns grow from the bottom edge; a range is a bar from the day's lowest to highest;
 * a line joins only days that follow each other. A day with nothing is a tick on the bottom edge. [selected] gets a soft band behind it.
 */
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
    if (selected != null && !dense) drawRect(soft.copy(alpha = 0.16f), Offset((selected * colW).toInt().toFloat(), 0f), Size(colW, h))
    if (!dense) trend.baseline?.let { b ->
        val yb = y(b); val t = 1.dp.toPx().coerceAtLeast(1f)
        var px = 0f
        while (px < w) { drawRect(ink.copy(alpha = 0.6f), Offset(px, yb), Size(minOf(2.dp.toPx(), w - px), t)); px += 5.dp.toPx() }
    }
    when (trend.view.kind) {
        TrendKind.BARS -> trend.values.forEachIndexed { i, d ->
            val left = (x(i) - barW / 2f).toInt().toFloat()
            if (d == null) { drawRect(soft.copy(alpha = 0.55f), Offset(left, h - tick), Size(barW, tick)); return@forEachIndexed }
            val top = y(d.high).coerceAtMost(h - tick * 2)
            if (!dense && d.parts.size > 1) {
                // A day made of several drinks or sessions: each its own block, one pixel apart, so the pieces can be counted (2.4E).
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
            if (d == null) { drawRect(soft.copy(alpha = 0.55f), Offset(left, h - tick), Size(barW, tick)); return@forEachIndexed }
            val hi = y(d.high); val lo = y(d.low)
            drawRect(accent, Offset(left, hi.toInt().toFloat()), Size(barW, (lo - hi).coerceAtLeast(if (dense) 4.dp.toPx() else 4.dp.toPx())))
        }
        TrendKind.LINE -> {
            // Successive readings are joined: solid for neighbouring days, dashed and softer across a gap, so a gap in the logging stays visible and nothing is made up for it.
            val stroke = (if (dense) 1.5.dp else 2.dp).toPx()
            val dashed = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
            var prev = -1
            for (i in 0 until n) {
                val b = trend.values[i] ?: continue
                val a = trend.values.getOrNull(prev)
                if (prev >= 0 && a != null) {
                    if (i == prev + 1) drawLine(accent, Offset(x(prev), y(a.high)), Offset(x(i), y(b.high)), strokeWidth = stroke, cap = StrokeCap.Square)
                    else drawLine(accent.copy(alpha = 0.55f), Offset(x(prev), y(a.high)), Offset(x(i), y(b.high)), strokeWidth = stroke, pathEffect = dashed)
                }
                prev = i
            }
            if (!dense) trend.moving?.let { m ->
                // The derived line: thin, in ink, only between days that both have an average.
                for (i in 1 until n) {
                    val a = m[i - 1]; val b = m[i]
                    if (a != null && b != null) drawLine(ink.copy(alpha = 0.7f), Offset(x(i - 1), y(a)), Offset(x(i), y(b)), strokeWidth = 1.dp.toPx().coerceAtLeast(1f))
                }
            }
            val dot = (if (dense) 3.dp else 6.dp).toPx()
            trend.values.forEachIndexed { i, d ->
                if (d == null) { drawRect(soft.copy(alpha = 0.55f), Offset(x(i) - barW / 2f, h - tick), Size(barW, tick)); return@forEachIndexed }
                if (i == selected && !dense) drawRect(ink, Offset(x(i) - dot / 2f - 2.dp.toPx(), y(d.high) - dot / 2f - 2.dp.toPx()), Size(dot + 4.dp.toPx(), dot + 4.dp.toPx()))
                drawRect(accent, Offset(x(i) - dot / 2f, y(d.high) - dot / 2f), Size(dot, dot))
            }
        }
    }
}

/** A thumbnail of a trend for a list tile: the same marks, no grid, no labels. Silent (the tile's own text carries the meaning). */
@Composable
internal fun MiniTrend(trend: Trend, modifier: Modifier = Modifier) {
    val accent = ModuleAccent.HEAL.accent
    val ink = Pixel.Ink
    val soft = Pixel.InkSoft
    Canvas(modifier.clearAndSetSemantics { }) { drawTrend(trend, null, accent, ink, soft, dense = true) }
}

/**
 * Sleep by day (owner, 8 December 2026: "day by day charts, so i can see what part of the day i am asleep"): a strip per calendar day, midnight to midnight, the hours asleep
 * filled in, newest on top. The headline is the day picked (the newest by default); a night that crosses midnight shows on both days.
 */
@Composable
/** [range] is set by the length chart above it, which carries the range keys. */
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
                caption = selected?.let { dayName(it.day, today) + if (it.spans.isEmpty()) "" else ", " + it.summary.removePrefix("asleep ") } ?: "",
            )
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Spacer(Modifier.width(DAY_LABEL))
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("0", "6", "12", "18", "24").forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = soft) }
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
                        Canvas(Modifier.weight(1f).height(STRIP_HEIGHT).semantics { contentDescription = d.day.short() + ": " + d.summary }) {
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

/** "Wed 9": the weekday and the day of the month, short enough to stay on one line at a large text size. */
private fun stripLabel(d: LocalDate): String = d.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }.take(3) + " " + d.dayOfMonth

private val DAY_LABEL = 68.dp
private val STRIP_HEIGHT = 18.dp
