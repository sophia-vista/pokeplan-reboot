package app.pokeplan.ui.care

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.pokeplan.care.Skill
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField

/** A guided walk through one skill: what it is for and its source, one step a page, then the last page (CARE.md). */
@Composable
internal fun SkillPage(model: AppModel, skill: Skill, onClose: () -> Unit) {
    val care = model.care
    model.careData
    val practised = skill.id in care.practisedToday()
    var page by rememberSaveable(skill.id) { mutableStateOf(0) }
    // What is typed on a step stays in this walk-through only: never saved, logged or sent (skills responses are private).
    val answers = remember(skill.id) { mutableStateMapOf<Int, String>() }
    val steps = skill.steps.size
    val end = steps + 1
    val where = when (page) { 0 -> skill.name; end -> "${skill.name}: the last page"; else -> "${skill.name}: step $page of $steps" }
    CareStepPage(foot = {
        if (page > 0) PixelButton("Back", { page-- }, Modifier.weight(1f), Pixel.InkSoft)
        val next = Modifier.weight(2f)
        when {
            page < end -> PixelButton(if (page == 0) "Begin" else "Next", { model.haptic(); page++ }, next, ModuleAccent.CARE.accent, main = true)
            skill.calmBreak -> PixelButton("Start the breathing", onClose, next, ModuleAccent.CARE.accent, main = true)
            else -> PixelButton(if (practised) "Practised again" else "I practised this", { model.effect(Sfx.LEARN); model.haptic(); care.practiseSkill(skill.id); onClose() }, next, ModuleAccent.CARE.accent, main = true)
        }
    }) {
        StepBars(skill.name, page.coerceAtMost(steps), steps, where)
        when (page) {
            0 -> {
                Text(skill.use, style = MaterialTheme.typography.titleLarge)
                Text(skill.group.label, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                Text("From ${skill.source}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            end -> {
                Text(if (skill.calmBreak) "Ready to breathe?" else "That was the last step.", style = MaterialTheme.typography.titleLarge) // copy-ok: result
                if (practised) Text("Practised today.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            else -> {
                val step = skill.steps[page - 1]
                Text(step.text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                step.detail?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft) }
                step.prompt?.let { ask ->
                    PixelField(
                        answers[page] ?: "", { answers[page] = it.take(280) }, Modifier.fillMaxWidth(), label = ask,
                        helper = "Think it through here. Nothing is saved.", minLines = 2,
                    )
                }
            }
        }
    }
}
