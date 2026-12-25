package app.pokeplan.app.ai

import app.pokeplan.app.base.BaseStore
import app.pokeplan.base.BaseRules
import app.pokeplan.base.Chore
import app.pokeplan.base.ChoreState
import app.pokeplan.base.Quantity
import app.pokeplan.base.Recipe
import app.pokeplan.base.RecipeRules
import app.pokeplan.base.Recurrence
import app.pokeplan.base.RepeatKind
import app.pokeplan.base.Supply
import app.pokeplan.kit.Check
import app.pokeplan.kit.Names
import app.pokeplan.base.RecordStatus
import app.pokeplan.base.RestockEntry
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

fun baseTargets(store: () -> BaseStore): List<AiTarget> = listOf(Shopping(store), ChoreTarget(store), SupplyTarget(store), RecipeTarget(store))

private fun Map<String, String>.text(key: String): String = this[key]?.trim().orEmpty()

private fun must(check: Check) {
    if (check is Check.Refused) throw AiRefused(check.reason)
}

private fun values(of: JsonElement?): Map<String, String?> = (of as? JsonObject ?: throw AiRefused("It does not say what to change."))
    .mapValues { (_, v) -> if (v == JsonNull) null else (v as? JsonPrimitive)?.content ?: throw AiRefused("A value could not be read.") }

private class Shopping(private val store: () -> BaseStore) : AiTarget {
    override val id = "base.shopping"
    override val module = "BASE"
    override val label = "Shopping"
    override val fields = listOf(AiField("name", "Name", required = true))
    override val textField = "name"
    override val edits: AiEdits = ShoppingEdits()

    override fun check(values: Map<String, String>) {
        name(values)
    }

    private inner class ShoppingEdits : AiEdits {
        override val key = "shopping"

        private fun written() = store().data.restock.filter { it.supplyId == null && it.recipeId == null }

        override fun export(): JsonArray = buildJsonArray {
            written().forEach { line ->
                add(buildJsonObject {
                    put("id", line.id)
                    put("name", line.name)
                })
            }
        }

        private fun read(item: JsonObject): Pair<RestockEntry, String> {
            val id = (item["id"] as? JsonPrimitive)?.content
            val line = written().firstOrNull { it.id == id } ?: throw AiRefused("That line is no longer here.")
            val changes = values(item["fields"])
            val was = values(item["was"])
            if (changes.isEmpty()) throw AiRefused("It changes nothing.")
            if (changes.keys.any { it != "name" }) throw AiRefused("It has a field PokéLife does not know.")
            if ("name" !in was) throw AiRefused("It does not say what the line held before.")
            if (was["name"] != line.name) throw AiRefused("You changed it after the export.")
            val name = changes["name"]?.trim().orEmpty()
            must(BaseRules.checkTitle(name, "item"))
            if (Names.isTaken(name, BaseRules.restockList(store().data).filter { it.entry?.id != line.id }.map { it.name })) {
                throw AiRefused("That is already on the shopping list.")
            }
            return line to name
        }

        override fun propose(item: JsonObject): AiEdit {
            val (line, name) = read(item)
            return AiEdit(line.name, "name: $name")
        }

        override fun apply(item: JsonObject): AiChange {
            val (before, name) = read(item)
            val home = store()
            home.renameRestock(before.id, name)
            val kept = home.data.restock.first { it.id == before.id }
            return AiChange(kept.name, AiOutcome.CHANGED, "name: ${kept.name}", undo = {
                (home.data.restock.firstOrNull { it.id == kept.id } == kept).also { if (it) home.renameRestock(before.id, before.name) }
            })
        }
    }

    private fun name(values: Map<String, String>): String {
        val name = values.text("name")
        must(BaseRules.checkTitle(name, "item"))
        if (Names.isTaken(name, BaseRules.restockList(store().data).map { it.name })) throw AiRefused("That is already on the shopping list.")
        return name
    }

    override fun add(values: Map<String, String>): AiAdded {
        val name = name(values)
        val home = store()
        val made = home.addRestock(name) ?: throw AiRefused("That line could not be added.")
        return AiAdded(made.name, undo = {
            val there = made in home.data.restock
            if (there) home.removeRestock(made.id)
            there
        })
    }
}

private class ChoreTarget(private val store: () -> BaseStore) : AiTarget {
    override val id = "base.chore"
    override val module = "BASE"
    override val label = "Chore"
    override val fields = listOf(
        AiField("name", "Name", required = true),
        AiField("day", "Day", AiKind.DATE),
        AiField("repeat", "Repeat", AiKind.CHOICE, hint = RepeatKind.entries.joinToString(", ") { it.name.lowercase() }, choices = { RepeatKind.entries.map { it.name.lowercase() to it.label } }),
    )
    override val textField = "name"

    override val edits: AiEdits = ChoreEdits()

    private class Wanted(val name: String, val day: LocalDate?, val recurrence: Recurrence)

    private fun day(text: String?): LocalDate? = text?.trim()?.takeIf { it.isNotEmpty() }?.let {
        runCatching { LocalDate.parse(it) }.getOrNull() ?: throw AiRefused("Day is not a date.")
    }

    private fun kind(text: String?): RepeatKind = text?.trim().orEmpty().let { raw ->
        if (raw.isEmpty()) RepeatKind.ONCE else RepeatKind.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: throw AiRefused("That repeat is not one of the choices.")
    }

    private inner class ChoreEdits : AiEdits {
        override val key = "chores"

        private fun live() = store().data.chores.filter { it.status != RecordStatus.ARCHIVED }

        override fun export(): JsonArray = buildJsonArray {
            live().forEach { c ->
                add(buildJsonObject {
                    put("id", c.id)
                    put("name", c.title)
                    c.firstDue?.let { put("day", it.toString()) }
                    if (c.recurrence.kind != RepeatKind.ONCE) put("repeat", c.recurrence.kind.name.lowercase())
                })
            }
        }

        private fun read(item: JsonObject): Triple<Chore, Chore, Set<String>> {
            val id = (item["id"] as? JsonPrimitive)?.content
            val chore = live().firstOrNull { it.id == id } ?: throw AiRefused("That chore is no longer here.")
            val changes = values(item["fields"])
            val was = values(item["was"])
            if (changes.isEmpty()) throw AiRefused("It changes nothing.")
            if (changes.keys.any { key -> fields.none { it.key == key } }) throw AiRefused("It has a field PokéLife does not know.")
            for (key in changes.keys) {
                if (key !in was) throw AiRefused("It does not say what the chore held before.")
                val same = when (key) {
                    "name" -> was[key] == chore.title
                    "day" -> day(was[key]) == chore.firstDue
                    else -> kind(was[key]) == chore.recurrence.kind
                }
                if (!same) throw AiRefused("You changed it after the export.")
            }
            var next = chore
            if ("name" in changes) next = next.copy(title = changes["name"]?.trim().orEmpty())
            if ("repeat" in changes) kind(changes["repeat"]).let { if (it != chore.recurrence.kind) next = next.copy(recurrence = Recurrence(it)) }
            if ("day" in changes) next = next.copy(firstDue = day(changes["day"]))
            if (next.firstDue == null && next.recurrence.kind != RepeatKind.ONCE) next = next.copy(firstDue = chore.firstDue ?: store().today)
            must(BaseRules.checkChore(next))
            return Triple(chore, next, changes.keys)
        }

        private fun words(next: Chore, keys: Set<String>): String = keys.joinToString(", ") { key ->
            "$key: " + when (key) {
                "name" -> next.title
                "day" -> next.firstDue?.toString() ?: "none"
                else -> next.recurrence.kind.label
            }
        }

        override fun propose(item: JsonObject): AiEdit {
            val (_, next, keys) = read(item)
            return AiEdit(next.title, words(next, keys))
        }

        override fun apply(item: JsonObject): AiChange {
            val (before, next, keys) = read(item)
            val home = store()
            val kept = home.updateChore(next).record ?: throw AiRefused("That chore could not be changed.")
            return AiChange(kept.title, AiOutcome.CHANGED, words(kept, keys), undo = {
                (home.data.chores.firstOrNull { it.id == kept.id } == kept).also { if (it) home.updateChore(before) }
            })
        }
    }

    override fun check(values: Map<String, String>) {
        wanted(values)
    }

    private fun wanted(values: Map<String, String>): Wanted {
        val name = values.text("name")
        val day = values.text("day").takeIf { it.isNotEmpty() }?.let {
            runCatching { LocalDate.parse(it) }.getOrNull() ?: throw AiRefused("Day is not a date.")
        }
        val kind = values.text("repeat").let { raw ->
            if (raw.isEmpty()) RepeatKind.ONCE else RepeatKind.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: throw AiRefused("That repeat is not one of the choices.")
        }
        val recurrence = Recurrence(kind)
        val home = store()
        val due = day ?: if (kind != RepeatKind.ONCE) home.today else null
        must(BaseRules.checkChore(Chore("", name, recurrence = recurrence, firstDue = due)))
        val duplicate = home.data.chores.any {
            it.title.equals(name, ignoreCase = true) && it.firstDue == due &&
                BaseRules.view(home.data, it, home.today, home.weekStart).state.let { s -> s != ChoreState.DONE && s != ChoreState.SKIPPED && s != ChoreState.ARCHIVED }
        }
        if (duplicate) throw AiRefused("That chore is already there.")
        return Wanted(name, day, recurrence)
    }

    override fun add(values: Map<String, String>): AiAdded {
        val w = wanted(values)
        val home = store()
        val result = home.addChore(w.name, w.recurrence, w.day)
        val made = result.record ?: throw AiRefused(result.refused ?: "That chore could not be added.")
        val detail = listOfNotNull(made.firstDue?.toString(), made.recurrence.kind.takeIf { it != RepeatKind.ONCE }?.label).joinToString(", ")
        return AiAdded(made.title, detail, undo = {
            val untouched = made in home.data.chores && home.data.entries.none { it.choreId == made.id }
            if (untouched) home.deleteChore(made.id)
            untouched
        })
    }
}

private class SupplyTarget(private val store: () -> BaseStore) : AiTarget {
    override val id = "base.supply"
    override val module = "BASE"
    override val label = "Supply"
    override val fields = listOf(
        AiField("name", "Name", required = true),
        AiField("quantity", "Quantity", AiKind.NUMBER, hint = "number"),
        AiField("unit", "Unit"),
    )
    override val textField = "name"

    private class Wanted(val name: String, val quantityMilli: Long?, val unit: String)

    override fun check(values: Map<String, String>) {
        wanted(values)
    }

    private fun wanted(values: Map<String, String>): Wanted {
        val name = values.text("name")
        val unit = values.text("unit")
        val milli = values.text("quantity").takeIf { it.isNotEmpty() }?.let { Quantity.parse(it) ?: throw AiRefused("Quantity is not a number that fits.") }
        must(BaseRules.checkSupply(Supply("", name, quantityMilli = milli, unit = unit)))
        val duplicate = store().data.supplies.any { !it.archived && it.name.equals(name, ignoreCase = true) && it.quantityMilli == milli }
        if (duplicate) throw AiRefused("That supply is already there.")
        return Wanted(name, milli, unit)
    }

    override fun add(values: Map<String, String>): AiAdded {
        val w = wanted(values)
        val home = store()
        val result = home.addSupply(w.name, w.unit, w.quantityMilli)
        val made = result.record ?: throw AiRefused(result.refused ?: "That supply could not be added.")
        val detail = made.quantityMilli?.let { "${Quantity.format(it)} ${made.unit}".trim() } ?: made.unit
        return AiAdded(made.name, detail, undo = {
            val untouched = made in home.data.supplies && home.data.adjustments.none { it.supplyId == made.id } && home.data.restock.none { it.supplyId == made.id }
            if (untouched) home.deleteSupply(made.id)
            untouched
        })
    }
}

private val STEP_NUMBER = Regex("""^\d{1,3}[.)]\s+""")

private class RecipeTarget(private val store: () -> BaseStore) : AiTarget {
    override val id = "base.recipe"
    override val module = "BASE"
    override val label = "Recipe"
    override val fields = listOf(
        AiField("name", "Name", required = true),
        AiField("category", "Category"),
        AiField("servings", "Servings", AiKind.NUMBER, hint = "number"),
        AiField("prepMinutes", "Prep minutes", AiKind.NUMBER, hint = "number"),
        AiField("cookMinutes", "Cook minutes", AiKind.NUMBER, hint = "number"),
        AiField("ingredients", "Ingredients", hint = "one text, one per line"),
        AiField("steps", "Steps", hint = "one text, one per line, no numbers"),
        AiField("note", "Note"),
        AiField("link", "Web address"),
    )
    override val textField = "name"

    override fun check(values: Map<String, String>) {
        wanted(values)
    }

    private fun number(values: Map<String, String>, key: String, max: Int): Int? = values.text(key).takeIf { it.isNotEmpty() }?.let {
        it.toIntOrNull()?.takeIf { n -> n in 1..max } ?: throw AiRefused("${fields.first { f -> f.key == key }.label} is a whole number from 1 to $max.", key)
    }

    private fun lines(values: Map<String, String>, key: String, count: Int, length: Int): List<String> {
        val label = fields.first { it.key == key }.label
        val all = values.text(key).lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (all.size > count) throw AiRefused("$label can have at most $count lines.", key)
        if (all.any { it.length > length }) throw AiRefused("A line in $label is longer than $length characters.", key)
        return all
    }

    private fun wanted(values: Map<String, String>): Recipe {
        val category = values.text("category")
        val note = values.text("note")
        if (category.length > BaseRules.TITLE_MAX) throw AiRefused("Category is too long.", "category")
        if (note.length > BaseRules.NOTE_MAX) throw AiRefused("Note is longer than ${BaseRules.NOTE_MAX} characters.", "note")
        val recipe = Recipe(
            id = "",
            name = values.text("name"),
            category = category,
            source = values.text("link"),
            servings = number(values, "servings", RecipeRules.SERVINGS_MAX),
            prepMinutes = number(values, "prepMinutes", RecipeRules.MINUTES_MAX),
            cookMinutes = number(values, "cookMinutes", RecipeRules.MINUTES_MAX),
            ingredients = lines(values, "ingredients", RecipeRules.INGREDIENTS_MAX, RecipeRules.INGREDIENT_MAX),
            steps = lines(values, "steps", RecipeRules.STEPS_MAX, RecipeRules.STEP_MAX).map { it.replace(STEP_NUMBER, "") }.filter { it.isNotEmpty() },
            note = note,
        )
        must(RecipeRules.check(recipe))
        val home = store()
        val same = home.data.recipes.any { it.name.equals(recipe.name, ignoreCase = true) } ||
            (recipe.source.isNotEmpty() && home.recipeFromLink(recipe.source) != null)
        if (same) throw AiRefused("That recipe is already in your book.")
        return recipe
    }

    override fun add(values: Map<String, String>): AiAdded {
        val w = wanted(values)
        val home = store()
        val result = home.addRecipe(w)
        val made = result.record ?: throw AiRefused(result.refused ?: "That recipe could not be added.")
        return AiAdded(made.name, RecipeRules.detail(made), undo = {
            val untouched = made in home.data.recipes && home.data.restock.none { it.recipeId == made.id }
            if (untouched) home.deleteRecipe(made.id)
            untouched
        })
    }
}
