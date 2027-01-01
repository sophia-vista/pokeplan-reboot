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
