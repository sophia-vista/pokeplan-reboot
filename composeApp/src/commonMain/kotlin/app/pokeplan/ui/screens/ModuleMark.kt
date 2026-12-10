package app.pokeplan.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.ItemIcon

/** The module's icon in its own header. */
@Composable
fun ModuleMark(module: Module) {
    ItemIcon(module.icon, size = 36.dp, description = null)
}
