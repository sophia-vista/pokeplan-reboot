package app.pokeplan.ui.gear

import app.pokeplan.ui.Sfx
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.screens.UpTo
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import app.pokeplan.app.GearData
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.gear.CalcEngine
import app.pokeplan.ui.gear.CalcResult
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.label
import app.pokeplan.app.gear.changeGear

@Composable
internal fun CalculatorTool(model: AppModel, onUse: () -> Unit, history: Boolean, helper: @Composable () -> Unit, closeHistory: () -> Unit) {
    val store = model.store
    val gear = model.data.gear
    var expr by rememberSaveable { mutableStateOf("") }
    var answered by rememberSaveable { mutableStateOf(false) }
    var showError by rememberSaveable { mutableStateOf(false) }
    var more by rememberSaveable { mutableStateOf(false) }
    var sum by rememberSaveable { mutableStateOf("") }
    var lastAnswer by rememberSaveable { mutableStateOf<String?>(null) }
    val clipboard = LocalClipboardManager.current
    val live = if (expr.isBlank()) null else CalcEngine.evaluate(expr, gear.calcDegrees)
    val liveValue = (live as? CalcResult.Value)

    fun edit(text: String) { expr = text.take(200); answered = false; showError = false }
    fun key(token: String, startsNew: Boolean = false) {
        expr = (if (answered && startsNew) "" else expr) + token
        answered = false; showError = false; onUse()
    }
    fun equals() {
        if (expr.isBlank()) return
        when (val r = CalcEngine.evaluate(expr, gear.calcDegrees)) {
            is CalcResult.Value -> {
                if (gear.calcHistoryOn) store.changeGear { g -> g.copy(calcHistory = (listOf("$expr = ${r.text}") + g.calcHistory).take(GearData.MAX_HISTORY)) }
                sum = expr; expr = r.text; lastAnswer = r.text; answered = true; showError = false
            }
            is CalcResult.Error -> showError = true
        }
        onUse()
    }

    if (history) {
        UpTo(closeHistory)
        ToolBody {
            PixelButton(if (gear.calcHistoryOn) "History on" else "History off", { store.changeGear { it.copy(calcHistoryOn = !it.calcHistoryOn) } }, Modifier.fillMaxWidth(), if (gear.calcHistoryOn) Pixel.Green else Pixel.InkSoft)
            if (gear.calcHistoryOn && gear.calcHistory.isNotEmpty()) {
                gear.calcHistory.take(8).forEach { line ->
                    PixelButton(line, { edit(line.substringBefore(" = ")); closeHistory() }, Modifier.fillMaxWidth(), Pixel.InkSoft)
                }
                PixelButton("Clear the history", { store.changeGear { it.copy(calcHistory = emptyList()) } }, Modifier.fillMaxWidth(), Pixel.InkSoft)
            }
        }
        return
    }

    ToolBody {
        val error = (live as? CalcResult.Error)?.takeIf { showError }
        helper()
        if (answered) Text(sum, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleMedium, color = Pixel.InkSoft, textAlign = TextAlign.End)
        else BasicTextField(
            expr, { edit(it) }, Modifier.fillMaxWidth(), singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(color = Pixel.InkSoft, textAlign = TextAlign.End),
            cursorBrush = SolidColor(Pixel.Ink), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
        )
        Text(
            error?.message ?: when { answered -> expr; liveValue != null -> liveValue.text; expr.isBlank() -> "0"; else -> "" },
            Modifier.fillMaxWidth(), style = if (error != null) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineLarge,
            color = if (error != null) Pixel.Red else Pixel.Ink, textAlign = TextAlign.End, maxLines = 2,
        )
        @Composable fun keys(vararg labels: Pair<String, () -> Unit>) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            labels.forEach { (label, action) -> PixelButton(label, action, Modifier.weight(1f).heightIn(min = CALC_KEY), if (label == "=") Pixel.Tone else Pixel.InkSoft, main = label == "=") }
        }
        keys("C" to { expr = ""; answered = false; showError = false }, "( )" to { key(CalcEngine.bracket(expr), true) }, "%" to { key("%") }, "÷" to { key("÷") })
        keys("7" to { key("7", true) }, "8" to { key("8", true) }, "9" to { key("9", true) }, "×" to { key("×") })
        keys("4" to { key("4", true) }, "5" to { key("5", true) }, "6" to { key("6", true) }, "−" to { key("−") })
        keys("1" to { key("1", true) }, "2" to { key("2", true) }, "3" to { key("3", true) }, "+" to { key("+") })
        keys("0" to { key("0", true) }, "." to { key(".", true) }, "Del" to { edit(expr.dropLast(1)); onUse() }, "=" to { equals() })
        PixelButton(if (more) "Fewer functions" else "More functions", { more = !more }, Modifier.fillMaxWidth(), Pixel.InkSoft)
        if (more) {
            keys("(" to { key("(", true) }, ")" to { key(")") }, "^" to { key("^") }, "Ans" to { lastAnswer?.let { key(it, true) } })
            keys("sin" to { key("sin(", true) }, "cos" to { key("cos(", true) }, "tan" to { key("tan(", true) }, if (gear.calcDegrees) "Deg" to { store.changeGear { it.copy(calcDegrees = false) } } else "Rad" to { store.changeGear { it.copy(calcDegrees = true) } })
            keys("asin" to { key("asin(", true) }, "acos" to { key("acos(", true) }, "atan" to { key("atan(", true) }, "!" to { key("!") })
            keys("ln" to { key("ln(", true) }, "log" to { key("log(", true) }, "sqrt" to { key("sqrt(", true) }, "π" to { key("π", true) })
            keys("M+" to { liveValue?.let { v -> store.changeGear { it.copy(calcMemory = it.calcMemory + v.value) } } }, "M−" to { liveValue?.let { v -> store.changeGear { it.copy(calcMemory = it.calcMemory - v.value) } } }, "MR" to { key(CalcEngine.format(gear.calcMemory), true) }, "MC" to { store.changeGear { it.copy(calcMemory = 0.0) } })
            Text("Angles in ${if (gear.calcDegrees) "degrees" else "radians"}. Memory: ${CalcEngine.format(gear.calcMemory)}.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            PixelButton("Copy", { clipboard.setText(AnnotatedString(liveValue?.text ?: expr)); model.confirmFeel(Sfx.SELECT) }, Modifier.fillMaxWidth(), Pixel.InkSoft, enabled = expr.isNotBlank())
        }
    }
}

private val CALC_KEY = 56.dp
