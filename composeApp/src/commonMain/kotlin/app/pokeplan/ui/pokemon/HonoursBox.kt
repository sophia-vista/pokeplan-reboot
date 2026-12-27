package app.pokeplan.ui.pokemon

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.pokeplan.app.world.worldPickTitle
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.RibbonIcon
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.world.FactRow
import app.pokeplan.world.ContestKind
import app.pokeplan.world.Contests
import app.pokeplan.world.Course
import app.pokeplan.world.Honours
import app.pokeplan.world.Pokeathlon

@Composable
private fun Head(text: String) = Text(text, Modifier.fillMaxWidth().semantics { heading() }, style = MaterialTheme.typography.titleSmall)

@Composable
internal fun HonoursBox(model: AppModel, p: OwnedPokemon) {
    val own = model.data.world.honours[p.id] ?: return
    var choosing by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        if (own.titles().isNotEmpty()) {
            Head("Title")
            FactRow(own.title.ifEmpty { "None" }, "Shown under its name", action = "Change", onClick = { choosing = true })
        }
        Head("Contest ribbons")
        ContestKind.entries.forEach { kind ->
            val won = own.ribbons[kind.name] ?: 0
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Contests.RANKS.forEachIndexed { i, rank ->
                    RibbonIcon("${kind.name.lowercase()}-${i + 1}", "${kind.label} $rank ribbon, ${if (i < won) "earned" else "not earned"}", earned = i < won)
                }
            }
        }
        Head("Pokéathlon")
        Column {
            Course.entries.forEach { c ->
                val medal = own.medals[c.name] ?: 0
                FactRow("${c.label} course", if (medal == 0) "No medal yet" else Pokeathlon.MEDALS[medal - 1])
            }
        }
        Head("Marks")
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Honours.TOWER_MARKS.forEachIndexed { i, floor ->
                RibbonIcon("tower-$floor", "Battle Tower floor $floor, ${if (i < own.towerMark) "earned" else "not earned"}", earned = i < own.towerMark)
            }
            RibbonIcon("explorer", "Explorer, ${if (own.explorer) "earned" else "not earned"}", earned = own.explorer)
            RibbonIcon("champion", "Ace Tournament, ${if (own.ace) "earned" else "not earned"}", earned = own.ace)
        }
        Text(
            "A full set adds 2% to its World power, 10% at most. " + if (own.sets == 0) "No set yet." else "${own.sets} ${if (own.sets == 1) "set" else "sets"}, ${(own.bonus * 100).toInt()}% now.",
            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
        )
    }
    if (choosing) NavSheet("Title", { choosing = false }) {
        (listOf("") + own.titles()).forEach { title ->
            PixelButton(title.ifEmpty { "None" }, { model.store.worldPickTitle(p.id, title); choosing = false }, Modifier.fillMaxWidth(), Pixel.InkSoft)
        }
    }
}
