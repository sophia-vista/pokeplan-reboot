package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertTrue

class RescueSimTest {
    private var now = 1_000L
    private var stalled = 0

    private fun act(state: RescueState): RescueState {
        var s = RescueBase.hire(state)
        s.helpers.indices.forEach { i ->
            val job = if (i % 2 == 1) RescueJob.BATTLE else RescueJob.GATHER
            if (s.helpers[i].job != job) s = RescueBase.assign(s, i, job)
            RescueBase.choices(s, i).firstOrNull()?.let { s = RescueBase.evolve(s, i, it) }
            if (s.gummis > 0) s = RescueBase.feed(s, i)
            s.treats.entries.firstOrNull { it.value > 0 && RescueBase.favourite(s, i, it.key) }?.let { s = RescueBase.feed(s, i, it.key) }
        }
        val next = RescueBase.hireCost(s)
        var bought = 0
        while (bought++ < 500) {
            val i = s.helpers.indices.minByOrNull { RescueBase.levelCost(it, s.helpers[it].level) / RescueBase.output(it, 1) } ?: break
            val cost = RescueBase.levelCost(i, s.helpers[i].level)
            if (s.apples < cost || (next != null && cost > next / 4)) break
            s = RescueBase.level(s, i)
        }
        listOf(RescueSkill.STRONG_TEAM, RescueSkill.GREEN_THUMB, RescueSkill.NIGHT_WATCH, RescueSkill.LONG_NAP, RescueSkill.AUTO_TAP, RescueSkill.TEAM_SPIRIT, RescueSkill.BOSS_HUNTER, RescueSkill.LONG_BOOST).forEach { s = RescueBase.learn(s, it) }
        return RescueBase.scout(RescueBase.build(s), now)
    }

    @Test
    fun monthsOfPlayKeepMovingWithoutRushing() {
        var s = RescueState(seed = 5)
        val best = mutableMapOf<Int, Int>()
        for (day in 1..56) {
            listOf(3L, 4L, 5L, 12L).forEach { gap ->
                now += gap * 3_600_000
                s = RescueBase.tick(s, now)
                repeat(300) { second ->
                    now += 1000
                    val floor = s.floor
                    if (second < 90) repeat(3) { n -> s = if (s.helpers.size < 2 || n != 2) RescueBase.tapTree(s) else RescueBase.hit(s) }
                    s = act(RescueBase.tick(s, now))
                    stalled = if (s.floor > floor) 0 else stalled + 1
                    val gain = RescueBase.restartGain(s)
                    if (stalled > 90 && gain > 0 && gain >= s.points * 0.3) { s = RescueBase.restart(s); stalled = 0 }
                    if (RescueBase.starGain(s) >= 1) { s = RescueBase.ascend(s); stalled = 0 }
                    s = RescueBase.roll(s)
                }
            }
            best[day] = s.best
        }
        println("rescue long play best floor by day $best stars ${s.stars}")
        assertTrue(best.getValue(2) <= 70)
        assertTrue(best.getValue(14) in 90..150)
        assertTrue(best.getValue(28) in 130..190)
        assertTrue(best.getValue(56) >= best.getValue(28) + 10)
        assertTrue(s.stars >= 5)
    }
}
