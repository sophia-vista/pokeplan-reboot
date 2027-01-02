package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.world.SafariWishKind
import app.pokeplan.world.SafariWish
import app.pokeplan.app.world.safariDismissPrizes
import app.pokeplan.app.world.safariGrant
import app.pokeplan.app.world.safariCamp
import app.pokeplan.app.world.safariAdvance
import app.pokeplan.app.world.safariAutoOffer
import app.pokeplan.app.world.safariOfferExtras
import app.pokeplan.app.world.safariProtectAll
import app.pokeplan.app.world.safariConvert
import app.pokeplan.app.world.safariDismissReport
import app.pokeplan.app.world.safariEvolve
import app.pokeplan.app.world.safariGates
import app.pokeplan.app.world.safariPass
import app.pokeplan.app.world.safariSave
import app.pokeplan.app.world.safariSettleAway
import app.pokeplan.app.world.safariCare
import app.pokeplan.world.Safari
import app.pokeplan.world.SafariComforts
import app.pokeplan.world.SafariIdle
import app.pokeplan.world.SafariPark
import app.pokeplan.world.SafariPlace
import app.pokeplan.world.SafariPlot
import app.pokeplan.world.SafariResident
import app.pokeplan.world.SafariWorker
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.datetime.TimeZone

class SafariConversionTest {
    private var now = 1_700_000_000_000L
    private val storage = MemoryStorage()
    private fun store() = GameStore(storage, { now }, TimeZone.UTC, Random(5))

    @Test
    fun unfinishedDayAndFamiliesAreSavedAndRewardedOnce() {
        val s = store().also { it.start("Red", 25) }
        val grass = SafariPlace.TALL_GRASS
        s.safariCamp { park ->
            park.copy(
                plots = mapOf(0 to SafariPlot(grass, SafariResident.NIDORAN_M), 1 to SafariPlot(grass, SafariResident.NIDORAN_F)),
                levels = mapOf(grass to 1),
                team = setOf(SafariResident.NIDORAN_M, SafariResident.NIDORAN_F),
                care = listOf(SafariResident.NIDORAN_M, SafariResident.NIDORAN_F).associateWith { app.pokeplan.world.SafariComfort(things = setOf(app.pokeplan.world.SafariThing.RED_PLANT), toy = app.pokeplan.world.SafariThing.TIRE, toyMillis = 60_000) },
            )
        }
        val day = Safari.open(s.data.world.safari, now).copy(troubles = emptyList())
        s.safariSave(day)
        val inventory = s.data.player.inventory
        val money = s.data.world.safari.money

        assertTrue(s.safariConvert())
        val books = assertNotNull(s.data.world.safariDay?.books)
        val prize = assertNotNull(books.prize)
        assertEquals(money + books.net, s.data.world.safari.money)
        assertEquals(inventory[prize] + 1, s.data.player.inventory[prize])
        assertEquals(inventory["berry-sweet"] + 3, s.data.player.inventory["berry-sweet"])
        assertEquals(setOf(0, 1), s.data.world.safariFamilies?.keys)

        val saved = s.data
        val reloaded = store()
        assertEquals(saved.world.safariFamilies, reloaded.data.world.safariFamilies)
        assertTrue(reloaded.safariConvert())
        assertEquals(saved.world, reloaded.data.world)
        assertEquals(saved.player.inventory, reloaded.data.player.inventory)
    }

    @Test
    fun alreadySettledDayIsNotPaidAgain() {
        val s = store().also { it.start("Red", 25); it.safariCamp { park -> park } }
        val day = Safari.tick(Safari.open(s.data.world.safari, now), Safari.OPEN_MILLIS)
        s.safariSave(day)
        val park = s.data.world.safari
        val inventory = s.data.player.inventory

        assertTrue(s.safariConvert())
        assertEquals(park.copy(discovered = s.data.world.safari.discovered, idleRetired = true), s.data.world.safari)
        assertEquals(inventory, s.data.player.inventory)
        assertEquals(setOf(0, 3), s.data.world.safariFamilies?.keys)
    }

    @Test
    fun offersRespectScopeAndOnlyNewbornDuplicatesAreAutomatic() {
        val s = store().also { it.start("Red", 25) }
        assertTrue(s.safariConvert())
        fun offers(store: GameStore) = store.data.world.safariFamilies.orEmpty().mapValues { entry ->
            entry.value.animals.map { it.available }
        }
        now += 300_000
        s.safariSettleAway()
        s.safariOfferExtras(0)
        assertEquals(listOf(false, true), offers(s)[0])
        assertEquals(listOf(false, false), offers(s)[3])
        s.safariOfferExtras(null)
        assertEquals(listOf(false, true), offers(s)[3])
        s.safariProtectAll()
        s.safariAutoOffer(true)
        val loaded = store()
        now += 300_000
        loaded.safariSettleAway()
        assertEquals(listOf(false, false, true), offers(loaded)[0])
        loaded.safariProtectAll()
        assertTrue(offers(loaded).values.flatten().none { it })
        assertFalse(store().data.world.safariLive!!.autoOffer)
    }

    @Test
    fun absenceCompletesAStartedTicketOnce() {
        val s = store().also { it.start("Red", 25) }
        assertTrue(s.safariConvert())
        s.safariGates(true)
        val before = s.data.world.safari.money
        now += 9_000
        s.safariAdvance(9_000, active = true)
        assertEquals(before, s.data.world.safari.money)
        now += 6 * SafariIdle.HOUR
        s.safariSettleAway()
        s.safariSettleAway()
        val guests = assertNotNull(s.data.world.safariLive).guests.toInt()
        assertTrue(guests > 0)
        assertEquals(before + guests * Safari.ticket(s.data.world.safari), s.data.world.safari.money)
    }

    @Test
    fun continuousProgressIsSavedAndSettlesAwayOnce() {
        val s = store().also { it.start("Red", 25) }
        assertTrue(s.safariConvert())
        s.safariPass(true)
        s.safariGates(true)
        val before = s.data.world.safari.money
        s.safariAdvance(60_000, active = true)
        val park = s.data.world.safari
        val guests = assertNotNull(s.data.world.safariLive).guests
        assertTrue(guests > 0)
        assertEquals(before + guests.toInt() * Safari.ticket(park), park.money)
        val saved = s.data.world
        val reloaded = store()
        assertEquals(saved, reloaded.data.world)
        now += SafariIdle.AWAY_MILLIS
        reloaded.safariSettleAway()
        assertTrue(reloaded.data.world.safari.money > saved.safari.money)
        val report = assertNotNull(reloaded.data.world.safariLive?.lastReport)
        assertEquals(assertNotNull(reloaded.data.world.safariLive).guests - guests, report.guests.toLong())
        assertTrue(report.guests > 0)
        assertTrue(report.earned > 0)
        val settled = reloaded.data.world
        reloaded.safariSettleAway()
        assertEquals(settled, reloaded.data.world)
        reloaded.safariDismissReport()
        assertEquals(null, reloaded.data.world.safariLive?.lastReport)
    }

    @Test
    fun rollbackCannotReplayGuestsEvenAfterActivePlayAndReload() {
        val s = store().also { it.start("Red", 25) }
        assertTrue(s.safariConvert())
        s.safariGates(true)
        now += 6 * SafariIdle.HOUR
        s.safariSettleAway()
        val paidAt = now
        now -= 6 * SafariIdle.HOUR
        s.safariSettleAway()
        s.safariAdvance(15_000, true)
        assertEquals(paidAt, s.data.world.safariLive?.settledAt)
        val paid = s.data.world.safari.money
        val guests = assertNotNull(s.data.world.safariLive).guests
        now = paidAt
        val reloaded = store()
        reloaded.safariSettleAway()
        assertEquals(paid, reloaded.data.world.safari.money)
        assertEquals(guests, reloaded.data.world.safariLive?.guests)
        now += 6 * SafariIdle.HOUR
        reloaded.safariSettleAway()
        assertTrue(assertNotNull(reloaded.data.world.safariLive).guests > guests)
    }

    @Test
    fun evolutionRecordsTheChosenSpeciesImmediately() {
        val s = store().also { it.start("Red", 25) }
        assertTrue(s.safariConvert())
        now += SafariIdle.HOUR
        s.safariSettleAway()
        s.safariEvolve(0, 0, 34)
        assertFalse(34 in s.data.world.safari.discovered)
        s.safariEvolve(0, 0, 33)
        assertTrue(33 in store().data.world.safari.discovered)
    }

    @Test
    fun awaySettlementCapsTimeAndRespectsClosedGates() {
        val s = store().also { it.start("Red", 25) }
        assertTrue(s.safariConvert())
        s.safariGates(true)
        val startMoney = s.data.world.safari.money
        now += 48 * SafariIdle.HOUR
        s.safariSettleAway()
        val report = assertNotNull(s.data.world.safariLive?.lastReport)
        assertEquals(SafariIdle.AWAY_MILLIS, report.millis)
        assertTrue(report.capped)
        assertTrue(s.data.world.safari.money > startMoney)
        val cappedMoney = s.data.world.safari.money
        s.safariSettleAway()
        assertEquals(cappedMoney, s.data.world.safari.money)

        val closed = GameStore(MemoryStorage(), { now }, TimeZone.UTC, Random(5)).also { it.start("Red", 25) }
        assertTrue(closed.safariConvert())
        closed.safariGates(false)
        val closedMoney = closed.data.world.safari.money
        now += SafariIdle.HOUR
        closed.safariSettleAway()
        assertEquals(closedMoney, closed.data.world.safari.money)
        assertEquals(0, assertNotNull(closed.data.world.safariLive?.lastReport).guests)
        assertEquals(0L, closed.data.world.safariLive?.guests)
    }

    @Test
    fun legacyIdleTakingsArePaidOnceAndCleared() {
        val s = store().also { it.start("Red", 25) }
        val legacy = SafariPark(seed = 9, day = 4, money = 100, lastNet = 200, takenFrom = now - 12 * SafariIdle.HOUR)
        s.update { it.copy(world = it.world.copy(safari = legacy)) }
        assertTrue(s.safariConvert())
        assertEquals(130, s.data.world.safari.money)
        assertEquals(30, s.data.world.safariLive?.lastReport?.earned)
        val converted = s.data.world
        assertTrue(s.safariConvert())
        assertEquals(converted, s.data.world)
        assertEquals(0, SafariIdle.takings(converted.safari, now))
        now += SafariIdle.HOUR
        s.safariSettleAway()
        assertTrue(s.data.world.safari.money >= 130)
        val settledPark = s.data.world.safari
        assertEquals(settledPark, SafariIdle.collect(settledPark, now + 24 * SafariIdle.HOUR))
    }

    @Test
    fun movingAndTemporarilyClearingAHomeKeepsItsFamily() {
        val s = store().also { it.start("Red", 25) }
        assertTrue(s.safariConvert())
        s.safariAdvance(300_000, active = true)
        val family = assertNotNull(s.data.world.safariFamilies?.get(0))
        assertEquals(2, family.animals.size)

        s.safariCamp { Safari.swap(it, 0, 1) }
        assertEquals(family, s.data.world.safariFamilies?.get(1))
        s.safariCamp { Safari.clear(it, 1) }
        assertEquals(family, s.data.world.safariSpareFamilies[SafariResident.NIDORAN_M])
        val reloaded = store()
        reloaded.safariCamp { Safari.settleIn(it, SafariResident.NIDORAN_M, 1) }
        assertEquals(family, reloaded.data.world.safariFamilies?.get(1))
        assertTrue(reloaded.data.world.safariSpareFamilies.isEmpty())
    }

    @Test
    fun clearingTheLastResidentClosesTheGates() {
        val s = store().also { it.start("Red", 25) }
        assertTrue(s.safariConvert())
        s.safariGates(true)
        assertTrue(s.data.world.safariLive?.open == true)
        s.safariCamp { Safari.clear(it, 0) }
        assertTrue(s.data.world.safariLive?.open == true)
        s.safariCamp { Safari.clear(it, 3) }
        assertFalse(s.data.world.safariLive?.open == true)
        assertEquals(0L, s.data.world.safariLive?.arrivalMillis)
    }

    @Test
    fun aMealTrainsChanseyAndSurvivesReload() {
        val s = store().also { it.start("Red", 25) }
        assertTrue(s.safariConvert())
        s.safariAdvance(10 * 60_000L, active = true)
        val money = s.data.world.safari.money
        repeat(2) { s.safariCare { it.copy(park = SafariComforts.serve(it.park, SafariResident.DODUO, SafariComforts.favourite(it.park, SafariResident.DODUO))) } }
        assertEquals(1, s.data.world.safari.jobs[SafariWorker.CHANSEY])
        assertEquals(money - SafariComforts.MEAL_PRICE, s.data.world.safari.money)
        assertEquals(5, Safari.mood(s.data.world.safari, 3))
        assertEquals(s.data.world, store().data.world)
    }

    @Test
    fun staffRemainderSurvivesReloadBetweenGuests() {
        val s = store().also { it.start("Red", 25) }
        s.safariCamp { it.copy(jobs = mapOf(SafariWorker.MACHOP to 40)) }
        assertTrue(s.safariConvert())
        s.safariGates(true)
        fun owed(store: GameStore) = assertNotNull(store.data.world.safariLive).let { it.guests.toInt() * 12 % 100 to it.staffHundredths }
        now += 12 * SafariIdle.HOUR
        s.safariSettleAway()
        owed(s).let { (expected, kept) -> assertEquals(expected, kept) }
        val reloaded = store()
        now += 12 * SafariIdle.HOUR
        reloaded.safariSettleAway()
        owed(reloaded).let { (expected, kept) -> assertEquals(expected, kept) }
    }

    @Test
    fun aGrantedWishAndDismissedPrizesAreSaved() {
        val s = store().also { it.start("Red", 25) }
        s.safariCamp { it.copy(wish = SafariWish(SafariWishKind.MEET, resident = SafariResident.DODUO)) }
        assertTrue(s.safariConvert())
        val before = s.data.world.safari.money
        s.safariGrant()
        s.safariGrant()
        assertEquals(before + 20, s.data.world.safari.money)
        assertEquals(before + 20, store().data.world.safari.money)
        s.update { it.copy(world = it.world.copy(safariLive = it.world.safariLive?.copy(lastPrize = "moon-stone", lastMew = true))) }
        s.safariDismissPrizes()
        assertEquals(null, store().data.world.safariLive?.lastPrize)
        assertFalse(store().data.world.safariLive!!.lastMew)
    }

    @Test
    fun continuousParkPrizeIsPaidOnlyOnceAfterReload() {
        val s = store().also { it.start("Red", 25) }
        val residents = listOf(SafariResident.NIDORAN_M, SafariResident.NIDORAN_F, SafariResident.DODUO, SafariResident.MAGIKARP)
        s.safariCamp { park ->
            park.copy(team = residents.toSet(), plots = residents.mapIndexed { i, resident -> i to SafariPlot(resident.home, resident) }.toMap())
        }
        assertTrue(s.safariConvert())
        s.safariGates(true)
        val before = s.data.player.inventory
        now += SafariIdle.HOUR
        s.safariSettleAway()
        assertEquals(before, s.data.player.inventory)
        s.safariAdvance(10 * 60_000, active = true)
        val prize = assertNotNull(s.data.world.safariLive?.lastPrize)
        assertEquals(before[prize] + 1, s.data.player.inventory[prize])
        assertEquals(before["berry-sweet"] + 3, s.data.player.inventory["berry-sweet"])
        val after = s.data.player.inventory
        val reloaded = store()
        reloaded.safariAdvance(10 * 60_000, active = true)
        assertEquals(after, reloaded.data.player.inventory)
    }
}
