package app.pokeplan.ui.base

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.pokeplan.ui.gear.formatHms
import app.pokeplan.ui.theme.longText
import app.pokeplan.base.CookingLibrary
import app.pokeplan.base.Recipe
import app.pokeplan.base.RecipeRules
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.Actions
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.delay

@Composable
internal fun CookView(
    model: AppModel, r: Recipe, servings: Int?, library: CookingLibrary? = null, state: RecipesState? = null,
    onOpenGuide: (String) -> Unit = {}, onClose: () -> Unit,
) {
    var localIndex by rememberSaveable(r.id) { mutableStateOf(0) }
    val useState = state != null && state.cookRecipeId == r.id
    val index = if (useState) state!!.cookIndex else localIndex
    fun setIndex(value: Int) { if (useState) state!!.cookIndex = value else localIndex = value }
    val step = index.coerceIn(0, r.steps.lastIndex)
    val cue = r.learning.firstOrNull { it.step == r.steps[step] }
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        Text(
            listOfNotNull("Step ${step + 1} of ${r.steps.size}", servings?.let { "serves $it" }).joinToString(", "),
            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
        )
        Text(r.steps[step], Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleLarge.longText(), color = Pixel.Ink)
        if (cue != null) StepGuidance(library, "cook:${r.id}:$step", cue.tipIds, cue.guideIds, onOpenGuide)
        StepTimer(model, "${r.id}:$step", RecipeRules.stepMinutes(r.steps[step]))
        Actions {
            PixelButton("Back", { setIndex(step - 1) }, Modifier.weight(1f), Pixel.InkSoft, enabled = step > 0)
            if (step < r.steps.lastIndex) PixelButton("Next", { setIndex(step + 1) }, Modifier.weight(1f), accent, main = true)
            else PixelButton("Finish", { model.base.cooked(r.id); setIndex(0); onClose() }, Modifier.weight(1f), accent, main = true)
        }
        PixelButton("Close", onClose, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

@Composable
private fun StepTimer(model: AppModel, key: String, suggested: Int) {
    var minutes by remember(key) { mutableStateOf(suggested) }
    var left by remember(key) { mutableStateOf<Int?>(null) }
    LaunchedEffect(key, left != null) {
        while (true) {
            val now = left ?: break
            if (now <= 0) break
            delay(1_000)
            left = left?.minus(1)
            if (left == 0) model.haptic()
        }
    }
    val running = left
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            when {
                running == null -> "$minutes min"
                running == 0 -> "Time is up"
                else -> formatHms(running.toLong())
            },
            style = MaterialTheme.typography.titleLarge, color = Pixel.Ink, textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            if (running == null) {
                PixelButton("−", { minutes -= 1 }, Modifier.widthIn(min = Spacing.Target).semantics { contentDescription = "One minute less" }, Pixel.InkSoft, enabled = minutes > 1, compact = true)
                PixelButton("Start timer", { left = minutes * 60 }, color = accent, compact = true)
                PixelButton("+", { minutes += 1 }, Modifier.widthIn(min = Spacing.Target).semantics { contentDescription = "One minute more" }, Pixel.InkSoft, compact = true)
            } else PixelButton("Stop timer", { left = null }, color = Pixel.InkSoft, compact = true)
        }
    }
}
