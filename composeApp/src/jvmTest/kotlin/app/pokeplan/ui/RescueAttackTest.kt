package app.pokeplan.ui

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormKind
import app.pokeplan.ui.world.attackMove
import kotlinx.coroutines.runBlocking
import kotlin.test.Test

class RescueAttackTest {
    @Test
    fun everyFormAHelperCanShowCanAttack() = runBlocking {
        val forms = Dex.forms.filter { it.kind == FormKind.MEGA || it.kind == FormKind.GMAX || it.kind == FormKind.REGIONAL }
        forms.forEach { attackMove(it.id) }
    }
}
