package app.pokeplan.ui.pokemon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.pokeplan.app.GameStore
import app.pokeplan.core.pokemon.ItemCategory
import app.pokeplan.core.pokemon.ItemUse
import app.pokeplan.core.pokemon.ItemUseKind
import app.pokeplan.core.pokemon.ItemGuides
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.Nature
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.Stat
import app.pokeplan.core.pokemon.StatCalculator
import app.pokeplan.core.reward.Feature
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.titleCased

/** What the Bag can do with [id] at the player's rank: null when it has no key to press (a lure, or an item whose rank is not reached). */
internal fun bagAction(store: GameStore, id: String): String? {
    val guide = ItemGuides.of(id)
    val training = Items.category(id).let { it == ItemCategory.TRAINING || it == ItemCategory.TERA }
    return when (guide.kind) {
        ItemUseKind.USE -> "Use".takeIf { !training || store.sees(Feature.TRAINING_ITEMS) }
        ItemUseKind.FEED -> "Feed"
        ItemUseKind.HOLD -> "Give".takeIf { store.sees(Feature.HELD_ITEMS) }
        ItemUseKind.EVOLVE -> "Evolve".takeIf { store.sees(Feature.EVOLUTION) }
        ItemUseKind.FOCUS -> "Focus"
    }
}

/** Whether the Bag item [id] can be used on [p] right now, by the rule of its kind. */
internal fun fitsPokemon(store: GameStore, id: String, p: OwnedPokemon): Boolean = when (ItemGuides.of(id).kind) {
    ItemUseKind.USE -> bagAction(store, id) != null && store.canUse(id, p)
    ItemUseKind.FEED -> p.canFeed
    ItemUseKind.HOLD -> bagAction(store, id) != null && store.canHold(p.id, id)
    ItemUseKind.EVOLVE -> bagAction(store, id) != null && app.pokeplan.core.pokemon.EvolutionRules.spends(p, id)
    ItemUseKind.FOCUS -> false
}

internal fun needsChoice(id: String): Boolean = id == Items.BOTTLE_CAP || id == Items.NATURE_MINT

/** Feeds [count] Exp. Candies to [p] and offers Undo; returns how many were used (Exp. Candy undo is all-or-nothing, POKEMON_ECOSYSTEM 8.2). */
internal fun feedCandy(model: AppModel, p: OwnedPokemon, count: Int, say: Boolean = false): Int {
    val used = model.store.feedRareCandy(p.id, count)
    if (used > 0) {
        model.effect(Sfx.HEAL)
        val text = if (used == 1) "${p.nickname} ate an Exp. Candy" else "${p.nickname} ate $used Exp. Candies"
        model.offerUndo(text) { if (!model.store.undoFeed(p.id)) model.say("${p.nickname} has changed since, so that cannot be undone.") }
    }
    return used
}

/** Uses [id] on [p] and says so. */
internal fun useOn(model: AppModel, id: String, p: OwnedPokemon, use: ItemUse = ItemUse.Plain(id)): Boolean {
    val before = model.store.data.player.pokemon.firstOrNull { it.id == p.id }
    val ok = model.store.useItem(use, p.id)
    if (ok) {
        model.effect(Sfx.HEAL)
        if (before != null) model.offerUndo("${Items.name(id)} used on ${p.nickname}") { if (!model.store.undoItemUse(use.itemId, before)) model.say("${p.nickname} has changed since, so that cannot be undone.") }
        else model.say("${Items.name(id)} used on ${p.nickname}")
    }
    return ok
}

/** The stat (Bottle Cap) or nature (Nature Mint) the player picks after choosing whom. */
@Composable
internal fun ItemChoice(model: AppModel, id: String, who: OwnedPokemon, used: (Boolean) -> Unit) {
    val soft = MaterialTheme.typography.bodyMedium
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (id == Items.BOTTLE_CAP) {
            Text("Which stat should ${who.nickname} max out?", style = soft, color = Pixel.InkSoft)
            PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Stat.entries.filter { who.ivs[it] < StatCalculator.MAX_IV }.forEach { st ->
                    PixelButton(st.label, { used(useOn(model, id, who, ItemUse.BottleCap(st))) }, color = Pixel.Tone, compact = true)
                }
            }
        } else {
            Text("Which nature for ${who.nickname}?", style = soft, color = Pixel.InkSoft)
            PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Nature.entries.filter { it != who.nature }.forEach { n ->
                    val detail = if (n.raised == null) "" else " (+${n.raised!!.label} -${n.lowered!!.label})"
                    PixelButton(n.titleCased + detail, { used(useOn(model, id, who, ItemUse.NatureMint(n))) }, color = Pixel.Tone, compact = true)
                }
            }
        }
    }
}
