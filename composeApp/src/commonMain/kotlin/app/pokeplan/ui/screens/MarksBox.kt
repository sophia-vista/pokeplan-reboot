package app.pokeplan.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.reward.LifetimeMark
import app.pokeplan.core.reward.LifetimeMarks
import app.pokeplan.core.reward.MarkKind
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.RibbonIcon
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Spacing

@Composable
internal fun MarksBox(model: AppModel) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Text("Marks", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        Text("Each gives one item, once.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        MarkGroup(model, "Active days", LifetimeMarks.days)
        MarkGroup(model, "Species caught", LifetimeMarks.species)
        MarkGroup(model, "Regions completed", LifetimeMarks.regions)
    }
}

@Composable
private fun MarkGroup(model: AppModel, title: String, marks: List<LifetimeMark>) {
    val data = model.data
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            marks.forEach { mark ->
                val earned = mark.id in data.marksPaid
                val (done, needed) = mark.progress(data.activeDays.size, data.player.caught)
                val name = if (mark.kind == MarkKind.REGION) mark.region!!.label.removeSuffix(" Region") else "${mark.target}"
                val count = if (earned) "Earned" else "$done of $needed"
                val spoken = "${mark.label}, $count, gives ${Items.name(mark.itemId)}"
                Column(Modifier.width(88.dp).clearAndSetSemantics { contentDescription = spoken }, horizontalAlignment = Alignment.CenterHorizontally) {
                    RibbonIcon(mark.ribbon, null, earned = earned)
                    Text(name, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                    Text(count, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
