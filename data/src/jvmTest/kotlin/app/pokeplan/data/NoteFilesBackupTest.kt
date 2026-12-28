package app.pokeplan.data

import javax.crypto.spec.SecretKeySpec
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

class NoteFilesBackupTest {
    private class Files : PhotoFiles {
        val kept = mutableMapOf<String, ByteArray>()
        override fun put(id: String, bytes: ByteArray) { kept[id] = bytes }
        override fun get(id: String): ByteArray? = kept[id]
        override fun size(id: String): Long? = kept[id]?.size?.toLong()
        override fun delete(id: String) { kept.remove(id) }
        override fun list(): List<Pair<String, Long>> = kept.keys.map { it to 0L }
    }

    private fun key(seed: Int) = AesGcmCipher(SecretKeySpec(ByteArray(32) { (it * 7 + seed).toByte() }, "AES"))

    private fun phone(seed: Int, files: Files) = JvmDatabase.open().also { it.notesCipher = key(seed); it.noteFiles = files; it.live.activate(null, null, 1) }

    @Test
    fun aCopyThatLeavesThePhoneCarriesTheFilesSealed() {
        val picture = "a very private picture".encodeToByteArray()
        val old = Files()
        val home = phone(1, old)
        old.put("a1", key(1).sealBytes(picture))
        val note = """{"notes":[{"body":"![x](note-file:a1)"}]}"""
        home.live.write("notes", note, 3)

        assertFalse("blobs" in key(1).open(home.live.snapshot().getValue("notes"))!!, "daily copies leave the files out")
        val sealer = Pbkdf2Sealer(iterations = 1_000)
        val portable = assertNotNull(BackupBundle.portable(home.live.withFiles(home.live.snapshot()).documents, mapOf("notes" to key(1)), "correct horse battery", sealer))
        val staged = BackupBundle.stage(BackupBundle.encode(portable, DataStore.SCHEMA_VERSION, 4), DataStore.SCHEMA_VERSION) as BackupBundle.Staged.Ready

        val new = Files()
        val other = phone(2, new)
        other.live.replaceAll(assertNotNull(BackupBundle.unlock(staged, "correct horse battery", sealer)), 5)

        assertEquals(note, other.live.read("notes"))
        assertContentEquals(picture, key(2).openBytes(new.kept.getValue("a1")))
    }

    @Test
    fun aCopyThatLeavesThePhoneCarriesRecipePhotos() {
        val picture = "a picture of adobo".encodeToByteArray()
        val old = Files()
        val home = phone(1, Files()).also { it.recipeFiles = old }
        old.put("b2", picture)
        val base = """{"recipes":[{"id":"r","name":"Adobo","photo":"b2"}]}"""
        home.live.write(LiveDocuments.BASE, base, 3)

        val sealer = Pbkdf2Sealer(iterations = 1_000)
        val portable = assertNotNull(BackupBundle.portable(home.live.withFiles(home.live.snapshot()).documents, emptyMap(), "correct horse battery", sealer))
        val staged = BackupBundle.stage(BackupBundle.encode(portable, DataStore.SCHEMA_VERSION, 4), DataStore.SCHEMA_VERSION) as BackupBundle.Staged.Ready

        val new = Files()
        val other = phone(2, Files()).also { it.recipeFiles = new }
        other.live.replaceAll(assertNotNull(BackupBundle.unlock(staged, "correct horse battery", sealer)), 5)

        assertFalse("blobs" in other.live.read(LiveDocuments.BASE)!!)
        assertContentEquals(picture, new.kept.getValue("b2"))
    }

    @Test
    fun savedPlacesAreSealedOnThePhoneAndInACopy() {
        val home = phone(1, Files())
        val places = """{"places":[{"name":"Office","latitude":14.5}]}"""
        home.live.write("places", places, 3)
        val stored = home.live.snapshot().getValue("places")
        assertFalse("Office" in stored)

        val sealer = Pbkdf2Sealer(iterations = 1_000)
        val portable = assertNotNull(BackupBundle.portable(home.live.snapshot(), mapOf("places" to key(1)), "correct horse battery", sealer))
        assertFalse("Office" in BackupBundle.encode(portable, DataStore.SCHEMA_VERSION, 4))
        val staged = BackupBundle.stage(BackupBundle.encode(portable, DataStore.SCHEMA_VERSION, 4), DataStore.SCHEMA_VERSION) as BackupBundle.Staged.Ready
        val other = phone(2, Files())
        other.live.replaceAll(assertNotNull(BackupBundle.unlock(staged, "correct horse battery", sealer)), 5)
        assertEquals(places, other.live.read("places"))
    }

    @Test
    fun aFileThatIsGoneOrCannotBeOpenedIsCountedAndTheRestStillGoes() {
        val notes = Files(); val recipes = Files()
        val home = phone(1, notes).also { it.recipeFiles = recipes }
        notes.put("a1", key(1).sealBytes("kept".encodeToByteArray()))
        notes.put("a2", key(2).sealBytes("sealed on another phone".encodeToByteArray()))
        recipes.put("b1", "kept".encodeToByteArray())
        home.live.write("notes", """{"notes":[{"body":"![x](note-file:a1) ![y](note-file:a2) ![z](note-file:a3) ![z](note-file:a3)"}]}""", 3)
        home.live.write(LiveDocuments.BASE, """{"recipes":[{"id":"r","photo":"b1"},{"id":"s","photo":"b2"},{"id":"t","photo":""}]}""", 3)

        val whole = home.live.withFiles(home.live.snapshot())
        assertEquals(mapOf("notes" to 2, "home" to 1), whole.missing)
        assertEquals(true, "blobs" in key(1).open(whole.documents.getValue("notes"))!!)
        assertEquals(mapOf("notes" to 1, "home" to 1), home.live.missingFiles(), "a daily look only asks whether the file is there")
        recipes.put("b2", ByteArray(3)); notes.put("a3", key(1).sealBytes(ByteArray(3))); notes.put("a2", key(1).sealBytes(ByteArray(3)))
        assertEquals(emptyMap(), home.live.withFiles(home.live.snapshot()).missing)
        assertEquals(emptyMap(), home.live.missingFiles())
    }

    @Test
    fun aDailyBackupRemembersWhatWasMissing() {
        val dir = kotlin.io.path.createTempDirectory("daily").toFile()
        val home = phone(1, Files()).also { it.recipeFiles = Files() }
        home.live.write(LiveDocuments.BASE, """{"recipes":[{"id":"r","photo":"b1"}]}""", 3)
        val backups = LiveBackup(dir)
        assertNotNull(backups.take(home.live, 1_000))
        assertEquals(mapOf("home" to 1), backups.list().single().missing)
        home.recipeFiles!!.put("b1", ByteArray(3))
        assertNotNull(backups.take(home.live, 2_000))
        assertEquals(emptyMap(), backups.list().first().missing)
    }
}
