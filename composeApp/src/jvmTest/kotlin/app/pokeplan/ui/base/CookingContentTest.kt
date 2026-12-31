package app.pokeplan.ui.base

import app.pokeplan.base.CookingContent
import app.pokeplan.base.GuideKind
import app.pokeplan.base.LibraryHitKind
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CookingContentTest {
    private val library = CookingContent.decode(File("../assets/cooking/library.json").readText())

    @Test fun `bundled starter content loads with every relationship valid`() {
        assertEquals(emptyList(), CookingContent.validate(library))
        assertTrue(library.contentVersion.isNotBlank())
        assertEquals(LibraryHitKind.FRAMEWORK, CookingContent.search(library, "build a burger").first().kind)
        assertTrue(CookingContent.search(library, "marinate chicken").any { it.id == "guide.marinating-chicken" })
        assertTrue(CookingContent.search(library, "burger sauce").any { it.id == "component.sauce-classic-burger" })
        val calamansi = CookingContent.search(library, "calamansi substitute")
        assertEquals("sub.calamansi", calamansi.first { it.kind == LibraryHitKind.SUBSTITUTION }.id)
        assertTrue(CookingContent.substitutionsFor(library, "component.chicken-soy-calamansi").any { it.id == "sub.calamansi" })
        assertTrue("sub.mayonnaise" in CookingContent.substitutionsFor(library, "component.sauce-classic-burger").map { it.id })
    }

    @Test fun `both starter frameworks produce complete editable drafts`() {
        for (framework in library.frameworks) {
            val selections = framework.slots.associate { it.id to app.pokeplan.base.FrameworkSelection(it.defaultOptionIds, emptyList()) }
            val draft = assertNotNull(CookingContent.build(library, framework.id, selections).recipe)
            assertTrue(draft.ingredients.isNotEmpty(), framework.title)
            assertTrue(draft.steps.isNotEmpty(), framework.title)
            assertTrue(draft.learning.isNotEmpty(), framework.title)
            assertEquals(framework.id, draft.frameworkId)
        }
    }

    @Test fun `safety guidance carries sources review dates and separate limits`() {
        val safety = library.guides.first { it.kind == GuideKind.SAFETY }
        assertTrue(safety.sources.isNotEmpty())
        assertTrue(safety.reviewed.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
        assertTrue(safety.sections.any { it.safetyLimit })
        assertTrue(safety.sources.all { it.url.startsWith("https://") && it.reviewed.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) })
        val marinating = library.guides.first { it.id == "guide.marinating-chicken" }
        assertTrue(marinating.sections.any { it.safetyLimit } && marinating.sections.any { !it.safetyLimit })
        val qualityOnly = library.guides.first { it.id == "guide.flavor-balance" }
        assertTrue(qualityOnly.sections.none { it.safetyLimit })
        val safetyTips = library.tips.filter { it.safety }
        assertTrue(safetyTips.isNotEmpty() && safetyTips.all { it.source.startsWith("https://") && it.reviewed.isNotBlank() && it.guideIds.isNotEmpty() })
    }

    @Test fun `a saved framework recipe does not change when the bundled library updates`() {
        val framework = library.frameworks.first { it.id == "framework.burger" }
        val selections = framework.slots.associate { it.id to app.pokeplan.base.FrameworkSelection(it.defaultOptionIds, emptyList()) }
        val saved = assertNotNull(CookingContent.build(library, framework.id, selections).recipe)
        val updated = library.copy(
            contentVersion = "later",
            frameworks = library.frameworks.map { if (it.id == framework.id) it.copy(title = "New burger framework") else it },
            components = library.components.map { if (it.id == "component.sauce-classic-burger") it.copy(ingredients = listOf("999 cups mayonnaise")) else it },
        )
        val rebuilt = assertNotNull(CookingContent.build(updated, framework.id, selections).recipe)
        assertTrue("1/2 cup mayonnaise" in saved.ingredients)
        assertTrue(saved.ingredients.none { "999 cups" in it })
        assertTrue(rebuilt.ingredients.any { "999 cups" in it })
        assertEquals("Build a burger", saved.name)
    }
}
