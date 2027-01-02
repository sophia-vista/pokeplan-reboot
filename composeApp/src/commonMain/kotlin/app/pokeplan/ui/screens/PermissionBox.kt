package app.pokeplan.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.pokeplan.ui.theme.ContentGroup
import app.pokeplan.ui.theme.PixelButton

@Composable
fun PermissionBox(
    reason: String, allowed: Boolean, onAllow: () -> Unit, onOpenSettings: (() -> Unit)? = null,
    denied: Boolean = false, modifier: Modifier = Modifier,
) {
    if (allowed) return
    ContentGroup(modifier = modifier) {
        Text(reason, style = MaterialTheme.typography.bodyLarge)
        if (denied && onOpenSettings != null) PixelButton("Open settings", onOpenSettings) else PixelButton("Allow", onAllow)
    }
}
