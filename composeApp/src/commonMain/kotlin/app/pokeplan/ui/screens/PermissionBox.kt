package app.pokeplan.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox

/**
 * One box asking for a permission: [reason] says what and why in a line, and one lead key asks. Renders nothing once [allowed].
 * After a refusal ([denied]) the key opens the system settings instead, when [onOpenSettings] is given.
 */
@Composable
fun PermissionBox(
    reason: String, allowed: Boolean, onAllow: () -> Unit, onOpenSettings: (() -> Unit)? = null,
    denied: Boolean = false, modifier: Modifier = Modifier,
) {
    if (allowed) return
    TextBox(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(reason, style = MaterialTheme.typography.bodyLarge)
            if (!denied) PixelButton("Allow", onAllow)
            else if (onOpenSettings != null) PixelButton("Open settings", onOpenSettings)
        }
    }
}
