package app.pokeplan

import android.net.Uri
import app.pokeplan.app.storage.StoreWrites
import app.pokeplan.data.BackupFolder
import app.pokeplan.data.DataStore
import app.pokeplan.data.OffPhoneBackup
import app.pokeplan.heal.ActivityType
import app.pokeplan.mint.AccountType
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import app.pokeplan.app.plan.addTask

@RunWith(RobolectricTestRunner::class)
class OffPhoneTest : AndroidTestBase() {
    private val phrase = "correct horse battery"
    private val tree: Uri = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3ABackups")

    private class DiskFolder(val dir: File) : BackupFolder {
        override fun names() = dir.list()?.toList().orEmpty()
        override fun write(name: String, from: File): Boolean { from.copyTo(File(dir, name), overwrite = true); return true }
        override fun read(name: String, into: File): Boolean = File(dir, name).takeIf { it.exists() }?.also { it.copyTo(into, overwrite = true) } != null
        override fun delete(name: String) { File(dir, name).delete() }
    }

    private fun folder() = DiskFolder(File(files, "offphone-test").also { it.mkdirs() })

    private fun prefsText(): String =
        File(files.parentFile, "shared_prefs/offphone.xml").takeIf { it.exists() }?.readText().orEmpty()

    @Test fun thePassphraseIsKeptSealedAndIsNotInTheClearOnTheDisk() {
        assertFalse(OffPhone.isSetUp(context))
        assertTrue(OffPhone.configure(context, tree, phrase))
        assertTrue(OffPhone.isSetUp(context))
        assertFalse(phrase in prefsText(), "the passphrase is not in the preferences file")
        assertTrue("m1." in prefsText(), "it is the Keystore-sealed form")
        OffPhone.forget(context)
        assertFalse(OffPhone.isSetUp(context))
        assertFalse(phrase in prefsText())
    }

    @Test fun withoutTheKeyNothingIsKept() {
        FakeAndroidKeyStore.available = false
        assertFalse(OffPhone.configure(context, tree, phrase), "a passphrase that cannot be sealed is not stored in clear instead")
        assertFalse(OffPhone.isSetUp(context))
        assertFalse(phrase in prefsText())
    }

    @Test fun aCopyOfTheLiveStoreHoldsNoMintOrHealInClearAndOpensWithThePassphrase() {
        val game = widgetStore(context)
        healStore(context, game).logActivity(ActivityType.entries.first(), 30, note = "Zebracrossingnote")
        mintStore(context, game).addAccount("Quokkabank", AccountType.entries.first(), "PHP")
        assertTrue(OffPhone.configure(context, tree, phrase))
        val f = folder()
        assertEquals("Copied to the folder.", OffPhone.run(context, force = true, folder = f))
        val name = f.names().single()
        val copy = File(f.dir, name)
        val text = java.util.zip.ZipFile(copy).use { z -> z.entries().asSequence().joinToString("\n") { z.getInputStream(it).readBytes().decodeToString() } }
        assertFalse("Zebracrossingnote" in text || "Quokkabank" in text, "the copy holds no Mint or Heal in clear")
        val ready = assertIs<app.pokeplan.data.BackupArchive.Checked.Ready>(app.pokeplan.data.BackupArchive.check(copy, DataStore.SCHEMA_VERSION))
        assertTrue(ready.needsPassphrase)
        assertNull(app.pokeplan.data.BackupArchive.unlock(copy, "not the passphrase", app.pokeplan.data.Pbkdf2Sealer(iterations = 1_000), DataStore.SCHEMA_VERSION))
        assertEquals("A recent copy is already there.", OffPhone.run(context, force = false, folder = f), "not twice in a day")
    }

    @Test fun anOldCopyIsMentionedOnceAWeekUntilANewOneIsMade() {
        widgetStore(context).addTask("x")
        val day = 86_400_000L
        val seen = mutableListOf<Int>()
        fun look(at: Long, shown: Boolean = true) = OffPhone.noticeIfOld(context, at) { seen += it; shown }
        val start = System.currentTimeMillis()
        look(start)
        assertTrue(OffPhone.configure(context, tree, phrase))
        look(start + 30 * day)
        assertTrue(seen.isEmpty(), "nothing set up, or no copy yet")
        assertEquals("Copied to the folder.", OffPhone.run(context, force = true, folder = folder()))
        val last = OffPhone.status(context)!!.lastMillis!!
        look(last + 6 * day)
        assertTrue(seen.isEmpty())
        look(last + 7 * day, shown = false)
        look(last + 7 * day)
        look(last + 8 * day)
        look(last + 14 * day)
        assertEquals(listOf(7, 7, 14), seen, "one that could not be shown is tried again, and then once a week")
        OffPhone.forget(context)
        look(last + 40 * day)
        assertEquals(3, seen.size)
    }

    @Test fun aFolderThatIsGoneIsReportedAndNothingIsWritten() {
        val game = widgetStore(context)
        game.addTask("x")
        assertTrue(OffPhone.configure(context, tree, phrase))
        val note = OffPhone.run(context, force = true)
        assertTrue("not available" in note, note)
        assertTrue("not available" in OffPhone.status(context)!!.problem.orEmpty())
        assertEquals(null, OffPhone.status(context)!!.lastMillis)
    }

    @Test fun runDoesNothingWhenNotSetUp() {
        assertEquals("Backup off the phone is not set up.", OffPhone.run(context, force = true, folder = folder()))
        assertTrue(folder().names().isEmpty())
    }

    @Test fun aCopyIsNotMadeWhileEarlierEditsAreStillBeingSaved() {
        val game = widgetStore(context)
        game.addTask("x")
        assertTrue(OffPhone.configure(context, tree, phrase))
        val f = folder()
        val started = java.util.concurrent.CountDownLatch(1)
        val release = java.util.concurrent.CountDownLatch(1)
        val writer = Thread { StoreWrites.replacing(emptyList<Any>()) { started.countDown(); release.await() } }.apply { start() }
        try {
            assertTrue(started.await(10, java.util.concurrent.TimeUnit.SECONDS))
            val note = OffPhone.run(context, force = true, folder = f)
            assertTrue("tried again" in note, note)
            assertTrue(f.names().isEmpty(), "no copy that could miss the latest edit")
        } finally {
            release.countDown()
            writer.join()
        }
    }

    @Test fun aFolderThatCannotBeSetUpKeepsThePreviousOneAndLetsTheNewOneGo() {
        assertTrue(OffPhone.configure(context, tree, phrase))
        val other = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3AOther")
        val released = mutableListOf<Uri>()
        FakeAndroidKeyStore.available = false
        val note = OffPhone.choose(context, other, phrase) { released += it }
        assertTrue("could not keep" in note, note)
        assertEquals(listOf(other), released, "the previous folder keeps its permission")
        assertEquals(tree, OffPhone.treeOf(context))

        FakeAndroidKeyStore.available = true
        released.clear()
        OffPhone.choose(context, other, phrase) { released += it }
        assertEquals(listOf(tree), released, "once the new folder is kept, the previous one is let go")
        assertEquals(other, OffPhone.treeOf(context))
    }

    @Test fun missingFilesAreCountedInPlainWords() {
        assertEquals("", BackupNotes.without(emptyList()))
        assertEquals("Restored. What was here is kept aside. Not on this phone or in the backup: 1 note file.", BackupNotes.restored(emptyList(), mapOf("notes" to 1)))
        assertEquals(" without Heal, which could not be opened", BackupNotes.without(listOf("heal")))
        assertEquals(" without 2 Link photos, 1 note file, which could not be read", BackupNotes.without(emptyList(), mapOf("link" to 2, "notes" to 1)))
        assertEquals(" without Heal, which could not be opened, and without 1 recipe photo, which could not be read", BackupNotes.without(listOf("heal"), mapOf("home" to 1)))
    }
}
