package app.pokeplan.ui.world

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.SceneImage
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.ContestKind
import app.pokeplan.world.Contests

private val PLATE_HEIGHT = 16.dp

internal fun mascot(kind: ContestKind): Int = when (kind) {
    ContestKind.COOL -> 448
    ContestKind.BEAUTY -> 350
    ContestKind.CUTE -> 25
    ContestKind.SMART -> 65
    ContestKind.TOUGH -> 68
}

@Composable
internal fun HallStage(kind: ContestKind, height: Dp, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxWidth().height(height).clip(PixelShape).border(1.dp, Pixel.Border, PixelShape)) {
        SceneImage("contest-${kind.name.lowercase()}", Modifier.matchParentSize(), crisp = true)
        content()
    }
}

@Composable
internal fun Mascot(species: Int, size: Dp, modifier: Modifier = Modifier) =
    AnimatedSprite(Dex.defaultForm(species).id, false, Dex.species(species).name, modifier, size = size)

@Composable
internal fun HallCard(kind: ContestKind, title: String, detail: String, open: () -> Unit, badge: @Composable () -> Unit = {}, below: @Composable () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().clip(PixelShape).background(Pixel.Panel).clickable(role = Role.Button, onClick = open).semantics(mergeDescendants = true) {}) {
        HallStage(kind, 88.dp) {
            Mascot(mascot(kind), 80.dp, Modifier.align(Alignment.BottomCenter))
            Box(Modifier.align(Alignment.TopEnd).padding(Spacing.S)) { badge() }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.M, vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            below()
        }
    }
}

@Composable
internal fun KindPlate(kind: ContestKind) =
    ContestArt("kind-${kind.name.lowercase()}", Modifier.size(PLATE_HEIGHT * 2, PLATE_HEIGHT).semantics { contentDescription = "${kind.label} move" })

@Composable
internal fun CrowdTaste(kind: ContestKind) {
    val dull = ContestKind.entries.filter { kind.feels(it) < 0 }.joinToString(" and ") { it.label }
    Column {
        Soft("The crowd likes ${kind.label} moves.")
        Soft("$dull moves bore it.")
    }
}

internal fun jamWords(jam: Int): String = if (jam > 0) "Jam $jam" else ""

@Composable
internal fun ConditionBlocks(kind: ContestKind, condition: Int) =
    Row(Modifier.semantics { contentDescription = "$condition of ${Contests.CONDITION_MAX} Pokéblocks" }, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        repeat(Contests.CONDITION_MAX) { ContestArt("pokeblock-${kind.flavor}", Modifier.size(Spacing.XL).alpha(if (it < condition) 1f else 0.2f)) }
    }
