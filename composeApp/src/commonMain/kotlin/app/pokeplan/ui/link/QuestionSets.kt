package app.pokeplan.ui.link

import app.pokeplan.ui.Glyph
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import app.pokeplan.link.LinkRules
import app.pokeplan.link.ProfileKit
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.ChoiceChip
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox

private val accent get() = ModuleAccent.LINK.accent

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuestionSetsBox(model: AppModel) {
    val link = model.link
    val settings = model.linkData.settings
    val sets = ProfileKit.setNames(settings)
    var chosen by remember { mutableStateOf(ProfileKit.GENERAL) }
    var own by remember { mutableStateOf("") }
    var opened by remember { mutableStateOf<String?>(null) }
    var making by remember { mutableStateOf(false) }
    val shown = if (chosen in sets) chosen else ProfileKit.GENERAL
    val questions = ProfileKit.questionsOfSet(settings, shown)
    val customised = ProfileKit.isCustomised(settings, shown)
    val hidden = ProfileKit.defaultQuestions(shown).plus(ProfileKit.questions).distinct().filter { q -> questions.none { it.equals(q, ignoreCase = true) } }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (making) {
                NewSet(model, sets) { made -> making = false; if (made != null) chosen = made }
                return@Column
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                sets.forEach { c -> ChoiceChip(c.ifBlank { "General" }, shown == c, { chosen = c; opened = null }, key = accent) }
                PixelButton("New set", { making = true }, color = Pixel.InkSoft, compact = true)
            }
            Column {
                questions.forEachIndexed { i, q ->
                    Row(
                        Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).clickable(onClickLabel = "Move or hide $q", role = Role.Button) { opened = if (opened == q) null else q },
                        horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(q, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        Glyph(if (opened == q) "chevron-down" else "chevron-right", Pixel.InkSoft, size = 16.dp)
                    }
                    if (opened == q) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        PixelButton("Up", { link.setQuestions(shown, questions.toMutableList().also { it.add(i - 1, it.removeAt(i)) }) }, Modifier.weight(1f), Pixel.InkSoft, enabled = i > 0, compact = true)
                        PixelButton("Down", { link.setQuestions(shown, questions.toMutableList().also { it.add(i + 1, it.removeAt(i)) }) }, Modifier.weight(1f), Pixel.InkSoft, enabled = i < questions.lastIndex, compact = true)
                        PixelButton("Hide", { link.setQuestions(shown, questions.filterIndexed { j, _ -> j != i }); opened = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    }
                }
            }
            Text("Tap a question to move or hide it. Answers are always kept.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: result
            if (hidden.isNotEmpty()) {
                FieldLabel("Hidden")
                PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    hidden.forEach { q -> PixelButton(q, { link.setQuestions(shown, questions + q) }, color = Pixel.InkSoft, compact = true) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
                PixelField(own, { own = it.take(ProfileKit.TEXT_MAX) }, Modifier.weight(1f), label = "Your own question", singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                PixelButton("Add", { link.setQuestions(shown, questions + own.trim()); own = "" }, color = accent, enabled = own.isNotBlank() && questions.none { it.equals(own.trim(), ignoreCase = true) })
            }
            if (customised) PixelButton(
                if (ProfileKit.isBuiltIn(shown)) "Back to the starting set" else "Remove this set",
                { link.resetQuestions(shown) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewSet(model: AppModel, sets: List<String>, onDone: (String?) -> Unit) {
    var name by remember { mutableStateOf("") }
    var from by remember { mutableStateOf(ProfileKit.GENERAL) }
    val taken = sets.any { it.equals(name.trim(), ignoreCase = true) } || name.trim().equals("General", ignoreCase = true)
    PixelField(name, { name = it.take(LinkRules.TAG_MAX) }, Modifier.fillMaxWidth(), label = "Name", singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
    FieldLabel("Start from")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        (listOf(ProfileKit.GENERAL) + ProfileKit.builtInSets).forEach { c -> ChoiceChip(c.ifBlank { "General" }, from == c, { from = c }, key = accent) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelButton("Save", {
            model.link.setQuestions(name.trim(), ProfileKit.questionsOfSet(model.linkData.settings, from))
            model.saved()
            onDone(name.trim())
        }, Modifier.weight(1f), accent, enabled = name.isNotBlank() && !taken, compact = true)
        PixelButton("Cancel", { onDone(null) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
    }
}
