package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

class SafariTest {
    private val fresh = SafariPark(seed = 7)
    private val rich = fresh.copy(money = 100_000, fame = 100)

    private fun helped(park: SafariPark, seed: Long, skill: Double = 1.0): SafariDay {
        val random = Random(seed)
        var day = Safari.open(park, seed)
        while (!day.over) {
            day = Safari.tick(day, 500)
            if (random.nextDouble() < skill) for (worker in SafariWorker.entries) day = Safari.send(day, Safari.next(day, worker))
        }
        return day
    }

    @Test
    fun everyResidentHasAReachableFriendAndANeighbourToAvoid() {
        SafariResident.entries.forEach { r ->
            assertTrue(r.home.home && r.friend != r)
            assertTrue(r.foe != r.home && r.foe != r.friend.home, r.name)
        }
        assertEquals(30, SafariResident.invitations.map { Dex.lineRoot(it.species) }.toSet().size)
        assertEquals(listOf(6, 6, 5, 5, 4, 4), (0..5).map { stars -> SafariResident.invitations.count { it.stars == stars } })
        assertEquals(setOf(1, 2), Safari.neighbours(0).toSet())
        assertEquals(setOf(1, 2, 5), Safari.neighbours(3).toSet())
    }

    @Test
    fun aFriendLiftsTheMoodAndANoisyPlaceLowersIt() {
        assertEquals(2, Safari.mood(fresh, 3))
        val together = Safari.swap(fresh, 3, 1)
        assertEquals(3, Safari.mood(together, 1))
        val loud = Safari.settleIn(together.copy(team = together.team + SafariResident.PARAS), SafariResident.PARAS, 3)
        assertEquals(2, Safari.mood(loud, 1))
        assertEquals(3, Safari.mood(loud.copy(levels = mapOf(SafariPlace.MEADOW to 1)), 1))
        assertTrue(Safari.guests(together) >= Safari.guests(fresh))
    }

    @Test
    fun aResidentIsInvitedOnceAndMovesFreely() {
        val invited = Safari.invite(fresh, SafariResident.NIDORAN_F, 1)
        assertEquals(fresh.money - 40, invited.money)
        assertEquals(invited, Safari.invite(invited, SafariResident.NIDORAN_F, 5))
        val moved = Safari.settleIn(invited, SafariResident.NIDORAN_F, 5)
        assertNull(moved.plots[1])
        assertEquals(SafariResident.NIDORAN_F, moved.plots[5]?.resident)
        assertEquals(moved.money, Safari.settleIn(Safari.clear(moved, 5), SafariResident.NIDORAN_F, 2).money)
        assertEquals(fresh, Safari.invite(fresh, SafariResident.DRATINI, 1))
        assertEquals(fresh, Safari.build(fresh, SafariPlace.LOOKOUT, 1))
    }

    @Test
    fun aStallIsPaidOnceAndCanMove() {
        val one = Safari.build(rich, SafariPlace.STALL, 1)
        val moved = Safari.setUp(one, SafariPlace.STALL, 4)
        assertEquals(one.money, moved.money)
        assertEquals(listOf(4), moved.plots.filterValues { it.place == SafariPlace.STALL }.keys.toList())
        val two = Safari.build(moved, SafariPlace.STALL, 1)
        assertEquals(2, two.plots.values.count { it.place == SafariPlace.STALL })
        assertEquals(two, Safari.build(two, SafariPlace.STALL, 6))
    }

    @Test
    fun aWorkerIsBusyUntilTheJobIsDoneAndAMissOnlyCostsRating() {
        val park = fresh
        val day = Safari.open(park, 3).copy(troubles = listOf(SafariTrouble(SafariJob.TIDY, 0, 0, 1_000), SafariTrouble(SafariJob.TIDY, 1, 0, 2_000)), millis = 2_500)
        val sent = Safari.send(day, 0)
        assertTrue(sent.busy(SafariWorker.MACHOP))
        assertEquals(sent, Safari.send(sent, 1))
        val later = Safari.tick(sent, Safari.WORK_MILLIS)
        assertNotNull(Safari.send(later, 1).troubles[1].sentAt)
        val good = Safari.close(park, helped(park, 9), 700, 1).second.books!!
        val missed = Safari.close(park, Safari.tick(Safari.open(park, 9), Safari.OPEN_MILLIS), 700, 1).second.books!!
        assertEquals(good.net, missed.net)
        assertTrue(good.rating > missed.rating && missed.rating >= 1)
    }

    @Test
    fun aDayIsPaidOnce() {
        val (park, day) = Safari.close(fresh, helped(fresh, 4), 700, 1)
        assertEquals(2, park.day)
        assertEquals(park to day, Safari.close(park, day, 700, 1))
        assertEquals(park, Safari.close(park, day.copy(books = null), 700, 1).first)
        assertEquals(fresh, Safari.close(fresh, Safari.open(fresh, 4), 700, 1).first)
    }

    @Test
    fun aHappyHomeLeavesOneEggAWeek() {
        var park = Safari.swap(fresh, 3, 1)
        fun play(week: Long) { park = Safari.close(park, helped(park, park.day.toLong()), week, week).first }
        play(700); play(700)
        assertNull(park.egg)
        play(700)
        assertEquals(SafariResident.DODUO, park.egg?.resident)
        assertEquals(1, park.egg?.plot)
        assertEquals(6, Safari.swap(park, 1, 6).egg?.plot)
        repeat(8) { play(700) }
        park = Safari.takeEgg(park, 700)
        assertEquals(park, Safari.takeEgg(park, 700))
        repeat(8) { play(700); play(693); play(706) }
        assertNull(park.egg)
        play(707)
        assertNotNull(park.egg)
    }

    @Test
    fun aShinyResidentBringsGuestsAndTakings() {
        val plain = Safari.swap(rich.copy(team = rich.team + SafariResident.KANGASKHAN), 3, 1).let { Safari.settleIn(it, SafariResident.KANGASKHAN, 2) }
        val sparkling = plain.copy(shiny = setOf(SafariResident.KANGASKHAN))
        assertEquals(Safari.guests(plain) + Safari.SHINY_GUESTS, Safari.guests(sparkling))
        val books = Safari.close(sparkling, helped(sparkling, 2), 700, 1).second.books!!
        assertEquals(((books.tickets + books.stalls) * 0.1).roundToInt(), books.shiny)
        val parks = (1L..400L).map { seed -> SafariResident.entries.fold(rich.copy(seed = seed)) { p, r -> Safari.invite(p, r, 0) } }
        println("SAFARI shiny: ${parks.count { it.shiny.isNotEmpty() }} of 400 parks with all residents, mean ${parks.map { it.shiny.size }.average()}")
        assertTrue(parks.count { it.shiny.isNotEmpty() } in 200..340)
    }

    @Test
    fun theParkSurvivesASave() {
        val park = Safari.build(Safari.invite(rich, SafariResident.SCYTHER, 2), SafariPlace.STALL, 5)
        val day = Safari.send(Safari.tick(Safari.open(park, 8), 9_000), 0)
        val world = WorldData(safari = park, safariDay = day)
        assertEquals(world, Json.decodeFromString(WorldData.serializer(), Json.encodeToString(WorldData.serializer(), world)))
    }

    @Test
    fun helpersGrowWithTheirJobsAndWorkFaster() {
        assertEquals(66, Safari.species(fresh, SafariWorker.MACHOP))
        assertEquals(5_000, Safari.open(fresh, 3).workMillis(SafariWorker.MACHOP))
        val seasoned = fresh.copy(jobs = mapOf(SafariWorker.MACHOP to 150, SafariWorker.CHANSEY to 40))
        assertEquals(68, Safari.species(seasoned, SafariWorker.MACHOP))
        assertEquals(242, Safari.species(seasoned, SafariWorker.CHANSEY))
        val day = Safari.open(seasoned, 3)
        assertEquals(listOf(4_000, 3_200, 5_000, 5_000), SafariWorker.entries.map(day::workMillis))
        val almost = fresh.copy(jobs = SafariWorker.entries.associateWith { 39 })
        val (after, closed) = Safari.close(almost, helped(almost, 9), 700, 1)
        assertEquals(closed.books!!.evolved, SafariWorker.entries.filter { after.jobs.getValue(it) >= 40 })
        assertTrue(closed.books!!.evolved.isNotEmpty())
    }

    @Test
    fun aResidentGrowsAfterFiveHappyDays() {
        val park = Safari.swap(fresh, 3, 1)
        assertEquals(park, Safari.grow(park, SafariResident.DODUO))
        val ready = park.copy(happyDays = mapOf(SafariResident.DODUO to Safari.GROW_DAYS))
        val grown = Safari.grow(ready, SafariResident.DODUO)
        assertEquals(85, Safari.species(grown, SafariResident.DODUO))
        assertEquals(Safari.pay(ready) + 1, Safari.pay(grown))
        assertEquals(grown, Safari.grow(grown, SafariResident.DODUO))
        SafariResident.entries.mapNotNull { r -> r.grows?.let { r.species to it } }.forEach { (from, to) ->
            assertTrue(Dex.evolutionsFrom(from).any { it.to == to }, "$from to $to")
        }
    }

    @Test
    fun eventsAndVisitorsAreFixedByParkAndDay() {
        val days = (2..400).map { fresh.copy(day = it) }
        assertEquals(days.map(Safari::event), days.map(Safari::event))
        ParkEvent.entries.forEach { e -> assertTrue(days.count { Safari.event(it) == e } in 15..60, e.name) }
        ParkVisitor.entries.forEach { v -> assertTrue(days.count { Safari.visitor(it) == v } in 5..45, v.name) }
        assertNull(Safari.event(SafariPark(day = 9)))
    }

    @Test
    fun aParkSavedBeforeTheSecondSliceStillLoads() {
        val old = Json.decodeFromString(SafariPark.serializer(), """{"seed":7,"day":3,"money":200}""")
        assertTrue(old.jobs.isEmpty() && old.grown.isEmpty() && old.happyDays.isEmpty())
    }

    private fun value(park: SafariPark): Double = Safari.guests(park) * (Safari.ticket(park) + 2.0 * park.plots.values.count { it.place == SafariPlace.STALL }) -
        Safari.pay(park) - Safari.upkeep(park) + (if (Safari.met(park)) Safari.wishPays(park) else 0) + Safari.homes(park).sumOf { Safari.mood(park, it) } + 3 * park.plots.size

    private fun arrange(start: SafariPark): SafariPark {
        var park = start
        repeat(3) {
            for (plot in 0 until Safari.PLOTS) {
                val options = listOf(park) + park.team.map { Safari.settleIn(park, it, plot) } + park.built.keys.map { Safari.setUp(park, it, plot) } + (0 until Safari.PLOTS).map { Safari.swap(park, plot, it) }
                park = options.maxBy(::value)
            }
        }
        return park
    }

    private fun shop(start: SafariPark, careful: Boolean, random: Random): SafariPark {
        var park = start
        while (true) {
            val free = (0 until Safari.PLOTS).firstOrNull { it !in park.plots } ?: (0 until Safari.PLOTS).random(random)
            val options = SafariResident.entries.map { Safari.invite(park, it, free) } + SafariPlace.entries.map { Safari.build(park, it, free) } + SafariPlace.homes.map { Safari.improve(park, it) }
            val bought = options.filter { it.money < park.money }
            park = (if (careful) bought.minByOrNull { it.money }?.let { arrange(it) } else bought.randomOrNull(random)) ?: return park
        }
    }

    private class Run(val park: SafariPark, val finished: Int?, val idle: Int, val stars: List<Int?>, val nets: List<Int>, val eggs: Int, val broke: Int)

    private fun hundred(seed: Long, careful: Boolean, skill: Double): Run {
        val random = Random(seed)
        var park = SafariPark(seed = seed)
        var finished: Int? = null
        var idle = 0
        var eggs = 0
        var dry = 0
        val stars = MutableList<Int?>(Safari.STAR_FAME.size) { null }
        val nets = mutableListOf<Int>()
        repeat(100) { i ->
            park = shop(park, careful, random)
            if (careful) park = SafariResident.entries.fold(park, Safari::grow).let(::arrange)
            val done = park.team.containsAll(SafariResident.invitations) && SafariPlace.entries.all { Safari.placePrice(park, it) == null && Safari.levelPrice(park, it) == null }
            if (done && finished == null) finished = i + 1
            if (!done) idle = maxOf(idle, park.money)
            val (next, day) = Safari.close(park, helped(park, seed * 1_000 + i, skill), 700L + i / 7 * 7, 700L + i)
            park = next
            nets += day.books!!.net
            if (day.books!!.net <= 0) dry++
            if (park.egg != null) { eggs++; park = Safari.takeEgg(park, 700L + i / 7 * 7) }
            park.stars.let { s -> for (n in 0 until s) if (stars[n] == null) stars[n] = i + 1 }
            assertTrue(park.money >= 0)
        }
        return Run(park, finished, idle, stars, nets, eggs, dry)
    }

    @Test
    fun aHundredDaysNeitherStallNorRunAway() {
        for ((name, careful, skill) in listOf(Triple("careful", true, 0.5), Triple("careless", false, 0.03))) {
            val runs = (1L..6L).map { hundred(it, careful, skill) }
            println(
                "SAFARI $name: finished ${runs.map { it.finished }} stars ${runs.map { it.stars }} team ${runs.map { it.park.team.size }} net d1-10 ${runs.map { it.nets.take(10).average().toInt() }} " +
                    "d41-50 ${runs.map { it.nets.subList(40, 50).average().toInt() }} d91-100 ${runs.map { it.nets.takeLast(10).average().toInt() }} money ${runs.map { it.park.money }} idle ${runs.map { it.idle }} eggs ${runs.map { it.eggs }} shiny ${runs.map { it.park.shiny.size }}",
            )
            runs.forEach { run ->
                assertEquals(0, run.broke, "no day ends with nothing earned")
                assertTrue(run.eggs <= 15)
                assertTrue(run.idle < 2_000, "there is always something to save for: ${run.idle}")
                assertTrue(run.nets.max() < 500, "takings stay in bounds")
                if (careful) assertTrue((run.finished ?: 101) >= 45, "finished on ${run.finished}")
                assertTrue(run.park.team.size >= if (careful) 18 else 10)
            }
        }
    }

    @Test
    fun aThreeStarDayGivesOnePrizeADate() {
        val full = fresh.copy(plots = fresh.plots + (0 until 8).filter { it !in fresh.plots }.associateWith { SafariPlot(SafariPlace.PHOTO) })
        val park = SafariPlace.entries.filter { !it.home }.asSequence()
            .flatMap { place -> (1L..200L).asSequence().map { full.copy(seed = it, plots = full.plots.mapValues { p -> if (p.value.resident == null) SafariPlot(place) else p.value }) } }
            .first { Safari.close(it, helped(it, 9), 700, 5).second.books!!.rating == Safari.PRIZE_RATING }
        val (after, day) = Safari.close(park, helped(park, 9), 700, 5)
        assertEquals(Safari.prize(park), day.books!!.prize)
        assertEquals(5L, after.prizeDate)
        val again = Safari.close(after.copy(day = park.day, wish = park.wish), helped(park, 9), 700, 5)
        assertEquals(null, again.second.books!!.prize)
        val back = Safari.close(after.copy(day = park.day, wish = park.wish), helped(park, 9), 700, 4)
        assertEquals(null, back.second.books!!.prize)
        val missed = Safari.close(park, Safari.tick(Safari.open(park, 9), Safari.OPEN_MILLIS), 700, 5)
        assertEquals(null, missed.second.books!!.prize)
    }

    private val perfect = SafariPark(
        seed = 7, fame = 1_000, team = SafariResident.entries.toSet(), levels = SafariPlace.homes.associateWith { Safari.LEVEL_MOST },
        plots = listOf(
            2 to SafariResident.MAGIKARP, 3 to SafariResident.GOLDEEN, 4 to SafariResident.PARAS, 5 to SafariResident.CUBONE,
            6 to SafariResident.RHYHORN, 7 to SafariResident.PINSIR, 9 to SafariResident.NIDORINO, 10 to SafariResident.NIDORINA,
            11 to SafariResident.NIDORAN_M, 12 to SafariResident.TANGELA, 13 to SafariResident.DODUO, 14 to SafariResident.PSYDUCK,
            15 to SafariResident.TAUROS, 16 to SafariResident.KANGASKHAN, 17 to SafariResident.VENONAT, 18 to SafariResident.NIDORAN_F,
            19 to SafariResident.SCYTHER, 20 to SafariResident.EXEGGCUTE, 22 to SafariResident.DRATINI, 23 to SafariResident.SLOWPOKE,
        ).associate { (plot, r) -> plot to SafariPlot(r.home, r) },
    )

    @Test
    fun evolvedInvitationsAreRetiredButOldFamiliesCanStillMove() {
        assertEquals(rich, Safari.invite(rich, SafariResident.NIDORINA, 1))
        val old = rich.copy(team = rich.team + SafariResident.NIDORINA)
        assertEquals(old, Safari.invite(old, SafariResident.NIDORAN_F, 1))
        assertEquals(SafariResident.NIDORINA, Safari.settleIn(old, SafariResident.NIDORINA, 1).plots[1]?.resident)
        val full = rich.copy(fame = 200)
        for (resident in SafariResident.invitations - full.team) {
            assertEquals(resident, Safari.invite(full, resident, 1).plots[1]?.resident)
        }
    }

    @Test
    fun zonesOpenWithStarsAndMapsStayApart() {
        assertEquals(24, Safari.ALL_PLOTS)
        assertEquals(setOf(9, 10), Safari.neighbours(8).toSet())
        assertEquals(setOf(5, 6), Safari.neighbours(7).toSet())
        val stars = listOf(0, 24, 60, 120, 200).map { fresh.copy(fame = it, money = 10_000) }
        assertEquals(listOf(8, 12, 16, 20, 24), stars.map { park -> (0 until Safari.ALL_PLOTS).count { Safari.isOpen(park, it) } })
        assertEquals(stars[0], Safari.invite(stars[0], SafariResident.NIDORAN_F, 8))
        assertEquals(SafariResident.NIDORAN_F, Safari.invite(stars[1], SafariResident.NIDORAN_F, 8).plots[8]?.resident)
    }

    @Test
    fun aMapShowsItsOwnPlotsAndHidesTheRest() {
        val park = Safari.settleIn(fresh.copy(fame = 24), SafariResident.DODUO, 9)
        assertEquals(setOf(0), Safari.page(park, 0).plots.keys)
        assertEquals(setOf(1), Safari.page(park, 1).plots.keys)
        val day = Safari.open(park, 3)
        assertEquals(day.troubles.size, Safari.page(day, 1).troubles.size)
        assertTrue(Safari.page(day, 1).troubles.all { it.plot in -1 until Safari.PLOTS })
    }

    @Test
    fun aBigParkDrawsMoreGuestsButNoMoreTroubles() {
        assertEquals(36, Safari.guestsMost(perfect))
        assertTrue(Safari.guests(perfect) > Safari.GUESTS_MOST)
        assertTrue(Safari.open(perfect, 3).troubles.size <= Safari.TROUBLES_MOST + 2)
        assertEquals(12, Safari.ticket(perfect))
    }

    @Test
    fun aRideIsBoughtOnceAndPaysWhileHappy() {
        val park = perfect.copy(money = 1_000)
        val ridden = Safari.addRides(park, SafariResident.TAUROS)
        assertEquals(600, ridden.money)
        assertEquals(ridden, Safari.addRides(ridden, SafariResident.TAUROS))
        assertEquals(park, Safari.addRides(park, SafariResident.PARAS))
        val day = helped(ridden, 9)
        val books = Safari.close(ridden, day, 700, 1).second.books!!
        assertEquals(if (Safari.offersRides(ridden, SafariResident.TAUROS)) day.guests else 0, books.rides)
    }

    @Test
    fun aPerfectParkBringsMewOnce() {
        assertEquals(0, Safari.unhappy(perfect))
        assertTrue(Safari.perfect(perfect))
        assertTrue(!Safari.perfect(perfect.copy(levels = emptyMap())))
        val (after, day) = Safari.close(perfect, helped(perfect, 9), 700, 1)
        assertTrue(day.books!!.mew && after.mew)
        assertTrue(!Safari.close(after, helped(after, 10), 700, 1).second.books!!.mew)
    }
}
