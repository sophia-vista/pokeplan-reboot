package app.pokeplan.ui.gear

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.theme.pixelFrame
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.gear.RATES_REFETCH_MS
import app.pokeplan.ui.gear.CalcEngine
import app.pokeplan.ui.gear.CalcResult
import app.pokeplan.ui.gear.Currencies
import app.pokeplan.ui.gear.RatesClient
import app.pokeplan.ui.gear.Travel
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.label
import app.pokeplan.app.gear.changeGear
import app.pokeplan.app.gear.saveGearRates

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CurrencyTool(model: AppModel, onUse: () -> Unit) {
    val store = model.store
    val gear = model.data.gear
    val rates = model.data.gearRates
    val home = gear.homeCurrency
    var status by remember { mutableStateOf("") }
    val client = remember { RatesClient() }
    DisposableEffect(client) { onDispose { client.close() } }
    val scope = rememberCoroutineScope()
    fun refresh() = scope.launch {
        status = "Fetching today's rates"
        val fresh = client.latest(store.nowMillis)
        if (fresh != null) { store.saveGearRates(fresh); status = "" } else status = (client.lastError ?: "Offline.") + (if (rates != null) " Showing the last rates." else "")
    }
    LaunchedEffect(Unit) { if (rates == null || (rates.date < store.today.toString().take(10) && store.nowMillis - rates.fetchedAtMillis !in 0..RATES_REFETCH_MS)) refresh() }

    ToolBody {
        if (rates == null) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(status.ifEmpty { "No rates yet" }, style = MaterialTheme.typography.bodyLarge)
                PixelButton("Fetch rates", { refresh() }, Modifier.fillMaxWidth(), Pixel.Tone)
            }
            return@ToolBody
        }
        val codes = remember(rates) { rates.perUsd.keys.toList() }
        val rows = Currencies.rows(home, gear.currencyBoard, rates.perUsd.keys)
        var active by rememberSaveable { mutableStateOf(rows.firstOrNull() ?: home) }
        var text by rememberSaveable { mutableStateOf("1000") }
        var pick by remember { mutableStateOf<String?>(null) } // the row whose currency is being changed; "" adds a new row
        var managing by remember { mutableStateOf(false) }
        var query by remember { mutableStateOf("") }
        var showCost by rememberSaveable { mutableStateOf(false) }
        if (active !in rows && rows.isNotEmpty()) active = rows.first()
        val amount = (CalcEngine.evaluate(text.replace(',', '.')) as? CalcResult.Value)?.value
        val foreign = active.takeIf { it != home } ?: rows.firstOrNull { it != home } ?: active
        var manualText by remember(foreign) { mutableStateOf(gear.manualRates[foreign]?.let { CalcEngine.format(it) } ?: "") }
        val age = runCatching { LocalDate.parse(rates.date).daysUntil(store.today) }.getOrNull()
        fun save(b: Currencies.Board) { store.changeGear { it.copy(homeCurrency = b.home, currencyBoard = b.board) } }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(status.ifEmpty { "ECB rate, " + (runCatching { LocalDate.parse(rates.date).let { d -> app.pokeplan.ui.AppFormats.dayMonth(d) } }.getOrNull() ?: rates.date) }, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                PixelIconButton(if (pick == "") "close" else "plus", if (pick == "") "Cancel" else "Add a currency", { pick = if (pick == "") null else ""; query = ""; managing = false }, Pixel.InkSoft, enabled = rows.size < Currencies.MAX_ROWS || pick == "")
                PixelIconButton(if (managing) "check" else "settings-cog", if (managing) "Done" else "Manage currencies", { managing = !managing; pick = null }, Pixel.InkSoft)
                PixelIconButton("reload", "Refresh rates", { refresh() }, Pixel.InkSoft)
            }
            if (age != null && age > 5) Text("Rates are $age days old", style = MaterialTheme.typography.bodyMedium, color = Pixel.Red)

            rows.forEach { code ->
                val r = Currencies.rate(active, code, rates, home, gear.manualRates)
                val shown = if (code == active) text else if (amount == null || r == null) "" else Currencies.plain(amount * r, code)
                CurrencyRow(code, Currencies.name(code), code == active, shown, onType = { active = code; text = it.take(20) }, onPick = { pick = if (pick == code) null else code; query = ""; managing = false })
            }
            if (foreign != home) Currencies.rate(home, foreign, rates, home, gear.manualRates)?.let { r ->
                Text("1 $home = ${CalcEngine.formatSignificant(r, 6)} $foreign${if (gear.manualRates[foreign] != null) " (your rate)" else ""}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            pick?.let { row ->
                PixelField(query, { query = it.take(24) }, Modifier.fillMaxWidth(), singleLine = true, label = if (row.isEmpty()) "Add a currency" else "Change $row to")
                Currencies.search(query, codes).filter { if (row.isEmpty()) it.code !in rows else it.code != row }.take(8).forEach { c ->
                    PixelButton(Currencies.label(c.code), {
                        if (row.isEmpty()) save(Currencies.add(home, gear.currencyBoard, c.code)) else save(Currencies.change(home, gear.currencyBoard, row, c.code))
                        active = c.code; pick = null; onUse()
                    }, Modifier.fillMaxWidth(), Pixel.InkSoft)
                }
            }
            if (managing) {
                Text("The top row is your home currency.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                rows.forEachIndexed { i, code ->
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        Text(Currencies.label(code), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        PixelIconButton("arrow-up", "Move $code up", { save(Currencies.move(home, gear.currencyBoard, code, up = true)) }, Pixel.InkSoft, enabled = i > 0)
                        PixelIconButton("arrow-down", "Move $code down", { save(Currencies.move(home, gear.currencyBoard, code, up = false)) }, Pixel.InkSoft, enabled = i < rows.lastIndex)
                        PixelIconButton("trash", "Remove $code", { save(Currencies.remove(home, gear.currencyBoard, code)) }, Pixel.InkSoft, enabled = rows.size > 1)
                    }
                }
            }

            PixelButton(if (showCost) "Hide what it really costs" else "What it really costs", { showCost = !showCost }, Modifier.fillMaxWidth(), Pixel.InkSoft)
            if (showCost) {
                if (foreign != home) {
                    FieldLabel("Offered rate ($foreign per 1 $home)")
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        PixelField(manualText, { manualText = it.take(14) }, Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), placeholder = "Your rate", error = if (manualText.isNotBlank() && manualText.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 && it.isFinite() } == null) "Enter a rate above 0, like 56.2." else null)
                        PixelButton("Use", { manualText.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 && it.isFinite() }?.let { v -> store.changeGear { g -> g.copy(manualRates = g.manualRates + (foreign to v)) } } }, Modifier.weight(0.5f), Pixel.Tone)
                        PixelIconButton("close", "Clear", { manualText = ""; store.changeGear { g -> g.copy(manualRates = g.manualRates - foreign) } }, Pixel.InkSoft)
                    }
                }
                var priceText by remember { mutableStateOf("") }
                var percentText by remember { mutableStateOf(if (gear.feePercent > 0) CalcEngine.format(gear.feePercent) else "") }
                var fixedText by remember { mutableStateOf(if (gear.feeFixed > 0) CalcEngine.format(gear.feeFixed) else "") }
                PixelField(priceText, { priceText = it.take(14) }, Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), label = "Price in $foreign", error = if (priceText.isNotBlank() && priceText.replace(',', '.').toDoubleOrNull() == null) NOT_A_NUMBER else null)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    fun fee(text: String): Double? = text.replace(',', '.').toDoubleOrNull()?.takeIf { v -> v >= 0 && v.isFinite() }
                    PixelField(
                        percentText, { percentText = it.take(8); if (it.isBlank()) store.changeGear { g -> g.copy(feePercent = 0.0) } else fee(it)?.let { v -> store.changeGear { g -> g.copy(feePercent = v) } } },
                        Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), label = "Fee %",
                        error = if (percentText.isNotBlank() && fee(percentText) == null) NOT_A_NUMBER else null,
                    )
                    PixelField(
                        fixedText, { fixedText = it.take(10); if (it.isBlank()) store.changeGear { g -> g.copy(feeFixed = 0.0) } else fee(it)?.let { v -> store.changeGear { g -> g.copy(feeFixed = v) } } },
                        Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), label = "Fixed fee ($home)",
                        error = if (fixedText.isNotBlank() && fee(fixedText) == null) NOT_A_NUMBER else null,
                    )
                }
                val price = priceText.replace(',', '.').toDoubleOrNull()
                val reference = Currencies.rate(home, foreign, rates, home, emptyMap())
                val cost = if (price == null || reference == null || foreign == home) null else Travel.estimate(price, reference, gear.manualRates[foreign], gear.feePercent, gear.feeFixed)
                if (foreign == home) Text("Pick the other currency as the one you are paying in.", style = MaterialTheme.typography.bodyMedium) // copy-ok: result
                else if (cost == null) Text("Type the price to see it.", style = MaterialTheme.typography.bodyMedium)
                else {
                    Text("Reference estimate: ${Currencies.format(cost.reference, home)}", style = MaterialTheme.typography.bodyLarge)
                    Text("At ${if (gear.manualRates[foreign] != null) "your rate" else "the reference rate"}: ${Currencies.format(cost.atQuotedRate, home)}", style = MaterialTheme.typography.bodyMedium)
                    Text("Fees: ${Currencies.format(cost.fees, home)}", style = MaterialTheme.typography.bodyMedium)
                    Text("You pay about ${Currencies.format(cost.total, home)}, ${Currencies.format(cost.extra, home)} (${CalcEngine.format(kotlin.math.round(cost.extraPercent * 100) / 100)}%) more than the reference.", style = MaterialTheme.typography.titleSmall) // copy-ok: result
                }
            }
        }
    }
}

/** One equal row of the board: tap the code to change the currency, type in the amount (every row is the source when typed in). */
@Composable
private fun CurrencyRow(code: String, name: String, active: Boolean, shown: String, onType: (String) -> Unit, onPick: () -> Unit) {
    val edge = if (active) Pixel.Blue else Pixel.Border
    Row(Modifier.fillMaxWidth().pixelFrame(if (active) Pixel.Shade else Pixel.Panel, edge), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Column(
            Modifier.weight(0.42f).defaultMinSize(minHeight = Spacing.Target).clickable(onClickLabel = "Change $code", onClick = onPick).padding(horizontal = Spacing.M, vertical = Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.XS),
        ) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text(code, style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
                Glyph("chevron-down", Pixel.InkSoft, size = 16.dp)
            }
            if (name.isNotEmpty()) Text(name, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 1)
        }
        BasicTextField(
            shown, onType,
            Modifier.weight(0.58f).defaultMinSize(minHeight = Spacing.Target).padding(horizontal = Spacing.M, vertical = Spacing.S).semantics { contentDescription = "$code amount" },
            textStyle = MaterialTheme.typography.titleLarge.copy(color = Pixel.Ink, textAlign = TextAlign.End),
            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii), cursorBrush = SolidColor(Pixel.Blue),
        )
    }
}
