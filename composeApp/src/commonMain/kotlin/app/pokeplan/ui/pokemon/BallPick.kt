package app.pokeplan.ui.pokemon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.pokeplan.core.pokemon.ApricornBall
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.theme.ChoiceRow
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing

@Composable
internal fun BallPick(model: AppModel, chosen: ApricornBall?, choose: (ApricornBall?) -> Unit) {
    val held = ApricornBall.entries.filter { model.data.player.inventory[it.item] > 0 }
    if (held.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        ChoiceRow(chosen == null, { choose(null) }) { Text("No Ball", style = MaterialTheme.typography.bodyMedium) }
        held.forEach { ball ->
            ChoiceRow(chosen == ball, { choose(ball) }, lead = { ItemIcon(ball.item, size = Sizes.IconL, description = null) }) {
                Text("${ball.label}, ${model.data.player.inventory[ball.item]} held. Gives ${ball.gives}.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
