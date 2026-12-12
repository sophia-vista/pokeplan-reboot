package app.pokeplan.ui

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.jumpTargets
import app.pokeplan.ui.screens.uses
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** "Modules I use" (owner, 12 December 2026, review question 9A). */
class ModulesIUseTest {
    private val clock = object : Clock { override fun nowMillis() = 1_700_000_000_000L }
    private fun model() = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25) })

    @Test
    fun aHiddenModuleLeavesTheSearchWithItsSectionsAndPlanAlwaysStays() {
        val m = model()
        assertTrue(Module.entries.all { m.uses(it) }, "every module shows on a new save")
        m.store.changeSettings { it.copy(hiddenModules = setOf(Module.MINT.name, Module.PLAN.name)) }
        assertFalse(m.uses(Module.MINT))
        assertTrue(m.uses(Module.PLAN), "Plan cannot be hidden")
        val targets = jumpTargets(m, focus = true)
        assertFalse(targets.any { it.area == "Mint" || (it.area == "Module" && it.title == "Mint") }, "Mint and its sections are not offered")
        assertTrue(targets.any { it.area == "Module" && it.title == "Heal" })
        assertTrue(targets.any { it.area == "Plan" })
    }
}
