package app.pokeplan.ui.world

import app.pokeplan.ui.theme.GroupBox
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.Emotion
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.core.pokemon.CosmeticForms
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.RibbonIcon
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.ContestKind
import app.pokeplan.world.ContestWin
import app.pokeplan.world.Contests

internal enum class ContestPage { FESTIVAL, CASE, WINNERS }

internal fun ribbon(kind: ContestKind, rank: Int) = "${kind.name.lowercase()}-$rank"

internal fun winTitle(win: ContestWin): String =
    win.kind?.let { "${Contests.RANKS[win.rank]} ${it.label}" } ?: "Grand Festival, season ${win.season}"

@Composable
internal fun FestivalRows(model: AppModel, open: (ContestPage) -> Unit) {
    val world = model.data.world
    val ready = Contests.festivalOpen(world)
    val won = ContestKind.entries.sumOf { Contests.rank(world, it) }
    GroupBox {
        FactRow(
            "Grand Festival", if (ready) "Season ${Contests.season(world)}" else "Master in ${Contests.mastered(world)} of ${Contests.FESTIVAL_OPENS} contests",
            chevron = ready, onClick = if (ready) ({ open(ContestPage.FESTIVAL) }) else null,
        )
        FactRow("Ribbon case", "$won of ${ContestKind.entries.size * Contests.RANKS.size} ribbons", chevron = true, onClick = { open(ContestPage.CASE) })
        FactRow("Hall of winners", if (world.winners.isEmpty()) "No wins yet" else "Last: ${world.winners.first().name}", chevron = true, onClick = { open(ContestPage.WINNERS) })
    }
}

@Composable
private fun Ribbons(kind: ContestKind, best: Int) = Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
    Contests.RANKS.forEachIndexed { i, rank ->
        RibbonIcon(ribbon(kind, i + 1), "$rank ${kind.label}" + if (i < best) "" else ", not won", earned = i < best)
    }
}

@Composable
internal fun RibbonCase(model: AppModel) {
    val world = model.data.world
    WorldHead("Ribbon case")
    ContestKind.entries.forEach { k ->
        HallStage(k, 128.dp) {
            Mascot(mascot(k), 80.dp, Modifier.align(Alignment.TopCenter))
            Box(Modifier.align(Alignment.BottomCenter).padding(Spacing.S).background(Pixel.Panel, PixelShape).padding(horizontal = Spacing.M, vertical = Spacing.XS)) {
                Ribbons(k, Contests.rank(world, k))
            }
        }
    }
    val holders = model.data.player.pokemon.map { p -> p to ContestKind.entries.filter { Contests.rank(world, it, p.id) > 0 } }
        .filter { it.second.isNotEmpty() }.sortedByDescending { (p, kinds) -> kinds.sumOf { Contests.rank(world, it, p.id) } }
    if (holders.isNotEmpty()) GroupBox("Your Pokémon") {
        holders.forEach { (p, kinds) ->
            FactRow(
                p.nickname, kinds.joinToString(", ") { "${it.label} ${Contests.RANKS[Contests.rank(world, it, p.id) - 1]}" },
                lead = { Portrait(p.shownForm.id, p.isShiny, p.nickname, emotion = Emotion.HAPPY, size = pagePortraitSize(), cosmetic = CosmeticForms.artKey(p)) },
                below = { Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) { kinds.forEach { RibbonIcon(ribbon(it, Contests.rank(world, it, p.id)), null) } } },
            )
        }
    }
}

@Composable
internal fun WinnersHall(model: AppModel) {
    val wins = model.data.world.winners
    WorldHead("Hall of winners")
    if (wins.isEmpty()) {
        HallStage(ContestKind.CUTE, 168.dp) { Mascot(mascot(ContestKind.CUTE), 128.dp, Modifier.align(Alignment.BottomCenter)) }
        Soft("Your winners will hang here.")
    }
    wins.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            pair.forEach { win ->
                Column(
                    Modifier.weight(1f).background(Pixel.Panel, PixelShape).padding(Spacing.S).semantics(mergeDescendants = true) {},
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Portrait(win.form, win.shiny, win.name, emotion = Emotion.JOYOUS, size = 112.dp)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                        win.kind?.let { RibbonIcon(ribbon(it, win.rank + 1), null, size = 32.dp) }
                        Text(win.name, style = MaterialTheme.typography.bodyLarge)
                    }
                    Text(winTitle(win), style = MaterialTheme.typography.labelSmall, color = Pixel.InkSoft, textAlign = TextAlign.Center)
                }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
internal fun FestivalEntry(model: AppModel, start: (OwnedPokemon) -> Unit) {
    var entrantId by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<ContestKind?>(null) }
    val world = model.data.world
    val season = Contests.season(world)
    val kinds = Contests.festivalKinds(season)
    val entrant = model.data.player.pokemon.firstOrNull { it.id == entrantId }
    val kind = editing
    if (entrant != null && kind != null) {
        UpTo { editing = null }
        Backstage(model, kind, entrant, null)
        return
    }
    WorldHead("Grand Festival, season $season")
    HallStage(kinds.first(), 168.dp) {
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = Spacing.S), horizontalArrangement = Arrangement.SpaceEvenly) {
            if (entrant == null) kinds.forEach { Mascot(mascot(it), 104.dp) }
            else AnimatedSprite(entrant.shownForm.id, entrant.isShiny, entrant.nickname, size = 144.dp, action = SpriteAction.POSE, cosmetic = CosmeticForms.artKey(entrant))
        }
    }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Fact("${Contests.FESTIVAL_SHOWS}", "shows", Modifier.weight(1f))
        Fact("♥", "most wins", Modifier.weight(1f))
        val prize = Contests.FESTIVAL_PRIZES.getOrNull(season - 1)
        Fact(prize?.toString() ?: "Title", if (prize != null) "Poké prize" else "for the record", Modifier.weight(1f))
    }
    if (entrant == null) {
        WorldHead(kinds.joinToString(", ") { it.label })
        val faces = remember(model.data.player.pokemon) { model.data.player.pokemon.sortedByDescending { it.level }.map { teamFace(it) } }
        TeamGrid(faces, one = true) { entrantId = it.id }
        return
    }
    UpTo { entrantId = null }
    WorldHead("${entrant.nickname}, level ${entrant.level}")
    kinds.forEach { k ->
        val suits = Contests.suits(world, k, entrant)
        HallCard(
            k, k.label, "$suits ${if (suits == 1) "move suits" else "moves suit"}", { editing = k },
            below = { ConditionBlocks(k, Contests.condition(world, k, entrant.id)) },
        )
    }
    if (Contests.running(world) != null) Soft("Starting ends your saved show.")
    PixelButton("Start the festival", { start(entrant) }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
}

@Composable
private fun Fact(value: String, label: String, modifier: Modifier) =
    Column(modifier.fillMaxHeight().background(Pixel.Panel, PixelShape).padding(Spacing.S).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, color = Module.WORLD.look.accent)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Pixel.InkSoft, textAlign = TextAlign.Center)
    }
