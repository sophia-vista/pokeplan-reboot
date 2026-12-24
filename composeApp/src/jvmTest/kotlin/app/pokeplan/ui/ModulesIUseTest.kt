package app.pokeplan.ui

import app.pokeplan.app.plan.addTask
import app.pokeplan.app.GameStore
import app.pokeplan.app.ModulesInUse
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.integrations.AgendaEntry
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.focusAction
import app.pokeplan.ui.screens.hiddenAfter
import app.pokeplan.ui.screens.homeToday
import app.pokeplan.ui.screens.jumpTargets
import app.pokeplan.ui.screens.uses
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ModulesIUseTest {
    private val clock = object : Clock { override fun nowMillis() = 1_700_000_000_000L }
    private fun model() = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25) })

    @Test
    fun aHiddenModuleLeavesTheSearchWithItsSectionsPlanIncluded() {
        val m = model()
        assertTrue(Module.entries.all { m.uses(it) }, "every module shows on a new save")
        m.store.changeSettings { it.copy(hiddenModules = setOf(Module.MINT.name, Module.PLAN.name)) }
        assertFalse(m.uses(Module.MINT))
        assertFalse(m.uses(Module.PLAN))
        val targets = jumpTargets(m, focus = true)
        assertFalse(targets.any { it.area == "Mint" || (it.area == "Module" && it.title == "Mint") }, "Mint and its sections are not offered")
        assertFalse(targets.any { it.area == "Plan" || (it.area == "Module" && it.title == "Plan") }, "Plan and its sections are not offered")
        assertTrue(targets.any { it.area == "Module" && it.title == "Heal" })
    }

    @Test
    fun theLastModuleStaysOn() {
        val allButOne = Module.entries.map { it.name }.toSet() - Module.HEAL.name
        assertEquals(allButOne, hiddenAfter(allButOne, Module.HEAL, use = false))
        assertEquals(allButOne - Module.PLAN.name, hiddenAfter(allButOne, Module.PLAN, use = true))
        assertEquals(setOf(Module.PLAN.name), hiddenAfter(emptySet(), Module.PLAN, use = false))
    }

    @Test
    fun aSaveWithEveryModuleHiddenShowsThemAll() {
        val m = model()
        m.store.changeSettings { it.copy(hiddenModules = Module.entries.map { e -> e.name }.toSet()) }
        assertTrue(Module.entries.all { m.uses(it) })
    }

    @Test
    fun aHiddenPlanLeavesTodayWithoutTasks() {
        val m = model()
        val task = m.store.addTask("Reply to mail", planned = m.store.today)
        assertTrue(homeToday(m, emptyList()).any { it.id == task.id })
        m.store.changeSettings { it.copy(hiddenModules = setOf(Module.PLAN.name)) }
        val event = AgendaEntry("PLAN", "Meeting", null, null, "event")
        assertTrue(homeToday(m, listOf(event)).none { it.module == Module.PLAN.name })
    }

    @Test
    fun theSharedModuleNamesMatchTheModules() {
        assertEquals(Module.entries.map { it.name }, ModulesInUse.names)
    }

    @Test
    fun aHiddenPlanOffersNoFocusSession() {
        val m = model()
        assertEquals("Start a focus session", m.focusAction()?.first)
        m.store.changeSettings { it.copy(hiddenModules = setOf(Module.PLAN.name)) }
        assertNull(m.focusAction())
    }
}
