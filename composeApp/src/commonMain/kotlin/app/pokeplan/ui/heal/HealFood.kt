package app.pokeplan.ui.heal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.pokeplan.heal.BarcodeRules
import app.pokeplan.heal.Food
import app.pokeplan.heal.FoodPortion
import app.pokeplan.heal.FoodRules
import app.pokeplan.heal.FoodTableCsv
import app.pokeplan.heal.FoodTableRead
import app.pokeplan.heal.InsightView
import app.pokeplan.heal.MealEntry
import app.pokeplan.heal.MealSlot
import app.pokeplan.heal.Nutrient
import app.pokeplan.heal.Nutrients
import app.pokeplan.plan.toLocalDateTime
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.DecimalField
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.ToggleRow
import kotlin.math.roundToInt
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

internal sealed interface FoodScreen {
    data object Day : FoodScreen
    data object Add : FoodScreen
    data class Portion(val foodId: String) : FoodScreen
    data class Entry(val id: String) : FoodScreen
    data class Edit(val food: Food?) : FoodScreen
    data class NameMeal(val slot: MealSlot) : FoodScreen
    data class Lookup(val barcode: String) : FoodScreen
}

internal fun figure(value: Double): String {
    val tenths = (value * 10).roundToInt()
    return if (tenths % 10 == 0) (tenths / 10).toString() else "${tenths / 10}.${tenths % 10}"
}

private fun amount(n: Nutrient, value: Double?): String = value?.let { "${figure(it)} ${n.unit}" } ?: "unknown"

private fun number(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()

private fun entryText(e: MealEntry): String {
    val serving = when {
        e.serving.isBlank() -> if (e.portions == 1.0) "" else "${figure(e.portions)} servings"
        e.portions == 1.0 -> e.serving
        else -> "${figure(e.portions)} x ${e.serving}"
    }
    return listOf(e.name, serving).filter { it.isNotBlank() }.joinToString(", ")
}

@Composable
internal fun FoodView(model: AppModel, start: FoodScreen = FoodScreen.Day, lookup: FoodLookupClient = remember { FoodLookupClient() }) {
    val today = model.store.today
    var screen by remember { mutableStateOf(start) }
    var day by remember { mutableStateOf(today) }
    var slot by remember { mutableStateOf(FoodRules.slotAt(model.store.nowMillis.toLocalDateTime(TimeZone.currentSystemDefault()).hour)) }
    UpTo { if (screen != FoodScreen.Day) screen = FoodScreen.Day else model.healWellnessTab = 0 }
    val back = { screen = FoodScreen.Day }
    when (val s = screen) {
        FoodScreen.Day -> FoodDay(model, day, { day = it }) { next, meal -> meal?.let { slot = it }; screen = next }
        FoodScreen.Add -> AddFoodPage(model, day, slot, { slot = it }, { screen = it }, back)
        is FoodScreen.Portion -> PortionPage(model, s.foodId, day, slot, { screen = it }, back)
        is FoodScreen.Entry -> EntryPage(model, s.id, back)
        is FoodScreen.Edit -> FoodForm(model, s.food) { screen = FoodScreen.Add }
        is FoodScreen.NameMeal -> NameMealPage(model, day, s.slot, back)
        is FoodScreen.Lookup -> LookupPage(model, lookup, s.barcode, day, slot, { screen = it }) { screen = FoodScreen.Add }
    }
}

private fun momentOn(model: AppModel, day: LocalDate): Long =
    if (day == model.store.today) model.store.nowMillis
    else kotlinx.datetime.LocalDateTime(day, kotlinx.datetime.LocalTime(12, 0)).let { with(TimeZone.currentSystemDefault()) { it.toInstant().toEpochMilliseconds() } }

@Composable
private fun FoodDay(model: AppModel, day: LocalDate, onDay: (LocalDate) -> Unit, open: (FoodScreen, MealSlot?) -> Unit) {
    val data = model.healData
    val today = model.store.today
    val entries = FoodRules.onDay(data, day)
    val yesterday = LocalDate.fromEpochDays(day.toEpochDays() - 1)
    FootedPage(
        foot = {
            PixelButton("Repeat yesterday", {
                val before = model.healData
                val out = model.heal.repeatDay(yesterday, day)
                if (out.record == null) model.say(out.refused ?: "Nothing to repeat.") else model.offerUndo("Added yesterday's food") { model.heal.restore(before) }
            }, Modifier.weight(1f), Pixel.InkSoft, enabled = FoodRules.onDay(data, yesterday).isNotEmpty(), compact = true)
            PixelButton("Add food", { open(FoodScreen.Add, null) }, Modifier.weight(1f), Pixel.Tone, compact = true, main = true)
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Before", { onDay(yesterday) }, color = Pixel.InkSoft, compact = true)
            Text(
                when (day) { today -> "Today"; LocalDate.fromEpochDays(today.toEpochDays() - 1) -> "Yesterday"; else -> day.short() },
                Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            PixelButton("After", { onDay(LocalDate.fromEpochDays(day.toEpochDays() + 1)) }, color = Pixel.InkSoft, enabled = day < today, compact = true)
        }
        if (entries.isEmpty()) Text("Nothing logged", style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft) else Totals(model, entries)
        if (day == today) InsightLine(model, InsightView.FOOD)
        MealSlot.entries.forEach { slot ->
            val rows = entries.filter { it.slot == slot }
            if (rows.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                SectionLabel(FoodRules.slotLabel(data.settings, slot))
                Column {
                    rows.forEach { e ->
                        HistoryRow(onClick = { open(FoodScreen.Entry(e.id), e.slot) }, onClickLabel = "Change") {
                            Text(entryText(e), style = MaterialTheme.typography.bodyLarge)
                            Text(e.total[Nutrient.KCAL]?.let { amount(Nutrient.KCAL, it) } ?: "Energy unknown", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        }
                        HorizontalDivider(color = Pixel.Border)
                    }
                }
                if (rows.size > 1) PixelButton("Save as a meal", { open(FoodScreen.NameMeal(slot), slot) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            }
        }
    }
}

@Composable
private fun Totals(model: AppModel, entries: List<MealEntry>) {
    val total = FoodRules.total(entries.map { it.total })
    val targets = model.healData.settings.foodTargets
    val shown = listOf(Nutrient.KCAL, Nutrient.PROTEIN, Nutrient.CARBS, Nutrient.FAT) +
        listOf(Nutrient.FIBRE, Nutrient.SUGAR, Nutrient.SODIUM).filter { it in targets }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        shown.forEach { n ->
            val known = total.known[n]
            val value = known?.let { figure(it) + (targets[n]?.let { t -> " of ${figure(t)}" }.orEmpty()) + " ${n.unit}" } ?: "unknown"
            Row(Modifier.fillMaxWidth()) {
                Text(n.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Text(value + if (known != null && n in total.incomplete) ", incomplete" else "", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun SlotChoice(model: AppModel, slot: MealSlot, onSlot: (MealSlot) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        MealSlot.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                pair.forEach { m ->
                    PixelButton(FoodRules.slotLabel(model.healData.settings, m), { onSlot(m) }, Modifier.weight(1f), if (m == slot) Pixel.Tone else Pixel.InkSoft, compact = true, main = m == slot)
                }
            }
        }
    }
}

@Composable
private fun AddFoodPage(model: AppModel, day: LocalDate, slot: MealSlot, onSlot: (MealSlot) -> Unit, open: (FoodScreen) -> Unit, onDone: () -> Unit) {
    val data = model.healData
    var tab by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    fun added(name: String, before: app.pokeplan.heal.HealData, ok: Boolean, refused: String?) {
        if (!ok) model.say(refused ?: "Not saved.") else { model.haptic(); model.offerUndo("Added: $name") { model.heal.restore(before) } }
    }
    FootedPage(
        foot = {
            PixelButton("Done", onDone, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("New food", { open(FoodScreen.Edit(null)) }, Modifier.weight(1f), Pixel.Tone, compact = true, main = true)
        },
    ) {
        SlotChoice(model, slot, onSlot)
        PixelField(query, { query = it }, Modifier.fillMaxWidth(), label = "Search your foods", singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            listOf("Recent", "Meals", "Foods").forEachIndexed { i, label ->
                PixelButton(label, { tab = i }, Modifier.weight(1f), if (tab == i) Pixel.Tone else Pixel.InkSoft, compact = true, main = tab == i)
            }
            model.services.scanner?.let { scanner ->
                PixelButton("Scan", {
                    scanner.scan { raw ->
                        val code = raw?.let { BarcodeRules.clean(it) }
                        val known = model.healData.foods.firstOrNull { code != null && it.barcode == code }
                        when {
                            raw == null -> Unit
                            code == null -> model.say("That is not a product barcode.")
                            known != null -> open(FoodScreen.Portion(known.id))
                            else -> open(FoodScreen.Lookup(code))
                        }
                    }
                }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            }
        }
        Column {
            var rows = 0
            when (tab) {
                0 -> FoodRules.recent(data).filter { it.name.contains(query.trim(), ignoreCase = true) }.forEach { e ->
                    rows++
                    FoodRow(entryText(e), e.total[Nutrient.KCAL], { open(FoodScreen.Portion(e.foodId)) }.takeIf { data.foods.any { it.id == e.foodId } }) {
                        val before = model.healData
                        val out = model.heal.logAgain(e, slot, momentOn(model, day))
                        added(e.name, before, out.record != null, out.refused)
                    }
                }
                1 -> data.savedMeals.filter { it.name.contains(query.trim(), ignoreCase = true) }.forEach { m ->
                    rows++
                    val kcal = FoodRules.total(m.parts.map { p -> data.foods.firstOrNull { it.id == p.foodId }?.nutrients?.times(p.portions) ?: Nutrients() })
                    HistoryRow(trail = {
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            PixelButton("Remove", {
                                val before = model.healData
                                model.heal.deleteSavedMeal(m.id)
                                model.offerUndo("Removed: ${m.name}") { model.heal.restore(before) }
                            }, color = Pixel.InkSoft, compact = true)
                            PixelButton("Add", {
                                val before = model.healData
                                val out = model.heal.logSavedMeal(m.id, slot, momentOn(model, day))
                                added(m.name, before, !out.record.isNullOrEmpty(), out.refused)
                            }, color = Pixel.Tone, compact = true)
                        }
                    }) {
                        Text(m.name, style = MaterialTheme.typography.bodyLarge)
                        val energy = kcal.known[Nutrient.KCAL]?.let { amount(Nutrient.KCAL, it) + if (Nutrient.KCAL in kcal.incomplete) ", incomplete" else "" }
                        Text("${m.parts.size} ${if (m.parts.size == 1) "food" else "foods"}${energy?.let { ", $it" }.orEmpty()}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    }
                    HorizontalDivider(color = Pixel.Border)
                }
                else -> data.foods.filter { it.name.contains(query.trim(), ignoreCase = true) }.sortedBy { it.name.lowercase() }.forEach { f ->
                    rows++
                    FoodRow(listOf(f.name, f.serving).filter { it.isNotBlank() }.joinToString(", "), f.nutrients[Nutrient.KCAL], { open(FoodScreen.Portion(f.id)) }) {
                        val before = model.healData
                        val out = model.heal.logFood(f.id, 1.0, slot, momentOn(model, day))
                        added(f.name, before, out.record != null, out.refused)
                    }
                }
            }
            if (tab == 2 && query.isNotBlank()) data.foodTable.asSequence()
                .filter { it.name.contains(query.trim(), ignoreCase = true) }
                .filter { t -> data.foods.none { it.name.equals(t.name, ignoreCase = true) && it.serving.equals(t.serving, ignoreCase = true) } }
                .take(TABLE_ROWS).forEach { t ->
                    rows++
                    FoodRow(listOf(t.name, t.serving).filter { it.isNotBlank() }.joinToString(", "), t.nutrients[Nutrient.KCAL], {
                        model.heal.keepTableFood(t.id)?.let { open(FoodScreen.Portion(it.id)) }
                    }) {
                        val before = model.healData
                        val food = model.heal.keepTableFood(t.id)
                        val out = food?.let { model.heal.logFood(it.id, 1.0, slot, momentOn(model, day)) }
                        added(t.name, before, out?.record != null, out?.refused)
                    }
                }
            if (rows == 0) Text(if (query.isBlank()) "Nothing here yet" else "No match", style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
        }
        if (tab == 2) FoodTableImport(model)
    }
}

private const val TABLE_ROWS = 30

@Composable
private fun FoodTableImport(model: AppModel) {
    val chooser = model.textFiles ?: return
    var found by remember { mutableStateOf<FoodTableRead.Read?>(null) }
    val read = found
    if (read == null) {
        if (model.healData.foodTable.isNotEmpty()) Text("Search to find the ${model.healData.foodTable.size} foods in your table.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        PixelButton("Import a food table", {
            chooser.choose { _, text, problem ->
                if (text == null) problem?.let { model.say(it) } else when (val out = FoodTableCsv.read(text)) {
                    is FoodTableRead.Refused -> model.say(out.why)
                    is FoodTableRead.Read -> found = out
                }
            }
        }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    } else {
        Text(
            "${read.foods.size} foods found." + (if (read.skipped > 0) " ${read.skipped} rows skipped." else "") + " Foods already in your table are kept as they are.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Cancel", { found = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Import", {
                val added = model.heal.importFoodTable(read.foods)
                found = null
                model.say("Added $added foods.")
            }, Modifier.weight(1f), Pixel.Tone, compact = true, main = true)
        }
    }
}

@Composable
private fun LookupPage(model: AppModel, client: FoodLookupClient, barcode: String, day: LocalDate, slot: MealSlot, open: (FoodScreen) -> Unit, onDone: () -> Unit) {
    var asked by remember(barcode) { mutableStateOf(false) }
    var result by remember(barcode) { mutableStateOf<FoodLookup?>(null) }
    var typed by remember(barcode) { mutableStateOf("1") }
    val portions = number(typed)?.takeIf { it in FoodRules.PORTIONS }
    LaunchedEffect(barcode, asked) { if (asked && result == null) result = client.find(barcode) }
    val found = (result as? FoodLookup.Found)?.food
    FootedPage(
        foot = {
            PixelButton("Cancel", onDone, Modifier.weight(1f), Pixel.InkSoft)
            when {
                !asked -> PixelButton("Look it up", { asked = true }, Modifier.weight(1f), Pixel.Tone, main = true)
                found != null -> PixelButton("Add", {
                    val before = model.healData
                    val food = model.heal.saveFood(found).record
                    val out = food?.let { model.heal.logFood(it.id, portions ?: 0.0, slot, momentOn(model, day)) }
                    if (out?.record == null) model.say(out?.refused ?: "Not saved.") else { model.offerUndo("Added: ${found.name}") { model.heal.restore(before) }; onDone() }
                }, Modifier.weight(1f), ModuleAccent.HEAL.accent, enabled = portions != null, main = true)
                result != null -> PixelButton("New food", { open(FoodScreen.Edit(Food("", "", barcode = barcode))) }, Modifier.weight(1f), Pixel.Tone, main = true)
            }
        },
    ) {
        when {
            !asked -> {
                Headline("Look up this barcode?", "Only the number $barcode is sent to Open Food Facts.")
            }
            found != null -> {
                Headline(found.name, found.serving)
                PortionChoice(portions, typed, { typed = it }) { typed = figure(it) }
                Figures(found.nutrients.times(portions ?: 1.0))
                Text("From Open Food Facts (openfoodfacts.org), licence ODbL. Change any figure after adding.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            result == FoodLookup.NotFound -> Text("Open Food Facts does not have this product. You can type it in.", style = MaterialTheme.typography.bodyLarge)
            result == FoodLookup.Failed -> Text("Could not reach Open Food Facts. Check the connection, or type the food in.", style = MaterialTheme.typography.bodyLarge)
            else -> Text("Looking it up", style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
        }
    }
}

@Composable
private fun FoodRow(title: String, kcal: Double?, onOpen: (() -> Unit)?, onAdd: () -> Unit) {
    HistoryRow(onClick = onOpen, onClickLabel = "Choose a portion", trail = { PixelButton("Add", onAdd, color = Pixel.Tone, compact = true) }) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(kcal?.let { amount(Nutrient.KCAL, it) } ?: "Energy unknown", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
    HorizontalDivider(color = Pixel.Border)
}

@Composable
private fun PortionChoice(portions: Double?, typed: String, onTyped: (String) -> Unit, onPick: (Double) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            listOf(0.5 to "Half", 1.0 to "1", 2.0 to "2").forEach { (v, label) ->
                val on = portions == v
                PixelButton(label, { onPick(v) }, Modifier.weight(1f), if (on) Pixel.Tone else Pixel.InkSoft, compact = true, main = on)
            }
        }
        DecimalField(typed, onTyped, 6, Modifier.fillMaxWidth(), label = "Servings")
    }
}

@Composable
private fun Figures(nutrients: Nutrients) {
    Column {
        Nutrient.entries.forEach { n ->
            Row(Modifier.fillMaxWidth()) {
                Text(n.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Text(amount(n, nutrients[n]), style = MaterialTheme.typography.bodyLarge, color = if (nutrients[n] == null) Pixel.InkSoft else Pixel.Ink)
            }
            HorizontalDivider(color = Pixel.Border)
        }
    }
}

@Composable
private fun PortionPage(model: AppModel, foodId: String, day: LocalDate, slot: MealSlot, open: (FoodScreen) -> Unit, onDone: () -> Unit) {
    val data = model.healData
    val food = data.foods.firstOrNull { it.id == foodId } ?: run { onDone(); return }
    var typed by remember { mutableStateOf(figure(FoodRules.recent(data).firstOrNull { it.foodId == foodId }?.portions ?: 1.0)) }
    val portions = number(typed)?.takeIf { it in FoodRules.PORTIONS }
    FootedPage(
        foot = {
            PixelButton("Cancel", onDone, Modifier.weight(1f), Pixel.InkSoft)
            PixelButton("Add", {
                val before = model.healData
                val out = model.heal.logFood(foodId, portions ?: 0.0, slot, momentOn(model, day))
                if (out.record == null) model.say(out.refused ?: "Not saved.") else { model.offerUndo("Added: ${food.name}") { model.heal.restore(before) }; onDone() }
            }, Modifier.weight(1f), ModuleAccent.HEAL.accent, enabled = portions != null, main = true)
        },
    ) {
        Headline(food.name, food.serving.ifBlank { "One serving" })
        PortionChoice(portions, typed, { typed = it }) { typed = figure(it) }
        Figures(food.nutrients.times(portions ?: 1.0))
        Text(
            if (food.parts.isEmpty()) "Source: ${food.source.label}." else "Source: your recipe.",
            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
        )
        PixelButton("Change this food", { open(FoodScreen.Edit(food)) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        PixelButton("Delete this food", {
            val before = model.healData
            model.heal.deleteFood(food.id)
            model.offerUndo("Deleted: ${food.name}") { model.heal.restore(before) }
            onDone()
        }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

@Composable
private fun EntryPage(model: AppModel, id: String, onDone: () -> Unit) {
    val entry = model.healData.meals.firstOrNull { it.id == id } ?: run { onDone(); return }
    var typed by remember { mutableStateOf(figure(entry.portions)) }
    var slot by remember { mutableStateOf(entry.slot) }
    val portions = number(typed)?.takeIf { it in FoodRules.PORTIONS }
    FootedPage(
        foot = {
            PixelButton("Cancel", onDone, Modifier.weight(1f), Pixel.InkSoft)
            PixelButton("Save", { model.heal.updateMeal(id, portions ?: 0.0, slot); onDone() }, Modifier.weight(1f), ModuleAccent.HEAL.accent, enabled = portions != null, main = true)
        },
    ) {
        Headline(entry.name, entry.serving.ifBlank { "One serving" })
        SlotChoice(model, slot) { slot = it }
        PortionChoice(portions, typed, { typed = it }) { typed = figure(it) }
        Figures(entry.perPortion.times(portions ?: 1.0))
        PixelButton("Delete", {
            val before = model.healData
            model.heal.deleteMeal(id)
            model.offerUndo("Deleted: ${entry.name}") { model.heal.restore(before) }
            onDone()
        }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

@Composable
private fun FoodForm(model: AppModel, food: Food?, onDone: () -> Unit) {
    var name by remember { mutableStateOf(food?.name.orEmpty()) }
    var serving by remember { mutableStateOf(food?.serving.orEmpty()) }
    var typed by remember { mutableStateOf(Nutrient.entries.associateWith { n -> food?.nutrients?.get(n)?.toString()?.removeSuffix(".0").orEmpty() }) }
    var recipe by remember { mutableStateOf(!food?.parts.isNullOrEmpty()) }
    var parts by remember { mutableStateOf(food?.parts.orEmpty()) }
    var makes by remember { mutableStateOf(figure(food?.makes ?: 1.0)) }
    var refused by remember { mutableStateOf<String?>(null) }
    val others = model.healData.foods.filter { it.id != food?.id }.sortedBy { it.name.lowercase() }
    FootedPage(
        foot = {
            PixelButton("Cancel", onDone, Modifier.weight(1f), Pixel.InkSoft)
            PixelButton("Save", {
                val figures = typed.filterValues { it.isNotBlank() }.mapValues { number(it.value) }
                if (figures.values.any { it == null }) refused = "A figure is not a number."
                else if (recipe && parts.isEmpty()) refused = "Add at least one food to the recipe."
                else {
                    val out = model.heal.saveFood(
                        Food(
                            food?.id.orEmpty(), name, serving,
                            Nutrients(figures.mapValues { it.value!! }), if (recipe) parts else emptyList(), if (recipe) number(makes) ?: 0.0 else 1.0,
                            barcode = food?.barcode,
                        ),
                    )
                    if (out.record == null) refused = out.refused else { model.say("Saved."); onDone() }
                }
            }, Modifier.weight(1f), ModuleAccent.HEAL.accent, enabled = name.isNotBlank(), main = true)
        },
    ) {
        refused?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) }
        PixelField(name, { name = it.take(FoodRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Name", singleLine = true)
        PixelField(serving, { serving = it.take(FoodRules.SERVING_MAX) }, Modifier.fillMaxWidth(), label = "One serving is", placeholder = "1 cup", singleLine = true)
        if (others.isNotEmpty()) ToggleRow("Make it from saved foods", recipe) { recipe = it }
        if (recipe) {
            parts.forEach { p ->
                val part = others.firstOrNull { it.id == p.foodId } ?: return@forEach
                HistoryRow(trail = {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        PixelButton("Less", { parts = if (p.portions <= 0.5) parts - p else parts.map { if (it === p) p.copy(portions = p.portions - 0.5) else it } }, color = Pixel.InkSoft, compact = true)
                        PixelButton("More", { parts = parts.map { if (it === p) p.copy(portions = p.portions + 0.5) else it } }, color = Pixel.Tone, compact = true)
                    }
                }) { Text("${figure(p.portions)} x ${part.name}", style = MaterialTheme.typography.bodyLarge) }
            }
            val left = others.filter { o -> parts.none { it.foodId == o.id } }
            if (left.isNotEmpty()) app.pokeplan.ui.theme.Accordion("Add an ingredient") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    left.forEach { o -> PixelButton(o.name, { parts = parts + FoodPortion(o.id, 1.0) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true) }
                }
            }
            DecimalField(makes, { makes = it }, 6, Modifier.fillMaxWidth(), label = "Servings it makes")
            if (parts.isNotEmpty()) Figures(FoodRules.recipeNutrients(model.healData.foods, parts, number(makes)?.takeIf { it > 0 } ?: 1.0))
        } else {
            Text("In one serving. Leave a figure empty if you do not know it.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Nutrient.entries.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    pair.forEach { n -> DecimalField(typed.getValue(n), { v -> typed = typed + (n to v) }, 8, Modifier.weight(1f), label = "${n.label} (${n.unit})") }
                    if (pair.size == 1) Column(Modifier.weight(1f)) {}
                }
            }
        }
    }
}

@Composable
private fun NameMealPage(model: AppModel, day: LocalDate, slot: MealSlot, onDone: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var refused by remember { mutableStateOf<String?>(null) }
    val entries = FoodRules.onDay(model.healData, day).filter { it.slot == slot }
    FootedPage(
        foot = {
            PixelButton("Cancel", onDone, Modifier.weight(1f), Pixel.InkSoft)
            PixelButton("Save", {
                val out = model.heal.saveMealOf(name, entries)
                if (out.record == null) refused = out.refused else { model.say("Saved."); onDone() }
            }, Modifier.weight(1f), ModuleAccent.HEAL.accent, enabled = name.isNotBlank(), main = true)
        },
    ) {
        refused?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) }
        PixelField(name, { name = it.take(FoodRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Name of the meal", singleLine = true)
        Column { entries.forEach { Text(entryText(it), style = MaterialTheme.typography.bodyLarge) } }
    }
}
