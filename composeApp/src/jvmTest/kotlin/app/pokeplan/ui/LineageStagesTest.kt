package app.pokeplan.ui

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.EvolutionRules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LineageStagesTest {
    private fun form(identifier: String) = Dex.form(identifier)!!

    private fun line(identifier: String) = EvolutionRules.line(form(identifier)).map { stage -> stage.map { it.identifier } }

    @Test
    fun aThreeStageLineReadsTheSameFromEveryMember() {
        val expected = listOf(listOf("fletchling"), listOf("fletchinder"), listOf("talonflame"))
        expected.flatten().forEach { assertEquals(expected, line(it)) }
    }

    @Test
    fun aBranchIsOneStageOfSeveralAndASingleFormIsOneStage() {
        val eevee = line("eevee")
        assertEquals(2, eevee.size)
        assertTrue(eevee[1].size >= 8)
        assertEquals(1, line("tauros").size)
    }

    @Test
    fun aRegionalFormShowsOnlyItsOwnLine() {
        val alola = listOf(listOf("meowth-alola"), listOf("persian-alola"))
        assertEquals(alola, line("meowth-alola"))
        assertEquals(alola, line("persian-alola"))
        assertEquals(listOf(listOf("meowth"), listOf("persian")), line("meowth"))
        assertEquals(listOf(listOf("meowth-galar"), listOf("perrserker")), line("perrserker"))
    }
}
