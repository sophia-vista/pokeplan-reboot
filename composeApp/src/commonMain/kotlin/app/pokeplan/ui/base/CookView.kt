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
    val cue = RecipeRules.learningFor(r, step)
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        Text(
            listOfNotNull("Step ${step + 1} of ${r.steps.size}", servings?.let { "serves $it" }).joinToString(", "),
            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
        )
        Text(
            r.steps[step], Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.titleLarge.longText().copy(lineHeight = MaterialTheme.typography.titleLarge.fontSize * 1.3f), color = Pixel.Ink,
        )
        if (cue != null) androidx.compose.runtime.key(r.id, step) {
            StepGuidance(library, r.steps[step], cue.tipIds, cue.guideIds, onOpenGuide, cue.safety)
        }
        StepTimer(model, "${r.id}:$step", RecipeRules.stepMinutes(r.steps[step]), if (useState) state else null)
        Actions {
            PixelButton("Back", { setIndex(step - 1) }, Modifier.weight(1f), Pixel.InkSoft, enabled = step > 0)
            if (step < r.steps.lastIndex) PixelButton("Next", { setIndex(step + 1) }, Modifier.weight(1f), accent, main = true)
            else PixelButton("Finish", { model.base.cooked(r.id); setIndex(0); onClose() }, Modifier.weight(1f), accent, main = true)
        }
        PixelButton("Close", onClose, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

@Composable
private fun StepTimer(model: AppModel, key: String, suggested: Int, state: RecipesState? = null) {
    var localMinutes by remember(key) { mutableStateOf(suggested) }
    var localDeadline by remember(key) { mutableStateOf<Long?>(null) }
    var now by remember(key) { mutableStateOf(kotlin.time.Clock.System.now().toEpochMilliseconds()) }
    var notified by remember(key) { mutableStateOf(false) }
    val minutes = if (state != null) state.timerMinutes[key] ?: suggested else localMinutes
    val deadline = if (state != null) state.timerDeadline[key] else localDeadline
    fun setMinutes(value: Int) {
        if (state != null) state.timerMinutes = state.timerMinutes + (key to value) else localMinutes = value
    }
    fun setDeadline(value: Long?) {
        now = kotlin.time.Clock.System.now().toEpochMilliseconds()
        if (state != null) state.timerDeadline = state.timerDeadline + (key to value) else localDeadline = value
    }
    LaunchedEffect(key, deadline) {
        notified = false
        val end = deadline ?: return@LaunchedEffect
        while (true) {
            now = kotlin.time.Clock.System.now().toEpochMilliseconds()
            val remaining = ((end - now + 999) / 1000).toInt().coerceAtLeast(0)
            if (remaining <= 0) {
                if (!notified) {
                    notified = true
                    model.haptic()
                }
                break
            }
            delay(250)
        }
    }
    val remaining = deadline?.let { ((it - now + 999) / 1000).toInt().coerceAtLeast(0) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            when {
                deadline == null -> "$minutes min"
                remaining == 0 -> "Time is up"
                else -> formatHms(remaining?.toLong() ?: 0L)
            },
            style = MaterialTheme.typography.titleLarge, color = Pixel.Ink, textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            if (deadline == null) {
                PixelButton("−", { setMinutes(minutes - 1) }, Modifier.widthIn(min = Spacing.Target).semantics { contentDescription = "One minute less" }, Pixel.InkSoft, enabled = minutes > 1, compact = true)
                PixelButton("Start timer", { setDeadline(kotlin.time.Clock.System.now().toEpochMilliseconds() + minutes * 60_000L) }, color = accent, compact = true)
                PixelButton("+", { setMinutes(minutes + 1) }, Modifier.widthIn(min = Spacing.Target).semantics { contentDescription = "One minute more" }, Pixel.InkSoft, compact = true)
            } else PixelButton("Stop timer", { setDeadline(null) }, color = Pixel.InkSoft, compact = true)
        }
    }
}
