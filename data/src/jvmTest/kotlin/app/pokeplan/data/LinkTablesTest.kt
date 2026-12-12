package app.pokeplan.data

import app.cash.sqldelight.db.QueryResult
import app.pokeplan.link.Era
import app.pokeplan.link.LinkData
import app.pokeplan.link.Memory
import app.pokeplan.link.PartialDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LinkTablesTest {
    private fun obj(text: String) = Json.parseToJsonElement(text) as JsonObject
    private fun live(): DataStore = JvmDatabase.open().also { it.live.activate(null, null, 1); it.live.moveLinkToTables(2) }

    private fun count(s: DataStore, table: String): Long =
        s.driver.executeQuery(null, "SELECT count(*) FROM $table", { c -> QueryResult.Value(if (c.next().value) c.getLong(0) else null) }, 0).value ?: 0L

    private val tables = listOf("link_person", "link_note", "link_date", "link_followup")

    private fun countWrites(s: DataStore) {
        s.driver.execute(null, "CREATE TABLE write_log(t TEXT NOT NULL)", 0)
        for (t in tables + "link_state") {
            s.driver.execute(null, "CREATE TRIGGER log_ins_$t AFTER INSERT ON $t BEGIN INSERT INTO write_log VALUES ('$t'); END", 0)
            s.driver.execute(null, "CREATE TRIGGER log_del_$t AFTER DELETE ON $t BEGIN INSERT INTO write_log VALUES ('$t'); END", 0)
        }
    }

    private fun writes(s: DataStore) = count(s, "write_log")

    private val doc = """{
        "people":[{"id":"p1","name":"Zorblax Quux","preferred":"Zo","phone":"+63 917 000 1234","email":"zorblax@example.com","organization":"Quuxville","category":"Friend","tags":["zorblax-tag"],"favorite":true,"createdMillis":10,"updatedMillis":10}],
        "notes":[{"id":"n1","personId":"p1","text":"Zorblax-note-77","atMillis":20}],
        "dates":[{"id":"d1","kind":"BIRTHDAY","title":"Birthday","month":2,"day":29,"year":1996,"annual":true,"personId":"p1","createdMillis":30}],
        "followUps":[{"id":"f1","title":"Zorblax-follow-55","personId":"p1","due":"2026-11-20","status":"COMPLETED","createdMillis":40,"updatedMillis":41,"completedMillis":41,"completedDay":"2026-11-07","paid":true}],
        "settings":{"postcardTrail":true,"tutorialSeen":true,"categories":["Neighbour"]},
        "future":{"x":1}
    }""".trimIndent()

    @Test
    fun aFreshStartActivatesWithNothingToMoveAndSurvivesRestarts() {
        val s = JvmDatabase.open().also { it.live.activate(null, null, 1) }
        assertFalse(s.linkTables.isActive())
        s.live.moveLinkToTables(5)
        assertTrue(s.linkTables.isActive())
        assertNull(s.live.read("link"))
        assertFalse("link" in s.live.names())
        s.live.moveLinkToTables(9)
        assertEquals("5", s.db.dataQueries.meta(LinkTables.META_LINK_TABLES_AT).executeAsOne(), "the first activation time is kept")
    }

    @Test
    fun aDocumentRestoredBeforeActivationIsImportedReadBackEqualAndKeptAside() {
        val s = JvmDatabase.open().also { it.live.activate(null, null, 1) }
        s.live.write("link", doc, 2)
        s.live.moveLinkToTables(3)
        assertEquals(obj(doc), obj(s.live.read("link")!!))
        assertEquals(doc, s.live.read("aside:link:tables:3"))
        for (t in tables) assertEquals(1, count(s, t), t)
        assertEquals(2L, count(s, "link_state"), "the settings and the unknown field")
    }

    @Test
    fun anActivationThatCannotFinishLeavesTheDatabaseAsItWas() {
        val s = JvmDatabase.open().also { it.live.activate(null, null, 1) }
        s.live.write("link", doc, 2)
        s.driver.execute(null, "CREATE TRIGGER no_marker BEFORE INSERT ON app_meta WHEN NEW.key = 'link_store' BEGIN SELECT RAISE(ABORT, 'no'); END", 0)
        assertFailsWith<Exception> { s.live.moveLinkToTables(3) }
        assertFalse(s.linkTables.isActive())
        assertEquals(0, count(s, "link_person"), "the rows written before the failure were rolled back")
        assertTrue(s.live.read("link")!!.contains("p1"), "the document row is still the live save")
    }

    @Test
    fun linkRunsOnTablesAndEverythingComesBackAfterReopeningTheFile() {
        val f = File.createTempFile("link", ".db").also { it.delete(); it.deleteOnExit() }
        JvmDatabase.open(f.path).let { s ->
            s.live.activate(null, null, 1); s.live.moveLinkToTables(2)
            s.live.write("link", doc, 3)
            assertEquals(1L, count(s, "link_person")); assertEquals(1L, count(s, "link_date")); assertEquals(1L, count(s, "link_followup"))
            assertEquals("2026-11-20", s.driver.executeQuery(null, "SELECT day FROM link_followup", { c -> QueryResult.Value(if (c.next().value) c.getString(0) else null) }, 0).value, "a follow-up's day column is its due date")
            s.close()
        }
        val again = JvmDatabase.open(f.path)
        assertTrue(again.integrityIssues().isEmpty())
        assertTrue(again.linkTables.isActive())
        assertEquals(obj(doc), obj(again.live.read("link")!!), "everything LINK kept is back, field for field")
    }

    @Test
    fun aSaveWritesOnlyTheRowsThatChanged() {
        val s = live()
        s.live.write("link", doc, 3)
        countWrites(s)
        s.live.write("link", doc, 4)
        assertEquals(0L, writes(s))
        val more = obj(doc).toMutableMap()
        more["notes"] = JsonArray((more.getValue("notes") as JsonArray) + obj("""{"id":"n2","personId":"p1","text":"more","atMillis":21}"""))
        s.live.write("link", Json.encodeToString(JsonObject.serializer(), JsonObject(more)), 5)
        assertEquals(1L, writes(s))
        more["settings"] = obj("""{"postcardTrail":false,"tutorialSeen":true,"categories":["Neighbour"]}""")
        s.live.write("link", Json.encodeToString(JsonObject.serializer(), JsonObject(more)), 6)
        assertEquals(2L, writes(s), "only the settings row was replaced")
    }

    @Test
    fun erasingOneKindClearsItsFamilyAndNothingElse() {
        val s = live()
        s.live.write("link", doc, 3)
        s.live.write("save", """{"player":{"name":"x"}}""", 3)
        val saveBefore = s.live.read("save")
        s.linkTables.erase("followUps")
        assertEquals(0, count(s, "link_followup"))
        for (t in tables - "link_followup") assertEquals(1, count(s, t), t)
        assertEquals(saveBefore, s.live.read("save"), "the game's save is untouched")
        assertEquals("[]", s.linkTables.readKind("followUps"))
        assertTrue(s.linkTables.readKind("people").contains("Zorblax Quux"))
        assertEquals(listOf("people", "notes", "dates", "followUps"), LinkTables.KINDS)
        assertFailsWith<IllegalStateException> { s.linkTables.erase("nonsense") }
        s.linkTables.clear()
        assertEquals(0L, tables.sumOf { count(s, it) } + count(s, "link_state"))
        assertEquals(saveBefore, s.live.read("save"))
        assertNull(s.live.read("link"))
    }

    @Test
    fun noSharedTableEverHoldsLinksWords() {
        val s = live()
        s.live.write("link", doc, 3)
        s.live.write("save", """{"player":{"name":"x"}}""", 4)
        for (t in listOf("live_document", "app_meta")) {
            val all = s.driver.executeQuery(null, "SELECT * FROM $t", { c ->
                val sb = StringBuilder()
                while (c.next().value) for (i in 0 until 3) runCatching { c.getString(i) }.getOrNull()?.let { sb.append(it) }
                QueryResult.Value(sb.toString())
            }, 0).value!!
            for (secret in listOf("Zorblax", "zorblax@example.com", "+63 917", "Quuxville", "zorblax-tag")) assertFalse(all.contains(secret), "$t holds $secret")
        }
    }

    @Test
    fun theBackupSnapshotCarriesLinkAndARestoreOfAnOlderBackupLeavesItAlone() {
        val s = live()
        s.live.write("save", """{"player":{"name":"x"}}""", 3)
        s.live.write("link", doc, 3)
        val snap = s.live.snapshot()
        assertTrue("link" in snap && snap.getValue("link").contains("Zorblax Quux"))
        assertTrue("link" in s.live.names())
        s.live.replaceAll(mapOf("save" to snap.getValue("save")), 9)
        assertEquals(1, count(s, "link_person"))
        val changed = obj(doc).toMutableMap().also { it["notes"] = JsonArray(emptyList()) }
        s.live.write("link", Json.encodeToString(JsonObject.serializer(), JsonObject(changed)), 10)
        assertEquals(0, count(s, "link_note"))
        s.live.replaceAll(snap, 11)
        assertEquals(1, count(s, "link_note"))
        assertEquals(obj(doc), obj(s.live.read("link")!!))
        assertTrue(s.live.read("aside:link:11")!!.contains("Zorblax Quux"), "the replaced document is kept aside")
    }

    @Test
    fun theBundleKnowsLinkAndRefusesAnythingElse() {
        val docs = mapOf("save" to "{}", "link" to """{"people":[]}""")
        val text = BackupBundle.encode(docs, DataStore.SCHEMA_VERSION, 7)
        val staged = BackupBundle.stage(text, DataStore.SCHEMA_VERSION)
        assertTrue(staged is BackupBundle.Staged.Ready && staged.documents.keys == setOf("save", "link"))
        assertEquals(17, DataStore.SCHEMA_VERSION)
        val bad = BackupBundle.encode(mapOf("save" to "{}"), 10, 7).replace("\"save\"", "\"contacts\"")
        assertTrue(BackupBundle.stage(bad, 10) is BackupBundle.Staged.Refused)
    }
    @Test
    fun memoriesAndErasTravelInTheLinkStateRow() {
        val s = JvmDatabase.open().also { it.live.activate(null, null, 1); it.live.moveLinkToTables(2) }
        val memories = listOf(Memory("m1", "Lunch", date = PartialDate(2024, 3, 14), personIds = listOf("p1"), eraIds = listOf("e1")))
        val eras = listOf(Era("e1", "College", start = PartialDate(2020), end = PartialDate(2024)))
        val json = Json { encodeDefaults = true }
        s.linkTables.write(json.encodeToString(LinkData.serializer(), LinkData(memories = memories, eras = eras)))
        val back = Json { ignoreUnknownKeys = true }.decodeFromString(LinkData.serializer(), s.linkTables.read()!!)
        assertEquals(memories, back.memories)
        assertEquals(eras, back.eras, "the state row carries the archive records without a table or a migration")
    }

    @Test
    fun theTextReadIsTheSameDocumentWithBigPhotoStateAndEmptyAndOddKeys() {
        val s = live()
        val photo = "A".repeat(3_000_000)
        val text = """{"people":[{"id":"p1","name":"Q \"quoted\" \\ \u00e9"}],"notes":[],"memories":[{"id":"m1","title":"x"}],"photos":[{"id":"ph1","memoryId":"m1","data":"$photo"}],"followUps":null,"odd \"key\"":{"a":[1,2.5,true,null]}}"""
        s.linkTables.write(text)
        val back = obj(s.linkTables.read()!!)
        val want = obj(text)
        assertEquals(want["people"], back["people"])
        assertEquals(want["photos"], back["photos"])
        assertEquals(want["memories"], back["memories"])
        assertEquals(want["odd \"key\""], back["odd \"key\""])
        assertNull(back["notes"], "an empty list of records is not stored")
    }

    // --- Photo bytes as files (MODULES/LINK.md 3.3A) -------------------------------------------------------------

    private class FakeFiles : PhotoFiles {
        val bytes = mutableMapOf<String, ByteArray>()
        val written = mutableMapOf<String, Long>()
        var now = 0L
        var puts = 0
        var failFrom = Int.MAX_VALUE

        override fun put(id: String, bytes: ByteArray) {
            puts++
            if (puts >= failFrom) error("disk full")
            this.bytes[id] = bytes
            written[id] = now
        }

        override fun get(id: String) = bytes[id]
        override fun size(id: String) = bytes[id]?.size?.toLong()
        override fun delete(id: String) { bytes.remove(id); written.remove(id) }
        override fun list() = bytes.keys.map { it to (written[it] ?: 0L) }
    }

    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    private fun b64(vararg b: Int) = kotlin.io.encoding.Base64.encode(ByteArray(b.size) { b[it].toByte() })

    private fun photoDoc(vararg photos: Pair<String, String>) =
        """{"people":[{"id":"p1","name":"Q"}],"memories":[{"id":"m1","title":"x"}],"photos":[${photos.joinToString(",") { (id, data) -> """{"id":"$id","memoryId":"m1","caption":"c-$id","mime":"image/png","data":"$data","rotation":1}""" }}]}"""

    private fun photos(text: String) = (obj(text)["photos"] as JsonArray).map { it as JsonObject }

    private fun JsonObject.dataOf() = (get("data") as kotlinx.serialization.json.JsonPrimitive).content

    @Test
    fun aPhotoWrittenInlineGoesToItsFileAndTheLiveReadHoldsNoBytesButASnapshotHasThemBack() {
        val s = live()
        val files = FakeFiles().also { s.photoFiles = it }
        s.linkTables.write(photoDoc("ph1" to b64(1, 2, 3), "ph2" to b64(9, 9)))
        assertEquals(listOf(1, 2, 3), files.bytes.getValue("ph1").map { it.toInt() })
        val live = photos(s.linkTables.read()!!)
        assertEquals(listOf("", ""), live.map { it.dataOf() })
        assertEquals(listOf("c-ph1", "c-ph2"), live.map { (it["caption"] as kotlinx.serialization.json.JsonPrimitive).content }, "the rest of the record is kept")
        assertEquals(listOf(b64(1, 2, 3), b64(9, 9)), photos(s.linkTables.snapshot()!!).map { it.dataOf() })
        assertEquals(listOf(b64(1, 2, 3), b64(9, 9)), photos(s.linkTables.withPhotosInline(s.linkTables.read()!!)).map { it.dataOf() })
    }

    @Test
    fun savingAgainDoesNotWriteAFileThatIsAlreadyThere() {
        val s = live()
        val files = FakeFiles().also { s.photoFiles = it }
        s.linkTables.write(photoDoc("ph1" to b64(1, 2, 3)))
        s.linkTables.write(photoDoc("ph1" to b64(1, 2, 3)))
        assertEquals(1, files.puts)
    }

    @Test
    fun aPhotoWhoseFileCannotBeWrittenKeepsItsBytesInTheDocument() {
        val s = live()
        val files = FakeFiles().also { s.photoFiles = it; it.failFrom = 2 }
        s.linkTables.write(photoDoc("ph1" to b64(1, 2, 3), "ph2" to b64(9, 9)))
        assertEquals(listOf("", b64(9, 9)), photos(s.linkTables.read()!!).map { it.dataOf() }, "the second photo stays inline, nothing is lost")
        assertEquals(listOf(b64(1, 2, 3), b64(9, 9)), photos(s.linkTables.snapshot()!!).map { it.dataOf() })
    }

    @Test
    fun withNoFilesSetPhotosStayInlineAsBefore() {
        val s = live()
        s.linkTables.write(photoDoc("ph1" to b64(1, 2, 3)))
        assertEquals(listOf(b64(1, 2, 3)), photos(s.linkTables.read()!!).map { it.dataOf() })
    }

    @Test
    fun photosAlreadyStoredInlineMoveToFilesOnceWithTheOldTextKeptAside() {
        val s = live()
        s.linkTables.write(photoDoc("ph1" to b64(1, 2, 3), "ph2" to b64(9, 9)))
        val files = FakeFiles().also { s.photoFiles = it }
        var aside: String? = null
        assertTrue(s.linkTables.movePhotosToFiles { aside = it })
        assertTrue(aside!!.contains(b64(1, 2, 3)), "the old inline text was kept first")
        assertEquals(listOf("", ""), photos(s.linkTables.read()!!).map { it.dataOf() })
        assertEquals(listOf(b64(1, 2, 3), b64(9, 9)), photos(s.linkTables.snapshot()!!).map { it.dataOf() })
        assertEquals(setOf("people", "memories", "photos"), obj(s.linkTables.read()!!).keys, "the other state rows are untouched")
        assertFalse(s.linkTables.movePhotosToFiles { error("not again") }, "it runs once")
    }

    @Test
    fun aMoveThatCannotWriteEveryFileLeavesTheDocumentExactlyAsItWas() {
        val s = live()
        s.linkTables.write(photoDoc("ph1" to b64(1, 2, 3), "ph2" to b64(9, 9)))
        val before = s.linkTables.read()
        val files = FakeFiles().also { s.photoFiles = it; it.failFrom = 2 }
        assertFalse(s.linkTables.movePhotosToFiles { })
        assertEquals(before, s.linkTables.read())
        files.failFrom = Int.MAX_VALUE
        assertTrue(s.linkTables.movePhotosToFiles { }, "tried again at the next start, and the first file is reused")
        assertEquals(listOf("", ""), photos(s.linkTables.read()!!).map { it.dataOf() })
    }

    @Test
    fun theSweepRemovesOnlyUnreferencedFilesOlderThanTheGraceAndAnEraseKeepsOnlyWhatItIsTold() {
        val s = live()
        val files = FakeFiles().also { s.photoFiles = it }
        s.linkTables.write(photoDoc("ph1" to b64(1), "ph2" to b64(2)))
        files.bytes["old"] = byteArrayOf(5); files.written["old"] = 0L
        files.bytes["new"] = byteArrayOf(6); files.written["new"] = 90_000L
        s.linkTables.sweepPhotoFiles(nowMillis = 100_000L, graceMillis = 50_000L)
        assertEquals(setOf("ph1", "ph2", "new"), files.bytes.keys, "kept: referenced, and the recent unreferenced one")
        s.linkTables.sweepPhotoFiles(keep = setOf("ph2"), nowMillis = 100_000L, graceMillis = 0L)
        assertEquals(setOf("ph2"), files.bytes.keys)
    }

    @Test
    fun clearingTheLinkTablesRemovesTheFilesToo() {
        val s = live()
        val files = FakeFiles().also { s.photoFiles = it }
        s.linkTables.write(photoDoc("ph1" to b64(1)))
        s.linkTables.clear()
        assertTrue(files.bytes.isEmpty())
    }
    @Test
    fun aRestoreKeepsTheLinkItReplacesAsideWithItsPhotosBytes() {
        val s = live()
        FakeFiles().also { s.photoFiles = it }
        s.linkTables.write(photoDoc("ph1" to b64(1, 2, 3)))
        s.live.replaceAll(mapOf(LiveDocuments.LINK to photoDoc()), 5_000L)
        val aside = assertNotNull(s.db.dataQueries.liveRead("${LiveDocuments.ASIDE}${LiveDocuments.LINK}:5000").executeAsOneOrNull())
        assertEquals(listOf(b64(1, 2, 3)), photos(aside).map { it.dataOf() }, "the kept copy stands alone, so a later sweep of the file loses nothing")
    }
}
