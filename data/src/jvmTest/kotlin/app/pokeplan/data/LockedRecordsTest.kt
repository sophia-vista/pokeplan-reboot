package app.pokeplan.data

import java.io.File
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LockedRecordsTest {
    private val day = LiveBackup.DAY
    private val now = 1_793_000_000_000L

    private class TrickyKey(seed: Int) : SecretKey {
        private val good = SecretKeySpec(ByteArray(32) { (it * 11 + seed).toByte() }, "AES")
        var faults = 0
        override fun getAlgorithm(): String = good.algorithm
        override fun getFormat(): String = good.format
        override fun getEncoded(): ByteArray { if (faults > 0) { faults--; error("the keystore did not answer") }; return good.encoded }
    }

    private val documents = mapOf(
        "care" to """{"journal":[{"id":"j1","atMillis":1,"day":"2026-12-01","text":"care-secret"}]}""",
        "heal" to """{"hydration":[{"id":"d1","atMillis":1,"day":"2026-12-01","ml":300,"what":"heal-secret"}]}""",
        "link" to """{"people":[{"id":"p1","name":"link-secret"}]}""",
        "mint" to """{"accounts":[{"id":"a1","name":"mint-secret","type":"CASH","currency":"PHP"}],"transactions":[]}""",
    )

    private val tables = listOf("care_journal_entry", "care_state", "heal_hydration", "heal_state", "link_person", "link_state", "mint_account", "mint_state")

    private fun phone(keys: (String) -> RowCipher, path: String? = null): DataStore {
        val s = if (path == null) JvmDatabase.open() else JvmDatabase.open(path)
        s.live.activate(null, null, 1)
        s.live.moveCareToTables(2); s.live.moveHealToTables(3); s.live.moveLinkToTables(4)
        useKeys(s, keys)
        s.live.moveMintToTables(5)
        for ((name, json) in documents) s.live.write(name, json, 6)
        s.careTables.seal(7); s.healTables.seal(8); s.linkTables.seal(9)
        return s
    }

    private fun useKeys(s: DataStore, keys: (String) -> RowCipher) {
        s.careCipher = keys("care"); s.healCipher = keys("heal"); s.linkCipher = keys("link"); s.mintCipher = keys("mint")
    }

    private fun raw(s: DataStore): String = tables.joinToString("\n") { t ->
        val rows = RecordRows(s)
        if (t.endsWith("_state")) "$t ${rows.state(t)}" else "$t ${rows.records(t).map { it.key to it.json }}"
    }

    private fun keyed(seed: Int): (String) -> RowCipher = { name -> AesGcmCipher(SecretKeySpec(ByteArray(32) { (it * 11 + seed).toByte() }, "AES"), "pokelife-$name") }

    @Test
    fun aKeyThatStumblesOnceIsAskedAgain() {
        val key = TrickyKey(1)
        val c = AesGcmCipher(key, "pokelife-heal")
        key.faults = 1
        val sealed = c.seal("tea")
        key.faults = 2
        assertEquals("tea", c.open(sealed))
        key.faults = 1
        val file = c.sealBytes(byteArrayOf(1, 2, 3))
        key.faults = 1
        assertTrue(byteArrayOf(1, 2, 3).contentEquals(c.openBytes(file)))
    }

    @Test
    fun aKeyThatKeepsFailingIsAFaultWhileAWrongKeyOrADamagedTextIsNotOpened() {
        val key = TrickyKey(1)
        val c = AesGcmCipher(key, "pokelife-heal")
        val sealed = c.seal("tea")
        assertNull(AesGcmCipher(TrickyKey(2), "pokelife-heal").open(sealed))
        assertNull(AesGcmCipher(TrickyKey(1), "pokelife-care").open(sealed))
        assertNull(c.open(RowCipher.PREFIX + "%%%"))
        assertNull(c.open(RowCipher.PREFIX + "AAAA"))
        assertNull(c.open("tea"))
        key.faults = 1_000
        assertFailsWith<KeyFaultException> { c.open(sealed) }
        assertFailsWith<KeyFaultException> { c.seal("tea") }
        assertFalse(c.opens(sealed))
    }

    @Test
    fun aFaultWhileOpeningLocksTheModuleAndTheNextSaveLeavesEveryRowAsItWas() {
        val file = File.createTempFile("fault", ".db").also { it.delete(); it.deleteOnExit() }
        val keys = documents.keys.associateWith { TrickyKey(it.length + it.first().code) }
        val cipher: (String) -> RowCipher = { AesGcmCipher(keys.getValue(it), "pokelife-$it") }
        phone(cipher, file.path).close()
        for (name in documents.keys) {
            val s = JvmDatabase.open(file.path).also { useKeys(it, cipher) }
            val before = raw(s)
            keys.getValue(name).faults = 1_000_000
            assertNull(s.live.read(name), name)
            assertFalse(s.live.canOpen(name), name)
            assertFailsWith<SealedRowsException>(name) { s.live.readOrRefuse(name) }
            assertFailsWith<SealedRowsException>(name) { s.live.write(name, "{}", 20) }
            assertFalse(name in s.live.snapshot(), name)
            assertEquals(listOf(name), s.live.unopenable())
            assertEquals(before, raw(s), name)
            keys.getValue(name).faults = 0
            assertTrue(s.live.canOpen(name), name)
            assertTrue("$name-secret" in s.live.read(name)!!, name)
            assertEquals(emptyList(), s.live.unopenable())
            s.close()
        }
    }

    @Test
    fun withAnotherKeyNoSaveTouchesTheRowsAndTheOldKeyStillOpensThem() {
        val s = phone(keyed(1))
        val before = raw(s)
        useKeys(s, keyed(2))
        for (name in documents.keys) {
            assertTrue(s.live.holdsSealed(name), name)
            assertFalse(s.live.canOpen(name), name)
            assertFailsWith<SealedRowsException>(name) { s.live.write(name, "{}", 20) }
        }
        assertEquals(before, raw(s))
        assertTrue(s.live.names().none { it.startsWith("aside:") })
        useKeys(s, keyed(1))
        for (name in documents.keys) assertTrue("$name-secret" in s.live.read(name)!!, name)
    }

    @Test
    fun startingFreshKeepsTheOldRowsSealedAsideWithTheirPlacesAndGivesAnEmptyModule() {
        val s = phone(keyed(1))
        val json = RecordRows(s).records("heal_hydration").single().json
        s.careCipher = null; s.healCipher = null; s.linkCipher = null; s.mintCipher = null
        s.newKey = null
        for (name in documents.keys) assertFalse(s.live.startOver(name), "without a way to make a key nothing moves: $name")
        s.newKey = keyed(2)
        for ((name, text) in documents) {
            assertTrue(s.live.startOver(name), name)
            assertFalse(s.live.startOver(name), "once is enough: $name")
            assertTrue(s.live.canOpen(name), name)
            assertFalse("$name-secret" in s.live.read(name).orEmpty(), name)
            s.live.write(name, text.replace("secret", "again"), 30)
            assertTrue("$name-again" in s.live.read(name)!!, name)
            val aside = s.db.dataQueries.liveRead(s.db.dataQueries.liveNames().executeAsList().single { it.startsWith("aside:$name:locked:") }).executeAsOne()
            assertFalse("secret" in aside, name)
            assertTrue(s.live.holdsSealed(name))
        }
        val kept = s.db.dataQueries.liveRead(s.db.dataQueries.liveNames().executeAsList().single { it.startsWith("aside:heal:locked:") }).executeAsOne()
        assertTrue("\"key\":\"d1\"" in kept && json in kept)
        assertFalse(raw(s).contains("again"), "what is written after a fresh start is sealed")
    }

    @Test
    fun aCopyFromElsewhereGoesOverALockedModuleAndTheLockedRowsStayAside() {
        val s = phone(keyed(1))
        useKeys(s, keyed(2))
        assertEquals(emptyList(), s.live.replaceAll(documents.mapValues { it.value.replace("secret", "copy") }, now))
        for (name in documents.keys) {
            assertTrue("$name-copy" in s.live.read(name)!!, name)
            assertEquals(1, s.db.dataQueries.liveNames().executeAsList().count { it.startsWith("aside:$name:locked:") }, name)
        }
        assertFalse("copy" in raw(s))
    }

    @Test
    fun aCopyThatCannotBeOpenedLeavesTheRowsAlone() {
        val s = phone(keyed(1))
        val before = raw(s)
        val foreign = documents.mapValues { (name, text) -> keyed(5)(name).seal(text) }
        assertEquals(documents.keys, s.live.replaceAll(foreign, now).toSet())
        assertEquals(before, raw(s))
        useKeys(s, keyed(2))
        assertEquals(documents.keys, s.live.replaceAll(foreign + ("base" to "{}"), now + 1).toSet())
        assertEquals("{}", s.live.read("base"), "the rest of the copy is still put back")
        assertEquals(before, raw(s))
    }

    @Test
    fun theLastBackupThatHoldsALockedModuleIsNeverPruned() {
        val s = phone(keyed(1))
        val d = java.nio.file.Files.createTempDirectory("locked-prune").toFile()
        val b = LiveBackup(d)
        assertNotNull(b.take(s.live, now))
        assertTrue(b.holds("heal"))
        s.healCipher = keyed(2)("heal"); s.linkCipher = keyed(2)("link")
        for (n in 1..60) assertNotNull(b.take(s.live, now + n * day))
        val holding = b.list().filter { "heal" in it.documents }
        assertEquals(listOf(now), holding.map { it.millis })
        assertTrue(b.list().first().leftOut == listOf("heal", "link"))
        s.healCipher = keyed(1)("heal"); s.linkCipher = keyed(1)("link")
        for (n in 61..120) b.take(s.live, now + n * day)
        assertFalse(b.list().any { it.millis == now }, "once Heal is copied again the old copy goes in its turn")
    }

    @Test
    fun notesThatCannotBeOpenedAreNotOverwrittenUntilTheyAreStartedOver() {
        val s = JvmDatabase.open()
        s.live.activate(null, null, 1)
        s.notesCipher = keyed(1)("notes")
        s.live.write("notes", """{"notes":["note-secret"]}""", 2)
        assertTrue(s.live.holdsSealed("notes"))
        s.notesCipher = keyed(2)("notes")
        assertFalse(s.live.canOpen("notes"))
        assertFailsWith<SealedRowsException> { s.live.write("notes", "{}", 3) }
        s.notesCipher = keyed(1)("notes")
        assertTrue("note-secret" in s.live.read("notes")!!)
        s.notesCipher = keyed(2)("notes")
        assertTrue(s.live.startOver("notes"))
        s.live.write("notes", "{}", 4)
        assertEquals("{}", s.live.read("notes"))
        s.notesCipher = keyed(1)("notes")
        assertTrue("note-secret" in keyed(1)("notes").open(s.db.dataQueries.liveRead(s.db.dataQueries.liveNames().executeAsList().single { it.startsWith("aside:notes:locked:") }).executeAsOne())!!)
    }

    @Test
    fun erasingRemovesWhatThisPhoneCannotOpen() {
        val s = phone(keyed(1))
        s.healCipher = keyed(2)("heal")
        s.live.eraseUnopenable()
        s.healCipher = keyed(1)("heal")
        assertNull(s.live.read("heal"))
        assertTrue("care-secret" in s.live.read("care")!!)
    }

    @Test
    fun aBackupDatedAheadDoesNotStopTheDailyOneAndIsTheLastToBeRestored() {
        val s = JvmDatabase.open()
        s.live.activate("""{"v":1}""", """{"c":1}""", 0)
        val d = java.nio.file.Files.createTempDirectory("ahead").toFile()
        val b = LiveBackup(d)
        b.take(s.live, now + 400 * day)
        s.live.write("save", """{"v":2}""", 1)
        assertNotNull(b.takeIfDue(s.live, now))
        assertNull(b.takeIfDue(s.live, now + day / 2))
        s.live.write("save", """{"v":3}""", 2)
        assertTrue(b.restoreNewest(s.live, now + day / 2))
        assertEquals("""{"v":2}""", s.live.read("save"))
    }

    @Test
    fun aChangeThatWasRolledBackInsideIsNeverReportedAsSaved() {
        val s = JvmDatabase.open()
        s.live.activate("{}", "{}", 0)
        assertFailsWith<IllegalStateException> {
            s.transaction {
                try { s.transaction { s.live.write("base", "{}", 5); throw IllegalArgumentException("inner") } } catch (e: IllegalArgumentException) { }
            }
        }
        assertNull(s.live.read("base"))
    }
}
