package app.pokeplan.base

import app.pokeplan.kit.Check
import app.pokeplan.kit.SearchQuery
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecipesTest {
    private fun scale(line: String, from: Int, to: Int) = RecipeRules.scaleLine(line, from, to)

    @Test fun `a whole number, a decimal and a fraction scale by the ratio of servings`() {
        assertEquals("4 eggs", scale("2 eggs", 2, 4))
        assertEquals("3 cups flour", scale("1.5 cups flour", 2, 4))
        assertEquals("1 cup milk", scale("1/2 cup milk", 2, 4))
        assertEquals("1/4 tsp salt", scale("1/2 tsp salt", 4, 2))
        assertEquals("3 cups rice", scale("1,5 cups rice", 2, 4))
    }

    @Test fun `a mixed number and a unicode fraction scale`() {
        assertEquals("3 cups sugar", scale("1 1/2 cups sugar", 2, 4))
        assertEquals("2 1/4 cups oats", scale("1 1/2 cups oats", 4, 6))
        assertEquals("1 tbsp oil", scale("½ tbsp oil", 2, 4))
        assertEquals("3 cups stock", scale("1½ cups stock", 2, 4))
        assertEquals("1/3 cup honey", scale("⅔ cup honey", 4, 2))
    }

    @Test fun `a range scales both ends and keeps its separator`() {
        assertEquals("4-6 cloves garlic", scale("2-3 cloves garlic", 2, 4))
        assertEquals("4 to 6 eggs", scale("2 to 3 eggs", 2, 4))
        assertEquals("1 – 2 cups", scale("½ – 1 cups", 2, 4))
    }

    @Test fun `only the leading quantity changes and units are kept`() {
        assertEquals("400g flour", scale("200g flour", 2, 4))
        assertEquals("6 (14 oz) cans tomatoes", scale("3 (14 oz) cans tomatoes", 2, 4))
        assertEquals("salt to taste", scale("salt to taste", 2, 4))
        assertEquals("add 2 eggs", scale("add 2 eggs", 2, 4))
        assertEquals("  4 eggs", scale("  2 eggs", 2, 4))
    }

    @Test fun `a quantity that is part of a measure or a thousands figure is left alone`() {
        assertEquals("1-inch piece ginger", scale("1-inch piece ginger", 2, 4))
        assertEquals("2% milk", scale("2% milk", 2, 4))
        assertEquals("1,000 g flour", scale("1,000 g flour", 2, 4))
        assertEquals("3 kg beef", scale("1.500 kg beef", 2, 4))
        assertEquals("4 tomatoes", scale("2 tomatoes", 2, 4))
    }

    @Test fun `no servings or equal servings leave every line as written`() {
        assertEquals("2 eggs", RecipeRules.scaleLine("2 eggs", null, 4))
        assertEquals("2 eggs", RecipeRules.scaleLine("2 eggs", 2, null))
        assertEquals("2 eggs", RecipeRules.scaleLine("2 eggs", 4, 4))
        assertEquals("2 eggs", RecipeRules.scaleLine("2 eggs", 0, 4))
        assertEquals("1/0 cup", RecipeRules.scaleLine("1/0 cup", 2, 4))
    }

    @Test fun `quantities are said the way a kitchen says them`() {
        assertEquals("2", RecipeRules.formatQuantity(2.0))
        assertEquals("2", RecipeRules.formatQuantity(1.995))
        assertEquals("1/3", RecipeRules.formatQuantity(1.0 / 3))
        assertEquals("1 2/3", RecipeRules.formatQuantity(1.0 + 2.0 / 3))
        assertEquals("3/8", RecipeRules.formatQuantity(0.375))
        assertEquals("2.35", RecipeRules.formatQuantity(2.35))
        assertEquals("2400", RecipeRules.formatQuantity(2400.2))
    }

    @Test fun `a recipe scales every ingredient line`() {
        val r = Recipe("r", "Pancakes", servings = 2, ingredients = listOf("100 g flour", "2 eggs", "pinch of salt"))
        assertEquals(listOf("200 g flour", "4 eggs", "pinch of salt"), RecipeRules.scaled(r, 4))
        assertEquals(r.ingredients, RecipeRules.scaled(r.copy(servings = null), 4))
    }

    @Test fun `links are http or https with a host and no name or password`() {
        assertIs<Check.Ok>(RecipeRules.checkLink("https://example.com/recipe/1"))
        assertIs<Check.Ok>(RecipeRules.checkLink("http://example.com:8080/r?id=2#top"))
        for (bad in listOf("", "example.com/recipe", "ftp://example.com/r", "https://user:pw@example.com/r", "https:///r", "https://exa mple.com", "javascript:alert(1)", "https://" + "a".repeat(RecipeRules.LINK_MAX)))
            assertIs<Check.Refused>(RecipeRules.checkLink(bad), bad.take(40))
    }

    @Test fun `the first address in shared text is found without sentence punctuation`() {
        assertEquals("https://example.com/r/1", RecipeRules.findLink("Best soup ever https://example.com/r/1"))
        assertEquals("https://example.com/r/1", RecipeRules.findLink("see (https://example.com/r/1)."))
        assertEquals("http://a.example/x?y=1", RecipeRules.findLink("http://a.example/x?y=1, then https://b.example"))
        assertNull(RecipeRules.findLink("no link here"))
    }

    @Test fun `the same page is the same link ignoring a slash, a fragment and the host's case`() {
        val book = listOf(Recipe("a", "Soup", source = "https://Example.com/soup/"), Recipe("b", "Hand written"))
        assertEquals("a", RecipeRules.findBySource(book, "https://example.com/soup#ingredients")?.id)
        assertEquals("a", RecipeRules.findBySource(book, "https://EXAMPLE.com/soup")?.id)
        assertNull(RecipeRules.findBySource(book, "https://example.com/soup?page=2"))
        assertNull(RecipeRules.findBySource(book, "https://example.org/soup"))
        assertEquals("example.com", RecipeRules.site("https://www.example.com/soup"))
    }

    @Test fun `a recipe is saved within its limits`() {
        val r = RecipeRules.tidy(
            Recipe(
                "r", "  Soup  ", category = " Dinner ", source = " https://example.com/s ", servings = 0, prepMinutes = 5000, cookMinutes = 30,
                ingredients = listOf(" 2 leeks ", "", "x".repeat(300)) + List(150) { "item $it" }, steps = listOf("", " Cook. "), imageUrl = "not a link",
            ),
        )
        assertEquals("Soup", r.name)
        assertEquals("Dinner", r.category)
        assertEquals("https://example.com/s", r.source)
        assertNull(r.servings)
        assertNull(r.prepMinutes)
        assertEquals(30, r.cookMinutes)
        assertEquals("2 leeks", r.ingredients.first())
        assertEquals(RecipeRules.INGREDIENT_MAX, r.ingredients[1].length)
        assertEquals(RecipeRules.INGREDIENTS_MAX, r.ingredients.size)
        assertEquals(listOf("Cook."), r.steps)
        assertEquals("", r.imageUrl)
        assertIs<Check.Refused>(RecipeRules.check(r.copy(name = " ")))
        assertIs<Check.Refused>(RecipeRules.check(r.copy(source = "ftp://x.example/s")))
        assertIs<Check.Ok>(RecipeRules.check(r.copy(source = "")))
    }

    @Test fun `text areas become one line each`() {
        assertEquals(listOf("a", "b"), RecipeRules.ingredientLines(" a \n\n  b\n"))
        assertEquals(RecipeRules.STEPS_MAX, RecipeRules.stepLines((1..300).joinToString("\n") { "step $it" }).size)
    }

    @Test fun `search finds a recipe by name, category, ingredient, note and site`() {
        val r = Recipe("r", "Lentil soup", category = "Dinner", source = "https://www.kitchen.example/x", ingredients = listOf("1 cup red lentils", "2 carrots"), note = "freezes well")
        fun hit(q: String) = RecipeRules.matches(r, SearchQuery.of(q))
        assertTrue(hit("lentil") && hit("dinner") && hit("carrots") && hit("freezes") && hit("kitchen.example"))
        assertTrue(!hit("pasta") && !hit(""))
        assertEquals(listOf(HitKind.RECIPE), BaseRules.search(BaseData(recipes = listOf(r)), "carrot").map { it.kind })
    }

    @Test fun `a row says servings, time and site`() {
        assertEquals("serves 4, 45 min, kitchen.example", RecipeRules.detail(Recipe("r", "x", source = "https://kitchen.example/a", servings = 4, prepMinutes = 15, cookMinutes = 30)))
        assertEquals("1 h 30 min", RecipeRules.minutesLabel(90))
        assertEquals("2 h", RecipeRules.minutesLabel(120))
        assertEquals("", RecipeRules.detail(Recipe("r", "x")))
    }

    @Test fun `categories are listed once whatever their case`() {
        val book = listOf(Recipe("1", "a", category = "Dinner"), Recipe("2", "b", category = "dinner"), Recipe("3", "c", category = "Baking"), Recipe("4", "d"))
        assertEquals(listOf("Baking", "Dinner"), RecipeRules.categories(book))
    }

    @Test fun `shopping skips lines already on the list and repeats`() {
        val existing = listOf("2 eggs", "Flour")
        val lines = listOf("2  EGGS", "1 cup flour", "1 cup flour", "Flour", "  ", "x".repeat(200))
        val added = RecipeRules.newShoppingLines(lines, existing)
        assertEquals(listOf("1 cup flour", "x".repeat(BaseRules.TITLE_MAX)), added)
    }

    private fun kept(name: String, quantity: Long? = 1000, low: Long? = null, unit: String = "", archived: Boolean = false) =
        Supply(name, name, quantityMilli = quantity, lowMilli = low, unit = unit, archived = archived)

    private fun note(line: String, vararg supplies: Supply): String? = RecipeRules.inStock(line, supplies.toList())?.let(RecipeRules::stockNote)

    @Test
    fun anIngredientIsInStockWhenItsNameIsTheSameFood() {
        assertEquals("In Stock: 12 cloves", note("8 cloves garlic, minced", kept("Garlic", 12_000, unit = "cloves")))
        assertEquals("In Stock: 1 bottle", note("1/2 cup soy sauce", kept("Soy sauce", unit = "bottle")))
        assertEquals("In Stock: 1", note("2 large eggs (beaten)", kept("egg")))
        assertEquals("In Stock: 1", note("3 bay leaves", kept("Bay leaf")))
        assertEquals("In Stock: 1", note("4 tomatoes", kept("Tomato")))
        assertEquals("In Stock: 1", note("1 pinch of salt", kept("Salt")))
        assertEquals("In Stock: 1", note("salt to taste", kept("Salt")))
    }

    @Test
    fun aLookAlikeIsNeverTakenForTheIngredient() {
        assertNull(note("2 tbsp sesame oil", kept("Oil")))
        assertNull(note("1 tbsp rice vinegar", kept("Rice"), kept("Vinegar")))
        assertNull(note("1 eggplant", kept("Egg")))
        assertNull(note("salt and pepper", kept("Salt")))
        assertNull(note("2 cups", kept("Cups of tea")))
    }

    @Test
    fun onlyACountedSupplyThatIsNotLowIsEnough() {
        fun enough(vararg s: Supply) = RecipeRules.inStock("1 kg rice", s.toList())?.enough
        assertEquals(true, enough(kept("Rice", 5000, low = 1000)))
        assertEquals(false, enough(kept("Rice", 1000, low = 1000)))
        assertEquals("In Stock, but low", note("1 kg rice", kept("Rice", 1000, low = 1000)))
        assertEquals(false, enough(kept("Rice", null)))
        assertEquals("In Stock, not counted", note("1 kg rice", kept("Rice", null)))
        assertNull(enough(kept("Rice", 0)))
        assertNull(enough(kept("Rice", archived = true)))
        assertEquals(true, enough(kept("Rice", null), kept("rice", 2000)), "the counted one decides")
    }
}
