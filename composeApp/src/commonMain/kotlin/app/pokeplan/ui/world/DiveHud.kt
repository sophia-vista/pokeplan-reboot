package app.pokeplan.ui.world

import app.pokeplan.ui.screens.rowTap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.pokeplan.world.PmdArt
import app.pokeplan.ui.theme.TextBox
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.DeepDive
import app.pokeplan.world.DiveState
import app.pokeplan.world.DiveUnit

internal fun diveCamera(state: DiveState, across: Float, down: Float): Offset {
    val hero = state.hero.spot
    val room = state.rooms.firstOrNull { hero in it } ?: return Offset(hero.x.toFloat(), hero.y.toFloat())
    fun axis(at: Int, start: Int, length: Int, view: Float): Float {
        val from = start - 1.5f
        val to = start + length + 0.5f
        return if (to - from <= view) (from + to) / 2 else at.toFloat().coerceIn(from + view / 2, to - view / 2)
    }
    return Offset(axis(hero.x, room.x, room.w, across), axis(hero.y, room.y, room.h, down))
}

@Composable
internal fun DiveHealth(unit: DiveUnit) = BattleHealth(Dex.species(unit.species).name, unit.hp.toFloat() / unit.maxHp, "${unit.hp}/${unit.maxHp}")

internal fun diveLine(run: DiveState): String = "Lv. ${DeepDive.level(run)}   Belly ${run.belly}   B${run.floor}F"

@Composable
internal fun DivePurse(run: DiveState) = Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
    ItemIcon(PmdArt.POKE_COIN, size = Sizes.Icon, description = null)
    Purse("${run.poke}", "Poké")
}

@Composable
internal fun DiveSays(text: String, loud: Boolean, modifier: Modifier = Modifier) {
    TextBox(modifier) {
        Text(text, style = if (loud) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge)
    }
}

@Composable
internal fun DiveBagKey(icon: String, held: Int, does: String, use: () -> Unit) {
    Row(
        Modifier.heightIn(min = Spacing.Target).border(Sizes.Line, Pixel.Blue).background(Pixel.Panel)
            .clickable(role = Role.Button, onClick = use).clearAndSetSemantics { contentDescription = does }.padding(horizontal = Spacing.S),
        horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemIcon(icon, size = Sizes.Icon, description = null)
        Text("$held", style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
internal fun DiveLocked(name: String) {
    val ink = Pixel.InkSoft
    Row(
        Modifier.fillMaxWidth().height(Spacing.Target).border(Sizes.Line, Pixel.Border).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Spacing.S, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(Spacing.L)) {
            val unit = size.width / 8
            drawRect(ink, Offset(unit, unit * 3.5f), Size(unit * 6, unit * 4.5f))
            drawRect(ink, Offset(unit * 2, unit * 0.5f), Size(unit * 4, unit))
            drawRect(ink, Offset(unit * 1.5f, unit), Size(unit, unit * 2.5f))
            drawRect(ink, Offset(unit * 5.5f, unit), Size(unit, unit * 2.5f))
        }
        Text("$name: locked", style = MaterialTheme.typography.bodyLarge, color = ink)
    }
}
