package app.pokeplan.ui.screens

import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.FocusDirection
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.PixelShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.pokeplan.ui.rememberInForeground
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.reward.CandyType
import app.pokeplan.core.reward.Reward
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Emotion
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.describe
import app.pokeplan.ui.theme.GameBox
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.TextBox
import kotlinx.datetime.LocalDate
import app.pokeplan.ui.plan.clock
import app.pokeplan.ui.pokemon.label
import app.pokeplan.app.plan.restoreTask
import app.pokeplan.app.plan.undoCompletion

@Composable
fun SpeakerBox(model: AppModel, emotion: Emotion, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val buddy = model.data.player.buddy
    TextBox(modifier.fillMaxWidth()) {
        if (buddy == null) content()
        else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            Portrait(buddy.shownForm.id, buddy.isShiny, buddy.nickname, emotion = emotion, size = 64.dp, cosmetic = CosmeticForms.artKey(buddy))
            Box(Modifier.weight(1f)) { content() }
        }
    }
}

class UndoItem(val label: String, val undo: () -> Unit)

@Composable
fun UndoBar(model: AppModel, modifier: Modifier = Modifier) {
    val deleted = model.deletedTask
    val others = model.undoItems
    val offeredAt = remember { mutableMapOf<UndoItem, Long>() }
    others.forEach { item -> key(item) {
        offeredAt.getOrPut(item) { model.store.nowMillis }
        LaunchedEffect(item) {
            delay(UNDO_SHOWN_MILLIS)
            model.dropUndo(item)
        }
    } }
    var deletedAt by remember { mutableLongStateOf(model.store.nowMillis) }
    LaunchedEffect(deleted?.id) {
        if (deleted != null) {
            deletedAt = model.store.nowMillis
            delay(UNDO_SHOWN_MILLIS)
            model.deletedTask = null
        }
    }
    var now by remember { mutableLongStateOf(model.store.nowMillis) }
    val foreground = rememberInForeground()
    val anyRows = model.data.pending.isNotEmpty() || deleted != null || others.isNotEmpty()
    LaunchedEffect(anyRows, foreground) { while (anyRows && foreground) { now = model.store.nowMillis; delay(UNDO_TICK_MILLIS) } }
    fun left(untilMillis: Long) = ((untilMillis - now).toFloat() / UNDO_SHOWN_MILLIS).coerceIn(0f, 1f)
    val rows: List<Triple<String, () -> Unit, Float>> =
        model.data.pending.takeLast(2).map { p -> Triple("Done: ${p.done.title}", { model.store.undoCompletion(p.original.id); Unit }, left(p.finalAtMillis)) } +
            listOfNotNull(deleted?.let { t -> Triple("Deleted: ${t.title}", { model.store.restoreTask(t.id); model.deletedTask = null }, left(deletedAt + UNDO_SHOWN_MILLIS)) }) +
            others.map { o -> Triple(o.label, { o.undo(); model.dropUndo(o) }, left((offeredAt[o] ?: now) + UNDO_SHOWN_MILLIS)) }
    if (rows.isEmpty()) return
    Column(
        modifier.fillMaxWidth().padding(horizontal = Spacing.M, vertical = Spacing.S)
            .background(Pixel.Ink, PixelShape)
            .padding(horizontal = Spacing.L, vertical = Spacing.XS)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        rows.forEach { (label, undo, fraction) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = Pixel.OnInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
                PixelIconButton("undo", "Undo", undo, Pixel.Tone)
            }
            Box(Modifier.fillMaxWidth().height(Spacing.XS).background(Pixel.InkSoft.copy(alpha = 0.4f))) {
                Box(Modifier.fillMaxWidth(fraction).height(Spacing.XS).background(Pixel.Tone))
            }
        }
    }
}

private const val UNDO_SHOWN_MILLIS = 10_000L
private const val UNDO_TICK_MILLIS = 100L

internal val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

fun LocalDate.dayMonth(): String = app.pokeplan.ui.AppFormats.dayMonth(this)

fun LocalDate.short(): String = app.pokeplan.ui.AppFormats.dateShort(this)

fun LocalDate.long(): String = app.pokeplan.ui.AppFormats.date(this)

fun Reward.iconItem(): String? = when (this) {
    is Reward.Candies -> if (type == CandyType.SUPER) "super-candy" else "rare-candy"
    is Reward.Coins -> "amulet-coin"
    is Reward.Poke -> "heart-scale"
    is Reward.ItemDrop -> itemId
    is Reward.Evs -> "protein"
    is Reward.Friendship -> "friend-ball"
    is Reward.Hatched -> null
    is Reward.Exp -> "rare-candy"
    is Reward.Decoration -> null
}

@Composable
fun EmptyState(
    title: String, icon: String? = null, action: Pair<String, () -> Unit>? = null, sleeper: Boolean = false,
    addAbove: String? = null,
) {
    val focusManager = LocalFocusManager.current
    val action = action ?: addAbove?.let { it to { focusManager.moveFocus(FocusDirection.Up); Unit } }
    val buddy = if (sleeper) LocalBuddy.current else null
    TextBox {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            if (buddy != null) AnimatedSprite(buddy.shownForm.id, buddy.isShiny, "", size = Sizes.SpriteS, animate = !LocalReduceMotion.current, ground = 4.dp, action = SpriteAction.SLEEP, actionKey = 1, cosmetic = CosmeticForms.artKey(buddy))
            else if (icon != null) ItemIcon(icon, size = Sizes.IconL, description = null)
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (action != null) PixelButton(action.first, action.second, Modifier.padding(top = Spacing.XS), Pixel.Tone, compact = true)
            }
        }
    }
}
