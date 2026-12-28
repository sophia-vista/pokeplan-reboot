package app.pokeplan.data

import app.cash.sqldelight.db.QueryResult
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalEncodingApi::class)
class LinkSealingTest {
    private val picture = ByteArray(300) { (it % 251).toByte() }
    private val doc = """{"people":[{"id":"p1","name":"Zorblax Quux","phone":"0917 000 1234"}],
        "notes":[{"id":"n1","personId":"p1","text":"note-secret","atMillis":20}],
        "followUps":[{"id":"f1","title":"follow-secret","personId":"p1","due":"2026-11-20"}],
        "memories":[{"id":"m1","title":"memory-secret"}],
        "photos":[{"id":"ph1","data":"${Base64.encode(picture)}","mime":"image/png"}]}"""

    private class Files : PhotoFiles {
        val kept = mutableMapOf<String, ByteArray>()
        override fun put(id: String, bytes: ByteArray) { kept[id] = bytes }
        override fun get(id: String): ByteArray? = kept[id]
        override fun size(id: String): Long? = kept[id]?.size?.toLong()
        override fun delete(id: String) { kept.remove(id) }
        override fun list(): List<Pair<String, Long>> = kept.keys.map { it to 0L }
    }

    private fun key(seed: Int) = AesGcmCipher(SecretKeySpec(ByteArray(32) { (it * 7 + seed).toByte() }, "AES"), "pokelife-link")
    private fun obj(text: String) = Json.parseToJsonElement(text) as JsonObject

    private fun clearPhone(files: Files): DataStore {
        val s = JvmDatabase.open()
        s.photoFiles = files
        s.live.activate(null, null, 1)
        s.live.write("link", doc, 1)
        s.live.moveLinkToTables(2)
        return s
    }

    private fun texts(s: DataStore): List<String> = listOf("link_person", "link_note", "link_date", "link_followup", "link_state", "live_document").flatMap { t ->
        val out = mutableListOf<String>()
        s.driver.executeQuery(null, "SELECT json FROM $t", { c -> while (c.next().value) out += c.getString(0)!!; QueryResult.Unit }, 0)
        out
    }

    private val secrets = listOf("Zorblax", "0917 000 1234", "note-secret", "follow-secret", "memory-secret", "2026-11-20")

    @Test
    fun recordsPhotosAndKeptCopiesAreSealedOnceAndReadBackEqual() {
        val files = Files()
        val s = clearPhone(files)
        val before = obj(s.live.read("link")!!)
        assertContentEquals(picture, files.kept.getValue("ph1"))
        assertTrue(texts(s).any { "note-secret" in it }, "the rows start in clear")

        s.linkCipher = key(1)
        assertTrue(s.linkTables.seal(10))
        assertFalse(s.linkTables.seal(11), "it seals once")

        val after = texts(s)
        assertTrue(after.isNotEmpty() && after.all { RowCipher.isSealed(it) })
        for (secret in secrets) assertFalse(after.any { secret in it }, "still shows $secret")
        assertTrue(BlobCipher.isSealed(files.kept.getValue("ph1")))
        assertContentEquals(picture, s.live.linkPhoto("ph1"))
        assertEquals(before, obj(s.live.read("link")!!))
    }

    @Test
    fun laterWritesAndNewPicturesAreSealed() {
        val files = Files()
        val s = clearPhone(files)
        s.linkCipher = key(1); s.linkTables.seal(10)
        val next = s.live.read("link")!!.replace("note-secret", "second-secret")
            .replace("\"photos\":[", "\"photos\":[{\"id\":\"ph2\",\"data\":\"${Base64.encode(picture)}\",\"mime\":\"image/png\"},")
        s.live.write("link", next, 20)
        assertTrue(texts(s).all { RowCipher.isSealed(it) })
        assertTrue(BlobCipher.isSealed(files.kept.getValue("ph2")))
        assertTrue("second-secret" in s.live.read("link")!!)
    }

    @Test
    fun withoutTheKeyLinkReadsEmptyAndNothingIsWritten() {
        val files = Files()
        val s = clearPhone(files)
        s.linkCipher = key(1); s.linkTables.seal(10)
        val rows = texts(s)
        s.linkCipher = null
        assertNull(s.live.read("link"))
        assertFailsWith<LinkLockedException> { s.live.write("link", doc, 20) }
        assertNull(s.live.linkPhoto("ph1"))
        s.linkTables.sweepPhotoFiles(Long.MAX_VALUE / 2, 0)
        assertEquals(rows, texts(s))
        assertTrue("ph1" in files.kept)
        assertFalse("link" in s.live.snapshot())
    }

    @Test
    fun rowsFromAnotherKeyStayPutUntilLinkIsStartedOver() {
        val files = Files()
        val s = clearPhone(files)
        s.linkCipher = key(1); s.linkTables.seal(10)
        s.linkCipher = key(2)
        assertNull(s.live.read("link"))
        val rows = texts(s)
        assertFailsWith<LinkLockedException> { s.live.write("link", """{"people":[]}""", 15) }
        assertEquals(rows, texts(s), "a save does not touch rows it cannot open")
        assertTrue(s.live.startOver("link"))
        s.linkTables.sweepPhotoFiles(Long.MAX_VALUE / 2, 0)
        assertTrue(files.kept.isNotEmpty(), "the pictures of the records set aside stay with them")
        s.live.write("link", """{"people":[{"id":"p9","name":"New"}]}""", 20)
        assertTrue("New" in s.live.read("link")!!)
        val aside = s.db.dataQueries.liveNames().executeAsList().single { it.startsWith("aside:link:locked:") }
        val kept = s.db.dataQueries.liveRead(aside).executeAsOne()
        for (secret in secrets) assertFalse(secret in kept, "still shows $secret")
    }

    @Test
    fun aCopyIsSealedUnlessTheBackupSealsItAndRestoresOnAPhoneWithThePassphrase() {
        val s = clearPhone(Files())
        s.linkCipher = key(1); s.linkTables.seal(10)
        val sealed = s.live.snapshot().getValue("link")
        assertTrue(RowCipher.isSealed(sealed))
        val clear = s.live.snapshot(linkClear = true).getValue("link")
        assertTrue("note-secret" in clear && Base64.encode(picture) in clear, "a backup carries the pictures")

        val sealer = Pbkdf2Sealer()
        val portable = BackupBundle.portable(mapOf("link" to sealed), mapOf("link" to key(1)), "a long passphrase", sealer)!!
        val ready = BackupBundle.stage(BackupBundle.encode(portable, DataStore.SCHEMA_VERSION, 5), DataStore.SCHEMA_VERSION) as BackupBundle.Staged.Ready
        assertTrue(ready.needsPassphrase)
        val other = JvmDatabase.open().also { it.photoFiles = Files(); it.live.activate(null, null, 1); it.live.moveLinkToTables(2); it.linkCipher = key(3); it.linkTables.seal(3) }
        other.live.replaceAll(BackupBundle.unlock(ready, "a long passphrase", sealer)!!, 30)
        assertEquals(obj(s.live.read("link")!!), obj(other.live.read("link")!!))
        assertContentEquals(picture, assertNotNull(other.live.linkPhoto("ph1")))
    }
}
