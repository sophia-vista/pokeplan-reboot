package app.pokeplan.ui.gear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import kotlin.math.roundToLong
import kotlinx.datetime.LocalDate
import app.pokeplan.app.ExactInput
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.gear.Everyday
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.label

internal const val NOT_A_NUMBER = "Enter a number, like 12.5."

internal enum class Sum(val label: String) { TIP("Tip and split"), PERCENT("Percent"), SALE("Sale and tax"), LOAN("Loan"), SAVINGS("Savings"), TRIP("Trip cost"), DATES("Dates") }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EverydayTool(model: AppModel, onUse: () -> Unit, start: Sum = Sum.TIP, typed: List<String> = emptyList()) {
    var sum by remember { mutableStateOf(start) }
    val inputs = remember(sum) { mutableStateOf(List(4) { i -> typed.getOrNull(i).orEmpty().takeIf { sum == start }.orEmpty() }) }
    var values by inputs
    fun num(i: Int): Double? = values[i].trim().replace(',', '.').toDoubleOrNull()
    fun bad(i: Int): Boolean = values[i].isNotBlank() && num(i) == null
    @Composable
    fun field(i: Int, label: String, hint: String? = null) {
        PixelField(values[i], { v -> values = values.toMutableList().also { it[i] = v.take(14) } }, Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), label = label, placeholder = hint, error = if (bad(i)) NOT_A_NUMBER else null)
    }
    ToolBody {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelDropdown(Sum.entries, sum, { it?.label ?: "" }, { s -> if (s != null) sum = s }, Modifier.fillMaxWidth())
            val answer: List<String>? = if (sum != Sum.DATES && values.indices.any(::bad)) null else when (sum) {
                Sum.DATES -> dateSum(model.store.today, values) { i, v -> values = values.toMutableList().also { it[i] = v } }
                Sum.TIP -> {
                    field(0, "Bill"); field(1, "Tip percent", "15"); field(2, "People", "1")
                    val people = num(2)?.toInt() ?: 1
                    num(0)?.let { b -> Everyday.tipSplit(b, num(1) ?: 15.0, people)?.let { listOf("Tip ${Everyday.money(it.tip)}", "Total ${Everyday.money(it.total)}", "Each pays ${Everyday.money(it.each)}") } }
                }
                Sum.PERCENT -> {
                    field(0, "Number A"); field(1, "Number B")
                    val a = num(0); val b = num(1)
                    if (a == null || b == null) null else listOfNotNull(
                        Everyday.percentOf(a, b)?.let { "${trim(a)}% of ${trim(b)} is ${trim(it)}" },
                        Everyday.whatPercent(a, b)?.let { "${trim(a)} is ${trim(it)}% of ${trim(b)}" },
                        Everyday.percentChange(a, b)?.let { "From ${trim(a)} to ${trim(b)} is a change of ${trim(it)}%" }, // copy-ok: result
                    )
                }
                Sum.SALE -> {
                    field(0, "Price"); field(1, "Percent off"); field(2, "Tax percent", "0")
                    num(0)?.let { p -> Everyday.sale(p, num(1) ?: 0.0, num(2) ?: 0.0)?.let { listOf("You save ${Everyday.money(it.saved)}", "After the discount ${Everyday.money(it.afterDiscount)}", "Tax ${Everyday.money(it.tax)}", "Total ${Everyday.money(it.total)}") } }
                }
                Sum.LOAN -> {
                    field(0, "Amount borrowed"); field(1, "Yearly interest percent"); field(2, "Years")
                    val p = num(0); val i = num(1); val y = num(2)
                    if (p == null || i == null || y == null) null else Everyday.loan(p, i, y)?.let { listOf("Each month ${Everyday.money(it.monthly)}", "Paid in all ${Everyday.money(it.totalPaid)}", "Of which interest ${Everyday.money(it.interest)}") }
                }
                Sum.SAVINGS -> {
                    field(0, "Start with"); field(1, "Yearly interest percent"); field(2, "Years"); field(3, "Add each month", "0")
                    val s = num(0); val i = num(1); val y = num(2)
                    if (s == null || i == null || y == null) null else Everyday.savings(s, i, y, 12, num(3) ?: 0.0)?.let { listOf("After ${trim(y)} years ${Everyday.money(it)}") }
                }
                Sum.TRIP -> {
                    field(0, "Distance"); field(1, "Distance per litre or gallon"); field(2, "Price of one litre or gallon")
                    val d = num(0); val e = num(1); val p = num(2)
                    if (d == null || e == null || p == null) null else Everyday.tripCost(d, e, p)?.let { listOf("The trip costs ${Everyday.money(it)}") }
                }
            }
            if (!answer.isNullOrEmpty()) Spacer(Modifier.height(Spacing.M))
            answer?.forEach { Text(it, style = MaterialTheme.typography.titleSmall) }
        }
    }
}

@Composable
private fun dateSum(today: LocalDate, values: List<String>, set: (Int, String) -> Unit): List<String>? {
    val typed = values[0].trim()
    val date = ExactInput.parseDate(typed, today, AppFormats.monthFirst)
    val shift = values[1].trim()
    val days = shift.toIntOrNull()
    val then = if (date == null || days == null) null else Everyday.daysLater(date, days)
    val typing = KeyboardOptions(keyboardType = KeyboardType.Ascii)
    PixelField(
        values[0], { set(0, it.take(24)) }, Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = typing, label = "A date", placeholder = AppFormats.dateTyped(today),
        error = if (typed.isNotEmpty() && date == null) "Enter a date, like ${AppFormats.dateTyped(today)}." else null,
    )
    PixelField(
        values[1], { set(1, it.take(6)) }, Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = typing, label = "Add days, or take them away", placeholder = "30 or -30",
        error = if (shift.isNotEmpty() && (days == null || date != null && then == null)) "Enter whole days, like 30 or -30." else null,
    )
    if (date == null) return null
    return Everyday.dateFacts(today, date) + listOfNotNull(then?.let { "${Everyday.laterWords(days ?: 0)}: ${AppFormats.weekdayShort(it)} ${AppFormats.dayMonthYear(it)}" }) // copy-ok: result
}

private fun trim(x: Double): String {
    val c = (x * 100).roundToLong() / 100.0
    return if (c == c.toLong().toDouble()) c.toLong().toString() else c.toString()
}
