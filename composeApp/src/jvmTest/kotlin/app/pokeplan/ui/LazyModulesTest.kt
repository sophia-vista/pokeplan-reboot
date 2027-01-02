package app.pokeplan.ui

import app.pokeplan.app.GameStore
import app.pokeplan.app.care.CareStore
import app.pokeplan.app.integrations.IntegrationStore
import app.pokeplan.app.link.LinkStore
import app.pokeplan.app.plan.addAllDayEvent
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.GuardedStorage
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.ui.screens.Module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class LazyModulesTest {
    private val clock = object : Clock { override fun nowMillis() = 1_700_000_000_000L }
    private val opened = mutableListOf<String>()

    private fun model(lazy: Boolean) = GameStore(MemoryStorage(), clock).let { game ->
        game.start("Sophia", 25)
        AppModel(
            game,
            careOpener = { opened += "care"; CareStore(MemoryStorage(), clock, game) },
            lazyModules = lazy,
        )
    }

    @Test
    fun aLazyModelOpensNoModuleStoreUntilOneIsAskedFor() {
        val m = model(lazy = true)
        assertTrue(opened.isEmpty(), "nothing is read while the model is built")
        assertFalse(m.careReady)
        assertFalse(m.homeReady)
    }

    @Test
    fun openingAModuleMakesItReadyOnceAndLeavesTheOthersClosed() = runBlocking {
        val m = model(lazy = true)
        m.openModule(Module.CARE)
        m.openModule(Module.CARE)
        assertTrue(m.careReady)
        assertEquals(listOf("care"), opened, "a store opens once, however often it is asked for")
        assertFalse(m.mintReady)
        assertFalse(m.healReady)
    }

    @Test
    fun openingForHomeOpensWhatHomeReadsButNotMint() = runBlocking {
        val m = model(lazy = true)
        m.openForHome()
        assertTrue(m.homeReady)
        assertFalse(m.mintReady, "MINT opens only on its own screen")
        assertFalse(m.baseReady, "BASE opens for Home only when PLAN holds a task a chore owns")
    }

    @Test
    fun aModelWithoutAStartupScreenOpensEverythingAtOnce() {
        val m = model(lazy = false)
        assertTrue(m.careReady && m.healReady && m.mintReady && m.baseReady && m.linkReady)
    }

    @Test
    fun aLinkThatCannotOpenKeepsWhoWasAtEachEventAndStaysOffTheOtherScreens() = runBlocking {
        val game = GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25) }
        val event = game.addAllDayEvent("Dinner", game.today)
        val links = MemoryStorage()
        IntegrationStore(links).setPeople(event.id, listOf("p1"))
        val sealed = GuardedStorage(MemoryStorage("""{"people":[{"id":"p1","name":"Mina"}]}""")) { false }
        val m = AppModel(
            game, linkOpener = { LinkStore(sealed, clock, game) }, integrationsOpener = { IntegrationStore(links) },
            lazyModules = true, moduleStorage = mapOf(Module.LINK to sealed),
        )
        m.openModule(Module.LINK)
        assertEquals(setOf(Module.LINK), m.lockedModules)
        assertTrue(Module.LINK.name in m.closedModules)
        assertEquals(listOf("p1"), IntegrationStore(links).data.eventPeople.single().personIds)
    }

    @Test
    fun readingAStoreBeforeItIsReadyStillWorks() {
        val m = model(lazy = true)
        assertEquals(m.careData, m.care.data, "the fallback opens the store in place and the model's state follows it")
        assertTrue(m.careReady)
    }
}
