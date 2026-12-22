package app.pokeplan.ui.world

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing

/**
 * One line of a WORLD page: a fact and, where it can be acted on, one key ([action]) or the whole line with a chevron.
 * A hairline closes it, so a page reads as a list and not as a stack of boxes.
 */
@Composable
internal fun FactRow(
    title: String,
    detail: String = "",
    lead: (@Composable () -> Unit)? = null,
    action: String? = null,
    chevron: Boolean = false,
    /** Opens more about the line when it also has a key. */
    open: (() -> Unit)? = null,
    value: String = "",
    onClick: (() -> Unit)? = null,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target)
                .then(if (onClick != null && action == null) Modifier.clickable(role = Role.Button, onClick = onClick).semantics(mergeDescendants = true) {} else Modifier)
                .then(if (open != null) Modifier.clickable(role = Role.Button, onClick = open) else Modifier)
                .padding(vertical = Spacing.S),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            lead?.invoke()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            if (value.isNotEmpty()) Text(value, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            if (action != null) PixelButton(action, { onClick?.invoke() }, color = Module.WORLD.look.accent, compact = true)
            else if (chevron) Glyph("chevron-right", Pixel.InkSoft, size = 16.dp)
        }
        HorizontalDivider(color = Pixel.Border)
    }
}
