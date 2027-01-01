package app.pokeplan.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.world.worldEpisodeDone
import app.pokeplan.ui.screens.jumpTargets
import app.pokeplan.ui.theme.PixelTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule

class LayoutSpacingTest {
    @get:Rule val uiThread = UiThread()
    @Test
    fun noKeyIsCrowdedOnAnyPlaceTheSearchOpens() {
        val names = jumpTargets(model(), true).map { "${it.area} ${it.title}" }
        val problems = names.indices.flatMap { i ->
            val model = model()
            val target = jumpTargets(model, true)[i]
            val scene = pumpedScene(width = 540, height = 2400, density = Density(1.5f)) {
                PixelTheme {
                    CompositionLocalProvider(app.pokeplan.ui.plan.LocalTaskLists provides model.data.lists, LocalUiSound provides {}) {
                        MainShell(model, true, Place.HOME, null)
                    }
                }
            }
            try {
                var nanos = settleScene(scene, 0L, 20)
                target.go()
                if (target.area != "Tools") model.tabRequest = Tab.MODULES
                settleScene(scene, nanos, 20)
                crowdedKeys(scene, 1.5f).map { "${names[i]}: $it" }
            } finally {
                scene.close()
            }
        }
        assertEquals("", problems.joinToString("\n"), "Keys sit closer than 8dp. Use Spacing.S or more around keys.")
    }

    private val fixed = object : Clock {
        override fun nowMillis() = 1_798_300_000_000L
    }

    private fun model() = AppModel(GameStore(MemoryStorage(), fixed).also { it.start("Ash", 25); it.worldEpisodeDone(app.pokeplan.world.WorldMoments.INTRO_KEY) })
}
