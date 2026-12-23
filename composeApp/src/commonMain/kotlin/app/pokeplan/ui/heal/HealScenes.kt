package app.pokeplan.ui.heal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.ModuleLeadStage
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelShape

internal val LocalHealOpen = staticCompositionLocalOf<(String) -> Unit> { {} }

internal object HealPlace {
    const val TODAY = "fa-mt-discipline"
    const val ACTIVITY = "fa-safari"
    const val BODY = "fa-waterfall-lake"
    const val RECORDS = "fa-turtleshell-pond"
    const val WATER = "beach"
    const val SLEEP = "forest"

    fun keepOf(scene: String): Float = when (scene) {
        TODAY -> 0.72f
        ACTIVITY -> 0.66f
        BODY -> 0.6f
        else -> 0.999f
    }
}

@Composable
internal fun HealScene(model: AppModel, scene: String, height: Dp = Sizes.PageScene, says: String? = null, keep: Float = HealPlace.keepOf(scene)) {
    Box {
        ModuleLeadStage(
            model, Module.HEAL, model.data.player.healLead, model.store.moduleEvent(app.pokeplan.app.GameStore.HEAL_LOG_PREFIX),
            scene = scene, height = height, openPokemon = LocalHealOpen.current, keep = keep,
        )
        if (says != null) Box(Modifier.align(Alignment.CenterEnd).padding(Spacing.S).width(SAYING_WIDTH).background(Pixel.Paper, PixelShape).border(Sizes.Hairline, Pixel.Ink, PixelShape).padding(Spacing.S)) {
            Text(says, style = MaterialTheme.typography.bodyMedium, color = Pixel.Ink)
        }
    }
}

private val SAYING_WIDTH = 184.dp
