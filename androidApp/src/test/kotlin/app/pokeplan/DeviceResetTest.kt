package app.pokeplan

import app.pokeplan.data.AndroidDatabase
import android.content.Context
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class DeviceResetTest : AndroidTestBase() {
    private val names = listOf("launcher", "weather", "offphone", "shared_reminders", "task_reminders", "reminder_migration", "crash_guard", "buddy_widget", "a_store_added_later")

    private fun fill() = names.forEach { n -> context.getSharedPreferences(n, Context.MODE_PRIVATE).edit().putString("k", "v").putLong("n", 7).commit() }

    @Test fun everyPreferencesFileIsEmptyAfterTheReset() {
        fill()
        File(files, "save.json").writeText("{}")
        File(files, "care.json").writeText("{}")
        val old = listOf("heal.json", "heal.json.bak", "home.json", "home.json.bak", "link.json", "save.json.bak", "care.json.unreadable-7").map { File(files, it).apply { writeText("x") } }
        assertTrue(DeviceReset.preferenceNames(context).containsAll(names), "the files exist before")

        DeviceReset.clear(context)

        DeviceReset.preferenceNames(context).forEach { n ->
            assertEquals(emptyMap(), context.getSharedPreferences(n, Context.MODE_PRIVATE).all, "$n is empty after the reset")
        }
        assertFalse(File(files, "save.json").exists())
        assertFalse(File(files, "care.json").exists())
        old.forEach { assertFalse(it.exists(), it.name) }
    }

    @Test fun theOffPhoneBackupSetupIsGone() {
        val tree = android.net.Uri.parse("content://com.android.externalstorage.documents/tree/primary%3ABackups")
        assertTrue(OffPhone.configure(context, tree, "correct horse battery"))
        assertTrue(OffPhone.isSetUp(context))
        DeviceReset.clear(context)
        assertFalse(OffPhone.isSetUp(context))
    }

    @Test fun damagedCopiesAndTheBankListAreErased() {
        val db = context.getDatabasePath(AndroidDatabase.FILE_NAME)
        db.parentFile!!.mkdirs()
        val name = AndroidDatabase.FILE_NAME
        val copies = listOf("$name.corrupt-1", "$name-wal.corrupt-1", "$name.corrupt-2").map { File(db.parentFile, it).apply { writeText("x") } }
        val banks = File(context.filesDir, "mint-capture-scope.sealed").apply { writeText("x") }

        DeviceReset.clear(context)

        copies.forEach { assertFalse(it.exists(), it.name) }
        assertFalse(banks.exists(), banks.name)
    }
}
