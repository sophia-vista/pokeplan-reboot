package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SafariPaceTest {
    private class Run(val stars: List<Int?>, val bought: Int?, val mew: Int?, val money: List<Int>, val team: Int, val income: List<Int>)

    private fun keep(progress: SafariProgress, change: (SafariPark) -> SafariPark): SafariProgress {
        val before = progress.park
        val after = change(before)
        val held = progress.families.mapKeys { before.plots.getValue(it.key).resident }
        val families = after.plots.mapNotNull { (plot, home) ->
            home.resident?.let { resident -> held[resident] ?: SafariFamilies.fromPark(after, plot) }?.let { plot to it }
        }.toMap()
        return progress.copy(park = after, families = families)
    }

    private fun income(p: SafariProgress) = SafariContinuous.guestsPerMinute(p.park, p.families, false)

    private fun arrange(start: SafariProgress): SafariProgress {
        var best = start
        for (plot in best.park.plots.keys.toList()) for (to in 0 until Safari.ALL_PLOTS) {
            val moved = keep(best) { Safari.swap(it, plot, to) }
            val better = Safari.unhappy(moved.park) < Safari.unhappy(best.park) ||
                Safari.unhappy(moved.park) == Safari.unhappy(best.park) && income(moved) > income(best)
            if (better) best = moved
        }
        return best
    }

    private fun shop(start: SafariProgress, careful: Boolean, random: Random): SafariProgress {
        var state = start
        while (true) {
            val park = state.park
            val free = (0 until Safari.ALL_PLOTS).firstOrNull { it !in park.plots && Safari.isOpen(park, it) }
            val places = if (free == null) emptyList() else SafariResident.invitations.map { Safari.invite(park, it, free) } + SafariPlace.entries.map { Safari.build(park, it, free) }
            val options = (places + SafariPlace.homes.map { Safari.improve(park, it) } + Safari.RIDERS.map { Safari.addRides(park, it) } + SafariThing.entries.map { SafariComforts.buy(park, it) }).filter { it.money < park.money }
            val pick = (if (careful) options.maxByOrNull { it.money } else options.randomOrNull(random)) ?: return state
            state = keep(state) { pick }
        }
    }

    private fun care(start: SafariProgress): SafariProgress {
        var park = start.park
        for (plot in Safari.homes(park)) {
            val resident = park.plots.getValue(plot).resident!!
            val comfort = SafariComforts.of(park, resident)
            val favourite = SafariComforts.favourite(park, resident)
            if (comfort.mealMillis == 0L) park = SafariComforts.serve(park, resident, if (favourite in comfort.tried) favourite else SafariTaste.entries.first { it !in comfort.tried })
            SafariThing.decor.filter { SafariComforts.likes(resident, it) }.forEach { park = SafariComforts.place(park, resident, it) }
            if (comfort.toyMillis == 0L) SafariThing.toys.firstOrNull { SafariComforts.canPlay(park, resident, it) }?.let { park = SafariComforts.play(park, resident, it) }
            park = SafariComforts.picnic(park, plot)
        }
        return (1..SafariComforts.ASK_TAPS).fold(SafariComforts.join(start.copy(park = park))) { now, _ -> SafariComforts.help(now) }
    }

    private fun play(seed: Long, careful: Boolean, minutes: Int, days: Int): Run {
        val random = Random(seed)
        val park = SafariPark(seed = seed)
        var state = SafariProgress(park, park.plots.keys.associateWith { SafariFamilies.fromPark(park, it)!! }, SafariLive(open = true, safariPass = careful, autoOffer = careful))
        val stars = MutableList<Int?>(Safari.STAR_FAME.size) { null }
        var bought: Int? = null
        var mew: Int? = null
        val money = mutableListOf<Int>()
        val income = mutableListOf<Int>()
        for (day in 1..days) {
            repeat(minutes) {
                state = shop(state, careful, random)
                if (careful) {
                    state = SafariContinuous.grant(state)
                    state = care(state)
                    state = state.copy(families = state.families.mapValues { (_, family) ->
                        if (SafariFamilies.complete(family)) family else {
                            val have = family.animals.map { it.species }.toSet()
                            val next = family.animals.indices.firstNotNullOfOrNull { i ->
                                val one = family.animals[i]
                                Dex.evolutionsFrom(one.species).firstOrNull { it.to !in have }?.takeIf { family.animals.count { it.species == one.species } > 1 && one.happyMillis >= SafariFamilies.EVOLUTION_INTERVAL }?.let { i to it.to }
                            }
                            if (next == null) family else SafariFamilies.evolve(family, next.first, next.second)
                        }
                    })
                }
                state = SafariContinuous.advance(state, 60_000, true, 700L + day / 7 * 7, 700L + day)
                if (state.park.egg != null) state = state.copy(park = Safari.takeEgg(state.park, 700L + day / 7 * 7))
            }
            if (careful) state = arrange(state)
            state = SafariContinuous.advance(state, SafariIdle.AWAY_MILLIS - minutes * 60_000L, false, 700L + day / 7 * 7)
            for (n in 0 until state.park.stars) if (stars[n] == null) stars[n] = day
            val done = state.park.things.size == SafariThing.entries.size && SafariPlace.entries.all { Safari.placePrice(state.park, it) == null && Safari.levelPrice(state.park, it) == null } && state.park.team.size >= 20
            if (done && bought == null) bought = day
            if (state.park.mew && mew == null) mew = day
            money += state.park.money
            income += SafariContinuous.incomePerMinute(state.park, state.families, state.live, false)
        }
        return Run(stars, bought, mew, money, state.park.team.size, income)
    }

    @Test
    fun fiveStarsTakeAboutTwoWeeksOfShortVisits() {
        for ((name, careful, minutes) in listOf(Triple("careful", true, 10), Triple("careless", false, 3))) {
            val runs = (1L..4L).map { play(it, careful, minutes, 42) }
            println("SAFARI $name: stars ${runs.map { it.stars }} all bought ${runs.map { it.bought }} mew ${runs.map { it.mew }} team ${runs.map { it.team }} money d7/14/28 ${runs.map { listOf(it.money[6], it.money[13], it.money[27]) }} income d1/7/14/28 ${runs.map { listOf(it.income[0], it.income[6], it.income[13], it.income[27]) }}")
            if (careful) runs.forEach { run ->
                assertTrue(run.stars[0]!! <= 3, "first star on ${run.stars[0]}")
                assertTrue(run.stars[4]!! in 11..18, "five stars on ${run.stars[4]}")
                assertTrue(run.bought == null || run.bought >= run.stars[4]!!, "nothing left to buy on ${run.bought}")
            } else runs.forEach { assertTrue(it.stars[2] != null, "a quick visitor still gets on") }
        }
    }

    @Test
    fun aNewHomeOrBabyNeverLowersIncome() {
        for (fame in Safari.STAR_FAME + 0) for (resident in SafariResident.invitations) for (plot in listOf(1, 2, 4)) {
            val base = SafariPark(seed = 7, fame = fame, money = 10_000)
            val families = base.plots.keys.associateWith { SafariFamilies.fromPark(base, it)!! }
            val bigger = Safari.invite(base, resident, plot)
            val grown = bigger.plots.keys.associateWith { SafariFamilies.fromPark(bigger, it)!! }
            val live = SafariLive()
            val before = SafariContinuous.incomePerMinute(base, families, live, false)
            val after = SafariContinuous.incomePerMinute(bigger, grown, live, false)
            assertTrue(after >= before, "$resident on $plot: $before to $after")
            val baby = grown.mapValues { SafariFamilies.addOffspring(it.value, 0) }
            assertTrue(SafariContinuous.incomePerMinute(bigger, baby, live, false) >= after, "$resident baby")
        }
    }

    @Test
    fun aWishPaysOnceAndTheNextComesWithTheParkClock() {
        val park = SafariPark(seed = 7, wish = SafariWish(SafariWishKind.MEET, resident = SafariResident.DODUO))
        val start = SafariProgress(park, park.plots.keys.associateWith { SafariFamilies.fromPark(park, it)!! }, SafariLive())
        val granted = SafariContinuous.grant(start)
        assertEquals(park.money + Safari.wishPays(park), granted.park.money)
        assertEquals(1, granted.park.fame)
        assertEquals(granted, SafariContinuous.grant(granted))
        val later = SafariContinuous.advance(granted, SafariContinuous.CLOCK_MILLIS, true)
        assertEquals(park.day + 1, later.park.day)
        assertTrue(SafariContinuous.wishWaits(later))
        assertEquals(park.day, SafariContinuous.advance(start, SafariIdle.AWAY_MILLIS, false).park.day)
    }

    @Test
    fun aDayAwayIsWorthAboutTenOpenMinutes() {
        val park = SafariPark(seed = 7)
        val families = park.plots.keys.associateWith { SafariFamily(List(3) { i -> SafariAnimal(park.plots.getValue(it).resident!!.species, founder = i == 0) }) }
        val start = SafariProgress(park, families, SafariLive(open = true))
        val here = SafariContinuous.advance(start, 10 * 60_000L, true).live.guests
        val away = SafariContinuous.advance(start, SafariIdle.AWAY_MILLIS, false).live.guests
        assertTrue(away in here - 2..here + 2, "$here here, $away away")
    }
}
