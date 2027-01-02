package app.pokeplan.data

import java.io.File
import javax.crypto.spec.SecretKeySpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BackupRetentionTest {
    private val day = 24 * 60 * 60 * 1000L
    private val monday = 1_793_491_200_000L + 12 * 60 * 60 * 1000L + day

    @Test
    fun aWeekOfDailyBackupsAndFourWeeklyOnesAreKept() {
        val taken = (0 until 60).map { monday + it * day }
        val kept = BackupRetention.keep(taken)
        val newest = taken.max()
        assertTrue((0 until 7).all { newest - it * day in kept }, "the last seven days")
        assertEquals(7 + 4, kept.size)
        val weekly = kept.filter { it < newest - 6 * day }.sortedDescending()
        assertEquals(4, weekly.size)
        assertEquals(4, weekly.map { (it - monday) / (7 * day) }.toSet().size, "four different weeks")
    }

    @Test
    fun twoBackupsOnOneDayKeepTheNewestAndAPhoneThatWasOffKeepsWhatItHas() {
        val morning = monday
        val evening = monday + 6 * 60 * 60 * 1000L
        assertEquals(setOf(evening), BackupRetention.keep(listOf(morning, evening)))
        val sparse = listOf(monday, monday + 40 * day, monday + 100 * day)
        assertEquals(sparse.toSet(), BackupRetention.keep(sparse))
    }

    @Test
    fun theDayIsThePlayersDayNotUtc() {
        val a = monday + 11 * 60 * 60 * 1000L + 30 * 60 * 1000L
        val b = a + 60 * 60 * 1000L
        assertEquals(2, BackupRetention.keep(listOf(a, b), 0).size)
        assertEquals(1, BackupRetention.keep(listOf(a, b), 2 * 60 * 60 * 1000L).size, "one day at UTC+2")
    }
}

class SealedBackupTest {
    private fun dir() = java.nio.file.Files.createTempDirectory("bk-sealed").toFile().also { it.deleteOnExit() }
    private fun cipher(seed: Int) = AesGcmCipher(SecretKeySpec(ByteArray(32) { (it * 5 + seed).toByte() }, "AES"), "pokelife-backup")

    @Test
    fun everyFileIsSealedAndOnlyTheSameKeyReadsItBack() {
        val s = JvmDatabase.open()
        s.live.activate("""{"journal":"my private diary"}""", """{"c":1}""", 0)
        val d = dir()
        val b = LiveBackup(d, sealWith = cipher(1), requireSeal = true)
        assertNotNull(b.take(s.live, 1000))
        val files = d.walkTopDown().filter { it.isFile && it.name.endsWith(".json") }.toList()
        assertTrue(files.isNotEmpty() && files.all { it.readText().startsWith(LiveBackup.SEALED) && "diary" !in it.readText() })
        assertEquals("""{"journal":"my private diary"}""", b.documentsOf(1000)!!["save"])
        assertNull(LiveBackup(d, sealWith = cipher(2)).documentsOf(1000), "another key opens nothing")
        assertNull(LiveBackup(d).documentsOf(1000), "no key opens nothing")
    }

    @Test
    fun withoutAKeyNothingIsWrittenInClearWhenSealingIsRequired() {
        val s = JvmDatabase.open()
        s.live.activate("{}", "{}", 0)
        val d = dir()
        val keyless = LiveBackup(d, requireSeal = true)
        assertTrue(keyless.keyMissing, "the caller can tell this from having nothing to save")
        assertNull(keyless.take(s.live, 1000))
        assertFalse(LiveBackup(d, sealWith = cipher(1), requireSeal = true).keyMissing)
        assertFalse(LiveBackup(d).keyMissing)
        assertTrue(d.walkTopDown().none { it.isFile })
    }

    @Test
    fun aPlainBackupOfAnEarlierBuildStillRestores() {
        val s = JvmDatabase.open()
        s.live.activate("""{"v":1}""", """{"c":1}""", 0)
        val d = dir()
        LiveBackup(d).take(s.live, 1000)
        s.live.write("save", """{"v":2}""", 2000)
        assertTrue(LiveBackup(d, sealWith = cipher(1)).restore(s.live, 1000, 3000))
        assertEquals("""{"v":1}""", s.live.read("save"))
    }

    @Test
    fun aClockCorrectionKeepsBothCopiesAndRestartsTheDailySchedule() {
        val s = JvmDatabase.open()
        s.live.activate("""{"v":1}""", null, 0)
        val b = LiveBackup(dir())
        assertNotNull(b.takeIfDue(s.live, 2000))
        assertNotNull(b.takeIfDue(s.live, 1000))
        assertNull(b.takeIfDue(s.live, 1001))
        assertEquals(listOf(2000L, 1000L), b.list().map { it.millis })
    }

    @Test
    fun recoverySkipsMissingDocumentsAndEmptyMarkers() {
        val s = JvmDatabase.open()
        s.live.activate("""{"v":1}""", null, 0)
        val b = LiveBackup(dir(), keep = 4)
        assertNotNull(b.take(s.live, 1000))
        s.live.write("save", """{"v":2}""", 1500)
        val missing = assertNotNull(b.take(s.live, 2000))
        assertTrue(File(missing, "save.json").delete())
        val empty = assertNotNull(b.take(s.live, 3000))
        File(empty, "DONE").writeText("")
        assertFalse(b.restore(s.live, 3000, 4000))
        assertFalse(b.restore(s.live, 2000, 4000))
        assertEquals("""{"v":2}""", s.live.read("save"))
        assertTrue(b.restoreNewest(s.live, 5000))
        assertEquals("""{"v":1}""", s.live.read("save"))
    }

    @Test
    fun restoreNewestSkipsABackupItCannotOpen() {
        val s = JvmDatabase.open()
        s.live.activate("""{"v":1}""", """{"c":1}""", 0)
        val d = dir()
        val later = 2 * 24 * 60 * 60 * 1000L
        LiveBackup(d, sealWith = cipher(1)).take(s.live, 1000)
        s.live.write("save", """{"v":2}""", 1500)
        LiveBackup(d, sealWith = cipher(2)).take(s.live, later)
        val b = LiveBackup(d, sealWith = cipher(1))
        assertTrue(b.restoreNewest(s.live, later + 1000))
        assertEquals("""{"v":1}""", s.live.read("save"))
        assertFalse(b.list().isEmpty())
    }
    @Test
    fun aBackupThatNeverFinishedIsRemovedOnceItIsAnHourOldAndAFreshOneIsLeftAlone() {
        val s = JvmDatabase.open()
        s.live.activate("""{"v":1}""", """{"c":1}""", 0)
        val d = dir()
        val now = 10 * 24 * 60 * 60 * 1000L
        File(d, (now - 2 * 60 * 60 * 1000L).toString()).also { it.mkdirs(); File(it, "save.json.tmp").writeText("x") }
        File(d, (now - 10 * 60 * 1000L).toString()).also { it.mkdirs(); File(it, "save.json.tmp").writeText("x") }
        assertNotNull(LiveBackup(d).take(s.live, now))
        assertEquals(setOf(now, now - 10 * 60 * 1000L).map { it.toString() }.toSet(), d.list()!!.toSet(), "the old partial folder is gone, a take still under way is kept")
    }

    @Test
    fun aTakeThatFailsHalfwayLeavesNoFolderBehind() {
        val s = JvmDatabase.open()
        s.live.activate("""{"v":1}""", """{"c":1}""", 0)
        val d = dir()
        val broken = object : RowCipher {
            override fun seal(plain: String): String = error("no key")
            override fun open(sealed: String): String? = null
        }
        kotlin.test.assertFails { LiveBackup(d, sealWith = broken).take(s.live, 1000) }
        assertTrue(d.list().orEmpty().isEmpty())
        val good = LiveBackup(d, sealWith = cipher(1), requireSeal = true)
        assertNotNull(good.take(s.live, 1000))
        kotlin.test.assertFails { LiveBackup(d, sealWith = broken).take(s.live, 1000) }
        assertEquals(listOf(1000L), good.list().map { it.millis })
        assertEquals("""{"v":1}""", good.documentsOf(1000)?.get("save"))
        s.close()
    }
}
