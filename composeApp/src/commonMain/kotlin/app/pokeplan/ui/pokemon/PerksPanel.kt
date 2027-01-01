package app.pokeplan.ui.pokemon

import androidx.compose.foundation.layout.padding
import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.app.canHold
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.core.pokemon.AbilityPerks
import app.pokeplan.core.pokemon.Guardians
import app.pokeplan.core.pokemon.HeldItems
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.CareBucket
import app.pokeplan.core.pokemon.HealBucket
import app.pokeplan.core.pokemon.HealPerks
import app.pokeplan.core.pokemon.BaseBucket
import app.pokeplan.core.pokemon.BasePerks
import app.pokeplan.core.pokemon.LinkBucket
import app.pokeplan.core.pokemon.LinkPerks
import app.pokeplan.core.pokemon.MintBucket
import app.pokeplan.core.pokemon.MintPerks
import app.pokeplan.core.pokemon.CarePerks
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.pokemon.PerkBucket
import app.pokeplan.core.pokemon.PerkCondition
import app.pokeplan.core.pokemon.PerkSource
import app.pokeplan.core.pokemon.Perks
import app.pokeplan.core.reward.Feature
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.theme.ListRow
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import kotlin.math.roundToInt
import app.pokeplan.app.holdItem
import app.pokeplan.app.perkSources
import app.pokeplan.app.takeItem

internal fun PerkBucket.label() = when (this) {
    PerkBucket.EGG_LUCK -> "Egg luck"
    PerkBucket.CANDY_YIELD -> "Candy yield"
    PerkBucket.SUPER_CANDY_CHANCE -> "Super Candy chance"
    PerkBucket.ITEM_FINDER -> "Item finder"
    PerkBucket.SHINY_HUNTER -> "Shiny hunter"
    PerkBucket.EGG_WARMTH -> "Egg warmth"
    PerkBucket.COINS -> "Poké"
}

private fun PerkBucket.effect() = when (this) {
    PerkBucket.EGG_LUCK -> "rarer eggs"
    PerkBucket.CANDY_YIELD -> "more Exp. Candies from tasks"
    PerkBucket.SUPER_CANDY_CHANCE -> "more Super Candies"
    PerkBucket.ITEM_FINDER -> "more item drops"
    PerkBucket.SHINY_HUNTER -> "better shiny odds"
    PerkBucket.EGG_WARMTH -> "a chance of 1 extra egg point from a task"
    PerkBucket.COINS -> "more Poké"
}

private fun PerkCondition.label(): String? = when (this) {
    PerkCondition.ALWAYS -> null
    PerkCondition.SHORT_SESSION -> "focus sessions of 5 to 20 minutes"
    PerkCondition.TOP_RANK_TASK -> "A-rank tasks"
}

private fun PerkSource.Kind.label() = when (this) {
    PerkSource.Kind.BUDDY_TYPE -> "buddy"
    PerkSource.Kind.ABILITY -> "ability"
    PerkSource.Kind.HELD_ITEM -> "held item"
    PerkSource.Kind.ASSIST -> "party assist"
    PerkSource.Kind.GUARDIAN -> "Guardian"
    PerkSource.Kind.GLOBAL_BUDDY -> "buddy assist"
}

internal fun pct(v: Double): String = if (v < 10) "+${(v * 10).roundToInt() / 10.0}%".replace(".0%", "%") else "+${v.roundToInt()}%"

@Composable
private fun PerkRow(label: String, value: Double, cap: Double) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(label, Modifier.weight(1.2f), style = MaterialTheme.typography.bodyMedium)
        Box(Modifier.weight(1f)) { PixelBar((value / cap).toFloat().coerceIn(0f, 1f), color = Pixel.Green, label = "$label ${pct(value)}") }
        Text(pct(value), Modifier.widthIn(min = 48.dp).heightIn(min = 24.dp), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
    }
}

@Composable
fun PartyPerksCard(model: AppModel) {
    val store = model.store
    val totals = store.perks
    val sources = store.perkSources
    val buddy = model.data.player.planLead
    var open by remember { mutableStateOf(false) }
    GroupBox("Party perks") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (!store.sees(Feature.PERKS)) {
                Text(PERKS_LOCKED, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                return@Column
            }
            if (buddy == null && sources.isEmpty()) {
                Text("Choose a buddy to get its perks.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                return@Column
            }
            PerkBucket.entries.filter { totals[it] > 0 }.forEach { b -> PerkRow(b.label(), totals[b], Perks.BUCKET_CAP + Guardians.BUCKET_CAP) }
            if (totals.keepsFailedEgg) Text("Magic Guard: once a week a failed session of 5 minutes or more still hatches its egg.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Green) // copy-ok: what the perk does
            PixelButton(if (open) "Hide where they come from" else "Where they come from", { open = !open }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            if (open) {
                val byBucket = sources.groupBy { it.bucket }
                PerkBucket.entries.forEach { bucket ->
                    val parts = byBucket[bucket] ?: return@forEach
                    Text("${bucket.label()}: ${bucket.effect()}", style = MaterialTheme.typography.bodyLarge)
                    parts.forEach { s ->
                        val whenText = s.condition.label()?.let { ", on $it" } ?: ""
                        Text("  ${pct(s.percent)} ${s.from} (${s.kind.label()}$whenText)", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    }
                }
            }
        }
    }
}

@Composable
fun CarePerksCard(model: AppModel) {
    val player = model.data.player
    val lead = player.careLead
    val party = player.partyOf(PartyIds.CARE)
    val totals = CarePerks.total(lead, party, model.data.player.guardianOf(app.pokeplan.core.pokemon.PartyIds.CARE), model.data.player.buddy)
    var open by remember { mutableStateOf(false) }
    GroupBox("Care perks") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (!model.store.sees(Feature.PERKS)) {
                Text(PERKS_LOCKED, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                return@Column
            }
            if (lead == null) {
                return@Column
            }
            val shown = CareBucket.entries.filter { (totals[it] ?: 0.0) > 0 }
            shown.forEach { b -> PerkRow(b.label, totals[b] ?: 0.0, Perks.BUCKET_CAP) }
            PixelButton(if (open) "Hide where they come from" else "Where they come from", { open = !open }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            if (open) {
                val assists = party.filter { it.id != lead.id }.take(5)
                CareBucket.entries.forEach { bucket ->
                    val parts = buildList {
                        CarePerks.typePerks(lead)[bucket]?.let { add("  ${pct(it)} ${lead.nickname} (lead)") }
                        assists.forEach { a -> CarePerks.typePerks(a)[bucket]?.let { add("  ${pct(it * Perks.ASSIST_SHARE)} ${a.nickname} (party assist)") } }
                    }
                    if (parts.isEmpty()) return@forEach
                    Text("${bucket.label}: ${bucket.effect}", style = MaterialTheme.typography.bodyLarge)
                    parts.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
                }
            }
        }
    }
}

@Composable
fun HealPerksCard(model: AppModel) {
    val player = model.data.player
    val lead = player.healLead
    val party = player.partyOf(PartyIds.HEAL)
    val totals = HealPerks.total(lead, party, model.data.player.guardianOf(app.pokeplan.core.pokemon.PartyIds.HEAL), model.data.player.buddy)
    GroupBox("Heal perks") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (!model.store.sees(Feature.PERKS)) {
                Text(PERKS_LOCKED, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                return@Column
            }
            if (lead == null) {
                return@Column
            }
            val shown = HealBucket.entries.filter { (totals[it] ?: 0.0) > 0 }
            shown.forEach { b -> PerkRow(b.label, totals[b] ?: 0.0, Perks.BUCKET_CAP) }
        }
    }
}

@Composable
fun MintPerksCard(model: AppModel) {
    val player = model.data.player
    val lead = player.mintLead
    val party = player.partyOf(PartyIds.MINT)
    val totals = MintPerks.total(lead, party, model.data.player.guardianOf(app.pokeplan.core.pokemon.PartyIds.MINT), model.data.player.buddy)
    GroupBox("Mint perks") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (!model.store.sees(Feature.PERKS)) {
                Text(PERKS_LOCKED, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                return@Column
            }
            if (lead == null) {
                return@Column
            }
            val shown = MintBucket.entries.filter { (totals[it] ?: 0.0) > 0 }
            shown.forEach { b -> PerkRow(b.label, totals[b] ?: 0.0, Perks.BUCKET_CAP) }
        }
    }
}

@Composable
fun BasePerksCard(model: AppModel) {
    val player = model.data.player
    val lead = player.baseLead
    val party = player.partyOf(PartyIds.BASE)
    val totals = BasePerks.total(lead, party, model.data.player.guardianOf(app.pokeplan.core.pokemon.PartyIds.BASE), model.data.player.buddy)
    GroupBox("Base perks") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (!model.store.sees(Feature.PERKS)) {
                Text(PERKS_LOCKED, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                return@Column
            }
            if (lead == null) {
                return@Column
            }
            val shown = BaseBucket.entries.filter { (totals[it] ?: 0.0) > 0 }
            shown.forEach { b -> PerkRow(b.label, totals[b] ?: 0.0, Perks.BUCKET_CAP) }
        }
    }
}

@Composable
fun LinkPerksCard(model: AppModel) {
    val player = model.data.player
    val lead = player.linkLead
    val party = player.partyOf(PartyIds.LINK)
    val totals = LinkPerks.total(lead, party, model.data.player.guardianOf(app.pokeplan.core.pokemon.PartyIds.LINK), model.data.player.buddy)
    GroupBox("Link perks") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (!model.store.sees(Feature.PERKS)) {
                Text(PERKS_LOCKED, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                return@Column
            }
            if (lead == null) {
                return@Column
            }
            val shown = LinkBucket.entries.filter { (totals[it] ?: 0.0) > 0 }
            shown.forEach { b -> PerkRow(b.label, totals[b] ?: 0.0, Perks.BUCKET_CAP) }
        }
    }
}

@Composable
internal fun PokemonPerks(p: OwnedPokemon, eggs: Boolean = true) {
    fun applies(bucket: PerkBucket) = eggs || bucket != PerkBucket.EGG_LUCK && bucket != PerkBucket.EGG_WARMTH
    val type = Perks.typePerks(p).filterKeys(::applies)
    val ability = AbilityPerks.table[p.ability]
    val own = buildList {
        type.forEach { (b, v) -> if (v > 0) add(b.label() to pct(v)) }
        ability?.bucket?.takeIf(::applies)?.let { if (ability.percent > 0) add("${it.label()}, ${p.ability}${ability.condition.label()?.let { c -> ", on $c" } ?: ""}" to pct(ability.percent)) }
        if (eggs && ability?.keepsFailedEgg == true) add("Magic Guard" to "Keeps a failed egg once a week")
        p.heldItem?.let { HeldItems.perks[it] }?.takeIf { applies(it.bucket) }?.let { if (it.percent > 0) add("${it.bucket.label()}, ${Items.name(p.heldItem!!)}" to pct(it.percent)) }
    }
    val assist = buildList { type.forEach { (b, v) -> if (v * Perks.ASSIST_SHARE > 0) add(b.label() to pct(v * Perks.ASSIST_SHARE)) } }
    @Composable
    fun PerkRows(rows: List<Pair<String, String>>) = rows.forEach { (name, value) ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Text(value, style = MaterialTheme.typography.bodyLarge)
        }
    }
    val held = p.heldItem
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (held != null) ItemIcon(held, size = Sizes.Icon) else ItemIcon("seal-bag", size = Sizes.Icon, description = null)
        Text(if (held != null) "Holding ${Items.name(held)}" else "Holds nothing", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    }
    if (own.isNotEmpty()) {
        GroupLabel("On its own")
        PerkRows(own)
    }
    if (assist.isNotEmpty()) {
        GroupLabel("In a party")
        PerkRows(assist)
    }
}

@Composable
internal fun HeldItemKeys(model: AppModel, p: OwnedPokemon, pick: () -> Unit) {
    val held = p.heldItem
    PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (held != null) {
            PixelButton("Take item", { if (!model.store.takeItem(p.id)) model.say("The Bag has no room for another ${Items.name(held)}.") }, color = Pixel.InkSoft, compact = true)
        }
        PixelButton(if (held == null) "Give item" else "Swap item", pick, color = Pixel.Tone, compact = true)
    }
}

@Composable
internal fun HeldItemPicker(model: AppModel, p: OwnedPokemon, done: () -> Unit) {
    val store = model.store
    val bag = model.data.player.inventory
    val held = p.heldItem
    val holdable = bag.counts.filter { it.value > 0 && store.canHold(p.id, it.key) }.keys.sorted()
    var failed by remember(bag, held) { mutableStateOf<String?>(null) }
    if (holdable.isEmpty()) {
        val message = if (held != null && bag.counts.any { (id, count) -> count > 0 && id != held && Items.holdable(id) }) {
            "Free Bag space for ${Items.name(held)}."
        } else if (held != null) "No other held items in the Bag." else "No held items in the Bag."
        Text(message, style = MaterialTheme.typography.bodyMedium)
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        items(holdable, key = { it }) { id ->
            val perk = HeldItems.perks[id]?.let { " (${pct(it.percent)} ${it.bucket.label()})" } ?: ""
            ListRow(lead = { ItemIcon(id, size = Sizes.Icon) }, onClick = { if (store.holdItem(p.id, id)) done() else failed = id }, onClickLabel = "Give ${Items.name(id)}") {
                Text("${Items.name(id)}$perk", style = MaterialTheme.typography.bodyMedium)
                if (failed == id) Text("Couldn’t give this item. Check the Bag.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
