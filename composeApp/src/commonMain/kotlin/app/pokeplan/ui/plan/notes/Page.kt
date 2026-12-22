package app.pokeplan.ui.plan.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.FeedbackHost
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.ModuleTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.ScreenHeader

/** Notes takes the whole screen, over the app's tabs: its own bar, plain paper, no dialogue boxes (owner, 22 December 2026). */
@Composable
fun NotesFullScreen(model: AppModel) {
    ModuleTone(ModuleAccent.PLAN) {
        // The click that does nothing keeps touches from reaching the page underneath.
        Box(Modifier.fillMaxSize().background(Pixel.Paper).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}) {
            NotesView(model)
            Column(Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars)) {
                FeedbackHost(model)
                app.pokeplan.ui.screens.UndoBar(model)
            }
        }
    }
}

/** A full page: the app's header, a body that fills the rest, and an optional foot under it. */
@Composable
internal fun NotePage(
    title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}, bottom: @Composable () -> Unit = {}, subtitle: String? = null, body: @Composable ColumnScope.() -> Unit,
) {
    val tone = ModuleAccent.PLAN.header
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().background(tone).windowInsetsPadding(WindowInsets.statusBars)) {
            ScreenHeader(title, subtitle = subtitle, onBack = onBack, color = tone, trailing = actions)
        }
        Column(Modifier.weight(1f).widthIn(max = 640.dp).fillMaxWidth().align(Alignment.CenterHorizontally), content = body)
        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().align(Alignment.CenterHorizontally).windowInsetsPadding(WindowInsets.navigationBars)) { bottom() }
    }
}
