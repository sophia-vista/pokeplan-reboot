package app.pokeplan.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

/** The dialog window's own fade and instant dim would fight the slide: no window animation, and its dim follows the panel. */
@Composable
internal actual fun MenuWindow(shown: () -> Float) {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    LaunchedEffect(window) {
        val full = window.attributes.dimAmount
        window.setWindowAnimations(-1)
        snapshotFlow(shown).collect { window.setDimAmount(full * it) }
    }
}
