package app.pokeplan.ui

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.world.WorldSection
import kotlin.test.Test
import kotlin.test.assertEquals

class RegionGameBarTest {
    @Test
    fun theBarHidesInEveryRegionGameAndNowhereElseInTheWorld() {
        val model = AppModel(GameStore(MemoryStorage(), object : Clock { override fun nowMillis() = 1_760_000_000_000L }))
        model.module = Module.WORLD
        val hidden = (WorldSection.entries + null).filter { model.worldSection = it; hidesBar(model, Tab.MODULES) }
        assertEquals(listOf(WorldSection.UNDERGROUND, WorldSection.SAFARI, WorldSection.AVENUE, WorldSection.MAISON, WorldSection.PELAGO, WorldSection.STADIUM, WorldSection.VILLAGE, WorldSection.ACE, WorldSection.CONTESTS, WorldSection.ATHLON), hidden)
        model.worldSection = WorldSection.ATHLON
        assertEquals(false, hidesBar(model, Tab.HOME))
    }
}
