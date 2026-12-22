package app.pokeplan.app.ai

import app.pokeplan.app.base.BaseStore
import app.pokeplan.base.BaseRules
import app.pokeplan.base.Chore
import app.pokeplan.base.ChoreState
import app.pokeplan.base.Quantity
import app.pokeplan.base.Recurrence
import app.pokeplan.base.RepeatKind
import app.pokeplan.base.Supply
import app.pokeplan.kit.Check
import app.pokeplan.kit.Names
import kotlinx.datetime.LocalDate

/** BASE's kinds: a shopping line, a chore and a supply. [store] is only opened when one of them is used. */
fun baseTargets(store: () -> BaseStore): List<AiTarget> = listOf(Shopping(store), ChoreTarget(store), SupplyTarget(store))

private fun Map<String, String>.text(key: String): String = this[key]?.trim().orEmpty()

private fun must(check: Check) {
    if (check is Check.Refused) throw AiRefused(check.reason)
}

private class Shopping(private val store: () -> BaseStore) : AiTarget {
    override val id = "base.shopping"
    override val module = "BASE"
    override val label = "Shopping"
    override val fields = listOf(AiField("name", "Name", required = true))
    override val textField = "name"

    override fun check(values: Map<String, String>) {
        name(values)
    }

    private fun name(values: Map<String, String>): String {
        val name = values.text("name")
        // The store would cut a long line short, so it is refused here.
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

    private class Wanted(val name: String, val day: LocalDate?, val recurrence: Recurrence)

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
        // The first day the store would give it: a repeating chore with no day starts today.
        val due = day ?: if (kind != RepeatKind.ONCE) home.today else null
        must(BaseRules.checkChore(Chore("", name, recurrence = recurrence, firstDue = due)))
        val duplicate = home.data.chores.any {
            it.title.equals(name, ignoreCase = true) && it.firstDue == due &&
                BaseRules.view(home.data, it, home.today).state.let { s -> s != ChoreState.DONE && s != ChoreState.SKIPPED && s != ChoreState.ARCHIVED }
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
            // Deleting a supply also drops its stock history and shopping line, so either one blocks the undo.
            val untouched = made in home.data.supplies && home.data.adjustments.none { it.supplyId == made.id } && home.data.restock.none { it.supplyId == made.id }
            if (untouched) home.deleteSupply(made.id)
            untouched
        })
    }
}
