package app.pokeplan.ui.mint

import app.pokeplan.ui.screens.LabelValueRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.pokeplan.mint.BreakdownLine
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.breakdown
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox

@Composable
internal fun OverviewBreakdownPage(model: AppModel) {
    val mint = model.mint
    val data = model.mintData
    val today = model.store.today
    val currencies = MintRules.netPosition(data, today).keys.toList().ifEmpty { listOf(data.settings.currency) }
    var cur by remember { mutableStateOf(data.settings.currency) }
    val b = MintRules.breakdown(data, cur, today)
    if (currencies.size > 1) PixelDropdown(currencies, cur, { it ?: "" }, { c -> if (c != null) cur = c }, Modifier.fillMaxWidth(), key = ModuleAccent.MINT.accent, label = "Currency")
    BreakdownRows(listOf("Net position", "Available")) { name ->
        val net = name == "Net position"
        BreakdownRow(name, if (net) "Assets less what you owe" else "Liquid accounts less bills due", mint.show(if (net) b.netMinor else b.availableMinor, cur))
    }
    @Composable
    fun accounts(title: String, rows: List<BreakdownLine>) {
        if (rows.isEmpty()) return
        SectionLabel(title)
        BreakdownRows(rows) { l ->
            val note = listOfNotNull(l.group.takeIf { it.isNotBlank() }, "not in total".takeIf { !l.counted }).joinToString(", ").replaceFirstChar { it.uppercase() }
            BreakdownRow(l.name, note, mint.show(l.balanceMinor, cur), "Show records of ${l.name}") {
                model.mintFilterAccount = l.accountId
                model.mintSection = MintSection.ACTIVITY
            }
        }
    }
    accounts("You have", b.assets)
    accounts("You owe", b.liabilities)
    SectionLabel("Available money")
    BreakdownRows(
        listOf(
            "Liquid accounts" to mint.show(b.liquidMinor, cur),
            "Bills due (${b.billsCount})" to "−" + mint.show(b.billsMinor, cur),
            "Credit bills due (${b.installmentsCount})" to "−" + mint.show(b.installmentsMinor, cur),
        ),
    ) { (label, value) -> BreakdownRow(label, "", value) }
    if (b.creditLines.isNotEmpty()) {
        SectionLabel("Credit lines")
        BreakdownRows(b.creditLines) { c ->
            Column(Modifier.fillMaxWidth().padding(vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text(c.name, style = MaterialTheme.typography.bodyLarge)
                LabelValueRow("Limit", mint.show(c.limitMinor, cur), soft = true)
                LabelValueRow("Owed", mint.show(c.owedMinor, cur), soft = true)
                LabelValueRow("Left", mint.show(c.leftMinor, cur), soft = true)
            }
        }
    }
}

@Composable
private fun <T> BreakdownRows(rows: List<T>, row: @Composable (T) -> Unit) {
    TextBox {
        Column {
            rows.forEachIndexed { i, item ->
                if (i > 0) HorizontalDivider(color = Pixel.Border)
                row(item)
            }
        }
    }
}

@Composable
private fun BreakdownRow(title: String, note: String, value: String, onClickLabel: String? = null, onClick: (() -> Unit)? = null) {
    MintLine(onClick = onClick, onClickLabel = onClickLabel, trail = { Text(value, style = MaterialTheme.typography.titleSmall) }) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OverviewCountsBox(model: AppModel) {
    val mint = model.mint
    val settings = model.mintData.settings
    Column(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("Overview counts")
            PixelDropdown(app.pokeplan.mint.OverviewWindow.entries.toList(), settings.overviewWindow, { it?.label ?: "" }, { w -> if (w != null) mint.setOverviewWindow(w) }, Modifier.fillMaxWidth(), key = ModuleAccent.MINT.accent, label = "Bills and installments due")
            PixelDropdown(app.pokeplan.mint.PayLaterCount.entries.toList(), settings.overviewPayLater, { it?.label ?: "" }, { c -> if (c != null) mint.setOverviewPayLater(c) }, Modifier.fillMaxWidth(), key = ModuleAccent.MINT.accent, label = "Pay later in net position")
        }
    }
}
