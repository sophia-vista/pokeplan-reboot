package app.pokeplan.core.pokemon

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormKind
import kotlin.test.Test
import kotlin.test.assertEquals

class TotemFormsTest {
    @Test
    fun everyTotemIsABossFormThatNeverCounts() {
        Dex.forms.filter { "-totem" in it.identifier }.forEach {
            assertEquals(FormKind.ALTERNATE, it.kind, it.identifier)
            assertEquals(FormRoute.BOSS, FormRoutes.route(it), it.identifier)
        }
    }
}
