package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SafariContinuousTest {
    private val park = SafariPark(seed = 7)
    private val family = SafariFamily(listOf(SafariAnimal(129, founder = true), SafariAnimal(129, available = true)))
    private val start = SafariProgress(park, mapOf(0 to family), SafariLive(open = true))

    @Test
    fun ticketsPayOnlyWhileOpen() {
        val after = SafariContinuous.advance(start, 3 * 60_000, active = true)
        assertTrue(after.live.guests > 0)
        assertEquals(park.money + after.live.guests.toInt() * Safari.ticket(park), after.park.money)
        val closed = start.copy(live = start.live.copy(open = false))
        assertEquals(park.money, SafariContinuous.advance(closed, 3 * 60_000, active = true).park.money)
    }

    @Test
    fun awayTimeSettlesOpenParkIncomeAndGrowth() {
        val after = SafariContinuous.advance(start, SafariIdle.AWAY_MILLIS, active = false)
        assertTrue(after.live.guests > 0)
        assertTrue(after.park.money > park.money)
        assertEquals((after.live.guests / SafariContinuous.GUESTS_PER_FAME).toInt(), after.park.fame)
        assertTrue(after.births >= 1)
        assertTrue(after.park.discovered.contains(SafariResident.NIDORAN_M.species))
        val closed = start.copy(live = start.live.copy(open = false))
        val closedAfter = SafariContinuous.advance(closed, SafariIdle.AWAY_MILLIS, active = false)
        assertEquals(park.money, closedAfter.park.money)
        assertTrue(closedAfter.births >= 1)
    }

    @Test
    fun happyGuestsBuildReputation() {
        val after = SafariContinuous.advance(start, 10 * 60_000, active = true)
        assertTrue(after.park.fame > 0)
        assertEquals((after.live.guests / SafariContinuous.GUESTS_PER_FAME).toInt(), after.park.fame)
        assertTrue(after.park.lastNet > 0)
        val empty = start.copy(families = mapOf(0 to family.copy(animals = emptyList())))
        assertEquals(0, SafariContinuous.advance(empty, 10 * 60_000, active = true).park.fame)
    }

    @Test
    fun safariPassNeedsOfferedResidentsAndProtectsFounders() {
        val founder = mapOf(0 to SafariFamily(listOf(SafariAnimal(129, founder = true))))
        assertEquals(0, SafariPass.demandPercent(park, founder))
        assertEquals(0, SafariPass.offered(founder))
        val noOffer = SafariContinuous.advance(start.copy(families = founder, live = SafariLive(open = true, safariPass = true)), 60_000, active = true)
        assertEquals(0L, noOffer.live.passGuests)
        assertEquals(1, noOffer.families.getValue(0).animals.size)
        assertTrue(noOffer.families.getValue(0).animals.single().founder)
        assertTrue(noOffer.caught.isEmpty())

        val home = SafariFamily(listOf(SafariAnimal(129, founder = true), SafariAnimal(129, shiny = true), SafariAnimal(129, available = true)))
        val families = mapOf(0 to home)
        assertEquals(1, SafariPass.offered(families))
        assertEquals(25, SafariPass.demandPercent(park, families))
        assertEquals(5, SafariPass.price(park, families))
        val after = SafariContinuous.advance(SafariProgress(park, families, SafariLive(open = true, safariPass = true)), 15 * 60_000L, active = true)
        assertTrue(after.live.passGuests > 0)
        assertTrue(after.caught.isNotEmpty())
        assertTrue(after.families.getValue(0).animals.any { it.founder })
        assertTrue(after.families.getValue(0).animals.any { it.shiny })
        assertTrue(after.families.getValue(0).animals.none { it.available })
    }

    @Test
    fun awayGuestsDoNotCatchUnavailableResidents() {
        val home = SafariFamily(listOf(SafariAnimal(129, founder = true), SafariAnimal(129)))
        val families = mapOf(0 to home)
        val after = SafariContinuous.advance(SafariProgress(park, families, SafariLive(open = true, safariPass = true)), 15 * 60_000L, active = false)
        assertTrue(after.caught.isEmpty())
        assertTrue(after.families.getValue(0).animals.any { it.founder })
        assertTrue(after.families.getValue(0).animals.size >= 2)
    }

    @Test
    fun legacyAdmissionBecomesSafariPass() {
        val old = SafariLive(admission = SafariAdmission.PREMIUM)
        assertTrue(old.migrated().safariPass)
        assertEquals(SafariAdmission.SIGHTSEEING, old.migrated().admission)
    }

    @Test
    fun partitioningTimeDoesNotChangeTheResult() {
        val safari = start.copy(live = start.live.copy(safariPass = true))
        val whole = SafariContinuous.advance(safari, 600_000, active = true)
        var split = safari
        repeat(120) { split = SafariContinuous.advance(split, 5_000, active = true) }
        assertEquals(whole, split)
        val awayWhole = SafariContinuous.advance(safari, 600_000, active = false)
        var awaySplit = safari
        repeat(120) { awaySplit = SafariContinuous.advance(awaySplit, 5_000, active = false) }
        assertEquals(awayWhole, awaySplit)
    }

    @Test
    fun staffCaresFromTheStartAndManualCareTrainsHelpers() {
        val park = park.copy(jobs = mapOf(SafariWorker.MACHOP to 39))
        val home = family.copy(clean = 1)
        val start = SafariProgress(park, mapOf(0 to home), SafariLive())
        val tended = SafariContinuous.tend(start, 0, SafariCare.CLEAN)
        assertEquals(40, tended.park.jobs[SafariWorker.MACHOP])
        assertEquals(tended, SafariContinuous.tend(tended, 0, SafariCare.CLEAN))

        val later = SafariContinuous.advance(start, 20 * 60_000L, active = true)
        assertTrue(minOf(later.families.getValue(0).fed, later.families.getValue(0).clean) >= SafariFamilies.CARE_GOOD)
        val away = SafariContinuous.advance(start, 60 * 60_000L, active = false)
        assertTrue(minOf(away.families.getValue(0).fed, away.families.getValue(0).clean) >= SafariFamilies.CARE_GOOD)
        assertEquals(39, away.park.jobs[SafariWorker.MACHOP])
    }

    @Test
    fun staffStagesAddAParkBonus() {
        val base = SafariContinuous.staffBonus(park)
        val trained = park.copy(jobs = mapOf(SafariWorker.CHANSEY to 40))
        assertEquals(base + 2, SafariContinuous.staffBonus(trained))
        val after = SafariContinuous.advance(start.copy(park = trained), 10 * 60_000, true)
        val guests = after.live.guests.toInt()
        assertEquals(guests * 12 % 100, after.live.staffHundredths)
        assertEquals(park.money + guests * 6 + guests * 12 / 100, after.park.money)
    }

    @Test
    fun offlineCarePreservesLegacyEggTimeAndStartsNewbornsAtZero() {
        val home = SafariFamily(listOf(SafariAnimal(32, founder = true, happyMillis = 60_000)))
        val away = SafariContinuous.advance(start.copy(families = mapOf(0 to home)), 3_600_000, false, 700)
        assertEquals(listOf(60_000L, 0L, 0L), away.families.getValue(0).animals.map { SafariFamilies.eggProgress(it) })
        val almost = SafariContinuous.advance(away, 9 * 60_000L - 1, true, 700, 701)
        assertNull(almost.park.egg)
        assertNotNull(SafariContinuous.advance(almost, 1, true, 700, 701).park.egg)
    }

    @Test
    fun confirmationIgnoresTimersButDetectsAChangedFamily() {
        val later = SafariFamilies.advance(family, 0, 10_000, true)
        assertEquals(SafariFamilies.roster(family), SafariFamilies.roster(later))
        assertTrue(SafariFamilies.roster(family) != SafariFamilies.roster(SafariFamilies.catch(later, 1)))
        assertTrue(SafariFamilies.roster(family) != SafariFamilies.roster(SafariFamilies.designate(later, 1, false)))
    }

    @Test
    fun guideIncludesLaterEvolutionsAndRecordsMewOnce() {
        assertTrue(SafariFamilies.guideSpecies.containsAll(listOf(147, 148, 149, 212, Safari.MEW_SPECIES)))
        val converted = assertNotNull(SafariFamilies.convert(park.copy(mew = true), null, 700, 701))
        assertTrue(Safari.MEW_SPECIES in converted.park.discovered)
        val known = start.copy(park = SafariFamilies.record(park, start.families), live = start.live.copy(safariPass = true))
        val after = SafariContinuous.advance(known, 15 * 60_000L, true)
        assertEquals(listOf(129), after.caught)
        assertTrue(after.newDiscoveries.isEmpty())
    }

    @Test
    fun photoAndLookoutRaiseDemandOnlyWhenThereAreOffers() {
        val shows = park.copy(plots = park.plots + (1 to SafariPlot(SafariPlace.PHOTO)) + (2 to SafariPlot(SafariPlace.LOOKOUT)))
        assertEquals(35, SafariPass.demandPercent(shows, start.families))
        assertEquals(0, SafariPass.demandPercent(shows, emptyMap()))
        assertEquals(SafariPass.price(park, start.families), SafariPass.price(shows, start.families))
    }

    @Test
    fun homesTakeTurnsToLeaveSixEggsADay() {
        fun home(resident: SafariResident) = SafariFamily(listOf(SafariAnimal(resident.species, founder = true)))
        val initial = SafariProgress(park, mapOf(0 to home(SafariResident.NIDORAN_M), 3 to home(SafariResident.DODUO)), SafariLive())
        val almost = SafariContinuous.advance(initial, SafariContinuous.EGG_CARE_MILLIS - 1, true, 700, 701)
        assertNull(almost.park.egg)
        assertNull(SafariContinuous.advance(almost, 60_000, false, 700).park.egg)
        var state = SafariContinuous.advance(almost, 1, true, 700, 701)
        assertEquals(state.park.egg, SafariContinuous.advance(state, 60_000, true, 700, 702).park.egg)
        val from = mutableListOf<Int>()
        repeat(60) {
            state.park.egg?.let { egg -> from += egg.plot; state = state.copy(park = Safari.takeEgg(state.park, 700)) }
            state = SafariContinuous.advance(state, 60_000, true, 700, 701)
        }
        assertEquals(listOf(0, 3, 0, 3, 0, 3), from)
        assertEquals(0, Safari.eggsLeft(state.park, 701))
        assertNull(SafariContinuous.advance(state, 1, true, 700, 700).park.egg)
        assertNotNull(SafariContinuous.advance(state, 1, true, 700, 702).park.egg)
    }

    @Test
    fun eggSelectionDoesNotDependOnTickSize() {
        val first = SafariFamily(listOf(SafariAnimal(32, founder = true, happyMillis = 60_000)))
        val second = SafariFamily(listOf(SafariAnimal(84, founder = true, happyMillis = 120_000)))
        val start = SafariProgress(park, mapOf(0 to first, 3 to second), SafariLive())
        val whole = SafariContinuous.advance(start, 15 * 60_000L, true, 700, 701)
        var split = start
        repeat(15) { split = SafariContinuous.advance(split, 60_000L, true, 700, 701) }
        assertEquals(3, whole.park.egg?.plot)
        assertEquals(whole, split)
    }

    @Test
    fun theDailyPrizeNeedsTwentyGuestsAndStaysUntilDismissed() {
        val residents = listOf(SafariResident.NIDORAN_M, SafariResident.NIDORAN_F, SafariResident.DODUO, SafariResident.MAGIKARP)
        val park = park.copy(plots = residents.mapIndexed { i, r -> i to SafariPlot(r.home, r) }.toMap())
        var state = SafariProgress(park, park.plots.keys.associateWith { SafariFamilies.fromPark(park, it)!! }, SafariLive(open = true))
        while (state.live.guests < SafariContinuous.PRIZE_GUESTS - 1) state = SafariContinuous.advance(state, 1_000, true, 700, 701)
        assertNull(state.live.lastPrize)
        while (state.live.guests < SafariContinuous.PRIZE_GUESTS) state = SafariContinuous.advance(state, 1_000, true, 700, 701)
        val prize = assertNotNull(state.live.lastPrize)
        val later = SafariContinuous.advance(state.copy(prize = null), 20 * 60_000L, true, 700, 701)
        assertEquals(prize, later.live.lastPrize)
        assertNull(later.prize)
    }

    @Test
    fun aCompleteLineRunsFromTheFirstStageToALastOne() {
        fun of(vararg species: Int) = SafariFamily(species.map { SafariAnimal(it) })
        assertTrue(SafariFamilies.complete(of(32, 33, 34)))
        assertTrue(!SafariFamilies.complete(of(32, 34)))
        assertTrue(SafariFamilies.complete(of(128)))
        assertTrue(SafariFamilies.complete(of(133, 134)))
    }

    @Test
    fun theFamilyNamesWhatItStillNeeds() {
        fun family(vararg species: Int) = SafariFamily(species.map { SafariAnimal(it) })
        assertEquals(33, SafariFamilies.missing(family(32)))
        assertEquals(34, SafariFamilies.missing(family(32, 33)))
        assertEquals(null, SafariFamilies.missing(family(32, 33, 34)))
        assertEquals(0, SafariContinuous.familyPercent(family(32)))
        assertEquals(45, SafariContinuous.familyPercent(family(32, 33, 34)))
    }
}
