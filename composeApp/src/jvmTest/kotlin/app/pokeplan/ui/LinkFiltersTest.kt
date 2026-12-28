package app.pokeplan.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.link.SearchFilter
import app.pokeplan.ui.link.SearchFilters
import app.pokeplan.ui.theme.PixelTheme
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import app.pokeplan.app.markRewardsSeen
import org.junit.Rule

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class LinkFiltersTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }

    @Test
    fun anUnsetPersonFilterReadsAnyone() {
        val m = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Tester", 25); it.markRewardsSeen() })
        m.link.addPerson("Ana Reyes")
        val scene = ImageComposeScene(width = 540, height = 1600, density = Density(1.5f, 1f)) {
            PixelTheme { Column(Modifier.verticalScroll(rememberScrollState())) { SearchFilters(m, SearchFilter()) {} } }
        }
        var nanos = 0L
        fun settle() = repeat(30) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(8) }
        fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
        fun nodes() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
        fun SemanticsNode.words() = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        fun shows(word: String) = nodes().any { word in it.words() }
        try {
            settle()
            assertFalse(shows("Anyone"))
            nodes().first { SemanticsActions.OnClick in it.config && "More filters" in it.words() }.config[SemanticsActions.OnClick].action!!.invoke()
            settle()
            assertTrue(shows("Anyone"))
            assertFalse(shows("No one"))
        } finally {
            scene.close()
        }
    }
}
