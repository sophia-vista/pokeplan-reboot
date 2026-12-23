package app.pokeplan.heal

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.math.roundToLong

object BarcodeRules {
    private val DIGITS = 6..14

    fun clean(code: String): String? = code.trim().takeIf { c -> c.length in DIGITS && c.all { it in '0'..'9' } }
}

object OpenFoodFacts {
    fun address(barcode: String): String =
        "https://world.openfoodfacts.org/api/v2/product/$barcode.json?fields=product_name,brands,serving_size,serving_quantity,nutriments"

    private val KEYS = mapOf(
        Nutrient.KCAL to "energy-kcal_100g",
        Nutrient.PROTEIN to "proteins_100g",
        Nutrient.CARBS to "carbohydrates_100g",
        Nutrient.FAT to "fat_100g",
        Nutrient.FIBRE to "fiber_100g",
        Nutrient.SUGAR to "sugars_100g",
        Nutrient.SODIUM to "sodium_100g",
    )

    fun food(body: String, barcode: String): Food? {
        val root = runCatching { Json.parseToJsonElement(body) as? JsonObject }.getOrNull() ?: return null
        val product = root["product"] as? JsonObject ?: return null
        fun JsonObject.text(key: String): String = (this[key] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
        val name = product.text("product_name").ifBlank { product.text("brands") }.take(FoodRules.NAME_MAX)
        if (name.isBlank()) return null
        val grams = product.text("serving_quantity").toDoubleOrNull()?.takeIf { it > 0 }
        val size = product.text("serving_size")
        val perServing = grams != null && size.isNotBlank()
        val factor = if (perServing) grams!! / 100.0 else 1.0
        val values = (product["nutriments"] as? JsonObject).let { n ->
            KEYS.mapNotNull { (nutrient, key) ->
                val per100 = n?.text(key)?.toDoubleOrNull() ?: return@mapNotNull null
                val scaled = per100 * factor * if (nutrient == Nutrient.SODIUM) 1000.0 else 1.0
                if (scaled in FoodRules.FIGURE) nutrient to (scaled * 10).roundToLong() / 10.0 else null
            }.toMap()
        }
        return Food(
            id = "", name = name, serving = if (perServing) size.take(FoodRules.SERVING_MAX) else "100 g",
            nutrients = Nutrients(values), barcode = barcode, source = FoodSource.OPEN_FOOD_FACTS,
        )
    }
}

sealed interface FoodTableRead {
    data class Read(val foods: List<Food>, val skipped: Int) : FoodTableRead

    data class Refused(val why: String) : FoodTableRead
}

object FoodTableCsv {
    const val MAX_FOODS = 5_000

    private val COLUMNS = mapOf(
        "kcal" to Nutrient.KCAL, "protein" to Nutrient.PROTEIN, "carbs" to Nutrient.CARBS, "fat" to Nutrient.FAT,
        "fibre" to Nutrient.FIBRE, "sugar" to Nutrient.SUGAR, "sodium" to Nutrient.SODIUM,
    )

    fun read(text: String): FoodTableRead {
        val lines = text.removePrefix("\uFEFF").lineSequence().filter { it.isNotBlank() }.toList()
        if (lines.isEmpty()) return FoodTableRead.Refused("That file is empty.")
        val separator = if (';' in lines[0] && ',' !in lines[0]) ';' else ','
        val head = cells(lines[0], separator).map { it.trim().lowercase() }
        val nameAt = head.indexOf("name")
        if (nameAt < 0) return FoodTableRead.Refused("The first line needs a column called name.")
        val servingAt = head.indexOf("serving")
        val figures = COLUMNS.mapNotNull { (column, nutrient) -> head.indexOf(column).takeIf { it >= 0 }?.let { nutrient to it } }
        if (figures.isEmpty()) return FoodTableRead.Refused("No figure column. Use kcal, protein, carbs, fat, fibre, sugar or sodium.")
        var skipped = 0
        val foods = ArrayList<Food>()
        for (line in lines.drop(1)) {
            val row = cells(line, separator)
            val name = row.getOrNull(nameAt)?.trim().orEmpty().take(FoodRules.NAME_MAX)
            if (name.isBlank() || foods.size >= MAX_FOODS) { skipped++; continue }
            val values = figures.mapNotNull { (nutrient, at) ->
                val raw = row.getOrNull(at)?.trim().orEmpty()
                val value = (if (separator == ';') raw.replace(',', '.') else raw).toDoubleOrNull()
                value?.takeIf { it in FoodRules.FIGURE }?.let { nutrient to it }
            }.toMap()
            val serving = row.getOrNull(servingAt)?.trim().orEmpty().take(FoodRules.SERVING_MAX)
            foods += Food("", name, serving, Nutrients(values), source = FoodSource.TABLE)
        }
        return if (foods.isEmpty()) FoodTableRead.Refused("No food was found in that file.") else FoodTableRead.Read(foods, skipped)
    }

    internal fun cells(line: String, separator: Char): List<String> {
        val out = ArrayList<String>()
        val cell = StringBuilder()
        var quoted = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                quoted && c == '"' && line.getOrNull(i + 1) == '"' -> { cell.append('"'); i++ }
                c == '"' && (quoted || cell.isEmpty()) -> quoted = !quoted
                c == separator && !quoted -> { out += cell.toString(); cell.clear() }
                else -> cell.append(c)
            }
            i++
        }
        out += cell.toString()
        return out
    }
}
