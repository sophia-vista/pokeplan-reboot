package app.pokeplan.ui.screens

import androidx.compose.foundation.layout.padding
import app.pokeplan.ui.theme.GroupBox
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.pokeplan.app.special.SpecialFinds
import app.pokeplan.app.special.SpecialMeeting
import app.pokeplan.app.special.SpecialResult
import app.pokeplan.app.special.invitationChoices
import app.pokeplan.app.special.meetWaiting
import app.pokeplan.app.special.pickRuin
import app.pokeplan.app.special.settleSpecial
import app.pokeplan.app.special.useKeyItem
import app.pokeplan.app.special.visitInvitation
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.special.SpecialWay
import app.pokeplan.core.special.SpecialWays
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.theme.ListRow
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox

private fun name(speciesId: Int) = Dex.species(speciesId).name

private fun AppModel.told(result: SpecialResult?) {
    if (result == null) return
    val who = name(result.speciesId)
    say(
        when {
            result.joined == null -> "Met $who again. Not shiny."
            result.shiny -> "A shiny $who joined you."
            else -> "$who joined you."
        },
    )
}

@Composable
internal fun SpecialView(model: AppModel) {
    val store = model.store
    val data = model.data
    val state = data.special
    LaunchedEffect(Unit) { store.settleSpecial() }
    val offered = state.waiting.flatMap { it.speciesIds } + state.keys + state.roamer
    LaunchedEffect(offered) { store.markSeen(offered.filter { it != 0 }) }

    if (state.waiting.isNotEmpty()) {
        SectionLabel("Waiting for you")
        state.waiting.forEach { meeting -> key(meeting.id) { MeetingBox(model, meeting) } }
    }
    state.keys.forEach { speciesId ->
        val item = SpecialWays.keyItem(speciesId) ?: return@forEach
        key(item.id) {
            ListRow(
                lead = { ItemIcon(item.id, size = Sizes.SpriteS, description = null) },
                trail = { PixelButton("Use", { model.told(store.useKeyItem(speciesId)) }, compact = true) },
            ) {
                Text(item.name, style = MaterialTheme.typography.bodyLarge)
                Text("It leads to ${name(speciesId)}.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
    }
    val invitations = store.invitationChoices()
    if (invitations.isNotEmpty()) TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("An invitation from WORLD", style = MaterialTheme.typography.titleSmall)
            Text("Choose whom to visit.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Choices(invitations) { model.told(store.visitInvitation(it)) }
        }
    }
    if (!SpecialFinds.unlocked(data)) return
    val modules = SpecialFinds.modules(data)

    if (state.roamer != 0) {
        SectionLabel("Roaming")
        val where = LifeModule.of(state.roamerModule)?.label ?: "nowhere"
        val finds = state.progress[SpecialFinds.ROAM] ?: 0
        ListRow(lead = { Sprite(Dex.defaultForm(state.roamer).id, false, name(state.roamer), size = Sizes.SpriteS) }) {
            Text("${name(state.roamer)} is in $where", style = MaterialTheme.typography.bodyLarge)
            Text("Sightings ${state.sightings}/${SpecialWays.ROAM_SIGHTINGS}, finds $finds/${SpecialWays.ROAM_FINDS}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }

    SectionLabel("Sealed ruins")
    val ruin = SpecialWays.ruin(state.ruin)
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            val opened = SpecialFinds.sealsOpened(data)
            Text("${ruin.name}: $opened of ${SpecialWays.SEALS} seals open", style = MaterialTheme.typography.bodyLarge)
            PixelBar(opened.toFloat() / SpecialWays.SEALS, label = "$opened of ${SpecialWays.SEALS} seals open")
            SpecialWays.ruins.filter { it.id != ruin.id }.forEach { other ->
                PixelButton("Go to the ${other.name}", { store.pickRuin(other.id) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            }
        }
    }

    GroupBox("Counting") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Count("Ultra Wormhole", state.progress[SpecialFinds.WORMHOLE] ?: 0, SpecialWays.WORMHOLE_FINDS, "finds")
            Count("Past", state.progress[SpecialFinds.PAST] ?: 0, SpecialWays.PAST_POINTS, "memories")
            Count("Future", state.progress[SpecialFinds.FUTURE] ?: 0, SpecialWays.FUTURE_POINTS, "plans reached")
            Count("Mystery Gift", state.progress[SpecialFinds.GIFT] ?: 0, SpecialWays.GIFT_EVERY, "gifts")
            modules.forEach { module ->
                if (SpecialWays.keyItems.any { it.module == module && it.speciesId !in state.keys }) {
                    Count("Key item in ${module.label}", state.progress[SpecialFinds.key(module)] ?: 0, SpecialWays.KEY_ITEM_FINDS, "finds")
                }
                val species = SpecialWays.milestones[module] ?: return@forEach
                if (module.id in state.milestones) Count("${name(species)} again", state.progress[SpecialFinds.milestone(module)] ?: 0, SpecialWays.MILESTONE_FINDS, "finds")
                else Count(name(species), SpecialFinds.caughtShare(data, module), SpecialWays.MILESTONE_PERCENT, "percent of ${module.label} caught")
            }
        }
    }

    SectionLabel("Complete the set")
    SpecialWays.sets.forEach { set ->
        val met = set.members.count { (data.player.met[it] ?: 0) > 0 }
        ListRow(lead = { Sprite(Dex.defaultForm(set.speciesId).id, false, name(set.speciesId), size = Sizes.SpriteS, silhouette = if (set.speciesId in data.player.caught) null else Pixel.Shade) }) {
            Text(set.members.joinToString { name(it) }, style = MaterialTheme.typography.bodyLarge)
            Text("$met of ${set.members.size} met", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
    Text("More wait in WORLD.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
}

@Composable
private fun MeetingBox(model: AppModel, meeting: SpecialMeeting) {
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(meeting.way.label, style = MaterialTheme.typography.titleSmall)
            Text(
                if (meeting.speciesIds.size > 1) "Choose whom to meet." else "Tap to meet ${name(meeting.speciesIds.first())}.",
                style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
            )
            Choices(meeting.speciesIds) { model.told(model.store.meetWaiting(meeting.id, it)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Choices(speciesIds: List<Int>, choose: (Int) -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        speciesIds.forEach { id ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Sprite(Dex.defaultForm(id).id, false, name(id), size = Sizes.SpriteS)
                PixelButton(name(id), { choose(id) }, compact = true)
            }
        }
    }
}

@Composable
private fun Count(title: String, now: Int, needed: Int, unit: String) {
    val shown = now.coerceAtMost(needed)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Text("$title: $shown of $needed $unit", style = MaterialTheme.typography.bodyMedium)
        PixelBar(shown.toFloat() / needed, color = Pixel.Tone, label = "$title: $shown of $needed $unit")
    }
}
