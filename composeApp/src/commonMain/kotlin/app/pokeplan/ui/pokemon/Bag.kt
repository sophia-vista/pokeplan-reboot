package app.pokeplan.ui.pokemon

import app.pokeplan.ui.screens.focusAction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clip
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.theme.focusRing
import app.pokeplan.app.evolutionOptions
import app.pokeplan.app.holdItem

@Composable
internal fun BagView(model: AppModel, openPokemon: (String) -> Unit) {
    val store = model.store
    val player = model.data.player
    var open by remember { mutableStateOf<String?>(null) }
    var tab by rememberSaveable { mutableStateOf<String?>(null) }
    val items = player.inventory.counts.entries.filter { it.value > 0 }.sortedWith(compareBy({ Items.category(it.key)?.ordinal ?: 99 }, { it.key }))
    if (items.isEmpty()) {
        ActiveLures(model, player.lures)
        EmptyState("The bag is empty", icon = "seal-bag", sleeper = true, action = model.focusAction())
        return
    }
    val groups = items.groupBy { Items.category(it.key) }
    val categories = groups.keys.toList()
    val current = categories.firstOrNull { it.bagLabel() == tab } ?: categories.first()
    if (categories.size > 1) BagTabs(categories, current, { groups.getValue(it).first().key }) { tab = it.bagLabel() }
    else SectionLabel(current.bagLabel())
    if (current == ItemCategory.LURE || current == categories.first()) ActiveLures(model, player.lures)
    TextBox {
        Column {
            groups.getValue(current).forEachIndexed { index, (id, n) ->
                val action = bagAction(store, id)
                val lure = ItemGuides.of(id).kind == ItemUseKind.LURE
                val press = { open = if (open == id) null else id }
                if (index > 0) HorizontalDivider(color = Pixel.Border)
                Column(Modifier.fillMaxWidth().padding(vertical = Spacing.S)) {
                    Row(
                        Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
                    ) {
                        ItemIcon(id, size = Sizes.IconL)
                        Text(Items.name(id), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        Text("x$n", style = MaterialTheme.typography.titleMedium)
                        if (action != null) PixelButton(if (open == id) "Close" else action, press, Modifier.semantics { contentDescription = (if (open == id) "Close " else "$action ") + Items.name(id) }, color = Pixel.InkSoft, compact = true)
                    }
                    if (action == null || open == id) Text(ItemGuides.of(id).how, Modifier.padding(start = Sizes.IconL + Spacing.M), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
                if (open == id) Column(Modifier.padding(bottom = Spacing.S)) {
                    if (lure) LureSetup(model, id) { open = null } else WhomBox(model, id, openPokemon) { open = null }
                }
            }
        }
    }
}

@Composable
private fun BagTabs(categories: List<ItemCategory?>, current: ItemCategory?, fallback: (ItemCategory?) -> String, select: (ItemCategory?) -> Unit) {
    val at = categories.indexOf(current)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        TabArrow("chevron-left", "Previous category", at > 0) { select(categories[at - 1]) }
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
            categories.forEach { category ->
                key(category) {
                    BagTab(category.bagLabel(), category.bagIcon() ?: fallback(category), category == current) { select(category) }
                }
            }
        }
        TabArrow("chevron-right", "Next category", at < categories.lastIndex) { select(categories[at + 1]) }
    }
}

@Composable
private fun BagTab(label: String, icon: String, chosen: Boolean, onClick: () -> Unit) {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(chosen) { if (chosen) requester.bringIntoView() }
    Column(
        Modifier.bringIntoViewRequester(requester).defaultMinSize(minWidth = Spacing.Target, minHeight = Spacing.Target)
            .focusRing(PixelShape)
            .quietClickable(onClickLabel = "Show $label", onClick = onClick)
            .semantics(mergeDescendants = true) { selected = chosen; role = Role.Tab }
            .padding(horizontal = Spacing.S, vertical = Spacing.XS),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.Tight),
    ) {
        ItemIcon(icon, size = Sizes.Icon, description = null)
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (chosen) Pixel.Ink else Pixel.InkSoft, maxLines = 1, softWrap = false)
        Box(Modifier.size(width = Sizes.IconS, height = Sizes.Frame).background(if (chosen) Pixel.Ink else Color.Transparent))
    }
}

@Composable
private fun TabArrow(glyph: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(Spacing.Target).focusRing(PixelShape).clip(PixelShape).background(Pixel.Ink.copy(alpha = 0.08f))
            .quietClickable(enabled = enabled, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Glyph(glyph, if (enabled) Pixel.Ink else Pixel.Border) }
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
                lead = { Sprite(p.shownForm.id, p.isShiny, p.nickname, size = Sizes.SpriteS, cosmetic = CosmeticForms.artKey(p)) },
                trail = { Trail(model, id, kind, p) },
                onClick = {
                    when (kind) {
                        ItemUseKind.USE -> if (needsChoice(id)) picked = p else if (useOn(model, id, p) && !store.data.player.inventory.has(id)) close()
                        ItemUseKind.FEED -> feedCandy(model, p, 1)
                        ItemUseKind.HOLD -> if (store.holdItem(p.id, id)) { model.effect(Sfx.HEAL); model.say("${p.nickname} holds ${Items.name(id)}"); if (!store.data.player.inventory.has(id)) close() }
                        ItemUseKind.EVOLVE -> openPokemon(p.id)
                        ItemUseKind.LURE -> Unit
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
    ItemUseKind.LURE -> ""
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
    ItemCategory.APRICORN -> "Apricorns and Balls"
    null -> "Other"
}

private fun ItemCategory?.bagIcon(): String? = when (this) {
    ItemCategory.CANDY -> Items.SUPER_CANDY
    ItemCategory.VITAMIN -> "protein"
    ItemCategory.TRAINING -> Items.BOTTLE_CAP
    ItemCategory.EVOLUTION -> Items.LINK_CORD
    ItemCategory.HELD -> Items.EVERSTONE
    ItemCategory.APRICORN -> "level-ball"
    else -> null
}
