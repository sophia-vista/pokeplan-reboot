package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals

class BenchTest {
    @Test
    fun aBenchedPokemonLeavesAnIdleTeamAndFinishesATripFirst() {
        val idle = WorldData().assign(1, listOf("a", "b"))!!
        assertEquals(listOf("b"), idle.benched(setOf("a")).team(1)!!.members)
        val out = idle.start(1, "tiny-woods", 0L)!!
        assertEquals(listOf("a", "b"), out.benched(setOf("a")).team(1)!!.members)
        assertEquals(listOf("b"), out.recall(1)!!.benched(setOf("a")).team(1)!!.members)
    }
}
