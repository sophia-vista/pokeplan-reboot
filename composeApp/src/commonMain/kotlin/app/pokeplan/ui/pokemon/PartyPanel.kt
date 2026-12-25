package app.pokeplan.ui.pokemon

import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.heal.OpenSection
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.PixelShape
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.pokeplan.core.pokemon.CareBucket
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.HealBucket
import app.pokeplan.core.pokemon.HealPerks
import app.pokeplan.core.pokemon.BaseBucket
import app.pokeplan.core.pokemon.BasePerks
import app.pokeplan.core.pokemon.LinkBucket
import app.pokeplan.core.pokemon.LinkPerks
import app.pokeplan.core.pokemon.MintBucket
import app.pokeplan.core.pokemon.MintPerks
import app.pokeplan.core.pokemon.CarePerks
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.pokemon.PerkBucket
import app.pokeplan.core.reward.Feature
import app.pokeplan.core.reward.TrainerRank
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.hasAction
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.pixelFont
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.long

private const val PARTY_SIZE = 6

private class PerkLine(val label: String, val percent: Double)

internal val PERKS_LOCKED = "Opens at rank ${TrainerRank.names[Feature.PERKS.step]}"

@Composable
fun PlanPartyPanel(model: AppModel, onOpen: (String) -> Unit) {
    val store = model.store
    val player = model.data.player
    val opened = store.sees(Feature.PERKS)
    val totals = store.perks
    PartyPanel(
        model, player.party, player.planLead?.id, perksTitle = "Party perks",
        perks = if (opened) PerkBucket.entries.filter { totals[it] > 0 }.map { PerkLine(it.label(), totals[it]) } else emptyList(),
        onOpen = onOpen,
    )
}

@Composable
fun CarePartyPanel(model: AppModel, onOpen: (String) -> Unit) {
    val player = model.data.player
    val party = player.partyOf(PartyIds.CARE)
    val opened = model.store.sees(Feature.PERKS)
    val totals = CarePerks.total(player.careLead, party, player.guardianOf(app.pokeplan.core.pokemon.PartyIds.CARE), player.buddy)
    PartyPanel(
        model, party, player.careLead?.id, perksTitle = "Care perks",
        perks = if (opened) CareBucket.entries.mapNotNull { b -> totals[b]?.takeIf { it > 0 }?.let { PerkLine(b.label, it) } } else emptyList(),
        onOpen = onOpen,
    )
}

@Composable
fun HealPartyPanel(model: AppModel, onOpen: (String) -> Unit) {
    val player = model.data.player
    val party = player.partyOf(PartyIds.HEAL)
    val opened = model.store.sees(Feature.PERKS)
    val totals = HealPerks.total(player.healLead, party, player.guardianOf(app.pokeplan.core.pokemon.PartyIds.HEAL), player.buddy)
    PartyPanel(
        model, party, player.healLead?.id, perksTitle = "Heal perks",
        perks = if (opened) HealBucket.entries.mapNotNull { b -> totals[b]?.takeIf { it > 0 }?.let { PerkLine(b.label, it) } } else emptyList(),
        onOpen = onOpen,
    )
}

@Composable
fun MintPartyPanel(model: AppModel, onOpen: (String) -> Unit) {
    val player = model.data.player
    val party = player.partyOf(PartyIds.MINT)
    val opened = model.store.sees(Feature.PERKS)
    val totals = MintPerks.total(player.mintLead, party, player.guardianOf(app.pokeplan.core.pokemon.PartyIds.MINT), player.buddy)
    PartyPanel(
        model, party, player.mintLead?.id, perksTitle = "Mint perks",
        perks = if (opened) MintBucket.entries.mapNotNull { b -> totals[b]?.takeIf { it > 0 }?.let { PerkLine(b.label, it) } } else emptyList(),
        onOpen = onOpen,
    )
}

private val COMPACT_SPRITE = 56.dp
private val PARTY_PIXEL_BOX = 56.dp
private const val PARTY_PIXELS = 32

@Composable
private fun PartyPanel(
    model: AppModel, members: List<OwnedPokemon>, leadId: String?,
    perksTitle: String, perks: List<PerkLine>, onOpen: (String) -> Unit,
) {
    val ordered = members.sortedByDescending { it.id == leadId }.take(PARTY_SIZE)
    var showPerks by remember { mutableStateOf(false) }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
                Text("Party", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
                Text(
                    ordered.firstOrNull { it.id == leadId }?.let { "Lead: ${it.nickname}, Lv. ${it.level}" } ?: "${ordered.size} of $PARTY_SIZE",
                    Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, textAlign = TextAlign.End,
                )
            }
            (0 until PARTY_SIZE).chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    row.forEach { i ->
                        val p = ordered.getOrNull(i)
                        val slot = Modifier.weight(1f).fillMaxHeight()
                        if (p == null) EmptySlot(slot, compact = true) else PartySlot(model, p, if (p.id == leadId) "Lead" else null, slot, onOpen, compact = true)
                    }
                }
            }
            if (perks.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = Spacing.Target).clickable(role = Role.Button, onClickLabel = if (showPerks) "Hide $perksTitle" else "Show $perksTitle") { showPerks = !showPerks },
                    horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (showPerks) perksTitle else "Perks: " + perks.joinToString(", ") { "${it.label} ${pct(it.percent)}" },
                        Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    app.pokeplan.ui.Glyph(if (showPerks) "chevron-up" else "chevron-down", Pixel.InkSoft)
                }
                app.pokeplan.ui.theme.Reveal(showPerks) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                        perks.forEach { line ->
                            Row {
                                Text(line.label, Modifier.weight(1f).alignByBaseline(), style = MaterialTheme.typography.bodyLarge)
                                Text(pct(line.percent), Modifier.alignByBaseline(), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Pixel.Green)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PartyGrid(model: AppModel, members: List<OwnedPokemon>, leadId: String?, lead: String, onOpen: (String) -> Unit, tapOpens: Boolean = false) {
    val ordered = members.sortedByDescending { it.id == leadId }.take(PARTY_SIZE)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        (0 until PARTY_SIZE).chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                row.forEach { i ->
                    val p = ordered.getOrNull(i)
                    val slot = Modifier.weight(1f).fillMaxHeight()
                    if (p == null) EmptySlot(slot) else PartySlot(model, p, if (p.id == leadId) lead else null, slot, onOpen, tapOpens)
                }
            }
        }
    }
}

private val slotShape = PixelShape

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PartySlot(model: AppModel, p: OwnedPokemon, role: String?, modifier: Modifier, onOpen: (String) -> Unit, tapOpens: Boolean = false, compact: Boolean = false) {
    val calm = model.stillMotion()
    var hops by remember(p.id) { mutableIntStateOf(0) }
    var action by remember(p.id) { mutableStateOf(SpriteAction.IDLE) }
    val lift = remember(p.id) { Animatable(0f) }
    LaunchedEffect(hops) {
        if (hops == 0 || calm || hasAction(p.form.id, p.isShiny, SpriteAction.HOP, cosmetic = CosmeticForms.artKey(p))) return@LaunchedEffect
        lift.animateTo(-10f, tween(110))
        lift.animateTo(0f, tween(150))
    }
    val leads = role != null
    val leadColor = app.pokeplan.ui.theme.LocalFrameTone.current?.band ?: Pixel.Blue
    Box(
        modifier
            .background(if (leads) leadColor.copy(alpha = 0.10f) else Pixel.Shade.copy(alpha = 0.6f), slotShape)
            .let { if (leads) it.border(Sizes.Line, leadColor, slotShape) else it }
            .clip(slotShape)
            .combinedClickable(
                role = Role.Button, onClickLabel = if (tapOpens) "Open ${p.nickname}" else "Hear ${p.nickname}", onLongClickLabel = if (tapOpens) "Hear ${p.nickname}" else "Open ${p.nickname}",
                onLongClick = { model.haptic(); if (tapOpens) hear(model, p, calm) { action = SpriteAction.HOP; hops++ } else onOpen(p.id) },
            ) {
                model.haptic()
                if (tapOpens) onOpen(p.id) else hear(model, p, calm) { action = SpriteAction.HOP; hops++ }
            }
            .padding(vertical = if (compact) Spacing.XS else Spacing.S, horizontal = Spacing.XS)
            .semantics(mergeDescendants = true) {
                contentDescription = listOfNotNull(role, p.nickname, "level ${p.level}", if (p.isShiny) "shiny" else null).joinToString(", ")
            },
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedSprite(
                p.form.id, p.isShiny, p.nickname, Modifier.offset { IntOffset(0, lift.value.dp.roundToPx()) },
                size = if (compact) COMPACT_SPRITE else Sizes.SpriteS, animate = !calm, ground = 4.dp,
                keepHead = true,
                fixedScale = with(androidx.compose.ui.platform.LocalDensity.current) { (PARTY_PIXEL_BOX.toPx() / PARTY_PIXELS).toInt().coerceAtLeast(1) },
                action = action, actionKey = hops, onActionDone = { action = SpriteAction.IDLE }, cosmetic = CosmeticForms.artKey(p),
            )
            if (!compact) Text(
                p.nickname, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            )
            if (compact) Unit
            else if (role != null) Text(role, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = leadColor)
            else Text(
                "Lv. ${p.level}" + if (p.isShiny) ", Shiny" else "", style = MaterialTheme.typography.labelMedium,
                color = Pixel.InkSoft,
            )
        }
    }
}

private inline fun hear(model: AppModel, p: OwnedPokemon, calm: Boolean, hop: () -> Unit) {
    model.cry(p)
    if (!calm) hop()
}

@Composable
private fun EmptySlot(modifier: Modifier, compact: Boolean = false) {
    Box(
        modifier.background(Pixel.Shade.copy(alpha = 0.3f), slotShape).semantics(mergeDescendants = true) { contentDescription = "Free place" },
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.padding(vertical = if (compact) Spacing.XS else Spacing.S).alpha(0f)) {
            Box(Modifier.size(if (compact) COMPACT_SPRITE else Sizes.SpriteS))
            if (!compact) {
                Text(" ", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                Text(" ", style = MaterialTheme.typography.labelMedium)
            }
        }
        ItemIcon("poke-ball", Modifier.alpha(0.22f), size = Sizes.Icon, description = null)
    }
}

@Composable
fun BasePartyPanel(model: AppModel, onOpen: (String) -> Unit) {
    val player = model.data.player
    val party = player.partyOf(PartyIds.BASE)
    val opened = model.store.sees(Feature.PERKS)
    val totals = BasePerks.total(player.baseLead, party, player.guardianOf(app.pokeplan.core.pokemon.PartyIds.BASE), player.buddy)
    PartyPanel(
        model, party, player.baseLead?.id, perksTitle = "Base perks",
        perks = if (opened) BaseBucket.entries.mapNotNull { b -> totals[b]?.takeIf { it > 0 }?.let { PerkLine(b.label, it) } } else emptyList(),
        onOpen = onOpen,
    )
}

@Composable
fun LinkPartyPanel(model: AppModel, onOpen: (String) -> Unit) {
    val player = model.data.player
    val party = player.partyOf(PartyIds.LINK)
    val opened = model.store.sees(Feature.PERKS)
    val totals = LinkPerks.total(player.linkLead, party, player.guardianOf(app.pokeplan.core.pokemon.PartyIds.LINK), player.buddy)
    PartyPanel(
        model, party, player.linkLead?.id, perksTitle = "Link perks",
        perks = if (opened) LinkBucket.entries.mapNotNull { b -> totals[b]?.takeIf { it > 0 }?.let { PerkLine(b.label, it) } } else emptyList(),
        onOpen = onOpen,
    )
}
