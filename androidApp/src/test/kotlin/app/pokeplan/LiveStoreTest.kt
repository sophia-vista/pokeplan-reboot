package app.pokeplan

import app.pokeplan.app.care.CareStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.data.AndroidDatabase
import app.pokeplan.heal.ActivityType
import app.pokeplan.mint.AccountType
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertFalse
import app.pokeplan.app.plan.addTask

@RunWith(RobolectricTestRunner::class)
class LiveStoreTest : AndroidTestBase() {
    private val clock = Clock { System.currentTimeMillis() }

    private fun app.pokeplan.app.AppData.timeless() = copy(
        pokeMigration = pokeMigration?.copy(migratedAtMillis = 0),
        habitsMergedAtMillis = habitsMergedAtMillis?.let { 0 },
        series = series.map { it.copy(template = it.template.copy(createdAtMillis = 0)) },
    )

    private fun mainFixtures() = listOf("main-empty.json", "main-typical-week.json", "main-heavy-70-days.json", "main-focus-running-and-pending.json")

    @Test fun aNewInstallStartsOnTheDatabaseAndKeepsWhatWasDoneAcrossAProcessDeath() {
        val app = widgetStore(context)
        val task = app.addTask("Water the plants")
        assertTrue(File(files, "live.active").exists(), "the database is the live store from the first start")
        assertFalse(File(files, "save.json").exists(), "nothing is written to the old file")
        processDeath()
        assertEquals("Water the plants", widgetStore(context).data.tasks.single { it.id == task.id }.title)
    }

    @Test fun everyFixtureIsCarriedOverIntoTheDatabaseUnchanged() {
        for (name in mainFixtures()) {
            startFresh()
            files.listFiles()?.forEach { it.deleteRecursively() }
            context.getDatabasePath(AndroidDatabase.FILE_NAME).parentFile?.listFiles()?.forEach { it.delete() }
            val text = fixture(name)
            File(files, "save.json").writeText(text)
            File(files, "care.json").writeText(fixture("care-week.json"))
            val expected = GameStore(MemoryStorage(text), clock).data.timeless()
            assertEquals(expected, widgetStore(context).data.timeless(), "$name read from the database")
            assertEquals(CareStore(MemoryStorage(fixture("care-week.json")), clock, GameStore(MemoryStorage(text), clock)).data, careStore(context).data, "care-week.json with $name")
            processDeath()
            File(files, "save.json").writeText("{}")
            assertEquals(expected, widgetStore(context).data.timeless(), "$name after a process death")
            assertEquals("{}", File(files, "save.json").readText(), "the old file is never written again")
            processDeath()
        }
    }

    @Test fun aCorruptDatabaseIsMovedAsideAndTheNewestBackupPutBack() {
        val task = widgetStore(context).addTask("Kept by the backup")
        val backups = assertNotNull(LiveStore.backups(context))
        app.pokeplan.app.storage.StoreWrites.flush()
        assertNotNull(backups.take(LiveStore.get(context)!!.live, System.currentTimeMillis()), "a backup is taken (sealed with the Keystore key)")
        processDeath()
        val db = context.getDatabasePath(AndroidDatabase.FILE_NAME)
        listOf("-wal", "-shm").forEach { File(db.path + it).delete() }
        db.writeBytes(ByteArray(8192) { (it * 31).toByte() })

        val restored = widgetStore(context).data.tasks.singleOrNull { it.id == task.id }
        val aside = db.parentFile!!.listFiles()!!.filter { it.name.startsWith(AndroidDatabase.FILE_NAME + ".corrupt-") }
        assertEquals(1, aside.size, "the damaged file is kept aside, never deleted: ${db.parentFile!!.list()!!.toList()}")
        assertEquals("Kept by the backup", restored?.title)
    }

    private fun damagedWithNoBackupAndOldFiles(): String {
        widgetStore(context).addTask("Done since the cutover")
        processDeath()
        File(files, "backups").deleteRecursively()
        val old = fixture("main-typical-week.json")
        File(files, "save.json").writeText(old)
        val db = context.getDatabasePath(AndroidDatabase.FILE_NAME)
        listOf("-wal", "-shm").forEach { File(db.path + it).delete() }
        db.writeBytes(ByteArray(8192) { (it * 31).toByte() })
        return old
    }

    @Test fun aDamagedDatabaseWithNoBackupAsksBeforeUsingTheOldFiles() {
        val old = damagedWithNoBackupAndOldFiles()
        assertTrue(LiveStore.recoveryPending(context), "the player is asked")
        assertNull(LiveStore.get(context), "nothing opens while the question is open")
        assertFailsWith<IllegalStateException> { saveStorage(context).load() }
        assertEquals(old, File(files, "save.json").readText(), "the old file is untouched")
        val db = context.getDatabasePath(AndroidDatabase.FILE_NAME)
        assertEquals(1, db.parentFile!!.listFiles()!!.count { it.name.startsWith(AndroidDatabase.FILE_NAME + ".corrupt-") }, "the damaged file is kept aside")
        processDeath()
        assertTrue(LiveStore.recoveryPending(context))
    }

    @Test fun usingTheOlderDataOpensTheDatabaseFromTheOldFiles() {
        val old = damagedWithNoBackupAndOldFiles()
        assertTrue(LiveStore.recoveryPending(context))
        LiveStore.resolveRecovery(context, useOlder = true)
        val expected = GameStore(MemoryStorage(old), clock).data.timeless()
        assertEquals(expected, widgetStore(context).data.timeless())
        assertFalse(LiveStore.recoveryPending(context), "answered")
        assertFalse(File(files, "recovery.choice").exists(), "the answer is used once")
        processDeath()
        assertTrue(widgetStore(context).data.tasks.none { it.title == "Done since the cutover" })
    }

    @Test fun startingFreshOpensAnEmptyDatabaseAndKeepsTheOldFilesAndTheDamagedFile() {
        val old = damagedWithNoBackupAndOldFiles()
        assertTrue(LiveStore.recoveryPending(context))
        LiveStore.resolveRecovery(context, useOlder = false)
        val data = widgetStore(context).data
        assertTrue(data.tasks.isEmpty(), "nothing from the old files")
        assertEquals(old, File(files, "save.json").readText(), "the old files are kept")
        val db = context.getDatabasePath(AndroidDatabase.FILE_NAME)
        assertEquals(1, db.parentFile!!.listFiles()!!.count { it.name.startsWith(AndroidDatabase.FILE_NAME + ".corrupt-") })
        processDeath()
        assertFalse(LiveStore.recoveryPending(context))
        assertTrue(widgetStore(context).data.tasks.isEmpty(), "and it stays fresh after a restart")
    }

    private fun damage() {
        processDeath()
        val db = context.getDatabasePath(AndroidDatabase.FILE_NAME)
        listOf("-wal", "-shm", "-journal").forEach { File(db.path + it).delete() }
        db.writeBytes(ByteArray(8192) { (it * 31).toByte() })
    }

    private fun backedUp(vararg say: String) {
        val game = widgetStore(context)
        say.forEach { game.addTask(it) }
        healStore(context, game).logActivity(ActivityType.entries.first(), 30, note = "Zebracrossingnote")
        careStore(context, game).write("Platypusjournalline")
        linkStore(context, game).addPerson("Axolotlfriend")
        mintStore(context, game).addAccount("Quokkabank", AccountType.entries.first(), "PHP")
        app.pokeplan.app.storage.StoreWrites.flush()
        assertNotNull(LiveStore.backups(context)!!.take(LiveStore.get(context)!!.live, System.currentTimeMillis()))
    }

    private fun assertAllBack() {
        val game = widgetStore(context)
        assertEquals(listOf("Zebracrossingnote"), healStore(context, game).data.activities.map { it.note })
        assertEquals(listOf("Platypusjournalline"), careStore(context, game).data.journal.map { it.text })
        assertEquals(listOf("Axolotlfriend"), linkStore(context, game).data.people.filter { !it.isMe }.map { it.name })
        assertEquals(listOf("Quokkabank"), mintStore(context, game).data.accounts.map { it.name })
        assertEquals(emptySet(), lockedModules(context))
    }

    private fun step() = File(files, "recovery.choice").takeIf { it.exists() }?.readText()

    @Test fun aDamagedDatabaseWithNoBackupAndNoOldFilesAsksToo() {
        widgetStore(context).addTask("Gone")
        damage()
        assertTrue(LiveStore.recoveryPending(context), "an empty game never starts by itself")
        assertNull(LiveStore.olderFilesMillis(context))
        LiveStore.retry()
        assertTrue(LiveStore.recoveryPending(context))
        LiveStore.resolveRecovery(context, useOlder = false)
        assertTrue(widgetStore(context).data.tasks.isEmpty())
        assertFalse(LiveStore.recoveryPending(context))
    }

    @Test fun aRestoreIntoANewDatabaseLeavesNothingInClear() {
        backedUp("Kept")
        damage()
        assertNotNull(LiveStore.get(context))
        assertEquals(null, step())
        val bytes = databaseBytes()
        listOf("Zebracrossingnote", "Platypusjournalline", "Axolotlfriend", "Quokkabank").forEach { assertFalse(it in bytes, it) }
        assertAllBack()
        processDeath()
        assertAllBack()
    }

    @Test fun aRestoreThatWaitedOnTheKeyIsDoneOnceTheKeyAnswers() {
        backedUp("Kept")
        damage()
        FakeAndroidKeyStore.available = false
        assertTrue(LiveStore.recoveryPending(context))
        processDeath()
        FakeAndroidKeyStore.available = true
        assertFalse(LiveStore.recoveryPending(context), "the backup is tried again before asking")
        assertEquals(listOf("Kept"), widgetStore(context).data.tasks.map { it.title })
        assertAllBack()
    }

    @Test fun aCrashInTheMiddleOfARestoreIsPickedUpAtTheNextStart() {
        backedUp("Kept")
        damage()
        SaveRecovery(context).moveDamagedAside(1)
        AndroidDatabase.open(context).also { it.live.activate(null, null, 1) }.close()
        assertEquals("pending", step())
        assertEquals(listOf("Kept"), widgetStore(context).data.tasks.map { it.title })
        assertAllBack()
        assertNull(step())
    }

    @Test fun aRecoveryNoteLeftBehindNeverReplacesADatabaseInUse() {
        backedUp("Kept")
        widgetStore(context).addTask("Added after the backup")
        processDeath()
        for (left in listOf("moving", "pending", "older", "fresh")) {
            File(files, "recovery.choice").writeText(left)
            assertEquals(listOf("Kept", "Added after the backup"), widgetStore(context).data.tasks.map { it.title }, left)
            assertNull(step(), left)
            processDeath()
        }
    }

    @Test fun aDatabaseThatDisappearedIsPutBackFromTheBackup() {
        backedUp("Kept")
        processDeath()
        context.getDatabasePath(AndroidDatabase.FILE_NAME).parentFile!!.listFiles()!!.forEach { it.delete() }
        assertEquals(listOf("Kept"), widgetStore(context).data.tasks.map { it.title })
        assertAllBack()
    }

    @Test fun aLostKeyLocksTheModulesAndNoNewKeyIsMadeOverTheirRecords() {
        backedUp("Kept")
        processDeath()
        val lost = listOf("care", "heal", "link", "mint").map { "pokelife.$it.v1" }
        lost.forEach(FakeAndroidKeyStore::lose)
        val all = setOf(app.pokeplan.ui.screens.Module.CARE, app.pokeplan.ui.screens.Module.HEAL, app.pokeplan.ui.screens.Module.LINK, app.pokeplan.ui.screens.Module.MINT)
        assertEquals(all, lockedModules(context))
        val before = LiveStore.get(context)!!.live.names()
        healStore(context, widgetStore(context)).logActivity(ActivityType.entries.first(), 5, note = "Whilelocked")
        app.pokeplan.app.storage.StoreWrites.flush()
        lost.forEach { assertFalse(FakeAndroidKeyStore.has(it), it) }
        assertEquals(before, LiveStore.get(context)!!.live.names(), "nothing is moved aside by itself")
        processDeath()
        assertEquals(all, lockedModules(context))

        val live = LiveStore.get(context)!!.live
        for (name in listOf("care", "heal", "link", "mint")) assertTrue(live.startOver(name), name)
        assertEquals(emptySet(), lockedModules(context))
        val heal = healStore(context, widgetStore(context))
        assertTrue(heal.data.activities.isEmpty())
        heal.logActivity(ActivityType.entries.first(), 5, note = "Afterafreshstart")
        processDeath()
        assertEquals(listOf("Afterafreshstart"), healStore(context, widgetStore(context)).data.activities.map { it.note })
        assertEquals(4, LiveStore.get(context)!!.live.names().count { it.startsWith("aside:") && ":locked:" in it })
    }

    @Test fun aKeyThatStumblesIsAskedAgainAndNothingLocks() {
        backedUp("Kept")
        processDeath()
        FakeAndroidKeyStore.stumbles = 2
        assertAllBack()
    }

    @Test fun oldModuleFilesGoOnlyOnceABackupHoldsTheirRecords() {
        backedUp("Kept")
        processDeath()
        val old = listOf("heal.json", "heal.json.bak", "home.json", "home.json.bak").map { File(files, it).apply { writeText("{}") } }
        File(files, "backups").renameTo(File(files, "elsewhere"))
        assertNotNull(LiveStore.get(context))
        assertTrue(old.all { it.exists() }, "no backup holds them yet")
        processDeath()
        File(files, "elsewhere").renameTo(File(files, "backups"))
        assertNotNull(LiveStore.get(context))
        assertEquals(listOf("home.json", "home.json.bak"), old.filter { it.exists() }.map { it.name }, "the backup holds Heal, and no Base records")
    }

    @Test fun oldModuleFilesStayWhenThePlayerWasToldNothingIsDeleted() {
        damagedWithNoBackupAndOldFiles()
        val heal = File(files, "heal.json").apply { writeText("""{"activities":[{"id":"a1","note":"Oldhealnote"}]}""") }
        val photo = File(files, "link-photos").apply { mkdirs() }.resolve("p1").apply { writeText("a photo"); setLastModified(1_000L) }
        assertTrue(LiveStore.recoveryPending(context))
        LiveStore.resolveRecovery(context, useOlder = false)
        backedUp()
        processDeath()
        assertNotNull(LiveStore.get(context))
        assertTrue(heal.exists())
        assertFalse(photo.exists())
        assertTrue(File(files, "link-photos.kept/p1").length() > 0, "its picture is kept, sealed")
        assertEquals(listOf("Zebracrossingnote"), healStore(context, widgetStore(context)).data.activities.map { it.note }, "and they are not brought in later")
    }

    @Test fun aMissingBackupKeyIsNotReplacedForADayWhileSealedBackupsExist() {
        backedUp("Kept")
        processDeath()
        FakeAndroidKeyStore.lose("pokelife.backup.v1")
        assertTrue(LiveStore.backups(context)!!.keyMissing)
        assertFalse(FakeAndroidKeyStore.has("pokelife.backup.v1"))
        processDeath()
        File(files, "backup.key.missing").writeText((System.currentTimeMillis() - 25L * 60 * 60 * 1000).toString())
        assertFalse(LiveStore.backups(context)!!.keyMissing, "daily backups go on with a new key")
    }

    @Test fun aDatabaseFromANewerBuildIsLeftAloneAndNothingIsWritten() {
        widgetStore(context).addTask("Written by this build")
        processDeath()
        val db = context.getDatabasePath(AndroidDatabase.FILE_NAME)
        android.database.sqlite.SQLiteDatabase.openDatabase(db.path, null, android.database.sqlite.SQLiteDatabase.OPEN_READWRITE).use { it.version = 9999 }
        val before = db.readBytes()

        assertNull(LiveStore.get(context), "the database is not used this run")
        val storage = saveStorage(context)
        assertFailsWith<IllegalStateException> { storage.load() }
        assertFailsWith<IllegalStateException> { storage.save("{}") }
        assertTrue(before.contentEquals(db.readBytes()), "the newer database is untouched")
        assertFalse(File(files, "save.json").exists(), "the old file is not used instead")
    }

    @Test fun healAndMintRowsAreSealedOnTheDisk() {
        val game = widgetStore(context)
        val heal = healStore(context, game)
        heal.logActivity(ActivityType.entries.first(), 30, note = "Zebracrossingnote")
        mintStore(context, game).addAccount("Quokkabank", AccountType.entries.first(), "PHP")
        processDeath()

        val bytes = databaseBytes()
        assertFalse("Zebracrossingnote" in bytes, "a Heal note never reaches the disk in clear")
        assertFalse("Quokkabank" in bytes, "a Mint account name never reaches the disk in clear")
        val game2 = widgetStore(context)
        assertEquals("Zebracrossingnote", healStore(context, game2).data.activities.single().note)
        assertEquals("Quokkabank", mintStore(context, game2).data.accounts.single().name)
    }

    @Test fun withoutTheKeyHealAndMintFailClosedAndTheirRowsStayForTheNextStart() {
        val game = widgetStore(context)
        healStore(context, game).logActivity(ActivityType.entries.first(), 30, note = "Sealedbeforehand")
        mintStore(context, game).addAccount("Sealedbank", AccountType.entries.first(), "PHP")
        processDeath()

        FakeAndroidKeyStore.available = false
        val locked = widgetStore(context)
        val heal = healStore(context, locked)
        val mint = mintStore(context, locked)
        assertTrue(heal.data.activities.isEmpty(), "Heal shows nothing without its key")
        assertTrue(mint.data.accounts.isEmpty(), "Mint shows nothing without its key")
        heal.logActivity(ActivityType.entries.first(), 10, note = "Typedwhilelocked")
        mint.addAccount("Lockedbank", AccountType.entries.first(), "PHP")
        processDeath()
        assertFalse("Typedwhilelocked" in databaseBytes(), "nothing is written in clear while the key is missing")
        assertFalse("Lockedbank" in databaseBytes())

        FakeAndroidKeyStore.available = true
        val back = widgetStore(context)
        assertEquals(listOf("Sealedbeforehand"), healStore(context, back).data.activities.map { it.note }, "the sealed rows are untouched")
        assertEquals(listOf("Sealedbank"), mintStore(context, back).data.accounts.map { it.name })
    }

    private fun anywhere(text: String) = text in databaseBytes() || files.walk().any { it.isFile && text in it.readBytes().toString(Charsets.ISO_8859_1) }

    @Test fun aKeyMissingFromTheFirstStartKeepsHealLockedAndOffTheDisk() {
        FakeAndroidKeyStore.available = false
        val locked = healStore(context, widgetStore(context))
        assertTrue(app.pokeplan.ui.screens.Module.HEAL in lockedModules(context))
        locked.logActivity(ActivityType.entries.first(), 10, note = "Typedbeforeanykey")
        assertEquals(listOf("heal"), LiveStore.get(context)!!.live.replaceAll(mapOf("heal" to """{"activities":[{"id":"r1","note":"Restoredwithoutakey"}]}"""), 5))
        processDeath()
        assertFalse(anywhere("Typedbeforeanykey"), "nothing is written in clear while there is no key")
        assertFalse(anywhere("Restoredwithoutakey"), "a restore does not write Heal in clear either")

        FakeAndroidKeyStore.available = true
        assertFalse(app.pokeplan.ui.screens.Module.HEAL in lockedModules(context))
        healStore(context, widgetStore(context)).logActivity(ActivityType.entries.first(), 10, note = "Typedwithakey")
        processDeath()
        assertFalse(anywhere("Typedwithakey"))
        assertEquals(listOf("Typedwithakey"), healStore(context, widgetStore(context)).data.activities.map { it.note })
    }

    private val oldHeal = """{"activities":[{"id":"a1","type":"${ActivityType.entries.first().name}","minutes":30,"startMillis":1000,"day":"2026-10-01","note":"Oldclearnote"}]}"""

    private fun anOldInstallWithHealInClear() {
        FakeAndroidKeyStore.available = false
        val live = LiveStore.get(context)!!.live
        live.write("heal", oldHeal, 1)
        live.moveHealToTables(2)
        processDeath()
    }

    @Test fun oldHealRecordsInClearStayLockedAndUntouchedUntilTheKeyAnswersThenOpenSealed() {
        anOldInstallWithHealInClear()
        val locked = healStore(context, widgetStore(context))
        assertTrue(app.pokeplan.ui.screens.Module.HEAL in lockedModules(context))
        assertTrue(locked.data.activities.isEmpty(), "Heal shows nothing without its key")
        locked.logActivity(ActivityType.entries.first(), 10, note = "Typedwhilelocked")
        processDeath()
        assertFalse(anywhere("Typedwhilelocked"))
        assertTrue("Oldclearnote" in assertNotNull(LiveStore.get(context)!!.live.read("heal")), "the old records are still there")
        processDeath()

        FakeAndroidKeyStore.available = true
        assertEquals(listOf("Oldclearnote"), healStore(context, widgetStore(context)).data.activities.map { it.note })
        assertFalse(app.pokeplan.ui.screens.Module.HEAL in lockedModules(context))
        processDeath()
        assertFalse(anywhere("Oldclearnote"), "no clear copy is left once they are sealed")
    }

    @Test fun startingHealFreshOnAnOldInstallSealsTheOldRecordsAndKeepsThem() {
        anOldInstallWithHealInClear()
        val live = LiveStore.get(context)!!.live
        assertFalse(live.seal("heal", 5), "without a key it stays locked")
        FakeAndroidKeyStore.available = true
        assertTrue(live.startOver("heal") && live.seal("heal", 6))
        assertEquals(listOf("Oldclearnote"), healStore(context, widgetStore(context)).data.activities.map { it.note })
    }

    @Test fun anOldHealFileIsNotCopiedIntoTheDatabaseWithoutTheKey() {
        val old = File(files, "heal.json").apply { writeText(oldHeal) }
        FakeAndroidKeyStore.available = false
        healStore(context, widgetStore(context)).logActivity(ActivityType.entries.first(), 10, note = "Typedwhilelocked")
        processDeath()
        assertFalse("Oldclearnote" in databaseBytes())
        assertEquals(oldHeal, old.readText(), "the old file is not touched")

        FakeAndroidKeyStore.available = true
        assertEquals(listOf("Oldclearnote"), healStore(context, widgetStore(context)).data.activities.map { it.note })
    }

    private val careAndLink = setOf(app.pokeplan.ui.screens.Module.CARE, app.pokeplan.ui.screens.Module.LINK)
    private val oldCare = """{"journalDraft":"Oldcaredraft"}"""
    private val oldLink = """{"people":[{"id":"p1","name":"Narwhalneighbour"}]}"""

    private fun assertOldCareAndLinkOpen() {
        val game = widgetStore(context)
        assertEquals("Oldcaredraft", careStore(context, game).data.journalDraft)
        assertEquals(listOf("Narwhalneighbour"), linkStore(context, game).data.people.filter { !it.isMe }.map { it.name })
        assertTrue(lockedModules(context).none { it in careAndLink })
        assertTrue(careReadable(context))
    }

    @Test fun aKeyMissingFromTheFirstStartKeepsCareAndLinkLockedAndOffTheDisk() {
        FakeAndroidKeyStore.available = false
        val game = widgetStore(context)
        assertTrue(lockedModules(context).containsAll(careAndLink))
        assertFalse(careReadable(context))
        careStore(context, game).write("Typedbeforeanykey")
        linkStore(context, game).addPerson("Personbeforeanykey")
        assertEquals(setOf("care", "link"), LiveStore.get(context)!!.live.replaceAll(mapOf("care" to oldCare, "link" to oldLink), 5).toSet())
        processDeath()
        for (text in listOf("Typedbeforeanykey", "Personbeforeanykey", "Oldcaredraft", "Narwhalneighbour")) assertFalse(anywhere(text), text)

        FakeAndroidKeyStore.available = true
        assertEquals(emptyList(), LiveStore.get(context)!!.live.replaceAll(mapOf("care" to oldCare, "link" to oldLink), 6).filter { it in setOf("care", "link") })
        assertOldCareAndLinkOpen()
        processDeath()
        for (text in listOf("Oldcaredraft", "Narwhalneighbour")) assertFalse(anywhere(text), text)
    }

    @Test fun oldCareAndLinkRecordsInClearWaitForTheKeyThenOpenSealed() {
        FakeAndroidKeyStore.available = false
        LiveStore.get(context)!!.live.run {
            write("care", oldCare, 1); moveCareToTables(2)
            write("link", oldLink, 1); moveLinkToTables(2)
        }
        processDeath()
        val game = widgetStore(context)
        assertTrue(lockedModules(context).containsAll(careAndLink))
        assertEquals("", careStore(context, game).data.journalDraft)
        assertTrue(linkStore(context, game).data.people.none { it.name == "Narwhalneighbour" })
        processDeath()

        FakeAndroidKeyStore.available = true
        assertOldCareAndLinkOpen()
        processDeath()
        for (text in listOf("Oldcaredraft", "Narwhalneighbour")) assertFalse(anywhere(text), text)
    }

    @Test fun oldCareAndLinkFilesWaitForTheKey() {
        val care = File(files, "care.json").apply { writeText(oldCare) }
        val link = File(files, "link.json").apply { writeText(oldLink) }
        FakeAndroidKeyStore.available = false
        widgetStore(context)
        processDeath()
        assertEquals(listOf(oldCare, oldLink), listOf(care, link).map { it.readText() }, "the old files are not touched")
        for (text in listOf("Oldcaredraft", "Narwhalneighbour")) assertFalse(text in databaseBytes(), text)

        FakeAndroidKeyStore.available = true
        assertOldCareAndLinkOpen()
    }

    @Test fun careJournalRowsAreSealedOnTheDiskAndFailClosedWithoutTheKey() {
        val game = widgetStore(context)
        val care = careStore(context, game)
        care.write("Platypusjournalline")
        care.setJournalDraft("Wombatdraftline")
        processDeath()

        assertFalse("Platypusjournalline" in databaseBytes(), "a journal entry never reaches the disk in clear")
        assertFalse("Wombatdraftline" in databaseBytes(), "a journal draft never reaches the disk in clear")
        assertEquals(listOf("Platypusjournalline"), careStore(context, widgetStore(context)).data.journal.map { it.text })

        processDeath()
        FakeAndroidKeyStore.available = false
        val locked = careStore(context, widgetStore(context))
        assertTrue(locked.data.journal.isEmpty(), "Care shows nothing without its key")
        locked.write("Typedwhilelockedline")
        processDeath()
        assertFalse("Typedwhilelockedline" in databaseBytes(), "nothing is written in clear while the key is missing")

        FakeAndroidKeyStore.available = true
        assertEquals(listOf("Platypusjournalline"), careStore(context, widgetStore(context)).data.journal.map { it.text }, "the sealed rows are untouched")
    }

    @Test fun linkRecordsAreSealedOnTheDiskAndFailClosedWithoutTheKey() {
        linkStore(context, widgetStore(context)).addPerson("Axolotlfriend", phone = "0917 555 0101")
        processDeath()

        assertFalse("Axolotlfriend" in databaseBytes(), "a name never reaches the disk in clear")
        assertFalse("0917 555 0101" in databaseBytes(), "a number never reaches the disk in clear")
        assertEquals("Axolotlfriend", linkStore(context, widgetStore(context)).data.people.single { !it.isMe }.name)

        processDeath()
        FakeAndroidKeyStore.available = false
        val locked = linkStore(context, widgetStore(context))
        assertTrue(locked.data.people.none { it.name == "Axolotlfriend" }, "Link shows nothing without its key")
        assertEquals(setOf(app.pokeplan.ui.screens.Module.CARE, app.pokeplan.ui.screens.Module.HEAL, app.pokeplan.ui.screens.Module.LINK, app.pokeplan.ui.screens.Module.MINT), lockedModules(context))
        locked.addPerson("Whilelockedperson")
        processDeath()
        assertFalse("Whilelockedperson" in databaseBytes(), "nothing is written in clear while the key is missing")

        FakeAndroidKeyStore.available = true
        assertEquals(listOf("Axolotlfriend"), linkStore(context, widgetStore(context)).data.people.filter { !it.isMe }.map { it.name })
    }

    @Test fun anOldLinkFileIsImportedSealedAndThenRemoved() {
        val old = File(files, "link.json").apply { writeText("""{"people":[{"id":"p1","name":"Narwhalneighbour"}]}""") }
        assertEquals("Narwhalneighbour", linkStore(context, widgetStore(context)).data.people.single { !it.isMe }.name)
        processDeath()
        assertFalse(old.exists(), "no clear copy of Link stays behind")
        assertFalse("Narwhalneighbour" in databaseBytes())
    }

    @Test fun theDailyBackupIsSealedAndNotTakenWithoutTheKey() {
        widgetStore(context).addTask("Backupsecretword")
        val backups = assertNotNull(LiveStore.backups(context))
        app.pokeplan.app.storage.StoreWrites.flush()
        val folder = assertNotNull(backups.take(LiveStore.get(context)!!.live, System.currentTimeMillis()))
        val text = folder.walkTopDown().filter { it.isFile }.joinToString("\n") { String(it.readBytes(), Charsets.ISO_8859_1) }
        assertFalse("Backupsecretword" in text, "every file of the backup is sealed")
        processDeath()

        FakeAndroidKeyStore.available = false
        val count = File(files, "backups").listFiles()!!.size
        widgetStore(context).addTask("No key this run")
        assertNull(LiveStore.backups(context)!!.take(LiveStore.get(context)!!.live, System.currentTimeMillis() + 1), "no backup is written in clear")
        assertEquals(count, File(files, "backups").listFiles()!!.size)
    }
    @Test fun oldDamagedCopiesArePrunedButTheNewestSetStays() {
        val dir = kotlin.io.path.createTempDirectory().toFile()
        val now = 100L * 24 * 60 * 60 * 1000
        val old = now - LiveStore.CORRUPT_KEEP_MILLIS - 1
        val older = old - 1000
        val recent = now - 1000
        val name = AndroidDatabase.FILE_NAME
        val files = listOf("$name.corrupt-$older", "$name-wal.corrupt-$older", "$name.corrupt-$old", "$name.corrupt-$recent", "$name-wal.corrupt-$recent", "other.corrupt-$older")
        files.forEach { File(dir, it).writeText("x") }
        assertEquals(3, LiveStore.pruneCorruptCopies(dir, now))
        assertEquals(setOf("$name.corrupt-$recent", "$name-wal.corrupt-$recent", "other.corrupt-$older"), dir.list()!!.toSet())

        val lone = kotlin.io.path.createTempDirectory().toFile()
        File(lone, "$name.corrupt-$older").writeText("x")
        assertEquals(0, LiveStore.pruneCorruptCopies(lone, now), "the newest set stays however old it is")
        dir.deleteRecursively(); lone.deleteRecursively()
    }
}
