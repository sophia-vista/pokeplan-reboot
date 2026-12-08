package app.pokeplan.ui

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.integrations.RecordRef
import app.pokeplan.ui.integrations.jump
import app.pokeplan.ui.integrations.openRecord
import app.pokeplan.ui.mint.MintSection
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.PlanSection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Back after a jump to a record returns to where the jump started, once (REP-127). */
class RecordReturnTest {
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }
    private fun model() = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25); it.markRewardsSeen() })

    private fun toBill(m: AppModel, from: RecordRef? = null) = jump(m, from) { m.open(Place.MINT, false); m.mintSection = MintSection.PLANS }

    @Test fun aJumpFromHomeSwitchesTheTabAndBackReturnsToHomeWithModulesAsItWas() {
        val m = model().also { it.currentTab = Tab.HOME; it.module = Module.PLAN; it.planSection = PlanSection.CALENDAR }
        toBill(m)
        assertEquals(Tab.MODULES, m.tabRequest, "a tap on Home arrives in the module")
        assertEquals(Module.MINT, m.module)
        var own = false
        m.tabRequest = null
        m.backOr { own = true }
        assertTrue(!own, "Back does not run the screen's own Back")
        assertEquals(Tab.HOME, m.tabRequest)
        assertEquals(Module.PLAN, m.module); assertEquals(PlanSection.CALENDAR, m.planSection); assertNull(m.mintSection, "the Modules tab is as it was")
        assertNull(m.recordReturn)
    }

    @Test fun theReturnIsUsedOnce() {
        val m = model(); toBill(m)
        m.backOr {}
        var own = false
        m.backOr { own = true }
        assertTrue(own)
    }

    @Test fun movingOnInTheModuleLapsesTheReturn() {
        val m = model(); toBill(m)
        m.mintSection = MintSection.ACCOUNTS
        var own = false
        m.backOr { own = true }
        assertTrue(own, "after the player went elsewhere, Back is the screen's own")
    }

    @Test fun anyOtherNavigationClearsTheReturn() {
        val m = model(); toBill(m)
        m.open(Place.CARE, false)
        assertNull(m.recordReturn)
    }

    @Test fun aJumpFromARecordReopensThatRecord() {
        val m = model().also { it.currentTab = Tab.MODULES }
        toBill(m, from = RecordRef(RecordRef.MEMORY, "m1"))
        assertNotNull(m.recordReturn)
        m.backOr {}
        assertEquals(Module.LINK, m.module, "Back from the bill opens the memory it came from")
        assertEquals(Tab.MODULES, m.tabRequest)
    }

    @Test fun openRecordRemembersWhereItStarted() {
        val m = model().also { it.currentTab = Tab.HOME }
        openRecord(m, RecordRef(RecordRef.BILL, "b1"))
        assertEquals(Tab.MODULES, m.tabRequest)
        assertEquals(Tab.HOME, m.recordReturn?.tab)
    }
}
