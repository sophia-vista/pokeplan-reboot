package app.pokeplan.ui.world

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.DiveAsk
import app.pokeplan.world.DiveDoor
import app.pokeplan.world.DiveEvents
import app.pokeplan.world.DivePerk
import app.pokeplan.world.DivePerks
import app.pokeplan.world.DiveRun
import app.pokeplan.world.DiveState

@Composable
private fun DiveChoiceKey(title: String, does: String, pick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().heightIn(min = Spacing.Target).border(Sizes.Line, Module.WORLD.look.accent).background(Pixel.Panel)
            .clickable(role = Role.Button, onClick = pick).padding(horizontal = Spacing.S, vertical = Spacing.XS),
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(does, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
    }
}

@Composable
internal fun DivePerkList(state: DiveState, close: () -> Unit) {
    Text("Your upgrades", style = MaterialTheme.typography.titleMedium)
    val held = DivePerk.entries.filter { DivePerks.rank(state, it) > 0 }
    if (held.isEmpty()) Text("None yet.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    held.forEach { perk ->
        Text("${perk.title} ${DivePerks.rank(state, perk)}: ${perk.does}", style = MaterialTheme.typography.bodyMedium)
    }
    PixelButton("Close", close, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
}

@Composable
internal fun DivePerkPick(state: DiveState, pick: (DivePerk) -> Unit) {
    Text("Pick an upgrade", style = MaterialTheme.typography.titleMedium)
    DivePerks.choices(state).forEach { perk ->
        val rank = DivePerks.rank(state, perk)
        DiveChoiceKey(if (rank > 0) "${perk.title} ${rank + 1}" else perk.title, perk.does) { pick(perk) }
    }
}

@Composable
internal fun DiveAskPick(state: DiveState, ask: DiveAsk, choose: (Int) -> Unit) {
    Text(ask.kind.title, style = MaterialTheme.typography.titleMedium)
    DiveEvents.options(state).forEachIndexed { at, option -> DiveChoiceKey(option.title, option.does) { choose(at) } }
}

@Composable
internal fun DiveDoors(state: DiveState, enter: (DiveDoor) -> Unit, leave: () -> Unit, stay: () -> Unit) {
    val won = DiveRun.won(state)
    DiveRun.doors(state.seed, state.floor).forEach { door -> DiveChoiceKey(door.title, door.does) { enter(door) } }
    PixelButton("${if (won) "Finish" else "Leave"} with ${state.treasure} treasure", leave, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
    PixelButton("Stay on this floor", stay, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
}
