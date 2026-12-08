package app.pokeplan.ui.heal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import kotlinx.datetime.TimeZone
import app.pokeplan.ui.screens.TabButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.pokeplan.app.AppModel
import app.pokeplan.heal.HealInsights
import app.pokeplan.heal.HealTrends
import app.pokeplan.heal.Trend
import app.pokeplan.heal.TrendKind
import app.pokeplan.heal.TrendView
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Spacing

/**
 * HEAL's small trend chart behind a pull-down (owner answer 3C, 3 December 2026; HEAL.md 2.4D, REP-064): the last 28 days of one metric, drawn in code as square columns, a line
 * or a bar from the day's lowest to highest reading. A day with nothing logged is left empty (never zero, never joined across); neutral ink, no red or green, no arrow, no
 * target line. The text alternative is the summary line, and the view's own rows below are the table. Nothing below three logged days (no placeholder); off with Insights.
 */
@Composable
internal fun TrendChart(model: AppModel, view: TrendView) {
    val data = model.healData
    val today = model.store.today
    val trend = remember(data, today, view) { HealTrends.of(view, data, today) } ?: return
    Accordion("Trend", summary = "${HealTrends.WINDOW} days", modifier = Modifier.padding(bottom = Spacing.S)) {
        TrendCanvas(trend)
    }
}

private val CHART_HEIGHT = 96.dp

@Composable
private fun TrendCanvas(trend: Trend) {
    val ink = Pixel.Ink
    val frame = Pixel.Border
    val accent = ModuleAccent.HEAL.accent
    // Columns start at zero because they are totals; a line or a range spans the data's own lowest to highest.
    val floor = if (trend.view.kind == TrendKind.BARS) 0.0 else trend.lowest
    val top = trend.highest.let { if (it <= floor) floor + 1.0 else it }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Column(Modifier.width(72.dp).height(CHART_HEIGHT).clearAndSetSemantics { }, verticalArrangement = Arrangement.SpaceBetween) {
                Text(trend.label(top), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                Text(trend.label(floor), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            }
            Canvas(Modifier.weight(1f).height(CHART_HEIGHT).semantics { contentDescription = trend.summary }) {
                val h = size.height
                val n = trend.values.size
                val colW = size.width / n
                val barW = (colW * 0.7f).coerceAtLeast(2.dp.toPx())
                val pad = 2.dp.toPx()
                fun x(i: Int) = i * colW + colW / 2f
                fun y(v: Double): Float = (h - pad - ((v - floor) / (top - floor)).toFloat() * (h - 2 * pad)).coerceIn(pad, h - pad)
                drawLine(frame, Offset(0f, h - 1f), Offset(size.width, h - 1f), strokeWidth = 2.dp.toPx())
                when (trend.view.kind) {
                    TrendKind.BARS -> trend.values.forEachIndexed { i, d ->
                        if (d == null) return@forEachIndexed
                        val barTop = (h - (d.high / top).toFloat() * h).coerceAtMost(h - 2.dp.toPx())
                        drawRect(accent, Offset((x(i) - barW / 2f).toInt().toFloat(), barTop.toInt().toFloat()), Size(barW, h - barTop - 2.dp.toPx()))
                    }
                    TrendKind.RANGE -> trend.values.forEachIndexed { i, d ->
                        if (d == null) return@forEachIndexed
                        val hi = y(d.high); val lo = y(d.low)
                        drawRect(accent, Offset((x(i) - barW / 2f).toInt().toFloat(), hi.toInt().toFloat()), Size(barW, (lo - hi).coerceAtLeast(3.dp.toPx())))
                    }
                    TrendKind.LINE -> {
                        // A line joins only days that follow each other: a gap in the logging stays a gap.
                        for (i in 0 until n - 1) {
                            val a = trend.values[i]; val b = trend.values[i + 1]
                            if (a != null && b != null) drawLine(ink, Offset(x(i), y(a.high)), Offset(x(i + 1), y(b.high)), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Square)
                        }
                        val dot = 4.dp.toPx()
                        trend.values.forEachIndexed { i, d -> if (d != null) drawRect(ink, Offset(x(i) - dot / 2f, y(d.high) - dot / 2f), Size(dot, dot)) }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(trend.days.first().short(), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            Text("Today", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        }
    }
}

/**
 * Sleep by day (owner, 8 December 2026: "day by day charts, so i can see what part of the day i am asleep"; HEAL.md 2.4D): one strip per calendar day, midnight to midnight, with
 * the hours asleep filled in, newest day on top. A night that crosses midnight shows on both days. A day with nothing logged is an empty strip. Each strip reads its clock times
 * aloud; the night rows below are the table. Behind a pull-down on Sleep, 7 or 28 days.
 */
@Composable
internal fun SleepStrips(model: AppModel) {
    var span by remember { mutableStateOf(WEEK_DAYS) }
    val all = remember(model.healData, model.store.today) { HealTrends.sleepDays(model.healData, model.store.today, TimeZone.currentSystemDefault(), HealTrends.WINDOW) } ?: return
    val rows = all.take(span)
    val accent = ModuleAccent.HEAL.accent
    val frame = Pixel.Border
    Accordion("Sleep by day", summary = "last $span days", modifier = Modifier.padding(bottom = Spacing.S)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                TabButton("7 days", span == WEEK_DAYS, { span = WEEK_DAYS }, Modifier.weight(1f))
                TabButton("28 days", span == HealTrends.WINDOW, { span = HealTrends.WINDOW }, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Spacer(Modifier.width(DAY_LABEL))
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("0", "6", "12", "18", "24").forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft) }
                }
            }
            rows.forEach { d ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    Text(d.day.short(), Modifier.width(DAY_LABEL).clearAndSetSemantics { }, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                    Canvas(Modifier.weight(1f).height(STRIP_HEIGHT).semantics { contentDescription = d.day.short() + ": " + d.summary }) {
                        val w = size.width; val h = size.height
                        drawRect(frame.copy(alpha = 0.35f), Offset.Zero, size)
                        for (q in 1..3) drawRect(frame, Offset((w * q / 4f).toInt().toFloat(), 0f), Size(1.dp.toPx().coerceAtLeast(1f), h))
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

private val WEEK_DAYS = HealInsights.WEEK
private val DAY_LABEL = 72.dp
private val STRIP_HEIGHT = 14.dp
