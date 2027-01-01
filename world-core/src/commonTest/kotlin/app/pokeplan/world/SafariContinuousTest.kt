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
    fun crowdedParkKeepsOneCoinPerGuestAtHomeAndAway() {
        val crowded = start.copy(
            park = park.copy(levels = mapOf(SafariPlace.TALL_GRASS to 2, SafariPlace.MEADOW to 2)),
            families = mapOf(0 to SafariFamily(List(8) { SafariAnimal(32) }), 3 to SafariFamily(List(8) { SafariAnimal(84) })),
        )
        for (active in listOf(true, false)) {
            val after = SafariContinuous.advance(crowded, 45_000, active)
            assertEquals(park.money + 3, after.park.money)
            assertEquals(3L, after.live.guests)
        }
    }

    @Test
    fun ticketsPayOnlyWhileOpen() {
        val after = SafariContinuous.advance(start, 45_000, active = true)
        assertEquals(3L, after.live.guests)
        val net = Safari.ticket(park) - (Safari.draw(park, SafariResident.NIDORAN_M) * 2 + Safari.upkeep(park) + 3) / 4
        assertEquals(park.money + 3 * net, after.park.money)
        val closed = start.copy(live = start.live.copy(open = false))
        assertEquals(park.money, SafariContinuous.advance(closed, 45_000, active = true).park.money)
    }

    @Test
    fun awayTimeSettlesOpenParkIncomeAndGrowth() {
        val after = SafariContinuous.advance(start, 6 * 60_000L, active = false)
        assertEquals(24L, after.live.guests)
        assertTrue(after.park.money > park.money)
        assertEquals(6, after.park.fame)
        assertTrue(after.births >= 1)
        assertTrue(after.park.discovered.contains(SafariResident.NIDORAN_M.species))
        val closed = start.copy(live = start.live.copy(open = false))
        val closedAfter = SafariContinuous.advance(closed, 6 * 60_000L, active = false)
        assertEquals(park.money, closedAfter.park.money)
        assertTrue(closedAfter.births >= 1)
    }

    @Test
    fun happyGuestsBuildReputation() {
        val after = SafariContinuous.advance(start, 60_000, active = true)
        assertEquals(1, after.park.fame)
        val net = Safari.ticket(park) - (Safari.draw(park, SafariResident.NIDORAN_M) * 2 + Safari.upkeep(park) + 3) / 4
        assertEquals(net * 4, after.park.lastNet)
        val empty = start.copy(families = mapOf(0 to family.copy(animals = emptyList())))
        assertEquals(0, SafariContinuous.advance(empty, 60_000, active = true).park.fame)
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
        assertTrue(SafariContinuous.staffBonus(trained) > base)
        val first = SafariContinuous.advance(start.copy(park = trained), 120_000, false)
        assertEquals(96, first.live.staffHundredths)
        val ninth = SafariContinuous.advance(first, 15_000, true)
        val normal = SafariContinuous.advance(start, 135_000, true)
        assertEquals(normal.park.money + 1, ninth.park.money)
        assertEquals(8, ninth.live.staffHundredths)
    }

    @Test
    fun offlineCarePreservesLegacyEggTimeAndStartsNewbornsAtZero() {
        val home = SafariFamily(listOf(SafariAnimal(32, founder = true, happyMillis = 60_000)))
        val away = SafariContinuous.advance(start.copy(families = mapOf(0 to home)), 3_600_000, false, 700)
        assertEquals(listOf(60_000L, 0L, 0L), away.families.getValue(0).animals.map { SafariFamilies.eggProgress(it) })
        val almost = SafariContinuous.advance(away, 14 * 60_000L - 1, true, 700)
        assertNull(almost.park.egg)
        assertNotNull(SafariContinuous.advance(almost, 1, true, 700).park.egg)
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
        val after = SafariContinuous.advance(known, 15 * 60_000L, false)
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
    fun takeHomeEggWaitsAndIsLimitedToOnePerWeek() {
        val home = SafariFamily(listOf(SafariAnimal(SafariResident.NIDORAN_M.species, founder = true)))
        val initial = SafariProgress(park, mapOf(0 to home), SafariLive())
        val almost = SafariContinuous.advance(initial, SafariContinuous.EGG_CARE_MILLIS - 1, true, 700)
        assertNull(almost.park.egg)
        assertNull(SafariContinuous.advance(almost, 60_000, false, 700).park.egg)
        val laid = SafariContinuous.advance(almost, 1, true, 700)
        assertEquals(SafariResident.NIDORAN_M, assertNotNull(laid.park.egg).resident)
        assertEquals(laid.park.egg, SafariContinuous.advance(laid, 60_000, true, 707).park.egg)
        val taken = laid.copy(park = Safari.takeEgg(laid.park, 700))
        assertNull(SafariContinuous.advance(taken, 1, true, 700).park.egg)
        assertNull(SafariContinuous.advance(taken, 1, true, 693).park.egg)
        assertNotNull(SafariContinuous.advance(taken, 1, true, 707).park.egg)
    }

    @Test
    fun eggSelectionDoesNotDependOnTickSize() {
        val first = SafariFamily(listOf(SafariAnimal(32, founder = true, happyMillis = 60_000)))
        val second = SafariFamily(listOf(SafariAnimal(84, founder = true, happyMillis = 120_000)))
        val start = SafariProgress(park, mapOf(0 to first, 3 to second), SafariLive())
        val whole = SafariContinuous.advance(start, 15 * 60_000L, true, 700)
        var split = start
        repeat(15) { split = SafariContinuous.advance(split, 60_000L, true, 700) }
        assertEquals(3, whole.park.egg?.plot)
        assertEquals(whole, split)
    }

    @Test
    fun aWellCaredForParkCanReachFiveStarsWithoutGoingBroke() {
        val families = park.plots.keys.mapNotNull { plot -> SafariFamilies.fromPark(park, plot)?.let { plot to it } }.toMap()
        var progress = SafariProgress(park, families, SafariLive(open = true))
        repeat(200) {
            progress = SafariContinuous.advance(progress, 60_000, active = true, week = 700)
            progress.families.keys.forEach { plot ->
                SafariCare.entries.forEach { care -> progress = SafariContinuous.tend(progress, plot, care) }
            }
            assertTrue(progress.park.money >= 0)
        }
        assertEquals(5, progress.park.stars)
        assertTrue(progress.park.money > park.money)
        assertTrue(progress.families.values.all { family -> family.animals.any { it.founder } })
    }
}
