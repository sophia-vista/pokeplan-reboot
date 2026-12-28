package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.platform.Paper
import app.pokeplan.app.platform.PaperPage
import app.pokeplan.app.platform.PaperPiece
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.mint.AccountType
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, kotlin.io.encoding.ExperimentalEncodingApi::class)
class PaperShareTest {
    private val picture = Base64.decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==")

    private fun paper(vararg lines: String) = Paper(listOf(PaperPage(picture, lines.mapIndexed { i, text -> PaperPiece(text, 0, i * 30, 400, i * 30 + 20) })))

    private fun model(paper: Paper) = AppModel(GameStore(MemoryStorage(), object : Clock { override fun nowMillis() = 1_798_000_000_000L }).also { it.start("Red", 25) }).also {
        it.mint.addAccount("Wallet", AccountType.CASH, "PHP", 500_000)
        it.pendingShare = PendingShare(paper = paper)
    }

    private class Screen(val scene: ImageComposeScene) {
        private var nanos = 0L
        fun settle(frames: Int = 30) = repeat(frames) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(5) }
        private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
        private fun nodes() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
        private fun SemanticsNode.says(): List<String> =
            config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
                listOfNotNull(config.getOrNull(SemanticsProperties.EditableText)?.text)

        fun has(label: String) = nodes().any { node -> node.says().any { label in it } }

        fun click(label: String) {
            val node = nodes().firstOrNull { node -> node.config.contains(SemanticsActions.OnClick) && node.tree().any { label in it.says() } } ?: error("nothing to click called $label")
            node.config[SemanticsActions.OnClick].action!!.invoke()
            settle()
        }
    }

    private fun share(model: AppModel, block: Screen.() -> Unit) {
        val scene = ImageComposeScene(width = 540, height = 2400, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { ShareScreen(model) } }
        }
        try { Screen(scene).also { it.settle() }.block() } finally { scene.close() }
    }

    @Test
    fun aReceiptOpensInMintFilledInAndKeepsItsPicture() {
        val model = model(paper("CORNER STORE", "Rice 60.00", "Eggs 90.00", "TOTAL 150.00", "CASH 200.00", "CHANGE 50.00"))
        share(model) {
            assertTrue(has("150.00"))
            assertTrue(has("Corner Store"))
            assertTrue(model.mintData.transactions.isEmpty(), "nothing is saved before Add")
            click("Wallet")
            click("Add")
        }
        val saved = model.mintData.transactions.single()
        assertEquals(150_00L, saved.amountMinor)
        assertEquals(Base64.encode(picture), saved.receiptImage)
        assertNull(model.pendingShare)
    }

    @Test
    fun aPaperWithNoTotalStartsInPlanAndCanBecomeAHealthNote() {
        val model = model(paper("City Eye Clinic", "Next check in one year"))
        share(model) {
            assertTrue(has("Note"))
            click("Heal")
            click("Health note")
            assertTrue(has("Next check in one year"))
            click("Add")
        }
        assertEquals("City Eye Clinic\nNext check in one year", model.heal.data.healthNotes.single().text)
    }
}
