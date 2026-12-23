package app.pokeplan.app.base

import app.pokeplan.app.BaseWorld
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.base.BaseKinds
import app.pokeplan.base.BaseRules
import app.pokeplan.base.HitKind
import app.pokeplan.base.Recipe
import app.pokeplan.base.RecipeRules
import app.pokeplan.core.reward.BaseEvent
import app.pokeplan.core.reward.Reward
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BaseRecipesTest {
    private val utc = TimeZone.UTC
    private val now = LocalDateTime(2026, 11, 30, 10, 0).toInstant(utc).toEpochMilliseconds()

    private class Counting : BaseWorld {
        var events = 0
        override fun base(event: BaseEvent): List<Reward>? { events++; return null }
    }

    private val storage = MemoryStorage()
    private val world = Counting()
    private val home = BaseStore(storage, FakeClock(now), world, utc, rng = Random(3))

    private fun soup() = Recipe("", " Lentil soup ", category = "Dinner", source = "https://example.com/soup/", servings = 4, cookMinutes = 40, ingredients = listOf("1 cup lentils", "2 carrots", "salt"), steps = listOf("Simmer."))

    private class Photos : app.pokeplan.app.platform.RecipePhotos {
        val kept = mutableMapOf("p1" to byteArrayOf(1, 2, 3), "gone" to byteArrayOf(4))
        override fun pick(done: (String?, String?) -> Unit) = done(null, null)
        override fun bytes(id: String) = kept[id]
        override fun sweep(keep: Set<String>) { kept.keys.retainAll(keep) }
        override fun eraseAll() = kept.clear()
    }

    @Test
    fun aRecipePhotoIsKeptExportedAndErasedWithTheRecipes() {
        val photos = Photos()
        home.photos = photos
        val r = assertNotNull(home.addRecipe(soup()).record)
        home.setRecipePhoto(r.id, "p1")
        home.updateRecipe(home.data.recipes.single().copy(name = "Soup"))
        assertEquals("p1", home.data.recipes.single().photo)
        home.sweepPhotos()
        assertEquals(setOf("p1"), photos.kept.keys)
        assertTrue("\"recipePhotos\"" in home.export())
        assertTrue("\"recipePhotos\"" !in home.export(setOf(app.pokeplan.base.BaseKinds.CHORES)))
        home.erase(app.pokeplan.base.BaseKinds.RECIPES)
        assertTrue(photos.kept.isEmpty())
    }

    @Test
    fun aRecipeIsSavedWithItsOwnIdAndTimeAndKeptWithinTheLimits() {
        val r = assertNotNull(home.addRecipe(soup().copy(id = "forged", createdMillis = 1)).record)
        assertEquals("Lentil soup", r.name)
        assertTrue(r.id.isNotEmpty() && r.id != "forged")
        assertEquals(now, r.createdMillis)
        assertEquals(r, home.data.recipes.single())
        assertNull(home.addRecipe(Recipe("", "   ")).record)
        assertEquals("Keep the name under 80 letters.", home.addRecipe(Recipe("", "x".repeat(81))).refused)
        assertNotNull(home.addRecipe(Recipe("", "Name only")).record, "a name is all it needs")
        assertNull(home.addRecipe(Recipe("", "Bad link", source = "ftp://example.com/x")).record)
        assertEquals(2, home.data.recipes.size)
    }

    @Test
    fun theBookHasALimit() {
        repeat(RecipeRules.RECIPES_MAX) { home.addRecipe(Recipe("", "r$it")) }
        assertEquals(RecipeRules.RECIPES_MAX, home.data.recipes.size)
        assertEquals("The recipe book is full (${RecipeRules.RECIPES_MAX}).", home.addRecipe(Recipe("", "one more")).refused)
    }

    @Test
    fun editingKeepsWhenItWasMadeAndDeletingRemovesIt() {
        val r = home.addRecipe(soup()).record!!
        val later = BaseStore(storage, FakeClock(now + 5_000), world, utc, rng = Random(4))
        val saved = later.updateRecipe(r.copy(name = "Red lentil soup", servings = 6, createdMillis = 0)).record!!
        assertEquals("Red lentil soup", saved.name)
        assertEquals(6, saved.servings)
        assertEquals(now, saved.createdMillis)
        assertEquals(now + 5_000, saved.updatedMillis)
        assertNull(later.updateRecipe(r.copy(name = " ")).record)
        assertEquals("That recipe is gone.", later.updateRecipe(r.copy(id = "none")).refused)
        later.deleteRecipe(r.id)
        assertTrue(later.data.recipes.isEmpty())
    }

    @Test
    fun theSamePageIsFoundByItsLink() {
        val r = home.addRecipe(soup()).record!!
        assertEquals(r.id, home.recipeFromLink("https://EXAMPLE.com/soup#top")?.id)
        assertNull(home.recipeFromLink("https://example.com/other"))
    }

    @Test
    fun ingredientsGoToShoppingOnceAndMatchNoSupply() {
        val r = home.addRecipe(soup()).record!!
        assertEquals(3, home.addToShopping(r.ingredients))
        assertEquals(listOf("1 cup lentils", "2 carrots", "salt"), home.data.restock.map { it.name })
        assertTrue(home.data.restock.all { it.supplyId == null })
        assertEquals(0, home.addToShopping(listOf("2  CARROTS", "Salt")), "already on the list")
        assertEquals(1, home.addToShopping(listOf("2 carrots", "4 onions")))
        assertEquals(4, home.data.restock.size)
    }

    @Test
    fun aLowSupplyOnTheListCountsAsAlreadyThere() {
        home.addSupply("Milk", quantityMilli = 0, lowMilli = 1000)
        assertEquals(1, home.addToShopping(listOf("Milk", "Eggs")))
        assertEquals(listOf("Eggs"), home.data.restock.map { it.name })
    }

    @Test
    fun aRecipeIsFoundBySearchAndExportsAndErasesAlone() {
        home.addRecipe(soup())
        home.addRecipe(Recipe("", "Pancakes", ingredients = listOf("flour")))
        assertEquals(listOf(HitKind.RECIPE), home.search("carrots").map { it.kind })
        assertEquals(listOf("Pancakes"), home.search("flour").map { it.title })
        assertTrue(home.export(setOf(BaseKinds.RECIPES)).contains("Lentil soup"))
        assertFalse(home.export(setOf(BaseKinds.PLOTS)).contains("Lentil soup"))
        home.addToShopping(listOf("eggs"))
        val again = BaseStore(storage, FakeClock(now), world, utc, rng = Random(5))
        assertEquals(2, again.data.recipes.size)
        again.erase(BaseKinds.RECIPES)
        assertTrue(again.data.recipes.isEmpty())
        assertEquals(1, again.data.restock.size, "shopping lines already made stay")
        assertTrue(BaseKinds.entries.contains(BaseKinds.RECIPES))
    }

    @Test
    fun aRecipeNeverPaysOrTellsWorld() {
        val r = home.addRecipe(soup()).record!!
        home.updateRecipe(r.copy(servings = 2))
        home.addToShopping(r.ingredients)
        home.deleteRecipe(r.id)
        assertEquals(0, world.events)
        assertEquals(BaseRules.TITLE_MAX, RecipeRules.NAME_MAX)
    }
}
