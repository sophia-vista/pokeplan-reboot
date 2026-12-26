package app.pokeplan.app.storage

import java.io.File
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SavedDocumentTest {
    @Serializable
    data class Doc(val n: Int = 0)

    private val json = Json
    private fun document(storage: Storage) = SavedDocument(storage, Doc.serializer(), json) { Doc() }
    private fun folder(): File = Files.createTempDirectory("saved-document").toFile()

    @Test
    fun aRestoreIsWhatTheNextEditBuildsOnNotTheOlderCopyAStoreHeld() {
        val key = "restore-test-${System.nanoTime()}"
        val disk = object : Storage {
            var text: String? = null
            override val shareKey: Any get() = key
            override val deferred: Boolean get() = true
            override fun load() = text
            override fun save(text: String) { this.text = text }
            override fun keepAside(text: String) {}
        }
        val doc = document(disk)
        doc.write(Doc(1))
        doc.write(Doc(2))
        StoreWrites.replacing(listOf(key)) { disk.text = "{\"n\":40}" }
        doc.update { it.copy(n = it.n + 1) }
        assertTrue(StoreWrites.flush())
        assertEquals(Doc(41), doc.value, "the edit lands on the restored document")
        assertEquals("{\"n\":41}", disk.text)
    }

    @Test
    fun aSaveThatThrowsLeavesTheDocumentAndItsListenersAsTheyWere() {
        val failing = object : Storage {
            var fail = false
            var text: String? = null
            override fun load() = text
            override fun save(text: String) { if (fail) throw java.io.IOException("disk full"); this.text = text }
            override fun keepAside(text: String) {}
        }
        val doc = document(failing)
        val heard = mutableListOf<Int>()
        doc.observe { heard += it.n }
        doc.write(Doc(1))
        failing.fail = true
        assertFailsWith<java.io.IOException> { doc.write(Doc(2)) }
        assertEquals(Doc(1), doc.value, "the memory never gets ahead of the disk")
        assertEquals(listOf(1), heard)
        failing.fail = false
        doc.write(Doc(3))
        assertEquals(Doc(3), doc.value)
    }

    @Test
    fun anUnreadableFileFallsBackOnTheCopyFromBeforeItsLastWrite() {
        val dir = folder()
        val file = File(dir, "save.json")
        val storage = FileStorage(file)
        val first = document(storage)
        first.write(Doc(1))
        first.write(Doc(2))
        file.writeText("{not json")

        val storage2 = FileStorage(file)
        val reopened = document(storage2)
        assertEquals(Doc(1), reopened.value, "the previous good save, not an empty one")
        assertEquals("{\"n\":1}", file.readText(), "and the file is good again, so the next write does not copy the damaged one over the backup")
        assertTrue(dir.listFiles().orEmpty().any { it.name.startsWith("save.json.unreadable-") && it.readText() == "{not json" }, "the damaged file is kept aside")
        reopened.write(Doc(5))
        assertEquals(Doc(5), document(FileStorage(file)).value)
    }

    @Test
    fun withNoUsableBackupTheDocumentStartsEmptyAndKeepsTheDamagedFile() {
        val storage = MemoryStorage("{not json")
        storage.backup = "{also not json"
        assertEquals(Doc(), document(storage).value)
        assertEquals("{not json", storage.keptAside)
    }

    @Test
    fun aFailedReplaceNeverWritesOverTheLiveSave() {
        val dir = folder()
        val file = File(dir, "save.json")
        val storage = FileStorage(file)
        storage.save("{\"n\":1}")
        File(dir, "save.json.tmp").mkdir()
        assertFailsWith<java.io.IOException> { storage.save("{\"n\":2}") }
        assertEquals("{\"n\":1}", file.readText())
    }

    @Test
    fun changesFromManyThreadsAreAllKept() {
        val doc = document(MemoryStorage())
        val threads = 8
        val each = 200
        val pool = Executors.newFixedThreadPool(threads)
        val go = CountDownLatch(1)
        repeat(threads) { pool.execute { go.await(); repeat(each) { doc.update { it.copy(n = it.n + 1) } } } }
        go.countDown()
        pool.shutdown()
        assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS))
        assertEquals(threads * each, doc.value.n)
    }

    @Test
    fun theBackupHoldsTheSaveBeforeTheLastWrite() {
        val file = File(folder(), "save.json")
        val storage = FileStorage(file)
        storage.save("one")
        assertEquals(null, storage.loadBackup())
        storage.save("two")
        assertEquals("one", storage.loadBackup())
        assertNotNull(storage.load())
        assertEquals("two", storage.load())
    }

    @Test
    fun aSecondHandleReusesTheDecodedSaveUntilSomethingWritesIt() {
        val cache = DecodedCache()
        var loads = 0
        var text: String? = """{"n":1}"""
        val storage = object : Storage {
            override val shareKey: Any get() = "a_second_handle_reuses_the_decoded_save"
            override val decoded: DecodedCache get() = cache
            override fun load(): String? { loads++; return text }
            override fun save(next: String) { text = next }
            override fun keepAside(text: String) {}
        }
        fun open() = document(storage)

        val first = open()
        assertEquals(1, open().value.n)
        assertEquals(1, loads)

        first.write(Doc(2))
        assertEquals(2, open().value.n)
        assertEquals(2, loads)
        assertEquals(2, open().value.n)
        assertEquals(2, loads)

        text = """{"n":3}"""
        SharedDocuments.replaced(storage.shareKey)
        assertEquals(3, open().value.n)
    }

    private class SlowDisk(override val shareKey: Any? = null) : Storage {
        override val deferred = true
        val gate = CountDownLatch(1)
        val started = CountDownLatch(1)
        @Volatile var text: String? = null
        val saves = java.util.concurrent.CopyOnWriteArrayList<String>()
        @Volatile var ok = true
        override fun load() = text
        override fun save(text: String) { saved(text) }
        override fun saved(text: String): Boolean {
            started.countDown()
            gate.await(10, TimeUnit.SECONDS)
            saves += text
            if (ok) this.text = text
            return ok
        }
        override fun keepAside(text: String) {}
    }

    @Test
    fun aDeferredWriteIsShownAtOnceAndReachesTheDiskAfterAFlush() {
        val disk = SlowDisk()
        val doc = document(disk)
        val heard = mutableListOf<Int>()
        doc.observe { heard += it.n }
        doc.write(Doc(1))
        assertEquals(Doc(1), doc.value, "the screen has it while the disk write is still waiting")
        assertEquals(listOf(1), heard)
        assertEquals(null, disk.text)
        disk.gate.countDown()
        assertTrue(StoreWrites.flush())
        assertEquals("{\"n\":1}", disk.text)
    }

    @Test
    fun quickChangesWhileTheDiskIsBusyAreBatchedAndTheNewestWins() {
        val disk = SlowDisk()
        val doc = document(disk)
        doc.write(Doc(1))
        assertTrue(disk.started.await(5, TimeUnit.SECONDS))
        doc.write(Doc(2)); doc.write(Doc(3)); doc.write(Doc(4))
        disk.gate.countDown()
        assertTrue(StoreWrites.flush())
        assertEquals(listOf("{\"n\":1}", "{\"n\":4}"), disk.saves.toList(), "the one in flight, then only the newest")
        assertEquals("{\"n\":4}", disk.text)
    }

    @Test
    fun theTickSyncNeverWaitsForTheStoreLockAndCatchesUpOnALaterTick() {
        val key = Any()
        val disk = SlowDisk(key)
        val first = document(disk)
        val other = document(disk)
        first.write(Doc(5))
        val holding = CountDownLatch(1)
        val release = CountDownLatch(1)
        val busy = Executors.newSingleThreadExecutor()
        val busyDisk = SlowDisk().also { it.gate.countDown() }
        busy.submit { document(busyDisk).update { holding.countDown(); release.await(10, TimeUnit.SECONDS); it } }
        assertTrue(holding.await(5, TimeUnit.SECONDS))
        val started = System.nanoTime()
        assertEquals(false, other.sync(), "a busy lock skips this tick")
        assertTrue(System.nanoTime() - started < 1_000_000_000L, "without waiting for the lock")
        release.countDown()
        busy.shutdown(); assertTrue(busy.awaitTermination(5, TimeUnit.SECONDS))
        assertEquals(true, other.sync(), "the next tick catches up")
        assertEquals(Doc(5), other.value)
        disk.gate.countDown()
        assertTrue(StoreWrites.flush())
    }

    @Test
    fun anotherStoreInThisProcessSeesAChangeThatIsNotOnDiskYet() {
        val key = Any()
        val disk = SlowDisk(key)
        val first = document(disk)
        val other = document(disk)
        first.write(Doc(7))
        repeat(200) { if (!other.sync() && other.value != Doc(7)) Thread.sleep(10) }
        assertEquals(Doc(7), other.value, "read from the pending text, not the stale disk")
        disk.gate.countDown()
        assertTrue(StoreWrites.flush())
        assertEquals(Doc(7), document(disk).value, "and a store opened after the write reads the disk")
    }

    @Test
    fun aDeferredWriteThatFailsKeepsTheChangeForOthersAndTheNextWriteStillSaves() {
        val key = Any()
        val disk = SlowDisk(key).apply { ok = false }
        val doc = document(disk)
        doc.write(Doc(1))
        disk.gate.countDown()
        assertTrue(StoreWrites.flush())
        assertEquals(null, disk.text)
        assertEquals(Doc(1), document(disk).value, "still readable in this process")
        disk.ok = true
        doc.write(Doc(2))
        assertTrue(StoreWrites.flush())
        assertEquals("{\"n\":2}", disk.text)
    }

    @Test
    fun aDeferredWriteThatThrowsIsTriedAgainSoTheChangeSurvivesARestart() {
        val flaky = object : Storage {
            override val deferred = true
            var fails = 2
            @Volatile var text: String? = null
            override fun load() = text
            override fun save(text: String) { saved(text) }
            override fun saved(text: String): Boolean {
                if (fails-- > 0) throw OutOfMemoryError("encoding a big document")
                this.text = text
                return true
            }
            override fun keepAside(text: String) {}
        }
        val doc = document(flaky)
        doc.write(Doc(5))
        assertTrue(StoreWrites.flush())
        assertEquals("{\"n\":5}", flaky.text, "the third try reached the disk")
    }

    @Test
    fun aDeferredWriteThatKeepsThrowingIsReportedAndTheNextWriteStillSaves() {
        val broken = object : Storage {
            override val deferred = true
            var fail = true
            @Volatile var text: String? = null
            override fun load() = text
            override fun save(text: String) { saved(text) }
            override fun saved(text: String): Boolean { if (fail) error("database error"); this.text = text; return true }
            override fun keepAside(text: String) {}
        }
        StoreWrites.failed = false
        val doc = document(broken)
        doc.write(Doc(1))
        assertTrue(StoreWrites.flush())
        assertTrue(StoreWrites.failed, "the failure is not silent")
        assertEquals(null, broken.text)
        broken.fail = false
        doc.write(Doc(2))
        assertTrue(StoreWrites.flush())
        assertEquals("{\"n\":2}", broken.text)
    }

    @Test
    fun twoStoresOnOneFileNeverWriteAnOlderTextOverANewerOne() {
        val key = Any()
        val disk = SlowDisk(key)
        val a = document(disk)
        val b = document(disk)
        a.update { it.copy(n = it.n + 1) }
        assertTrue(disk.started.await(5, TimeUnit.SECONDS))
        b.update { it.copy(n = it.n + 1) }
        a.update { it.copy(n = it.n + 1) }
        b.update { it.copy(n = it.n + 1) }
        assertEquals(4, b.value.n, "each store builds on what the other one has pending")
        disk.gate.countDown()
        assertTrue(StoreWrites.flush())
        assertEquals("{\"n\":4}", disk.saves.last(), "the newest text is the last one written")
        assertEquals("{\"n\":4}", disk.text)
        assertEquals(Doc(4), document(disk).value)
    }

    @Test
    fun aFullPhoneIsReportedLikeAnyOtherFailedWrite() {
        StoreWrites.failed = false
        val disk = SlowDisk(Any()).apply { ok = false }
        disk.gate.countDown()
        document(disk).write(Doc(1))
        assertTrue(StoreWrites.flush())
        assertTrue(StoreWrites.acknowledge(), "the player is told the change is not on the phone")
        assertFalse(StoreWrites.acknowledge(), "once for each failed write")
    }
}
