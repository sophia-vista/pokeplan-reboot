package app.pokeplan.data

import app.cash.sqldelight.db.QueryResult
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import java.io.File
import javax.crypto.spec.SecretKeySpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CareSealingTest {
    private val doc = """{"routines":[{"id":"r1","title":"Water","createdOn":"2026-11-01","completions":["2026-11-01"]}],
        "diary":[{"id":"d1","day":"2026-11-03","atMillis":5,"note":"diary-secret"}],"breaks":[{"atMillis":1,"day":"2026-11-03","seconds":60}],
        "journal":[{"id":"j1","atMillis":9,"day":"2026-11-05","text":"journal-secret"}],"journalDraft":"draft-secret","settings":{"reminders":true}}"""

    private fun key(seed: Int) = AesGcmCipher(SecretKeySpec(ByteArray(32) { (it * 7 + seed).toByte() }, "AES"), "pokelife-care")
    private fun obj(text: String) = Json.parseToJsonElement(text) as JsonObject

    private fun clearPhone(file: String? = null): DataStore {
        val s = if (file == null) JvmDatabase.open() else JvmDatabase.open(file)
        s.live.activate(null, doc, 1); s.live.moveCareToTables(2)
        return s
    }

    private fun count(s: DataStore, sql: String): Long =
        s.driver.executeQuery(null, sql, { c -> QueryResult.Value(if (c.next().value) c.getLong(0) else null) }, 0).value ?: 0L

    private fun sealedTexts(s: DataStore): List<String> = listOf("care_routine", "care_diary_card", "care_journal_entry", "care_calm_break", "care_state").flatMap { t ->
        val out = mutableListOf<String>()
        s.driver.executeQuery(null, "SELECT json FROM $t", { c -> while (c.next().value) out += c.getString(0)!!; QueryResult.Unit }, 0)
        out
    }

    @Test
    fun anInstallWithRecordsInClearIsSealedOnceAndReadsBackEqual() {
        val s = clearPhone()
        val before = obj(s.live.read("care")!!)
        assertTrue(sealedTexts(s).any { "journal-secret" in it }, "the rows start in clear")
        assertEquals(1, count(s, "SELECT count(*) FROM care_journal_entry WHERE day IS NOT NULL"))

        s.careCipher = key(1)
        assertFalse(s.careTables.isSealed())
        assertTrue(s.careTables.seal(10))
        assertTrue(s.careTables.isSealed())
        assertEquals("10", s.db.dataQueries.meta(CareTables.META_CARE_SEALED_AT).executeAsOne())

        val texts = sealedTexts(s)
        assertTrue(texts.isNotEmpty() && texts.all { RowCipher.isSealed(it) }, "the diary, journal and state fields are sealed text")
        for (secret in listOf("diary-secret", "journal-secret", "draft-secret", "2026-11-05")) assertFalse(texts.any { secret in it }, "a row still shows $secret")
        assertEquals(0, count(s, "SELECT count(*) FROM care_journal_entry WHERE day IS NOT NULL") + count(s, "SELECT count(*) FROM care_diary_card WHERE day IS NOT NULL"))
        assertEquals(before, obj(s.live.read("care")!!), "Care reads back equal, field for field")
        assertEquals(0, count(s, "SELECT count(*) FROM care_calm_break WHERE day IS NOT NULL") + count(s, "SELECT count(*) FROM care_routine_completion"), "no date stays in clear")
        assertFalse(texts.any { "Water" in it || "2026-11-01" in it }, "the routine and the days it was ticked are sealed")

        assertFalse(s.careTables.seal(11), "it seals once")
        assertEquals("10", s.db.dataQueries.meta(CareTables.META_CARE_SEALED_AT).executeAsOne())
    }

    @Test
    fun anInstallThatSealedOnlyTheDiaryAndJournalSealsTheRestAtTheNextStart() {
        val s = clearPhone()
        val before = obj(s.live.read("care")!!)
        val k = key(1)
        s.careCipher = k
        for (t in listOf("care_diary_card", "care_journal_entry")) {
            val old = mutableListOf<Pair<String, String>>()
            s.driver.executeQuery(null, "SELECT key, json FROM $t", { c -> while (c.next().value) old += c.getString(0)!! to c.getString(1)!!; QueryResult.Unit }, 0)
            for ((id, json) in old) s.driver.execute(null, "UPDATE $t SET json = ?, day = NULL WHERE key = ?", 2) { bindString(0, k.seal(json)); bindString(1, id) }
        }
        val state = mutableListOf<Pair<String, String>>()
        s.driver.executeQuery(null, "SELECT key, json FROM care_state", { c -> while (c.next().value) state += c.getString(0)!! to c.getString(1)!!; QueryResult.Unit }, 0)
        for ((id, json) in state) s.driver.execute(null, "UPDATE care_state SET json = ? WHERE key = ?", 2) { bindString(0, k.seal(json)); bindString(1, id) }
        s.db.dataQueries.setMeta(CareTables.META_CARE_SEALED, CareTables.SEALED)
        s.db.dataQueries.setMeta(CareTables.META_CARE_SEALED_AT, "5")
        s.db.dataQueries.setMeta(CareTables.META_CARE_SCRUBBED, CareTables.SCRUBBED)
        assertEquals(before, obj(s.live.read("care")!!))

        assertTrue(s.careTables.seal(10))

        assertTrue(sealedTexts(s).all { RowCipher.isSealed(it) })
        assertEquals(before, obj(s.live.read("care")!!))
        assertEquals("5", s.db.dataQueries.meta(CareTables.META_CARE_SEALED_AT).executeAsOne())
        assertTrue(s.careTables.needsScrub(), "the old text is scrubbed again")
        assertFalse(s.careTables.seal(11))
    }

    @Test
    fun aRoutineTickedAfterTheSealLeavesNoDateInClear() {
        val s = clearPhone()
        s.careCipher = key(1); s.careTables.seal(10)
        s.live.write("care", s.live.read("care")!!.replace("\"2026-11-01\"]", "\"2026-11-01\",\"2026-11-02\"]"), 20)

        assertEquals(0, count(s, "SELECT count(*) FROM care_routine_completion"))
        assertTrue(sealedTexts(s).none { "2026-11-02" in it })
        assertTrue("2026-11-02" in s.live.read("care")!!)
    }

    @Test
    fun theCopyKeptAsideWhenCareMovedIntoTablesIsSealedToo() {
        val s = clearPhone()
        assertTrue("journal-secret" in s.live.read("aside:care:tables:2")!!)
        s.careCipher = key(1); s.careTables.seal(10)
        val aside = s.live.read("aside:care:tables:2")!!
        assertTrue(RowCipher.isSealed(aside) && "journal-secret" !in aside)
        assertEquals(obj(doc), obj(s.careCipher!!.open(aside)!!))
    }

    @Test
    fun newRowsWrittenAfterTheSealAreSealedAndOnlyChangedRowsAreRewritten() {
        val s = clearPhone()
        s.careCipher = key(1); s.careTables.seal(10)
        val next = obj(s.live.read("care")!!).toMutableMap()
        next["journal"] = Json.parseToJsonElement("""[{"id":"j1","atMillis":9,"day":"2026-11-05","text":"journal-secret"},{"id":"j2","atMillis":10,"day":"2026-11-06","text":"second-secret"}]""")
        s.live.write("care", JsonObject(next).toString(), 20)
        val texts = sealedTexts(s)
        assertTrue(texts.all { RowCipher.isSealed(it) } && texts.none { "second-secret" in it })
        assertEquals(2, count(s, "SELECT count(*) FROM care_journal_entry"))
        assertTrue("second-secret" in s.live.read("care")!!)
        s.driver.execute(null, "CREATE TABLE log(t TEXT)", 0)
        s.driver.execute(null, "CREATE TRIGGER l1 AFTER INSERT ON care_journal_entry BEGIN INSERT INTO log VALUES ('i'); END", 0)
        s.driver.execute(null, "CREATE TRIGGER l2 AFTER INSERT ON care_state BEGIN INSERT INTO log VALUES ('s'); END", 0)
        s.live.write("care", s.live.read("care")!!, 21)
        assertEquals(0, count(s, "SELECT count(*) FROM log"))
    }

    @Test
    fun aFreshInstallIsSealedFromItsFirstRow() {
        val s = JvmDatabase.open().also { it.live.activate(null, null, 1); it.careCipher = key(1); it.live.moveCareToTables(2) }
        assertTrue(s.careTables.seal(3), "nothing to rewrite, the marker is set")
        s.live.write("care", doc, 4)
        assertTrue(sealedTexts(s).all { RowCipher.isSealed(it) && "journal-secret" !in it })
        assertTrue("journal-secret" in s.live.read("care")!!)
    }

    @Test
    fun withoutTheKeyASealedCareIsLockedAndNothingIsWritten() {
        val s = clearPhone()
        s.careCipher = key(1); s.careTables.seal(10)
        s.careCipher = null
        assertNull(s.live.read("care"), "locked reads as empty")
        assertFailsWith<CareLockedException> { s.careTables.read() }
        assertFailsWith<CareLockedException> { s.live.write("care", "{}", 30) }
        assertFalse("care" in s.live.snapshot(), "a copy never holds a locked Care")
        s.careCipher = key(1)
        assertTrue("journal-secret" in s.live.read("care")!!, "the rows were not touched")
    }

    @Test
    fun aDifferentKeyLocksCareAndOnlyStartingOverSetsItsRowsAside() {
        val s = clearPhone()
        s.careCipher = key(1); s.careTables.seal(10)
        s.careCipher = key(2)
        assertNull(s.live.read("care"))
        val rows = sealedTexts(s)
        assertFailsWith<CareLockedException> { s.live.write("care", """{"journal":[]}""", 30) }
        assertEquals(rows, sealedTexts(s), "a save does not touch rows it cannot open")
        assertTrue(s.live.startOver("care"))
        s.live.write("care", """{"journal":[{"id":"n1","atMillis":1,"day":"2026-12-01","text":"new-secret"}]}""", 40)
        assertTrue("new-secret" in s.live.read("care")!!)
        assertFalse("journal-secret" in s.live.read("care")!!)
        val kept = s.live.names().filter { it.startsWith("aside:care:locked:") }
        assertEquals(1, kept.size)
        assertTrue("journal-secret" !in s.live.read(kept.single())!!, "still sealed in the copy")
    }

    @Test
    fun aSealingThatCannotFinishLeavesTheRowsInClear() {
        val s = clearPhone()
        s.careCipher = key(1)
        s.driver.execute(null, "CREATE TRIGGER no_seal BEFORE INSERT ON app_meta WHEN NEW.key = 'care_sealed' BEGIN SELECT RAISE(ABORT, 'no'); END", 0)
        assertFailsWith<Exception> { s.careTables.seal(10) }
        assertFalse(s.careTables.isSealed())
        assertTrue(sealedTexts(s).any { "journal-secret" in it }, "the rows written before the failure were rolled back")
        assertNotNull(s.live.read("care"))
    }

    @Test
    fun sealedRowsSurviveReopeningTheFileAndTheScrubForgetsTheOldText() {
        val f = File.createTempFile("care", ".db").also { it.delete(); it.deleteOnExit() }
        val s = clearPhone(f.path)
        val before = obj(s.live.read("care")!!)
        s.careCipher = key(1); assertTrue(s.careTables.seal(10)); assertTrue(s.careTables.needsScrub()); assertTrue(s.careTables.scrub())
        assertFalse(s.careTables.needsScrub())
        s.close()
        val again = JvmDatabase.open(f.path).also { it.careCipher = key(1) }
        assertTrue(again.integrityIssues().isEmpty())
        assertTrue(again.careTables.isSealed())
        assertEquals(before, obj(again.live.read("care")!!))
        assertFalse(f.readBytes().decodeToString().contains("journal-secret"), "the file itself no longer holds the entry")
    }

    @Test
    fun theSnapshotIsSealedWholeAndARestoreOnTheSamePhoneReadsBackEqual() {
        val s = clearPhone()
        val before = obj(s.live.read("care")!!)
        s.careCipher = key(1); s.careTables.seal(10)
        val copy = s.live.snapshot().getValue("care")
        assertTrue(RowCipher.isSealed(copy) && "journal-secret" !in copy)
        s.live.write("care", """{"journal":[]}""", 50)
        assertEquals(emptyList(), s.live.replaceAll(mapOf("care" to copy), 60))
        assertEquals(before, obj(s.live.read("care")!!))
    }

    @Test
    fun aRestoredCopyThatThisPhoneCannotOpenIsKeptAsideAndReported() {
        val a = clearPhone(); a.careCipher = key(1); a.careTables.seal(10)
        val copy = a.live.snapshot().getValue("care")
        val b = JvmDatabase.open().also { it.live.activate(null, null, 1); it.careCipher = key(2); it.live.moveCareToTables(2); it.careTables.seal(3) }
        assertEquals(listOf("care"), b.live.replaceAll(mapOf("care" to copy), 60))
        assertNull(b.live.read("care"))
    }

    @Test
    fun thePortableBundleSealsCareWithThePassphraseAndOpensAgain() {
        val s = clearPhone(); s.careCipher = key(1); s.careTables.seal(10)
        val sealer = Pbkdf2Sealer(iterations = 1_000)
        val docs = s.live.snapshot()
        val portable = BackupBundle.portable(docs, mapOf(LiveDocuments.CARE to s.careCipher!!), "correct horse battery", sealer)!!
        assertTrue(PassphraseSealer.isSealed(portable.getValue("care")))
        val text = BackupBundle.encode(portable, DataStore.SCHEMA_VERSION, 1)
        assertFalse("journal-secret" in text)
        val ready = assertNotNull(BackupBundle.stage(text, DataStore.SCHEMA_VERSION) as? BackupBundle.Staged.Ready)
        assertTrue(ready.needsPassphrase)
        assertNull(BackupBundle.unlock(ready, "wrong phrase", sealer))
        val opened = BackupBundle.unlock(ready, "correct horse battery", sealer)!!
        assertTrue("journal-secret" in opened.getValue("care"))
    }
}
