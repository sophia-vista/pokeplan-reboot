package app.pokeplan.base

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecipeImportTest {
    private fun page(ld: String, head: String = "") = """<!doctype html><html><head><title>Site &amp; Co</title>$head
        <script type="application/ld+json">$ld</script></head><body>hello</body></html>"""

    private fun found(html: String): ImportedRecipe = (RecipeImport.parse(html) as PageRecipe.Found).recipe

    @Test fun `a recipe object is read in full`() {
        val r = found(
            page(
                """{"@context":"https://schema.org","@type":"Recipe","name":"Lentil &amp; Carrot Soup","description":"A <b>warm</b> bowl.",
                "recipeCategory":["Dinner","Soup"],"recipeYield":["4","4 servings"],"prepTime":"PT15M","cookTime":"PT1H","totalTime":"PT1H15M",
                "image":["https://example.com/a.jpg"],
                "recipeIngredient":["1 cup red lentils","2 carrots, diced","1&frac12; tsp cumin"],
                "recipeInstructions":[{"@type":"HowToStep","text":"Rinse the lentils."},{"@type":"HowToStep","text":"Simmer for 30 minutes."}]}""",
            ),
        )
        assertEquals("Lentil & Carrot Soup", r.name)
        assertEquals("Dinner", r.category)
        assertEquals(4, r.servings)
        assertEquals(15, r.prepMinutes)
        assertEquals(60, r.cookMinutes)
        assertEquals(listOf("1 cup red lentils", "2 carrots, diced", "1½ tsp cumin"), r.ingredients)
        assertEquals(listOf("Rinse the lentils.", "Simmer for 30 minutes."), r.steps)
        assertEquals("A warm bowl.", r.note)
        assertEquals("https://example.com/a.jpg", r.imageUrl)
    }

    @Test fun `a recipe inside a graph or a list is found, whatever else the page declares`() {
        val graph = """{"@context":"https://schema.org","@graph":[{"@type":"WebSite","name":"Site"},{"@type":["Recipe","NewsArticle"],"name":"Pancakes","recipeIngredient":["1 egg"]}]}"""
        assertEquals("Pancakes", found(page(graph)).name)
        val list = """[{"@type":"BreadcrumbList"},{"@type":"http://schema.org/Recipe","name":"Soup","recipeIngredient":["water"]}]"""
        assertEquals("Soup", found(page(list)).name)
        val nested = """{"@type":"WebPage","mainEntity":{"@type":"Recipe","name":"Bread","recipeIngredient":["flour"]}}"""
        assertEquals("Bread", found(page(nested)).name)
    }

    @Test fun `the block with ingredients wins over an empty one`() {
        val html = """<script type='application/ld+json'>{"@type":"Recipe","name":"Teaser"}</script>
            <script type="application/ld+json">{"@type":"Recipe","name":"Full","recipeIngredient":["a"]}</script>"""
        assertEquals("Full", found(html).name)
    }

    @Test fun `instructions may be text, lines, paragraphs or sections`() {
        fun steps(instructions: String) = found(page("""{"@type":"Recipe","name":"x","recipeInstructions":$instructions}""")).steps
        assertEquals(listOf("Mix well. Bake it."), steps("\"Mix well. Bake it.\""))
        assertEquals(listOf("Mix.", "Bake."), steps("\"Mix.\\nBake.\""))
        assertEquals(listOf("Mix.", "Bake."), steps("\"<p>Mix.</p><p>Bake.</p>\""))
        assertEquals(listOf("Mix.", "Bake."), steps("\"&lt;p&gt;Mix.&lt;/p&gt;&lt;p&gt;Bake.&lt;/p&gt;\""))
        assertEquals(listOf("Mix.", "Bake."), steps("""["Mix.","Bake."]"""))
        assertEquals(
            listOf("Mix.", "Bake."),
            steps("""[{"@type":"HowToSection","name":"Dough","itemListElement":[{"@type":"HowToStep","text":"Mix."}]},{"@type":"HowToSection","name":"Oven","itemListElement":[{"@type":"HowToStep","name":"Bake."}]}]"""),
        )
    }

    @Test fun `times, yield and picture are read from the ways pages write them`() {
        val r = found(page("""{"@type":"Recipe","name":"x","totalTime":"PT45M","recipeYield":"Makes 12 cookies","image":{"@type":"ImageObject","url":"https://example.com/i.png"}}"""))
        assertNull(r.prepMinutes)
        assertEquals(45, r.cookMinutes)
        assertEquals(12, r.servings)
        assertEquals("https://example.com/i.png", r.imageUrl)
        val day = found(page("""{"@type":"Recipe","name":"x","prepTime":"P1DT2H","cookTime":"PT90S","recipeYield":1000,"image":"javascript:alert(1)"}"""))
        assertNull(day.prepMinutes, "more than a day is not kept")
        assertNull(day.cookMinutes)
        assertNull(day.servings)
        assertEquals("", day.imageUrl)
    }

    @Test fun `a page with no recipe is not guessed at and offers its title`() {
        val none = RecipeImport.parse(page("""{"@type":"Article","name":"News"}""", """<meta property="og:title" content="Lentil Soup | Site">"""))
        assertEquals(PageRecipe.None("Lentil Soup | Site"), none)
        assertEquals(PageRecipe.None("Site & Co"), RecipeImport.parse(page("""{"@type":"Article"}""")))
        assertEquals(PageRecipe.None(null), RecipeImport.parse("<html><body>nothing</body></html>"))
        assertIs<PageRecipe.None>(RecipeImport.parse(page("{ this is not json")))
    }

    @Test fun `a recipe without a name takes the page title`() {
        assertEquals("Site & Co", found(page("""{"@type":"Recipe","recipeIngredient":["a"]}""")).name)
    }

    @Test fun `text is cleaned of tags and entities`() {
        assertEquals("Tom & Jerry's \"stew\" – 5°", RecipeImport.clean("<i>Tom</i> &amp; Jerry&#39;s &quot;stew&quot;&nbsp;&ndash; 5&deg;"))
        assertEquals("a b", RecipeImport.clean("a \n\t  b"))
        assertEquals("😀", RecipeImport.clean("&#x1F600;"))
        assertEquals("&bogus; &#0;", RecipeImport.clean("&bogus; &#0;"))
    }

    @Test fun `an imported recipe is saved within the limits and keeps its link`() {
        val saved = found(page("""{"@type":"Recipe","name":"Soup","recipeIngredient":["a"]}""")).toRecipe("id1", "https://example.com/soup", 5)
        assertEquals("id1", saved.id)
        assertEquals("https://example.com/soup", saved.source)
        assertEquals(5, saved.createdMillis)
        assertTrue(saved.ingredients == listOf("a"))
    }
}
