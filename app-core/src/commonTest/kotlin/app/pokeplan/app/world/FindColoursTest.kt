package app.pokeplan.app.world

import app.pokeplan.app.AppData
import app.pokeplan.core.reward.PlayerState
import app.pokeplan.world.Find
import app.pokeplan.world.WorldData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FindColoursTest {
    private val caterpie = 10
    private val start = AppData(player = PlayerState(metSeeded = true))
    private val found = List(12) { Find(if (it % 3 == 0) 19 else caterpie, "tiny-woods", it + 1, 1_000L * it) }

    private fun settle(data: AppData, finds: List<Find>): AppData =
        FindColours.stamp(data, data.copy(world = data.world.copy(finds = data.world.finds + finds)))

    @Test
    fun oneLateSettleEqualsManySmallOnes() {
        val late = settle(start, found)
        val often = found.fold(start) { data, find -> settle(data, listOf(find)) }
        assertEquals(often.world.finds, late.world.finds)
    }

    @Test
    fun aWaitingFindCountsForTheNextOne() {
        val chances = settle(start, List(2) { Find(caterpie, "tiny-woods", it + 1, 5_000L) }).world.finds.map { it.shinyChance!! }
        if (!settle(start, listOf(Find(caterpie, "tiny-woods", 1, 5_000L))).world.finds.single().shiny) assertTrue(chances[1] > chances[0])
    }
}
