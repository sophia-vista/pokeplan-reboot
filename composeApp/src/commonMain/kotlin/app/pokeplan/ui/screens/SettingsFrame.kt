package app.pokeplan.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.theme.LocalOpenSections
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.world.ShopVoice

private const val SETTINGS_LINE = "What shall we change?"

@Composable
internal fun SettingsFrame(model: AppModel, module: Module, content: @Composable () -> Unit) {
    val player = model.data.player
    val speaker = when (module) {
        Module.PLAN -> player.planLead
        Module.BASE -> player.baseLead
        Module.CARE -> player.careLead
        Module.HEAL -> player.healLead
        Module.MINT -> player.mintLead
        Module.LINK -> player.linkLead
        Module.WORLD -> null
    } ?: player.buddy
    if (speaker != null) ShopVoice(speaker.form.id, speaker.nickname, SETTINGS_LINE, shiny = speaker.isShiny)
    CompositionLocalProvider(LocalOpenSections provides true) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.L)) { content() }
    }
}
