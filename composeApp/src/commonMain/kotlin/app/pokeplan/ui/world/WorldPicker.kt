package app.pokeplan.ui.world

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.Spacing

internal class PickSort(val label: String, val order: Comparator<OwnedPokemon>)

internal val byLevel = PickSort("Level", compareByDescending<OwnedPokemon> { it.level }.thenBy { it.nickname })
internal val byName = PickSort("Name", compareBy<OwnedPokemon> { it.nickname.lowercase() })

private const val PAGE = 20

@Composable
internal fun WorldPokemonPicker(pokemon: List<OwnedPokemon>, sorts: List<PickSort>, row: @Composable (OwnedPokemon) -> Unit) {
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(0) }
    var shown by remember { mutableStateOf(PAGE) }
    val wanted = query.trim().lowercase()
    val found = pokemon.filter { wanted.isEmpty() || wanted in it.nickname.lowercase() || wanted in it.species.name.lowercase() }
        .sortedWith(sorts[sort].order.then(byLevel.order))
    PixelField(query, { query = it.take(20); shown = PAGE }, Modifier.fillMaxWidth(), singleLine = true, placeholder = "Search Pokémon")
    PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        sorts.forEachIndexed { i, s ->
            PixelButton(s.label, { sort = i; shown = PAGE }, color = if (i == sort) app.pokeplan.ui.screens.Module.WORLD.look.accent else Pixel.InkSoft, compact = true)
        }
    }
    if (found.isEmpty()) Text("Nothing by that name", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    Column { found.take(shown).forEach { row(it) } }
    if (found.size > shown) PixelButton("Show ${minOf(PAGE, found.size - shown)} more", { shown += PAGE }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
}
