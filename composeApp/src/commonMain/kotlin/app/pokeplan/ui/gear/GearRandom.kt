package app.pokeplan.ui.gear

import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.Sizes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.pokeplan.app.GameStore
import app.pokeplan.app.GearData
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.gear.Randomizer
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.ToggleRow
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.screens.ChoiceChip
import app.pokeplan.app.gear.changeGear
import app.pokeplan.app.gear.setPickerOptions

@Composable
internal fun PickerTool(model: AppModel, onUse: () -> Unit) {
    var coin by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        ChoiceChip("Pick", !coin, { coin = false }, Modifier.weight(1f), key = Pixel.Tone)
        ChoiceChip("Coin and dice", coin, { coin = true }, Modifier.weight(1f), key = Pixel.Tone)
    }
    if (coin) CoinTool(model, onUse) else PickFromList(model, onUse)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PickFromList(model: AppModel, onUse: () -> Unit) {
    val store = model.store
    val gear = model.data.gear
    val options = model.data.pickerOptions
    var text by remember { mutableStateOf("") }
    var shown by remember { mutableStateOf<List<String>>(emptyList()) }
    var picking by remember { mutableStateOf(false) }
    var skipLast by remember { mutableStateOf(true) }
    var editing by remember { mutableStateOf<Int?>(null) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var editText by remember { mutableStateOf("") }
    var count by remember { mutableStateOf(1) }
    var clearPicks by remember { mutableStateOf(false) }
    val reduce = model.stillMotion()
    val scope = rememberCoroutineScope()
    fun moveWeights(old: String, new: String) = store.changeGear { g -> g.copy(pickerWeights = (g.pickerWeights - old).let { w -> g.pickerWeights[old]?.let { w + (new to it) } ?: w }) }

    fun pick() {
        if (options.size < 2 || picking) return
        picking = true
        val last = if (skipLast && count == 1) gear.pickerHistory.firstOrNull() ?: shown.singleOrNull() else null
        scope.launch {
            if (!reduce) repeat(8) { shown = listOf(options.random()); delay(70L + it * 18L) }
            val result = if (count == 1) listOfNotNull(Randomizer.pick(options, gear.pickerWeights, Random, avoid = last))
            else Randomizer.pickMany(options, gear.pickerWeights, count, Random)
            shown = result
            if (gear.pickerHistoryOn) store.changeGear { g -> g.copy(pickerHistory = (result + g.pickerHistory).take(GearData.MAX_HISTORY)) }
            picking = false
            onUse()
        }
    }

    ToolBody {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
                PixelField(text, { text = it.take(40) }, Modifier.weight(1f), singleLine = true, label = "Add something to pick from")
                PixelIconButton("plus", "Add", { store.setPickerOptions(options + text); text = "" }, Pixel.InkSoft, enabled = text.isNotBlank() && options.size < GameStore.MAX_PICKER_OPTIONS)
            }
            options.forEachIndexed { i, option ->
                if (editing == i) {
                    PixelField(editText, { editText = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true, label = "Change it")
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        PixelIconButton("check", "Save", {
                            val new = editText.trim()
                            if (new.isNotEmpty() && (new == option || new !in options)) { store.setPickerOptions(options.toMutableList().also { it[i] = new }); if (new != option) moveWeights(option, new) }
                            editing = null
                        }, Pixel.Tone)
                        PixelIconButton("close", "Cancel", { editing = null }, Pixel.InkSoft)
                    }
                } else {
                    val weight = Randomizer.weightOf(option, gear.pickerWeights)
                    Column(Modifier.fillMaxWidth().clickable { selected = if (selected == i) null else i }, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                        Text(option + if (weight > 1) "  (x$weight)" else "", Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyLarge)
                        if (selected == i) {
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                PixelIconButton("pencil", "Edit", { editing = i; editText = option }, Pixel.InkSoft)
                                PixelIconButton("arrow-up", "Up", { if (i > 0) { store.setPickerOptions(options.toMutableList().also { it.add(i - 1, it.removeAt(i)) }); selected = i - 1 } }, Pixel.InkSoft, enabled = i > 0)
                                PixelIconButton("arrow-down", "Down", { if (i < options.lastIndex) { store.setPickerOptions(options.toMutableList().also { it.add(i + 1, it.removeAt(i)) }); selected = i + 1 } }, Pixel.InkSoft, enabled = i < options.lastIndex)
                                PixelIconButton("minus", "Less likely", { store.changeGear { g -> g.copy(pickerWeights = g.pickerWeights + (option to (weight - 1).coerceAtLeast(1))) } }, Pixel.InkSoft, enabled = weight > 1)
                                PixelIconButton("plus", "More", { store.changeGear { g -> g.copy(pickerWeights = g.pickerWeights + (option to (weight + 1).coerceAtMost(Randomizer.MAX_WEIGHT))) } }, Pixel.InkSoft, enabled = weight < Randomizer.MAX_WEIGHT)
                                PixelIconButton("trash", "Remove", { store.changeGear { g -> g.copy(pickerWeights = g.pickerWeights - option) }; store.setPickerOptions(options - option); selected = null }, Pixel.InkSoft)
                            }
                        }
                    }
                }
            }
        }
    }
    ToolBody {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            FieldLabel("How many to pick")
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                (1..3).forEach { n -> PixelButton(n.toString(), { count = n }, Modifier.weight(1f), if (count == n) Pixel.Tone else Pixel.InkSoft, enabled = n <= options.size.coerceAtLeast(1)) }
            }
            val answer = if (shown.isEmpty()) "" else shown.joinToString("\n")
            if (answer.isNotEmpty()) Text(answer, Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite; contentDescription = "Picked: " + shown.joinToString(", ") }, style = MaterialTheme.typography.headlineSmall)
            PixelButton(if (picking) "Picking" else if (count == 1) "Pick one" else "Pick $count", { pick() }, Modifier.fillMaxWidth(), Pixel.Tone, enabled = options.size >= 2 && !picking, main = true)
            PixelButton("Shuffle the order", { store.setPickerOptions(Randomizer.shuffle(options, Random)) }, Modifier.fillMaxWidth(), Pixel.InkSoft, enabled = options.size >= 2)
            Accordion("Options") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    ToggleRow("Skip the last pick", skipLast, detail = if (count == 1) null else "Only when picking one") { skipLast = it }
                    ToggleRow("Keep the last picks", gear.pickerHistoryOn) { on -> if (!on && gear.pickerHistory.isNotEmpty()) clearPicks = true else store.changeGear { it.copy(pickerHistoryOn = on) } }
                }
            }
            if (clearPicks) Confirm("Stop keeping picks and forget them?", "Forget", "Keep them", { clearPicks = false; store.changeGear { it.copy(pickerHistoryOn = false, pickerHistory = emptyList()) } }, { clearPicks = false })
            if (gear.pickerHistoryOn && gear.pickerHistory.isNotEmpty()) Text("Lately: " + gear.pickerHistory.take(8).joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CoinTool(model: AppModel, onUse: () -> Unit) {
    val store = model.store
    val gear = model.data.gear
    val spin = remember { Animatable(0f) }
    var side by remember { mutableStateOf<String?>(null) }
    var flipping by remember { mutableStateOf(false) }
    var dice by remember { mutableStateOf("2d6") }
    var rolled by remember { mutableStateOf<String?>(null) }
    var count by remember { mutableStateOf(1) }
    var clearRolls by remember { mutableStateOf(false) }
    val historyOn = gear.diceHistoryOn
    val reduce = model.stillMotion()
    val scope = rememberCoroutineScope()
    fun roll(spec: String) {
        val r = Randomizer.roll(spec, Random)
        rolled = r?.text ?: "That is not a roll. Try 2d6, d20 or 3d8+2 (up to ${Randomizer.MAX_DICE} dice of 2 to ${Randomizer.MAX_SIDES} sides)." // copy-ok: result
        if (r != null && historyOn) store.changeGear { g -> g.copy(diceHistory = (listOf(r.text) + g.diceHistory).take(GearData.MAX_HISTORY)) }
        onUse()
    }
    ToolBody {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            Box(Modifier.height(120.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                ItemIcon("bottle-cap", Modifier.size(Sizes.SpriteL).graphicsLayer { rotationX = spin.value }, size = Sizes.SpriteL, description = "Coin")
            }
            side?.let { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.headlineSmall) }
            PixelButton(if (flipping) "Flipping" else "Toss the coin", {
                if (!flipping) scope.launch {
                    flipping = true
                    val heads = Random.nextBoolean()
                    if (!reduce) {
                        val to = (spin.value / 360f).toInt() * 360f + 1440f + if (heads) 0f else 180f
                        spin.animateTo(to, tween(900))
                    }
                    side = if (heads) "Heads" else "Tails"
                    flipping = false
                    onUse()
                }
            }, Modifier.fillMaxWidth(), Pixel.Tone, enabled = !flipping)
        }
    }
    ToolBody {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            FieldLabel("Dice")
            PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                listOf(4, 6, 8, 10, 12, 20, 100).forEach { sides -> PixelButton("d$sides", { roll("${if (count == 1) "" else count}d$sides") }, color = Pixel.InkSoft) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                listOf(1, 2, 3, 4).forEach { n -> PixelButton("x$n", { count = n }, Modifier.weight(1f), if (count == n) Pixel.Tone else Pixel.InkSoft) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
                PixelField(dice, { dice = it.take(14) }, Modifier.weight(1f), singleLine = true, label = "Your own (2d6+3)")
                PixelButton("Roll", { roll(dice) }, Modifier.weight(0.5f), Pixel.Tone)
            }
            rolled?.let { Text(it, Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleMedium) }
            PixelButton(if (historyOn) "Keeping the last rolls" else "Not keeping the last rolls", { if (historyOn && gear.diceHistory.isNotEmpty()) clearRolls = true else store.changeGear { it.copy(diceHistoryOn = !it.diceHistoryOn) } }, Modifier.fillMaxWidth(), if (historyOn) Pixel.Green else Pixel.InkSoft)
            if (clearRolls) Confirm("Stop keeping rolls and forget them?", "Forget", "Keep them", { clearRolls = false; store.changeGear { it.copy(diceHistoryOn = false, diceHistory = emptyList()) } }, { clearRolls = false })
            if (historyOn) gear.diceHistory.take(8).forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
        }
    }
}
