package app.pokeplan.ui.base

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.pokeplan.ui.theme.Pixel

@Composable
internal actual fun WebPage(state: BrowserState, modifier: Modifier) {
    Box(modifier.background(Pixel.InkSoft.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
        Text("Web pages open on the phone.", color = Pixel.InkSoft)
    }
}
