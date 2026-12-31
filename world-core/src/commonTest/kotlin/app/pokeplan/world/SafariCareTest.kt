package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json

class SafariCareTest {
    private val family = SafariFamily(listOf(SafariAnimal(130, founder = true)))

    @Test
    fun goodCareBreedsFirstStageAndStopsAtCapacity() {
        val after = SafariFamilies.advance(family, 0, 20 * 60_000L, active = true)
        assertEquals(listOf(130, 129, 129), after.animals.map { it.species })
        assertEquals(1, after.fed)
        assertEquals(1, after.clean)
    }

    @Test
    fun progressPausesWhenAwayOrCareIsPoor() {
        val partial = SafariFamilies.advance(family, 0, 2 * 60_000L, active = true)
        assertEquals(partial, SafariFamilies.advance(partial, 0, 100 * 60_000L, active = false))
        val hungry = partial.copy(fed = 1)
        val paused = SafariFamilies.advance(hungry, 0, 2 * 60_000L, active = true)
        assertEquals(partial.breedingMillis, paused.breedingMillis)
        val fed = SafariFamilies.tend(paused, SafariCare.FEED)
        val after = SafariFamilies.advance(fed, 0, 3 * 60_000L, active = true)
        assertEquals(listOf(130, 129), after.animals.map { it.species })
    }

    @Test
    fun progressIsIndependentOfTickSizeAndSurvivesSaving() {
        val one = SafariFamilies.advance(family, 2, 23 * 60_000L, active = true)
        var many = family
        repeat(23) { many = SafariFamilies.advance(many, 2, 60_000L, active = true) }
        assertEquals(one, many)
        assertEquals(one, Json.decodeFromString(SafariFamily.serializer(), Json.encodeToString(SafariFamily.serializer(), one)))
    }

    @Test
    fun tendingEachNeedRestoresOnlyThatNeed() {
        val poor = family.copy(fed = 0, clean = 0, cared = 0, enriched = 0)
        val fed = SafariFamilies.tend(poor, SafariCare.FEED)
        assertEquals(poor.copy(fed = 3), fed)
        assertEquals(poor.copy(clean = 3), SafariFamilies.tend(poor, SafariCare.CLEAN))
        assertEquals(poor.copy(cared = 3), SafariFamilies.tend(poor, SafariCare.CARE))
        assertEquals(poor.copy(enriched = 3), SafariFamilies.tend(poor, SafariCare.ENRICH))
    }

    @Test
    fun evolutionIsIndividualAndRequiresActiveGoodCare() {
        var home = SafariFamily(listOf(SafariAnimal(129, founder = true)))
        repeat(3) {
            home = SafariFamilies.advance(home, 2, 10 * 60_000L, active = true)
            SafariCare.entries.forEach { care -> home = SafariFamilies.tend(home, care) }
        }
        assertEquals(SafariFamilies.EVOLUTION_INTERVAL, home.animals.first().happyMillis)
        assertEquals(home, SafariFamilies.evolve(home, 1, 130))
        assertEquals(home, SafariFamilies.evolve(home, 0, 149))
        val unevolved = home.animals[1]
        val evolved = SafariFamilies.evolve(home, 0, 130)
        assertEquals(130, evolved.animals[0].species)
        assertEquals(0L, evolved.animals[0].happyMillis)
        assertEquals(unevolved, evolved.animals[1])
    }
}
