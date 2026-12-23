package app.pokeplan.ui.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PmdText
import app.pokeplan.ui.theme.Spacing

@Composable
internal fun WidgetsPage(prefs: LauncherPrefs, onPrefs: (LauncherPrefs) -> Unit, host: LauncherHost, pixel: Int, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Pixel.Night).safeDrawingPadding()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = Spacing.Page, end = Spacing.Page, top = Spacing.XL, bottom = Spacing.XXL), verticalArrangement = Arrangement.spacedBy(Spacing.XL)) {
            PmdBox(pixel, Modifier.fillMaxWidth()) {
                Column {
                    PmdMenuLine("Back", pixel, onClick = onClose)
                    PmdRule(pixel)
                    PmdTitle("Widgets", pixel)
                }
            }
            GridSections(prefs, onPrefs, host, pixel)
        }
    }
}

@Composable
private fun Action(label: String, enabled: Boolean, pixel: Int, onClick: () -> Unit) {
    Box(
        Modifier.height(Spacing.Target).clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick).padding(horizontal = Spacing.S),
        contentAlignment = Alignment.Center,
    ) { PmdText(label, pixel, alpha = if (enabled) 0.9f else 0.3f) }
}

@Composable
private fun GridSections(prefs: LauncherPrefs, onPrefs: (LauncherPrefs) -> Unit, host: LauncherHost, pixel: Int) {
    val density = LocalDensity.current.density
    val pad = pmdRowPad(pixel, density)
    var adding by remember { mutableStateOf<WidgetPage?>(null) }
    prefs.pageList.forEach { page ->
        val here = WidgetGrid.onPage(prefs.gridWidgets, page).sortedWith(compareBy({ it.row }, { it.col }))
        PmdBox(pixel, Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                PmdText(page.label, pixel, Modifier.padding(horizontal = pad, vertical = Spacing.M), alpha = 0.75f)
                PmdRule(pixel)
                if (here.isEmpty()) PmdText("No widgets here", pixel, Modifier.padding(horizontal = pad, vertical = Spacing.M), alpha = 0.7f)
                here.forEach { w ->
                    Row(Modifier.fillMaxWidth().height(Spacing.Target), verticalAlignment = Alignment.CenterVertically) {
                        val title = if (w.kind == WidgetKind.ANDROID) w.arg.toIntOrNull()?.let { host.widgetLabel(it) } ?: w.kind.label else w.kind.label
                        PmdText(title, pixel, Modifier.weight(1f).padding(horizontal = pad))
                        Action("Remove", enabled = true, pixel) { if (w.kind == WidgetKind.ANDROID) w.arg.toIntOrNull()?.let { host.releaseWidget(it) }; onPrefs(prefs.removeGridWidget(w)) }
                    }
                }
                PmdRule(pixel)
                PmdMenuLine(if (adding == page) "Close" else "Add a widget", pixel, center = true) { adding = if (adding == page) null else page }
                if (adding == page) {
                    val placed = prefs.gridWidgets.map { it.kind to it.arg }.toSet()
                    WidgetKind.entries.filter { it != WidgetKind.ANDROID && (it to "") !in placed }.forEach { kind ->
                        PmdMenuLine(kind.label, pixel) { onPrefs(prefs.addGridWidget(page, kind)); adding = null }
                    }
                    PmdMenuLine("Android widget from another app", pixel) { adding = null; host.pickWidget { id -> onPrefs(prefs.addGridWidget(page, WidgetKind.ANDROID, id.toString(), host.startingCells(id))) } }
                }
            }
        }
    }
}
