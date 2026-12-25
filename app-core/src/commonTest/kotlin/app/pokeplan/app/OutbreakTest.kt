package app.pokeplan.app

import app.pokeplan.app.heal.HealStore
import app.pokeplan.app.link.LinkStore
import app.pokeplan.app.plan.addTask
import app.pokeplan.app.plan.completeTask
import app.pokeplan.app.plan.undoCompletion
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.reward.BaseEvent
import app.pokeplan.core.reward.BaseKind
import app.pokeplan.core.reward.CareEvent
import app.pokeplan.core.reward.CareKind
import app.pokeplan.core.reward.RewardEngine
import app.pokeplan.heal.ActivityType
import app.pokeplan.heal.GoalKind
import app.pokeplan.plan.Rank
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class OutbreakTest {

    private val utc = TimeZone.UTC
    private val start = LocalDateTime(2026, 11, 4, 18, 0).toInstant(utc).toEpochMilliseconds()
    private val day = 86_400_000L

    private class Setup(val game: GameStore, val clock: FakeClock)

    private fun setup(): Setup {
        val clock = FakeClock(start)
        return Setup(GameStore(MemoryStorage(), clock, utc, Random(7)).also { it.start("Sophia", 25) }, clock)
    }

    private fun Setup.waiting(module: LifeModule) = game.data.outbreaks.filter { it.module == module }

    private fun Setup.upkeep(schedule: String, record: String = "r-$schedule") =
        game.base(BaseEvent("home:maintenance_completed:$schedule:2026-11-04", BaseKind.MAINTENANCE, clock.millis, record))

    @Test
    fun theWeeklyRhythmOpensOneOutbreakAWeek() {
        val s = setup()
        s.game.care(CareEvent(CareKind.ROUTINE, s.clock.millis))
        assertTrue(s.game.data.outbreaks.isEmpty())
        s.game.care(CareEvent(CareKind.WEEKLY_RHYTHM, s.clock.millis))
        s.game.care(CareEvent(CareKind.WEEKLY_RHYTHM, s.clock.millis))
        val outbreak = s.waiting(LifeModule.CARE).single()
        assertEquals(RewardEngine.OUTBREAK_OPTIONS, outbreak.options.size)
        s.clock.millis += 7 * day
        s.game.care(CareEvent(CareKind.WEEKLY_RHYTHM, s.clock.millis))
        assertEquals(2, s.waiting(LifeModule.CARE).size)
    }

    @Test
    fun upkeepOpensOneForEachOccurrenceAndOneADayForLooseJobs() {
        val s = setup()
        s.game.base(BaseEvent("home:chore_completed:c:1", BaseKind.CHORE, s.clock.millis, "e"))
        assertTrue(s.game.data.outbreaks.isEmpty())
        s.upkeep("filter")
        s.upkeep("filter")
        assertEquals(1, s.waiting(LifeModule.BASE).size)
        s.game.base(BaseEvent("home:maintenance_completed:one", BaseKind.MAINTENANCE, s.clock.millis, "one"))
        s.game.base(BaseEvent("home:maintenance_completed:two", BaseKind.MAINTENANCE, s.clock.millis, "two"))
        assertEquals(2, s.waiting(LifeModule.BASE).size)
    }

    @Test
    fun fiveWaitAndASixthIsNeverMadeNorDropsOne() {
        val s = setup()
        repeat(5) { s.upkeep("s$it") }
        val first = s.waiting(LifeModule.BASE).map { it.id }
        s.upkeep("s5")
        assertEquals(first, s.waiting(LifeModule.BASE).map { it.id })
        s.game.care(CareEvent(CareKind.WEEKLY_RHYTHM, s.clock.millis))
        assertEquals(1, s.waiting(LifeModule.CARE).size)
        assertNotNull(s.game.claimOutbreak(first[0], s.waiting(LifeModule.BASE)[0].options[0].speciesId))
        s.upkeep("s5")
        assertEquals(first.drop(1), s.waiting(LifeModule.BASE).map { it.id })
    }

    @Test
    fun aClaimedOutbreakJoinsItsModulesParty() {
        val s = setup()
        s.upkeep("filter")
        val outbreak = s.waiting(LifeModule.BASE).single()
        val rewards = assertNotNull(s.game.claimOutbreak(outbreak.id, outbreak.options[1].speciesId))
        assertTrue(rewards.isNotEmpty())
        assertTrue(s.game.data.player.pokemon.any { it.partyId == LifeModule.BASE.partyId && it.speciesId == outbreak.options[1].speciesId })
        assertTrue(s.game.data.outbreaks.isEmpty())
    }

    @Test
    fun rewardsOffOpensNothing() {
        val s = setup()
        s.game.setRewards(LifeModule.BASE, false)
        s.game.setRewards(LifeModule.HEAL, false)
        s.upkeep("filter")
        s.game.healGoalReached("weekly_workouts")
        assertTrue(s.game.data.outbreaks.isEmpty())
    }

    @Test
    fun aHardTaskOpensOneAfterUndoHasPassed() {
        val s = setup()
        val easy = s.game.addTask("Easy", rank = Rank.C, planned = s.game.today)
        val hard = s.game.addTask("Hard", rank = Rank.B, planned = s.game.today)
        s.game.completeTask(easy.id)
        s.game.completeTask(hard.id)
        assertTrue(s.game.undoCompletion(hard.id))
        s.game.completeTask(hard.id)
        assertTrue(s.game.data.outbreaks.isEmpty())
        s.clock.millis += 60_000
        s.game.tick()
        s.game.tick()
        assertEquals(1, s.waiting(LifeModule.PLAN).size)
        assertEquals(1, s.game.data.outbreaks.size)
    }

    @Test
    fun aWeeklyGoalReachedOpensOneAWeek() {
        val s = setup()
        val heal = HealStore(MemoryStorage(), s.clock, s.game, utc, rng = Random(3))
        assertNotNull(heal.addGoal(GoalKind.WEEKLY_WORKOUTS, 2))
        heal.logActivity(ActivityType.STRENGTH, 30)
        assertTrue(s.game.data.outbreaks.isEmpty())
        s.clock.millis += 3_600_000
        heal.logActivity(ActivityType.STRENGTH, 30)
        s.clock.millis += 3_600_000
        heal.logActivity(ActivityType.STRENGTH, 30)
        assertEquals(1, s.waiting(LifeModule.HEAL).size)
        s.clock.millis += 7 * day
        heal.logActivity(ActivityType.STRENGTH, 30)
        s.clock.millis += 3_600_000
        heal.logActivity(ActivityType.STRENGTH, 30)
        assertEquals(2, s.waiting(LifeModule.HEAL).size)
    }

    @Test
    fun onlyAFollowUpMadeAWeekBeforeOpensOne() {
        val s = setup()
        val link = LinkStore(MemoryStorage(), s.clock, s.game, utc, rng = Random(3))
        val old = assertNotNull(link.addFollowUp("Call back").record)
        s.clock.millis += day
        val recent = assertNotNull(link.addFollowUp("Send photo").record)
        s.clock.millis += 6 * day
        link.complete(recent.id)
        assertTrue(s.game.data.outbreaks.isEmpty())
        link.complete(old.id)
        assertEquals(1, s.waiting(LifeModule.LINK).size)
        link.reopen(old.id)
        link.complete(old.id)
        assertEquals(1, s.waiting(LifeModule.LINK).size)
    }
}
