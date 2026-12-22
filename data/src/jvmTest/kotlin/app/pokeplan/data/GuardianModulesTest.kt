package app.pokeplan.data

import app.pokeplan.core.pokemon.Guardians
import kotlin.test.Test
import kotlin.test.assertEquals

class GuardianModulesTest {
    @Test
    fun theStoredSlotOrderIsGuardiansModuleOrder() {
        assertEquals(Guardians.MODULES, PokemonTables.GUARDIAN_MODULES)
    }
}
