package app.pokeplan.ui.base

import app.pokeplan.base.LibraryHitKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CookingRecipesStateTest {
    @Test fun `hiding a custom field preserves the choice and reset closes only this framework`() {
        val state = RecipesState(null)
        val id = "burger.patty"
        val choice = app.pokeplan.base.FrameworkSelection(custom = listOf("Mushroom"))
        state.builderSelections = mapOf(id to choice, "bowl.base" to choice)
        state.expandedSlots.add(id)
        state.toggleCustom(id)
        state.toggleCustom(id)
        assertFalse(id in state.customFields)
        assertEquals(choice, state.builderSelections[id])
        state.toggleCustom(id)
        state.resetChoices(setOf(id))
        assertTrue(state.customFields.isEmpty() && state.expandedSlots.isEmpty())
        assertEquals(mapOf("bowl.base" to choice), state.builderSelections)
    }

    @Test fun `an opened search result stays visible and back returns to the search`() {
        val state = RecipesState(null)
        state.section = RecipesSection.EXPLORE
        state.query = "burger sauce"
        state.openRef = LibraryRef(LibraryHitKind.COMPONENT, "component.sauce-classic-burger")
        assertTrue(libraryContentVisible(state))
        state.openRef = null
        assertFalse(libraryContentVisible(state))
        assertEquals("burger sauce", state.query)
    }

    @Test fun `cooking position timer deadline and servings survive opening a guide`() {
        val state = RecipesState(null)
        state.startCooking("r1")
        state.cookIndex = 2
        state.timerDeadline = state.timerDeadline + ("r1:2" to 123_456L)
        state.servingsRecipeId = "r1"
        state.servings = 6
        state.guideOverlayId = "guide.chicken-safety"
        state.guideOverlayId = null
        assertEquals(2, state.cookIndex)
        assertEquals(123_456L, state.timerDeadline["r1:2"])
        assertEquals(6, state.servings)
        assertTrue(state.cooking)
    }
}
