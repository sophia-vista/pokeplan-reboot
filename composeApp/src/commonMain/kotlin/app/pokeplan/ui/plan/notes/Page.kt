package app.pokeplan.ui.plan.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.FeedbackHost
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.ModuleTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing

/** Notes takes the whole screen, over the app's tabs: its own bar, plain paper, no dialogue boxes (owner, 22 December 2026). */
@Composable
fun NotesFullScreen(model: AppModel) {
    ModuleTone(ModuleAccent.PLAN) {
        // The click that does nothing keeps touches from reaching the page underneath.
        Box(Modifier.fillMaxSize().background(Pixel.Paper).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}) {
            NotesView(model)
            Box(Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars)) { FeedbackHost(model) }
        }
    }
}

/** A full page: the bar, a body that fills the rest, and an optional bar under it. */
@Composable
internal fun NotePage(
    title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}, bottom: @Composable () -> Unit = {},
    floating: @Composable BoxScope.() -> Unit = {}, body: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().background(ModuleAccent.PLAN.header).windowInsetsPadding(WindowInsets.statusBars).padding(Spacing.M),
            horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
        ) {
            PixelButton("< Back", onBack, color = Pixel.InkSoft, compact = true)
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = Pixel.Paper, maxLines = 1, overflow = TextOverflow.Ellipsis)
            actions()
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxSize(), content = body)
            floating()
        }
        Column(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)) { bottom() }
    }
}
