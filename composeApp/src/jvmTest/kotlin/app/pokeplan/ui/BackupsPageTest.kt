package app.pokeplan.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.platform.BackupAccess
import app.pokeplan.app.platform.BackupEntry
import app.pokeplan.app.platform.OffPhoneState
import app.pokeplan.app.platform.StagedBackup
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.ui.screens.MeScreen
import app.pokeplan.ui.theme.PixelTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import app.pokeplan.app.markRewardsSeen
import org.junit.Rule

@OptIn(ExperimentalComposeUiApi::class)
class BackupsPageTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }

    private class Backups : BackupAccess {
        val saved = mutableListOf<Pair<Long?, String>>()
        override fun automatic() = listOf(BackupEntry(1_760_000_000_000L, 1))
        override fun lowStorage() = false
        override fun backupNow() = "Backed up."
        override fun restoreAutomatic(millis: Long) = ""
        override fun saveCopy(millis: Long?, passphrase: String, onDone: (String) -> Unit) { saved += millis to passphrase; onDone("Saved.") }
        override fun chooseFile(onChosen: (StagedBackup?, String?) -> Unit) = onChosen(null, "")
        override fun applyChosen(passphrase: String?, onDone: (String) -> Unit) = onDone("")
        var off: OffPhoneState? = null
        val wentBack = mutableListOf<Long>()
        override val hasOffPhone = true
        override fun offPhone() = off
        override fun backUpOffPhoneNow(onDone: (String) -> Unit) { off = off?.copy(lastCopyMillis = 1_760_000_000_000L); onDone("Copied to the folder.") }
        override fun beforeUpdate() = listOf(BackupEntry(1_760_000_000_000L - 3_600_000L, 1))
        override fun restoreBeforeUpdate(millis: Long): String { wentBack += millis; return "Restored. What was here is kept aside." }
    }

    private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
    private fun SemanticsNode.words(): String = tree().flatMap { n ->
        n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
    }.joinToString(" ")

    @Test
    fun everyActionIsReachableAndASavedFileAlwaysHasItsPassphrase() {
        val backups = Backups()
        val store = GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25); it.markRewardsSeen() }
        val model = AppModel(store, backups = backups, files = app.pokeplan.app.platform.FileSaver { _, _ -> "" })
        val scene = pumpedScene(width = 540, height = 2400, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize()) { MeScreen(model, 8) } }
        }
        try {
            var nanos = 0L
            fun settle() { nanos = settleScene(scene, nanos, 30) }
            fun nodes() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
            fun shows(text: String) = nodes().any { text in it.words() }
            fun tap(text: String) {
                nodes().first { SemanticsActions.OnClick in it.config && text in it.words() }.config[SemanticsActions.OnClick].action?.invoke()
                settle()
            }
            fun type(label: String, text: String) {
                nodes().first { SemanticsActions.SetText in it.config && label in it.words() }.config[SemanticsActions.SetText].action?.invoke(AnnotatedString(text))
                settle()
            }
            settle()
            for (line in listOf("Back up now", "Go back to a backup", "Save a copy as a file", "Restore from a file", "Export one module", "Erase data")) assertTrue(shows(line), line)
            tap("Save a copy as a file")
            fun saveDisabled() = nodes().any { "Save the copy" in it.words() && SemanticsProperties.Disabled in it.config }
            assertTrue(saveDisabled())
            type("Passphrase (at least", "abc")
            type("Passphrase again", "abc")
            assertTrue(saveDisabled(), "a matching but short passphrase is unsafe")
            type("Passphrase (at least", "a long passphrase")
            assertTrue(saveDisabled(), "the two entries differ")
            assertTrue(backups.saved.isEmpty())
            type("Passphrase again", "a long passphrase")
            tap("Save the copy")
            assertEquals(listOf<Pair<Long?, String>>(null to "a long passphrase"), backups.saved)
            assertTrue(saveDisabled(), "saving clears the two fields")
            tap("Back")
            tap("Go back to a backup")
            tap("Today")
            tap("Save as a file")
            assertTrue(shows("Passphrase again"), "a stored backup also asks before it becomes a file")
            tap("Back")
            assertTrue(shows("Save as a file"), "Back goes one level, to the chosen backup")
            tap("Back")
            tap("Back")
            assertTrue(shows("Go back to a backup"))
        } finally {
            scene.close()
        }
    }

    @Test
    fun theBackupFromBeforeAnUpdateCanBePutBack() {
        val backups = Backups()
        page(backups) {
            tap("Go back to a backup")
            tap("Before the update")
            assertTrue(shows("Backup from before the update"))
            assertTrue(shows("can be undone"), "it warns before it replaces anything")
            tap("Restore")
            assertEquals(listOf(1_760_000_000_000L - 3_600_000L), backups.wentBack)
            assertTrue(shows("What was here is kept aside."))
        }
    }

    @Test
    fun anOldCopyOffThePhoneOffersANewOneUntilItIsMade() {
        val backups = Backups().apply { off = OffPhoneState("Drive", 1_760_000_000_000L - 10 * 86_400_000L, null) }
        page(backups) {
            assertTrue(shows("Your copy there is 10 days old."))
            tap("Make a new copy there")
            assertTrue(shows("Copied to the folder."))
            assertFalse(shows("days old"))
            assertFalse(shows("Make a new copy there"))
        }
    }

    @Test
    fun theOldCopyNoticeOpensThisPage() {
        page(Backups(), section = null) {
            assertFalse(shows("Go back to a backup"))
            model.meRequest = OPEN_BACKUPS
            settle()
            assertTrue(shows("Go back to a backup"))
        }
    }

    private class Page(val model: AppModel, val scene: ImageComposeScene, val tree: (SemanticsNode) -> List<SemanticsNode>, val words: (SemanticsNode) -> String) {
        private var nanos = 0L
        fun settle() = repeat(30) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(8) }
        private fun nodes() = scene.semanticsOwners.flatMap { tree(it.rootSemanticsNode) }
        fun shows(text: String) = nodes().any { text in words(it) }
        fun tap(text: String) {
            nodes().last { SemanticsActions.OnClick in it.config && text in words(it) }.config[SemanticsActions.OnClick].action?.invoke()
            settle()
        }
    }

    private fun page(backups: Backups, section: Int? = 8, work: Page.() -> Unit) {
        val store = GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25); it.markRewardsSeen() }
        val model = AppModel(store, backups = backups)
        val scene = ImageComposeScene(width = 540, height = 2400, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize()) { if (section == null) MeScreen(model) else MeScreen(model, section) } }
        }
        try { Page(model, scene, { it.tree() }, { it.words() }).apply { settle(); work() } } finally { scene.close() }
    }
}
