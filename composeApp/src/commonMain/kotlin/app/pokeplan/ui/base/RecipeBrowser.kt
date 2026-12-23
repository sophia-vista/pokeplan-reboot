package app.pokeplan.ui.base

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import app.pokeplan.base.RecipeRules
import app.pokeplan.kit.Check
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing

class BrowserState {
    var typed by mutableStateOf("")
    var requested by mutableStateOf<String?>(null)
    var shown by mutableStateOf<String?>(null)
    var error by mutableStateOf<String?>(null)
    var goBack: () -> Boolean = { false }

    fun go() {
        val address = webAddress(typed)
        error = if (address == null) "Type a web address, like example.com." else null
        if (address != null) { typed = address; requested = address }
    }

    fun arrived(address: String) {
        shown = address
        typed = address
    }
}

internal fun webAddress(typed: String): String? {
    val text = typed.trim()
    if (text.isEmpty() || text.any { it.isWhitespace() }) return null
    val full = if ("://" in text) RecipeClient.fetchAddress(text) else "https://$text"
    if (!full.startsWith("https://", ignoreCase = true) || RecipeRules.checkLink(full) is Check.Refused) return null
    return full.takeIf { '.' in full.substringAfter("://").substringBefore('/') }
}

@Composable
internal expect fun WebPage(state: BrowserState, modifier: Modifier)

@Composable
internal fun RecipeBrowser(state: BrowserState) {
    Column(Modifier.fillMaxSize().padding(Spacing.Page), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Spacing.S)) {
        PixelField(
            state.typed, { state.typed = it.take(RecipeRules.LINK_MAX) }, Modifier.fillMaxWidth(), label = "Address", singleLine = true, error = state.error,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { state.go() }),
        )
        WebPage(state, Modifier.weight(1f).fillMaxWidth())
    }
}

@Composable
internal fun RowScope.BrowserFoot(state: BrowserState, onClose: () -> Unit, onSave: (String) -> Unit) {
    PixelButton("Back", { if (!state.goBack()) onClose() }, Modifier.weight(1f), Pixel.InkSoft)
    PixelButton("Save recipe", { state.shown?.let(onSave) }, Modifier.weight(2f), accent, enabled = state.shown != null, main = true)
}
