package app.pokeplan.app.heal

import app.pokeplan.app.storage.unwound
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.integrations.huawei.HuaweiRecords
import app.pokeplan.integrations.huawei.HuaweiSeen
import app.pokeplan.integrations.huawei.HuaweiSourceReport
import app.pokeplan.integrations.huawei.HuaweiSources
import app.pokeplan.integrations.huawei.HuaweiWalk
import app.pokeplan.app.Logged
import app.pokeplan.kit.Periods
import app.pokeplan.kit.Names
import app.pokeplan.core.reward.HealEvent
import app.pokeplan.core.reward.HealKind
import app.pokeplan.core.reward.KeptEvent
import app.pokeplan.core.reward.KeptModule
import app.pokeplan.core.reward.Reward
import app.pokeplan.heal.ActivityRecord
import app.pokeplan.heal.ActivityType
import app.pokeplan.heal.ExerciseLine
import app.pokeplan.heal.WorkoutTemplate
import app.pokeplan.kit.Check
import app.pokeplan.heal.DoseStatus
import app.pokeplan.heal.GoalKind
import app.pokeplan.heal.GoalStatus
import app.pokeplan.heal.Appointment
import app.pokeplan.heal.Food
import app.pokeplan.heal.FoodPortion
import app.pokeplan.heal.FoodRules
import app.pokeplan.heal.MealEntry
import app.pokeplan.heal.MealSlot
import app.pokeplan.heal.Nutrient
import app.pokeplan.heal.SavedMeal
import app.pokeplan.heal.HealData
import app.pokeplan.heal.HealthNote
import app.pokeplan.heal.SymptomRecord
import app.pokeplan.heal.HealGoal
import app.pokeplan.heal.HealImport
import app.pokeplan.heal.HealKindOf
import app.pokeplan.heal.HealthKind
import app.pokeplan.heal.HealImportPlan
import app.pokeplan.heal.Imported
import app.pokeplan.heal.ProviderRead
import app.pokeplan.heal.HealKinds
import app.pokeplan.heal.HealRules
import app.pokeplan.heal.HealSettings
import app.pokeplan.heal.HydrationEntry
import app.pokeplan.heal.MeasureType
import app.pokeplan.heal.Measurement
import app.pokeplan.heal.Medication
import app.pokeplan.heal.MedicationDose
import app.pokeplan.heal.MedicationStatus
import app.pokeplan.heal.SourceKind
import app.pokeplan.heal.PeriodRecord
import app.pokeplan.heal.SleepRecord
import app.pokeplan.heal.TodayMetric
import app.pokeplan.plan.toLocalDateTime
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlin.random.Random
import app.pokeplan.app.HealWorld
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.SavedDocument
import app.pokeplan.app.storage.Storage
import app.pokeplan.kit.newId

data class HuaweiPreview(val read: ProviderRead, val plan: HealImportPlan, val report: List<HuaweiSourceReport>)

private const val NIGHT_FRESH_DAYS = 7
private const val RECORDS_COUNTED_PER_DAY = 5

private val OUTBREAK_GOALS = setOf(GoalKind.WEEKLY_WORKOUTS, GoalKind.DAILY_STEPS, GoalKind.WEEKLY_STRENGTH_DAYS)

class HealStore(
    storage: Storage,
    private val clock: Clock,
    private val world: HealWorld,
    private val zone: TimeZone = TimeZone.currentSystemDefault(),
    private val weekStart: () -> DayOfWeek = { DayOfWeek.MONDAY },
    private val rng: Random = Random,
) {
    private val document = SavedDocument(storage, HealData.serializer(), json, tidy = { tidy(it) }) { HealData() }

    val data: HealData get() = document.value

    fun observe(listener: (HealData) -> Unit): () -> Unit = document.observe(listener)

    private val nowMillis: Long get() = clock.nowMillis()
    val today: LocalDate get() = nowMillis.toLocalDateTime(zone).date
    val display: app.pokeplan.kit.DisplayFormat get() = world.display

    val thisWeek: LocalDate get() = Periods.weekStartOf(today, weekStart())

    fun reload() = document.reload()

    fun sync() = document.sync()

    private fun update(change: (HealData) -> HealData) = document.update(change)

    fun restore(snapshot: HealData) = update { current ->
        snapshot.copy(settings = snapshot.settings.copy(paidMarks = snapshot.settings.paidMarks + current.settings.paidMarks))
    }

    fun undoTo(before: HealData): () -> Unit {
        val after = data
        return {
            update { current ->
                val back = unwound(HealData.serializer(), json, before, after, current)
                back.copy(settings = back.settings.copy(paidMarks = back.settings.paidMarks + current.settings.paidMarks))
            }
        }
    }

    private fun found(method: PokemonMethod, key: String, day: LocalDate, perDay: Int = 1): (HealData) -> HealData {
        val none: (HealData) -> HealData = { it }
        if (!data.settings.fieldResearch) return none
        val prefix = "$key|$day|"
        val done = data.settings.paidMarks.count { it.startsWith(prefix) }
        if (done >= perDay) return none
        world.healFound(method)
        val today = dayOf(nowMillis)
        return { it.copy(settings = it.settings.copy(paidMarks = HealRules.pruneMarks(it.settings.paidMarks, today) + "$prefix${done + 1}")) }
    }

    private fun sleptOn(day: LocalDate): (HealData) -> HealData {
        val today = dayOf(nowMillis).toEpochDays()
        return if (day.toEpochDays() in today - NIGHT_FRESH_DAYS..today) found(PokemonMethod.POKEMON_SLEEP, "night", day) else { d -> d }
    }

    private fun drankOn(day: LocalDate): (HealData) -> HealData =
        if (day == dayOf(nowMillis)) found(PokemonMethod.FISHING_ROD, "drinkday", day) else { d -> d }

    private fun recorded(new: Boolean = true): (HealData) -> HealData =
        if (new) found(PokemonMethod.POKEMON_CENTER, "record", dayOf(nowMillis), RECORDS_COUNTED_PER_DAY) else { d -> d }

    private fun newId(): String = newId(nowMillis, rng)

    fun noonOf(day: LocalDate): Long = day.atStartOfDayIn(zone).toEpochMilliseconds() + 12 * 3_600_000L

    private fun dayOf(millis: Long): LocalDate = millis.toLocalDateTime(zone).date

    private fun pay(kind: HealKind, recordId: String, eventKey: String = recordId, doneAtMillis: Long? = null): List<Reward>? =
        if (!data.settings.fieldResearch) null else world.heal(HealEvent("heal:${kind.name.lowercase()}:$eventKey", kind, nowMillis, recordId, doneAtMillis = doneAtMillis))

    private fun reachedGoals() {
        if (!data.settings.fieldResearch) return
        data.goals.filter { it.status == GoalStatus.ACTIVE && it.kind in OUTBREAK_GOALS && it.startDay <= today && HealRules.progress(it, data, today, weekStart()).met }
            .forEach { world.healGoalReached(it.kind.name.lowercase()) }
    }

    private fun kept(kind: String, recordId: String): List<Reward> =
        if (!data.settings.fieldResearch) emptyList() else world.kept(KeptEvent("heal:$kind:$recordId", KeptModule.HEAL, nowMillis)).orEmpty()

    fun logActivity(type: ActivityType, minutes: Int, endedAtMillis: Long = nowMillis, distanceMeters: Int? = null, note: String = "", exercises: List<ExerciseLine> = emptyList(), templateId: String? = null): Logged<ActivityRecord> {
        (HealRules.checkActivity(minutes, distanceMeters) as? Check.Refused)?.let { return Logged(null, it.reason) }
        val start = endedAtMillis - minutes * 60_000L
        val draft = ActivityRecord(
            newId(), type, start, minutes, dayOf(start), distanceMeters, Names.tidy(note, HealRules.NOTE_MAX), createdMillis = nowMillis,
            exercises = HealRules.cleanExercises(exercises), templateId = templateId?.takeIf { id -> data.workoutTemplates.any { it.id == id } },
        )
        val rewards = if (HealRules.activityPays(draft, nowMillis)) pay(HealKind.ACTIVITY, draft.id, doneAtMillis = minOf(draft.endMillis, nowMillis)) else null
        val record = draft.copy(paid = rewards != null)
        update { it.copy(activities = it.activities + record) }
        if (rewards != null) reachedGoals()
        return Logged(record, rewards = rewards.orEmpty())
    }

    fun updateActivity(a: ActivityRecord): Logged<ActivityRecord> {
        (HealRules.checkActivity(a.minutes, a.distanceMeters) as? Check.Refused)?.let { return Logged(null, it.reason) }
        val old = data.activities.firstOrNull { it.id == a.id } ?: return Logged(null, "That activity is gone.")
        val next = a.copy(paid = old.paid, source = old.source, provenance = old.provenance, day = dayOf(a.startMillis), note = Names.tidy(a.note, HealRules.NOTE_MAX), exercises = HealRules.cleanExercises(a.exercises))
        update { d -> d.copy(activities = d.activities.map { if (it.id == a.id) next else it }) }
        return Logged(next)
    }

    fun deleteActivity(id: String) = update { d -> d.copy(activities = d.activities.filterNot { it.id == id }) }

    fun saveTemplate(name: String, type: ActivityType, minutes: Int, exercises: List<ExerciseLine>): Logged<WorkoutTemplate> {
        val label = Names.tidy(name, HealRules.EXERCISE_NAME_MAX)
        if (label.isEmpty()) return Logged(null, "Give the template a name.")
        if (data.workoutTemplates.size >= HealRules.TEMPLATES_MAX) return Logged(null, "You have ${HealRules.TEMPLATES_MAX} templates. Delete one first.")
        if (data.workoutTemplates.any { it.name.equals(label, ignoreCase = true) }) return Logged(null, "A template with that name exists.")
        val t = WorkoutTemplate(newId(), label, type, minutes.coerceIn(HealRules.ACTIVITY_MIN_MINUTES, HealRules.ACTIVITY_MAX_MINUTES), HealRules.cleanExercises(exercises), nowMillis)
        update { it.copy(workoutTemplates = it.workoutTemplates + t) }
        return Logged(t)
    }

    fun deleteTemplate(id: String) = update { d -> d.copy(workoutTemplates = d.workoutTemplates.filterNot { it.id == id }) }

    fun logDrink(ml: Int, drink: String = "", atMillis: Long = nowMillis): Logged<HydrationEntry> {
        (HealRules.checkHydration(ml) as? Check.Refused)?.let { return Logged(null, it.reason) }
        val draft = HydrationEntry(newId(), atMillis, dayOf(atMillis), ml, Names.tidy(drink, 60))
        val rewards = if (HealRules.participationPays(draft, nowMillis, HealRules.participationPaidOn(data, draft.day))) pay(HealKind.PARTICIPATION, draft.id) else null
        val entry = draft.copy(paid = rewards != null)
        val counted = drankOn(entry.day)
        update { counted(it.copy(hydration = it.hydration + entry)) }
        return Logged(entry, rewards = rewards.orEmpty())
    }

    fun updateDrink(e: HydrationEntry): Logged<HydrationEntry> {
        (HealRules.checkHydration(e.ml) as? Check.Refused)?.let { return Logged(null, it.reason) }
        val old = data.hydration.firstOrNull { it.id == e.id } ?: return Logged(null, "That drink is gone.")
        val next = e.copy(day = dayOf(e.atMillis), drink = Names.tidy(e.drink, 60), paid = old.paid, source = old.source, provenance = old.provenance)
        update { d -> d.copy(hydration = d.hydration.map { if (it.id == e.id) next else it }) }
        return Logged(next)
    }

    fun deleteDrink(id: String) = update { d -> d.copy(hydration = d.hydration.filterNot { it.id == id }) }

    fun logSleep(startMillis: Long, endMillis: Long, note: String = ""): Logged<SleepRecord> {
        (HealRules.checkSleep(startMillis, endMillis) as? Check.Refused)?.let { return Logged(null, it.reason) }
        if (endMillis > nowMillis + HealRules.FUTURE_SLACK_MILLIS) return Logged(null, "That night is not over yet.")
        val record = SleepRecord(newId(), startMillis, endMillis, dayOf(endMillis), Names.tidy(note, HealRules.NOTE_MAX))
        val counted = sleptOn(record.day)
        update { counted(it.copy(sleep = it.sleep + record)) }
        return Logged(record, rewards = kept("sleep", record.id))
    }

    fun updateSleep(r: SleepRecord): Logged<SleepRecord> {
        (HealRules.checkSleep(r.startMillis, r.endMillis) as? Check.Refused)?.let { return Logged(null, it.reason) }
        if (r.endMillis > nowMillis + HealRules.FUTURE_SLACK_MILLIS) return Logged(null, "That night is not over yet.")
        val old = data.sleep.firstOrNull { it.id == r.id } ?: return Logged(null, "That night is gone.")
        val next = r.copy(day = dayOf(r.endMillis), note = Names.tidy(r.note, HealRules.NOTE_MAX), source = old.source, provenance = old.provenance)
        update { d -> d.copy(sleep = d.sleep.map { if (it.id == r.id) next else it }) }
        return Logged(next)
    }

    fun deleteSleep(id: String) = update { d -> d.copy(sleep = d.sleep.filterNot { it.id == id }) }

    fun logMeasurement(type: MeasureType, value: Double, unit: String, label: String = "", atMillis: Long = nowMillis): Logged<Measurement> {
        (HealRules.checkMeasurement(type, value, unit) as? Check.Refused)?.let { return Logged(null, it.reason) }
        val record = Measurement(newId(), type, value, unit, atMillis, dayOf(atMillis), Names.tidy(label, 40))
        update { it.copy(measurements = it.measurements + record) }
        return Logged(record, rewards = kept("measurement", record.id))
    }

    fun updateMeasurement(m: Measurement): Logged<Measurement> {
        (HealRules.checkMeasurement(m.type, m.value, m.unit) as? Check.Refused)?.let { return Logged(null, it.reason) }
        val old = data.measurements.firstOrNull { it.id == m.id } ?: return Logged(null, "That measurement is gone.")
        val next = m.copy(day = dayOf(m.atMillis), label = Names.tidy(m.label, 40), source = old.source, provenance = old.provenance)
        update { d -> d.copy(measurements = d.measurements.map { if (it.id == m.id) next else it }) }
        return Logged(next)
    }

    fun deleteMeasurement(id: String) = update { d -> d.copy(measurements = d.measurements.filterNot { it.id == id }) }

    fun deleteSteps(id: String) = update { d -> d.copy(steps = d.steps.filterNot { it.id == id }) }
    fun deleteVital(id: String) = update { d -> d.copy(vitals = d.vitals.filterNot { it.id == id }) }
    fun markPeriodStart(day: LocalDate) {
        if (day > today || data.periods.any { it.day == day }) return
        update { it.copy(periods = it.periods + PeriodRecord(newId(), day, source = SourceKind.MANUAL)) }
    }

    fun setPeriodDays(day: LocalDate, days: Int?) = update { d ->
        d.copy(periods = d.periods.map { if (it.day == day) it.copy(periodDays = days?.coerceIn(HealRules.PERIOD_DAYS)) else it })
    }

    fun unmarkPeriodStart(day: LocalDate) = update { d -> d.copy(periods = d.periods.filterNot { it.day == day }) }

    fun deletePeriod(id: String) = update { d -> d.copy(periods = d.periods.filterNot { it.id == id }) }

    fun saveSymptom(s: SymptomRecord): Logged<SymptomRecord> {
        val name = Names.tidy(s.name, HealRules.SYMPTOM_NAME_MAX)
        if (name.isBlank()) return Logged(null, "Say what it is.")
        if (s.startMillis > nowMillis) return Logged(null, "The start is still to come.")
        if (s.endMillis != null && s.endMillis!! < s.startMillis) return Logged(null, "The end is before the start.")
        val next = s.copy(id = s.id.ifBlank { newId() }, name = name, day = dayOf(s.startMillis), note = s.note.trim().take(HealRules.NOTE_MAX))
        val counted = recorded(s.id.isBlank())
        update { d -> counted(d.copy(symptoms = d.symptoms.filterNot { it.id == next.id } + next)) }
        return Logged(next)
    }

    fun deleteSymptom(id: String) = update { d -> d.copy(symptoms = d.symptoms.filterNot { it.id == id }) }

    fun saveAppointment(a: Appointment): Logged<Appointment> {
        val name = Names.tidy(a.name, HealRules.SYMPTOM_NAME_MAX)
        if (name.isBlank()) return Logged(null, "Say what the visit is.")
        val next = a.copy(id = a.id.ifBlank { newId() }, name = name, place = Names.tidy(a.place, HealRules.PLACE_MAX), note = a.note.trim().take(HealRules.NOTE_MAX))
        val counted = recorded(a.id.isBlank())
        update { d -> counted(d.copy(appointments = d.appointments.filterNot { it.id == next.id } + next)) }
        return Logged(next)
    }

    fun deleteAppointment(id: String) = update { d -> d.copy(appointments = d.appointments.filterNot { it.id == id }) }

    fun saveHealthNote(n: HealthNote): Logged<HealthNote> {
        val text = n.text.trim().take(HealRules.NOTE_MAX)
        if (text.isBlank()) return Logged(null, "Write something first.")
        val next = n.copy(id = n.id.ifBlank { newId() }, text = text)
        val counted = recorded(n.id.isBlank())
        update { d -> counted(d.copy(healthNotes = d.healthNotes.filterNot { it.id == next.id } + next)) }
        return Logged(next)
    }

    fun deleteHealthNote(id: String) = update { d -> d.copy(healthNotes = d.healthNotes.filterNot { it.id == id }) }

    fun saveFood(f: Food): Logged<Food> {
        val name = Names.tidy(f.name, FoodRules.NAME_MAX)
        if (name.isBlank()) return Logged(null, "Give the food a name.")
        if (f.nutrients.values.values.any { it !in FoodRules.FIGURE }) return Logged(null, "A figure is out of range.")
        if (f.makes !in FoodRules.PORTIONS) return Logged(null, "Say how many servings it makes.")
        val parts = f.parts.filter { p -> p.portions in FoodRules.PORTIONS && data.foods.any { it.id == p.foodId && it.id != f.id } }.take(FoodRules.PARTS_MAX)
        val next = f.copy(
            id = f.id.ifBlank { newId() }, name = name, serving = Names.tidy(f.serving, FoodRules.SERVING_MAX), parts = parts,
            nutrients = if (parts.isEmpty()) f.nutrients else FoodRules.recipeNutrients(data.foods, parts, f.makes),
        )
        update { d -> d.copy(foods = if (d.foods.any { it.id == next.id }) d.foods.map { if (it.id == next.id) next else it } else d.foods + next) }
        return Logged(next)
    }

    fun importFoodTable(foods: List<Food>): Int {
        fun key(f: Food) = f.name.lowercase() to f.serving.lowercase()
        val have = data.foodTable.mapTo(HashSet()) { key(it) }
        val fresh = foods.filter { have.add(key(it)) }.map { it.copy(id = newId()) }
        if (fresh.isNotEmpty()) update { d -> d.copy(foodTable = d.foodTable + fresh) }
        return fresh.size
    }

    fun keepTableFood(id: String): Food? {
        val row = data.foodTable.firstOrNull { it.id == id } ?: return null
        val kept = data.foods.firstOrNull { it.name.equals(row.name, ignoreCase = true) && it.serving.equals(row.serving, ignoreCase = true) }
        return kept ?: saveFood(row.copy(id = "")).record
    }

    fun deleteFood(id: String) = update { d ->
        d.copy(
            foods = d.foods.filterNot { it.id == id },
            savedMeals = d.savedMeals.map { m -> m.copy(parts = m.parts.filterNot { it.foodId == id }) }.filter { it.parts.isNotEmpty() },
        )
    }

    fun saveMealOf(name: String, entries: List<MealEntry>): Logged<SavedMeal> {
        val clean = Names.tidy(name, FoodRules.NAME_MAX)
        if (clean.isBlank()) return Logged(null, "Give the meal a name.")
        val parts = entries.filter { e -> data.foods.any { it.id == e.foodId } }.map { FoodPortion(it.foodId, it.portions) }.take(FoodRules.PARTS_MAX)
        if (parts.isEmpty()) return Logged(null, "Nothing here is a saved food.")
        val next = SavedMeal(newId(), clean, parts)
        update { it.copy(savedMeals = it.savedMeals + next) }
        return Logged(next)
    }

    fun deleteSavedMeal(id: String) = update { d -> d.copy(savedMeals = d.savedMeals.filterNot { it.id == id }) }

    fun logFood(foodId: String, portions: Double, slot: MealSlot, atMillis: Long = nowMillis): Logged<MealEntry> {
        val food = data.foods.firstOrNull { it.id == foodId } ?: return Logged(null, "That food is gone.")
        if (portions !in FoodRules.PORTIONS) return Logged(null, "Say how many portions.")
        return keep(MealEntry(newId(), dayOf(atMillis), atMillis, slot, food.id, food.name, food.serving, portions, food.nutrients))
    }

    fun logAgain(source: MealEntry, slot: MealSlot = source.slot, atMillis: Long = nowMillis): Logged<MealEntry> =
        keep(source.copy(id = newId(), day = dayOf(atMillis), atMillis = atMillis, slot = slot, paid = false))

    fun logSavedMeal(id: String, slot: MealSlot, atMillis: Long = nowMillis): Logged<List<MealEntry>> {
        val meal = data.savedMeals.firstOrNull { it.id == id } ?: return Logged(null, "That meal is gone.")
        val logged = meal.parts.map { logFood(it.foodId, it.portions, slot, atMillis) }
        return Logged(logged.mapNotNull { it.record }, rewards = logged.flatMap { it.rewards })
    }

    fun repeatDay(from: LocalDate, to: LocalDate = today): Logged<List<MealEntry>> {
        val source = FoodRules.onDay(data, from)
        if (source.isEmpty()) return Logged(null, "Nothing was logged that day.")
        val at = if (to == today) nowMillis else noonOf(to)
        val logged = source.map { logAgain(it, atMillis = at) }
        return Logged(logged.mapNotNull { it.record }, rewards = logged.flatMap { it.rewards })
    }

    private fun keep(draft: MealEntry): Logged<MealEntry> {
        val pays = HealRules.participationPays(draft.atMillis, nowMillis, HealRules.participationPaidOn(data, draft.day))
        val rewards = if (pays) pay(HealKind.PARTICIPATION, draft.id) else null
        val entry = draft.copy(paid = rewards != null)
        update { it.copy(meals = it.meals + entry) }
        return Logged(entry, rewards = rewards.orEmpty())
    }

    fun updateMeal(id: String, portions: Double, slot: MealSlot): Logged<MealEntry> {
        val old = data.meals.firstOrNull { it.id == id } ?: return Logged(null, "That entry is gone.")
        if (portions !in FoodRules.PORTIONS) return Logged(null, "Say how many portions.")
        val next = old.copy(portions = portions, slot = slot)
        update { d -> d.copy(meals = d.meals.map { if (it.id == id) next else it }) }
        return Logged(next)
    }

    fun deleteMeal(id: String) = update { d -> d.copy(meals = d.meals.filterNot { it.id == id }) }

    fun setMealLabel(slot: MealSlot, label: String) = settings {
        val clean = Names.tidy(label, FoodRules.LABEL_MAX)
        it.copy(mealLabels = if (clean.isBlank() || clean == slot.label) it.mealLabels - slot else it.mealLabels + (slot to clean))
    }

    fun setFoodTarget(nutrient: Nutrient, value: Double?) = settings {
        it.copy(foodTargets = if (value == null || value !in FoodRules.FIGURE || value == 0.0) it.foodTargets - nutrient else it.foodTargets + (nutrient to value))
    }

    fun deleteReadingDay(group: app.pokeplan.heal.ReadingGroup, day: kotlinx.datetime.LocalDate) = update { d ->
        if (group == app.pokeplan.heal.ReadingGroup.STEPS) d.copy(steps = d.steps.filterNot { it.day == day })
        else d.copy(vitals = d.vitals.filterNot { it.type in group.types && it.day == day })
    }

    fun addGoal(kind: GoalKind, target: Int): HealGoal? {
        if (!HealRules.goalTargetOk(kind, target)) return null
        val goal = HealGoal(newId(), kind, target, today, createdMillis = nowMillis)
        update { it.copy(goals = it.goals + goal) }
        kept("goal", goal.id)
        return goal
    }

    fun setGoalStatus(id: String, status: GoalStatus) =
        update { d -> d.copy(goals = d.goals.map { if (it.id == id) it.copy(status = status) else it }) }

    fun deleteGoal(id: String) = update { d -> d.copy(goals = d.goals.filterNot { it.id == id }) }

    fun addMedication(
        name: String,
        strength: String = "",
        instructions: String = "",
        times: List<LocalTime> = emptyList(),
        startDay: LocalDate = today,
        endDay: LocalDate? = null,
        note: String = "",
        remind: Boolean = false,
        supplyLeft: Int? = null,
        refillAt: Int? = null,
    ): Logged<Medication> {
        if (times.distinct().size > HealRules.MEDICATION_TIMES_MAX) return Logged(null, "A day can have at most ${HealRules.MEDICATION_TIMES_MAX} times.")
        val draft = Medication(
            newId(), name.trim(), Names.tidy(strength, HealRules.MEDICATION_STRENGTH_MAX), Names.tidy(instructions, HealRules.NOTE_MAX),
            times.distinct().sorted().take(HealRules.MEDICATION_TIMES_MAX), startDay, endDay, MedicationStatus.ACTIVE, Names.tidy(note, HealRules.NOTE_MAX),
            remind = remind && times.isNotEmpty(), supplyLeft = supplyLeft, refillAt = refillAt, createdMillis = nowMillis,
        )
        (HealRules.checkMedication(draft) as? Check.Refused)?.let { return Logged(null, it.reason) }
        val counted = recorded()
        update { counted(it.copy(medications = it.medications + draft)) }
        return Logged(draft)
    }

    fun updateMedication(m: Medication): Logged<Medication> {
        val old = data.medications.firstOrNull { it.id == m.id } ?: return Logged(null, "That medication is gone.")
        if (m.times.distinct().size > HealRules.MEDICATION_TIMES_MAX) return Logged(null, "A day can have at most ${HealRules.MEDICATION_TIMES_MAX} times.")
        val next = m.copy(
            name = m.name.trim(), strength = Names.tidy(m.strength, HealRules.MEDICATION_STRENGTH_MAX),
            instructions = Names.tidy(m.instructions, HealRules.NOTE_MAX), note = Names.tidy(m.note, HealRules.NOTE_MAX),
            times = m.times.distinct().sorted().take(HealRules.MEDICATION_TIMES_MAX), remind = m.remind && m.times.isNotEmpty(),
            createdMillis = old.createdMillis,
        )
        (HealRules.checkMedication(next) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { d -> d.copy(medications = d.medications.map { if (it.id == next.id) next else it }) }
        return Logged(next)
    }

    fun setMedicationStatus(id: String, status: MedicationStatus) =
        update { d -> d.copy(medications = d.medications.map { if (it.id == id) it.copy(status = status) else it }) }

    fun setMedicationRemind(id: String, on: Boolean) =
        update { d -> d.copy(medications = d.medications.map { if (it.id == id) it.copy(remind = on && it.times.isNotEmpty()) else it }) }

    fun deleteMedication(id: String) = update { d -> d.copy(medications = d.medications.filterNot { it.id == id }, doses = d.doses.filterNot { it.medicationId == id }) }

    fun logDose(medicationId: String, day: LocalDate, time: LocalTime, status: DoseStatus, atMillis: Long = nowMillis): Logged<MedicationDose> {
        val m = data.medications.firstOrNull { it.id == medicationId } ?: return Logged(null, "That medication is gone.")
        if (data.doses.any { it.medicationId == medicationId && it.day == day && it.time == time }) return Logged(null, "That dose is already logged.")
        val left = m.supplyLeft
        val counted = status == DoseStatus.TAKEN && left != null && left > 0
        val supply = if (counted) left!! - 1 else left
        val dose = MedicationDose(newId(), medicationId, day, time, status, atMillis, countedSupply = counted)
        val tally = recorded()
        update { d ->
            tally(d.copy(
                doses = d.doses + dose,
                medications = d.medications.map { if (it.id == medicationId) it.copy(supplyLeft = supply) else it },
            ))
        }
        return Logged(dose, rewards = kept("dose", dose.id))
    }

    fun deleteDose(id: String) {
        val dose = data.doses.firstOrNull { it.id == id } ?: return
        val giveBack = dose.countedSupply ?: (dose.status == DoseStatus.TAKEN)
        update { d ->
            val medications = if (giveBack) d.medications.map { m ->
                val left = m.supplyLeft
                if (m.id == dose.medicationId && left != null) m.copy(supplyLeft = left + 1) else m
            } else d.medications
            d.copy(doses = d.doses.filterNot { it.id == id }, medications = medications)
        }
    }

    fun refillMedication(id: String, supplyLeft: Int): Logged<Medication> {
        val m = data.medications.firstOrNull { it.id == id } ?: return Logged(null, "That medication is gone.")
        if (supplyLeft !in 0..HealRules.MEDICATION_SUPPLY_MAX) return Logged(null, "That supply looks wrong.")
        val next = m.copy(supplyLeft = supplyLeft)
        update { d -> d.copy(medications = d.medications.map { if (it.id == id) next else it }) }
        return Logged(next)
    }

    private fun settings(change: (HealSettings) -> HealSettings) = update { it.copy(settings = change(it.settings)) }

    fun setFieldResearch(on: Boolean) = settings { it.copy(fieldResearch = on) }


    fun setReminders(on: Boolean) = settings { it.copy(reminders = on) }

    fun setGentleIdeas(on: Boolean) = settings { it.copy(gentleIdeas = on) }

    fun setHydrationTarget(ml: Int?) = settings { it.copy(hydrationTargetMl = ml?.takeIf { v -> v in WATER_TARGET_ML }) }

    fun setShowMeasurementsOnToday(on: Boolean) = settings { it.copy(showMeasurementsOnToday = on) }

    fun setTodayMetric(metric: TodayMetric, on: Boolean) = settings {
        if (metric == TodayMetric.WEIGHT) it.copy(showMeasurementsOnToday = on)
        else it.copy(todayHidden = if (on) it.todayHidden - metric else it.todayHidden + metric)
    }

    fun repeatActivity(source: ActivityRecord? = HealRules.lastActivity(data)): Logged<ActivityRecord> =
        source?.let { logActivity(it.type, it.minutes, distanceMeters = it.distanceMeters, exercises = it.exercises, templateId = it.templateId) } ?: Logged(null, "Nothing to repeat.")

    fun repeatDrink(): Logged<HydrationEntry> =
        HealRules.lastDrink(data)?.let { logDrink(it.ml, it.drink) } ?: Logged(null, "Nothing to repeat.")

    fun repeatWeight(today: LocalDate): Logged<Measurement> =
        HealRules.lastWeightToRepeat(data, today)?.let { logMeasurement(it.type, it.value, it.unit, it.label) } ?: Logged(null, "Nothing to repeat.")

    fun setWeightUnit(unit: String) = settings { it.copy(weightUnit = if (unit == "lb") "lb" else "kg") }

    fun setHydrationReminders(times: List<LocalTime>) = settings { it.copy(hydrationReminders = times.distinct().sorted().take(HealSettings.MAX_REMINDERS)) }

    fun markTutorialSeen() = settings { it.copy(tutorialSeen = true) }

    fun previewImport(read: ProviderRead): HealImportPlan = HealImport.plan(data, read.records, nowMillis)

    fun importFromProvider(read: ProviderRead): HealImportPlan {
        val plan = previewImport(read)
        val before = data
        var added = HealImport.apply(before, plan, nowMillis, ::newId, ::dayOf)
        val known = before.activities.mapTo(HashSet()) { it.id }
        val paidIds = HashSet<String>()
        added.activities.filter { it.id !in known && HealRules.paysLikeManual(it) }.sortedBy { it.startMillis }.forEach { a ->
            if (HealRules.activityPays(a, nowMillis) && pay(HealKind.ACTIVITY, a.id, doneAtMillis = minOf(a.endMillis, nowMillis)) != null) paidIds += a.id
        }
        if (paidIds.isNotEmpty()) added = added.copy(activities = added.activities.map { if (it.id in paidIds) it.copy(paid = true) else it })
        added = payStepsAndImports(added, plan)
        val result = added
        val huawei = read.records.any { it.provider == HealImport.PROVIDER_HUAWEI_SCREEN }
        update { if (read.failed || huawei) result else result.copy(settings = result.settings.copy(healthLastSyncMillis = nowMillis)) }
        val nights = before.sleep.mapTo(HashSet()) { it.id }
        result.sleep.filter { it.id !in nights }.map { it.day }.distinct().sorted().forEach { update(sleptOn(it)) }
        val drinks = before.hydration.mapTo(HashSet()) { it.id }
        result.hydration.filter { it.id !in drinks }.map { it.day }.distinct().forEach { update(drankOn(it)) }
        reachedGoals()
        return plan
    }

    private fun payStepsAndImports(d: HealData, plan: HealImportPlan): HealData {
        var data = d
        val today = dayOf(nowMillis)
        val marks = HashSet(HealRules.pruneMarks(data.settings.paidMarks, today))
        data.steps.firstOrNull { it.day == today }?.let { rec ->
            var paid = maxOf(rec.paidBuckets, HealRules.stepsPaidOn(data, today))
            val reached = HealRules.stepPayments(rec.steps)
            while (paid < reached) {
                if (pay(HealKind.STEPS, rec.id, "${rec.id}:${paid + 1}") == null) break
                paid++
                marks += HealRules.stepMark(today, paid)
            }
            if (paid != rec.paidBuckets) data = data.copy(steps = data.steps.map { if (it.id == rec.id) it.copy(paidBuckets = paid) else it })
        }
        val families = plan.candidates.filter { it.updates == null && HealRules.importCounts(it.record.family, it.record.provider, HealImport.happenedAt(it.record), nowMillis) }
            .map { it.record.family }.distinct().sortedBy { it.ordinal }
        for (family in families) {
            val mark = HealRules.importMark(today, family)
            if (mark in marks) continue
            if (pay(HealKind.IMPORT, newId()) == null) break
            marks += mark
        }
        return if (marks == data.settings.paidMarks) data else data.copy(settings = data.settings.copy(paidMarks = marks))
    }

    fun previewHuawei(seen: HuaweiSeen): HuaweiPreview {
        val read = readHuawei(seen)
        val plan = previewImport(read)
        val report = if (seen.visits.isEmpty() && seen.log.isEmpty()) HuaweiSources.capabilities()
            else HuaweiSources.report(seen, plan.candidates.filter { it.updates == null }.mapTo(HashSet()) { it.record.id }, nowMillis, zone)
        return HuaweiPreview(read, plan, report)
    }

    fun readHuawei(seen: HuaweiSeen): ProviderRead {
        val records = HuaweiRecords.read(seen, nowMillis, zone)
        val from = records.minOfOrNull { (it as? app.pokeplan.heal.Imported.Exercise)?.startMillis ?: (it as? app.pokeplan.heal.Imported.Sleep)?.startMillis ?: (it as? app.pokeplan.heal.Imported.Body)?.atMillis ?: HealImport.happenedAt(it) } ?: nowMillis
        return ProviderRead(records, from, nowMillis)
    }

    fun huaweiKnown(): HuaweiWalk.Known {
        val d = data
        fun huawei(p: app.pokeplan.heal.Provenance?) = p?.provider == HealImport.PROVIDER_HUAWEI_SCREEN
        return HuaweiWalk.Known(
            today = dayOf(nowMillis),
            newestWorkoutStart = d.activities.filter { huawei(it.provenance) }.maxOfOrNull { it.startMillis },
            nightDays = d.sleep.map { dayOf(it.endMillis) }.toSet(),
            newestDay = app.pokeplan.heal.ReadingGroup.entries.mapNotNull { g ->
                val types = when (g) {
                    app.pokeplan.heal.ReadingGroup.HEART -> setOf(app.pokeplan.heal.VitalType.HEART_RATE_LOW, app.pokeplan.heal.VitalType.HEART_RATE_HIGH)
                    app.pokeplan.heal.ReadingGroup.SPO2 -> setOf(app.pokeplan.heal.VitalType.SPO2_LOW, app.pokeplan.heal.VitalType.SPO2_HIGH)
                    app.pokeplan.heal.ReadingGroup.SKIN_TEMPERATURE -> setOf(app.pokeplan.heal.VitalType.SKIN_TEMPERATURE_LOW, app.pokeplan.heal.VitalType.SKIN_TEMPERATURE_HIGH)
                    app.pokeplan.heal.ReadingGroup.SLEEP -> setOf(app.pokeplan.heal.VitalType.SLEEP_LENGTH)
                    else -> g.types.toSet()
                }
                (if (g == app.pokeplan.heal.ReadingGroup.STEPS) d.steps.filter { huawei(it.provenance) }.map { it.day } else d.vitals.filter { it.type in types && huawei(it.provenance) }.map { it.day }).maxOrNull()?.let { g to it }
            }.toMap(),
            newestWeightDay = d.measurements.filter { it.type == app.pokeplan.heal.MeasureType.WEIGHT && huawei(it.provenance) }.maxOfOrNull { it.atMillis }?.let { dayOf(it) },
        )
    }

    fun markHuaweiRead() = settings { it.copy(huaweiLastReadMillis = nowMillis) }

    fun setHuaweiReminder(everyDays: Int?, at: LocalTime) = settings { it.copy(huaweiEveryDays = everyDays?.coerceIn(1, 7), huaweiRemindAt = at) }

    fun setHealthKinds(kinds: Set<HealthKind>) = settings { it.copy(healthKinds = kinds, healthLastSyncMillis = if (kinds.isEmpty()) 0 else it.healthLastSyncMillis) }

    fun importedSources(): List<HealImport.SourceCount> = HealImport.sources(data)

    fun possibleDuplicates(): List<Pair<String, HealKindOf>> = HealImport.flagged(data)

    fun keepBoth(id: String) = update { HealImport.keepBoth(it, id) }

    fun removeImported(provider: String = HealImport.PROVIDER_HEALTH_CONNECT, app: String? = null): Int {
        val before = importedSources().filter { it.provider == provider && (app == null || it.app == app) }.sumOf { it.total }
        update { HealImport.withoutImported(it, provider, app) }
        return before
    }

    fun export(kinds: Set<HealKinds> = HealKinds.entries.toSet()): String = HealExport.json(data, kinds)

    fun erase(kind: HealKinds) = update { HealExport.without(it, kind) }

    fun eraseAll() = update { d -> HealKinds.entries.fold(d) { acc, k -> HealExport.without(acc, k) } }

    fun resetAll() = update { HealData() }

    companion object {
        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

        private fun adoptDrinkGoal(d: HealData): HealData {
            if (d.settings.hydrationTargetMl != null) return d
            val goal = d.goals.firstOrNull { it.kind == GoalKind.DAILY_HYDRATION && it.status == GoalStatus.ACTIVE && it.target in WATER_TARGET_ML } ?: return d
            return d.copy(
                settings = d.settings.copy(hydrationTargetMl = goal.target),
                goals = d.goals.map { if (it.id == goal.id) it.copy(status = GoalStatus.ARCHIVED) else it },
            )
        }

        private val WATER_TARGET_ML = 100..20_000

        internal fun tidy(input: HealData): HealData {
            val d = adoptDrinkGoal(input)
            val s = d.settings
            val reminders = s.hydrationReminders.distinct().sorted().take(HealSettings.MAX_REMINDERS)
            return if (reminders == s.hydrationReminders) d else d.copy(settings = s.copy(hydrationReminders = reminders))
        }
    }
}

object HealExport {
    private val pretty = Json { encodeDefaults = true; prettyPrint = true }

    fun json(data: HealData, kinds: Set<HealKinds>): String {
        val all = HealStore.json.encodeToJsonElement(HealData.serializer(), data) as JsonObject
        val chosen = all.filterKeys { key -> HealKinds.entries.any { k -> key in k.fields && k in kinds } }
        return pretty.encodeToString(JsonObject.serializer(), JsonObject(mapOf("format" to kotlinx.serialization.json.JsonPrimitive("pokelife-heal-export")) + chosen))
    }

    fun without(d: HealData, kind: HealKinds): HealData = when (kind) {
        HealKinds.ACTIVITY -> d.copy(activities = emptyList(), workoutTemplates = emptyList())
        HealKinds.HYDRATION -> d.copy(hydration = emptyList())
        HealKinds.SLEEP -> d.copy(sleep = emptyList())
        HealKinds.MEASUREMENTS -> d.copy(measurements = emptyList())
        HealKinds.GOALS -> d.copy(goals = emptyList())
        HealKinds.STEPS -> d.copy(steps = emptyList())
        HealKinds.VITALS -> d.copy(vitals = emptyList())
        HealKinds.MEDICATIONS -> d.copy(medications = emptyList(), doses = emptyList())
        HealKinds.PERIODS -> d.copy(periods = emptyList())
        HealKinds.SYMPTOMS -> d.copy(symptoms = emptyList())
        HealKinds.APPOINTMENTS -> d.copy(appointments = emptyList())
        HealKinds.NOTES -> d.copy(healthNotes = emptyList())
        HealKinds.FOODS -> d.copy(foods = emptyList(), savedMeals = emptyList(), foodTable = emptyList())
        HealKinds.MEALS -> d.copy(meals = emptyList())
    }

}
