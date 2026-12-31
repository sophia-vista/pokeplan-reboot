package app.pokeplan.base

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CookingLibraryTest {
    private fun library() = CookingLibrary(
        version = 1,
        contentVersion = "test-1",
        frameworks = listOf(
            Framework(
                id = "framework.burger", title = "Build a burger", category = "Mains", summary = "A flexible burger.",
                keywords = listOf("burger", "sandwich"),
                slots = listOf(
                    FrameworkSlot("slot.bun", "Bun", required = true, defaultOptionIds = listOf("component.bun"), optionIds = listOf("component.bun")),
                    FrameworkSlot("slot.sauce", "Sauce", required = false, defaultOptionIds = listOf("component.sauce"), optionIds = listOf("component.sauce")),
                    FrameworkSlot("slot.topping", "Toppings", required = false, multiple = true, allowCustom = true, optionIds = listOf("component.onion")),
                ),
                tipIds = listOf("tip.toast"), guideIds = listOf("guide.browning"),
            ),
        ),
        components = listOf(
            Component(
                id = "component.bun", title = "Toasted bun", role = "Bun", ingredients = listOf("1 bun"), steps = listOf(CookingStep("Toast the bun.", tipIds = listOf("tip.toast"))),
            ),
            Component(
                id = "component.sauce", title = "Classic burger sauce", role = "Sauce", aliases = listOf("special sauce"),
                keywords = listOf("mayo"), ingredients = listOf("2 tbsp mayonnaise"), steps = listOf(CookingStep("Stir the sauce.")),
                substitutionIds = listOf("sub.mayo"), tipIds = listOf("tip.toast"),
            ),
            Component(id = "component.onion", title = "Onion", role = "Topping", ingredients = listOf("1 onion")),
        ),
        guides = listOf(
            CookingGuide(
                id = "guide.browning", title = "Heat, moisture and browning", kind = GuideKind.FUNDAMENTAL, summary = "Dry food browns.",
                keywords = listOf("marinate chicken"), sections = listOf(GuideSection("Dry", "Pat the food dry.")),
            ),
            CookingGuide(
                id = "guide.marinating", title = "How to marinate chicken", kind = GuideKind.TECHNIQUE, summary = "Keep it cold.",
                sections = listOf(GuideSection("Chill", "Keep chicken in the fridge.", safetyLimit = true)),
                sources = listOf(CookingSource("USDA FSIS", "https://www.fsis.usda.gov/", "2026-12-31")), reviewed = "2026-12-31",
            ),
        ),
        substitutions = listOf(
            Substitution(
                id = "sub.mayo", ingredient = "mayonnaise", targets = listOf("component.sauce"), use = "in burger sauce",
                alternatives = listOf(SubstitutionOption("Greek yogurt", "3/4 amount", "Tangier and thinner", "Do not cook at high heat")),
            ),
            Substitution(
                id = "sub.calamansi", ingredient = "calamansi juice", targets = listOf("component.sauce"), use = "in marinades",
                alternatives = listOf(SubstitutionOption("Rice vinegar", "same amount", "Sharper, less floral")),
            ),
        ),
        tips = listOf(
            CookingTip("tip.toast", "Toast the cut side.", guideIds = listOf("guide.browning")),
            CookingTip("tip.chicken", "Safety limit: cook chicken to 74°C.", safety = true, guideIds = listOf("guide.marinating"), source = "https://www.fsis.usda.gov/", reviewed = "2026-12-31"),
        ),
    )

    @Test fun `bundled model decodes and rejects missing links and unsourced safety limits`() {
        val lib = library()
        assertEquals(emptyList(), CookingContent.validate(lib))
        assertEquals(lib, CookingContent.decode(CookingContent.encode(lib)))
        val broken = lib.copy(
            components = lib.components.map { if (it.id == "component.sauce") it.copy(substitutionIds = listOf("sub.missing")) else it },
            guides = lib.guides.map { if (it.id == "guide.marinating") it.copy(sources = emptyList(), reviewed = "") else it },
        )
        val problems = CookingContent.validate(broken)
        assertTrue(problems.any { "sub.missing" in it })
        assertTrue(problems.any { "no source" in it })
        assertTrue(problems.any { "no review date" in it })
    }

    @Test fun `a framework requires its slots and skips optional ones`() {
        val lib = library()
        val missing = CookingContent.build(lib, "framework.burger", emptyMap())
        assertNull(missing.recipe)
        assertEquals(listOf("slot.bun"), missing.missingSlotIds)
        val stale = CookingContent.build(lib, "framework.burger", mapOf("slot.bun" to FrameworkSelection(listOf("component.removed"))))
        assertNull(stale.recipe)
        assertEquals(listOf("slot.bun"), stale.missingSlotIds)
        val custom = assertNotNull(
            CookingContent.build(lib, "framework.burger", mapOf("slot.bun" to FrameworkSelection(listOf("component.bun"), listOf("Custom bun")))).recipe,
        )
        assertEquals(listOf("Custom bun"), custom.ingredients)
        assertTrue(custom.steps.isEmpty())
        val built = CookingContent.build(lib, "framework.burger", mapOf("slot.bun" to FrameworkSelection(listOf("component.bun"))))
        val recipe = assertNotNull(built.recipe)
        assertEquals(listOf("1 bun"), recipe.ingredients)
        assertEquals(listOf("Toast the bun."), recipe.steps)
        assertEquals(listOf("tip.toast"), recipe.learning.single().tipIds)
        assertFalse(recipe.ingredients.any { "mayonnaise" in it })
    }

    @Test fun `multiple choices and custom entries are copied without inventing quantities or steps`() {
        val lib = library()
        val built = CookingContent.build(
            lib, "framework.burger",
            mapOf(
                "slot.bun" to FrameworkSelection(listOf("component.bun")),
                "slot.sauce" to FrameworkSelection(listOf("component.sauce")),
                "slot.topping" to FrameworkSelection(listOf("component.onion"), listOf("Pickled peppers", " ")),
            ),
        )
        val recipe = assertNotNull(built.recipe)
        assertEquals(listOf("1 bun", "2 tbsp mayonnaise", "1 onion", "Pickled peppers"), recipe.ingredients)
        assertEquals(listOf("Toast the bun.", "Stir the sauce."), recipe.steps)
        assertEquals(listOf("component.bun", "component.sauce", "component.onion"), recipe.componentIds)
        assertEquals("framework.burger", recipe.frameworkId)
        assertEquals(listOf("tip.toast"), recipe.learning.first().tipIds)
        assertTrue(recipe.learning.first().guideIds.isEmpty())
    }

    @Test fun `saved recipe text stays independent of later built-in content`() {
        val old = library()
        val saved = assertNotNull(CookingContent.build(old, "framework.burger", mapOf("slot.bun" to FrameworkSelection(listOf("component.bun")))).recipe)
        val updated = old.copy(
            contentVersion = "test-2",
            components = old.components.map { if (it.id == "component.bun") it.copy(title = "New bun", ingredients = listOf("2 new buns")) else it },
        )
        assertEquals(listOf("1 bun"), saved.ingredients)
        assertEquals("Build a burger", saved.name)
        val fresh = assertNotNull(CookingContent.build(updated, "framework.burger", mapOf("slot.bun" to FrameworkSelection(listOf("component.bun")))).recipe)
        assertEquals(listOf("2 new buns"), fresh.ingredients)
    }

    @Test fun `authored order and assembly override slot order`() {
        val base = library()
        val ordered = base.copy(
            frameworks = base.frameworks.map {
                it.copy(
                    orderSlotIds = listOf("slot.sauce", "slot.bun"),
                    assemblySteps = listOf(CookingStep("Assemble the burger.")),
                )
            },
        )
        val built = CookingContent.build(
            ordered, "framework.burger",
            mapOf("slot.bun" to FrameworkSelection(listOf("component.bun")), "slot.sauce" to FrameworkSelection(listOf("component.sauce"))),
        )
        val recipe = assertNotNull(built.recipe)
        assertEquals(listOf("Stir the sauce.", "Toast the bun.", "Assemble the burger."), recipe.steps)
    }

    @Test fun `duplicate step text gets separate guidance occurrences`() {
        val base = library()
        val repeated = base.copy(
            frameworks = base.frameworks.map {
                it.copy(steps = listOf(CookingStep("Repeat.", tipIds = listOf("tip.toast")), CookingStep("Repeat.", tipIds = listOf("tip.chicken"))))
            },
        )
        val recipe = assertNotNull(CookingContent.build(repeated, "framework.burger", mapOf("slot.bun" to FrameworkSelection(listOf("component.bun")))).recipe)
        assertEquals(listOf(0, 1), recipe.learning.filter { it.step == "Repeat." }.map { it.occurrence })
        assertEquals(listOf("tip.toast"), RecipeRules.learningFor(recipe, 0)?.tipIds)
        assertEquals(listOf("tip.chicken"), RecipeRules.learningFor(recipe, 1)?.tipIds)
    }

    @Test fun `too much combined content is refused instead of silently cut`() {
        val lib = library()
        val huge = PersonalComponent("mine", "Huge topping", slotIds = listOf("slot.topping"), ingredients = (1..(RecipeRules.INGREDIENTS_MAX + 1)).map { "$it g item $it" })
        val built = CookingContent.build(
            lib, "framework.burger",
            mapOf("slot.bun" to FrameworkSelection(listOf("component.bun")), "slot.topping" to FrameworkSelection(listOf("mine"))),
            listOf(huge),
        )
        assertNull(built.recipe)
        assertTrue(built.problems.any { "${RecipeRules.INGREDIENTS_MAX}" in it })
    }

    @Test fun `safety guidance is copied into the saved recipe and kept by tidy`() {
        val base = library()
        val withSafety = base.copy(
            frameworks = base.frameworks.map { it.copy(tipIds = listOf("tip.chicken")) },
            components = base.components.map {
                if (it.id == "component.sauce") it.copy(steps = listOf(CookingStep("Stir the sauce.", tipIds = listOf("tip.chicken")))) else it
            },
        )
        val built = CookingContent.build(
            withSafety, "framework.burger",
            mapOf("slot.bun" to FrameworkSelection(listOf("component.bun")), "slot.sauce" to FrameworkSelection(listOf("component.sauce"))),
        )
        val saved = assertNotNull(built.recipe)
        val cue = assertNotNull(RecipeRules.learningFor(saved, 1))
        assertEquals("Safety limit: cook chicken to 74°C.", cue.safety.single().text)
        assertEquals(cue.safety, RecipeRules.tidy(saved).learning.first { it.step == cue.step && it.occurrence == cue.occurrence }.safety)
        val recipeLevel = base.copy(frameworks = base.frameworks.map { it.copy(tipIds = listOf("tip.chicken")) })
        val top = assertNotNull(CookingContent.build(recipeLevel, "framework.burger", mapOf("slot.bun" to FrameworkSelection(listOf("component.bun")))).recipe)
        assertEquals("Safety limit: cook chicken to 74°C.", top.safety.single().text)
        assertEquals(top.safety, RecipeRules.tidy(top).safety)
    }

    @Test fun `substitutions are scoped to the component that uses them`() {
        val lib = library()
        assertEquals(listOf("sub.mayo", "sub.calamansi"), CookingContent.substitutionsFor(lib, "component.sauce").map { it.id })
        assertTrue(CookingContent.substitutionsFor(lib, "component.bun").isEmpty())
        val personal = PersonalSubstitution("p1", "mayo", "in sauce", targetIds = listOf("component.sauce"), alternative = "yogurt", changes = "tangier")
        assertEquals(listOf("p1"), CookingContent.personalSubstitutionsFor(listOf(personal), "component.sauce").map { it.id })
        assertTrue(CookingContent.personalSubstitutionsFor(listOf(personal), "component.bun").isEmpty())
    }

    @Test fun `local search matches every word across titles aliases ingredients keywords and substitutions`() {
        val lib = library()
        assertTrue(CookingContent.search(lib, "marinate chicken").any { it.id == "guide.marinating" })
        assertTrue(CookingContent.search(lib, "burger sauce").any { it.kind == LibraryHitKind.COMPONENT && it.id == "component.sauce" })
        val subs = CookingContent.search(lib, "calamansi substitute")
        assertEquals(listOf("sub.calamansi"), subs.filter { it.kind == LibraryHitKind.SUBSTITUTION }.map { it.id })
        assertTrue(CookingContent.search(lib, "special sauce").any { it.id == "component.sauce" })
        assertTrue(CookingContent.search(lib, "nonexistent words").isEmpty())
        val recipe = Recipe("r", "Chicken adobo", ingredients = listOf("1 kg chicken", "1/2 cup soy sauce"))
        assertTrue(CookingContent.matches("marinate chicken", recipe.copy(steps = listOf("Marinate chicken for 20 minutes."))))
        assertFalse(CookingContent.matches("burger sauce", recipe))
        val data = BaseData(cookingComponents = listOf(PersonalComponent("p1", "My garlic sauce", ingredients = listOf("garlic", "mayo"))))
        assertTrue(CookingContent.searchPersonal(data, "garlic sauce").any { it.id == "p1" })
    }

    @Test fun `editing a recipe keeps cues only for steps still present`() {
        val r = Recipe(
            "r", "R", steps = listOf("Cook."),
            learning = listOf(RecipeLearning("Cook.", tipIds = listOf("tip.chicken"), guideIds = listOf("guide")), RecipeLearning("Gone.", tipIds = listOf("tip.toast"))),
        )
        val tidied = RecipeRules.tidy(r)
        assertEquals(listOf("Cook."), tidied.learning.map { it.step })
        assertEquals(listOf("tip.chicken"), tidied.learning.single().tipIds)
    }

    @Test fun `duplicate step editing keeps cues tied to their own occurrence`() {
        val r = Recipe(
            "r", "R", steps = listOf("Repeat.", "Repeat."),
            learning = listOf(
                RecipeLearning("Repeat.", 0, tipIds = listOf("tip.toast")),
                RecipeLearning("Repeat.", 1, tipIds = listOf("tip.chicken")),
            ),
        )
        assertEquals(listOf("tip.toast"), RecipeRules.learningFor(r, 0)?.tipIds)
        assertEquals(listOf("tip.chicken"), RecipeRules.learningFor(r, 1)?.tipIds)
    }

    @Test fun `personal content is validated and tidied`() {
        val c = CookingPersonalRules.tidyComponent(PersonalComponent("", "  Miso mayo  ", slotIds = listOf("slot.sauce", " ", "slot.sauce"), ingredients = listOf(" 1 tbsp miso ", ""), steps = listOf(" Stir. ")))
        assertEquals("Miso mayo", c.name)
        assertEquals(listOf("slot.sauce"), c.slotIds)
        assertEquals(listOf("1 tbsp miso"), c.ingredients)
        assertEquals(listOf("Stir."), c.steps)
        assertNotNull(CookingPersonalRules.checkComponent(c) as? app.pokeplan.kit.Check.Ok)
        assertNull(CookingPersonalRules.checkComponent(c.copy(name = " ")) as? app.pokeplan.kit.Check.Ok)
        assertNull(CookingPersonalRules.checkSubstitution(PersonalSubstitution("", " ", alternative = "yogurt")) as? app.pokeplan.kit.Check.Ok)
        assertNull(CookingPersonalRules.checkSubstitution(PersonalSubstitution("", "mayo", alternative = " ")) as? app.pokeplan.kit.Check.Ok)
    }
}
