package app.pokeplan.ui.world

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.TypePlate
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.quietClickable
import app.pokeplan.world.DeepDive
import app.pokeplan.world.DiveAsk
import app.pokeplan.world.DiveAskKind
import app.pokeplan.world.DiveDoor
import app.pokeplan.world.DiveEvents
import app.pokeplan.world.DiveKind
import app.pokeplan.world.DivePerk
import app.pokeplan.world.DivePerks
import app.pokeplan.world.DivePlan
import app.pokeplan.world.DivePrep
import app.pokeplan.world.DiveRun
import app.pokeplan.world.DiveStance
import app.pokeplan.world.DiveState
import app.pokeplan.world.DiveWay

private const val STAIRS_ICON = "pmd2-202"
private const val EVENT_ICON = "pmd2-206"
private const val PREPS_ACROSS = 3

@Composable
private fun DiveChoiceKey(title: String, does: String, more: String = "", warm: Boolean = false, icon: (@Composable () -> Unit)? = null, pick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = Spacing.Target).background(Pixel.Panel).border(Sizes.Line, Module.WORLD.look.accent)
            .quietClickable(onClick = pick).semantics(mergeDescendants = true) {}.padding(horizontal = Spacing.M, vertical = Spacing.S),
        horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { Box(Modifier.size(Sizes.IconL), contentAlignment = Alignment.Center) { it() } }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Pixel.Ink)
            Text(does, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            if (more.isNotEmpty()) Text(more, style = MaterialTheme.typography.bodyMedium, color = if (warm) Pixel.Warning else Pixel.InkSoft)
        }
    }
}

@Composable
internal fun DiveFace(species: Int) = AnimatedSprite(Dex.defaultForm(species).id, false, "", Modifier.requiredSize(Sizes.SpriteS), size = Sizes.SpriteS, ground = Spacing.S)

@Composable
private fun DiveThing(icon: String) = ItemIcon(icon, size = Sizes.Icon, description = null)

@Composable
internal fun DiveDoorIcon(state: DiveState, door: DiveDoor) = when (door) {
    DiveDoor.PLAIN -> DiveThing(STAIRS_ICON)
    DiveDoor.EVENT -> DiveThing(EVENT_ICON)
    DiveDoor.VAULT -> DiveThing(CHEST_BOX)
    DiveDoor.SHOP -> DiveFace(DeepDive.KECLEON)
    DiveDoor.HOUSE -> DiveFace(DiveRun.places[DiveRun.place(state.seed, state.floor + 1, state.after)].foes.first())
    DiveDoor.BOSS -> DiveFace(DiveRun.places[DiveRun.place(state.seed, state.floor + 1, state.after)].boss)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiveCarried(state: DiveState) {
    val held = DivePerks.held(state)
    Text("You carry ${held.size} of ${DivePerks.KINDS}", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        held.forEach { perk ->
            Text(
                "${perk.title} ${DivePerks.rank(state, perk)}", Modifier.background(Pixel.Panel).border(Sizes.Line, Pixel.Border).padding(horizontal = Spacing.S, vertical = Spacing.XS),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
internal fun DivePerkList(state: DiveState, close: () -> Unit) {
    val held = DivePerks.held(state)
    Text("Your upgrades, ${held.size} of ${DivePerks.KINDS}", style = MaterialTheme.typography.titleMedium)
    if (held.isEmpty()) Text("None yet.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    held.forEach { perk ->
        val rank = DivePerks.rank(state, perk)
        Text("${perk.title} $rank: ${DivePerks.says(perk, rank)}", style = MaterialTheme.typography.bodyMedium)
    }
    PixelButton("Close", close, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
}

@Composable
internal fun DivePerkPick(state: DiveState, says: String, pick: (DivePerk) -> Unit) {
    DiveSays(says, true)
    DivePerks.choices(state).forEach { perk ->
        val rank = DivePerks.rank(state, perk)
        val partner = DivePerks.partner(state, perk)
        val more = if (rank > 0) "You have ${perk.title} $rank" else partner?.let { "Goes with your $it" }.orEmpty()
        DiveChoiceKey(if (rank > 0) "${perk.title} ${rank + 1}" else perk.title, DivePerks.says(perk, rank + 1), more, warm = rank == 0) { pick(perk) }
    }
    DiveCarried(state)
}

@Composable
internal fun DiveAskPick(state: DiveState, ask: DiveAsk, choose: (Int) -> Unit) {
    DiveSays(ask.kind.title, true)
    val pictured = ask.kind == DiveAskKind.LOW || ask.kind == DiveAskKind.GUARD || ask.kind == DiveAskKind.SHOP
    DiveEvents.options(state).forEachIndexed { at, option ->
        val icon: @Composable () -> Unit = {
            val kind = option.kind
            if (kind != null) DiveThing(kind.icon) else if (option.species > 0) DiveFace(option.species) else DiveThing(STAIRS_ICON)
        }
        DiveChoiceKey(option.title, option.does, icon = icon.takeIf { pictured }) { choose(at) }
    }
}

@Composable
private fun DiveLeave(state: DiveState, leave: () -> Unit) =
    PixelButton("${if (DiveRun.won(state)) "Finish" else "Leave"} with ${state.treasure} treasure", leave, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)

@Composable
internal fun DiveWays(state: DiveState, ways: List<DiveWay>, says: String, enter: (DiveWay) -> Unit, leave: () -> Unit) {
    DiveSays(says, true)
    ways.forEach { way -> DiveChoiceKey(way.door.title, way.door.does, icon = { DiveDoorIcon(state, way.door) }) { enter(way) } }
    DiveLeave(state, leave)
}

@Composable
private fun DiveStances(state: DiveState, change: (DiveStance) -> Unit) {
    Text("How to fight: ${state.stance.does}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    PickKeys(DiveStance.entries, state.stance, { it.title }, across = if (wideText()) 1 else DiveStance.entries.size, pick = change)
}

@Composable
internal fun DiveBossPlan(state: DiveState, change: (DiveStance) -> Unit, fight: (DivePrep) -> Unit, leave: () -> Unit) {
    val boss = DivePlan.boss(state)
    val name = Dex.species(boss).name
    var prep by remember(state.floor) { mutableStateOf(DivePrep.REST) }
    DiveSays("$name is on the next floor.", true)
    GamePanel(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = MaterialTheme.typography.titleSmall)
                    Dex.defaultForm(boss).types.forEach { TypePlate(it, width = Sizes.SpriteS) }
                }
                DivePlan.scout(state).forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
            }
            AnimatedSprite(Dex.defaultForm(boss).id, false, "", size = Sizes.SpriteM)
        }
    }
    DiveStances(state, change)
    Text("Before you go, pick one", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    EvenGrid(DivePrep.entries.size, if (wideText()) 1 else PREPS_ACROSS) { at, modifier ->
        val one = DivePrep.entries[at]
        Column(
            modifier.heightIn(min = Spacing.Target).pickFrame(one == prep).quietClickable { prep = one }.semantics(mergeDescendants = true) { selected = one == prep }.padding(Spacing.S),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(one.title, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
            Text(one.does, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, textAlign = TextAlign.Center)
        }
    }
    PixelButton("Fight $name", { fight(prep) }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
    DiveLeave(state, leave)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DiveControls(
    state: DiveState, fast: Boolean, first: (Int) -> Unit, change: (DiveStance) -> Unit, use: (Int) -> Unit, list: () -> Unit, speed: () -> Unit,
) {
    val attacks = DeepDive.attacks(state)
    MoveKeys(attacks.size) { slot, modifier ->
        val attack = attacks[slot]
        val left = state.pp.getOrElse(slot) { 0 }
        val reaches = DeepDive.targets(state, slot).isNotEmpty()
        val chosen = state.first == attack.id
        MoveKey(
            attack.name, attack.type, modifier, uses = "$left", tag = attack.range.title, ready = left > 0 && reaches, mark = if (chosen) "First" else "",
            state = if (left == 0) "Used up" else if (reaches) "" else "No target", does = if (chosen) "Stop using ${attack.name} first" else "Use ${attack.name} first",
        ) { first(slot) }
    }
    DiveStances(state, change)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        state.bag.distinct().forEach { kind ->
            val held = state.bag.count { it == kind }
            DiveBagKey(kind.icon, held, if (kind == DiveKind.APPLE) "Eat an Apple, $held left" else "Throw a Pebble, $held left") { use(state.bag.indexOf(kind)) }
        }
        PixelButton("Upgrades", list, color = Pixel.InkSoft, compact = true)
        PixelButton("Speed ${if (fast) 2 else 1}x", speed, color = if (fast) Module.WORLD.look.accent else Pixel.InkSoft, compact = true)
    }
}
