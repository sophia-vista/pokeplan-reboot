package app.pokeplan.ui.world

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import app.pokeplan.app.world.maisonPrize
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormInfo
import app.pokeplan.core.pokemon.Items
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.battle.moveEffect
import app.pokeplan.ui.battle.signatureMove
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.world.DuelAction
import app.pokeplan.world.Maison
import app.pokeplan.world.MaisonChallenge
import app.pokeplan.world.MaisonDuel
import app.pokeplan.world.MaisonLine
import app.pokeplan.world.MaisonState
import app.pokeplan.world.MaisonTeams

private const val STAGE_WIDE = 160
private const val STAGE_HIGH = 144
private const val STAGE_BOX = 64
private const val FOE_TOP = 37
private const val MINE_TOP = 80

@Composable
private fun pixels(count: Int) = with(LocalDensity.current) { count.toDp() }

@Composable
private fun Team(forms: List<FormInfo>, still: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        forms.forEach { AnimatedSprite(it.id, false, Dex.species(it.speciesId).name, size = Sizes.SpriteL, animate = !still, ground = pixels(0)) }
    }
}

@Composable
internal fun OfferPage(state: MaisonState, model: AppModel, now: Long, onChallenge: (Boolean) -> Unit) {
    val challenger = MaisonChallenge.next(state)
    val prize = remember(state.duelWins) { model.store.maisonPrize(state) }
    val still = model.stillMotion()
    val team = MaisonTeams.filled(state, MaisonLine.SINGLES)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.L, vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        MaisonPanel(Modifier.fillMaxWidth(), edge = Pixel.Gold) {
            Text("${challenger.label} waits", style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
            Team(MaisonChallenge.species(challenger), still)
            Text(challenger.habit.line, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        MaisonPanel(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                ItemIcon(prize, size = Sizes.IconL, description = null)
                Text("Prize: ${Items.name(prize)}", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
            }
            MaisonChallenge.recruit(state, challenger)?.let { Text("First win: ${Dex.species(it).name} joins you", style = MaterialTheme.typography.bodyMedium, color = Pixel.Green) }
            val wait = ((state.passAt + MaisonChallenge.PASS_MILLIS - now + 3_599_999) / 3_600_000).coerceAtLeast(1)
            Text("${state.passes} of ${MaisonChallenge.PASSES} passes." + if (state.passes < MaisonChallenge.PASSES) " The next in $wait h." else "", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Text("Only a win uses a pass.", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        }
        Text("Your team, Singles", style = MaterialTheme.typography.titleSmall, color = Pixel.Ink)
        Team(team.map { it.info }, still)
        PixelButton("Challenge", { onChallenge(false) }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, enabled = state.passes > 0, main = true)
        PixelButton("Practice, no prize", { onChallenge(true) }, Modifier.fillMaxWidth(), color = Pixel.InkSoft)
    }
}

@Composable
private fun Stage(duel: MaisonDuel, still: Boolean) {
    val room = maisonPicture("stage")
    val mine = MaisonChallenge.form(duel, duel.active)
    val foe = MaisonChallenge.foeForm(duel)
    val effect by produceState<app.pokeplan.ui.battle.MoveEffect?>(null, mine.speciesId) { value = moveEffect(signatureMove(mine.speciesId)) }
    var millis by remember { mutableStateOf(-1) }
    LaunchedEffect(duel.turn, effect) {
        val playing = effect
        if (duel.turn == 0 || playing == null || still) return@LaunchedEffect
        val start = withFrameNanos { it }
        do { withFrameNanos { millis = ((it - start) / 1_000_000).toInt() } } while (millis < playing.millis)
        millis = -1
    }
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        val scale = (constraints.maxWidth / STAGE_WIDE).coerceAtLeast(1)
        Box(Modifier.size(pixels(STAGE_WIDE * scale), pixels(STAGE_HIGH * scale))) {
            Canvas(Modifier.fillMaxSize()) { room?.let { maisonBackdrop(it, STAGE_WIDE, STAGE_HIGH, scale) } }
            listOf(Triple(foe, FOE_TOP, SpriteAction.ATTACK), Triple(mine, MINE_TOP, SpriteAction.ATTACK_UP)).forEach { (form, top, action) ->
                Box(Modifier.offset(pixels((STAGE_WIDE - STAGE_BOX) / 2 * scale), pixels(top * scale))) {
                    AnimatedSprite(
                        form.id, false, Dex.species(form.speciesId).name, size = pixels(STAGE_BOX * scale), animate = !still, ground = pixels(0), fixedScale = scale,
                        action = if (duel.turn == 0) SpriteAction.IDLE else action, actionKey = duel.turn,
                    )
                }
            }
            Canvas(Modifier.fillMaxSize()) {
                val playing = effect
                if (playing != null && millis >= 0) moveEffect(playing, millis, size.width / 2, (FOE_TOP + STAGE_BOX / 2f) * scale, scale)
            }
        }
    }
}

@Composable
private fun Health(name: String, hp: Int, left: Int, of: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = Pixel.Ink)
        Text("$left of $of left", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
    }
    PixelBar(hp / MaisonChallenge.FULL.toFloat(), color = if (hp > MaisonChallenge.FULL / 3) Pixel.Green else Pixel.Warning)
}

@Composable
internal fun DuelPage(duel: MaisonDuel, still: Boolean, onAct: (DuelAction, Int) -> Unit, onDone: () -> Unit) {
    var choosing by remember(duel.turn) { mutableStateOf(false) }
    val mine = Dex.species(MaisonChallenge.form(duel, duel.active).speciesId).name
    val foe = Dex.species(MaisonChallenge.foeForm(duel).speciesId).name
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.L, vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Stage(duel, still)
        MaisonPanel(Modifier.fillMaxWidth()) {
            Health(foe, duel.foeHp[duel.foe], duel.foeHp.count { it > 0 }, duel.foeHp.size)
            Health(mine, duel.hp[duel.active], duel.hp.count { it > 0 }, duel.hp.size)
        }
        if (duel.told.isNotEmpty()) Text(duel.told.joinToString(" "), Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft, textAlign = TextAlign.Center)
        if (duel.over) {
            MaisonPanel(Modifier.fillMaxWidth(), edge = Pixel.Gold) {
                Text(if (duel.won) "You won!" else "${duel.challenger.label} won", style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
                Text(
                    when {
                        duel.won && !duel.practice -> "${Items.name(duel.prize)} is in your Bag."
                        duel.won -> "A practice win. No prize."
                        else -> "Nothing is lost. Your pass is kept."
                    },
                    style = MaterialTheme.typography.bodyMedium, color = if (duel.won && !duel.practice) Pixel.Green else Pixel.InkSoft,
                )
            }
            PixelButton("Back to the Maison", onDone, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
        } else {
            MaisonPanel(Modifier.fillMaxWidth(), edge = Pixel.Gold) {
                Text("$foe ${MaisonChallenge.tell(duel.shown)}", style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
            }
            if (choosing) {
                duel.team.indices.filter { MaisonChallenge.can(duel, DuelAction.SWITCH, it) }.forEach { at ->
                    PixelButton(Dex.species(MaisonChallenge.form(duel, at).speciesId).name, { onAct(DuelAction.SWITCH, at) }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent)
                }
                PixelButton("Stay", { choosing = false }, Modifier.fillMaxWidth(), color = Pixel.InkSoft)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelButton("Attack", { onAct(DuelAction.ATTACK, 0) }, Modifier.weight(1f), color = Module.WORLD.look.accent, main = true)
                    PixelButton("Guard", { onAct(DuelAction.GUARD, 0) }, Modifier.weight(1f), color = Module.WORLD.look.accent)
                    PixelButton("Switch", { choosing = true }, Modifier.weight(1f), color = Module.WORLD.look.accent, enabled = duel.hp.count { it > 0 } > 1)
                }
                if (duel.mega == null) {
                    val has = Maison.mega(duel.team[duel.active]) != null
                    PixelButton(if (has) "Mega Evolve, once" else "Power up, once", { onAct(DuelAction.MEGA, 0) }, Modifier.fillMaxWidth(), color = Pixel.Violet)
                }
                PixelButton("Give up", onDone, Modifier.fillMaxWidth(), color = Pixel.InkSoft)
            }
        }
    }
}
