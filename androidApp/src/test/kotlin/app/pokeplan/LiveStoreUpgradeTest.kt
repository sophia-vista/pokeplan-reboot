package app.pokeplan

import android.database.sqlite.SQLiteDatabase
import app.pokeplan.data.AndroidDatabase
import app.pokeplan.data.DataStore
import app.pokeplan.data.UpgradeBackup
import app.pokeplan.data.UpgradeHeldException.Why
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class LiveStoreUpgradeTest : AndroidTestBase() {
    private val database get() = context.getDatabasePath(AndroidDatabase.FILE_NAME)
    private val tablesOfTheLastUpgrade = listOf("heal_food", "heal_saved_meal", "heal_meal")
    private val old = 18

    private fun chores(vararg names: String) = names.joinToString(",", """{"chores":[""", "]}") { """{"id":"$it","name":"$it"}""" }

    private fun write(vararg names: String) = LiveStore.get(context)!!.live.write("home", chores(*names), System.currentTimeMillis())

    private fun stored(): String = LiveStore.get(context)?.live?.read("home").orEmpty()

    private fun edit(work: (SQLiteDatabase) -> Unit) = SQLiteDatabase.openDatabase(database.path, null, SQLiteDatabase.OPEN_READWRITE).use(work)

    private fun asAnOlderVersionLeftIt() {
        processDeath()
        edit { db -> tablesOfTheLastUpgrade.forEach { db.execSQL("DROP TABLE $it") }; db.version = old }
    }

    private fun upgradeCannotFinish() = edit { it.execSQL("CREATE TABLE heal_meal (key TEXT)") }

    private fun upgradeCanFinish() = edit { it.execSQL("DROP TABLE heal_meal") }

    @Test fun anUpgradeKeepsACopyAndEverythingIsThere() {
        write("Water the ferns")
        asAnOlderVersionLeftIt()
        assertTrue("Water the ferns" in stored())
        assertNull(LiveStore.heldUpgrade(context))
        val copy = LiveStore.upgradeBackup(context).copies().single()
        assertTrue(copy.passed)
        assertEquals(old, UpgradeBackup.versionOf(copy.file))
        assertEquals(DataStore.SCHEMA_VERSION, UpgradeBackup.versionOf(database))
    }

    @Test fun anUpgradeThatFailsLeavesTheDataAndWaitsForThePlayer() {
        write("Water the ferns")
        asAnOlderVersionLeftIt()
        upgradeCannotFinish()
        val held = assertNotNull(LiveStore.heldUpgrade(context))
        assertEquals(Why.FAILED, held.why)
        assertNull(held.backupMillis, "no daily backup yet, so none is offered")
        assertTrue(LiveStore.unavailable(context), "the launcher keeps working and says so")
        assertEquals(old, UpgradeBackup.versionOf(database))
        processDeath()
        upgradeCanFinish()
        assertNull(LiveStore.heldUpgrade(context))
        assertTrue("Water the ferns" in stored())
    }

    @Test fun tryingAgainWorksWithoutClosingTheApp() {
        write("Water the ferns")
        asAnOlderVersionLeftIt()
        upgradeCannotFinish()
        assertNotNull(LiveStore.heldUpgrade(context))
        upgradeCanFinish()
        assertNotNull(LiveStore.heldUpgrade(context), "it waits until asked")
        LiveStore.retry()
        assertNull(LiveStore.heldUpgrade(context))
        assertTrue("Water the ferns" in stored())
    }

    @Test fun theLastBackupCanBeOpenedInsteadAndTheOldDatabaseIsKept() {
        write("In the backup")
        val backups = assertNotNull(LiveStore.backups(context))
        assertNotNull(backups.take(LiveStore.get(context)!!.live, System.currentTimeMillis()))
        write("In the backup", "Added since")
        asAnOlderVersionLeftIt()
        upgradeCannotFinish()
        val before = database.readBytes()
        assertNotNull(assertNotNull(LiveStore.heldUpgrade(context)).backupMillis)
        LiveStore.resolveUpgrade(context, LiveStore.UpgradeChoice.LAST_BACKUP)
        assertNull(LiveStore.heldUpgrade(context))
        assertTrue("In the backup" in stored())
        assertFalse("Added since" in stored())
        assertContentEquals(before, LiveStore.upgradeBackup(context).copies().single().file.readBytes(), "the newest data is still in the copy")
        processDeath()
        assertTrue("In the backup" in stored(), "asked once, and it stays open after a restart")
    }

    @Test fun aBackupThatCannotBeOpenedIsNotOfferedAndNothingMoves() {
        write("Water the ferns")
        val backups = assertNotNull(LiveStore.backups(context))
        assertNotNull(backups.take(LiveStore.get(context)!!.live, System.currentTimeMillis()))
        asAnOlderVersionLeftIt()
        upgradeCannotFinish()
        val before = database.readBytes()
        File(files, "backups").walkTopDown().filter { it.name.endsWith(".json") }.forEach { it.writeText("BK1:broken") }
        assertNull(assertNotNull(LiveStore.heldUpgrade(context)).backupMillis)
        LiveStore.resolveUpgrade(context, LiveStore.UpgradeChoice.LAST_BACKUP)
        assertEquals(Why.FAILED, LiveStore.heldUpgrade(context)?.why)
        assertContentEquals(before, database.readBytes())
    }

    @Test fun withNoWayToMakeACopyThePlayerCanGoOnWithoutOne() {
        write("Water the ferns")
        asAnOlderVersionLeftIt()
        val place = File(files, "before-upgrade")
        place.deleteRecursively()
        place.writeText("in the way")
        assertEquals(Why.NO_COPY, LiveStore.heldUpgrade(context)?.why)
        assertEquals(old, UpgradeBackup.versionOf(database), "not upgraded without a copy")
        LiveStore.resolveUpgrade(context, LiveStore.UpgradeChoice.WITHOUT_COPY)
        assertNull(LiveStore.heldUpgrade(context))
        assertTrue("Water the ferns" in stored())
        assertFalse(File(files, "upgrade.choice").exists(), "the answer is used once")
    }

    @Test fun theCopyFromBeforeAnUpgradeCanBePutBackLater() {
        write("Water the ferns")
        asAnOlderVersionLeftIt()
        val live = LiveStore.get(context)!!
        write("Something newer")
        val upgrade = LiveStore.upgradeBackup(context)
        val scratch = File(files, "before-update.db")
        val docs = assertNotNull(upgrade.documents(upgrade.copies().single(), scratch) { LiveStore.openCopy(context, it, live) })
        live.live.replaceAll(docs, System.currentTimeMillis())
        assertTrue("Water the ferns" in stored())
        assertFalse("Something newer" in stored())
        assertTrue(upgrade.copies().single().passed, "the copy itself is only read")
        assertTrue(scratch.parentFile.listFiles().orEmpty().none { it.name.startsWith(scratch.name) }, "the working copy is gone afterwards")
    }

    @Test fun startingAgainTriesAHeldUpgradeOnceMore() {
        write("Water the ferns")
        asAnOlderVersionLeftIt()
        upgradeCannotFinish()
        assertNotNull(LiveStore.heldUpgrade(context))
        upgradeCanFinish()
        LiveStore.retryHeldUpgrade()
        assertNull(LiveStore.heldUpgrade(context))
    }

    @Test fun withoutTheKeysTheUpgradeAndItsCopyStillWork() {
        write("Water the ferns")
        asAnOlderVersionLeftIt()
        FakeAndroidKeyStore.available = false
        assertTrue("Water the ferns" in stored())
        assertEquals(1, LiveStore.upgradeBackup(context).copies().size)
    }
}
