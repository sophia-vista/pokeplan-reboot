package app.pokeplan.ui.pokemon

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing

private val CardWidth = 168.dp
private val SpriteSize = 144.dp

/**
 * Home's party row: large sprites in a row you drag, with the last card running off the screen's edge so it reads as
 * more to the side (website-unslop checklist, owner 2 December 2026). It snaps card to card, a tap opens the Pokémon,
 * and TalkBack scrolls it like any list, so a drag is never the only way in (DESIGN_SYSTEM.md 9). [bleed] is the
 * page padding the row cancels to reach the screen edges.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomePartyCarousel(model: AppModel, bleed: Dp, onOpen: (String) -> Unit) {
    val player = model.data.player
    val members = player.party.sortedByDescending { it.id == player.planLead?.id }.take(PARTY_SIZE)
    if (members.size < 2) return
    val calm = model.data.settings.reduceMotion
    val state = rememberLazyListState()
    LazyRow(
        Modifier.bleedBy(bleed),
        state = state,
        flingBehavior = rememberSnapFlingBehavior(state),
        contentPadding = PaddingValues(horizontal = bleed),
        horizontalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        items(members, key = { it.id }) { p ->
            Column(
                Modifier.width(CardWidth)
                    .background(Pixel.Shade.copy(alpha = 0.6f), PixelShape)
                    .border(Sizes.Line, Pixel.Border, PixelShape)
                    .clickable(onClickLabel = "Open ${p.nickname}", role = Role.Button) { model.haptic(); onOpen(p.id) }
                    .padding(Spacing.M)
                    .semantics(mergeDescendants = true) { contentDescription = "${p.nickname}, level ${p.level}" },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                AnimatedSprite(p.form.id, p.isShiny, p.nickname, size = SpriteSize, animate = !calm, ground = 8.dp)
                Text(
                    p.nickname, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold), color = Pixel.Ink,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Widens a child past its parent's horizontal padding by [by] on each side, so it can run to the screen's edges. */
private fun Modifier.bleedBy(by: Dp): Modifier = layout { measurable, constraints ->
    val extra = by.roundToPx() * 2
    val placeable = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + extra, maxWidth = constraints.maxWidth + extra))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
}
