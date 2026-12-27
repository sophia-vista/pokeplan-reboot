package app.pokeplan.ui.world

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
    Column {
        WorldHead("Beyond the ribbons")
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
    Column {
        WorldHead("Ribbon case")
        ContestKind.entries.forEach { k -> FactRow(k.label, below = { Ribbons(k, Contests.rank(world, k)) }) }
    }
    val holders = model.data.player.pokemon.map { p -> p to ContestKind.entries.filter { Contests.rank(world, it, p.id) > 0 } }
        .filter { it.second.isNotEmpty() }.sortedByDescending { (p, kinds) -> kinds.sumOf { Contests.rank(world, it, p.id) } }
    if (holders.isNotEmpty()) Column {
        WorldHead("Your Pokémon")
        holders.forEach { (p, kinds) ->
            FactRow(p.nickname, kinds.joinToString(", ") { "${it.label} ${Contests.RANKS[Contests.rank(world, it, p.id) - 1]}" }, lead = { OwnedFace(p) })
        }
    }
}

@Composable
internal fun WinnersHall(model: AppModel) {
    val wins = model.data.world.winners
    Column {
        WorldHead("Hall of winners")
        if (wins.isEmpty()) Soft("Your winners will hang here.")
        wins.forEach { win ->
            FactRow(win.name, winTitle(win), lead = { Portrait(win.form, win.shiny, win.name, size = pagePortraitSize()) })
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
    Soft("Three shows. Most hearts wins.")
    Contests.FESTIVAL_PRIZES.getOrNull(season - 1)?.let { Soft("A first win pays $it Poké.") }
    if (entrant == null) {
        Soft(kinds.joinToString(", then ") { it.label })
        WorldPokemonPicker(model.data.player.pokemon, listOf(byLevel, byName)) { p ->
            FactRow(p.nickname, "Level ${p.level}", lead = { OwnedFace(p) }, chevron = true, onClick = { entrantId = p.id })
        }
        return
    }
    UpTo { entrantId = null }
    FactRow(entrant.nickname, "Level ${entrant.level}", lead = { OwnedFace(entrant) })
    Column {
        WorldHead("The three shows")
        kinds.forEach { k ->
            val suits = Contests.suits(world, k, entrant)
            FactRow(
                k.label, "$suits ${if (suits == 1) "move suits" else "moves suit"}, condition ${Contests.condition(world, k, entrant.id)}",
                chevron = true, onClick = { editing = k },
            )
        }
    }
    if (world.contest != null) Soft("Starting ends your saved show.")
    PixelButton("Start the festival", { start(entrant) }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
}
