package app.pokeplan.ui.pokemon

import app.pokeplan.ui.screens.focusAction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.quietClickable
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
import app.pokeplan.app.PcPlace
import app.pokeplan.app.Places
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.EvolutionRules
import app.pokeplan.core.pokemon.ItemCategory
import app.pokeplan.core.pokemon.ItemGuides
import app.pokeplan.core.pokemon.ItemUseKind
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Place
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.ui.theme.ListRow
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BagView(model: AppModel, openPokemon: (String) -> Unit) {
    val store = model.store
    val player = model.data.player
    var open by remember { mutableStateOf<String?>(null) }
    var tab by rememberSaveable { mutableStateOf<String?>(null) }
    val items = player.inventory.counts.entries.filter { it.value > 0 }.sortedWith(compareBy({ Items.category(it.key)?.ordinal ?: 99 }, { it.key }))
    if (items.isEmpty()) {
        EmptyState("The bag is empty", icon = "seal-bag", sleeper = true, action = model.focusAction())
        return
    }
    val groups = items.groupBy { Items.category(it.key).bagLabel() }
    val current = tab?.takeIf { it in groups } ?: groups.keys.first()
    if (groups.size > 1) FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        groups.keys.forEach { label -> TabButton(label, label == current, { tab = label }) }
    }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (groups.size == 1) SectionLabel(current)
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                groups.getValue(current).forEach { (id, n) ->
                    Column(
                        Modifier.width(92.dp).heightIn(min = 112.dp).clip(PixelShape).background(Pixel.Shade.copy(alpha = 0.6f))
                            .quietClickable(onClickLabel = "Open ${Items.name(id)}") { open = id }
                            .semantics(mergeDescendants = true) { contentDescription = "${Items.name(id)}, $n" }
                            .padding(horizontal = Spacing.XS, vertical = Spacing.S),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ItemIcon(id, size = Sizes.IconL, description = null)
                        Text("x$n", style = MaterialTheme.typography.titleMedium)
                        Text(Items.name(id), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
    val id = open?.takeIf { player.inventory.has(it) } ?: return
    val action = bagAction(store, id)
    NavSheet(Items.name(id), { open = null }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            ItemIcon(id, size = Sizes.IconL, description = null)
            Text("x${player.inventory[id]}", style = MaterialTheme.typography.titleMedium)
        }
        Text(ItemGuides.of(id).how, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        if (ItemGuides.of(id).kind == ItemUseKind.FOCUS) PixelButton("Focus", { open = null; model.open(Place.FOCUS, true) }, Modifier.fillMaxWidth(), Pixel.Tone, compact = true)
        else if (action != null) WhomBox(model, id, openPokemon) { open = null }
    }
}

private const val SHOWN = 30
private const val SEARCH_FROM = 8

@Composable
internal fun WhomBox(model: AppModel, id: String, openPokemon: (String) -> Unit, close: () -> Unit) {
    val store = model.store
    val kind = ItemGuides.of(id).kind
    var picked by remember(id) { mutableStateOf<OwnedPokemon?>(null) }
    var search by remember(id) { mutableStateOf("") }
    var all by remember(id) { mutableStateOf(false) }
    val places = PcPlace.all(store.data)
    val who = picked
    if (who != null) {
        val fresh = model.data.player.pokemon.firstOrNull { it.id == who.id } ?: who
        ItemChoice(model, id, fresh) { ok -> picked = null; if (ok && !store.data.player.inventory.has(id)) close() }
        PixelButton("Back", { picked = null }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        return
    }

    val candidates = model.data.player.pokemon.filter { fitsPokemon(store, id, it) }.sortedWith(
        compareBy<OwnedPokemon>({ rank(it, places[it.id]) }, { places[it.id] != PcPlace.LEAD }, { -it.level }, { it.nickname }),
    )
    val soft = MaterialTheme.typography.bodyMedium
    if (candidates.isEmpty()) {
        Text(nobody(kind), style = soft, color = Pixel.InkSoft)
        return
    }
    val text = search.trim()
    val matches = if (text.isEmpty()) candidates else candidates.filter { text.lowercase() in it.nickname.lowercase() || text.lowercase() in it.species.name.lowercase() }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(heading(kind), style = soft, color = Pixel.InkSoft)
        if (candidates.size > SEARCH_FROM) PixelField(search, { search = it; all = false }, Modifier.fillMaxWidth(), singleLine = true, label = "Find a Pokémon")
        (if (all || text.isNotEmpty()) matches else matches.take(SHOWN)).forEach { p ->
            val lead = places[p.id] == PcPlace.LEAD
            val where = Places.short(store.data, p.id, lead) ?: "PC"
            ListRow(
                lead = { Sprite(p.form.id, p.isShiny, p.nickname, size = Sizes.SpriteS, cosmetic = CosmeticForms.artKey(p)) },
                trail = { Trail(model, id, kind, p) },
                onClick = {
                    when (kind) {
                        ItemUseKind.USE -> if (needsChoice(id)) picked = p else if (useOn(model, id, p) && !store.data.player.inventory.has(id)) close()
                        ItemUseKind.FEED -> feedCandy(model, p, 1)
                        ItemUseKind.HOLD -> if (store.holdItem(p.id, id)) { model.effect(Sfx.HEAL); model.say("${p.nickname} holds ${Items.name(id)}"); if (!store.data.player.inventory.has(id)) close() }
                        ItemUseKind.EVOLVE -> openPokemon(p.id)
                        ItemUseKind.FOCUS -> Unit
                    }
                },
                onClickLabel = "${bagAction(store, id)} ${Items.name(id)} on ${p.nickname}",
            ) {
                Column {
                    Text("${p.nickname}, Lv. ${p.level}", style = MaterialTheme.typography.bodyLarge)
                    val held = p.heldItem?.takeIf { kind == ItemUseKind.HOLD }?.let { "holds ${Items.name(it)}" }
                    Text(listOfNotNull(where, held).joinToString(", "), style = soft, color = Pixel.InkSoft)
                }
            }
        }
        if (!all && text.isEmpty() && matches.size > SHOWN) PixelButton("Show all ${matches.size}", { all = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        if (text.isNotEmpty() && matches.isEmpty()) Text("Nothing matches", style = soft, color = Pixel.InkSoft)
    }
}

@Composable
private fun Trail(model: AppModel, id: String, kind: ItemUseKind, p: OwnedPokemon) {
    if (kind != ItemUseKind.EVOLVE) return
    val ready = model.store.evolutionOptions(p.id).any { it.available && EvolutionRules.spends(it.evolution, id) }
    if (ready) Text("Ready", style = MaterialTheme.typography.titleMedium, color = Pixel.Green)
}

private fun rank(p: OwnedPokemon, place: PcPlace?): Int = when {
    p.inParty && p.partyId == PartyIds.PLAN -> 0
    p.inParty -> 1
    place == PcPlace.PC || place == null -> 3
    else -> 2
}

private fun heading(kind: ItemUseKind): String = when (kind) {
    ItemUseKind.USE -> "Use on:"
    ItemUseKind.FEED -> "Feed to:"
    ItemUseKind.HOLD -> "Give to hold:"
    ItemUseKind.EVOLVE -> "Can evolve with it:"
    ItemUseKind.FOCUS -> ""
}

private fun nobody(kind: ItemUseKind): String = when (kind) {
    ItemUseKind.EVOLVE -> "No Pokémon of yours evolves with it."
    ItemUseKind.FEED -> "Every Pokémon is at max level."
    else -> "None of your Pokémon can use it now."
}

private fun ItemCategory?.bagLabel(): String = when (this) {
    ItemCategory.CANDY -> "Candies"
    ItemCategory.VITAMIN -> "Vitamins"
    ItemCategory.TRAINING -> "Training"
    ItemCategory.EVOLUTION -> "Evolution items"
    ItemCategory.HELD -> "Held items"
    ItemCategory.BERRY -> "Berries"
    ItemCategory.LURE -> "Lures"
    ItemCategory.TERA -> "Tera Shards"
    ItemCategory.FORM -> "Forms"
    ItemCategory.KEY -> "Key items"
    null -> "Other"
}
