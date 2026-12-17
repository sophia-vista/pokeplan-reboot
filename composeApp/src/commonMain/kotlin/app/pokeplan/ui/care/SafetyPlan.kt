package app.pokeplan.ui.care

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import app.pokeplan.care.SafetyContact
import app.pokeplan.care.SafetyPlan
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.screens.FormLabel
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox

/** The one fixed line: the app writes no other content and builds in no helpline number, which would go stale and differ by country. */
private const val EMERGENCY_LINE = "If you might act on thoughts of harming yourself, call your local emergency number now."

/**
 * "My safety plan" (CARE.md 3.2A): the player's own written plan, reached only from Calm. It is never opened or suggested because of a mood,
 * an urge or a diary value, never on Home, never searched or counted, and it pays nothing.
 */
@Composable
internal fun SafetyPlanView(model: AppModel, onBack: () -> Unit) {
    val care = model.care
    val saved = model.careData.safetyPlan
    var editing by remember { mutableStateOf(saved == null) }
    var asking by remember { mutableStateOf(false) }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("My safety plan")
            Text(EMERGENCY_LINE, style = MaterialTheme.typography.bodyLarge)
            if (editing) SafetyPlanForm(saved ?: SafetyPlan(), canCancel = saved != null, onCancel = { editing = false }) { plan ->
                care.saveSafetyPlan(plan)
                editing = false
                if (plan.cleaned().isEmpty) onBack()
            }
            else if (saved != null) SafetyPlanRead(model, saved)
            if (!editing && saved != null) {
                if (asking) Confirm("Erase your safety plan from this phone?", "Erase", onConfirm = {
                    val before = model.careData
                    care.eraseSafetyPlan()
                    model.offerUndo("Safety plan erased") { care.restore(before) }
                    asking = false; onBack()
                }, onKeep = { asking = false })
                else Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelButton("Edit", { editing = true }, Modifier.weight(1f), ModuleAccent.CARE.accent, compact = true)
                    PixelButton("Erase", { asking = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                }
            }
            if (saved == null && editing) Text("Write it on a calm day, so it is ready on a hard one. It stays on this phone, behind your Care lock.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
}

@Composable
private fun SafetyPlanRead(model: AppModel, plan: SafetyPlan) {
    val contact = model.phone?.takeIf { it.canContact }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        @Composable
        fun section(title: String, text: String) { if (text.isNotBlank()) { SectionLabel(title); Text(text, style = MaterialTheme.typography.bodyLarge) } }
        @Composable
        fun people(title: String, list: List<SafetyContact>) {
            if (list.isEmpty()) return
            SectionLabel(title)
            list.forEach { c ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Column(Modifier.weight(1f)) {
                        if (c.name.isNotBlank()) Text(c.name, style = MaterialTheme.typography.bodyLarge)
                        if (c.phone.isNotBlank()) Text(c.phone, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    }
                    if (c.phone.isNotBlank() && contact != null) PixelButton("Call", { contact.call(c.phone) }, color = ModuleAccent.CARE.accent, compact = true)
                }
            }
        }
        section("Warning signs", plan.warningSigns)
        section("Things I can do on my own", plan.onMyOwn)
        section("People and places that take my mind off things", plan.distractions)
        people("People I can ask for help", plan.peopleToAsk)
        people("Professionals or services", plan.professionals)
        section("Making my surroundings safer", plan.saferSurroundings)
        section("My reasons to keep going", plan.reasons)
    }
}

@Composable
private fun SafetyPlanForm(start: SafetyPlan, canCancel: Boolean, onCancel: () -> Unit, onSave: (SafetyPlan) -> Unit) {
    var warning by remember { mutableStateOf(start.warningSigns) }
    var alone by remember { mutableStateOf(start.onMyOwn) }
    var distract by remember { mutableStateOf(start.distractions) }
    var safer by remember { mutableStateOf(start.saferSurroundings) }
    var reasons by remember { mutableStateOf(start.reasons) }
    val people = remember { mutableStateListOf<SafetyContact>().also { it.addAll(start.peopleToAsk.ifEmpty { listOf(SafetyContact()) }) } }
    val pros = remember { mutableStateListOf<SafetyContact>().also { it.addAll(start.professionals.ifEmpty { listOf(SafetyContact()) }) } }
    val keys = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
    @Composable
    fun text(label: String, value: String, set: (String) -> Unit) =
        PixelField(value, { set(it.take(SafetyPlan.TEXT_MAX)) }, Modifier.fillMaxWidth(), label = label, minLines = 2, keyboardOptions = keys)
    @Composable
    fun contacts(title: String, list: MutableList<SafetyContact>) {
        FormLabel(title)
        list.forEachIndexed { i, c ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelField(c.name, { list[i] = c.copy(name = it.take(SafetyPlan.NAME_MAX)) }, Modifier.weight(1f), singleLine = true, label = "Name", keyboardOptions = keys)
                PixelField(c.phone, { list[i] = c.copy(phone = it.take(SafetyPlan.PHONE_MAX)) }, Modifier.weight(1f), singleLine = true, label = "Number", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
            }
        }
        if (list.size < SafetyPlan.CONTACTS_MAX) PixelButton("Add another", { list.add(SafetyContact()) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
    FormStack {
        text("Warning signs: what tells me a hard time is coming", warning) { warning = it }
        text("Things I can do on my own", alone) { alone = it }
        text("People and places that take my mind off things", distract) { distract = it }
        contacts("People I can ask for help", people)
        contacts("Professionals or services", pros)
        text("Making my surroundings safer", safer) { safer = it }
        text("My reasons to keep going", reasons) { reasons = it }
        FormSave("Save", { onSave(SafetyPlan(warning, alone, distract, people.toList(), pros.toList(), safer, reasons)) }, ModuleAccent.CARE.accent)
        if (canCancel) PixelButton("Cancel", onCancel, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}
