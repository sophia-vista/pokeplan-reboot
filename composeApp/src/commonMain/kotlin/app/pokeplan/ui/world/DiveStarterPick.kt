package app.pokeplan.ui.world

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.TypePlate
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.DiveMoves

@Composable
internal fun DiveStarterPick(offer: List<Int>, place: String, onPick: (Int) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Who goes into $place?", style = MaterialTheme.typography.titleMedium)
        offer.forEach { species ->
            val form = Dex.defaultForm(species)
            val name = Dex.species(species).name
            Row(
                Modifier.fillMaxWidth().border(Sizes.Line, Module.WORLD.look.accent).background(Pixel.Panel)
                    .clickable(onClickLabel = "Take $name", role = Role.Button) { onPick(species) }.padding(Spacing.S),
                horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedSprite(form.id, false, name, size = Sizes.SpriteL)
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    Text(name, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) { form.types.forEach { TypePlate(it, width = Sizes.SpriteM) } }
                    Text(DiveMoves.known(species).mapNotNull { DiveMoves.attack(it)?.name }.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                }
            }
        }
        PixelButton("Back to camp", onBack, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
    }
}
