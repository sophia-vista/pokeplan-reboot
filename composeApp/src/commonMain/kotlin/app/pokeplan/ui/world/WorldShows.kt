package app.pokeplan.ui.world

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.pokeplan.app.world.worldContestFinish
import app.pokeplan.app.world.worldContestStart
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.ContestKind
import app.pokeplan.world.ContestPrize
import app.pokeplan.world.ContestShow
import app.pokeplan.world.Contests

@Composable
internal fun WorldHead(text: String) = Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)

@Composable
internal fun Soft(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)

@Composable
internal fun OwnedFace(p: OwnedPokemon) = Portrait(p.shownForm.id, p.isShiny, p.nickname, size = pagePortraitSize(), cosmetic = CosmeticForms.artKey(p))

@Composable
internal fun Theirs(species: Int) = Portrait(Dex.defaultForm(species).id, false, Dex.species(species).name, size = pagePortraitSize())

private fun mascot(kind: ContestKind): Int = when (kind) {
    ContestKind.COOL -> 448
    ContestKind.BEAUTY -> 350
    ContestKind.CUTE -> 25
    ContestKind.SMART -> 65
    ContestKind.TOUGH -> 68
}

private fun candidates(model: AppModel) = model.data.player.pokemon.sortedByDescending { it.level }.take(20)

@Composable
internal fun WorldContestView(model: AppModel) {
    var kind by remember { mutableStateOf<ContestKind?>(null) }
    var entrant by remember { mutableStateOf<OwnedPokemon?>(null) }
    var show by remember { mutableStateOf<ContestShow?>(null) }
    var prize by remember { mutableStateOf<ContestPrize?>(null) }
    val open = kind
    val world = model.data.world
    if (open == null) {
        Column {
            WorldHead("Five contests")
            ContestKind.entries.forEach { k ->
                val best = Contests.rank(world, k)
                FactRow(k.label, if (best == 0) "No ribbon yet" else "Best ribbon: ${Contests.RANKS[best - 1]}", lead = { Theirs(mascot(k)) }, chevron = true, onClick = { kind = k })
            }
            Soft("You choose the move each turn. Every Pokémon earns its own ribbons.")
        }
        return
    }
    val p = entrant
    val playing = show
    if (p == null || playing == null) {
        UpTo { if (show != null) show = null else kind = null }
        Column {
            WorldHead("${open.label} contest")
            candidates(model).forEach { c ->
                val rank = Contests.rank(world, open, c.id).coerceAtMost(Contests.RANKS.lastIndex)
                val fits = c.activeMoves.count { it.type in open.types }
                FactRow(c.nickname, "${Contests.RANKS[rank]} rank, level ${c.level}, $fits ${if (fits == 1) "move suits" else "moves suit"}", lead = { OwnedFace(c) }, chevron = true, onClick = {
                    entrant = c
                    prize = null
                    show = model.store.worldContestStart(open, c.id)
                })
            }
        }
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
        OwnedFace(p)
        Column {
            Text(if (playing.over) "${p.nickname}, finished" else "${p.nickname}, turn ${playing.turns.size + 1} of ${Contests.TURNS}", style = MaterialTheme.typography.bodyLarge)
            Soft("${Contests.RANKS[playing.rank]} rank")
        }
    }
    val totals = playing.totals
    val order = totals.indices.sortedByDescending { totals[it] }
    Column {
        order.forEachIndexed { place, i ->
            val name = if (i == 0) p.nickname else Dex.species(playing.rivals[i - 1]).name
            FactRow(name, "♥ ${totals[i]}", value = if (playing.turns.isNotEmpty()) PLACES[place] else "")
        }
    }
    playing.turns.lastOrNull()?.let { t ->
        Soft("${t.move}: ${t.hearts.first()} ${if (t.hearts.first() == 1) "heart" else "hearts"}" + (if (t.combo) ", a combo" else "") + (if (t.jammed) ", jammed by a rival" else "") + ".")
    }
    if (playing.over) {
        val won = prize
        Text(
            when {
                won != null -> "${p.nickname} won the ${Contests.RANKS[playing.rank]} ribbon and ${won.poke} Poké" + if (won.candy) " and an Exp. Candy." else "."
                playing.won -> "${p.nickname} won."
                else -> "Not this time. Try another order of moves."
            },
            style = MaterialTheme.typography.bodyLarge,
        )
        PixelButton("Play again", { prize = null; show = model.store.worldContestStart(open, p.id) }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
        PixelButton("Done", { show = null }, Modifier.fillMaxWidth(), Pixel.InkSoft)
        return
    }
    WorldHead("Choose a move")
    fun choose(index: Int) {
        val next = Contests.play(playing, open, p, index)
        show = next
        model.effect(Sfx.CONFIRM)
        if (next.over) { prize = model.store.worldContestFinish(open, p.id, next); model.haptic() }
    }
    val moves = p.activeMoves
    if (moves.isEmpty()) PixelButton("Struggle", { choose(0) }, Modifier.fillMaxWidth(), Pixel.InkSoft)
    moves.forEachIndexed { i, move ->
        val hint = when {
            Contests.repeats(playing, move) -> "used last turn, 2 fewer"
            Contests.combo(playing, open, move) -> "combo +1"
            Contests.steady(move) -> "safe from a jam"
            Contests.fits(open, move) -> "suits the contest"
            else -> ""
        }
        val good = Contests.combo(playing, open, move) && !Contests.repeats(playing, move)
        PixelButton(if (hint.isEmpty()) move.name else "${move.name}, $hint", { choose(i) }, Modifier.fillMaxWidth(), if (good) Module.WORLD.look.accent else Pixel.InkSoft, main = good)
    }
}

internal val PLACES = listOf("1st", "2nd", "3rd", "4th")
