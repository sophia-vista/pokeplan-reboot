package app.pokeplan.heal

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FoodImportTest {
    @Test
    fun onlyDigitsOfAProductLengthAreABarcode() {
        assertEquals("4800016552017", BarcodeRules.clean(" 4800016552017 "))
        assertNull(BarcodeRules.clean("https://example.com"))
        assertNull(BarcodeRules.clean("123"))
    }

    @Test
    fun aLookupWithoutAServingSizeGivesFiguresPerHundredGramsWithSodiumInMilligrams() {
        val body = """{"status":1,"product":{"product_name":"Spread","nutriments":{"energy-kcal_100g":539,"proteins_100g":"6.3","sodium_100g":0.043}}}"""
        val food = assertNotNull(OpenFoodFacts.food(body, "3017624010701"))
        assertEquals("100 g", food.serving)
        assertEquals(539.0, food.nutrients[Nutrient.KCAL])
        assertEquals(6.3, food.nutrients[Nutrient.PROTEIN])
        assertEquals(43.0, food.nutrients[Nutrient.SODIUM])
        assertNull(food.nutrients[Nutrient.FAT])
        assertEquals(FoodSource.OPEN_FOOD_FACTS, food.source)
        assertEquals("3017624010701", food.barcode)
    }

    @Test
    fun aLookupWithAServingSizeScalesToIt() {
        val body = """{"product":{"product_name":"Crackers","serving_size":"1 pack (25 g)","serving_quantity":"25","nutriments":{"energy-kcal_100g":440}}}"""
        val food = assertNotNull(OpenFoodFacts.food(body, "4800016552017"))
        assertEquals("1 pack (25 g)", food.serving)
        assertEquals(110.0, food.nutrients[Nutrient.KCAL])
    }

    @Test
    fun anUnknownProductGivesNothing() {
        assertNull(OpenFoodFacts.food("""{"status":0}""", "000000"))
        assertNull(OpenFoodFacts.food("<html>", "000000"))
    }

    @Test
    fun aTableKeepsQuotedNamesAndLeavesMissingFiguresUnknown() {
        val read = FoodTableCsv.read("name,serving,kcal,protein\n\"Rice, garlic\",1 cup,242,\n,1,5,5\nEgg,,x,6\n") as FoodTableRead.Read
        assertEquals(listOf("Rice, garlic", "Egg"), read.foods.map { it.name })
        assertEquals(1, read.skipped)
        assertNull(read.foods[0].nutrients[Nutrient.PROTEIN])
        assertNull(read.foods[1].nutrients[Nutrient.KCAL])
        assertEquals(FoodSource.TABLE, read.foods[0].source)
    }

    @Test
    fun aSemicolonTableReadsDecimalCommas() {
        val read = FoodTableCsv.read("name;kcal\nEgg;77,5\n") as FoodTableRead.Read
        assertEquals(77.5, read.foods.single().nutrients[Nutrient.KCAL])
    }

    @Test
    fun aTableWithoutNamesOrFiguresIsRefused() {
        assertTrue(FoodTableCsv.read("food,kcal\nEgg,78") is FoodTableRead.Refused)
        assertTrue(FoodTableCsv.read("name,colour\nEgg,white") is FoodTableRead.Refused)
        assertTrue(FoodTableCsv.read("") is FoodTableRead.Refused)
    }

    @Test
    fun theFoodLineCountsOnlyDaysWithEveryFigureKnown() {
        val today = LocalDate(2026, 12, 23)
        fun meal(day: Int, kcal: Double?) = MealEntry(
            "$day$kcal", LocalDate(2026, 12, day), 0, MealSlot.LUNCH, "f", "Food",
            perPortion = Nutrients(kcal?.let { mapOf(Nutrient.KCAL to it) }.orEmpty()),
        )
        val three = listOf(meal(20, 1800.0), meal(21, 1900.0), meal(22, 2000.0), meal(23, 500.0), meal(23, null))
        assertNull(HealInsights.food(HealData(meals = three), today))
        assertEquals(
            "Food averaged 1,900 kcal over the 4 days you logged in the last 7",
            HealInsights.food(HealData(meals = three + meal(19, 1900.0)), today),
        )
    }
}
