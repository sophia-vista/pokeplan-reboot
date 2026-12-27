package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import kotlin.test.Test
import kotlin.test.assertEquals

class PcViewKeptTest {
    @Test
    fun theViewComesBackWithoutTheSearch() {
        val storage = MemoryStorage()
        val store = GameStore(storage, FakeClock(0L)).also { it.start("A", 25) }
        store.rememberPcView(PcView(sort = PcSort.DEX, shinyOnly = true, search = "pika", box = 2))
        assertEquals(PcView(sort = PcSort.DEX, shinyOnly = true, box = 2), GameStore(storage, FakeClock(0L)).data.settings.pcView)
    }
}
