package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import app.pokeplan.core.pokemon.GearTool
import app.pokeplan.ui.gear.GearScreen
import app.pokeplan.ui.media.PhotoViewerHost
import app.pokeplan.ui.plan.EventsScreen
import app.pokeplan.ui.plan.notes.NotesFullScreen
import app.pokeplan.ui.screens.ModulesScreen
import app.pokeplan.ui.screens.UndoBar
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.ModuleTone

enum class UtilityApp(val label: String, val icon: String) {
    NOTES("Notes", "journal"),
    CALENDAR("Calendar", "town-map"),
    CALCULATOR(GearTool.CALCULATOR.label, GearTool.CALCULATOR.icon),
    CURRENCY(GearTool.CURRENCY.label, GearTool.CURRENCY.icon),
}

internal val LocalUtilityApp = staticCompositionLocalOf<UtilityApp?> { null }

@Composable
internal fun UtilityScreen(model: AppModel, utility: UtilityApp, onClose: () -> Unit) {
    CompositionLocalProvider(LocalUtilityApp provides utility) {
        if (utility == UtilityApp.NOTES) {
            NotesFullScreen(model, onClose)
        } else {
            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                when (utility) {
                    UtilityApp.NOTES -> Unit
                    UtilityApp.CALENDAR -> ModuleTone(ModuleAccent.PLAN) {
                        EventsScreen(model, model.data.pending.map { it.original.id }.toSet(), onClose)
                    }
                    UtilityApp.CALCULATOR -> GearScreen(model, GearTool.CALCULATOR, standalone = true, onClose = onClose)
                    UtilityApp.CURRENCY -> GearScreen(model, GearTool.CURRENCY, standalone = true, onClose = onClose)
                }
                Column(Modifier.align(Alignment.BottomCenter)) {
                    FeedbackHost(model)
                    UndoBar(model)
                }
            }
        }
        if (model.module != null) {
            CompositionLocalProvider(LocalRecordBack provides { fallback ->
                model.backOr(fallback)
                if (model.module == null) model.closeTask()
            }) {
                Box(Modifier.fillMaxSize().background(Pixel.Paper).pointerInput(Unit) {}.safeDrawingPadding()) {
                    BackHandler { model.module = null }
                    ModulesScreen(model, focusTab = false) { id -> model.openPokemonId = id }
                    Column(Modifier.align(Alignment.BottomCenter)) {
                        FeedbackHost(model)
                        UndoBar(model)
                    }
                }
            }
        }
        PhotoViewerHost(model)
    }
}
