package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.world.villageNight
import app.pokeplan.app.world.villageSave
import app.pokeplan.app.world.villageStart
import app.pokeplan.world.Village
import app.pokeplan.world.VillageDefender
import app.pokeplan.world.VillageFoe
import app.pokeplan.world.VillagePlace
import app.pokeplan.world.VillageState
import app.pokeplan.world.VillageSurvey
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.datetime.TimeZone

class VillageStoreTest {
    private var now = 1_700_000_000_000L
    private val storage = MemoryStorage()
    private fun store() = GameStore(storage, { now }, TimeZone.UTC, Random(5))

    @Test
    fun aDefenceSurvivesLeavingAndPaysNothingOut() {
        val s = store().also { it.start("Red", 25) }
        val before = s.data.player
        val run = assertNotNull(s.villageStart().run)
        val placed = Village.place(run, VillageDefender.STARLY, 0)
        s.villageSave(placed)
        assertEquals(placed, store().data.world.village.run)
        assertEquals(before.coins, s.data.player.coins)
        assertEquals(before.inventory, s.data.player.inventory)
    }

    @Test
    fun anOlderDefenceCannotReplaceANewerOne() {
        val s = store().also { it.start("Red", 25) }
        val old = assertNotNull(s.villageStart().run)
        now += 1_000
        val fresh = assertNotNull(s.villageStart().run)
        s.villageSave(Village.place(old, VillageDefender.STARLY, 0))
        assertEquals(fresh, s.data.world.village.run)
    }

    @Test
    fun aLockedPlaceDoesNotStart() {
        val s = store().also { it.start("Red", 25) }
        assertEquals(null, s.villageStart(VillagePlace.FIELDLANDS).run)
        assertEquals(null, s.villageNight(emptySet()).run)
    }

    @Test
    fun theFullSurveyBringsEnamorusOnce() {
        val s = store().also { it.start("Red", 25) }
        val all = VillageSurvey.foes.associateWith { 50 }
        val almost = VillageState(turned = all, agile = all + (VillageFoe.BIDOOF to 19), guest = all, held = VillagePlace.entries.associateWith { 1 })
        s.update { it.copy(world = it.world.copy(village = almost)) }
        val run = assertNotNull(s.villageStart().run)
        assertEquals(VillageSurvey.tasks.size - 1, run.known)
        assertEquals(0, s.data.player.pokemon.count { it.speciesId == VillageSurvey.ENAMORUS })
        s.villageSave(run.copy(agile = mapOf(VillageFoe.BIDOOF to 1)))
        assertEquals(true, s.data.world.village.enamorus)
        s.villageSave(run.copy(agile = mapOf(VillageFoe.BIDOOF to 2)))
        assertEquals(1, s.data.player.pokemon.count { it.speciesId == VillageSurvey.ENAMORUS })
    }

    @Test
    fun aVillageSavedBeforeTheCampaignStillOpens() {
        val s = store().also { it.start("Red", 25) }
        s.update { it.copy(world = it.world.copy(village = VillageState(best = 10, stars = 3, wins = 2))) }
        assertEquals(VillagePlace.FIELDLANDS, store().villageStart(VillagePlace.FIELDLANDS).run?.place)
        assertEquals(3, s.data.world.village.starsOf(VillagePlace.JUBILIFE))
    }
}
