package app.pokeplan.ui

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.QuickFillSources
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Quick fill's sources and saving (REP-119, DESIGN_SYSTEM 12D), through the PLAN cards that need no module store. */
class QuickFillSourcesTest {
    private val clock = object : Clock { override fun nowMillis() = 1_700_000_000_000L }
    private fun model() = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25) })

    @Test
    fun anOpenTaskPlannedSoonAsksForAnEstimateAndSavesIt() {
        val m = model()
        val task = assertNotNull(m.store.addTask("Write report", planned = m.store.today))
        val card = QuickFillSources.cards(m, Module.PLAN).single()
        assertEquals("PLAN:${task.id}:estimate", card.id)
        assertNull(QuickFillSources.save(m, card, "30"))
        assertEquals(30, m.data.tasks.single { it.id == task.id }.estimateMinutes)
        assertTrue(QuickFillSources.cards(m, Module.PLAN).isEmpty(), "filled, so no card")
        QuickFillSources.revert(m, card)
        assertNull(m.data.tasks.single { it.id == task.id }.estimateMinutes)
    }

    @Test
    fun aLockedModuleGivesNoCardsAndABadAnswerIsRefused() {
        val m = model()
        val task = assertNotNull(m.store.addTask("Write report", planned = m.store.today))
        val card = QuickFillSources.cards(m, Module.PLAN).single()
        assertEquals("That time is not a number.", QuickFillSources.save(m, card, "soon"))
        m.store.completeTask(task.id)
        assertEquals("That task is done or gone.", QuickFillSources.save(m, card, "15"))
        assertEquals(0, QuickFillSources.counts(m)[Module.MINT] ?: 0, "a module still opening has none")
    }
}
