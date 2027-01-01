package app.pokeplan.ui.base

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.pokeplan.base.BaseData
import app.pokeplan.base.BaseRules
import app.pokeplan.base.CookingPersonalRules
import app.pokeplan.base.CookingTypes
import app.pokeplan.base.MeatState
import app.pokeplan.base.PersonalComponent
import app.pokeplan.base.PersonalFramework
import app.pokeplan.base.PersonalSlot
import app.pokeplan.base.RecipeRules
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Report
import app.pokeplan.ui.screens.ChoiceChip
import app.pokeplan.ui.theme.DigitsField
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.FormHeadline
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing

private fun knownTypes(data: BaseData): List<String> =
    (CookingTypes.FIXED + data.cookingComponents.map { it.type }.filter { it.isNotBlank() }).distinct()

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(options: List<String>, chosen: (String) -> Boolean, onClick: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        options.forEach { ChoiceChip(it, chosen(it), { onClick(it) }, key = accent) }
    }
}

@Composable
private fun Label(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)

@Composable
internal fun PersonalComponentForm(model: AppModel, start: PersonalComponent?, onSaved: (String) -> Unit, onCancel: () -> Unit) {
    val data = model.baseData
    var name by remember(start?.id) { mutableStateOf(start?.name.orEmpty()) }
    var summary by remember(start?.id) { mutableStateOf(start?.summary.orEmpty()) }
    var type by remember(start?.id) { mutableStateOf(start?.type.orEmpty()) }
    var newType by remember(start?.id) { mutableStateOf<String?>(null) }
    var servings by remember(start?.id) { mutableStateOf(start?.servings?.toString().orEmpty()) }
    var ingredients by remember(start?.id) { mutableStateOf(start?.ingredients.orEmpty().joinToString("\n")) }
    var batch by remember(start?.id) { mutableStateOf(start?.batch) }
    var steps by remember(start?.id) { mutableStateOf(start?.steps.orEmpty().joinToString("\n")) }
    var meat by remember(start?.id) { mutableStateOf(start?.meat ?: MeatState.COOKED) }
    var message by remember { mutableStateOf<String?>(null) }
    val chosenType = newType ?: type
    val lines = CookingPersonalRules.ingredientLines(ingredients)
    val fixed = batch ?: if (chosenType == "Sauce") lines else emptyList()
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        FormHeadline(if (start == null) "New part" else "Edit part")
        FormGroup {
            PixelField(name, { name = it.take(RecipeRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Name", singleLine = true)
            Label("Type")
            Chips(knownTypes(data), { newType == null && it == type }) { type = it; newType = null }
            if (newType == null) PixelButton("New type", { newType = "" }, color = Pixel.InkSoft, compact = true)
            else PixelField(newType.orEmpty(), { newType = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "New type", singleLine = true)
            DigitsField(servings, { servings = it }, 3, Modifier.fillMaxWidth(), label = "Written for how many servings")
        }
        FormGroup {
            PixelField(ingredients, { ingredients = it }, Modifier.fillMaxWidth(), label = "Ingredients, one per line", minLines = 3, long = true)
            if (lines.isNotEmpty()) {
                Label("Stays one batch when servings change")
                Chips(lines.distinct(), { it in fixed }) { batch = if (it in fixed) fixed - it else fixed + it }
            }
        }
        FormGroup {
            PixelField(steps, { steps = it }, Modifier.fillMaxWidth(), label = "Steps, if the framework step is not enough", minLines = 3, long = true)
            PixelField(summary, { summary = it.take(BaseRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Summary, optional", minLines = 2, long = true)
        }
        FormGroup(title = "Ready to eat?") {
            Chips(MeatState.entries.map { it.label }, { it == meat.label }) { picked -> meat = MeatState.entries.first { it.label == picked } }
            if (meat != MeatState.COOKED) Label("Needs cooking. The app adds a check to every recipe that uses it.")
        }
        message?.let { Report(model, it, NoticeTone.WARNING) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Cancel", onCancel, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Save part", {
                val draft = (start ?: PersonalComponent("", "")).copy(
                    name = name, summary = summary, type = chosenType, servings = servings.toIntOrNull(),
                    ingredients = lines, batch = batch?.filter { it in lines }, steps = CookingPersonalRules.stepLines(steps), meat = meat,
                )
                val out = if (start == null) model.base.addCookingComponent(draft) else model.base.updateCookingComponent(draft)
                val saved = out.record
                if (saved == null) message = model.warned(out.refused ?: "Could not save. Try again.") else { model.saved(); onSaved(saved.id) }
            }, Modifier.weight(1f), accent, enabled = name.isNotBlank() && chosenType.isNotBlank(), compact = true, main = true)
        }
    }
}

@Composable
internal fun FrameworkForm(model: AppModel, start: PersonalFramework?, onSaved: (String) -> Unit, onCancel: () -> Unit, onDelete: () -> Unit) {
    val data = model.baseData
    var name by remember(start?.id) { mutableStateOf(start?.name.orEmpty()) }
    var slots by remember(start?.id) { mutableStateOf(start?.slots.orEmpty()) }
    var checkBefore by remember(start?.id) { mutableStateOf(start?.checkBeforeSlotId.orEmpty()) }
    var finalSteps by remember(start?.id) { mutableStateOf(start?.finalSteps.orEmpty().joinToString("\n")) }
    var open by remember(start?.id) { mutableStateOf<String?>(null) }
    var next by remember(start?.id) { mutableStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    fun change(index: Int, value: PersonalSlot) { slots = slots.toMutableList().also { it[index] = value } }
    fun move(index: Int, to: Int) { slots = slots.toMutableList().also { it.add(to, it.removeAt(index)) } }
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Back", onCancel, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            if (start != null) PixelButton("Delete", onDelete, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
        FormHeadline(if (start == null) "New framework" else "Edit framework")
        FormGroup { PixelField(name, { name = it.take(RecipeRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Name", singleLine = true) }
        FormGroup(title = "Slots, in cooking order") {
            slots.forEachIndexed { index, slot ->
                androidx.compose.runtime.key(slot.id) {
                    val detail = listOf(if (slot.required) "Required" else "Optional", if (slot.multiple) "pick many" else "pick one").joinToString(", ")
                    FormDisclosure("${index + 1}. ${slot.name.ifBlank { "New slot" }}", open == slot.id, { open = if (open == slot.id) null else slot.id }, detail = detail) {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            PixelField(slot.name, { change(index, slot.copy(name = it.take(RecipeRules.NAME_MAX))) }, Modifier.fillMaxWidth(), label = "Slot name", singleLine = true)
                            Label("Takes parts of type")
                            Chips(knownTypes(data), { it in slot.types }) { change(index, slot.copy(types = if (it in slot.types) slot.types - it else slot.types + it)) }
                            Label("How many")
                            Chips(listOf("Pick one", "Pick many"), { (it == "Pick many") == slot.multiple }) { change(index, slot.copy(multiple = it == "Pick many")) }
                            Label("Needed?")
                            Chips(listOf("Required", "Optional"), { (it == "Required") == slot.required }) { change(index, slot.copy(required = it == "Required")) }
                            PixelField(slot.step, { change(index, slot.copy(step = it.take(RecipeRules.STEP_MAX))) }, Modifier.fillMaxWidth(), label = "Step, used when the part has none", minLines = 2, long = true)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                PixelButton("Move up", { move(index, index - 1) }, Modifier.weight(1f), Pixel.InkSoft, enabled = index > 0, compact = true)
                                PixelButton("Move down", { move(index, index + 1) }, Modifier.weight(1f), Pixel.InkSoft, enabled = index < slots.lastIndex, compact = true)
                            }
                            PixelButton("Remove slot", { slots = slots - slot; if (checkBefore == slot.id) checkBefore = "" }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                        }
                    }
                }
            }
            PixelButton("Add slot", {
                val id = "new:${next++}"
                slots = slots + PersonalSlot(id, "")
                open = id
            }, Modifier.fillMaxWidth(), Pixel.InkSoft, enabled = slots.size < CookingPersonalRules.SLOTS_MAX, compact = true)
        }
        FormGroup(title = "Check raw meat is cooked before") {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                slots.forEach { s -> ChoiceChip(s.name.ifBlank { "New slot" }, checkBefore == s.id, { checkBefore = s.id }, key = accent) }
                ChoiceChip("Final step", checkBefore.isEmpty(), { checkBefore = "" }, key = accent)
            }
        }
        FormGroup { PixelField(finalSteps, { finalSteps = it }, Modifier.fillMaxWidth(), label = "Final steps, one per line", minLines = 2, long = true) }
        message?.let { Report(model, it, NoticeTone.WARNING) }
        PixelButton("Save framework", {
            val draft = (start ?: PersonalFramework("", "")).copy(
                name = name, slots = slots, checkBeforeSlotId = checkBefore, finalSteps = CookingPersonalRules.stepLines(finalSteps),
            )
            val out = model.base.saveCookingFramework(draft)
            val saved = out.record
            if (saved == null) message = model.warned(out.refused ?: "Could not save. Try again.") else { model.saved(); onSaved(saved.id) }
        }, Modifier.fillMaxWidth(), accent, enabled = name.isNotBlank() && slots.isNotEmpty(), main = true)
    }
}
