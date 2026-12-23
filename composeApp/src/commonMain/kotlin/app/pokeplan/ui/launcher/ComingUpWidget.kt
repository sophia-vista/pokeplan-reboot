package app.pokeplan.ui.launcher

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import app.pokeplan.link.DateGlance
import app.pokeplan.link.DateLine
import app.pokeplan.kit.Calendars
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.PmdText
import app.pokeplan.ui.Place
import app.pokeplan.ui.theme.Spacing

@Composable
internal fun ComingUpWidget(env: WidgetEnv, size: WidgetSize) {
    val model = env.model
    val pixel = env.pixel
    val density = LocalDensity.current.density
    val pad = pmdRowPad(pixel, density)
    val locked = Place.LINK.name in model.data.settings.lockedModules
    LaunchedEffect(locked) { if (!locked) model.openModule(Module.LINK) }
    val lines = if (locked || !model.linkReady) null else DateGlance.lines(model.linkData, model.store.today)
    val room = when (size) { WidgetSize.SMALL -> 2; WidgetSize.MEDIUM -> 3; WidgetSize.LARGE -> 6 }
    PmdBox(pixel, Modifier.fillMaxWidth(), alignTop = true) {
        Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Open Link") { env.host.openApp(Place.LINK) }.heightIn(min = Spacing.Target)) {
            PmdText("Coming up", pixel, Modifier.padding(horizontal = pad, vertical = Spacing.S))
            PmdRule(pixel)
            when {
                locked -> PmdText("Locked. Tap to open Link", pixel, Modifier.padding(horizontal = pad, vertical = Spacing.M), alpha = 0.8f)
                lines == null -> PmdText("Loading", pixel, Modifier.padding(horizontal = pad, vertical = Spacing.M), alpha = 0.7f)
                lines.isEmpty() -> PmdText("No dates soon", pixel, Modifier.padding(horizontal = pad, vertical = Spacing.M), alpha = 0.7f)
                else -> lines.take(room).forEach { DateRow(it, pixel, Modifier.padding(horizontal = pad, vertical = Spacing.S)) }
            }
        }
    }
}

@Composable
private fun DateRow(line: DateLine, pixel: Int, modifier: Modifier) {
    val day = line.day
    val label = if (line.daysAway == 0) "Today" else "${day.day} ${Calendars.monthName(day.month.ordinal + 1, short = true)}"
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
        PmdText(label, pixel, Modifier.weight(0.3f), alpha = 0.75f)
        PmdText(line.text, pixel, Modifier.weight(0.7f))
    }
}
