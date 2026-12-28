package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.ui.plan.CountdownsPage
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import app.pokeplan.app.markRewardsSeen
import org.junit.Rule

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class CountdownsPageTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock { override fun nowMillis() = 1_797_000_000_000L }

    @Test
    fun aCountdownIsMadeListedAndDeleted() {
        val model = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Tester", 25); it.markRewardsSeen() })
        val scene = ImageComposeScene(540, 1400, Density(1.5f, 1f)) {
            var editing by remember { mutableStateOf<String?>(null) }
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { CountdownsPage(model, editing) { editing = it } } }
        }
        var nanos = 0L
        fun settle() = repeat(30) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(8) }
        fun tree(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::tree)
        fun nodes() = scene.semanticsOwners.flatMap { tree(it.rootSemanticsNode) }
        fun SemanticsNode.words() = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        fun tap(word: String) { nodes().first { SemanticsActions.OnClick in it.config && it.words().any { w -> w.startsWith(word) } }.config[SemanticsActions.OnClick].action!!.invoke(); settle() }
        try {
            settle()
            tap("New countdown")
            nodes().first { "Title" in it.words() && SemanticsActions.SetText in it.config }.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString("Japan trip"))
            settle()
            tap("Reminder")
            nodes().filter { SemanticsActions.OnClick in it.config && "None" in it.words() }.last().config[SemanticsActions.OnClick].action!!.invoke()
            settle()
            tap("A week before")
            tap("Save")
            val made = model.data.dayCounts.single()
            assertEquals("Japan trip", made.title)
            assertEquals(7, made.remindDays)
            assertTrue(nodes().any { n -> n.words().any { it.startsWith("Japan trip, 0 days") } })
            tap("Japan trip")
            tap("Delete")
            assertTrue(model.data.dayCounts.isEmpty())
        } finally { scene.close() }
    }
}
