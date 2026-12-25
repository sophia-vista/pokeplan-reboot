package app.pokeplan.ui.pokemon

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import app.pokeplan.app.readyEncounters
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import kotlinx.coroutines.delay

private const val RECHECK_MILLIS = 15_000L

@Composable
internal fun FoundRow(model: AppModel, id: String, label: String) {
    Column {
        HorizontalDivider(color = Pixel.Border)
        Row(
            Modifier.fillMaxWidth().clickable(onClickLabel = "See who it is", role = Role.Button) { model.encounterOpen = id }.heightIn(min = Spacing.Target),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Glyph("chevron-right", Pixel.InkSoft, size = Spacing.L)
        }
    }
}

@Composable
internal fun EncounterPopupHost(model: AppModel) {
    model.data
    var tick by remember { mutableIntStateOf(0) }
    tick
    val store = model.store
    val ready = store.readyEncounters().map { it.id } + model.data.outbreaks.map { it.id }
    val offered = remember { ready.toMutableSet() }
    val timed = model.data.encounters.any { !it.isReady(store.nowMillis) }
    LaunchedEffect(timed, tick) { if (timed) { delay(RECHECK_MILLIS); tick++ } }
    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val busy = typing || model.cutscene != null || model.quickFillOpen || model.pendingShare != null || model.gearOpen
    LaunchedEffect(ready, busy, model.encounterOpen) {
        if (busy || model.encounterOpen != null) return@LaunchedEffect
        ready.firstOrNull { it !in offered }?.let { offered += it; model.encounterOpen = it }
    }
    val id = model.encounterOpen ?: return
    if (model.cutscene != null) return
    val encounter = model.data.encounters.firstOrNull { it.id == id }
    val outbreak = model.data.outbreaks.firstOrNull { it.id == id }
    val later = { model.encounterOpen = null }
    if (encounter == null && outbreak == null) {
        LaunchedEffect(id) { later() }
        return
    }
    NavSheet(encounter?.method?.label ?: "Outbreak", later) {
        TextBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                if (encounter != null) EncounterScene(model, encounter) else if (outbreak != null) app.pokeplan.ui.mint.OutbreakChoice(model, outbreak)
            }
        }
        PixelButton("Later", later, Modifier.fillMaxWidth(), Pixel.InkSoft)
    }
}
