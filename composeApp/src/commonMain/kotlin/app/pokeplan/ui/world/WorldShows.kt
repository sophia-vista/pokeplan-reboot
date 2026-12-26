package app.pokeplan.ui.world

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.theme.Pixel

@Composable
internal fun WorldHead(text: String) = Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)

@Composable
internal fun Soft(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)

@Composable
internal fun OwnedFace(p: OwnedPokemon) = Portrait(p.shownForm.id, p.isShiny, p.nickname, size = pagePortraitSize(), cosmetic = CosmeticForms.artKey(p))

@Composable
internal fun Theirs(species: Int) = Portrait(Dex.defaultForm(species).id, false, Dex.species(species).name, size = pagePortraitSize())

internal val PLACES = listOf("1st", "2nd", "3rd", "4th")
