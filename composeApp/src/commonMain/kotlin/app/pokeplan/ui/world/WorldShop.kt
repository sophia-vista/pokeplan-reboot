package app.pokeplan.ui.world

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.app.world.shopDay
import app.pokeplan.app.world.worldBuy
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.Items
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.KecleonShop
import app.pokeplan.world.PmdArt
import app.pokeplan.world.ShopOffer

internal enum class ShopTab(val label: String) { TODAY("Today"), MEGA("Mega Stones"), FORMS("Forms") }

/** What the one Kecleon shop shows: the counter open and the item tapped, shared by the grid and the Buy key at the foot. */
internal class ShopState {
    var tab by mutableStateOf(ShopTab.TODAY)
    var picked by mutableStateOf<String?>(null)
    var says by mutableStateOf(ShopLines.KECLEON_WELCOME)

    fun offers(day: Long): List<ShopOffer> = when (tab) {
        ShopTab.TODAY -> KecleonShop.shelf(day) + KecleonShop.fixed
        ShopTab.MEGA -> KecleonShop.megaStones
        ShopTab.FORMS -> KecleonShop.formItems
    }

    fun chosen(day: Long): ShopOffer? = offers(day).let { all -> all.firstOrNull { it.itemId == picked } ?: all.firstOrNull() }
}

/** WORLD.md, "Kecleon's is one shop": items as a grid; a tap shows what one does, with Buy at the foot. */
@Composable
internal fun KecleonPage(model: AppModel, state: ShopState) {
    val day = model.store.shopDay
    Box(Modifier.fillMaxWidth().height(96.dp).clipToBounds()) { SquarePicture(Modifier.fillMaxWidth().wrapContentHeight(unbounded = true).aspectRatio(4f / 3f)) }
    // The keeper's face and one line, smaller than a shop's speaking box so the goods show without scrolling.
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
        Portrait(Dex.defaultForm(Keepers.KECLEON).id, false, "Kecleon", size = 48.dp)
        Text(state.says, style = MaterialTheme.typography.bodyMedium)
    }
    PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        ShopTab.entries.forEach { t -> TabButton(t.label, state.tab == t, { state.tab = t; state.picked = null }) }
    }
    val offers = state.offers(day)
    val chosen = state.chosen(day)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth < 320.dp) 2 else 3
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            offers.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    row.forEach { o ->
                        val on = o.itemId == chosen?.itemId
                        Column(
                            Modifier.weight(1f).heightIn(min = 112.dp).background(Pixel.Panel).border(if (on) 3.dp else Sizes.Line, if (on) Module.WORLD.look.accent else Pixel.Border)
                                .selectable(selected = on, role = Role.RadioButton) { state.picked = o.itemId }.padding(Spacing.S),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS),
                        ) {
                            ItemIcon(PmdArt.town(o.itemId), size = Sizes.Icon, description = null)
                            Text(named(o), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                            Text("${o.price}", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    repeat(columns - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** The tapped item's one line and its Buy key, held at the foot of the shop. */
@Composable
internal fun KecleonFoot(model: AppModel, state: ShopState) {
    val o = state.chosen(model.store.shopDay) ?: return
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        HorizontalDivider(color = Pixel.Border)
        Text(named(o), style = MaterialTheme.typography.titleSmall)
        val about = ShopLines.itemText(Items.name(o.itemId))
        Text(listOfNotNull(about?.trimEnd('.'), "You have ${model.data.player.inventory[o.itemId]}").joinToString(". ") + ".", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        PixelButton("Buy for ${o.price}", {
            val bought = model.store.worldBuy(o.itemId)
            if (bought) model.effect(Sfx.CONFIRM)
            state.says = if (bought) ShopLines.KECLEON_BOUGHT else ShopLines.KECLEON_BROKE
        }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true, enabled = model.data.player.coins >= o.price)
    }
}

private fun named(o: ShopOffer) = (if (o.count > 1) "${o.count} " else "") + Items.name(o.itemId)
