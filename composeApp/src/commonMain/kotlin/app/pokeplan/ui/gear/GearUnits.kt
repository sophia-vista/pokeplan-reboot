package app.pokeplan.ui.gear

import app.pokeplan.ui.Sfx
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.gear.CalcEngine
import app.pokeplan.ui.gear.CalcResult
import app.pokeplan.ui.gear.UnitCatalog
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.short
import app.pokeplan.app.gear.changeGear

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UnitsTool(model: AppModel, onUse: () -> Unit) {
    val store = model.store
    val gear = model.data.gear
    val clipboard = LocalClipboardManager.current
    var query by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf(gear.unitCategory.takeIf { UnitCatalog.category(it) != null } ?: "length") }
    val category = UnitCatalog.category(categoryId)!!
    var fromIndex by remember(categoryId) { mutableStateOf(0) }
    var toIndex by remember(categoryId) { mutableStateOf(1.coerceAtMost(category.units.lastIndex)) }
    var text by remember { mutableStateOf("1") }
    val from = category.units[fromIndex]
    val to = category.units[toIndex]
    val parsed = (CalcEngine.evaluate(text.replace(',', '.')) as? CalcResult.Value)?.value
    val result = parsed?.let { UnitCatalog.convert(it, from, to) }
    val pairId = "${category.id}:${from.symbol}>${to.symbol}"

    fun choose(id: String, unitSymbol: String? = null) {
        categoryId = id; store.changeGear { it.copy(unitCategory = id) }
        val c = UnitCatalog.category(id)!!
        if (unitSymbol != null) { fromIndex = c.units.indexOfFirst { it.symbol == unitSymbol }.coerceAtLeast(0); toIndex = (if (fromIndex == 0) 1 else 0).coerceAtMost(c.units.lastIndex) }
        query = ""; onUse()
    }

    ToolBody {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelField(text, { text = it.take(30) }, Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii), label = "Amount (or a sum)")
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
                OptionPicker("From", category.units.map { "${it.symbol} (${it.name})" }, fromIndex, Modifier.weight(1f), short = category.units.map { it.symbol }) { fromIndex = it }
                PixelIconButton("repeat", "Swap", { val f = fromIndex; fromIndex = toIndex; toIndex = f; onUse() }, Pixel.InkSoft)
                OptionPicker("To", category.units.map { "${it.symbol} (${it.name})" }, toIndex, Modifier.weight(1f), short = category.units.map { it.symbol }) { toIndex = it }
            }
            val shown = result?.let { UnitCatalog.show(it, gear.unitDecimals) }
            Text(
                if (shown == null) "Type a number" else "${UnitCatalog.show(parsed!!, gear.unitDecimals)} ${from.symbol} = $shown ${to.symbol}",
                style = MaterialTheme.typography.headlineSmall,
            )
            listOf(from, to).distinct().filter { it.note.isNotEmpty() }.forEach { Text("${it.symbol}: ${it.note}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                val starred = pairId in gear.unitFavorites
                PixelIconButton("star", if (starred) "Unstar this pair" else "Star this pair", { store.changeGear { g -> g.copy(unitFavorites = if (starred) g.unitFavorites - pairId else (g.unitFavorites + pairId).takeLast(20)) } }, if (starred) Pixel.Green else Pixel.InkSoft)
                PixelIconButton("copy", "Copy", { shown?.let { clipboard.setText(AnnotatedString("$it ${to.symbol}")); model.confirmFeel(Sfx.SELECT) } }, Pixel.InkSoft, enabled = shown != null)
            }
            FieldLabel("What to measure")
            PixelDropdown(UnitCatalog.categories, UnitCatalog.categories.firstOrNull { it.id == categoryId }, { it?.label ?: "" }, { c -> if (c != null) choose(c.id) }, Modifier.fillMaxWidth())
            if (category.note.isNotEmpty()) Text(category.note, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            PixelField(query, { query = it.take(30) }, Modifier.fillMaxWidth(), singleLine = true, label = "Search")
            if (query.isNotBlank()) {
                val hits = UnitCatalog.search(query)
                if (hits.isEmpty()) Text("Nothing by that name.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                hits.forEach { hit ->
                    PixelButton(if (hit.unit == null) "${hit.category.label} (kind)" else "${hit.unit.symbol}: ${hit.unit.name}, ${hit.category.label}", { choose(hit.category.id, hit.unit?.symbol) }, Modifier.fillMaxWidth(), Pixel.InkSoft)
                }
            }
            Accordion("Every unit") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    if (parsed == null) Text("Type a number", style = MaterialTheme.typography.bodyMedium)
                    else category.units.filter { it != from }.forEach { u ->
                        Text("${UnitCatalog.show(UnitCatalog.convert(parsed, from, u), gear.unitDecimals)} ${u.symbol}  (${u.name})", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Accordion("Decimals", summary = gear.unitDecimals.toString()) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    listOf(0, 2, 4, 6, 8).forEach { d -> PixelButton(d.toString(), { store.changeGear { it.copy(unitDecimals = d) } }, Modifier.weight(1f), if (gear.unitDecimals == d) Pixel.Tone else Pixel.InkSoft) }
                }
            }
            if (gear.unitFavorites.isNotEmpty()) {
                FieldLabel("Starred pairs")
                gear.unitFavorites.forEach { id ->
                    val cat = UnitCatalog.category(id.substringBefore(':'))
                    val (f, t) = id.substringAfter(':').split('>').let { it.getOrNull(0).orEmpty() to it.getOrNull(1).orEmpty() }
                    val fi = cat?.units?.indexOfFirst { it.symbol == f } ?: -1
                    val ti = cat?.units?.indexOfFirst { it.symbol == t } ?: -1
                    if (cat != null && fi >= 0 && ti >= 0) PixelButton("$f to $t (${cat.label})", { categoryId = cat.id; fromIndex = fi; toIndex = ti }, Modifier.fillMaxWidth(), Pixel.InkSoft)
                }
            }
        }
    }
}
