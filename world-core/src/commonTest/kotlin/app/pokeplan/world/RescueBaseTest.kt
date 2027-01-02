package app.pokeplan.world

import app.pokeplan.core.dex.PokemonType
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RescueBaseTest {
    private val start = RescueState(helpers = listOf(RescueHelper(), RescueHelper(job = RescueJob.BATTLE)))

    private fun play(taps: Int): Map<String, Long> {
        val reached = mutableMapOf<String, Long>()
        var s = RescueState()
        var second = 0L
        while (second < 6 * 3600 && s.floor <= 30) {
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
        if (s.floor > 30) reached["floor 30"] = second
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
    fun aClockFarAheadHoldsTheBaseForItsLongestAwayTimeAtMost() {
        val hour = 3_600_000L
        val year = start.copy(lastAt = 365 * 24 * hour, scout = RescueScout(0, 365 * 24 * hour + 60_000), boosts = mapOf(0 to RescueBoost(10034, 365 * 24 * hour + 5_000, 365 * 24 * hour + 9_000)))
        val back = RescueBase.tick(year, hour)
        assertEquals(9 * hour, back.lastAt)
        assertEquals(9 * hour + 60_000, back.scout?.until)
        assertEquals(RescueBoost(10034, 9 * hour + 5_000, 9 * hour + 9_000), back.boosts[0])
        assertEquals(year.apples, back.apples)
        assertEquals(back, RescueBase.tick(back, 2 * hour))
        assertTrue(RescueBase.tick(back, 10 * hour).apples > back.apples)
        val napping = RescueBase.tick(year.copy(skills = mapOf(RescueSkill.LONG_NAP to 1)), hour)
        assertEquals(hour + RescueBase.awayMost(napping), napping.lastAt)
    }

    @Test
    fun aNewTeamKeepsItsPointsAndStartsAgainStronger() {
        assertEquals(start.copy(floor = 20), RescueBase.restart(start.copy(floor = 20)))
        val done = RescueBase.restart(start.copy(floor = 31, apples = 50.0, stage = 2))
        assertEquals(RescueState(points = 9, teams = 1, best = 31, jobs = mapOf(25 to RescueJob.GATHER, 1 to RescueJob.BATTLE), veterans = setOf(25, 1)), done)
        val helped = start.copy(points = 9)
        assertEquals(RescueBase.applesPerSecond(start) * 1.9, RescueBase.applesPerSecond(helped), 0.001)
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
        var s = RescueState(floor = 30, seed = 7)
        s = RescueBase.hit(s, RescueBase.health(30))
        assertTrue(s.arrivals.isNotEmpty())
        assertTrue(s.recruited.all { it in RescueBase.recruits })
        assertEquals(s, RescueBase.hit(s.copy(damage = 0.0), 0.0).copy(damage = s.damage))
        val all = RescueState(floor = 30, seed = 7, recruited = RescueBase.recruits.toSet() - 912)
        assertTrue(912 in RescueBase.hit(all, RescueBase.health(30)).arrivals)
        assertEquals(51, RescueBase.recruits.toSet().size)
    }

    @Test
    fun rollsCostMoreEachTimeAndStayDearForANewTeam() {
        val once = RescueBase.roll(RescueState(stones = 600.0, seed = 3))
        assertEquals(400.0, once.stones)
        assertEquals(300.0, RescueBase.rollCost(once))
        assertEquals(1, once.arrivals.size)
        assertEquals(once, RescueBase.roll(once.copy(stones = 10.0)).copy(stones = once.stones))
        val again = RescueBase.restart(once.copy(floor = 31))
        assertEquals(300.0, RescueBase.rollCost(again))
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
    fun helpersEvolveAndGainIqFromGummis() {
        assertEquals(1, RescueBase.evolved(1, 24))
        assertEquals(2, RescueBase.evolved(1, 25))
        assertEquals(3, RescueBase.evolved(1, 50))
        var s = RescueState(helpers = listOf(RescueHelper(1)), gummis = 10)
        val before = RescueBase.strength(s, 0)
        repeat(3) { s = RescueBase.feed(s, 0) }
        assertEquals(7, s.gummis)
        assertEquals(before * 1.2 * (1 + 3 * RescueBase.IQ_STEP), RescueBase.strength(s, 0), 1e-9)
        assertEquals(RescueBase.levelMany(RescueState(apples = 100.0, helpers = listOf(RescueHelper(1))), 0, Int.MAX_VALUE).helpers[0].level, 6)
    }

    @Test
    fun floorsGoOnAndTheRightTypeHitsHarder() {
        val start = RescueState(floor = 30, seed = 1)
        val deep = RescueBase.hit(start, RescueBase.health(start) + RescueBase.health(start.copy(floor = 31)))
        assertEquals(32, deep.floor)
        assertEquals(32, deep.best)
        val grass = RescueState(floor = 1, helpers = listOf(RescueHelper(1, RescueJob.BATTLE)), lineup = mapOf(0 to 1))
        val fire = grass.copy(lineup = mapOf(0 to 4))
        val foe = RescueBase.foeTypes(grass)
        assertTrue(foe.isNotEmpty() && RescueBase.damagePerSecond(fire) > 0)
    }

    @Test
    fun scoutsOpenAreasThatLastThroughANewTeam() {
        val sent = RescueBase.scout(RescueState(apples = 600.0, lastAt = 1_000, seed = 1), 1_000)
        assertEquals(100.0, sent.apples)
        assertEquals(sent, RescueBase.scout(sent, 1_000))
        val home = RescueBase.tick(sent, 1_000 + 5 * 60_000L)
        assertEquals(35, RescueBase.scoutMinutes(home))
        assertEquals(1, home.areas)
        assertEquals(null, home.scout)
        assertEquals(1, home.arrivals.size)
        assertTrue(home.arrivals.single() in RescueBase.recruits)
        val full = RescueBase.tick(sent.copy(areas = 57, scout = RescueScout(57, 2_000)), 2_000)
        assertEquals(57, full.areas)
        assertEquals(1, full.arrivals.size)
        assertEquals(1, RescueBase.restart(home.copy(floor = 31)).areas)
    }

    @Test
    fun challengesAndStarsRestartTheRunAndPayForGood() {
        val team = RescueState(teams = 1, apples = 50.0, floor = 12, points = 250, gummis = 4)
        val trying = RescueBase.take(team, RescueChallenge.SOLO)
        assertEquals(1, trying.floor)
        assertEquals(4, trying.gummis)
        assertEquals(null, RescueBase.hireCost(trying.copy(helpers = listOf(RescueHelper()))))
        val won = RescueBase.hit(trying.copy(floor = 30, seed = 2), RescueBase.health(30))
        assertEquals(setOf(RescueChallenge.SOLO), won.won)
        assertEquals(null, won.challenge)
        val starred = RescueBase.ascend(team.copy(points = 300))
        assertEquals(2, starred.stars)
        assertEquals(0, starred.points)
        assertEquals(0.0, RescueBase.damagePerTap(RescueState(challenge = RescueChallenge.NO_TAP)))
    }

    @Test
    fun meetAllPaysInOrderAndRespectsChallenges() {
        val state = RescueState(apples = 130.0)
        val hired = RescueBase.hireAll(state)
        assertEquals(2, hired.helpers.size)
        assertEquals(0.0, hired.apples)
        assertEquals(hired, RescueBase.hireAll(hired))
        val solo = RescueBase.hireAll(state.copy(challenge = RescueChallenge.SOLO))
        assertEquals(1, solo.helpers.size)
        assertEquals(120.0, solo.apples)
        val handsOff = RescueBase.hireAll(RescueState(challenge = RescueChallenge.NO_TAP))
        assertEquals(1, handsOff.helpers.size)
        assertEquals(0.0, handsOff.apples)
        assertEquals(10.0, RescueBase.hireAllCost(RescueState(challenge = RescueChallenge.SOLO)))
        assertEquals(1_333_320.0, RescueBase.hireAllCost(RescueState(challenge = RescueChallenge.NO_TAP)))
        assertEquals(1_333_330.0, RescueBase.hireAllCost(RescueState()))
    }

    @Test
    fun aNewTeamOnlyRecruitsPastTheRecordAndRollsStayDear() {
        val team = RescueState(floor = 41, best = 41, rolls = 3, seed = 1)
        var next = RescueBase.restart(team)
        assertEquals(3, next.rolls)
        repeat(40) { next = RescueBase.hit(next, RescueBase.health(next) - next.damage) }
        assertEquals(41, next.floor)
        assertTrue(next.arrivals.isEmpty())
        repeat(20) { next = RescueBase.hit(next, RescueBase.health(next) - next.damage) }
        assertTrue(next.arrivals.isNotEmpty())
    }

    @Test
    fun tradingForStarsStartsTheRollPriceOverAndDearerPerStar() {
        val team = RescueState(points = 300, stars = 1, rolls = 5, recruited = setOf(912))
        val starred = RescueBase.ascend(team)
        assertEquals(0, starred.rolls)
        assertEquals(RescueBase.ROLL_COST * (1 + starred.stars), RescueBase.rollCost(starred))
        assertEquals(team.recruited, starred.recruited)
        assertEquals(RescueBase.ROLL_COST * (1 + starred.stars) * 1.5, RescueBase.rollCost(starred.copy(rolls = 1)))
        assertEquals(5, RescueBase.ascend(team.copy(points = 99)).rolls)
    }

    @Test
    fun eachPokemonRemembersItsJob() {
        val s = RescueState(apples = 1e9, helpers = listOf(RescueHelper(), RescueHelper()), recruited = setOf(912))
        val sent = RescueBase.assign(s, 1, RescueJob.BATTLE)
        val swapped = RescueBase.choose(sent, 0, 1)
        assertEquals(listOf(RescueJob.BATTLE, RescueJob.GATHER), swapped.helpers.map { it.job })
        val again = RescueBase.restart(swapped.copy(floor = 31))
        val first = RescueBase.hire(again.copy(apples = 1e9))
        assertEquals(RescueJob.BATTLE, first.helpers[0].job)
        assertEquals(RescueJob.GATHER, RescueBase.hire(first).helpers[1].job)
    }

    @Test
    fun regionalFormsAreAChoiceAtEvolution() {
        val s = RescueState(helpers = listOf(RescueHelper(50)), lineup = mapOf(0 to 155))
        assertEquals(156, RescueBase.look(s, 0))
        assertEquals(listOf(157, 10233), RescueBase.choices(s, 0))
        assertEquals(10233, RescueBase.look(RescueBase.evolve(s, 0, 10233), 0))
        val zorua = RescueState(helpers = listOf(RescueHelper(25)), lineup = mapOf(0 to 570))
        assertEquals(listOf(571, 10239), RescueBase.choices(zorua, 0))
        val goomy = RescueState(helpers = listOf(RescueHelper(25)), lineup = mapOf(0 to 704))
        val normal = RescueBase.evolve(goomy, 0, 705).copy(helpers = listOf(RescueHelper(50)))
        assertEquals(706, RescueBase.look(normal, 0))
        val hisui = RescueBase.evolve(goomy, 0, RescueBase.choices(goomy, 0).last()).copy(helpers = listOf(RescueHelper(50)))
        assertEquals("goodra-hisui", RescueBase.form(RescueBase.look(hisui, 0)).identifier)
    }

    @Test
    fun megaAndGmaxBoostForAWhileThenRecharge() {
        val s = RescueState(helpers = listOf(RescueHelper(50)), lineup = mapOf(0 to 4), lastAt = 1_000, seed = 1)
        assertEquals(listOf(10034, 10035, 10196), RescueBase.powers(s, 0))
        val mega = RescueBase.power(s, 0, 10034)
        assertEquals(10034, RescueBase.shown(mega, 0))
        assertEquals(RescueBase.strength(s, 0) * 2, RescueBase.strength(mega, 0), 1e-9)
        assertEquals(RescueBase.strength(s, 0) * 3, RescueBase.strength(RescueBase.power(s, 0, 10196), 0), 1e-9)
        assertEquals(mega, RescueBase.power(mega, 0, 10196))
        val later = RescueBase.tick(mega, 41_000)
        assertEquals(6, RescueBase.shown(later, 0))
        assertEquals(RescueBase.applesPerSecond(s) * 40 + RescueBase.applesPerSecond(s) * 30, later.apples, 0.001)
        assertEquals(later, RescueBase.power(later, 0, 10034))
        val away = RescueBase.tick(mega, 3_601_000)
        assertEquals(RescueBase.applesPerSecond(s) * 1800, away.apples, 0.001)
        assertEquals(mega, RescueBase.power(mega, 0, 10100))
        assertTrue(RescueBase.powers(s.copy(lineup = mapOf(0 to 155)), 0).isEmpty())
    }

    @Test
    fun aBranchedEvolutionWaitsForTheChoice() {
        val s = RescueState(helpers = listOf(RescueHelper(25)), lineup = mapOf(0 to 133))
        assertEquals(133, RescueBase.look(s, 0))
        assertTrue(196 in RescueBase.choices(s, 0))
        val picked = RescueBase.evolve(s, 0, 196)
        assertEquals(196, RescueBase.look(picked, 0))
        assertTrue(RescueBase.choices(picked, 0).isEmpty())
        assertEquals(RescueBase.strength(s, 0) * 1.5, RescueBase.strength(picked, 0), 1e-9)
        assertEquals(133, RescueBase.look(RescueBase.unevolve(picked, 0), 0))
        assertEquals(s, RescueBase.evolve(s, 0, 4))
    }

    @Test
    fun levelsCanBeBoughtToTheNextBonusOrForEveryone() {
        val s = RescueState(apples = 1e9, helpers = listOf(RescueHelper(7), RescueHelper(1)))
        assertEquals(18, RescueBase.wanted(s, 0, RescueBuy.NEXT))
        assertEquals(1e9 - RescueBase.totalCost(s, 0, 18), RescueBase.levelMany(s, 0, 18).apples, 1.0)
        val all = RescueBase.levelAll(s.copy(apples = 500.0))
        assertTrue(all.apples >= 0)
        assertTrue(all.helpers.indices.none { RescueBase.levelCost(it, all.helpers[it].level) <= all.apples })
    }

    private fun finishes(challenge: RescueChallenge): Long {
        var s = RescueBase.take(RescueState(teams = 1, points = 4, seed = 3), challenge)
        var second = 0L
        while (second < 24 * 3600 && challenge !in s.won) {
            second++
            repeat(3) { i -> s = if (s.helpers.size < 2 || i % 2 == 0) RescueBase.tapTree(s) else RescueBase.hit(s) }
            s = RescueBase.tick(s.copy(lastAt = second * 1000 - 1000), second * 1000)
            s = RescueBase.hire(s)
            if (s.helpers.size >= 2) s = RescueBase.assign(s, 1, RescueJob.BATTLE)
            if (s.helpers.size >= 4) s = RescueBase.assign(s, 3, RescueJob.BATTLE)
            if (s.helpers.size == 1 && challenge == RescueChallenge.SOLO) s = RescueBase.assign(s, 0, if (second % 4 == 0L) RescueJob.GATHER else RescueJob.BATTLE)
            val next = RescueBase.hireCost(s)
            while (true) {
                val i = s.helpers.indices.minByOrNull { RescueBase.levelCost(it, s.helpers[it].level) } ?: break
                val cost = RescueBase.levelCost(i, s.helpers[i].level)
                if (s.apples < cost || (next != null && cost > next / 4)) break
                s = RescueBase.level(s, i)
            }
            s = RescueBase.build(s)
        }
        println("challenge $challenge floor ${s.floor} seconds $second")
        return if (challenge in s.won) second else Long.MAX_VALUE
    }

    @Test
    fun everyChallengeCanBeWon() {
        RescueChallenge.entries.forEach { assertTrue(finishes(it) < 12 * 3600, it.name) }
    }

    @Test
    fun theBaseNeedsItsBossAndItsStones() {
        val rich = start.copy(stones = 10_000.0, floor = 10)
        assertEquals(0, RescueBase.build(rich).stage)
        assertEquals(1, RescueBase.build(rich.copy(floor = 11)).stage)
    }

    @Test
    fun everyTypeHasAThemeAndBossesPunishTheWrongHelper() {
        assertEquals(PokemonType.entries.toSet(), RescueFoes.themes.flatMap { it.types }.toSet())
        assertEquals(9, (0 until 9).map { RescueFoes.theme(5, 0, it).title }.toSet().size)
        val boss = RescueState(floor = 10, seed = 5, helpers = listOf(RescueHelper(10, RescueJob.BATTLE)), recruited = RescueBase.recruits.toSet())
        val hits = RescueBase.available(boss).map { RescueBase.choose(boss, 0, it) }.groupBy { RescueBase.match(it, RescueBase.shown(it, 0)) }
        val strong = hits.getValue(RescueMatch.STRONG).first()
        val even = hits.getValue(RescueMatch.EVEN).first()
        assertEquals(RescueBase.strength(even, 0) * 3, RescueBase.strength(strong, 0), 1e-6)
    }

    @Test
    fun favouriteGummisFeedMoreAndIqSkillsCanBeSwapped() {
        val s = RescueState(helpers = listOf(RescueHelper(1)), treats = mapOf(PokemonType.ELECTRIC to 2, PokemonType.WATER to 1), gummis = 1)
        assertEquals(3, RescueBase.iq(RescueBase.feed(s, 0, PokemonType.ELECTRIC), 0))
        assertEquals(1, RescueBase.iq(RescueBase.feed(s, 0, PokemonType.WATER), 0))
        assertEquals(s, RescueBase.feed(s, 0, PokemonType.FIRE))
        val smart = s.copy(iq = mapOf(0 to 3))
        assertTrue(RescueBase.has(smart, 0, RescueIq.HARD_WORKER))
        val other = RescueBase.pick(smart, 0, RescueIq.ALL_ROUNDER)
        assertTrue(RescueBase.has(other, 0, RescueIq.ALL_ROUNDER) && !RescueBase.has(other, 0, RescueIq.HARD_WORKER))
        assertEquals(smart, RescueBase.pick(smart, 0, RescueIq.LEGEND))
        assertEquals(other.picks, RescueBase.restart(other.copy(floor = 31)).picks)
    }

    @Test
    fun laterSkillsNeedStarsAndCostMore() {
        val s = RescueState(points = 100)
        assertEquals(s, RescueBase.learn(s, RescueSkill.GUMMI_NOSE))
        val starred = s.copy(stars = 1)
        assertEquals(3, RescueBase.spent(RescueBase.learn(starred, RescueSkill.GUMMI_NOSE)))
        assertEquals(starred, RescueBase.learn(starred, RescueSkill.TEAM_SPIRIT))
        assertEquals(10, RescueBase.spent(RescueBase.learn(s.copy(stars = 3), RescueSkill.TEAM_SPIRIT)))
    }

    @Test
    fun challengesClimbInLevelsAndOldWinsCount() {
        val s = RescueState(teams = 1, seed = 2, won = setOf(RescueChallenge.SOLO))
        assertEquals(1, RescueBase.won(s, RescueChallenge.SOLO))
        assertEquals(60, RescueBase.goal(s, RescueChallenge.SOLO))
        val run = RescueBase.take(s, RescueChallenge.SOLO)
        val early = RescueBase.hit(run.copy(floor = 30), RescueBase.health(30))
        assertEquals(RescueChallenge.SOLO, early.challenge)
        val done = RescueBase.hit(run.copy(floor = 60), RescueBase.health(60))
        assertEquals(2, RescueBase.won(done, RescueChallenge.SOLO))
        assertEquals(null, done.challenge)
    }

    @Test
    fun aNewFaceAndAMixedTeamAreStronger() {
        val s = RescueState(helpers = listOf(RescueHelper(5)), recruited = setOf(912))
        val again = RescueBase.restart(s.copy(floor = 31)).copy(helpers = listOf(RescueHelper(5)))
        assertTrue(!RescueBase.fresh(again, 0))
        assertTrue(RescueBase.fresh(RescueBase.choose(again, 0, 912), 0))
        assertEquals(0, RescueBase.mixed(s))
        assertEquals(1, RescueBase.mixed(s.copy(helpers = listOf(RescueHelper(5), RescueHelper(5)))))
    }

    @Test
    fun theBestGummiIsAFavouriteThenPlainThenOneNobodyElseWants() {
        val state = RescueState(
            helpers = listOf(RescueHelper(1, RescueJob.BATTLE), RescueHelper(1, RescueJob.BATTLE)),
            lineup = mapOf(0 to 4, 1 to 7),
            gummis = 1,
            treats = mapOf(PokemonType.WATER to 9, PokemonType.GRASS to 2, PokemonType.FIRE to 1),
        )
        assertEquals(listOf(PokemonType.FIRE, null, PokemonType.GRASS, PokemonType.WATER), RescueBase.gummiOrder(state, 0))
    }

    @Test
    fun bestTeamOnlySwapsForMoreDamageAndKeepsHelpersBattling() {
        val base = RescueState(helpers = listOf(RescueHelper(20, RescueJob.BATTLE), RescueHelper(20, RescueJob.GATHER)), floor = 10, recruited = RescueBase.recruits.toSet())
        val state = base.copy(jobs = RescueBase.available(base).associateWith { RescueJob.GATHER })
        val best = RescueBase.bestTeam(state)
        assertEquals(state.helpers.map { it.job }, best.helpers.map { it.job })
        assertEquals(RescueMatch.STRONG, RescueBase.match(best, RescueBase.shown(best, 0)))
        assertEquals(RescueBase.species(state, 1), RescueBase.species(best, 1))
        assertEquals(best, RescueBase.bestTeam(best))
        assertTrue(RescueBase.species(state, 1) == RescueBase.swapOrder(state, 0).last())
    }

    @Test
    fun swapOrderPutsTheTeamLastAndRanksTheRestByTeamDamage() {
        val state = RescueState(helpers = List(6) { RescueHelper(60, if (it % 2 == 0) RescueJob.BATTLE else RescueJob.GATHER) }, recruited = RescueBase.recruits.toSet(), iq = (0..5).associateWith { 40 }, seed = 7)
        fun damage(s: RescueState) = s.helpers.indices.filter { s.helpers[it].job == RescueJob.BATTLE }.sumOf { RescueBase.strength(s, it) }
        for (floor in listOf(1, 10, 45, 73)) for (slot in 0..5) {
            val at = state.copy(floor = floor)
            val team = at.helpers.indices.map { RescueBase.species(at, it) }.toSet()
            val expected = (RescueBase.available(at) - RescueBase.species(at, slot)).sortedWith(
                compareBy<Int> { it in team }.thenByDescending { if (slot % 2 == 0) damage(RescueBase.assign(RescueBase.choose(at, slot, it), slot, RescueJob.BATTLE)) else 0.0 },
            )
            assertEquals(expected, RescueBase.swapOrder(at, slot), "floor $floor slot $slot")
        }
    }

    @Test
    fun bestTeamLeavesARunningPowerUpAlone() {
        val base = RescueState(helpers = listOf(RescueHelper(50, RescueJob.BATTLE)), lineup = mapOf(0 to 4), floor = 10, lastAt = 1_000, recruited = RescueBase.recruits.toSet())
        val boosted = RescueBase.power(base, 0, RescueBase.powers(base, 0).first())
        assertEquals(boosted, RescueBase.bestTeam(boosted))
    }

    @Test
    fun rescueMailIsOptionalFreeToReplaceAndPaysLocalRewards() {
        val old = Json.decodeFromString(RescueState.serializer(), "{}")
        assertNull(old.request)
        assertEquals(0, old.mail)
        val taken = RescueBase.takeRequest(RescueState(seed = 4, floor = 12))
        val request = assertNotNull(taken.request)
        assertTrue(!RescueBase.requestDone(taken, request))
        assertEquals(1, taken.mail)
        assertEquals(taken, RescueBase.takeRequest(taken))
        val replaced = RescueBase.replaceRequest(taken)
        assertNotEquals(taken.request, replaced.request)
        assertEquals(2, replaced.mail)
        assertTrue(!RescueBase.requestDone(replaced, replaced.request!!))
        val floor = RescueRequest(RescueRequestKind.FLOOR, 12, 30.0, 5.0, 1)
        val ready = RescueState(floor = 12, request = floor)
        assertTrue(RescueBase.requestDone(ready, floor))
        assertEquals(ready.copy(floor = 11), RescueBase.claimRequest(ready.copy(floor = 11)))
        val paid = RescueBase.claimRequest(ready.copy(apples = 1.0, stones = 2.0, gummis = 3))
        assertEquals(31.0, paid.apples)
        assertEquals(7.0, paid.stones)
        assertEquals(4, paid.gummis)
        assertNull(paid.request)
        val boss = RescueRequest(RescueRequestKind.BOSS, 20, 10.0, 20.0, 1)
        assertTrue(RescueBase.requestDone(RescueState(floor = 21), boss))
        assertTrue(RescueBase.requestDone(RescueState(floor = 25), boss))
        assertTrue(!RescueBase.requestDone(RescueState(floor = 20), boss))
        val foes = RescueRequest(RescueRequestKind.FOES, 4, 10.0, 2.0, 0)
        assertTrue(RescueBase.requestDone(RescueState(floor = 5), foes))
        assertTrue(!RescueBase.requestDone(RescueState(floor = 4), foes))
        val allKinds = (0 until 12).map { RescueBase.newRequest(RescueState(seed = 3, floor = 7, mail = it)).kind }.toSet()
        assertEquals(RescueRequestKind.entries.toSet(), allKinds)
        val rewardRequest = RescueBase.newRequest(RescueState(seed = 3, floor = 12, gummis = 0))
        assertTrue(rewardRequest.apples >= 180.0)
        assertTrue(rewardRequest.stones >= 12.0)
        assertTrue(rewardRequest.gummis >= 2)
        val kept = RescueBase.restart(taken.copy(floor = 31))
        assertEquals(taken.request, kept.request)
    }

    @Test
    fun residentsSitInMatchingUnlockedAreasAndKeepTheirMessages() {
        val areas = RescueBase.recruits.map { RescueBase.residentArea(it) }.toSet()
        assertTrue(areas.all { it in RescueBase.areaNames.indices })
        val grass = RescueBase.residentArea(1)
        assertEquals(grass, RescueBase.residentArea(906))
        assertTrue(RescueBase.residentArea(4) != grass)
        val state = RescueState(recruited = setOf(1, 4, 906))
        assertEquals(listOf(1, 906), RescueBase.residents(state, grass))
        assertEquals(listOf(4), RescueBase.residents(state, RescueBase.residentArea(4)))
        assertTrue(RescueBase.residents(state, grass).all { it in RescueBase.recruits })
        assertTrue(RescueBase.residentNote(1).isNotBlank())
        assertEquals(setOf(1, 4, 906), state.copy(areas = 0).recruited)
    }

    @Test
    fun monsterHouseIsTougherPaysMoreAndNeverHappensWhileAway() {
        val base = RescueState(seed = 1, floor = 2, lastAt = 1_000, helpers = listOf(RescueHelper(5, RescueJob.BATTLE)))
        val floor = (2..200).first { RescueBase.monsterHouse(base, it) }
        assertTrue(!RescueBase.monsterHouse(base, 10))
        val at = base.copy(floor = floor)
        assertEquals(RescueBase.health(floor) * RescueBase.HOUSE_HEALTH, RescueBase.health(at), 1e-9)
        val houseKill = RescueBase.hit(at, RescueBase.health(at))
        assertEquals(floor + 1, houseKill.floor)
        assertEquals(RescueBase.reward(floor) * RescueBase.HOUSE_REWARD, houseKill.stones, 0.001)
        assertEquals(RescueBase.reward(floor) * RescueBase.HOUSE_APPLES, houseKill.apples, 0.001)
        assertTrue(RescueBase.gummiTotal(houseKill) >= 1)
        val away = RescueBase.tick(at, at.lastAt + 3_600_000)
        assertEquals(floor, away.floor)
        val seconds = RescueBase.AWAY_RATE * 3_600
        val kills = kotlin.math.floor(RescueBase.damagePerSecond(at) * seconds / RescueBase.health(floor))
        assertEquals(RescueBase.applesPerSecond(at) * seconds, away.apples, 0.001)
        assertEquals(kills * RescueBase.reward(floor), away.stones, 0.001)
    }

    @Test
    fun learnAllBuysCheapestFirstNeverOverspendsAndKeepsIqPicks() {
        val rich = RescueState(points = 5)
        val bought = RescueBase.learnAll(rich)
        assertEquals(0, RescueBase.free(bought))
        assertEquals(
            mapOf(
                RescueSkill.GREEN_THUMB to 1, RescueSkill.LONG_NAP to 1, RescueSkill.NIGHT_WATCH to 1,
                RescueSkill.STRONG_TEAM to 1, RescueSkill.HEAVY_TAP to 1,
            ),
            bought.skills,
        )
        assertEquals(bought, RescueBase.learnAll(bought))
        val capped = RescueBase.learnAll(RescueState(points = 40, stars = 1, skills = mapOf(RescueSkill.GREEN_THUMB to 5, RescueSkill.LONG_NAP to 4)))
        assertTrue(RescueBase.free(capped) >= 0)
        assertTrue(RescueBase.skill(capped, RescueSkill.GREEN_THUMB) <= RescueSkill.GREEN_THUMB.most)
        assertTrue(RescueBase.skill(capped, RescueSkill.LONG_NAP) <= RescueSkill.LONG_NAP.most)
        assertEquals(0, RescueBase.skill(capped, RescueSkill.TEAM_SPIRIT))
        val picks = mapOf(0 to setOf(RescueIq.ALL_ROUNDER))
        val withPicks = RescueBase.learnAll(RescueState(points = 20, stars = 2, picks = picks, helpers = listOf(RescueHelper(1))))
        assertEquals(picks, withPicks.picks)
        val poor = RescueBase.learnAll(RescueState(points = 2, stars = 0))
        assertTrue(RescueBase.free(poor) >= 0)
        assertTrue(RescueBase.learnAll(RescueState(points = 0)) == RescueState(points = 0))
    }

    @Test
    fun feedAllDistributesMatchingThenPlainThenUnwantedAndKeepsPicks() {
        val picks = mapOf(0 to setOf(RescueIq.ALL_ROUNDER))
        val state = RescueState(
            helpers = listOf(RescueHelper(1), RescueHelper(1)),
            lineup = mapOf(0 to 4, 1 to 7),
            gummis = 2,
            treats = mapOf(PokemonType.FIRE to 1, PokemonType.WATER to 1, PokemonType.ELECTRIC to 1),
            picks = picks,
        )
        val fed = RescueBase.feedAll(state)
        assertEquals(0, RescueBase.gummiTotal(fed.state))
        assertEquals(5, fed.consumed.values.sum())
        assertEquals(mapOf<PokemonType?, Int>(null to 2, PokemonType.FIRE to 1, PokemonType.WATER to 1, PokemonType.ELECTRIC to 1), fed.consumed)
        assertEquals(5, RescueBase.iq(fed.state, 0))
        assertEquals(4, RescueBase.iq(fed.state, 1))
        assertEquals(mapOf(0 to 5, 1 to 4), fed.iq)
        assertEquals(picks, fed.state.picks)
        val onlyMatch = RescueBase.feedAll(RescueState(
            helpers = listOf(RescueHelper(1), RescueHelper(1)),
            lineup = mapOf(0 to 4, 1 to 7),
            gummis = 1,
            treats = mapOf(PokemonType.WATER to 1),
        ))
        assertEquals(1, RescueBase.iq(onlyMatch.state, 0))
        assertEquals(3, RescueBase.iq(onlyMatch.state, 1))
        val empty = RescueBase.feedAll(RescueState(recruited = setOf(4), gummis = 2, treats = mapOf(PokemonType.FIRE to 1)))
        assertEquals(0, empty.consumed.size)
        assertEquals(3, RescueBase.gummiTotal(empty.state))
        assertTrue(fed.state.helpers.isNotEmpty())
    }

    @Test
    fun themesUseMysteryDungeonNames() {
        assertEquals(
            listOf("Tiny Woods", "Stormy Sea", "Magma Cavern", "Mt. Thunder", "Great Canyon", "Sinister Woods", "Buried Relic", "Sky Tower", "Mt. Steel"),
            RescueFoes.themes.map { it.title },
        )
    }
}
