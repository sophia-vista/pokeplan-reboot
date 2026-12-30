package app.pokeplan.ui.world

import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.pagePortraitSize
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
import app.pokeplan.app.world.Payment
import app.pokeplan.app.world.canBuy
import app.pokeplan.app.world.worldBuy
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.Items
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.app.world.worldSell
import app.pokeplan.world.KecleonShop
import app.pokeplan.world.BattleShop
import app.pokeplan.world.PmdArt
import app.pokeplan.world.ShopOffer

internal enum class ShopTab(val label: String, val payment: Payment = Payment.POKE) {
    TODAY("Today"), MEGA("Mega Stones"), FORMS("Forms"), SUPPLIES("Supplies"),
    BATTLE("Battle Shop", Payment.BP), PRIZES("Prizes", Payment.PRIZE)
}

internal class ShopState {
    var tab by mutableStateOf(ShopTab.TODAY)
    var picked by mutableStateOf<String?>(null)
    var says by mutableStateOf(ShopLines.KECLEON_WELCOME)

    fun offers(model: AppModel): List<ShopOffer> = when (tab) {
        ShopTab.TODAY -> KecleonShop.today(model.store.shopDay)
        ShopTab.MEGA -> KecleonShop.megaStones
        ShopTab.FORMS -> KecleonShop.formItems
        ShopTab.SUPPLIES -> KecleonShop.supplies
        ShopTab.BATTLE -> BattleShop.stock
        ShopTab.PRIZES -> BattleShop.choices(model.data.world)
    }

    fun chosen(offers: List<ShopOffer>) = offers.firstOrNull { it.itemId == picked } ?: offers.firstOrNull()

    fun price(o: ShopOffer): String = when (tab.payment) {
        Payment.POKE -> o.price.toString()
        Payment.BP -> "${o.price} BP"
        Payment.PRIZE -> "Free"
    }
}

@Composable
internal fun KecleonPage(model: AppModel, state: ShopState) {
    val held = app.pokeplan.world.Gathering.salvage.filterKeys { model.data.player.inventory[it] > 0 }
    held.forEach { (id, price) ->
        val n = model.data.player.inventory[id]
        FactRow("${Items.name(id)} x$n", "Kecleon buys these for $price each", lead = { ItemIcon(id, size = Sizes.Icon, description = null) },
            action = "Sell ${price * n}", onClick = { if (model.store.worldSell(id)) model.effect(Sfx.BOUGHT) })
    }
    Box(Modifier.fillMaxWidth().height(96.dp).clipToBounds()) { SquarePicture(Modifier.fillMaxSize()) }
    ShopVoice(Dex.defaultForm(Keepers.KECLEON).id, "Kecleon", state.says)
    val tabs = ShopTab.entries.filter { it != ShopTab.PRIZES || model.data.world.prizes.isNotEmpty() }
    app.pokeplan.ui.screens.PageTabs(tabs, state.tab, { it.label }) {
        state.tab = it
        state.picked = null
        state.says = when (it) {
            ShopTab.BATTLE -> "Shared BP from battles. Maison stays local."
            ShopTab.PRIZES -> "Claim one item for each prize."
            else -> ShopLines.KECLEON_WELCOME
        }
    }
    val offers = state.offers(model)
    val chosen = state.chosen(offers)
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
                            Text(state.price(o), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    repeat(columns - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
internal fun KecleonFoot(model: AppModel, state: ShopState) {
    val o = state.chosen(state.offers(model)) ?: return
    val payment = state.tab.payment
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Rule()
        Text(named(o), style = MaterialTheme.typography.titleSmall)
        val about = if (payment == Payment.PRIZE) {
            val prize = model.data.world.prizes.entries.firstOrNull { o.itemId in it.key.items }
            prize?.let { "${it.key.label} choices left: ${it.value}" }
        } else ShopLines.itemText(Items.name(o.itemId))
        Text(listOfNotNull(about?.trimEnd('.'), "You have ${model.data.player.inventory[o.itemId]}").joinToString(". ") + ".", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        val action = when {
            !BattleShop.unlocked(model.data.world, o.itemId) -> "Reach Dusty Bowl floor 9"
            model.data.player.inventory.addCapped(o.itemId, o.count).second > 0 -> "Bag full"
            payment == Payment.PRIZE -> "Claim"
            else -> "Buy for ${state.price(o)}"
        }
        PixelButton(action, {
            val bought = model.store.worldBuy(o.itemId, payment)
            if (bought) model.effect(Sfx.BOUGHT)
            if (bought && payment == Payment.PRIZE && model.store.data.world.prizes.isEmpty()) {
                state.tab = ShopTab.TODAY
                state.picked = null
            }
            state.says = if (bought) ShopLines.KECLEON_BOUGHT else ShopLines.KECLEON_BROKE
        }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true, enabled = model.data.canBuy(o, payment))
    }
}

private fun named(o: ShopOffer) = (if (o.count > 1) "${o.count} " else "") + Items.name(o.itemId)
