package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RescueBaseTest {
    private val start = RescueState(helpers = listOf(RescueHelper(), RescueHelper(job = RescueJob.BATTLE)))

    private fun play(taps: Int): Map<String, Long> {
        val reached = mutableMapOf<String, Long>()
        var s = RescueState()
        var second = 0L
        while (second < 6 * 3600 && !RescueBase.cleared(s)) {
            second++
            repeat(taps) { i -> s = if (s.helpers.size < 2 || i % 2 == 0) RescueBase.tapTree(s) else RescueBase.hit(s) }
            s = RescueBase.tick(s.copy(lastAt = second * 1000 - 1000), second * 1000)
            s = RescueBase.hire(s)
            if (s.helpers.size >= 2) s = RescueBase.assign(s, 1, RescueJob.BATTLE)
            if (s.helpers.size >= 4) s = RescueBase.assign(s, 3, RescueJob.BATTLE)
            val next = RescueBase.hireCost(s)
            while (true) {
                val i = s.helpers.indices.minByOrNull { RescueBase.levelCost(it, s.helpers[it].level) } ?: break
                val cost = RescueBase.levelCost(i, s.helpers[i].level)
                if (s.apples < cost || (next != null && cost > next / 4)) break
                s = RescueBase.level(s, i)
            }
            s = RescueBase.build(s)
            if (s.helpers.size == 2) reached.getOrPut("second helper") { second }
            if (s.floor > 10) reached.getOrPut("boss 1") { second }
            if (s.floor > 20) reached.getOrPut("boss 2") { second }
            if (s.stage == 2) reached.getOrPut("final base") { second }
        }
        if (RescueBase.cleared(s)) reached["floor 30"] = second
        return reached
    }

    @Test
    fun pacingGivesEarlyWinsAndALongerFinish() {
        val reached = play(3)
        println("rescue pacing seconds $reached")
        assertTrue(reached.getValue("second helper") < 120)
        assertTrue(reached.getValue("boss 1") in 60..900)
        assertTrue(reached.getValue("floor 30") in 1200..5 * 3600)
    }

    @Test
    fun tappingHitsAndABossGivesTenTimesTheStones() {
        val beaten = RescueBase.hit(RescueState(floor = 10), RescueBase.health(10))
        assertEquals(11, beaten.floor)
        assertEquals(RescueBase.reward(10), beaten.stones)
        assertEquals(160.0, RescueBase.reward(10))
    }

    @Test
    fun awayPaysHalfIsCappedDoesNotClimbAndNeverPaysAClockSetBack() {
        val s = start.copy(floor = 5, lastAt = 1_000_000)
        val hour = RescueBase.tick(s, 1_000_000 + 3_600_000)
        assertEquals(RescueBase.applesPerSecond(s) * 1800, hour.apples, 0.001)
        assertEquals(5, hour.floor)
        assertTrue(hour.stones > 0)
        val day = RescueBase.tick(s, 1_000_000 + 86_400_000)
        assertEquals(RescueBase.applesPerSecond(s) * 4 * 3600, day.apples, 0.001)
        assertEquals(s, RescueBase.tick(s, 500_000))
    }

    @Test
    fun aNewTeamKeepsItsPointsAndStartsAgainStronger() {
        assertEquals(start.copy(floor = 20), RescueBase.restart(start.copy(floor = 20)))
        val done = RescueBase.restart(start.copy(floor = 31, apples = 50.0, stage = 2))
        assertEquals(RescueState(points = 9, teams = 1), done)
        val helped = start.copy(points = 9)
        assertEquals(RescueBase.applesPerSecond(start) * 2.8, RescueBase.applesPerSecond(helped), 0.001)
    }

    @Test
    fun skillsSpendPointsWithoutLosingTheirBonusAndSurviveANewTeam() {
        val rich = start.copy(points = 9)
        val once = RescueBase.learn(RescueBase.learn(rich, RescueSkill.GREEN_THUMB), RescueSkill.GREEN_THUMB)
        assertEquals(6, RescueBase.free(once))
        assertEquals(RescueBase.applesPerSecond(rich) * 2, RescueBase.applesPerSecond(once), 0.001)
        assertEquals(RescueBase.multiplier(rich), RescueBase.multiplier(once))
        assertEquals(start, RescueBase.learn(start, RescueSkill.AUTO_TAP))
        assertEquals(once.skills, RescueBase.restart(once.copy(floor = 31)).skills)
        assertEquals(12L * 3_600_000, RescueBase.awayMost(RescueBase.learn(rich, RescueSkill.LONG_NAP)))
    }

    @Test
    fun bossesBringANewRecruitAndFarmingBringsNone() {
        var s = RescueState(floor = 10, seed = 7)
        s = RescueBase.hit(s, RescueBase.health(10))
        assertTrue(s.arrivals.isNotEmpty())
        assertTrue(s.recruited.all { it in RescueBase.recruits })
        assertEquals(s, RescueBase.hit(s.copy(damage = 0.0), 0.0).copy(damage = s.damage))
        val farming = RescueState(floor = 31, seed = 7)
        assertTrue(RescueBase.hit(farming, RescueBase.health(31) * 500).arrivals.isEmpty())
        val all = RescueState(floor = 10, seed = 7, recruited = RescueBase.recruits.toSet() - 912)
        assertTrue(912 in RescueBase.hit(all, RescueBase.health(10)).arrivals)
        assertEquals(38, RescueBase.recruits.toSet().size)
    }

    @Test
    fun rollsCostMoreEachTimeAndResetWithANewTeam() {
        val once = RescueBase.roll(RescueState(stones = 600.0, seed = 3))
        assertEquals(400.0, once.stones)
        assertEquals(300.0, RescueBase.rollCost(once))
        assertEquals(1, once.arrivals.size)
        assertEquals(once, RescueBase.roll(once.copy(stones = 10.0)).copy(stones = once.stones))
        val again = RescueBase.restart(once.copy(floor = 31))
        assertEquals(200.0, RescueBase.rollCost(again))
        assertEquals(once.recruited, again.recruited)
        assertEquals(once.arrivals, again.arrivals)
    }

    @Test
    fun aRecruitTakesAPlaceAndNobodyStandsTwice() {
        val s = RescueState(recruited = setOf(912))
        assertEquals(912, RescueBase.species(RescueBase.choose(s, 0, 912), 0))
        assertEquals(s, RescueBase.choose(s, 0, 393))
        val swapped = RescueBase.choose(s, 0, 1)
        assertEquals(listOf(1, 25), listOf(RescueBase.species(swapped, 0), RescueBase.species(swapped, 1)))
    }

    @Test
    fun theBaseNeedsItsBossAndItsStones() {
        val rich = start.copy(stones = 10_000.0, floor = 10)
        assertEquals(0, RescueBase.build(rich).stage)
        assertEquals(1, RescueBase.build(rich.copy(floor = 11)).stage)
    }
}
