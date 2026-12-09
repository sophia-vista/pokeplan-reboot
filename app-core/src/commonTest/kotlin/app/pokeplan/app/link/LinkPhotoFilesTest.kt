package app.pokeplan.app.link

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.storage.Storage
import app.pokeplan.app.testing.FakeClock
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A LINK photo whose bytes live in a file outside the document (`MODULES/LINK.md` 3.3A). */
class LinkPhotoFilesTest {
    private class FileStorage(val files: MutableMap<String, ByteArray> = mutableMapOf()) : Storage {
        val inner = MemoryStorage()
        val sweeps = mutableListOf<Pair<Set<String>, Long>>()
        override fun load() = inner.load()
        override fun save(text: String) = inner.save(text)
        override fun keepAside(text: String) = inner.keepAside(text)
        override fun photo(id: String) = files[id]
        override fun sweepPhotos(keep: Set<String>, graceMillis: Long) { sweeps += keep to graceMillis }
    }

    private fun link(storage: Storage): LinkStore {
        val clock = FakeClock(1_000_000L)
        val game = GameStore(MemoryStorage(), clock, TimeZone.UTC, Random(7))
        return LinkStore(storage, clock, game, TimeZone.UTC, rng = Random(3))
    }

    /** A memory holding one photo whose bytes are only in the file store, as the live database holds them after the move. */
    private fun withStoredPhoto(): Pair<FileStorage, LinkStore> {
        val storage = FileStorage()
        val first = link(storage)
        val memory = assertNotNull(first.saveMemory(null, "Day out", addPhotos = listOf(LinkStore.NewPhoto("AQID"))).record)
        val photo = first.photosOf(memory.id).single()
        storage.files[photo.id] = byteArrayOf(1, 2, 3)
        val text = assertNotNull(storage.inner.load())
        storage.inner.save(text.replace(Regex("\"data\"\\s*:\\s*\"AQID\""), "\"data\":\"\""))
        val reopened = link(storage)
        assertEquals("", reopened.photosOf(memory.id).single().data, "the reopened document holds no bytes")
        return storage to reopened
    }

    @Test
    fun aPhotoWithNoInlineBytesIsReadFromItsFileAndInlineBytesWin() {
        val (_, link) = withStoredPhoto()
        val photo = link.data.photos.single()
        assertEquals(listOf<Byte>(1, 2, 3), link.photoBytes(photo)?.toList())
        assertEquals(listOf<Byte>(1, 2, 3), link.photoBytes(photo.copy(data = "AQID"))?.toList(), "inline bytes are decoded")
        assertNull(link.photoBytes(photo.copy(id = "gone")))
    }

    @Test
    fun theExportCarriesTheBytesBackInline() {
        val (_, link) = withStoredPhoto()
        val json = link.export()
        assertTrue("\"data\":\"AQID\"" in json.replace(" ", ""), "the export holds the image, not an empty field")
    }

    @Test
    fun savingAMemoryThatKeepsAStoredPhotoIsNotRefusedAsEmpty() {
        val (_, link) = withStoredPhoto()
        val memory = link.data.memories.single()
        val saved = link.saveMemory(memory.id, "Day out, renamed")
        assertNotNull(saved.record, saved.refused)
        assertEquals(1, link.photosOf(memory.id).size)
    }

    @Test
    fun erasingMemoriesOrEverythingSweepsTheFilesAtOnce() {
        val (storage, link) = withStoredPhoto()
        link.erase(app.pokeplan.link.LinkKinds.MEMORIES)
        assertEquals(emptySet<String>() to 0L, storage.sweeps.last())
        link.eraseAll()
        link.resetAll()
        assertEquals(3, storage.sweeps.size)
        assertTrue(storage.sweeps.all { it == emptySet<String>() to 0L })
    }
}
