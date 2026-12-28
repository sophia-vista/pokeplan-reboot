package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.mint.AccountType
import app.pokeplan.mint.TxType
import app.pokeplan.ui.mint.MintSection
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import app.pokeplan.app.markRewardsSeen
import org.junit.Rule

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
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
        val scene = ImageComposeScene(width = 540, height = 2600, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } }
        }
        var nanos = 0L
        fun settle(n: Int = 30) = repeat(n) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(4) }
        fun shot(name: String) = File("build/screenshots/$name.png").apply { parentFile.mkdirs() }.writeBytes(scene.render(nanos).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        fun tap(x: Float, y: Float) { scene.sendPointerEvent(PointerEventType.Press, Offset(x, y)); settle(2); scene.sendPointerEvent(PointerEventType.Release, Offset(x, y)); settle() }
        settle()
        shot("mintact-0")
        fun bytes() = scene.render(nanos).encodeToData(EncodedImageFormat.PNG)!!.bytes.toList()
        val start = bytes()
        settle()
        kotlin.test.assertEquals(start, bytes(), "the page holds still, so a changed picture is the tap's doing")
        tap(200f, 819f); val opened = bytes(); shot("mintact-manual")
        kotlin.test.assertNotEquals(start, opened, "a manual row opens")
        tap(200f, 1975f); val olderOpen = bytes(); shot("mintact-older")
        kotlin.test.assertNotEquals(start, olderOpen, "a row further down opens")
        tap(420f, 705f); val second = bytes(); shot("mintact-page2")
        kotlin.test.assertNotEquals(start, second, "Next shows the next page")
        tap(200f, 819f)
        kotlin.test.assertNotEquals(second, bytes(), "a row on the second page opens")
        scene.close()
    }
}
