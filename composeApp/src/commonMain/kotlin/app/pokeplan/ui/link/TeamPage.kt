package app.pokeplan.ui.link

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.pokeplan.app.Place
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.pokemon.TeamRules
import app.pokeplan.link.LinkRules
import app.pokeplan.link.Person
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Spacing

private const val TEAM_COLUMNS = 3
private const val PICK_PAGE = 20

internal fun personTeam(model: AppModel, personId: String): List<OwnedPokemon> = model.data.player.partyOf(PartyIds.person(personId))

@Composable
internal fun TeamStrip(team: List<OwnedPokemon>) {
    if (team.isEmpty()) return
    Row(Modifier.fillMaxWidth().padding(bottom = Spacing.S), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        team.forEach { Portrait(it.form.id, it.isShiny, it.nickname, size = 48.dp) }
    }
}

@Composable
internal fun PersonTeamPage(model: AppModel, p: Person, onAdd: () -> Unit) {
    LaunchedEffect(p.id) { model.link.settleTeams() }
    var chosen by remember(p.id) { mutableStateOf<String?>(null) }
    val accent = ModuleAccent.LINK.accent
    val team = personTeam(model, p.id)
    val who = LinkRules.displayName(p).substringBefore(' ')

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        (0 until OwnedPokemon.PARTY_SIZE).chunked(TEAM_COLUMNS).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                row.forEach { slot ->
                    val member = team.getOrNull(slot)
                    Column(
                        Modifier.weight(1f).heightIn(min = 112.dp).clip(PixelShape).background(Pixel.Panel).border(2.dp, if (member != null && member.id == chosen) accent else Pixel.Border, PixelShape)
                            .clickable(onClickLabel = if (member == null) "Add a Pokémon" else "Show options") { if (member == null) onAdd() else chosen = if (chosen == member.id) null else member.id }
                            .padding(Spacing.S),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        if (member == null) Text("Add", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        else {
                            Portrait(member.form.id, member.isShiny, member.nickname, size = 64.dp)
                            Text(member.nickname, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Lv. ${member.level}", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                        }
                    }
                }
                repeat(TEAM_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    team.firstOrNull { it.id == chosen }?.let { member ->
        PixelButton("Send ${member.nickname} to the PC", { if (model.store.sendToPc(member.id)) { model.effect(Sfx.MOVE_DROP); chosen = null } }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
    Text("They grow a little each day, and more with every memory you keep with $who. Nothing is lost if you do not.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    val growth = model.data.teamGrowth[p.id]
    if (team.isNotEmpty() && growth != null) {
        val week = TeamRules.thisWeek(growth, model.store.today.toEpochDays().toLong())
        Column(Modifier.fillMaxWidth()) {
            Heading("This week")
            LinkLine("Experience", "${week.earned} of ${TeamRules.WEEKLY_CAP_XP} each")
            LinkLine("From memories and milestones", "${week.fromEvents}")
        }
    }
}

private fun LinkRules_firstName(p: Person): String = app.pokeplan.link.LinkRules.displayName(p).substringBefore(' ')

@Composable
internal fun TeamPicker(model: AppModel, p: Person, onDone: () -> Unit) {
    var pages by remember(p.id) { mutableStateOf(1) }
    val free = model.data.player.pokemon.filter { model.store.placeOf(it.id) == Place.Pc }.sortedWith(compareByDescending<OwnedPokemon> { it.level }.thenBy { it.nickname.lowercase() })
    Column(Modifier.fillMaxWidth()) {
        Text(if (free.isEmpty()) "Your PC box is empty. A Pokémon is in one place at a time." else "From your PC box. A Pokémon is in one place at a time.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        val shown = free.take(pages * PICK_PAGE)
        shown.forEach { member ->
            RecordRow(
                member.nickname, "Lv. ${member.level}, in your PC box",
                lead = { Portrait(member.form.id, member.isShiny, member.nickname, size = 48.dp) },
                trail = { PixelButton("Add", { if (model.link.joinTeam(p.id, member.id)) { model.effect(Sfx.RECRUIT); onDone() } }, color = ModuleAccent.LINK.accent, compact = true) },
            )
            Rule()
        }
        ShowMore(free.size - shown.size) { pages++ }
    }
}
