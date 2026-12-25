package app.pokeplan.ui.pokemon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.pokeplan.core.pokemon.Inventory
import app.pokeplan.core.pokemon.ItemCategory
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.Shop
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.app.martBuy

@Composable
internal fun MartView(model: AppModel) {
    listOf("Candies" to Shop.stock.filter { Items.category(it.first) == ItemCategory.CANDY }, "Berries" to Shop.stock.filter { Items.category(it.first) != ItemCategory.CANDY })
        .forEach { (title, offers) ->
            SectionLabel(title)
            TextBox {
                Column {
                    offers.forEachIndexed { index, (id, price) ->
                        if (index > 0) HorizontalDivider(color = Pixel.Border)
                        MartRow(model, id, price)
                    }
                }
            }
        }
}

@Composable
private fun MartRow(model: AppModel, id: String, price: Int) {
    val store = model.store
    val have = model.data.player.inventory[id]
    val room = (if (Items.category(id) == ItemCategory.CANDY) Inventory.MAX_CANDIES else Inventory.MAX_STACK) - have
    val afford = minOf(model.data.player.coins / price, room).coerceAtLeast(0)
    var picking by remember(id) { mutableStateOf(false) }
    var typed by remember(id) { mutableStateOf("1") }
    val shown = (typed.toIntOrNull() ?: 0).coerceIn(0, maxOf(1, afford))
    val buy = { n: Int ->
        val got = store.martBuy(id, n)
        if (got > 0) {
            model.effect(if (Items.category(id) == ItemCategory.CANDY) Sfx.CANDY else Sfx.CONFIRM)
            model.say("Bought $got ${Items.name(id)}")
        }
    }
    Column(Modifier.fillMaxWidth().padding(vertical = Spacing.S)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            ItemIcon(id, size = Sizes.IconL)
            Column(Modifier.weight(1f)) {
                Text(Items.name(id), style = MaterialTheme.typography.bodyLarge)
                Text("$price Poké, $have in the Bag", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            if (!picking) PixelButton("Buy", { picking = true; typed = "1" }, color = Pixel.Tone, compact = true, enabled = afford >= 1)
        }
        app.pokeplan.ui.theme.Reveal(picking) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelButton("-", { typed = "${shown - 1}" }, Modifier.semantics { contentDescription = "One fewer" }, color = Pixel.InkSoft, compact = true, enabled = shown > 1)
                app.pokeplan.ui.theme.DigitsField(typed, { typed = it.toIntOrNull()?.let { n -> "${n.coerceAtMost(maxOf(1, afford))}" } ?: it }, 7, Modifier.weight(1f).semantics { contentDescription = "Amount" })
                PixelButton("+", { typed = "${shown + 1}" }, Modifier.semantics { contentDescription = "One more" }, color = Pixel.InkSoft, compact = true, enabled = shown < afford)
                PixelButton("Max", { typed = "$afford" }, color = Pixel.InkSoft, compact = true, enabled = shown < afford)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelButton("Cancel", { picking = false }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                PixelButton("Buy $shown for ${shown * price}", { buy(shown); picking = false }, Modifier.weight(1f), Pixel.Tone, compact = true, enabled = afford >= 1 && shown >= 1, main = true)
            }
            }
        }
    }
}
