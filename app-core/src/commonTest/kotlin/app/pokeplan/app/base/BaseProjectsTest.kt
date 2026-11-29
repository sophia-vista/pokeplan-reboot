package app.pokeplan.app.base

import app.pokeplan.app.BaseWorld
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.base.BaseKinds
import app.pokeplan.base.ProjectStatus
import app.pokeplan.base.Recurrence
import app.pokeplan.base.RepeatKind
import app.pokeplan.core.reward.BaseEvent
import app.pokeplan.core.reward.Reward
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BaseProjectsTest {
    private val utc = TimeZone.UTC
    private val now = LocalDateTime(2026, 11, 7, 10, 0).toInstant(utc).toEpochMilliseconds()

    private class Counting : BaseWorld {
        var events = 0
        override fun base(event: BaseEvent): List<Reward>? { events++; return null }
    }

    private val storage = MemoryStorage()
    private val world = Counting()
    private val home = BaseStore(storage, FakeClock(now), world, utc, rng = Random(3))

    @Test
    fun aProjectIsANameAndAtMostABudgetAndStartsAsThinking() {
        val p = assertNotNull(home.addProject("  Air conditioner ", " about 600 ").record)
        assertEquals("Air conditioner", p.name)
        assertEquals("about 600", p.budget)
        assertEquals(ProjectStatus.THINKING, p.status)
        assertNull(p.mintRef)
        assertNotNull(home.addProject("Paint the hall").record)
        assertEquals(2, home.data.projects.size)
        assertNull(home.addProject("   ").record)
        assertEquals("Keep the name under 80 letters.", home.addProject("x".repeat(81)).refused)
        assertEquals(24, home.addProject("Sofa", "9".repeat(60)).record!!.budget.length)
    }

    @Test
    fun editingKeepsTheAssetOfferAndTheItemItMade() {
        val p = home.addProject("Air conditioner").record!!
        val area = home.data.areas.first().id
        val saved = home.updateProject(p.copy(name = "Aircon", status = ProjectStatus.PLANNED, areaId = area, targetDay = LocalDate(2027, 5, 1), note = "living room", mintRef = "tx-1", offered = true, assetId = "forged")).record!!
        assertEquals("Aircon", saved.name)
        assertEquals(ProjectStatus.PLANNED, saved.status)
        assertEquals("tx-1", saved.mintRef)
        assertFalse(saved.offered)
        assertNull(saved.assetId)
        assertNull(home.updateProject(p.copy(name = "")).record)
        assertEquals("That project is gone.", home.updateProject(p.copy(id = "none")).refused)
    }

    @Test
    fun theAssetOfferIsMadeOnceWhenDone() {
        val p = home.addProject("Air conditioner").record!!
        assertFalse(home.assetOffered(home.data.projects.single()))
        home.setProjectStatus(p.id, ProjectStatus.DONE)
        assertTrue(home.assetOffered(home.data.projects.single()))
        home.declineAsset(p.id)
        assertFalse(home.assetOffered(home.data.projects.single()))
        home.setProjectStatus(p.id, ProjectStatus.PLANNED)
        home.setProjectStatus(p.id, ProjectStatus.DONE)
        assertFalse(home.assetOffered(home.data.projects.single()), "not again after a no")
        assertTrue(home.data.assets.isEmpty())
        assertEquals("That project is already answered.", home.addProjectAsset(p.id).refused)
    }

    @Test
    fun addingAsAnAssetCopiesNameAreaAndDayAndMayAddOneSchedule() {
        val area = home.data.areas.first().id
        val p = home.addProject("Air conditioner").record!!
        home.updateProject(home.data.projects.single().copy(areaId = area, status = ProjectStatus.DONE))
        val asset = home.addProjectAsset(p.id, Recurrence(RepeatKind.YEARLY)).record!!
        assertEquals("Air conditioner", asset.name)
        assertEquals(area, asset.areaId)
        assertEquals(home.today, asset.purchaseDay)
        val schedule = home.data.schedules.single()
        assertEquals("Check Air conditioner", schedule.title)
        assertEquals(asset.id, schedule.assetId)
        assertEquals(LocalDate(2027, 11, 7), schedule.nextDue)
        val after = home.data.projects.single()
        assertEquals(asset.id, after.assetId)
        assertTrue(after.offered)
        assertEquals("That project is already answered.", home.addProjectAsset(p.id).refused)
        assertEquals(1, home.data.assets.size)
        home.deleteAsset(asset.id)
        assertNull(home.data.projects.single().assetId, "deleting the item clears the link, not the project")
    }

    @Test
    fun noScheduleIsTheDefault() {
        val p = home.addProject("Fan").record!!
        home.setProjectStatus(p.id, ProjectStatus.DONE)
        assertNotNull(home.addProjectAsset(p.id).record)
        assertTrue(home.data.schedules.isEmpty())
    }

    @Test
    fun aProjectNeverPaysOrTellsWorld() {
        val p = home.addProject("Air conditioner").record!!
        home.setProjectStatus(p.id, ProjectStatus.DONE)
        home.addProjectAsset(p.id, Recurrence(RepeatKind.MONTHLY, 6))
        home.setProjectStatus(p.id, ProjectStatus.DROPPED)
        home.deleteProject(p.id)
        assertEquals(0, world.events)
    }

    @Test
    fun deletingAnAreaClearsItAndProjectsExportAndEraseAlone() {
        val area = home.data.areas.first().id
        val p = home.addProject("Hall").record!!
        home.updateProject(p.copy(areaId = area, mintRef = "tx-9"))
        assertTrue(home.export(setOf(BaseKinds.PROJECTS)).contains("tx-9"))
        assertFalse(home.export(setOf(BaseKinds.ROOM)).contains("tx-9"))
        home.deleteArea(area)
        assertNull(home.data.projects.single().areaId)
        val again = BaseStore(storage, FakeClock(now), world, utc, rng = Random(5))
        assertEquals(1, again.data.projects.size)
        again.erase(BaseKinds.PROJECTS)
        assertTrue(again.data.projects.isEmpty())
    }
}
