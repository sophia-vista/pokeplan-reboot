package app.pokeplan.ui.heal

import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.screens.kept
import app.pokeplan.ui.screens.formDraft
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.screens.MenuEntry
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.ModuleLeadStage
import app.pokeplan.ui.screens.ModuleMenuKey
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.DecimalField
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelTitle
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
internal fun FoodView(
    model: AppModel,
    start: FoodScreen = FoodScreen.Day,
    lookup: FoodLookupClient = remember { FoodLookupClient() },
    openPokemon: (String) -> Unit = {},
) {
    val today = model.store.today
    var screen by remember { mutableStateOf(start) }
    var day by remember { mutableStateOf(today) }
    var slot by remember { mutableStateOf(FoodRules.slotAt(model.store.nowMillis.toLocalDateTime(TimeZone.currentSystemDefault()).hour)) }
    val toDay = { screen = FoodScreen.Day }
    val toAdd = { screen = FoodScreen.Add }
    when (val s = screen) {
        FoodScreen.Day -> FoodDay(model, day, { day = it }, openPokemon) { next, meal -> meal?.let { slot = it }; screen = next }
        FoodScreen.Add -> AddFoodPage(model, day, slot, { slot = it }, { screen = it }, toDay)
        is FoodScreen.Portion -> PortionPage(model, s.foodId, day, slot, { screen = it }, toAdd)
        is FoodScreen.Entry -> EntryPage(model, s.id, toDay)
        is FoodScreen.Edit -> FoodForm(model, s.food, toAdd)
        is FoodScreen.NameMeal -> NameMealPage(model, day, s.slot, toDay)
        is FoodScreen.Lookup -> LookupPage(model, lookup, s.barcode, day, slot, { screen = it }, toAdd)
    }
}

private fun momentOn(model: AppModel, day: LocalDate): Long =
    if (day == model.store.today) model.store.nowMillis
    else kotlinx.datetime.LocalDateTime(day, kotlinx.datetime.LocalTime(12, 0)).let { with(TimeZone.currentSystemDefault()) { it.toInstant().toEpochMilliseconds() } }

private val FOOD_ICONS = listOf(
    "rice" to "rice", "egg" to "boiled-egg", "bread" to "bread", "pandesal" to "bread", "toast" to "bread", "milk" to "moomoo-milk",
    "apple" to "apple", "banana" to "fancy-apple", "fruit" to "apple", "mango" to "fancy-apple", "pasta" to "pasta", "pancit" to "pasta",
    "noodle" to "pasta", "adobo" to "fried-food", "chicken" to "fried-food", "pork" to "sausages", "beef" to "sausages", "fish" to "fried-food",
    "tofu" to "tofu", "salad" to "salad-mix", "vegetable" to "salad-mix", "curry" to "packaged-curry", "soup" to "packaged-curry",
    "juice" to "berry-juice", "soda" to "soda-pop", "water" to "fresh-water", "crack" to "baguette",
)

internal fun foodIcon(name: String): String = name.lowercase().let { n -> FOOD_ICONS.firstOrNull { it.first in n }?.second ?: "baguette" }

@Composable
private fun FoodPage(
    model: AppModel,
    title: String,
    onBack: () -> Unit,
    trailing: @Composable () -> Unit,
    foot: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    SectionScaffold(title, null, onBack = onBack, color = Module.HEAL.look.header, trailing = trailing, foot = foot) { content() }
}

@Composable
private fun HeaderKey(text: String, enabled: Boolean = true, onClick: () -> Unit) =
    PixelIconButton(if (text == "Add") "plus" else "check", text, onClick, enabled = enabled)

@Composable
private fun Line(
    title: String,
    detail: String? = null,
    icon: String? = null,
    onClick: (() -> Unit)? = null,
    trail: @Composable () -> Unit = { if (onClick != null) app.pokeplan.ui.Glyph("chevron-right", Pixel.InkSoft, size = Spacing.L) },
) {
    Column {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target)
                .let { if (onClick != null) it.rowTap(null, onClick = onClick) else it }
                .padding(vertical = Spacing.S),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            if (icon != null) ItemIcon(icon, size = 40.dp, description = null)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            trail()
        }
        Rule()
    }
}

@Composable
private fun Value(label: String, value: String) = Line(label, trail = { Text(value, style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft) })

private fun kcalText(value: Double?): String = value?.let { amount(Nutrient.KCAL, it) } ?: "Energy unknown"

private fun listed(names: List<String>): String {
    val words = names.mapIndexed { i, n -> if (i == 0) n else n.lowercase() }
    return if (words.size == 1) words[0] else "${words.dropLast(1).joinToString(", ")} and ${words.last()}"
}

@Composable
private fun FoodDay(model: AppModel, day: LocalDate, onDay: (LocalDate) -> Unit, openPokemon: (String) -> Unit, open: (FoodScreen, MealSlot?) -> Unit) {
    val data = model.healData
    val today = model.store.today
    val entries = FoodRules.onDay(data, day)
    val yesterday = LocalDate.fromEpochDays(day.toEpochDays() - 1)
    val sections = HealSection.menu.map { MenuEntry(it.name, it.icon, it.label, tint = if (it == HealSection.SETTINGS) Pixel.InkSoft else ModuleAccent.HEAL.accent) }
    FoodPage(
        model, "Food",
        onBack = { model.healWellnessTab = 0 },
        trailing = {
            ModuleMenuKey(model, Module.HEAL, sections, model.healSection?.name) { key -> model.healWellnessTab = 0; model.healAdd = false; model.healSection = key?.let(HealSection::valueOf) }
        },
        foot = {
            PixelButton("Repeat yesterday", {
                val before = model.healData
                val out = model.heal.repeatDay(yesterday, day)
                if (out.record == null) model.refused(out.refused ?: "Nothing to repeat.") else model.offerUndo("Added yesterday's food", model.heal.undoTo(before))
            }, Modifier.weight(1f), Pixel.InkSoft, enabled = FoodRules.onDay(data, yesterday).isNotEmpty())
            PixelButton("Add food", { open(FoodScreen.Add, null) }, Modifier.weight(1f), ModuleAccent.HEAL.accent, main = true)
        },
    ) {
        ModuleLeadStage(model, Module.HEAL, model.data.player.healLead, null, openPokemon = openPokemon)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelIconButton("chevron-left", "Previous day", { onDay(yesterday) })
            Text(
                when (day) { today -> "Today"; LocalDate.fromEpochDays(today.toEpochDays() - 1) -> "Yesterday"; else -> day.short() },
                Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
            )
            PixelIconButton("chevron-right", "Next day", { onDay(LocalDate.fromEpochDays(day.toEpochDays() + 1)) }, enabled = day < today)
        }
        if (entries.isNotEmpty()) Totals(entries)
        MealSlot.entries.forEach { slot ->
            val rows = entries.filter { it.slot == slot }
            if (rows.isNotEmpty()) GroupBox(FoodRules.slotLabel(data.settings, slot)) {
                rows.forEach { e ->
                    androidx.compose.runtime.key(e.id) {
                        app.pokeplan.ui.screens.SwipeRow({ deleteEntry(model, e) }, "Delete entry", model.stillMotion()) {
                            Line(entryText(e), kcalText(e.total[Nutrient.KCAL]), foodIcon(e.name), { open(FoodScreen.Entry(e.id), e.slot) })
                        }
                    }
                }
                if (rows.size > 1) Line("Save as a meal", onClick = { open(FoodScreen.NameMeal(slot), slot) })
            }
        }
        val missing = MealSlot.entries.filter { slot -> entries.none { it.slot == slot } }.map { FoodRules.slotLabel(data.settings, it) }
        Text(
            when {
                entries.isEmpty() -> "Nothing logged"
                missing.isEmpty() -> "Every meal is logged"
                else -> "${listed(missing)}: not logged"
            },
            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
        )
        if (day == today) FoodWeek(model)
        FoodTableImport(model)
    }
}

@Composable
private fun Totals(entries: List<MealEntry>) {
    val total = FoodRules.total(entries.map { it.total })
    val shown = listOf(Nutrient.KCAL to "kcal", Nutrient.PROTEIN to "Protein", Nutrient.CARBS to "Carbs", Nutrient.FAT to "Fat")
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            shown.forEach { (n, label) ->
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    val known = total.known[n]
                    Text(
                        known?.let { figure(it) + if (n == Nutrient.KCAL) "" else " g" } ?: "unknown",
                        style = MaterialTheme.typography.titleMedium, color = if (known == null) Pixel.InkSoft else Pixel.Ink,
                    )
                }
            }
        }
        if (shown.any { it.first in total.incomplete }) Text("Some figures are unknown, so those totals are incomplete.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        Rule()
    }
}

@Composable
private fun FoodWeek(model: AppModel) {
    val said = app.pokeplan.heal.HealInsights.forView(InsightView.FOOD, model.healData, model.store.today, model.data.settings.weekStart) ?: return
    val today = model.store.today
    val days = (6 downTo 0).map { LocalDate.fromEpochDays(today.toEpochDays() - it) }
    val values = days.map { d -> FoodRules.total(FoodRules.onDay(model.healData, d).map { it.total }).let { t -> t.known[Nutrient.KCAL]?.takeIf { Nutrient.KCAL !in t.incomplete }?.roundToInt() } }
    app.pokeplan.ui.theme.LeadBox {
        PixelTitle("Food this week")
        Text(said, style = MaterialTheme.typography.bodyLarge)
        WeekBars(days, values, today, "kcal")
    }
}

@Composable
private fun FoodTableImport(model: AppModel) {
    val chooser = model.textFiles ?: return
    var found by remember { mutableStateOf<FoodTableRead.Read?>(null) }
    Column {
        app.pokeplan.ui.theme.SectionLabel("Food tables")
        val size = model.healData.foodTable.size
        Line("Import a food table", if (size == 0) "A CSV file on this phone" else "$size foods, found by search", onClick = {
            chooser.choose { _, text, problem ->
                if (text == null) problem?.let { model.refused(it) } else when (val out = FoodTableCsv.read(text)) {
                    is FoodTableRead.Refused -> model.refused(out.why)
                    is FoodTableRead.Read -> found = out
                }
            }
        })
    }
    found?.let { read ->
        NavSheet("${read.foods.size} foods found", { found = null }) {
            Text(
                (if (read.skipped > 0) "${read.skipped} rows skipped. " else "") + "Foods already in your table are kept as they are.",
                style = MaterialTheme.typography.bodyLarge,
            )
            PixelButton("Import", {
                val added = model.heal.importFoodTable(read.foods)
                found = null
                model.saved("Added $added foods.")
            }, Modifier.fillMaxWidth(), ModuleAccent.HEAL.accent, main = true)
        }
    }
}

private const val TABLE_ROWS = 30

@Composable
private fun AddFoodPage(model: AppModel, day: LocalDate, slot: MealSlot, onSlot: (MealSlot) -> Unit, open: (FoodScreen) -> Unit, onDone: () -> Unit) {
    val data = model.healData
    var tab by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var asking by remember { mutableStateOf<String?>(null) }
    var choosing by remember { mutableStateOf(false) }
    fun added(name: String, before: app.pokeplan.heal.HealData, ok: Boolean, refused: String?) {
        if (!ok) model.refused(refused ?: "Not saved.") else { model.confirmFeel(Sfx.LOGGED); model.offerUndo("Added: $name", model.heal.undoTo(before)) }
    }
    fun matches(name: String) = name.contains(query.trim(), ignoreCase = true)

    @Composable
    fun row(name: String, detail: String, onOpen: (() -> Unit)?, onAdd: () -> Unit) =
        Line(name, detail, foodIcon(name), onOpen) { PixelButton("+", onAdd, color = Pixel.InkSoft, compact = true) }

    @Composable
    fun ownFood(f: Food) = row(f.name, listOf(f.serving, kcalText(f.nutrients[Nutrient.KCAL])).filter { it.isNotBlank() }.joinToString(", "), { open(FoodScreen.Portion(f.id)) }) {
        val before = model.healData
        val out = model.heal.logFood(f.id, 1.0, slot, momentOn(model, day))
        added(f.name, before, out.record != null, out.refused)
    }

    FoodPage(model, FoodRules.slotLabel(data.settings, slot), onBack = onDone, trailing = { HeaderKey("Done", onClick = onDone) }) {
        PixelField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = "Search your foods", singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            listOf("Recent", "Meals").forEachIndexed { i, label ->
                PixelButton(label, { tab = i }, Modifier.weight(1f), if (tab == i) ModuleAccent.HEAL.accent else Pixel.InkSoft, main = tab == i)
            }
            model.services.scanner?.let { scanner ->
                PixelButton("Scan", {
                    scanner.scan { raw ->
                        val code = raw?.let { BarcodeRules.clean(it) }
                        val known = model.healData.foods.firstOrNull { code != null && it.barcode == code }
                        when {
                            raw == null -> Unit
                            code == null -> model.refused("That is not a product barcode.")
                            known != null -> open(FoodScreen.Portion(known.id))
                            else -> asking = code
                        }
                    }
                }, Modifier.weight(1f), Pixel.InkSoft)
            }
        }
        Column {
            var rows = 0
            if (tab == 0) {
                val recent = FoodRules.recent(data).filter { matches(it.name) }
                recent.forEach { e ->
                    rows++
                    row(e.name, listOf(entryText(e).removePrefix("${e.name}, ").takeIf { it != e.name }.orEmpty(), kcalText(e.total[Nutrient.KCAL])).filter { it.isNotBlank() }.joinToString(", "), { open(FoodScreen.Portion(e.foodId)) }.takeIf { data.foods.any { it.id == e.foodId } }) {
                        val before = model.healData
                        val out = model.heal.logAgain(e, slot, momentOn(model, day))
                        added(e.name, before, out.record != null, out.refused)
                    }
                }
                data.foods.filter { f -> matches(f.name) && recent.none { it.foodId == f.id } }.sortedBy { it.name.lowercase() }.forEach { f ->
                    rows++
                    androidx.compose.runtime.key(f.id) {
                        app.pokeplan.ui.screens.SwipeRow({ deleteOwnFood(model, f) }, "Delete food", model.stillMotion()) { ownFood(f) }
                    }
                }
                if (query.isNotBlank()) data.foodTable.asSequence()
                    .filter { matches(it.name) }
                    .filter { t -> data.foods.none { it.name.equals(t.name, ignoreCase = true) && it.serving.equals(t.serving, ignoreCase = true) } }
                    .take(TABLE_ROWS).forEach { t ->
                        rows++
                        row(t.name, listOf(t.serving, kcalText(t.nutrients[Nutrient.KCAL])).filter { it.isNotBlank() }.joinToString(", "), {
                            model.heal.keepTableFood(t.id)?.let { open(FoodScreen.Portion(it.id)) }
                        }) {
                            val before = model.healData
                            val food = model.heal.keepTableFood(t.id)
                            val out = food?.let { model.heal.logFood(it.id, 1.0, slot, momentOn(model, day)) }
                            added(t.name, before, out?.record != null, out?.refused)
                        }
                    }
            } else data.savedMeals.filter { matches(it.name) }.forEach { m ->
                rows++
                fun delete() {
                    val before = model.healData
                    model.heal.deleteSavedMeal(m.id)
                    model.offerUndo("Removed: ${m.name}", model.heal.undoTo(before))
                }
                val kcal = FoodRules.total(m.parts.map { p -> data.foods.firstOrNull { it.id == p.foodId }?.nutrients?.times(p.portions) ?: Nutrients() })
                val energy = kcal.known[Nutrient.KCAL]?.let { amount(Nutrient.KCAL, it) + if (Nutrient.KCAL in kcal.incomplete) ", incomplete" else "" }
                androidx.compose.runtime.key(m.id) {
                    app.pokeplan.ui.screens.SwipeRow(::delete, "Remove meal", model.stillMotion()) {
                        Line(m.name, "${m.parts.size} ${if (m.parts.size == 1) "food" else "foods"}${energy?.let { ", $it" }.orEmpty()}", foodIcon(m.name)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                PixelButton("Remove", ::delete, color = Pixel.InkSoft, compact = true)
                                PixelButton("+", {
                                    val before = model.healData
                                    val out = model.heal.logSavedMeal(m.id, slot, momentOn(model, day))
                                    added(m.name, before, !out.record.isNullOrEmpty(), out.refused)
                                }, color = Pixel.InkSoft, compact = true)
                            }
                        }
                    }
                }
            }
            if (rows == 0) Text(if (query.isBlank()) "Nothing here yet" else "No match", style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
            Line("Add your own food", onClick = { open(FoodScreen.Edit(query.trim().takeIf { it.isNotEmpty() }?.let { Food("", it, "") })) })
            Line("Meal: ${FoodRules.slotLabel(data.settings, slot)}", onClick = { choosing = true })
        }
    }
    asking?.let { code ->
        NavSheet("Look up this barcode?", { asking = null }) {
            Text("Only the number $code is sent to Open Food Facts.", style = MaterialTheme.typography.bodyLarge)
            PixelButton("Look it up", { asking = null; open(FoodScreen.Lookup(code)) }, Modifier.fillMaxWidth(), ModuleAccent.HEAL.accent, main = true)
        }
    }
    if (choosing) NavSheet("Which meal?", { choosing = false }) {
        MealSlot.entries.forEach { s ->
            PixelButton(FoodRules.slotLabel(data.settings, s), { onSlot(s); choosing = false }, Modifier.fillMaxWidth(), if (s == slot) ModuleAccent.HEAL.accent else Pixel.InkSoft, main = s == slot)
        }
    }
}

private fun portionLabel(serving: String, count: Int): String {
    val unit = serving.removePrefix("1 ").takeIf { serving.startsWith("1 ") && it.all { c -> c.isLetter() } } ?: return "$count"
    return if (count == 1) "1 $unit" else "$count ${unit}s"
}

@Composable
private fun PortionChoice(serving: String, typed: String, onTyped: (String) -> Unit) {
    var other by remember { mutableStateOf(number(typed) !in listOf(0.5, 1.0, 2.0)) }
    val picked = number(typed).takeIf { !other }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        app.pokeplan.ui.theme.SectionLabel("Portion")
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            listOf(Triple(0.5, "Half", 1f), Triple(1.0, portionLabel(serving, 1), 1f), Triple(2.0, portionLabel(serving, 2), 1.25f)).forEach { (v, label, wide) ->
                val on = picked == v
                PixelButton(label, { other = false; onTyped(figure(v)) }, Modifier.weight(wide), if (on) ModuleAccent.HEAL.accent else Pixel.InkSoft, main = on)
            }
            PixelButton("Other", { other = true }, Modifier.weight(1f), if (other) ModuleAccent.HEAL.accent else Pixel.InkSoft, main = other)
        }
        if (other) DecimalField(typed, onTyped, 6, Modifier.fillMaxWidth(), label = "Servings")
    }
}

@Composable
private fun Figures(nutrients: Nutrients) {
    GroupBox("In this portion") {
        Nutrient.entries.forEach { n -> Value(n.label, amount(n, nutrients[n])) }
    }
}

private fun unknownNote(nutrients: Nutrients): String = when (val count = Nutrient.entries.count { nutrients[it] == null }) {
    0 -> ""
    1 -> " One figure is unknown, so today's total for it is incomplete."
    else -> " $count figures are unknown, so today's totals for them are incomplete."
}

@Composable
private fun PortionPage(model: AppModel, foodId: String, day: LocalDate, slot: MealSlot, open: (FoodScreen) -> Unit, onDone: () -> Unit) {
    val data = model.healData
    val food = data.foods.firstOrNull { it.id == foodId } ?: run { onDone(); return }
    var typed by remember { mutableStateOf(figure(FoodRules.recent(data).firstOrNull { it.foodId == foodId }?.portions ?: 1.0)) }
    val portions = number(typed)?.takeIf { it in FoodRules.PORTIONS }
    FoodPage(model, food.name, onBack = onDone, trailing = {
        HeaderKey("Add", enabled = portions != null) {
            val before = model.healData
            val out = model.heal.logFood(foodId, portions ?: 0.0, slot, momentOn(model, day))
            if (out.record == null) model.refused(out.refused ?: "Not saved.") else { model.confirmFeel(Sfx.LOGGED); model.offerUndo("Added: ${food.name}", model.heal.undoTo(before)); onDone() }
        }
    }) {
        PortionChoice(food.serving, typed) { typed = it }
        Figures(food.nutrients.times(portions ?: 1.0))
        Text(
            (if (food.parts.isEmpty()) "Source: ${food.source.label}." else "Source: your recipe.") + unknownNote(food.nutrients),
            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
        )
        Column {
            Line("Change this food", onClick = { open(FoodScreen.Edit(food)) })
            Line("Delete this food", onClick = {
                deleteOwnFood(model, food)
                onDone()
            })
        }
    }
}

@Composable
private fun LookupPage(model: AppModel, client: FoodLookupClient, barcode: String, day: LocalDate, slot: MealSlot, open: (FoodScreen) -> Unit, onDone: () -> Unit) {
    var result by remember(barcode) { mutableStateOf<FoodLookup?>(null) }
    var typed by remember(barcode) { mutableStateOf("1") }
    val portions = number(typed)?.takeIf { it in FoodRules.PORTIONS }
    LaunchedEffect(barcode) { result = client.find(barcode) }
    val found = (result as? FoodLookup.Found)?.food
    val meal = FoodRules.slotLabel(model.healData.settings, slot).lowercase()
    FoodPage(
        model, found?.name ?: "Barcode", onBack = onDone,
        trailing = {
            if (found != null) HeaderKey("Save") {
                val out = model.heal.saveFood(found)
                if (out.record != null) { model.saved("Saved to your foods."); onDone() } else model.refused(out.refused ?: "Not saved.")
            }
        },
        foot = when {
            found != null -> {
                {
                    PixelButton("Add to $meal", {
                        val before = model.healData
                        val food = model.heal.saveFood(found).record
                        val out = food?.let { model.heal.logFood(it.id, portions ?: 0.0, slot, momentOn(model, day)) }
                        if (out?.record == null) model.refused(out?.refused ?: "Not saved.") else { model.confirmFeel(Sfx.LOGGED); model.offerUndo("Added: ${found.name}", model.heal.undoTo(before)); onDone() }
                    }, Modifier.weight(1f), ModuleAccent.HEAL.accent, enabled = portions != null, main = true)
                }
            }
            result != null -> {
                { PixelButton("Add your own food", { open(FoodScreen.Edit(Food("", "", barcode = barcode))) }, Modifier.weight(1f), ModuleAccent.HEAL.accent, main = true) }
            }
            else -> null
        },
    ) {
        when {
            found != null -> {
                PortionChoice(found.serving, typed) { typed = it }
                Figures(found.nutrients.times(portions ?: 1.0))
                Text("Per ${found.serving}. From Open Food Facts (openfoodfacts.org), licence ODbL. You can change any figure after saving.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            result == FoodLookup.NotFound -> Text("Open Food Facts does not have this product. You can type it in.", style = MaterialTheme.typography.bodyLarge)
            result == FoodLookup.Failed -> Text("Could not reach Open Food Facts. Check the connection, or type the food in.", style = MaterialTheme.typography.bodyLarge)
            else -> Text("Looking it up", style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
        }
    }
}

private fun deleteEntry(model: AppModel, entry: MealEntry) {
    val before = model.healData
    model.heal.deleteMeal(entry.id)
    model.offerUndo("Deleted: ${entry.name}", model.heal.undoTo(before))
}

private fun deleteOwnFood(model: AppModel, food: Food) {
    val before = model.healData
    model.heal.deleteFood(food.id)
    model.offerUndo("Deleted: ${food.name}", model.heal.undoTo(before))
}

@Composable
private fun EntryPage(model: AppModel, id: String, onDone: () -> Unit) {
    val entry = model.healData.meals.firstOrNull { it.id == id } ?: run { onDone(); return }
    var typed by remember { mutableStateOf(figure(entry.portions)) }
    var slot by remember { mutableStateOf(entry.slot) }
    val portions = number(typed)?.takeIf { it in FoodRules.PORTIONS }
    FoodPage(model, entry.name, onBack = onDone, trailing = {
        HeaderKey("Save", enabled = portions != null) {
            val out = model.heal.updateMeal(id, portions ?: 0.0, slot)
            if (out.record == null) model.refused(out.refused ?: "Not saved.") else { model.saved(); onDone() }
        }
    }) {
        SlotChoice(model, slot) { slot = it }
        PortionChoice(entry.serving, typed) { typed = it }
        Figures(entry.perPortion.times(portions ?: 1.0))
        Line("Delete", onClick = {
            deleteEntry(model, entry)
            onDone()
        })
    }
}

@Composable
private fun SlotChoice(model: AppModel, slot: MealSlot, onSlot: (MealSlot) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        MealSlot.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                pair.forEach { m ->
                    PixelButton(FoodRules.slotLabel(model.healData.settings, m), { onSlot(m) }, Modifier.weight(1f), if (m == slot) ModuleAccent.HEAL.accent else Pixel.InkSoft, compact = true, main = m == slot)
                }
            }
        }
    }
}

@Composable
private fun FoodForm(model: AppModel, food: Food?, onDone: () -> Unit) {
    val draft = model.formDraft("heal:food:${food?.id}:${food?.barcode}:${food?.name}")
    app.pokeplan.ui.screens.UpTo(onDone)
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    var name by draft.kept("name") { mutableStateOf(food?.name.orEmpty()) }
    var serving by draft.kept("serving") { mutableStateOf(food?.serving.orEmpty()) }
    var typed by draft.kept("typed") { mutableStateOf(Nutrient.entries.associateWith { n -> food?.nutrients?.get(n)?.toString()?.removeSuffix(".0").orEmpty() }) }
    var recipe by draft.kept("recipe") { mutableStateOf(!food?.parts.isNullOrEmpty()) }
    var parts by draft.kept("parts") { mutableStateOf(food?.parts.orEmpty()) }
    var makes by draft.kept("makes") { mutableStateOf(figure(food?.makes ?: 1.0)) }
    var refused by remember { mutableStateOf<String?>(null) }
    val others = model.healData.foods.filter { it.id != food?.id }.sortedBy { it.name.lowercase() }
    FoodPage(
        model, if (food == null || food.id.isEmpty()) "New food" else "Change food", onBack = onDone, trailing = {},
        foot = {
            PixelButton("Save", {
                refused = null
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
                    if (out.record == null) refused = out.refused else { model.saved(); onDone() }
                }
                refused?.let { model.refused(it) }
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
                        PixelButton("More", { parts = parts.map { if (it === p) p.copy(portions = p.portions + 0.5) else it } }, color = ModuleAccent.HEAL.accent, compact = true)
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
    FoodPage(
        model, "Save a meal", onBack = onDone, trailing = {},
        foot = {
            PixelButton("Save", {
                val out = model.heal.saveMealOf(name, entries)
                if (out.record == null) { refused = out.refused; model.refused(out.refused ?: "Not saved.") } else { model.saved(); onDone() }
            }, Modifier.weight(1f), ModuleAccent.HEAL.accent, enabled = name.isNotBlank(), main = true)
        },
    ) {
        refused?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) }
        PixelField(name, { name = it.take(FoodRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Name of the meal", singleLine = true)
        Column { entries.forEach { Text(entryText(it), style = MaterialTheme.typography.bodyLarge) } }
    }
}
