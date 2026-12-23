package app.pokeplan.data

import app.pokeplan.base.BaseData
import app.pokeplan.base.Chore
import app.pokeplan.base.Placement
import app.pokeplan.base.Project
import app.pokeplan.base.Reference
import kotlinx.serialization.json.Json
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RetiredBaseRecordsTest {
    private val json = Json { encodeDefaults = true }
    private val before = BaseData(
        chores = listOf(Chore("c1", "Sweep")),
        references = listOf(Reference("r1", "Router", "Behind the shelf")),
        projects = listOf(Project("p1", "New lamp")),
    )

    private fun store(): DataStore = JvmDatabase.open().also {
        it.live.activate(null, null, 1)
        it.live.moveBaseToTables(2)
        it.baseTables.write(json.encodeToString(BaseData.serializer(), before))
    }

    private fun data(s: DataStore): BaseData = json.decodeFromString(BaseData.serializer(), s.baseTables.read()!!)
    private fun backups(requireSeal: Boolean = false) = LiveBackup(Files.createTempDirectory("retired").toFile(), requireSeal = requireSeal)

    @Test
    fun aBackupHoldingThemIsWrittenBeforeTheyAreErased() {
        val s = store()
        val backups = backups()
        assertTrue(RetiredBaseRecords.erase(s, backups, 1_000))
        assertTrue(data(s).references.isEmpty())
        assertTrue(data(s).projects.isEmpty())
        assertEquals(before.chores, data(s).chores)
        val saved = json.decodeFromString(BaseData.serializer(), backups.documentsOf(1_000)!!.getValue("home"))
        assertEquals(before.references, saved.references)
        assertEquals(before.projects, saved.projects)
    }

    @Test
    fun aBackupThatCannotBeWrittenErasesNothing() {
        val s = store()
        assertFalse(RetiredBaseRecords.erase(s, backups(requireSeal = true), 1_000))
        assertEquals(before.references, data(s).references)
        assertEquals(before.projects, data(s).projects)
    }

    @Test
    fun aRestoreBringsThemBack() {
        val s = store()
        val backups = backups()
        RetiredBaseRecords.erase(s, backups, 1_000)
        assertTrue(backups.restore(s.live, 1_000, 2_000))
        assertEquals(before.references, data(s).references)
        assertEquals(before.projects, data(s).projects)
    }

    @Test
    fun withNoneSavedNoBackupIsTaken() {
        val s = store()
        val backups = backups()
        RetiredBaseRecords.erase(s, backups, 1_000)
        assertFalse(RetiredBaseRecords.erase(s, backups, 5_000))
        assertNull(backups.documentsOf(5_000))
    }

    @Test
    fun theOldRoomAndItsDecorationsAreErasedOnlyAfterABackupHoldsThem() {
        val s = store()
        s.baseTables.write(json.encodeToString(BaseData.serializer(), before.copy(room = listOf(Placement("tire", 1, 2)))))
        s.live.write(LiveDocuments.SAVE, """{"decorations":["tire","slide"],"onboarded":true}""", 3)
        assertFalse(RetiredBaseRecords.erase(s, backups(requireSeal = true), 1_000))
        assertTrue("tire" in s.live.read(LiveDocuments.SAVE)!!)
        val backups = backups()
        assertTrue(RetiredBaseRecords.erase(s, backups, 2_000))
        assertTrue(data(s).room.isEmpty())
        assertFalse("decorations" in s.live.read(LiveDocuments.SAVE)!!)
        assertTrue("onboarded" in s.live.read(LiveDocuments.SAVE)!!)
        assertTrue("slide" in backups.documentsOf(2_000)!!.getValue(LiveDocuments.SAVE))
        assertFalse(RetiredBaseRecords.erase(s, backups, 9_000))
    }
}
