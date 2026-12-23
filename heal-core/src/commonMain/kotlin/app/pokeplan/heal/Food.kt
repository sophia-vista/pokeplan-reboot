package app.pokeplan.heal

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

enum class Nutrient(val label: String, val unit: String) {
    KCAL("Energy", "kcal"), PROTEIN("Protein", "g"), CARBS("Carbohydrate", "g"), FAT("Fat", "g"),
    FIBRE("Fibre", "g"), SUGAR("Sugar", "g"), SODIUM("Sodium", "mg"),
}

@Serializable
data class Nutrients(val values: Map<Nutrient, Double> = emptyMap()) {
    operator fun get(n: Nutrient): Double? = values[n]
    fun times(portions: Double): Nutrients = Nutrients(values.mapValues { it.value * portions })
}

data class NutrientTotal(val known: Nutrients, val incomplete: Set<Nutrient>)

@Serializable
data class FoodPortion(val foodId: String, val portions: Double)

@Serializable
enum class FoodSource(val label: String) { TYPED("typed by you"), OPEN_FOOD_FACTS("Open Food Facts"), TABLE("your food table") }

@Serializable
data class Food(
    val id: String,
    val name: String,
    val serving: String = "",
    val nutrients: Nutrients = Nutrients(),
    val parts: List<FoodPortion> = emptyList(),
    val makes: Double = 1.0,
    val barcode: String? = null,
    val source: FoodSource = FoodSource.TYPED,
)

@Serializable
data class SavedMeal(val id: String, val name: String, val parts: List<FoodPortion>)

@Serializable
enum class MealSlot(val label: String) { BREAKFAST("Breakfast"), LUNCH("Lunch"), DINNER("Dinner"), SNACKS("Snacks") }

@Serializable
data class MealEntry(
    val id: String,
    val day: LocalDate,
    val atMillis: Long,
    val slot: MealSlot,
    val foodId: String,
    val name: String,
    val serving: String = "",
    val portions: Double = 1.0,
    val perPortion: Nutrients = Nutrients(),
    val paid: Boolean = false,
) {
    val total: Nutrients get() = perPortion.times(portions)
}

object FoodRules {
    const val NAME_MAX = 80
    const val SERVING_MAX = 40
    const val PARTS_MAX = 30
    const val LABEL_MAX = 20
    val PORTIONS = 0.01..100.0
    val FIGURE = 0.0..100_000.0

    fun slotLabel(settings: HealSettings, slot: MealSlot): String = settings.mealLabels[slot]?.takeIf { it.isNotBlank() } ?: slot.label

    fun slotAt(hour: Int): MealSlot = when (hour) {
        in 4..10 -> MealSlot.BREAKFAST
        in 11..14 -> MealSlot.LUNCH
        in 17..21 -> MealSlot.DINNER
        else -> MealSlot.SNACKS
    }

    fun total(items: List<Nutrients>): NutrientTotal {
        val known = Nutrient.entries.mapNotNull { n -> items.mapNotNull { it[n] }.takeIf { it.isNotEmpty() }?.let { n to it.sum() } }.toMap()
        val incomplete = Nutrient.entries.filter { n -> items.any { it[n] == null } }.toSet()
        return NutrientTotal(Nutrients(known), incomplete)
    }

    fun onDay(data: HealData, day: LocalDate): List<MealEntry> = data.meals.filter { it.day == day }.sortedWith(compareBy({ it.slot }, { it.atMillis }))

    fun recipeNutrients(foods: List<Food>, parts: List<FoodPortion>, makes: Double): Nutrients {
        val items = parts.map { p -> foods.firstOrNull { it.id == p.foodId }?.nutrients?.times(p.portions) ?: Nutrients() }
        val total = total(items)
        return Nutrients(total.known.values.filterKeys { it !in total.incomplete }.mapValues { it.value / makes })
    }

    fun recent(data: HealData, limit: Int = 30): List<MealEntry> =
        data.meals.sortedByDescending { it.atMillis }.distinctBy { it.foodId }.take(limit)
}
