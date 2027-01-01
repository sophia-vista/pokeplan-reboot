package app.pokeplan.ui.care

import app.pokeplan.ui.screens.Rule
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing

private class Page(val speciesId: Int, val formIdentifier: String, val visitorId: String, val friend: Boolean)

@Composable
internal fun NotebookPage(model: AppModel) {
    val data = model.careData
    val visiting = data.visitors.map { Page(it.speciesId, it.formIdentifier, it.id, friend = false) }
    val friends = data.friends.map { Page(it.speciesId, it.formIdentifier, it.visitorId, friend = true) }
    val pages = (visiting + friends.asReversed()).distinctBy { it.speciesId }
    CareScroll {
        if (pages.isEmpty()) Text("Nobody has visited yet.", style = MaterialTheme.typography.bodyLarge)
        else app.pokeplan.ui.theme.GroupBox {
            pages.forEach { page ->
                val note = data.notebook[page.speciesId]
                val name = Dex.species(page.speciesId).name
                Column {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = Spacing.S).semantics(mergeDescendants = true) {},
                        horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Sprite(
                            Dex.form(page.formIdentifier)?.id ?: Dex.defaultForm(page.speciesId).id, false, name,
                            size = Sizes.SpriteS, cosmetic = CosmeticForms.visitorArtKey(page.speciesId, page.visitorId),
                        )
                        Column {
                            PixelTitle(name)
                            listOf(
                                if (page.friend) "Friend" else "Visiting",
                                "Likes: ${note?.likes?.label()?.lowercase() ?: "?"}",
                                "Pet spot: ${note?.spot?.label() ?: "?"}",
                                "Berry: ${note?.berry?.let { Items.name(it) } ?: "?"}",
                            ).forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
                        }
                    }
                    Rule()
                }
            }
        }
    }
}
