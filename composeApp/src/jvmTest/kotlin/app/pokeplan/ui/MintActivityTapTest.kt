package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.markRewardsSeen
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.mint.AccountType
import app.pokeplan.mint.TxType
import app.pokeplan.ui.mint.MintSection
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlin.test.Test
import org.junit.Rule

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MintActivityTapTest {
    @get:Rule val uiThread = UiThread()
    @Test
    fun tapRows() {
        val clock = object : Clock { override fun nowMillis() = 1_794_000_000_000L }
        val store = GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25); it.markRewardsSeen(); it.changeSettings { s -> s.copy(reduceMotion = true) } }
        val model = AppModel(store)
        val mint = model.mint
        val account = mint.addAccount("Wallet", AccountType.EWALLET, "PHP", 1_000_000).record!!.id
        repeat(60) { i -> mint.record(TxType.EXPENSE, 10_000L + i, account, payee = "Shop $i", atMillis = clock.nowMillis() - i * 86_400_000L) }
        repeat(40) { i -> mint.record(TxType.EXPENSE, 10_000L + 100 * i, account, payee = "Older $i", atMillis = clock.nowMillis() - (60 + i) * 86_400_000L) }
        model.module = Module.MINT
        model.mintSection = MintSection.ACTIVITY
        val timer = StandardTestDispatcher()
        val scene = ImageComposeScene(coroutineContext = timer, width = 540, height = 2600, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } }
        }
        var nanos = 0L
        fun settle(n: Int = 30) = repeat(n) {
            timer.scheduler.runCurrent()
            Snapshot.sendApplyNotifications()
            scene.render(nanos).close()
            nanos += 50_000_000
            timer.scheduler.advanceTimeBy(50L)
        }
        fun tree(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::tree)
        fun nodes() = scene.semanticsOwners.flatMap { tree(it.rootSemanticsNode) }
        fun SemanticsNode.labels() = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
            config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        fun controls() = nodes().filter { SemanticsActions.OnClick in it.config && !it.boundsInRoot.isEmpty }
        fun tap(label: String) {
            val matches = controls().filter { label in it.labels() }
            assertEquals(1, matches.size, "Expected one visible control for $label")
            val target = matches.single()
            val center = target.boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, center)
            settle(2)
            scene.sendPointerEvent(PointerEventType.Release, center)
            settle()
        }
        fun expanded() = nodes().filter { it.config.getOrNull(SemanticsActions.OnClick)?.label == "Hide options" }
        fun open(payee: String) {
            tap(payee)
            val rows = expanded()
            assertEquals(1, rows.size, "Only $payee should be expanded")
            assertTrue(payee in rows.single().labels(), "Expected options for $payee")
            assertTrue(controls().any { "Edit" in it.labels() }, "Missing edit action for $payee")
        }
        try {
            settle()
            assertTrue(nodes().any { "Page 1 of 4" in it.labels() })
            assertTrue(expanded().isEmpty())
            open("Shop 0")
            open("Shop 8")
            tap("Next")
            assertTrue(nodes().any { "Page 2 of 4" in it.labels() })
            assertTrue(expanded().isEmpty())
            assertTrue(nodes().none { "Shop 0" in it.labels() })
            open("Shop 25")
            tap("Edit")
            tap("Payee or source, Shop 25")
            assertTrue(nodes().any { it.config.getOrNull(SemanticsProperties.EditableText)?.text == "Shop 25" })
        } finally {
            scene.close()
        }
    }
}
