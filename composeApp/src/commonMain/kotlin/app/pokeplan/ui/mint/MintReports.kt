package app.pokeplan.ui.mint

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import app.pokeplan.mint.BudgetPeriod
import app.pokeplan.mint.CategoryTrend
import app.pokeplan.mint.FlowPoint
import app.pokeplan.mint.Installments
import app.pokeplan.mint.MintInsights
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.MintTrends
import app.pokeplan.mint.Money
import app.pokeplan.mint.NetTrend
import app.pokeplan.mint.OverviewCounts
import app.pokeplan.mint.TrendAxis
import app.pokeplan.mint.TrendPeriod
import app.pokeplan.mint.TrendSpan
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.screens.ChartEnds
import app.pokeplan.ui.screens.ChartLabels
import app.pokeplan.ui.screens.ChartPlot
import app.pokeplan.ui.screens.Headline
import app.pokeplan.ui.screens.LabelValueRow
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.chartDot
import app.pokeplan.ui.screens.chartDotted
import app.pokeplan.ui.screens.chartGap
import app.pokeplan.ui.screens.chartLine
import app.pokeplan.ui.screens.chartPicked
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import kotlinx.datetime.LocalDate
import kotlin.math.abs

private const val FIRST_CATEGORIES = 6
private val BAR_MAX = 24.dp
private val PAIR_MAX = 16.dp

internal class ReportText(private val model: AppModel, val weekly: Boolean) {
    private val currency = model.mintData.settings.currency
    val hidden = model.mintData.settings.hideValues
    private val today = model.store.today
    val unit = if (weekly) "week" else "month"

    fun amount(minor: Long): String = Money.whole(minor, currency, hidden)

    fun signed(minor: Long): String = when {
        hidden || minor == 0L -> amount(minor)
        else -> (if (minor > 0) "+" else "-") + amount(abs(minor))
    }

    fun axis(minor: Long, axis: TrendAxis): String = if (hidden) "" else MintTrends.axisLabel(minor, axis, currency)

    fun name(p: TrendPeriod): String = when {
        weekly -> "${AppFormats.dayMonth(p.from)} to ${AppFormats.dayMonth(p.lastDay)}"
        p.from.year != today.year -> AppFormats.monthYear(p.from)
        else -> AppFormats.month(p.from)
    }

    fun during(p: TrendPeriod): String = if (!p.running) name(p) else if (weekly) "This week so far" else "${AppFormats.month(p.from)} so far"

    fun endOf(p: TrendPeriod): String = if (weekly) AppFormats.dayMonth(p.lastDay) else "the end of ${name(p)}"

    fun day(d: LocalDate): String = AppFormats.dayMonth(d)

    fun spoken(title: String, periods: List<TrendPeriod>, value: (Int) -> String?): String =
        if (hidden) "$title. Amounts are hidden." else title + ". " + periods.indices.joinToString(". ") { name(periods[it]) + ", " + (value(it) ?: "nothing recorded") }
}

@Composable
internal fun MintReportsPage(model: AppModel) {
    val data = model.mintData
    val today = model.store.today
    val weekStart = model.data.settings.weekStart
    val span = model.mintChartSpan ?: remember(data, today, weekStart) { MintTrends.opening(data, today, weekStart) }
    val periods = remember(data, today, weekStart, span) { MintTrends.periods(data, span, today, weekStart) }
    val categories = remember(data, periods) { MintTrends.categories(data, periods) }
    val text = remember(data, today, span, AppFormats.display) { ReportText(model, span.weekly) }
    var open by remember { mutableStateOf<Opened?>(null) }
    var keptScroll by remember { mutableStateOf<Int?>(null) }
    val scroll = LocalMintPage.current?.scroll
    LaunchedEffect(open) { if (open == null) keptScroll?.let { withFrameNanos { }; scroll?.scrollTo(it) } }
    open?.let { opened ->
        UpTo { open = null }
        val trend = categories.firstOrNull { it.categoryId == opened.categoryId }
            ?: CategoryTrend(opened.categoryId, periods.map { p -> 0L.takeIf { p.recorded } }, null)
        MintTitle(categoryName(model, opened.categoryId), categoryIcon(opened.categoryId))
        SpanKeys(model, span)
        CategoryPage(model, periods, trend, text)
        return
    }
    UpTo { model.leaveReports() }
    MintTitle("Reports")
    val net = remember(data, periods, today) { MintTrends.net(data, periods, today) }
    val charted = net.first != null || periods.any { it.recorded } || model.mintChartSpan != null
    if (charted) {
        SpanKeys(model, span)
        NetBlock(net, periods, text)
        Rule()
        val flow = remember(data, periods) { MintTrends.flow(data, periods) }
        val usual = MintTrends.usualDifference(flow)
        Accordion("Money in and spent", summary = usual?.takeIf { !text.hidden }?.let { "${text.signed(it)} a ${text.unit}" }) { FlowBlock(flow, usual, text) }
        Rule()
        CategoryRows(model, categories, text) { keptScroll = scroll?.value; open = Opened(it) }
        Rule()
    }
    val (from, end) = MintRules.periodOf(BudgetPeriod.MONTHLY, today)
    Accordion("This month", summary = text.amount(MintRules.spent(data, from, end, data.settings.currency).coerceAtLeast(0)) + " spent", startOpen = !charted) { MonthFigures(model, from, end) }
    Rule()
    Accordion("Insights", startOpen = !charted) { InsightLines(model) }
}

private class Opened(val categoryId: String?)

private fun categoryName(model: AppModel, id: String?): String = model.mintData.categories.firstOrNull { it.id == id }?.name ?: "No category"

@Composable
private fun SpanKeys(model: AppModel, span: TrendSpan) {
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        TrendSpan.entries.forEach { s -> TabButton(s.label, s == span, { model.mintChartSpan = s }, Modifier.weight(1f), horizontal = Spacing.XS) }
    }
}

@Composable
private fun PeriodAxis(periods: List<TrendPeriod>, picked: Int, text: ReportText) {
    if (text.weekly) ChartEnds(AppFormats.dayMonth(periods.first().from), AppFormats.dayMonth(periods[periods.size / 2].from), "This week")
    else ChartLabels(periods.map { p -> AppFormats.month(p.from).take(if (periods.size > TrendSpan.HALF_YEAR.count) 1 else 3) }, picked)
}

@Composable
private fun Soft(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)

@Composable
private fun NetBlock(net: NetTrend, periods: List<TrendPeriod>, text: ReportText) {
    var tapped by remember(net) { mutableStateOf<Int?>(null) }
    val picked = tapped ?: net.points.lastIndex
    val point = net.points[picked]
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        SectionLabel("Net position")
        Headline(point.netMinor?.let(text::amount) ?: "Nothing recorded", netCaption(net, picked, text), large = true)
        if (picked == net.points.lastIndex && !text.hidden) accountNotes(net, text).forEach { Soft(it) }
        val values = net.points.map { if (text.hidden) null else it.netMinor }
        val axis = MintTrends.axis(values.filterNotNull(), fromZero = false)
        val accent = accent
        val ink = Pixel.Ink
        val soft = Pixel.InkSoft
        ChartPlot(
            text.axis(axis.highMinor, axis), text.axis(axis.lowMinor, axis), values.size,
            text.spoken("Net position", periods) { i -> net.points[i].netMinor?.let(text::amount) },
            onPick = { tapped = it }, under = { PeriodAxis(periods, picked, text) },
        ) {
            chartPicked(picked, values.size, soft)
            val column = size.width / values.size
            val inset = 3.dp.toPx()
            fun y(v: Long) = size.height - inset - share(v, axis) * (size.height - inset * 2)
            if (axis.lowMinor < 0 && axis.highMinor > 0) drawRect(soft, Offset(0f, y(0)), Size(size.width, Sizes.Hairline.toPx()))
            val points = values.mapIndexed { i, v -> v?.let { Offset(column * i + column / 2f, y(it)) } }
            chartLine(points, accent)
            points.forEachIndexed { i, at -> if (at == null) chartGap(column * (i + 0.24f), column * 0.52f, soft) else chartDot(at, i == picked, accent, ink) }
        }
        if (text.hidden) Soft("Amounts are hidden.")
        else gapNote(net, text)?.let { Soft(it) }
    }
}

internal fun netCaption(net: NetTrend, picked: Int, text: ReportText): String {
    val point = net.points[picked]
    if (!point.period.running) return text.endOf(point.period).replaceFirstChar { it.uppercase() }
    val change = net.changeMinor
    val first = net.first
    if (text.hidden || change == null || first == null) return "Today"
    val since = text.endOf(first.period)
    return if (change == 0L) "Today, the same as at $since" else "Today, " + (if (change > 0) "up " else "down ") + "${text.amount(abs(change))} since $since"
}

internal fun accountNotes(net: NetTrend, text: ReportText): List<String> = listOfNotNull(
    net.addedMinor.takeIf { it != 0L }?.let { minor ->
        val accounts = if (net.addedCount == 1) "an account you added" else "accounts you added"
        if (minor > 0) "${text.amount(minor)} was in $accounts" else "${text.amount(-minor)} was owed on $accounts"
    },
    net.leftMinor.takeIf { it != 0L }?.let { minor ->
        val accounts = if (net.leftCount == 1) "an account you archived" else "accounts you archived"
        if (minor > 0) "${text.amount(minor)} left with $accounts" else "${text.amount(-minor)} owed left with $accounts"
    },
)

internal fun gapNote(net: NetTrend, text: ReportText): String? {
    val started = net.points.indexOfFirst { it.netMinor != null }
    if (started < 0) return null
    if (net.points.count { it.netMinor != null } == 1) return "The line starts with your second ${text.unit}."
    val gaps = net.points.drop(started).filter { it.netMinor == null }
    return when (gaps.size) {
        0 -> null
        1 -> "Nothing was recorded " + (if (text.weekly) "from " else "in ") + "${text.name(gaps.single().period)}."
        else -> "${gaps.size} of these ${text.unit}s have no records."
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowBlock(flow: List<FlowPoint>, usual: Long?, text: ReportText) {
    var tapped by remember(flow) { mutableStateOf<Int?>(null) }
    val picked = tapped ?: flow.lastIndex
    val point = flow[picked]
    val periods = flow.map { it.period }
    val accent = accent
    val soft = Pixel.InkSoft
    val paper = Pixel.Paper
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        if (point.period.recorded) Headline(text.signed(point.differenceMinor), "${text.during(point.period)}: ${text.amount(point.inMinor)} in, ${text.amount(point.spentMinor)} spent", large = true)
        else Headline("Nothing recorded", text.during(point.period), large = true)
        val shown = flow.map { if (text.hidden || !it.period.recorded) null else it.inMinor.coerceAtLeast(0) to it.spentMinor.coerceAtLeast(0) }
        val axis = MintTrends.axis(shown.filterNotNull().flatMap { listOf(it.first, it.second) }, fromZero = true)
        ChartPlot(
            text.axis(axis.highMinor, axis), text.axis(axis.lowMinor, axis), shown.size,
            text.spoken("Money in and spent", periods) { i -> flow[i].takeIf { it.period.recorded }?.let { "${text.amount(it.inMinor)} in, ${text.amount(it.spentMinor)} spent" } },
            onPick = { tapped = it }, under = { PeriodAxis(periods, picked, text) },
        ) {
            chartPicked(picked, shown.size, soft)
            val column = size.width / shown.size
            val width = minOf(column * 0.34f, PAIR_MAX.toPx())
            val gap = Sizes.Hairline.toPx()
            shown.forEachIndexed { i, pair ->
                val middle = column * i + column / 2f
                if (pair == null) { chartGap(column * (i + 0.24f), column * 0.52f, soft); return@forEachIndexed }
                bar(middle - width - gap, width, share(pair.first, axis), accent, BarLook.OPEN, paper)
                bar(middle + gap, width, share(pair.second, axis), accent, if (periods[i].running) BarLook.RUNNING else BarLook.FULL, paper)
            }
        }
        if (!text.hidden) FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Legend("Money in", BarLook.OPEN)
            Legend("Spent", BarLook.FULL)
            Legend("Not over yet", BarLook.RUNNING)
        }
        if (usual != null && !text.hidden) Soft("In a usual ${text.unit}, ${text.signed(usual)}")
    }
}

private enum class BarLook { OPEN, FULL, RUNNING }

private fun share(minor: Long, axis: TrendAxis): Float = ((minor - axis.lowMinor).toDouble() / (axis.highMinor - axis.lowMinor)).toFloat().coerceIn(0f, 1f)

private fun DrawScope.bar(left: Float, width: Float, share: Float, accent: Color, look: BarLook, paper: Color) {
    if (share <= 0f) return
    val line = Sizes.Line.toPx()
    val x = left.toInt().toFloat()
    val top = (size.height * (1f - share)).toInt().toFloat().coerceAtMost(size.height - line * 2)
    if (look == BarLook.FULL) { drawRect(accent, Offset(x, top), Size(width, size.height - top)); return }
    drawRect(accent, Offset(x, top), Size(width, size.height - top))
    val edge = line.coerceAtMost(width / 4f)
    val inner = Size(width - edge * 2, size.height - top - edge)
    drawRect(paper, Offset(x + edge, top + edge), inner)
    if (look == BarLook.RUNNING) drawRect(accent.copy(alpha = 0.45f), Offset(x + edge, top + edge), inner)
}

@Composable
private fun Legend(label: String, look: BarLook) {
    val accent = accent
    val paper = Pixel.Paper
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Canvas(Modifier.size(Spacing.M)) { bar(0f, size.width, 1f, accent, look, paper) }
        Soft(label)
    }
}

@Composable
private fun CategoryRows(model: AppModel, categories: List<CategoryTrend>, text: ReportText, onOpen: (String?) -> Unit) {
    var all by remember { mutableStateOf(false) }
    app.pokeplan.ui.theme.GroupBox("Spending by category") {
        if (categories.isEmpty()) Text("Nothing spent here yet.", style = MaterialTheme.typography.bodyLarge)
        val shown = if (all) categories else categories.take(FIRST_CATEGORIES)
        shown.forEachIndexed { i, trend ->
            if (i > 0) Rule()
            val name = categoryName(model, trend.categoryId)
            MintLine(onClick = { onOpen(trend.categoryId) }, onClickLabel = "Open $name", trail = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    SmallBars(trend.spentMinor.map { it.takeIf { !text.hidden } })
                    Glyph("chevron-right", Pixel.InkSoft, size = Spacing.L)
                }
            }) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
                    ItemIcon(categoryIcon(trend.categoryId), size = 28.dp, description = null)
                    Column {
                        Text(name, style = MaterialTheme.typography.bodyLarge)
                        Soft(text.amount(trend.nowMinor) + trend.usualMinor?.takeIf { !text.hidden }?.let { ", usually ${text.amount(it)}" }.orEmpty())
                    }
                }
            }
        }
        if (categories.size > FIRST_CATEGORIES) {
            Rule()
            TextLink(if (all) "Show fewer" else "${categories.size - FIRST_CATEGORIES} more", { all = !all }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SmallBars(values: List<Long?>) {
    val accent = accent
    val soft = Pixel.InkSoft
    val paper = Pixel.Paper
    val most = values.maxOf { it ?: 0L }
    Canvas(Modifier.size(64.dp, Sizes.Icon).clearAndSetSemantics { }) {
        val column = size.width / values.size
        val width = column - Sizes.Line.toPx()
        values.forEachIndexed { i, v ->
            if (v == null || v <= 0L || most <= 0L) chartGap(column * i, width, soft)
            else bar(column * i, width, (v.toDouble() / most).toFloat(), accent, if (i == values.lastIndex) BarLook.RUNNING else BarLook.FULL, paper)
        }
    }
}

@Composable
private fun CategoryPage(model: AppModel, periods: List<TrendPeriod>, trend: CategoryTrend, text: ReportText) {
    val data = model.mintData
    val today = model.store.today
    var tapped by remember(trend) { mutableStateOf<Int?>(null) }
    val picked = tapped ?: periods.lastIndex
    val period = periods[picked]
    val name = categoryName(model, trend.categoryId)
    val accent = accent
    val ink = Pixel.Ink
    val soft = Pixel.InkSoft
    val paper = Pixel.Paper
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Headline(trend.spentMinor[picked]?.let(text::amount) ?: "Nothing recorded", text.during(period), large = true)
        if (period.running && !text.hidden) remember(data, periods, trend, today) { MintTrends.sameDaysBefore(data, periods, today, trend.categoryId) }
            ?.let { Soft("By ${text.day(it.through)} it was ${text.amount(it.spentMinor)}") }
        val shown = trend.spentMinor.map { v -> v?.takeIf { !text.hidden }?.coerceAtLeast(0) }
        val usual = trend.usualMinor?.takeIf { !text.hidden && it > 0 }
        val axis = MintTrends.axis(shown.filterNotNull() + listOfNotNull(usual), fromZero = true)
        ChartPlot(
            text.axis(axis.highMinor, axis), text.axis(axis.lowMinor, axis), shown.size,
            text.spoken(name, periods) { i -> trend.spentMinor[i]?.let(text::amount) },
            onPick = { tapped = it }, under = { PeriodAxis(periods, picked, text) },
        ) {
            chartPicked(picked, shown.size, soft)
            val column = size.width / shown.size
            val width = minOf(column * 0.52f, BAR_MAX.toPx())
            shown.forEachIndexed { i, v ->
                val left = column * i + (column - width) / 2f
                if (v == null) chartGap(left, width, soft) else bar(left, width, share(v, axis), accent, if (periods[i].running) BarLook.RUNNING else BarLook.FULL, paper)
            }
            if (usual != null) chartDotted(size.height * (1f - share(usual, axis)), ink)
        }
        if (text.hidden) Soft("Amounts are hidden.")
        if (usual != null) Soft("Dotted line: your usual ${text.unit}, ${text.amount(usual)}")
        val highest = trend.spentMinor.indices.maxByOrNull { trend.spentMinor[it] ?: Long.MIN_VALUE }
        if (highest != null && !text.hidden) trend.spentMinor[highest]?.takeIf { it > 0 }?.let { Soft("Highest: ${text.name(periods[highest])}, ${text.amount(it)}") }
    }
    val id = trend.categoryId ?: return
    MintFoot {
        PixelButton("Show records", {
            model.mintFilterCategory = id
            model.mintFilterRange = Triple(text.name(period), period.from, period.lastDay)
            model.mintSection = MintSection.ACTIVITY
        }, Modifier.weight(1f), ModuleAccent.MINT.accent, main = true)
    }
}

@Composable
private fun MonthFigures(model: AppModel, from: LocalDate, end: LocalDate) {
    val mint = model.mint
    val data = model.mintData
    val currency = data.settings.currency
    val spent = MintRules.spent(data, from, end, currency)
    val earned = MintRules.earned(data, from, end, currency)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (data.transactions.none { it.day >= from && it.day < end && it.currency == currency }) Text("Nothing recorded in ${Money.label(currency)} yet.", style = MaterialTheme.typography.bodyLarge)
        else {
            LabelValueRow("Money in", mint.show(earned, currency))
            LabelValueRow("Spent", mint.show(spent.coerceAtLeast(0), currency))
            LabelValueRow("Difference", mint.show(earned - spent, currency))
            val flow = Installments.cashFlow(data, from, end, currency)
            LabelValueRow("Cash in", mint.show(flow.inflowMinor, currency))
            LabelValueRow("Cash out", mint.show(flow.outflowMinor, currency))
            LabelValueRow("Net movement", mint.show(flow.netMinor, currency))
            Text("Money that really moved through your wallets and banks; repaying a card or pay later counts as out.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            MintRules.spendingByCategory(data, from, end, currency).take(6).forEach { (id, minor) ->
                LabelValueRow(data.categories.firstOrNull { it.id == id }?.name ?: "No category", mint.show(minor, currency), soft = true)
            }
        }
    }
}

@Composable
private fun InsightLines(model: AppModel) {
    val mint = model.mint
    val data = model.mintData
    val today = model.store.today
    val currency = data.settings.currency
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        val recurring = remember(data, today) { MintInsights.recurring(data, today) }
        val changes = remember(data, today) { MintInsights.changes(data, BudgetPeriod.MONTHLY, today, model.data.settings.weekStart).take(4) }
        val merchants = remember(data, today) { MintInsights.merchants(data, today) }
        val forecast = remember(data, today) { MintInsights.forecast(data, today, 30) }
        if (data.transactions.isEmpty()) {
            Text("Record a few expenses and this fills itself.", style = MaterialTheme.typography.bodyLarge)
        } else {
            if (recurring.isNotEmpty()) {
                SectionLabel("Looks like a subscription")
                recurring.take(4).forEach { r ->
                    LabelValueRow(r.payee, mint.show(r.averageMinor, r.currency) + ", about every " + r.everyDays + " days", soft = true)
                }
            }
            if (changes.isNotEmpty()) {
                SectionLabel("Against last month")
                changes.forEach { c ->
                    val name = data.categories.firstOrNull { it.id == c.categoryId }?.name ?: "No category"
                    val sign = if (c.differenceMinor >= 0) "+" else "-"
                    LabelValueRow(name, sign + mint.show(abs(c.differenceMinor), currency) + (c.percent?.let { " (" + it + "%)" } ?: ""), soft = true)
                }
            }
            if (merchants.isNotEmpty()) {
                SectionLabel("Where it goes")
                merchants.forEach { m -> LabelValueRow(m.payee, mint.show(m.totalMinor, currency) + " in " + m.count + (if (m.count == 1) " record" else " records"), soft = true) }
            }
            SectionLabel("Next 30 days")
            LabelValueRow("Known payments", mint.show(forecast.comingOutMinor, currency), soft = true)
            LabelValueRow("Usual spending", mint.show(forecast.usualSpendingMinor, currency), soft = true)
            if (forecast.comingInMinor > 0) LabelValueRow("Expected in", mint.show(forecast.comingInMinor, currency), soft = true)
            LabelValueRow("Likely left", mint.show(forecast.netMinor, currency), soft = true)
            Text("A forecast from what is recorded, not a promise.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        Accordion("How available money is worked out") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                MintInsights.availableLines(data, currency, today, OverviewCounts.days(data, today))
                    .forEach { line -> Text(line, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
            }
        }
    }
}
