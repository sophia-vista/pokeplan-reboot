package app.pokeplan.ui.launcher

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.Emotion
import app.pokeplan.ui.Place
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.theme.PmdText
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.delay
import app.pokeplan.app.plan.openTodayTasks

internal class Visitor(val pokemon: OwnedPokemon, val emotion: Emotion)

internal class BuddyMood {
    var emotion by mutableStateOf(Emotion.NORMAL)
        private set
    var visitor by mutableStateOf<Visitor?>(null)
        private set
    var version by mutableIntStateOf(0)
        private set

    fun feel(emotion: Emotion) { this.emotion = emotion; version++ }

    fun meet(pokemon: OwnedPokemon, theirs: Emotion, mine: Emotion) { visitor = Visitor(pokemon, theirs); emotion = mine; version++ }

    fun settle() { emotion = Emotion.NORMAL; visitor = null }
}

@Composable
internal fun BuddyWidget(env: WidgetEnv) {
    val data = env.model.data
    val buddy = data.player.buddy
    if (!data.onboarded || buddy == null) return
    val mood = env.mood
    LaunchedEffect(mood.version) { if (mood.version > 0) { delay(4_000); mood.settle() } }
    val density = LocalDensity.current.density
    val face = (40 * 2 * env.pixel / density).dp
    val frameHeight = ((40 * 2 + 2 * 3) * env.pixel / density).dp
    val frameWidth = ((40 * 2 + 2 * 7) * env.pixel / density).dp
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
        PmdBox(env.pixel, grouped = true, modifier = Modifier.width(frameWidth).clickable(role = Role.Button, onClickLabel = "Pet ${buddy.nickname}") { env.model.cry(buddy); mood.feel(Emotion.HAPPY) }, inset = 0, compact = true) {
            Portrait(buddy.shownForm.id, buddy.isShiny, "${buddy.nickname}, level ${buddy.level}", emotion = mood.emotion, size = face, framed = false, cosmetic = CosmeticForms.artKey(buddy))
        }
        PmdBox(env.pixel, grouped = true, modifier = Modifier.weight(1f).height(frameHeight).clickable(role = Role.Button, onClickLabel = "Open PokéLife") { env.host.openApp(Place.HOME) }, inset = 0, compact = true) {
            Column(Modifier.fillMaxWidth().align(Alignment.CenterStart).padding(horizontal = pmdRowPad(env.pixel, density)), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                PmdText("${buddy.nickname}  Lv. ${buddy.level}", env.pixel)
                val next = env.model.store.openTodayTasks().firstOrNull()
                PmdText(if (data.focus != null) "Focusing" else if (next != null) "Next: ${next.title}" else "Nothing planned", env.pixel, alpha = 0.75f)
            }
        }
        mood.visitor?.let { v ->
            PmdBox(env.pixel, grouped = true, modifier = Modifier.width(frameWidth), inset = 0, compact = true) {
                Portrait(v.pokemon.shownForm.id, v.pokemon.isShiny, v.pokemon.nickname, emotion = v.emotion, size = face, framed = false, cosmetic = CosmeticForms.artKey(v.pokemon))
            }
        }
    }
}
