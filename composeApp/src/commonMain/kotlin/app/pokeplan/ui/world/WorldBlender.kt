package app.pokeplan.ui.world

import kotlinx.coroutines.delay
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Emotion
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.core.pokemon.CosmeticForms
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import app.pokeplan.app.world.worldContestBlend
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.Blender
import app.pokeplan.world.ContestKind
import app.pokeplan.world.Contests

private const val EATING_AFTER_MILLIS = 900L
private const val EATING_AFTER_JINGLE_MILLIS = 2_000L
private const val MACHINE_WIDTH = 240f
private const val MACHINE_HEIGHT = 160f
private const val HITS = Contests.BLOCK_BERRIES

private fun flavour(kind: ContestKind) = kind.flavor.replaceFirstChar { it.uppercase() }

@Composable
internal fun ConditionRow(model: AppModel, kind: ContestKind, p: OwnedPokemon, open: () -> Unit) {
    val condition = Contests.condition(model.data.world, kind, p.id)
    val full = condition >= Contests.CONDITION_MAX
    FactRow(
        "Condition $condition of ${Contests.CONDITION_MAX}", if (full) "As good as it gets" else "Make a ${flavour(kind)} Pokéblock",
        below = { ConditionBlocks(kind, condition) }, chevron = !full, open = if (full) null else open,
    )
}

@Composable
internal fun WorldBlenderView(model: AppModel, kind: ContestKind, p: OwnedPokemon, leave: () -> Unit) {
    var spinning by remember { mutableStateOf(false) }
    var made by remember { mutableStateOf<Int?>(null) }
    val berry = Items.berry(kind.flavor)
    val held = model.data.player.inventory[berry]
    val condition = Contests.condition(model.data.world, kind, p.id)
    fun finish(perfect: Boolean) {
        spinning = false
        if (model.store.worldContestBlend(kind, p.id, perfect)) {
            val gained = Contests.condition(model.data.world, kind, p.id) - condition
            made = gained
            model.effect(if (gained > 1) Sfx.LEVEL_UP else Sfx.ITEM_GET)
            model.haptic()
        }
    }
    WorldHead("${flavour(kind)} Pokéblock")
    val gained = made
    when {
        gained != null -> {
            LaunchedEffect(Unit) {
                delay(if (gained > 1) EATING_AFTER_JINGLE_MILLIS else EATING_AFTER_MILLIS)
                model.effect(Sfx.EATING)
            }
            HallStage(kind, 176.dp) {
                AnimatedSprite(
                    p.shownForm.id, p.isShiny, p.nickname, Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.S), size = 144.dp,
                    action = SpriteAction.EAT, cosmetic = CosmeticForms.artKey(p),
                )
                ContestArt("pokeblock-${kind.flavor}", Modifier.align(Alignment.TopEnd).padding(Spacing.M).size(Spacing.Target))
                Portrait(p.shownForm.id, p.isShiny, p.nickname, Modifier.align(Alignment.TopStart).padding(Spacing.M), Emotion.JOYOUS, 72.dp, cosmetic = CosmeticForms.artKey(p))
            }
            Text(if (gained > 1) "A perfect blend!" else "A good blend.", style = MaterialTheme.typography.bodyLarge)
            ConditionBlocks(kind, condition)
            PixelButton("Done", leave, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
        }
        spinning -> Machine(model, kind, ::finish)
        else -> {
            Blades(0f)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                repeat(held.coerceAtMost(Contests.BLOCK_BERRIES)) { ItemIcon(berry, size = 48.dp, description = null) }
                Text("$held held, ${Contests.BLOCK_BERRIES} needed", style = MaterialTheme.typography.bodyLarge)
            }
            if (held < Contests.BLOCK_BERRIES) Soft("Teams bring berries home.")
            else {
                val still = model.stillMotion()
                if (!still) {
                    PixelButton("Blend it yourself for 2", { spinning = true }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
                }
                PixelButton("Let it blend for 1", { finish(false) }, Modifier.fillMaxWidth(), if (still) Module.WORLD.look.accent else Pixel.InkSoft)
            }
        }
    }
}

@Composable
private fun Machine(model: AppModel, kind: ContestKind, finish: (Boolean) -> Unit) {
    var elapsed by remember { mutableStateOf(0L) }
    var hits by remember { mutableStateOf(0) }
    var counted by remember { mutableStateOf(-1L) }
    LaunchedEffect(Unit) {
        var start = -1L
        while (true) withFrameMillis {
            if (start < 0) start = it
            elapsed = it - start
        }
    }
    fun tap() {
        val turn = elapsed / Blender.TURN_MILLIS
        if (turn == counted) return
        if (!Blender.hit(elapsed)) return finish(false)
        counted = turn
        hits++
        if (hits == HITS) return finish(true)
        model.effect(Sfx.GOOD_MARK)
        model.haptic()
    }
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(MACHINE_WIDTH / MACHINE_HEIGHT).clickable(role = Role.Button, onClickLabel = "Tap", onClick = ::tap)) {
        val px = maxWidth / MACHINE_WIDTH
        Wheel(px, Blender.angle(elapsed))
        ContestArt("blender-arrow", Modifier.offset(px * 149, px * 109).size(px * 32))
        repeat(HITS) { if (it < hits) ContestArt("pokeblock-${kind.flavor}", Modifier.offset(px * (18 + it * 14), px * 46).size(px * 12)) }
    }
    Text("Hit $hits of $HITS", style = MaterialTheme.typography.titleSmall)
    PixelButton("Tap", ::tap, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
}

@Composable
private fun Wheel(px: Dp, angle: Float) {
    ContestArt("blender", Modifier.fillMaxWidth().aspectRatio(MACHINE_WIDTH / MACHINE_HEIGHT))
    Box(Modifier.offset(px * 72, px * 32).size(px * 96).graphicsLayer { rotationZ = angle }) {
        ContestArt("blender-wheel", Modifier.size(px * 96))
    }
}

@Composable
private fun Blades(angle: Float) = BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(MACHINE_WIDTH / MACHINE_HEIGHT)) {
    Wheel(maxWidth / MACHINE_WIDTH, angle)
}
