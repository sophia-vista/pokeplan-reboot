package app.pokeplan.data

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalEncodingApi::class)
class BackupArchiveTest {
    private val sealer = Pbkdf2Sealer(iterations = 1_000)
    private val phrase = "correct horse battery"
    private val schema = DataStore.SCHEMA_VERSION
    private val picture = ByteArray(4_000) { (it % 251).toByte() }
    private val link = """{"people":[{"id":"p1","name":"Quokka Reyes"}],"photos":[{"id":"ph1","data":"${Base64.encode(picture)}","mime":"image/png"},{"id":"ph2","data":"","mime":"image/png"}]}"""

    private class Files : PhotoFiles {
        val kept = mutableMapOf<String, ByteArray>()
        override fun put(id: String, bytes: ByteArray) { kept[id] = bytes }
        override fun get(id: String): ByteArray? = kept[id]
        override fun size(id: String): Long? = kept[id]?.size?.toLong()
        override fun delete(id: String) { kept.remove(id) }
        override fun list(): List<Pair<String, Long>> = kept.keys.map { it to 0L }
    }

    private fun key() = AesGcmCipher(SecretKeySpec(ByteArray(32) { it.toByte() }, "AES"), "pokelife-link")

    private fun made(): File = File.createTempFile("archive", ".zip").also { file ->
        val second = picture.reversedArray()
        assertNotNull(BackupArchive.write(file, mapOf("link" to link, "save" to """{"a":1}"""), emptyMap(), phrase, sealer, schema, 7L, listOf("heal")) { if (it == "ph2") second else null })
    }

    private fun contents(file: File): Map<String, ByteArray> = ZipFile(file).use { z -> z.entries().asSequence().associate { it.name to z.getInputStream(it).readBytes() } }

    private fun rebuilt(entries: Map<String, ByteArray>): File = File.createTempFile("rebuilt", ".zip").also { file ->
        ZipOutputStream(file.outputStream()).use { z -> for ((name, bytes) in entries) { z.putNextEntry(ZipEntry(name)); z.write(bytes); z.closeEntry() } }
    }

    @Test fun eachPhotoIsItsOwnSealedEntryAndNothingOfLinkIsReadable() {
        val file = made()
        val entries = contents(file)
        assertEquals(setOf("manifest.json", "doc/link", "doc/save", "photo/ph1", "photo/ph2"), entries.keys)
        assertFalse(entries.values.any { "Quokka" in it.decodeToString() })
        val ready = assertIs<BackupArchive.Checked.Ready>(BackupArchive.check(file, schema))
        assertEquals(listOf("link", "save"), ready.names)
        assertEquals(listOf("heal"), ready.leftOut)
        assertTrue(ready.needsPassphrase)
    }

    @Test fun aRestorePutsPhotosInFilesAndTheWordsBack() {
        val opened = assertNotNull(BackupArchive.unlock(made(), phrase, sealer, schema))
        val files = Files()
        val phone = JvmDatabase.open().also { it.photoFiles = files; it.linkCipher = key(); it.live.activate(null, null, 1); it.live.moveLinkToTables(2); it.linkTables.seal(3) }
        phone.live.restore(opened.documents, opened.photos, opened.photo, 10)
        assertContentEquals(picture, phone.live.linkPhoto("ph1"))
        assertContentEquals(picture.reversedArray(), phone.live.linkPhoto("ph2"))
        assertTrue(files.kept.values.all(BlobCipher::isSealed))
        assertTrue("Quokka Reyes" in phone.live.read("link")!!)
    }

    @Test fun restoreNeverReplacesExistingPhotoBytesEvenWhenAnotherPhotoFails() {
        val files = Files()
        val phone = JvmDatabase.open().also { it.photoFiles = files; it.linkCipher = key(); it.live.activate(null, null, 1); it.live.moveLinkToTables(2); it.linkTables.seal(3) }
        phone.linkTables.write(link)
        val original = phone.linkTables.read()
        val opened = assertNotNull(BackupArchive.unlock(made(), phrase, sealer, schema))
        val other = picture.reversedArray()
        kotlin.test.assertFails {
            phone.live.restore(opened.documents, opened.photos, { if (it == "ph1") other else null }, 10)
        }
        assertEquals(original, phone.linkTables.read())
        assertEquals(setOf("ph1"), files.kept.keys)
        assertContentEquals(picture, phone.live.linkPhoto("ph1"))
        phone.driver.execute(null, "CREATE TRIGGER stop BEFORE INSERT ON live_document WHEN NEW.name = 'save' BEGIN SELECT RAISE(ABORT, 'disk full'); END", 0)
        kotlin.test.assertFails {
            phone.live.restore(linkedMapOf("link" to opened.documents.getValue("link"), "save" to "{}"), opened.photos, { other }, 10)
        }
        phone.driver.execute(null, "DROP TRIGGER stop", 0)
        assertEquals(original, phone.linkTables.read())
        assertEquals(setOf("ph1"), files.kept.keys)
        assertNull(phone.live.read("aside:link:10:photo:0"))
        phone.live.restore(opened.documents, opened.photos, { other }, 11)
        assertContentEquals(picture, phone.live.linkPhoto("ph1"))
        val id = phone.live.linkFileIds(phone.linkTables.read()!!).first()
        assertTrue(id != "ph1")
        assertContentEquals(other, phone.live.linkPhoto(id))
        val held = assertNotNull(phone.live.read("aside:link:11:photo:0"))
        assertTrue(RowCipher.isSealed(held))
        assertEquals(Base64.encode(picture), key().open(held))
        phone.close()
    }

    @Test fun dailyCopiesSealPhotosSeparatelyAndKeepSameTimeWritesIndependent() {
        val files = Files()
        val phone = JvmDatabase.open().also { it.photoFiles = files; it.linkCipher = key(); it.live.activate(null, null, 1); it.live.moveLinkToTables(2); it.linkTables.seal(3) }
        val opened = assertNotNull(BackupArchive.unlock(made(), phrase, sealer, schema))
        phone.live.restore(opened.documents, opened.photos, opened.photo, 10)
        val dir = kotlin.io.path.createTempDirectory("daily").toFile()
        try {
            val b = LiveBackup(dir, sealWith = key(), requireSeal = true)
            val earlier = assertNotNull(b.take(phone.live, 100))
            val later = assertNotNull(b.take(phone.live, 100))
            assertTrue(earlier != later)
            assertEquals(2, earlier.listFiles()!!.count { it.extension == "photo" && it.readText().startsWith(LiveBackup.SEALED) })
            assertTrue(File(earlier, "link.json").length() < picture.size)
            files.kept.clear()
            val copy = assertNotNull(b.open(100))
            assertContentEquals(picture, copy.photo("ph1"))
            assertTrue(File(later, "0.photo").delete())
            assertNull(b.open(101))
            assertTrue(b.restoreNewest(phone.live, 200))
            assertContentEquals(picture, phone.live.linkPhoto("ph1"))
            assertContentEquals(picture.reversedArray(), phone.live.linkPhoto("ph2"))
        } finally {
            dir.deleteRecursively()
            phone.close()
        }
    }

    @Test fun aLargeAlbumNeverBecomesOneBackupDocumentOrOneKeptRow() {
        val phone = JvmDatabase.open()
        val dir = kotlin.io.path.createTempDirectory("album").toFile()
        try {
            phone.photoFiles = Files()
            phone.linkCipher = key()
            phone.live.activate(null, null, 1)
            phone.live.moveLinkToTables(2)
            phone.linkTables.seal(3)
            val ids = List(32) { "p$it" }
            val album = ids.joinToString(",", """{"photos":[""", "]}") { """{"id":"$it","data":""}""" }
            val bytes = ByteArray(256 * 1024) { it.toByte() }
            phone.live.restore(mapOf("link" to album), ids, { bytes }, 4)
            val backups = LiveBackup(dir, sealWith = key(), requireSeal = true)
            val copy = assertNotNull(backups.take(phone.live, 5))
            assertEquals(ids.size, copy.listFiles()!!.count { it.extension == "photo" })
            assertTrue(File(copy, "link.json").length() < bytes.size)
            phone.live.replaceAll(mapOf("link" to "{}"), 6)
            assertTrue(phone.live.read("aside:link:6")!!.length < bytes.size)
            assertEquals(ids.size, phone.live.names().count { it.startsWith("aside:link:6:photo:") })
            phone.live.sweepLinkPhotos(emptySet(), 10000, 0)
            assertTrue(backups.restore(phone.live, 5, 7))
            ids.forEach { assertContentEquals(bytes, phone.live.linkPhoto(it)) }
        } finally {
            phone.close()
            dir.deleteRecursively()
        }
    }

    @Test fun aWrongPassphraseOpensNothing() {
        assertNull(BackupArchive.unlock(made(), "not the passphrase at all", sealer, schema))
    }

    @Test fun aChangedMissingOrExtraEntryRefusesTheWholeFile() {
        val entries = contents(made())
        val changed = entries.getValue("photo/ph1").copyOf().also { it[20] = (it[20] + 1).toByte() }
        for (bad in listOf(entries + ("photo/ph1" to changed), entries - "photo/ph2", entries + ("photo/ph3" to ByteArray(3)))) {
            val file = rebuilt(bad)
            assertIs<BackupArchive.Checked.Refused>(BackupArchive.check(file, schema))
            assertNull(BackupArchive.unlock(file, phrase, sealer, schema))
        }
        val cut = File.createTempFile("cut", ".zip").also { f -> f.writeBytes(made().readBytes().let { it.copyOf(it.size / 2) }) }
        assertIs<BackupArchive.Checked.Refused>(BackupArchive.check(cut, schema))
    }

    @Test fun aNewerSchemaIsRefused() {
        assertIs<BackupArchive.Checked.Refused>(BackupArchive.check(made(), schema - 1))
    }

    @Test fun aPhotoWithNoFileIsCountedOnceAndTheCopyIsStillMade() {
        val file = File.createTempFile("archive", ".zip")
        val written = assertNotNull(BackupArchive.write(file, mapOf("link" to link), emptyMap(), phrase, sealer, schema, 7L))
        assertEquals(1, written.missingPhotos)
        assertIs<BackupArchive.Checked.Ready>(BackupArchive.check(file, schema))
        val phone = JvmDatabase.open().also { it.photoFiles = Files(); it.linkCipher = key(); it.live.activate(null, null, 1); it.live.moveLinkToTables(2); it.linkTables.seal(3) }
        val opened = assertNotNull(BackupArchive.unlock(file, phrase, sealer, schema))
        phone.live.restore(opened.documents, opened.photos, opened.photo, 10)
        assertEquals(mapOf("link" to 1), phone.live.missingFiles(), "said again after the restore")
    }

    @Test fun everyPartOfANewCopyIsLockedByThePassphrase() {
        val file = File.createTempFile("archive", ".zip")
        val docs = BackupBundle.KNOWN.associateWith { """{"words":"Quokka $it"}""" }
        assertNotNull(BackupArchive.write(file, docs, emptyMap(), phrase, sealer, schema, 7L))
        val entries = contents(file)
        assertEquals(BackupBundle.KNOWN.map { "doc/$it" }.toSet(), entries.keys - "manifest.json")
        assertFalse(entries.values.any { "Quokka" in it.decodeToString() })
        assertNull(BackupArchive.unlock(file, null, sealer, schema))
        assertNull(BackupArchive.unlock(file, "not the passphrase at all", sealer, schema))
        assertEquals(docs, assertNotNull(BackupArchive.unlock(file, phrase, sealer, schema)).documents)
    }

    @Test fun aCopyWithNoPrivatePartStillAsksForThePassphrase() {
        val file = File.createTempFile("archive", ".zip")
        assertNotNull(BackupArchive.write(file, mapOf("save" to """{"tasks":["Water"]}"""), emptyMap(), phrase, sealer, schema, 7L))
        assertTrue(assertIs<BackupArchive.Checked.Ready>(BackupArchive.check(file, schema)).needsPassphrase)
        assertNull(BackupArchive.unlock(file, null, sealer, schema))
    }

    @Test fun aCopyFromBeforeEverythingWasLockedStillRestores() {
        val old = File.createTempFile("old", ".zip").also { file -> file.writeBytes(assertNotNull(javaClass.getResource("/fixtures/backup-version-2.zip")).readBytes()) }
        val ready = assertIs<BackupArchive.Checked.Ready>(BackupArchive.check(old, schema))
        assertEquals(listOf("home", "link", "save"), ready.names)
        val opened = assertNotNull(BackupArchive.unlock(old, phrase, sealer, schema))
        assertEquals("""{"tasks":["Old task"]}""", opened.documents["save"])
        assertEquals("""{"chores":["Old chore"]}""", opened.documents["home"])
        assertTrue("Quokka Reyes" in opened.documents.getValue("link"))
        assertContentEquals(byteArrayOf(1, 2, 3, 4, 5, 6), opened.photo("ph1"))
        assertNull(BackupArchive.unlock(old, "not the passphrase at all", sealer, schema))
    }

    @Test fun anAppThatDoesNotKnowTheFormatRefusesIt() {
        val entries = contents(made())
        val newer = entries.getValue("manifest.json").decodeToString().replace("\"version\":${BackupArchive.VERSION}", "\"version\":${BackupArchive.VERSION + 1}")
        val refused = assertIs<BackupArchive.Checked.Refused>(BackupArchive.check(rebuilt(entries + ("manifest.json" to newer.encodeToByteArray())), schema))
        assertTrue("newer" in refused.reason)
    }
}
