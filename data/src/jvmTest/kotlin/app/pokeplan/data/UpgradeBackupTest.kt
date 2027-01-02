package app.pokeplan.data

import app.pokeplan.data.UpgradeHeldException.Why
import java.io.File
import java.io.IOException
import java.sql.Connection
import java.sql.DriverManager
import javax.crypto.spec.SecretKeySpec
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UpgradeBackupTest {
    private val now = DataStore.SCHEMA_VERSION
    private val old = now - 1
    private val t0 = 1_793_000_000_000L
    private val day = 24 * 60 * 60 * 1000L
    private val home = kotlin.io.path.createTempDirectory("upgrade").toFile()
    private val db = File(home, "databases/pokelife.db").also { it.parentFile.mkdirs() }
    private val kept = File(home, "before-upgrade")
    private var free = Long.MAX_VALUE
    private val key = AesGcmCipher(SecretKeySpec(ByteArray(32) { it.toByte() }, "AES"))

    private fun backup(files: DatabaseFiles = JvmDatabaseFiles) = UpgradeBackup(db, kept, files) { free }

    private fun open(at: Long = t0, withoutCopy: Boolean = false, opener: () -> DataStore = { JvmDatabase.open(db.path) }) = backup().open(now, at, withoutCopy, opener)

    @AfterTest fun clean() { home.deleteRecursively() }

    private fun <T> sql(file: File = db, work: (Connection) -> T): T = DriverManager.getConnection("jdbc:sqlite:${file.path}").use(work)

    private fun Connection.run(vararg statements: String) = createStatement().use { s -> statements.forEach { s.execute(it) } }

    private fun Connection.all(query: String): List<String> = createStatement().use { s -> s.executeQuery(query).use { r -> buildList { while (r.next()) add(r.getString(1)) } } }

    private fun Connection.one(query: String): String? = createStatement().use { s -> s.executeQuery(query).use { if (it.next()) it.getString(1) else null } }

    private fun oldDatabase(chores: String = """{"chores":[{"id":"c1","name":"Water the ferns"}]}""") {
        val filled = File(home, "filled.db").also { it.delete() }
        JvmDatabase.open(filled.path).run {
            mintCipher = key
            live.activate("""{"tasks":[{"id":"t1","title":"Old task"}]}""", null, 1)
            live.write("home", chores, 1)
            live.write("mint", """{"accounts":[{"id":"a1","name":"Vault"}]}""", 1)
            live.moveBaseToTables(1); live.moveMintToTables(1); live.movePlanToTables(1)
            close()
        }
        val schema = File("src/commonMain/sqldelight/databases/$old.db").takeIf { it.exists() } ?: File("data/src/commonMain/sqldelight/databases/$old.db")
        schema.copyTo(db, overwrite = true)
        sql { c ->
            c.run("PRAGMA user_version = $old", "ATTACH '${filled.path}' AS filled")
            for (table in c.all("SELECT name FROM main.sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'")) c.run("INSERT INTO main.$table SELECT * FROM filled.$table")
        }
        assertTrue(sql { it.one("SELECT count(*) FROM home_chore") } != "0")
    }

    private fun blocked() = sql { it.run("CREATE TABLE heal_meal (key TEXT)") }

    private fun held(why: Why, work: () -> DataStore): UpgradeHeldException = assertFailsWith<UpgradeHeldException> { work() }.also { assertEquals(why, it.why, "$it, ${it.cause}") }

    @Test fun aNewOrCurrentDatabaseIsNotCopied() {
        open().close()
        open().close()
        assertFalse(kept.exists())
    }

    @Test fun anUpgradeLeavesAnExactCopyOfTheDatabaseBeforeIt() {
        oldDatabase()
        val before = db.readBytes()
        val store = open()
        assertTrue("Water the ferns" in store.live.read("home")!!)
        store.close()
        assertEquals(now, UpgradeBackup.versionOf(db))
        val copy = backup().copies().single()
        assertEquals(listOf(old, now), listOf(copy.from, copy.to))
        assertTrue(copy.passed)
        assertContentEquals(before, copy.file.readBytes())
        assertFalse("Vault" in copy.file.readBytes().decodeToString(), "sealed parts stay sealed")
    }

    @Test fun anUpgradeThatStopsHalfwayChangesNothingAndIsTriedAgainFromTheSameCopy() {
        oldDatabase()
        blocked()
        val before = db.readBytes()
        repeat(2) { n -> assertNotNull(held(Why.FAILED) { open(t0 + n * day) }.cause) }
        assertContentEquals(before, db.readBytes())
        val copy = backup().copies().single()
        assertFalse(copy.passed)
        assertEquals(t0, copy.millis, "the same data is not copied twice")
    }

    @Test fun anUpgradeThatEndsInADamagedDatabaseIsPutBackWhole() {
        oldDatabase()
        val before = db.readBytes()
        held(Why.FAILED) {
            open {
                JvmDatabase.open(db.path).close()
                db.writeBytes(ByteArray(8192) { (it * 31).toByte() })
                File(db.path + "-journal").writeText("left over")
                throw IOException("stopped")
            }
        }
        assertContentEquals(before, db.readBytes())
        assertFalse(File(db.path + "-journal").exists())
        assertTrue(db.parentFile.list()!!.none { "putback" in it })
        assertTrue("Water the ferns" in open(t0 + day).also { it.close() }.let { JvmDatabase.open(db.path) }.live.read("home")!!)
    }

    @Test fun anUpgradeThatBreaksALinkBetweenTablesIsPutBack() {
        oldDatabase()
        val before = db.readBytes()
        held(Why.FAILED) {
            open {
                JvmDatabase.open(db.path).close()
                sql { it.run("INSERT INTO pokemon_place(owned_id, kind, ref, slot) VALUES ('ghost', 'party', 'PLAN', 1)") }
                JvmDatabase.open(db.path)
            }
        }
        assertContentEquals(before, db.readBytes())
    }

    private fun stoppedInTheMiddle(prepare: Connection.() -> Unit, work: Connection.() -> Unit) {
        val stopped = File(home, "stopped").also { it.mkdirs() }
        sql { c ->
            c.prepare()
            c.work()
            db.parentFile.listFiles()!!.forEach { it.copyTo(File(stopped, it.name), overwrite = true) }
        }
        db.parentFile.listFiles()!!.forEach { it.delete() }
        stopped.listFiles()!!.filterNot { it.name.endsWith("-shm") }.forEach { it.copyTo(File(db.parentFile, it.name)) }
    }

    @Test fun anAppKilledInTheMiddleOfAnUpgradeStartsAgainFromTheOldData() {
        oldDatabase()
        stoppedInTheMiddle({ run("PRAGMA cache_size = 1", "PRAGMA synchronous = FULL") }) {
            autoCommit = false
            run("DELETE FROM live_document", "CREATE TABLE half (text TEXT)")
            repeat(400) { run("INSERT INTO half VALUES ('" + "x".repeat(900) + "')") }
        }
        assertTrue(File(db.path + "-journal").length() > 0, "the kill left a journal")
        val store = open()
        assertTrue("Water the ferns" in store.live.read("home")!!)
        store.close()
        assertNull(sql(backup().copies().single().file) { it.one("SELECT name FROM sqlite_master WHERE name = 'half'") })
    }

    @Test fun changesStillWaitingBesideTheDatabaseAreInTheCopy() {
        oldDatabase()
        stoppedInTheMiddle({ run("PRAGMA journal_mode = WAL", "PRAGMA wal_autocheckpoint = 0") }) {
            run("INSERT INTO live_document(name, json, updated_at) VALUES ('link', '{\"last\":1}', 2)")
        }
        assertTrue(File(db.path + "-wal").length() > 0)
        open().close()
        assertEquals("""{"last":1}""", sql(backup().copies().single().file) { it.one("SELECT json FROM live_document WHERE name = 'link'") })
    }

    @Test fun anAppKilledWhilePuttingTheOldDataBackFinishesAtTheNextStart() {
        oldDatabase()
        val before = db.readBytes()
        val copy = assertIs<UpgradeBackup.Before.Ready>(backup().before(now, t0)).copy
        db.writeBytes(ByteArray(4096))
        File(kept, "PUT_BACK").writeText(copy.millis.toString())
        File(db.path + ".putback").writeText("half of i")
        assertIs<UpgradeBackup.Before.Ready>(backup().before(now, t0 + day))
        assertContentEquals(before, db.readBytes())
        assertFalse(File(kept, "PUT_BACK").exists())
    }

    @Test fun withNoRoomToPutTheOldDataBackBesideItTheCopyItselfIsMovedIn() {
        oldDatabase()
        val before = db.readBytes()
        val copy = assertIs<UpgradeBackup.Before.Ready>(backup().before(now, t0)).copy
        db.writeBytes(ByteArray(4096))
        File(db.path + ".putback").mkdirs()
        backup().putBack(copy)
        assertContentEquals(before, db.readBytes())
        assertTrue(backup().copies().isEmpty())
        open(t0 + day).close()
        assertEquals(listOf((t0 + day).toString()), kept.list()!!.toList())
    }

    @Test fun oldDataThatCannotBePutBackYetStopsEveryWayOn() {
        oldDatabase()
        val copy = assertIs<UpgradeBackup.Before.Ready>(backup().before(now, t0)).copy
        db.delete()
        File(db, "in the way").mkdirs()
        File(kept, "PUT_BACK").writeText(copy.millis.toString())
        held(Why.FAILED) { open(withoutCopy = true) }
        db.deleteRecursively()
        assertTrue("Water the ferns" in open().also { it.close() }.let { JvmDatabase.open(db.path) }.live.read("home")!!)
    }

    @Test fun withNoRoomForACopyNothingIsUpgradedUntilThePlayerSaysSo() {
        oldDatabase()
        val before = db.readBytes()
        free = db.length()
        assertEquals(db.length() + LiveBackup.MARGIN, held(Why.NO_ROOM) { open() }.missingBytes)
        assertContentEquals(before, db.readBytes())
        assertTrue(backup().copies().isEmpty())
        held(Why.FAILED) { open(withoutCopy = true) { throw IOException("stopped") } }
        open(withoutCopy = true).close()
        assertEquals(now, UpgradeBackup.versionOf(db))
    }

    @Test fun aFailureToMakeTheCopyHoldsTheUpgrade() {
        oldDatabase()
        kept.writeText("a file where the folder should be")
        held(Why.NO_COPY) { open() }
        assertEquals(old, UpgradeBackup.versionOf(db))
        val busy = DatabaseFiles { _, _ -> throw IOException("database is locked") }
        assertIs<UpgradeBackup.Before.NotMade>(backup(busy).before(now, t0))
    }

    @Test fun anUpgradeThatRunsOutOfRoomSaysSo() {
        oldDatabase()
        assertNull(held(Why.NO_ROOM) { open { throw IOException("database or disk is full") } }.missingBytes)
    }

    @Test fun aDamagedDatabaseNeverReplacesAGoodCopy() {
        oldDatabase()
        assertIs<UpgradeBackup.Before.Ready>(backup().before(now, t0))
        val good = backup().copies().single()
        val bytes = db.readBytes()
        for (i in 4096 until bytes.size) bytes[i] = (i * 31).toByte()
        db.writeBytes(bytes)
        assertIs<UpgradeBackup.Before.Damaged>(backup().before(now, t0 + day))
        assertEquals(listOf(good), backup().copies())
    }

    @Test fun onlyTheLastCopyStaysAndOneFromAFailedUpgradeStaysThirtyDays() {
        oldDatabase()
        open().close()
        oldDatabase("""{"chores":[{"id":"c4","name":"Mop"}]}""")
        blocked()
        held(Why.FAILED) { open(t0 + day) }
        oldDatabase("""{"chores":[{"id":"c2","name":"Sweep"}]}""")
        open(t0 + 2 * day).close()
        assertEquals(listOf(t0 + 2 * day to true, t0 + day to false), backup().copies().map { it.millis to it.passed })
        oldDatabase("""{"chores":[{"id":"c3","name":"Dust"}]}""")
        open(t0 + 40 * day).close()
        assertEquals(listOf(t0 + 40 * day), backup().copies().map { it.millis })
    }

    @Test fun aCopyCutShortIsNotUsedAndGoesAtTheNextOne() {
        oldDatabase()
        File(kept, "123").mkdirs()
        File(kept, "123/pokelife.db").writeText("half")
        assertTrue(backup().copies().isEmpty())
        open().close()
        assertFalse(File(kept, "123").exists())
    }

    @Test fun theCopyCanBeRestoredAfterTheUpgradeAndTheRestoreUndone() {
        oldDatabase()
        val store = open().also { it.mintCipher = key }
        store.live.write("home", """{"chores":[{"id":"c9","name":"Added since"}]}""", t0 + 1)
        val copy = backup().copies().single()
        val scratch = File(home, "scratch.db")
        val docs = assertNotNull(backup().documents(copy, scratch) { JvmDatabase.open(it.path).also { s -> s.mintCipher = key } })
        assertFalse(scratch.exists())
        assertEquals(old, UpgradeBackup.versionOf(copy.file), "the copy itself is never upgraded")
        store.live.replaceAll(docs, t0 + 2)
        assertTrue("Water the ferns" in store.live.read("home")!!)
        assertTrue("Vault" in store.live.read("mint")!!)
        assertTrue("Added since" in store.db.dataQueries.liveRead("aside:home:${t0 + 2}").executeAsOne(), "what was here is kept aside")
        store.close()
    }

    @Test fun aCopyFromBeforePrivatePartsWereSealedIsMarkedSoItCanGo() {
        oldDatabase()
        open().close()
        assertFalse(backup().copies().single().sealed)
        oldDatabase("""{"chores":[{"id":"c5","name":"Iron"}]}""")
        sql { it.run("INSERT INTO app_meta(key, value) VALUES ('heal_sealed', '1'), ('care_sealed_all', '1'), ('link_sealed', '1')") }
        blocked()
        held(Why.FAILED) { open(t0 + day) }
        assertEquals(listOf(true, false), backup().copies().map { it.sealed })
        backup().deleteClear()
        assertEquals(listOf(t0 + day), backup().copies().map { it.millis })
    }

    @Test fun aDamagedCopyIsNeitherPutBackNorRestored() {
        oldDatabase()
        open().close()
        val copy = backup().copies().single()
        copy.file.writeBytes(copy.file.readBytes().also { it[5000] = (it[5000] + 1).toByte() })
        val before = db.readBytes()
        assertFailsWith<IOException> { backup().putBack(copy) }
        assertNull(backup().documents(copy, File(home, "scratch.db")) { JvmDatabase.open(it.path) })
        assertContentEquals(before, db.readBytes())
    }

    @Test fun aNewerDatabaseIsNeitherCopiedNorChanged() {
        oldDatabase()
        sql { it.run("PRAGMA user_version = 9999") }
        val before = db.readBytes()
        assertFailsWith<NewerSchemaException> { open() }
        assertContentEquals(before, db.readBytes())
        assertFalse(kept.exists())
    }
}
