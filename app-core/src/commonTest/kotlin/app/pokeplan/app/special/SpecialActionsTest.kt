package app.pokeplan.app.special

import app.pokeplan.app.AppData
import app.pokeplan.app.GameStore
import app.pokeplan.app.QuestState
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.reward.PlayerState
import app.pokeplan.core.special.SpecialWay
import app.pokeplan.core.special.SpecialWays
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SpecialActionsTest {
    private val ranked = AppData(onboarded = true, player = PlayerState(trainerPoints = 100_000))

    private fun found(times: Int, module: LifeModule = LifeModule.CARE, from: AppData = ranked): AppData {
        val rng = Random(3)
        var d = from
        repeat(times) { d = SpecialFinds.found(d, module, 1, rng) }
        return d
    }

    @Test
    fun sealsOpenFromEveryModuleAndSealAgain() {
        var d = ranked
        val rng = Random(1)
        LifeModule.entries.forEach { d = SpecialFinds.found(d, it, SpecialWays.SEAL_FINDS, rng) }
        val meeting = d.special.waiting.single { it.way == SpecialWay.RUINS }
        assertEquals(SpecialWays.ruins.first().speciesIds, meeting.speciesIds)
        assertEquals(0, SpecialFinds.sealsOpened(d))
    }

    @Test
    fun aKeyItemComesFromItsOwnModule() {
        val d = found(SpecialWays.KEY_ITEM_FINDS, LifeModule.LINK)
        assertEquals(setOf(SpecialWays.keyItems.single { it.module == LifeModule.LINK }.speciesId), d.special.keys)
    }

    @Test
    fun nothingCountsBeforeTheRankOrWithRewardsOff() {
        val new = AppData(onboarded = true)
        assertEquals(new, found(50, from = new))
        val off = ranked.copy(settings = ranked.settings.copy(rewardsOff = setOf(LifeModule.CARE.id)))
        assertEquals(off, found(50, from = off))
    }

    @Test
    fun aMeetingSettlesOnceAndAnOrdinaryJoinsOnlyWhenMissing() {
        val start = SpecialFinds.add(ranked, SpecialWay.GIFT, listOf(SpecialWays.gifts.first()))
        val twice = SpecialFinds.add(start, SpecialWay.GIFT, listOf(SpecialWays.gifts.first()))
        val s = GameStore(MemoryStorage(GameStore.json.encodeToString(AppData.serializer(), twice)), FakeClock(), rng = Random(5))
        val (first, second) = s.data.special.waiting.map { it.id }
        val species = SpecialWays.gifts.first()
        val joined = assertNotNull(s.meetWaiting(first, species)).joined
        assertNotNull(joined)
        assertNull(s.meetWaiting(first, species))
        val again = assertNotNull(s.meetWaiting(second, species))
        assertEquals(again.shiny, again.joined != null)
        assertEquals(2, s.data.player.met[species])
    }

    @Test
    fun aSetBringsItsMasterOnceForEachRound() {
        val members = SpecialWays.sets.first().members
        val d = SpecialFinds.sets(ranked.copy(player = ranked.player.copy(met = members.associateWith { 1 })))
        assertEquals(1, d.special.waiting.size)
        assertEquals(d, SpecialFinds.sets(d))
    }

    @Test
    fun aSaveWithQuestsStillLoads() {
        val old = ranked.copy(quests = mapOf("azelf" to QuestState(1L)))
        val s = GameStore(MemoryStorage(GameStore.json.encodeToString(AppData.serializer(), old)), FakeClock())
        assertTrue("azelf" in s.data.quests)
    }
}
