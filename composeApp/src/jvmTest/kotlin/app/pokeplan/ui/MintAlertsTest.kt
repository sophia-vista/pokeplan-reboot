package app.pokeplan.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.platform.MessageCapture
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.mint.AccountType
import app.pokeplan.mint.CaptureCandidate
import app.pokeplan.mint.CaptureChannel
import app.pokeplan.mint.CaptureScope
import app.pokeplan.mint.TxType
import app.pokeplan.ui.mint.PendingReview
import app.pokeplan.ui.theme.PixelTheme
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Rule

@OptIn(ExperimentalComposeUiApi::class)
class MintAlertsTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock { override fun nowMillis() = 1_793_880_000_000L }

    private class Box(var held: List<CaptureCandidate>, var works: Boolean) : MessageCapture {
        override fun notificationsGranted() = true
        override fun openNotificationSettings() {}
        override fun messagesGranted() = true
        override fun requestMessages(done: (Boolean) -> Unit) {}
        override fun alertNotificationsAllowed() = true
        override fun requestAlertNotifications(done: (Boolean) -> Unit) {}
        override fun watch(notifications: Boolean, messages: Boolean, scope: CaptureScope) {}
        override suspend fun waiting() = held
        var onDone: (Set<String>) -> Unit = {}
        override suspend fun done(refs: Set<String>) { onDone(refs); if (works) held = held.filter { it.ref !in refs } }
        override suspend fun erase() { held = emptyList() }
    }

    private fun alert(ref: String, currency: String = "PHP") = CaptureCandidate(
        ref = ref, source = "GCASH", channel = CaptureChannel.MESSAGE, type = TxType.EXPENSE, amountMinor = 25_000,
        currency = currency, payee = "Shop $ref", note = "From GCash", day = LocalDate(2026, 11, 5), atMillis = clock.nowMillis(),
    )

    private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
    private fun SemanticsNode.words() = tree().flatMap { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { t -> t.text } }.joinToString(" ")

    private fun show(model: AppModel, block: (settle: () -> Unit, nodes: () -> List<SemanticsNode>) -> Unit) {
        val scene = ImageComposeScene(width = 540, height = 1600, density = Density(1.5f, 1f)) { PixelTheme { Column { PendingReview(model) } } }
        var nanos = 0L
        try { block({ repeat(30) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(5) } }) { scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() } } } finally { scene.close() }
    }

    private fun model(box: Box, account: Boolean) = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25) }, capture = box).also { m ->
        if (account) m.mint.addAccount("GCash", AccountType.EWALLET, "PHP", 100_000, institution = "GCash")
    }

    @Test
    fun anAlertStaysInTheBoxUntilItIsRemovedAndIsRecordedOnce() {
        val box = Box(listOf(alert("a")), works = false)
        val model = model(box, account = true)
        val early = mutableListOf<String>()
        box.onDone = { refs -> early += refs.filter { ref -> model.mintData.transactions.none { it.captureRef == ref } } }
        repeat(2) { show(model) { settle, _ -> settle() } }
        assertEquals(1, model.mintData.transactions.count { it.captureRef == "a" })
        assertEquals(1, box.held.size, "still held while the box cannot be written")
        assertEquals(emptyList(), early, "it is recorded before it is removed")
        box.works = true
        show(model) { settle, _ -> settle() }
        assertTrue(box.held.isEmpty())
        assertEquals(1, model.mintData.transactions.count { it.captureRef == "a" })
    }

    @Test
    fun anAlertWithoutAnAccountWaitsAndASkippedOneDoesNotComeBack() {
        val box = Box(listOf(alert("a"), alert("b")), works = true)
        show(model(box, account = false)) { settle, nodes ->
            settle()
            assertEquals(listOf("a", "b"), box.held.map { it.ref }, "both wait for an account")
            box.works = false
            nodes().first { SemanticsActions.OnClick in it.config && "Skip" in it.words() }.config[SemanticsActions.OnClick].action?.invoke()
            settle()
            assertFalse(nodes().any { "Shop a" in it.words() })
            box.works = true
            val until = System.nanoTime() + 6_000_000_000L
            while (System.nanoTime() < until && box.held.size > 1) settle()
            assertEquals(listOf("b"), box.held.map { it.ref }, "the skip is finished once the box works")
            assertFalse(nodes().any { "Shop a" in it.words() })
        }
    }
}
