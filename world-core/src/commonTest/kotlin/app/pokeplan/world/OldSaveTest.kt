package app.pokeplan.world

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OldSaveTest {
    @Test
    fun aSaveFromBeforeTheLoopsStillLoads() {
        val old = """{"teams":[{"id":101,"members":["a"],"expedition":{"dungeonId":"tiny-woods","startedAt":1,"settledTo":1,"job":"GATHER","rank":2}}],"ribbons":{"COOL":2},"medal":1,"ladderWins":{"kanto-gyms":8}}"""
        val data = Json.decodeFromString(WorldData.serializer(), old)
        assertEquals(GatherStyle.MINE, GatherStyle.of(data.team(101)!!.expedition!!.style))
        assertEquals(1, data.team(101)!!.expedition!!.mastery)
        assertEquals(2, Battling.tier(data, Ladders.kanto) + 1)
        assertTrue(data.honours.isEmpty() && data.offers.isEmpty())
    }
}
