package app.pokeplan.ui

import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.pokemon.lineageStages
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The Evolution box shows the whole line, first form to last, from any member of it. */
class LineageStagesTest {
    private fun id(name: String) = Dex.species.first { it.name == name }.id

    @Test
    fun aThreeStageLineReadsTheSameFromEveryMember() {
        val line = listOf(listOf(id("Fletchling")), listOf(id("Fletchinder")), listOf(id("Talonflame")))
        assertEquals(line, lineageStages(id("Talonflame")))
        assertEquals(line, lineageStages(id("Fletchling")))
        assertEquals(line, lineageStages(id("Fletchinder")))
    }

    @Test
    fun aBranchIsOneStageOfSeveralAndASingleFormIsOneStage() {
        val eevee = lineageStages(id("Eevee"))
        assertEquals(2, eevee.size)
        assertTrue(eevee[1].size >= 8)
        assertEquals(1, lineageStages(id("Tauros")).size)
    }
}
