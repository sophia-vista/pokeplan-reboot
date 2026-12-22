package app.pokeplan.ui.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.LocalOverlayInset
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.PageFoot
import app.pokeplan.ui.screens.SettingLine
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Reveal
import app.pokeplan.ui.theme.Spacing

/** An event's page in the shared form style: the fields scroll, and Save (when there is one) stays at the foot. */
@Composable
internal fun EventFormPage(save: (() -> Unit)?, canSave: Boolean = true, saveLabel: String = "Save", content: @Composable ColumnScope.() -> Unit) {
    val inset = LocalOverlayInset.current
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.Page, vertical = Spacing.L), content = content)
        }
        if (save != null) PageFoot { FormSave(saveLabel, save, ModuleAccent.PLAN.accent, Modifier.weight(1f), enabled = canSave) }
        if (inset > 0.dp) Spacer(Modifier.height(inset))
    }
}

/** The title, large at the top of the form, written straight onto the page over a line in the module's colour. */
@Composable
internal fun EventTitleField(value: String, change: (String) -> Unit) {
    val style = MaterialTheme.typography.titleLarge.copy(color = Pixel.Ink)
    BasicTextField(
        value, change, Modifier.fillMaxWidth().semantics { contentDescription = "Title" },
        textStyle = style, cursorBrush = SolidColor(Pixel.Ink),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        decorationBox = { field ->
            Column {
                Box(Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text("Title", style = style, color = Pixel.InkSoft)
                    field()
                }
                Box(Modifier.fillMaxWidth().height(3.dp).background(Pixel.Tone))
            }
        },
    )
}

/** One setting: its line, and under it (once the line is tapped) the control that changes it. */
@Composable
internal fun EventLine(
    label: String, value: String, open: String?, setOpen: (String?) -> Unit, placeholder: String = "Add",
    editor: @Composable () -> Unit,
) {
    val shown = open == label
    SettingLine(label, value, { setOpen(if (shown) null else label) }, placeholder = placeholder)
    Reveal(shown) {
        Column {
            Column(Modifier.fillMaxWidth().padding(vertical = Spacing.M)) { editor() }
            HorizontalDivider(color = Pixel.Border)
        }
    }
}
