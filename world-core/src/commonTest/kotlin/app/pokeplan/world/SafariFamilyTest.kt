package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.serialization.json.Json

class SafariFamilyTest {
    @Test
    fun conversionSettlesAnUnfinishedDayOnceAndKeepsParkProgress() {
        val park = SafariPark(
            seed = 7,
            money = 400,
            jobs = mapOf(SafariWorker.MACHOP to 42),
            grown = setOf(SafariResident.MAGIKARP),
            shiny = setOf(SafariResident.MAGIKARP),
            team = setOf(SafariResident.MAGIKARP, SafariResident.DODUO),
            plots = mapOf(0 to SafariPlot(SafariPlace.POND, SafariResident.MAGIKARP), 1 to SafariPlot(SafariPlace.STALL)),
            egg = SafariEgg(SafariResident.MAGIKARP, 0, 700),
        )
        val day = Safari.tick(Safari.open(park, 8), 1_000)
        val converted = assertNotNull(SafariFamilies.convert(park, day, 700, 701))
        val books = assertNotNull(converted.day?.books)
        assertEquals(park.money + books.net, converted.park.money)
        assertEquals(park.team, converted.park.team)
        assertEquals(park.egg, converted.park.egg)
        assertEquals(42, converted.park.jobs[SafariWorker.MACHOP])
        assertEquals(mapOf(0 to SafariFamily(listOf(SafariAnimal(130, shiny = true, founder = true)))), converted.families)
        val world = WorldData(safari = converted.park, safariDay = converted.day)
        val loaded = Json.decodeFromString(WorldData.serializer(), Json.encodeToString(WorldData.serializer(), world))
        assertEquals(converted, SafariFamilies.convert(loaded.safari, loaded.safariDay, 700, 701))
    }

    @Test
    fun conversionDoesNotSettleAnUnrelatedDay() {
        val park = SafariPark(seed = 7)
        val staleDay = Safari.open(park, 8).copy(day = park.day + 1)
        assertNull(SafariFamilies.convert(park, staleDay, 700, 701))
    }

    @Test
    fun conversionWithoutAnOpenDayPreservesThePark() {
        val park = SafariPark(seed = 7)
        val converted = assertNotNull(SafariFamilies.convert(park, null, 700, 701))
        assertEquals(park.copy(discovered = setOf(SafariResident.NIDORAN_M.species, SafariResident.DODUO.species)), converted.park)
        assertNull(converted.day)
        assertEquals(setOf(0, 3), converted.families.keys)
    }

    @Test
    fun existingGrownShinyResidentBecomesAProtectedFounder() {
        val park = SafariPark(
            plots = mapOf(0 to SafariPlot(SafariPlace.POND, SafariResident.MAGIKARP)),
            grown = setOf(SafariResident.MAGIKARP),
            shiny = setOf(SafariResident.MAGIKARP),
        )
        val family = assertNotNull(SafariFamilies.fromPark(park, 0))
        assertEquals(listOf(SafariAnimal(130, shiny = true, founder = true)), family.animals)
        assertEquals(family, SafariFamilies.designate(family, 0, true))
        assertEquals(null, SafariFamilies.fromPark(park, 1))
        assertEquals(family, Json.decodeFromString(SafariFamily.serializer(), Json.encodeToString(SafariFamily.serializer(), family)))
    }

    @Test
    fun offspringStartAtTheFirstStageAndRespectCapacity() {
        var family = SafariFamily(listOf(SafariAnimal(130, founder = true)))
        repeat(4) { family = SafariFamilies.addOffspring(family, 0) }
        assertEquals(listOf(130, 129, 129), family.animals.map { it.species })
        repeat(4) { family = SafariFamilies.addOffspring(family, 1) }
        assertEquals(5, family.animals.size)
        repeat(4) { family = SafariFamilies.addOffspring(family, 2) }
        assertEquals(8, family.animals.size)
    }

    @Test
    fun onlyShiniesAndVisitorsTakeTheLastTwoPlaces() {
        var tauros = SafariFamily(listOf(SafariAnimal(127, founder = true)))
        repeat(12) { tauros = SafariFamilies.addOffspring(tauros, 2) }
        assertEquals(8, tauros.animals.size)
        assertEquals(false, SafariFamilies.breeds(tauros, 2, active = false))
        assertEquals(true, SafariFamilies.breeds(tauros, 2, active = true))
        repeat(4) { tauros = SafariFamilies.addOffspring(tauros, 2, shiny = true) }
        assertEquals(10, tauros.animals.size)
        assertEquals(false, SafariFamilies.breeds(tauros, 2, active = true))
        assertEquals(tauros, SafariFamilies.offerExtras(tauros).let { all -> all.copy(animals = all.animals.map { it.copy(available = false) }) })
        assertEquals(listOf(true, true), SafariFamilies.offerExtras(tauros).animals.takeLast(2).map { it.shiny && !it.available })
    }

    @Test
    fun aRegionalVisitorAlwaysHasAPlaceAndKeepsItsForm() {
        var vulpix = SafariFamily(listOf(SafariAnimal(37, founder = true)))
        assertEquals(vulpix, SafariFamilies.welcome(vulpix, 1, "vulpix-alola"))
        repeat(12) { vulpix = SafariFamilies.addOffspring(vulpix, 2, shiny = it % 2 == 0) }
        assertEquals(9, vulpix.animals.size)
        val joined = SafariFamilies.welcome(vulpix, 2, "vulpix-alola")
        assertEquals(10, joined.animals.size)
        assertEquals(joined, SafariFamilies.welcome(joined, 2, "vulpix-alola"))
        assertEquals(false, SafariFamilies.canOffer(joined, 9))
        assertEquals(joined, Json.decodeFromString(SafariFamily.serializer(), Json.encodeToString(SafariFamily.serializer(), joined)))
        val ready = joined.copy(animals = joined.animals.map { it.copy(happyMillis = SafariFamilies.EVOLUTION_INTERVAL) })
        val evolved = SafariFamilies.evolve(ready, 9, 38)
        assertEquals("ninetales-alola", evolved.animals[9].form)
        assertEquals(38, SafariFamilies.missing(evolved))
        assertEquals(emptyList(), SafariFamilies.visitors(evolved))
    }

    @Test
    fun invitingAVisitorPaysOnceAndFillsTheFieldGuide() {
        val park = SafariPark(
            seed = 7, money = 50_000, levels = mapOf(SafariPlace.ROCKS to 2), plots = mapOf(0 to SafariPlot(SafariPlace.ROCKS, SafariResident.TAUROS)),
        )
        val start = SafariProgress(park, mapOf(0 to assertNotNull(SafariFamilies.fromPark(park, 0))), SafariLive())
        val one = SafariContinuous.welcome(start, 0, "tauros-paldea-blaze-breed")
        assertEquals(30_000, one.park.money)
        assertEquals(one, SafariContinuous.welcome(one, 0, "tauros-paldea-blaze-breed"))
        assertEquals(one, SafariContinuous.welcome(one, 0, "vulpix-alola"))
        assertEquals(true, 10251 in one.park.discovered)
        val poor = SafariContinuous.welcome(one, 0, "tauros-paldea-aqua-breed")
        assertEquals(poor, SafariContinuous.welcome(poor, 0, "tauros-paldea-combat-breed"))
        assertEquals(14, SafariFamilies.guideSpecies.count { it > 10_000 })
        SafariFamilies.guideSpecies.forEach { SafariFamilies.guideName(it) }
    }

    @Test
    fun aFullHomeStillHopesForAShinyWhileOpenButNeverWhileAway() {
        val full = SafariFamily(List(8) { SafariAnimal(127, founder = it == 0) })
        val all = SafariCare.entries.toSet()
        fun run(active: Boolean) = SafariFamilies.advance(full, 2, 1_000 * SafariFamilies.BREEDING_INTERVAL, true, all, countsForEgg = active, seed = 7)
        assertEquals(8, run(false).animals.size)
        val open = run(true)
        assertEquals(10, open.animals.size)
        assertEquals(2, open.animals.count { it.shiny })
        assertEquals(open, run(true))
    }

    @Test
    fun facesGroupOrdinaryDuplicatesButShowEveryShinyAndVisitor() {
        val family = SafariFamily(listOf(
            SafariAnimal(37, founder = true), SafariAnimal(37), SafariAnimal(38), SafariAnimal(37, shiny = true), SafariAnimal(37, shiny = true),
            SafariAnimal(37, form = "vulpix-alola"), SafariAnimal(37),
        ))
        assertEquals(listOf(3, 1, 1, 1, 1), SafariFamilies.faces(family).map { it.second })
        assertEquals(family.animals.size, SafariFamilies.faces(family).sumOf { it.second })
    }

    @Test
    fun offersKeepOneOfEachStageEvenAfterEvolutionAndLegacyOffers() {
        val family = SafariFamily(listOf(
            SafariAnimal(34, founder = true),
            SafariAnimal(33, available = true),
            SafariAnimal(32, happyMillis = SafariFamilies.EVOLUTION_INTERVAL),
            SafariAnimal(32),
            SafariAnimal(32, shiny = true),
        ))
        assertEquals(family, SafariFamilies.catch(family, 1))
        assertEquals(0, SafariPass.offered(mapOf(0 to family)))
        val extras = SafariFamilies.offerExtras(family)
        assertEquals(listOf(false, false, true, true, false), extras.animals.map { it.available })
        val evolved = SafariFamilies.evolve(extras, 2, 33)
        assertEquals(false, evolved.animals[2].available)
        val kept = SafariFamilies.catch(evolved, 3)
        assertEquals(setOf(32, 33, 34), kept.animals.map { it.species }.toSet())
        val pair = SafariFamily(listOf(SafariAnimal(32, happyMillis = SafariFamilies.EVOLUTION_INTERVAL), SafariAnimal(32, available = true)))
        assertEquals(0, SafariPass.offered(mapOf(0 to SafariFamilies.evolve(pair, 0, 33))))
        assertEquals(listOf(false, false), SafariFamilies.evolve(pair, 0, 33).animals.map { it.available })
    }

    @Test
    fun onlyDesignatedUnprotectedAnimalsCanBeCaught() {
        val family = SafariFamily(listOf(
            SafariAnimal(129, founder = true, available = true),
            SafariAnimal(129, shiny = true, available = true),
            SafariAnimal(129),
        ))
        assertEquals(family, SafariFamilies.catch(family, 0))
        assertEquals(family, SafariFamilies.catch(family, 1))
        assertEquals(family, SafariFamilies.catch(family, 2))
        val designated = SafariFamilies.designate(family, 2, true)
        assertEquals(2, SafariFamilies.catch(designated, 2).animals.size)
        assertEquals(family, SafariFamilies.designate(designated, 2, false))
    }
}
