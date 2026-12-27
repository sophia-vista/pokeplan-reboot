package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class VillageTest {
    private val order = listOf(
        VillageDefender.GUEST, VillageDefender.OSHAWOTT, VillageDefender.CYNDAQUIL,
        VillageDefender.ROWLET, VillageDefender.STARLY, VillageDefender.SHINX,
    )
    private val liked = listOf(VillageBoost.SHARPEN, VillageBoost.QUICKEN, VillageBoost.FARSIGHT, VillageBoost.MEND, VillageBoost.SUPPLIES)

    private fun coverage(post: Int, reach: Int): Int = (0..Village.length.toInt() step 4).count {
        val spot = Village.spot(it.toDouble())
        val dx = spot.x - Village.posts[post].x
        val dy = spot.y - Village.posts[post].y
        dx * dx + dy * dy <= reach * reach
    }

    private fun careful(start: VillageRun): VillageRun {
        var run = start
        while (true) {
            val next = order.firstOrNull { it in Village.placeable(run) }
            if (next != null && run.supplies >= next.cost) {
                val post = Village.posts.indices.filter { run.at(it) == null }.maxBy { coverage(it, next.reach) }
                run = Village.place(run, next, post)
                continue
            }
            if (next != null) return run
            val stand = run.stands.filter { it.level < Village.LEVELS && run.supplies >= Village.trainingCost(it) }
                .minWithOrNull(compareBy({ it.level }, { order.indexOf(it.kind) })) ?: return run
            run = Village.train(run, stand.post)
        }
    }

    private fun play(seed: Long, plan: (VillageRun) -> VillageRun): VillageRun {
        var run = Village.start(seed, guestForm = 25)
        var guard = 0
        while (!run.over && guard++ < 200_000) {
            run = when (run.phase) {
                VillagePhase.PLAN -> Village.begin(plan(run))
                VillagePhase.FIGHT -> Village.tick(run)
                VillagePhase.BOOST -> Village.pick(run, liked.first { it in Village.offers(run) })
                else -> run
            }
        }
        return run
    }

    @Test
    fun aCarefulDefenceHoldsAllTenWaves() {
        (1L..5L).forEach { seed ->
            val end = play(seed, ::careful)
            assertEquals(VillagePhase.WON, end.phase, "seed $seed fell on wave ${end.wave}")
            assertTrue(Village.stars(end) >= 1)
        }
    }

    @Test
    fun anUnguardedRoadLosesTheGate() {
        val end = play(1) { it }
        assertEquals(VillagePhase.LOST, end.phase)
        assertTrue(end.wave < 5)
        assertEquals(0, end.gate)
    }

    @Test
    fun oneLoneStarlyIsNotEnough() {
        val end = play(1) { if (it.stands.isEmpty()) Village.place(it, VillageDefender.STARLY, 0) else it }
        assertEquals(VillagePhase.LOST, end.phase)
    }

    @Test
    fun sendingBackPaysAllThatWasSpent() {
        var run = Village.start(1)
        run = Village.place(run.copy(supplies = 500), VillageDefender.ROWLET, 2)
        run = Village.train(Village.train(run, 2), 2)
        assertEquals(3, assertNotNull(run.at(2)).level)
        assertEquals(500, Village.sendBack(run, 2).supplies)
    }

    @Test
    fun theGuestNeedsABuddyAndEachStandsOnce() {
        assertTrue(VillageDefender.GUEST !in Village.placeable(Village.start(1)))
        val run = Village.place(Village.start(1, guestForm = 25), VillageDefender.GUEST, 0)
        assertEquals(run, Village.place(run, VillageDefender.GUEST, 1))
        assertEquals(run, Village.place(run, VillageDefender.STARLY, 0))
    }

    @Test
    fun aWaveCarriesOnTheSameAfterBeingSaved() {
        var run = Village.begin(careful(Village.start(3, guestForm = 25)))
        repeat(60) { run = Village.tick(run) }
        val saved = run.copy()
        var again = saved
        repeat(60) { run = Village.tick(run); again = Village.tick(again) }
        assertEquals(run, again)
    }

    @Test
    fun recordKeepsTheBestAndCountsAWinOnce() {
        val won = play(2, ::careful)
        val once = Village.record(VillageState(), won)
        val twice = Village.record(once, won)
        assertEquals(Village.WAVES, once.best)
        assertEquals(1, twice.wins)
        assertEquals(once.stars, Village.record(twice, Village.start(9)).stars)
    }
}
