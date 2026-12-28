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

    private fun coverage(map: VillageMap, post: Int, reach: Int): Int = (map.roads + listOfNotNull(map.air)).sumOf { path ->
        (0..path.length.toInt() step 4).count {
            val spot = path.spot(it.toDouble())
            val dx = spot.x - map.posts[post].x
            val dy = spot.y - map.posts[post].y
            dx * dx + dy * dy <= reach * reach
        }
    }

    private fun careful(start: VillageRun): VillageRun {
        var run = start
        while (true) {
            val next = order.firstOrNull { it in Village.placeable(run) }
            if (next != null && run.supplies >= next.cost) {
                val map = run.place.map
                val post = map.posts.indices.filter { run.at(it) == null }.maxByOrNull { coverage(map, it, next.reach) } ?: return run
                run = Village.place(run, next, post)
                continue
            }
            if (next != null && run.stands.size < run.place.map.posts.size) return run
            val stand = run.stands.filter { it.level < Village.LEVELS && run.supplies >= Village.trainingCost(it) }
                .minWithOrNull(compareBy({ it.level }, { order.indexOf(it.kind) })) ?: return run
            run = Village.train(run, stand.post)
        }
    }

    private fun play(seed: Long, place: VillagePlace = VillagePlace.JUBILIFE, known: Int = 0, plan: (VillageRun) -> VillageRun): VillageRun =
        play(Village.start(seed, guestForm = 25, place = place, known = known), plan)

    private fun play(start: VillageRun, plan: (VillageRun) -> VillageRun): VillageRun {
        var run = start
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
            val end = play(seed, plan = ::careful)
            assertEquals(VillagePhase.WON, end.phase, "seed $seed fell on wave ${end.wave}")
            assertTrue(Village.stars(end) >= 1)
        }
    }

    private fun thoughtful(start: VillageRun): VillageRun {
        val foes = Village.wave(start).map { it.first }
        val guarded = foes.any { it.armour > 0 || it == VillageFoe.SNORLAX || it == VillageFoe.AVALUGG }
        return careful(start).let { run -> run.stands.fold(run) { r, stand -> Village.style(r, stand.post, if (guarded) VillageStyle.STRONG else VillageStyle.AGILE) } }
    }

    private fun held(place: VillagePlace, known: Int = 0, plan: (VillageRun) -> VillageRun): List<VillageRun> = (1L..8L).map { play(it, place, known, plan) }

    @Test
    fun aThoughtfulDefenceHoldsEveryPlace() {
        VillagePlace.entries.forEach { place ->
            val ends = held(place, plan = ::thoughtful)
            assertTrue(ends.count { it.phase == VillagePhase.WON } >= 7, "$place: ${ends.map { it.gate }}")
        }
    }

    @Test
    fun laterPlacesAskForTheRightStyle() {
        val needsIt = VillagePlace.entries.filter { place -> held(place, plan = ::careful).none { it.phase == VillagePhase.WON } }
        assertTrue(VillagePlace.FIELDLANDS in needsIt && VillagePlace.ICELANDS in needsIt, "$needsIt")
        assertTrue(VillagePlace.JUBILIFE !in needsIt)
    }

    @Test
    fun everyPlaceFallsWithNoOneThere() {
        VillagePlace.entries.forEach { place -> assertEquals(VillagePhase.LOST, play(1, place) { it }.phase, "$place") }
    }

    @Test
    fun theMapsFitTheirFrame() {
        VillagePlace.entries.forEach { place ->
            val map = place.map
            val spots = map.roads.flatMap { it.points } + map.posts + map.air?.points.orEmpty()
            assertTrue(spots.all { it.x in 0.0..Village.MAP.toDouble() && it.y in 0.0..Village.MAP.toDouble() }, "$place")
            assertEquals(1, map.roads.map { it.points.last() }.toSet().size, "$place has one gate")
            assertEquals(map.posts.size, map.posts.toSet().size)
            assertEquals(Village.WAVES, place.waves.size)
            assertTrue(place.waves.last().any { it.first == place.noble }, "$place ends with its Noble")
            assertTrue(place.waves.dropLast(1).flatten().none { it.first.noble })
        }
    }

    private fun walk(place: VillagePlace, foe: VillageFoe, steps: Int, gone: Double = 0.0): Pair<VillageWalker, VillageWalker> {
        val walker = VillageWalker(0, foe, 1000.0, 1000.0, gone = gone)
        var run = Village.start(1, place = place).copy(phase = VillagePhase.FIGHT, walkers = listOf(walker), sent = 99, steps = 1)
        repeat(steps) { run = Village.tick(run) }
        return walker to run.walkers.single()
    }

    @Test
    fun mudSlowsAWalkerAndNotASureFootedOne() {
        val map = VillagePlace.MIRELANDS.map
        val mud = (0..map.roads.single().length.toInt()).first { map.muddy(map.roads.single().spot(it.toDouble())) && map.muddy(map.roads.single().spot(it + 40.0)) } + 2.0
        val bidoof = walk(VillagePlace.MIRELANDS, VillageFoe.BIDOOF, 10, mud).second.gone - mud
        val croagunk = walk(VillagePlace.MIRELANDS, VillageFoe.CROAGUNK, 10, mud).second.gone - mud
        assertEquals(VillageFoe.BIDOOF.speed * Village.MUD_PACE, bidoof, 0.01)
        assertEquals(VillageFoe.CROAGUNK.speed.toDouble(), croagunk, 0.01)
    }

    @Test
    fun aWalkerSlidesAfterABendInTheIcelands() {
        val bend = VillagePlace.ICELANDS.map.roads.single().bends.first()
        assertEquals(VillageFoe.BIDOOF.speed * Village.SLIDE_PACE, walk(VillagePlace.ICELANDS, VillageFoe.BIDOOF, 10, bend).second.gone - bend, 0.01)
    }

    @Test
    fun fliersTakeTheShortWayOverTheWater() {
        val map = VillagePlace.COASTLANDS.map
        assertTrue(assertNotNull(map.air).length < map.roads.single().length)
        var run = Village.begin(Village.start(1, place = VillagePlace.COASTLANDS).copy(wave = 2))
        run = Village.tick(run)
        assertEquals(-1, run.walkers.single().road)
    }

    @Test
    fun snorlaxStopsToEatAndArcanineSprints() {
        val (_, eating) = walk(VillagePlace.FIELDLANDS, VillageFoe.SNORLAX, 99)
        assertEquals(VillageFoe.SNORLAX.speed * 7.0, eating.gone, 3.0)
        assertTrue(Village.eating(eating))
        val (_, sprinting) = walk(VillagePlace.JUBILIFE, VillageFoe.ARCANINE, 60)
        assertEquals(VillageFoe.ARCANINE.speed * (5 + Village.SPRINT_PACE), sprinting.gone, 5.0)
    }

    @Test
    fun lilligantHealsTheOthers() {
        val hurt = VillageWalker(1, VillageFoe.CROAGUNK, 10.0, 100.0, gone = 100.0)
        var run = Village.start(1).copy(phase = VillagePhase.FIGHT, walkers = listOf(VillageWalker(0, VillageFoe.LILLIGANT, 900.0, 900.0, gone = 100.0), hurt), sent = 99, steps = 1)
        repeat(31) { run = Village.tick(run) }
        assertEquals(25.0, run.walkers.first { it.id == 1 }.hp, 0.01)
    }

    private fun oneHit(foe: VillageFoe, style: VillageStyle, beside: VillageWalker? = null): Double {
        val gone = (0..500).first { d -> Village.start(1).place.map.roads.single().spot(d.toDouble()).let { p -> val q = VillagePlace.JUBILIFE.map.posts[0]; kotlin.math.hypot(p.x - q.x, p.y - q.y) < 60 } }.toDouble()
        val walker = VillageWalker(0, foe, 1000.0, 1000.0, gone = gone)
        val run = Village.start(1).copy(
            phase = VillagePhase.FIGHT, sent = 99, steps = 1, walkers = listOfNotNull(walker, beside?.copy(gone = gone - 200)),
            stands = listOf(VillageStand(VillageDefender.OSHAWOTT, 0, style = style)),
        )
        return 1000.0 - Village.tick(run).walkers.first { it.id == 0 }.hp
    }

    @Test
    fun strongStyleGoesThroughArmour() {
        assertEquals(15.0, oneHit(VillageFoe.BIDOOF, VillageStyle.EVEN), 0.01)
        assertEquals(12.0, oneHit(VillageFoe.BRONZOR, VillageStyle.EVEN), 0.01)
        assertEquals(6.0, oneHit(VillageFoe.BRONZOR, VillageStyle.AGILE), 0.01)
        assertEquals(25.5, oneHit(VillageFoe.BRONZOR, VillageStyle.STRONG), 0.01)
    }

    @Test
    fun aBeatenElectrodeStillBurstsAtTheGate() {
        val road = VillagePlace.JUBILIFE.map.roads.single()
        fun after(gone: Double): VillageRun {
            val post = VillagePlace.JUBILIFE.map.posts.indices.minBy { i -> val q = VillagePlace.JUBILIFE.map.posts[i]; road.spot(gone).let { p -> kotlin.math.hypot(p.x - q.x, p.y - q.y) } }
            val run = Village.start(1).copy(phase = VillagePhase.FIGHT, sent = 99, steps = 1, walkers = listOf(VillageWalker(0, VillageFoe.ELECTRODE, 1.0, 1000.0, gone = gone)), stands = listOf(VillageStand(VillageDefender.ROWLET, post)))
            return Village.tick(run)
        }
        assertEquals(Village.GATE - Village.BURST_HARM, after(road.length - 60).gate)
        assertEquals(Village.GATE, after(road.length / 3).gate)
    }

    @Test
    fun theNightGoesOnUntilTheGateFalls() {
        val lights = Village.startNight(1, 25, false, emptySet(), known = VillageSurvey.tasks.size)
        val end = play(lights, ::thoughtful)
        assertEquals(VillagePhase.LOST, end.phase)
        assertTrue(end.cleared > Village.WAVES, "a night can pass the first Noble")
        val hard = Village.startNight(1, 25, false, VillageTrial.entries.toSet(), known = 0)
        assertEquals(Village.THIN_GATE, hard.gate)
        assertTrue(VillageDefender.GUEST !in Village.placeable(hard))
        assertTrue(hard.supplies < lights.supplies)
        assertTrue(play(hard, ::thoughtful).cleared < end.cleared)
    }

    @Test
    fun placesOpenOneAfterAnother() {
        var state = VillageState()
        assertEquals(listOf(VillagePlace.JUBILIFE), VillagePlace.entries.filter { state.open(it) })
        state = Village.record(state, play(2, plan = ::careful))
        assertEquals(listOf(VillagePlace.JUBILIFE, VillagePlace.FIELDLANDS), VillagePlace.entries.filter { state.open(it) })
        assertTrue(!state.nightOpen)
        val older = VillageState(best = 10, stars = 2, wins = 1)
        assertEquals(2, older.starsOf(VillagePlace.JUBILIFE))
        assertTrue(older.open(VillagePlace.FIELDLANDS), "a village held before the campaign counts")
    }

    @Test
    fun theSurveyCountsEachPokemonOnce() {
        var run = Village.begin(careful(Village.start(3, guestForm = 25)))
        var state = Village.record(VillageState(), run)
        while (run.phase == VillagePhase.FIGHT) {
            run = Village.tick(run)
            if (run.steps % 7 == 0) state = Village.record(state, run)
        }
        state = Village.record(Village.record(state, run), run)
        assertEquals(6, state.turned[VillageFoe.BIDOOF])
        assertEquals(6, state.guest[VillageFoe.BIDOOF])
        assertEquals(null, state.agile[VillageFoe.BIDOOF])
        state = Village.record(state, Village.start(4))
        assertEquals(6, state.turned[VillageFoe.BIDOOF])
    }

    @Test
    fun theSurveyEndsWithEveryTaskAndEveryPlace() {
        val all = VillageSurvey.foes.associateWith { 50 }
        val done = VillageState(turned = all, agile = all, guest = all, held = VillagePlace.entries.associateWith { 1 })
        assertEquals(VillageSurvey.tasks.size, VillageSurvey.done(done))
        assertTrue(VillageSurvey.complete(done))
        assertTrue(!VillageSurvey.complete(done.copy(held = done.held - VillagePlace.ICELANDS)))
        assertTrue(!VillageSurvey.complete(done.copy(agile = all - VillageFoe.SWINUB)))
        assertEquals(1.39, Village.hit(Village.start(1, known = 39), VillageStand(VillageDefender.ROWLET, 0)) / VillageDefender.ROWLET.hit, 0.001)
        val seen = VillagePlace.entries.flatMap { it.waves.flatten() }.map { it.first }.toSet()
        assertTrue(VillageSurvey.foes.all { it in seen }, "every surveyed Pokémon walks a road by day")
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
        val won = play(2, plan = ::careful)
        val once = Village.record(VillageState(), won)
        val twice = Village.record(once, won)
        assertEquals(Village.WAVES, once.best)
        assertEquals(1, twice.wins)
        assertEquals(once.stars, Village.record(twice, Village.start(9)).stars)
    }
}
