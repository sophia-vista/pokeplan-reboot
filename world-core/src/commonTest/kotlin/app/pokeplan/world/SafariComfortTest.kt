package app.pokeplan.world

import app.pokeplan.world.SafariResident.DODUO
import app.pokeplan.world.SafariResident.NIDORAN_M
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

class SafariComfortTest {
    private val park = SafariPark(seed = 7, money = 10_000)
    private val minute = 60_000L

    private fun start(park: SafariPark = this.park, open: Boolean = false) =
        SafariProgress(park, park.plots.keys.associateWith { SafariFamilies.fromPark(park, it)!! }, SafariLive(open = open))

    private fun cared(park: SafariPark): SafariPark {
        val fed = SafariComforts.serve(park, NIDORAN_M, SafariComforts.favourite(park, NIDORAN_M))
        return SafariComforts.play(SafariComforts.place(SafariComforts.buy(fed, SafariThing.RED_PLANT), NIDORAN_M, SafariThing.RED_PLANT), NIDORAN_M, SafariThing.TIRE)
    }

    @Test
    fun onlyTheFavouriteMealIsGreatAndItWearsOffInActivePlay() {
        val favourite = SafariComforts.favourite(park, NIDORAN_M)
        val other = SafariComforts.serve(park, NIDORAN_M, SafariTaste.entries.first { it != favourite })
        assertEquals(4, Safari.mood(other, 0))
        assertEquals(1, SafariComforts.of(other, NIDORAN_M).tried.size)
        val fed = SafariComforts.serve(other, NIDORAN_M, favourite)
        assertEquals(5, Safari.mood(fed, 0))
        assertEquals(park.money - 2 * SafariComforts.MEAL_PRICE, fed.money)
        assertEquals(fed, SafariComforts.serve(fed, NIDORAN_M, favourite))
        assertEquals(5, Safari.mood(SafariContinuous.advance(start(fed), SafariIdle.AWAY_MILLIS, false).park, 0))
        assertEquals(5, Safari.mood(SafariContinuous.advance(start(fed), SafariComforts.MEAL_MILLIS - 1, true).park, 0))
        assertEquals(4, Safari.mood(SafariContinuous.advance(start(fed), SafariComforts.MEAL_MILLIS, true).park, 0))
    }

    @Test
    fun thingsAreBoughtOnceAndFillTheHomesPlaces() {
        for (place in SafariPlace.homes) assertTrue(SafariThing.decor.count { place in it.suits } >= 2, place.name)
        val bought = SafariComforts.buy(SafariComforts.buy(park, SafariThing.RED_PLANT), SafariThing.PRETTY_FLOWERS)
        assertEquals(park.money - 300, bought.money)
        assertEquals(bought, SafariComforts.buy(bought, SafariThing.RED_PLANT))
        val out = SafariComforts.place(bought, NIDORAN_M, SafariThing.RED_PLANT)
        assertEquals(5, Safari.mood(out, 0))
        assertEquals(out, SafariComforts.place(out, NIDORAN_M, SafariThing.PRETTY_FLOWERS))
        assertEquals(5, Safari.mood(SafariComforts.place(out, DODUO, SafariThing.PRETTY_FLOWERS), 3))
        assertEquals(2, SafariComforts.slots(out.copy(levels = mapOf(SafariPlace.TALL_GRASS to 1)), NIDORAN_M))
        assertEquals(4, Safari.mood(SafariComforts.putAway(out, NIDORAN_M, SafariThing.RED_PLANT), 0))
        assertEquals(park, SafariComforts.place(park, NIDORAN_M, SafariThing.RED_PLANT))
    }

    @Test
    fun aToyGetsBoringAndAnotherOneHelps() {
        val playing = SafariComforts.play(park, NIDORAN_M, SafariThing.TIRE)
        assertEquals(5, Safari.mood(playing, 0))
        val bored = SafariContinuous.advance(start(playing), SafariComforts.TOY_MILLIS, true).park
        assertEquals(4, Safari.mood(bored, 0))
        assertEquals(bored, SafariComforts.play(bored, NIDORAN_M, SafariThing.TIRE))
        assertEquals(5, Safari.mood(SafariComforts.play(SafariComforts.buy(bored, SafariThing.SLIDE), NIDORAN_M, SafariThing.SLIDE), 0))
    }

    @Test
    fun aWholeFamilyIsGoodCompanyWithoutAFriendNextDoor() {
        val line = SafariFamily(listOf(32, 33, 34).map { SafariAnimal(it, founder = it == 34) })
        assertEquals(setOf(NIDORAN_M), SafariFamilies.record(park, mapOf(0 to line)).whole)
        assertEquals(5, Safari.mood(SafariFamilies.record(park, mapOf(0 to line)), 0))
        assertFalse(SafariComforts.whole(SafariFamily(listOf(SafariAnimal(115, founder = true)))))
    }

    @Test
    fun happierHomesHaveBabiesAndEggsSooner() {
        val happy = cared(park)
        assertEquals(7, Safari.mood(happy, 0))
        assertEquals(4 * minute, SafariContinuous.birthMillis(happy, 0))
        assertEquals(5 * minute, SafariContinuous.birthMillis(park, 0))
        assertEquals(2, SafariContinuous.advance(start(happy), 4 * minute, true).families.getValue(0).animals.size)
        assertEquals(1, SafariContinuous.advance(start(), 4 * minute, true).families.getValue(0).animals.size)
        assertEquals(0, assertNotNull(SafariContinuous.advance(start(happy), 8 * minute, true, 700, 701).park.egg).plot)
        assertNull(SafariContinuous.advance(start(), 8 * minute, true, 700, 701).park.egg)
    }

    @Test
    fun aPicnicDoublesVisitorsForTwoMinutesThenRests() {
        assertEquals(park, SafariComforts.picnic(park, 0))
        val happy = cared(park)
        val on = SafariComforts.picnic(happy, 0)
        val families = start(on).families
        assertEquals(2 * SafariContinuous.guestsPerMinute(happy, families), SafariContinuous.guestsPerMinute(on, families), 0.001)
        assertEquals(SafariContinuous.guestsPerMinute(happy, families, false), SafariContinuous.guestsPerMinute(on, families, false), 0.001)
        val rested = SafariContinuous.advance(start(on), SafariComforts.PICNIC_MILLIS, true).park
        assertFalse(SafariComforts.picnicking(rested) || SafariComforts.canPicnic(rested, 0))
        assertEquals(0L, SafariContinuous.advance(start(on), SafariComforts.PICNIC_MILLIS + SafariComforts.PICNIC_REST, true).park.picnicMillis)
    }

    @Test
    fun aRequestCanBeSentHelpedOrIgnored() {
        val asked = SafariContinuous.advance(start(), SafariComforts.ASK_EVERY, true)
        val ask = assertNotNull(asked.live.ask)
        val worker = ask.kind.worker
        val sent = SafariComforts.send(asked)
        assertEquals(SafariComforts.ASK_TRAINS to park.money, sent.park.jobs[worker] to sent.park.money)
        assertEquals(asked, SafariComforts.help(asked))
        val joined = SafariComforts.join(asked)
        assertEquals(joined, SafariComforts.send(joined))
        val helped = (1..SafariComforts.ASK_TAPS).fold(joined) { now, _ -> SafariComforts.help(now) }
        assertNull(helped.live.ask)
        assertEquals(SafariComforts.ASK_TRAINS to park.money + SafariComforts.tip(park), helped.park.jobs[worker] to helped.park.money)
        val ignored = SafariContinuous.advance(asked, SafariComforts.ASK_STAYS, true)
        assertNull(ignored.live.ask)
        assertEquals(asked.park.money to asked.park.jobs, ignored.park.money to ignored.park.jobs)
        assertNull(SafariContinuous.advance(start(), SafariIdle.AWAY_MILLIS, false).live.ask)
    }

    @Test
    fun careIsSavedAndOldParksStillLoad() {
        val world = WorldData(safari = SafariComforts.picnic(cared(park), 0), safariLive = SafariContinuous.advance(start(), SafariComforts.ASK_EVERY, true).live)
        assertEquals(world, Json.decodeFromString(WorldData.serializer(), Json.encodeToString(WorldData.serializer(), world)))
        val old = Json.decodeFromString(SafariPark.serializer(), """{"seed":7,"day":3,"money":200}""")
        assertEquals(setOf(SafariThing.TIRE), old.things)
        assertEquals(4, Safari.mood(old, 0))
    }
}
