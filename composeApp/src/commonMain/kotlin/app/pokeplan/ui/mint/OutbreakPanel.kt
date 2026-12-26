package app.pokeplan.ui.mint

import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.heal.OpenSection
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.pokeplan.core.pokemon.ApricornBall
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.core.life.LifeModule
import app.pokeplan.ui.pokemon.accent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.app.claimOutbreak

@Composable
internal fun OutbreakPanel(model: AppModel, module: LifeModule) {
    model.data.outbreaks.filter { it.module == module }.forEach { outbreak -> app.pokeplan.ui.pokemon.FoundRow(model, outbreak.id, "Outbreak: choose one") }
}

@Composable
internal fun OutbreakChoice(model: AppModel, outbreak: app.pokeplan.core.reward.Outbreak) {
    if (outbreak.shinyRolls > 1) Text("Shiny chance ×${outbreak.shinyRolls}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    val accent = outbreak.module?.accent ?: ModuleAccent.MINT.accent
    var ball by remember(outbreak.id) { mutableStateOf<ApricornBall?>(null) }
    app.pokeplan.ui.pokemon.BallPick(model, ball) { ball = it }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Top) {
        outbreak.options.forEach { option ->
            val species = Dex.species(option.speciesId)
            val form = Dex.form(option.formIdentifier)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                if (form != null) AnimatedSprite(form.id, false, species.name, size = Sizes.SpriteM, animate = !model.stillMotion(), ground = 4.dp)
                Text(species.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                PixelButton("Catch", {
                    if (model.store.claimOutbreak(outbreak.id, option.speciesId, ball) != null) { model.effect(Sfx.ITEM_GET); model.haptic() }
                }, Modifier.fillMaxWidth(), accent, compact = true)
            }
        }
    }
}
