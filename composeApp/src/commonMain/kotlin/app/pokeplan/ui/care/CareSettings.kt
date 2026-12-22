package app.pokeplan.ui.care

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Tab
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.SettingLine
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.ToggleRow

/** What belongs to CARE alone (CARE.md, "Settings"). What all modules share is set in Me and only linked here. */
@Composable
internal fun CareSettingsView(model: AppModel) {
    val care = model.care
    val settings = model.careData.settings
    var typed by remember { mutableStateOf("") }
    var stopping by remember { mutableStateOf<String?>(null) }
    fun add() {
        val urge = typed.trim()
        if (urge.isNotEmpty() && urge !in settings.urges) care.changeSettings { s -> s.copy(urges = s.urges + urge) }
        typed = ""
    }
    SectionLabel("Calm")
    ToggleRow("Vibrate on each breath", settings.breathVibrate, detail = "Once to breathe in, twice to breathe out. The screen stays on.") { on ->
        care.changeSettings { it.copy(breathVibrate = on) }
    }
    SectionLabel("Urges you track")
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            settings.urges.forEachIndexed { i, urge ->
                if (i > 0) HorizontalDivider(color = Pixel.Border)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Text(urge, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    if (stopping == urge) {
                        PixelButton("Stop tracking", { care.changeSettings { s -> s.copy(urges = s.urges - urge) }; stopping = null }, color = Pixel.Danger, compact = true)
                        PixelButton("Keep", { stopping = null }, color = Pixel.InkSoft, compact = true)
                    } else PixelIconButton("close", "Stop tracking $urge", { stopping = urge }, Pixel.InkSoft)
                }
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                PixelField(typed, { typed = it.take(40) }, Modifier.weight(1f), singleLine = true, label = "Track an urge")
                PixelIconButton("plus", "Add", ::add, Pixel.InkSoft, enabled = typed.isNotBlank())
            }
        }
    }
    SectionLabel("In Me")
    Column(Modifier.fillMaxWidth()) {
        Text("These are set for all modules together.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        SettingLine("Notifications", if (settings.reminders) "On" else "Off", { openInMe(model, "NOTIFICATIONS") })
        if (model.gate != null) SettingLine("Lock", if (Module.CARE.name in model.data.settings.lockedModules) "On" else "Off", { openInMe(model, "PRIVACY") })
    }
}

private fun openInMe(model: AppModel, section: String) {
    model.meRequest = section
    model.tabRequest = Tab.ME
}
