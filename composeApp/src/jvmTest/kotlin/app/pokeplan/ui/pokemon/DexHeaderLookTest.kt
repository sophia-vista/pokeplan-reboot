package app.pokeplan.ui.pokemon

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.core.dex.Dex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DexHeaderLookTest {
    private val clock = object : Clock { override fun nowMillis() = 1_700_000_000_000L }

    @Test
    fun theHeaderWearsTheBuddysLookElseAnyOwnedOne() {
        val store = GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25) }
        val form = Dex.defaultForm(201)
        val base = store.data.player.pokemon.first().copy(speciesId = 201, formIdentifier = form.identifier, isShiny = false)
        val plain = base.copy(id = "plain", cosmeticForm = null)
        val b = base.copy(id = "b", cosmeticForm = "b")
        val owned = listOf(plain, b)
        assertEquals("201-b", dexHeaderLook(owned, null, 201, form.id, false))
        assertEquals("201-b", dexHeaderLook(owned, "b", 201, form.id, false))
        assertNull(dexHeaderLook(owned, "plain", 201, form.id, false))
        assertNull(dexHeaderLook(owned, null, 201, form.id, true))
        assertNull(dexHeaderLook(owned, null, 25, Dex.defaultForm(25).id, false))
    }
}
