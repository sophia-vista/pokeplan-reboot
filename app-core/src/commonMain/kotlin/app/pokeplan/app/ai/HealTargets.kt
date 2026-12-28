package app.pokeplan.app.ai

import app.pokeplan.app.Logged
import app.pokeplan.app.heal.HealStore
import app.pokeplan.heal.Food
import app.pokeplan.heal.FoodRules
import app.pokeplan.heal.MealSlot
import app.pokeplan.heal.Nutrient
import app.pokeplan.heal.Nutrients
import app.pokeplan.heal.ActivityType
import app.pokeplan.heal.HealRules
import app.pokeplan.heal.HealthNote
import app.pokeplan.heal.MeasureType
import app.pokeplan.kit.Check
import app.pokeplan.kit.Names
import app.pokeplan.plan.toLocalDateTime
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlin.math.roundToInt

private const val DRINK_MAX = 60

fun healTargets(
    store: () -> HealStore,
    nowMillis: () -> Long = { kotlin.time.Clock.System.now().toEpochMilliseconds() },
    zone: TimeZone = TimeZone.currentSystemDefault(),
): List<AiTarget> {
    val date = AiField("date", "Date", AiKind.DATE, past = true)
    val time = AiField("time", "Time", AiKind.TIME)

    fun millisOf(day: LocalDate, t: LocalTime) = LocalDateTime(day, t).toInstant(zone).toEpochMilliseconds()

    fun dayOf(v: Map<String, String>): LocalDate {
        val today = store().today
        val day = v["date"]?.let { runCatching { LocalDate.parse(it) }.getOrNull() ?: throw AiRefused("Date is not a date.") } ?: today
        if (day > today) throw AiRefused("Date is in the future.")
        return day
    }

    fun timeOf(v: Map<String, String>, key: String, label: String): LocalTime? =
        v[key]?.let { runCatching { LocalTime.parse(it) }.getOrNull() ?: throw AiRefused("$label is not a time.") }

    fun momentOf(day: LocalDate, t: LocalTime?): Long {
        if (t == null) return if (day == store().today) nowMillis() else store().noonOf(day)
        val at = millisOf(day, t)
        if (at > nowMillis()) throw AiRefused("That time has not happened yet.")
        return at
    }

    fun sameMinute(a: Long, b: Long) = a / 60_000L == b / 60_000L

    val water = HealTarget(
        "heal.water", "Water",
        listOf(AiField("amount", "Amount (ml)", AiKind.NUMBER, required = true, hint = "ml"), AiField("drink", "What was it?"), date, time),
        textField = null,
    ) { v ->
        val ml = v.getValue("amount").toIntOrNull() ?: throw AiRefused("Amount (ml) is not a whole number.")
        refuse(HealRules.checkHydration(ml))
        val drink = v["drink"].orEmpty()
        if (drink.length > DRINK_MAX) throw AiRefused("What was it? is too long.")
        val day = dayOf(v)
        val t = timeOf(v, "time", "Time")
        val at = momentOf(day, t)
        val name = Names.tidy(drink, DRINK_MAX)
        if (store().data.hydration.any { it.day == day && it.ml == ml && it.drink.equals(name, ignoreCase = true) && (t == null || sameMinute(it.atMillis, at)) }) {
            throw AiRefused("That drink is already there.")
        }
        return@HealTarget {
            val s = store()
            val record = saved(s.logDrink(ml, drink, at))
            AiAdded("Water", "$ml ml, ${s.display.dayMonth(day)}") {
                (s.data.hydration.firstOrNull { it.id == record.id } == record).also { if (it) s.deleteDrink(record.id) }
            }
        }
    }

    val weight = HealTarget(
        "heal.weight", "Weight",
        listOf(
            AiField("value", "Weight", AiKind.NUMBER, required = true, hint = "number"),
            AiField("unit", "Unit", AiKind.CHOICE, hint = MeasureType.WEIGHT.units.joinToString(", "), choices = { MeasureType.WEIGHT.units.map { it to it } }),
            date, time,
        ),
        textField = null,
    ) { v ->
        val value = v.getValue("value").replace(',', '.').toDoubleOrNull() ?: throw AiRefused("Weight is not a number.")
        val unit = v["unit"] ?: store().data.settings.weightUnit
        refuse(HealRules.checkMeasurement(MeasureType.WEIGHT, value, unit))
        val day = dayOf(v)
        val t = timeOf(v, "time", "Time")
        val at = momentOf(day, t)
        if (store().data.measurements.any { it.type == MeasureType.WEIGHT && it.day == day && it.value == value && it.unit == unit && (t == null || sameMinute(it.atMillis, at)) }) {
            throw AiRefused("That weight is already there.")
        }
        return@HealTarget {
            val s = store()
            val record = saved(s.logMeasurement(MeasureType.WEIGHT, value, unit, atMillis = at))
            AiAdded("Weight", "${HealRules.format(value)} $unit, ${s.display.dayMonth(day)}") {
                (s.data.measurements.firstOrNull { it.id == record.id } == record).also { if (it) s.deleteMeasurement(record.id) }
            }
        }
    }

    val sleep = HealTarget(
        "heal.sleep", "Sleep",
        listOf(
            AiField("asleep", "Fell asleep", AiKind.TIME, required = true),
            AiField("woke", "Woke up", AiKind.TIME, required = true),
            AiField("date", "Day you woke", AiKind.DATE, past = true, hint = "the day I woke"),
            AiField("note", "Note"),
        ),
        textField = null,
    ) { v ->
        val asleep = timeOf(v, "asleep", "Fell asleep")!!
        val woke = timeOf(v, "woke", "Woke up")!!
        val day = dayOf(v)
        val start = millisOf(if (asleep > woke) day.minus(DatePeriod(days = 1)) else day, asleep)
        val end = millisOf(day, woke)
        refuse(HealRules.checkSleep(start, end))
        if (end > nowMillis() + HealRules.FUTURE_SLACK_MILLIS) throw AiRefused("That night is not over yet.")
        val note = v["note"].orEmpty()
        if (note.length > HealRules.NOTE_MAX) throw AiRefused("Note is too long.")
        if (store().data.sleep.any { it.day == day && sameMinute(it.startMillis, start) && sameMinute(it.endMillis, end) }) {
            throw AiRefused("That night is already there.")
        }
        return@HealTarget {
            val s = store()
            val record = saved(s.logSleep(start, end, note))
            AiAdded("Sleep", "${HealRules.duration(record.minutes)}, ${s.display.dayMonth(day)}") {
                (s.data.sleep.firstOrNull { it.id == record.id } == record).also { if (it) s.deleteSleep(record.id) }
            }
        }
    }

    val activity = HealTarget(
        "heal.activity", "Activity",
        listOf(
            AiField("type", "Type", AiKind.CHOICE, required = true, hint = ActivityType.entries.joinToString(", ") { it.name }, choices = { ActivityType.entries.map { it.name to it.label } }),
            AiField("minutes", "Minutes", AiKind.NUMBER, required = true, hint = "number"),
            AiField("km", "Distance (km)", AiKind.NUMBER, hint = "number"),
            date,
            AiField("time", "Ended at", AiKind.TIME, hint = "when it ended"),
            AiField("note", "Note"),
        ),
        textField = "note",
    ) { v ->
        val type = ActivityType.valueOf(v.getValue("type"))
        val minutes = v.getValue("minutes").toIntOrNull() ?: throw AiRefused("Minutes is not a whole number.")
        val meters = v["km"]?.let { raw ->
            val km = raw.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: throw AiRefused("Distance (km) is not a distance.")
            (km * 1000).roundToInt()
        }
        refuse(HealRules.checkActivity(minutes, meters))
        val note = v["note"].orEmpty()
        if (note.length > HealRules.NOTE_MAX) throw AiRefused("Note is too long.")
        val end = momentOf(dayOf(v), timeOf(v, "time", "Ended at"))
        val startDay = (end - minutes * 60_000L).toLocalDateTime(zone).date
        if (store().data.activities.any { it.day == startDay && it.type == type && it.minutes == minutes }) {
            throw AiRefused("That activity is already there.")
        }
        return@HealTarget {
            val s = store()
            val record = saved(s.logActivity(type, minutes, end, meters, note))
            AiAdded(type.label, "$minutes min, ${s.display.dayMonth(record.day)}") {
                (s.data.activities.firstOrNull { it.id == record.id } == record).also { if (it) s.deleteActivity(record.id) }
            }
        }
    }

    val meal = HealTarget(
        "heal.meal", "Food eaten",
        listOf(
            AiField("meal", "Meal", AiKind.CHOICE, required = true, hint = MealSlot.entries.joinToString(", ") { it.name }, choices = { MealSlot.entries.map { it.name to it.label } }),
            AiField("food", "Food", required = true),
            AiField("serving", "One serving is", hint = "such as 1 cup"),
            AiField("portions", "Servings", AiKind.NUMBER, hint = "number"),
        ) + Nutrient.entries.map { AiField(it.name.lowercase(), "${it.label} (${it.unit}) in one serving", AiKind.NUMBER, hint = "number, empty if unknown") } + listOf(date, time),
        textField = null,
    ) { v ->
        val slot = MealSlot.valueOf(v.getValue("meal"))
        val name = Names.tidy(v.getValue("food"), FoodRules.NAME_MAX)
        if (name.isBlank()) throw AiRefused("Food is empty.")
        fun decimal(key: String, label: String, range: ClosedFloatingPointRange<Double>): Double? = v[key]?.let { raw ->
            raw.replace(',', '.').toDoubleOrNull()?.takeIf { it in range } ?: throw AiRefused("$label is not a number in range.")
        }
        val portions = decimal("portions", "Servings", FoodRules.PORTIONS) ?: 1.0
        val figures = Nutrient.entries.mapNotNull { n -> decimal(n.name.lowercase(), n.label, FoodRules.FIGURE)?.let { n to it } }.toMap()
        val serving = Names.tidy(v["serving"].orEmpty(), FoodRules.SERVING_MAX)
        val day = dayOf(v)
        val at = momentOf(day, timeOf(v, "time", "Time"))
        if (store().data.meals.any { it.day == day && it.slot == slot && it.portions == portions && it.name.equals(name, ignoreCase = true) }) {
            throw AiRefused("That food is already there.")
        }
        return@HealTarget {
            val s = store()
            val kept = s.data.foods.firstOrNull { f ->
                f.name.equals(name, ignoreCase = true) && (serving.isBlank() || f.serving.equals(serving, ignoreCase = true)) && figures.all { f.nutrients[it.key] == it.value }
            }
            val food = kept ?: saved(s.saveFood(Food("", name, serving, Nutrients(figures))))
            val record = saved(s.logFood(food.id, portions, slot, at))
            AiAdded(name, "${slot.label}, ${s.display.dayMonth(day)}") {
                (s.data.meals.firstOrNull { it.id == record.id } == record).also {
                    if (it) {
                        s.deleteMeal(record.id)
                        if (kept == null && s.data.meals.none { m -> m.foodId == food.id }) s.deleteFood(food.id)
                    }
                }
            }
        }
    }

    return listOf(water, weight, sleep, activity, meal)
}

private fun refuse(check: Check) {
    if (check is Check.Refused) throw AiRefused(check.reason)
}

private fun <T : Any> saved(logged: Logged<T>): T = logged.record ?: throw AiRefused(logged.refused ?: "Not saved.")

fun healNoteTarget(store: () -> HealStore): AiTarget = HealTarget(
    "heal.note", "Health note",
    listOf(AiField("text", "Note", required = true), AiField("date", "Date", AiKind.DATE, past = true)),
    textField = "text",
) { v ->
    val text = v.getValue("text").trim()
    if (text.length > HealRules.NOTE_MAX) throw AiRefused("A health note holds ${HealRules.NOTE_MAX} characters. Cut it down first.", "text")
    val day = v["date"]?.let { runCatching { LocalDate.parse(it) }.getOrNull() ?: throw AiRefused("Date is not a date.", "date") } ?: store().today
    if (day > store().today) throw AiRefused("Date is in the future.", "date")
    return@HealTarget {
        val s = store()
        val note = saved(s.saveHealthNote(HealthNote("", day, text)))
        AiAdded("Health note", s.display.dayMonth(day)) {
            (s.data.healthNotes.firstOrNull { it.id == note.id } == note).also { if (it) s.deleteHealthNote(note.id) }
        }
    }
}

private class HealTarget(
    override val id: String,
    override val label: String,
    override val fields: List<AiField>,
    override val textField: String?,
    private val plan: (Map<String, String>) -> () -> AiAdded,
) : AiTarget {
    override val module = "HEAL"
    override val sensitive = true

    override fun check(values: Map<String, String>) {
        planned(values)
    }

    override fun add(values: Map<String, String>): AiAdded = planned(values)()

    private fun planned(values: Map<String, String>): () -> AiAdded {
        for (f in fields.filter { it.kind == AiKind.CHOICE }) {
            val raw = values[f.key]?.trim().orEmpty()
            if (raw.isNotEmpty() && f.choices().none { it.first == raw || it.second.equals(raw, ignoreCase = true) }) {
                throw AiRefused("${f.label} is not one of the choices.")
            }
        }
        return plan(clean(values))
    }
}
