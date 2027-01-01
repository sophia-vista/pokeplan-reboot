package app.pokeplan.app.base

import app.pokeplan.app.BaseWorld
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.base.BaseData
import app.pokeplan.base.BaseKinds
import app.pokeplan.base.Component
import app.pokeplan.base.CookingContent
import app.pokeplan.base.CookingLibrary
import app.pokeplan.base.CookingTip
import app.pokeplan.base.Framework
import app.pokeplan.base.FrameworkSelection
import app.pokeplan.base.FrameworkSlot
import app.pokeplan.base.PersonalComponent
import app.pokeplan.base.PersonalSubstitution
import app.pokeplan.base.Recipe
import app.pokeplan.base.RecipeLearning
import app.pokeplan.base.RecipeRules
import app.pokeplan.base.CookingStep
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

class CookingStoreTest {
    private val utc = TimeZone.UTC
    private val now = LocalDateTime(2026, 12, 31, 10, 0).toInstant(utc).toEpochMilliseconds()
    private class NoWorld : BaseWorld {
        override fun base(event: BaseEvent): List<Reward>? = null
    }
    private val storage = MemoryStorage()
    private val home = BaseStore(storage, FakeClock(now), NoWorld(), utc, rng = Random(7))

    private fun library() = CookingLibrary(
        frameworks = listOf(
            Framework(
                id = "framework.bowl", title = "Chicken bowl", category = "Mains", summary = "A bowl.",
                slots = listOf(FrameworkSlot("slot.chicken", "Chicken", optionIds = listOf("component.chicken"), defaultOptionIds = listOf("component.chicken"))),
                tipIds = listOf("tip.temp"),
            ),
        ),
        components = listOf(
            Component(
                id = "component.chicken", title = "Pan chicken", ingredients = listOf("150 g chicken"),
                steps = listOf(CookingStep("Cook until 74°C.", tipIds = listOf("tip.temp"), guideIds = listOf("guide.safety"))),
            ),
        ),
        tips = listOf(CookingTip("tip.temp", "Safety limit: cook chicken to 74°C.", safety = true, source = "https://www.fsis.usda.gov/", reviewed = "2026-12-31")),
    )

    @Test fun `older recipe documents and backups open with the new fields empty`() {
        val old = """{"recipes":[{"id":"old","name":"Old soup","ingredients":["1 cup water"],"steps":["Boil."]}]}"""
        val data = BaseStore.json.decodeFromString(BaseData.serializer(), old)
        val r = data.recipes.single()
        assertEquals("Old soup", r.name)
        assertFalse(r.favorite)
        assertEquals("", r.frameworkId)
        assertTrue(r.componentIds.isEmpty() && r.learning.isEmpty())
        assertTrue(data.cookingComponents.isEmpty() && data.cookingSubstitutions.isEmpty() && data.cookingNotes.isEmpty() && data.cookingFavorites.isEmpty())
        assertTrue(RecipeRules.matches(r, app.pokeplan.kit.SearchQuery.of("water")))
    }

    @Test fun `personal cooking data survives reload and travels with the recipe export`() {
        val component = assertNotNull(home.addCookingComponent(PersonalComponent("", " My miso sauce ", slotIds = listOf("slot.chicken"), ingredients = listOf("1 tbsp miso"), steps = listOf("Stir."))).record)
        assertEquals("My miso sauce", component.name)
        val sub = assertNotNull(home.addCookingSubstitution(PersonalSubstitution("", " miso ", use = "in sauce", targetIds = listOf("component.chicken"), alternative = "soy sauce", amount = "use less", changes = "saltier", caution = "taste first")).record)
        home.setCookingNote("framework.bowl", "Add more ginger next time.")
        home.toggleCookingFavorite("framework.bowl")
        val built = assertNotNull(CookingContent.build(library(), "framework.bowl", mapOf("slot.chicken" to FrameworkSelection(listOf("component.chicken")))).recipe)
        val saved = assertNotNull(home.addRecipe(built.copy(learning = built.learning.plus(RecipeLearning("Stir.", tipIds = listOf("tip.temp"))))).record)
        home.toggleRecipeFavorite(saved.id)
        assertNull(home.addCookingComponent(PersonalComponent("", "   ")).record)
        assertNull(home.addCookingSubstitution(PersonalSubstitution("", "miso", alternative = "  ")).record)

        val reopened = BaseStore(storage, FakeClock(now + 1000), NoWorld(), utc, rng = Random(8))
        assertEquals(home.data, reopened.data)
        assertEquals(component.id, reopened.data.cookingComponents.single().id)
        assertEquals(sub.id, reopened.data.cookingSubstitutions.single().id)
        assertEquals("Add more ginger next time.", reopened.data.cookingNotes.single().text)
        assertTrue("framework.bowl" in reopened.data.cookingFavorites)
        val stored = reopened.data.recipes.single()
        assertTrue(stored.favorite)
        assertEquals("framework.bowl", stored.frameworkId)
        assertEquals(listOf("component.chicken"), stored.componentIds)
        assertEquals(listOf("guide.safety"), stored.learning.first().guideIds)

        val export = reopened.export(setOf(BaseKinds.RECIPES))
        assertTrue("\"cookingComponents\"" in export && "My miso sauce" in export)
        assertTrue("\"cookingSubstitutions\"" in export && "soy sauce" in export)
        assertTrue("\"cookingNotes\"" in export && "Add more ginger" in export)
        assertTrue("\"framework.bowl\"" in export)
        assertFalse("\"cookingComponents\"" in reopened.export(setOf(BaseKinds.PLOTS)))

        reopened.erase(BaseKinds.RECIPES)
        assertTrue(reopened.data.recipes.isEmpty() && reopened.data.cookingComponents.isEmpty() && reopened.data.cookingSubstitutions.isEmpty() && reopened.data.cookingNotes.isEmpty() && reopened.data.cookingFavorites.isEmpty())
    }

    @Test fun `built-in content updates never write over saved personal data and recipe edits stay ordinary`() {
        val first = library()
        val draft = assertNotNull(CookingContent.build(first, "framework.bowl", mapOf("slot.chicken" to FrameworkSelection(listOf("component.chicken")))).recipe)
        home.addCookingComponent(PersonalComponent("", "Garlic rice", slotIds = listOf("slot.chicken"), ingredients = listOf("1 cup rice"), steps = listOf("Fry with garlic.")))
        home.setCookingNote("component.chicken", "Pat dry well.")
        val saved = assertNotNull(home.addRecipe(draft).record)
        val before = home.data
        val updatedLibrary = first.copy(
            contentVersion = "next",
            components = first.components.map { it.copy(title = "Renamed chicken", ingredients = listOf("999 g chicken"), steps = listOf(CookingStep("New method."))) },
        )
        assertEquals(listOf("150 g chicken"), saved.ingredients)
        assertEquals("150 g chicken", home.data.recipes.single().ingredients.single())
        assertEquals("Garlic rice", home.data.cookingComponents.single().name)
        assertEquals("Pat dry well.", home.data.cookingNotes.single().text)
        assertEquals(before, home.data)
        val rebuilt = assertNotNull(CookingContent.build(updatedLibrary, "framework.bowl", mapOf("slot.chicken" to FrameworkSelection(listOf("component.chicken")))).recipe)
        assertEquals(listOf("999 g chicken"), rebuilt.ingredients)
        val edited = assertNotNull(home.updateRecipe(saved.copy(name = "My chicken bowl", steps = listOf("Cook until 74°C."))).record)
        assertEquals("My chicken bowl", edited.name)
        assertEquals(1, edited.learning.size)
        val removed = assertNotNull(home.updateRecipe(saved.copy(steps = listOf("Different step."))).record)
        assertTrue(removed.learning.isEmpty())
        assertEquals("framework.bowl", removed.frameworkId)
    }

    @Test fun `deleting a personal component cleans up its links without touching recipes`() {
        val component = assertNotNull(home.addCookingComponent(PersonalComponent("", "My sauce", slotIds = listOf("slot.chicken"))).record)
        home.addCookingSubstitution(PersonalSubstitution("", "mayo", targetIds = listOf(component.id), alternative = "yogurt"))
        home.setCookingNote(component.id, "Try less vinegar.")
        home.toggleCookingFavorite(component.id)
        val recipe = assertNotNull(home.addRecipe(Recipe("", "Saved bowl", frameworkId = "framework.bowl", componentIds = listOf(component.id))).record)
        home.deleteCookingComponent(component.id)
        assertTrue(home.data.cookingComponents.isEmpty())
        assertTrue(home.data.cookingSubstitutions.single().targetIds.isEmpty())
        assertTrue(home.data.cookingNotes.isEmpty() && home.data.cookingFavorites.isEmpty())
        assertEquals(recipe.id, home.data.recipes.single().id)
    }
}
