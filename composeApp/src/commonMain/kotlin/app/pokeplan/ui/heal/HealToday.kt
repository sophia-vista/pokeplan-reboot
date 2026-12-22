package app.pokeplan.ui.heal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.pokeplan.heal.DoseStatus
import app.pokeplan.heal.HealRules
import app.pokeplan.heal.TodayLine
import app.pokeplan.heal.TodayMetric
import app.pokeplan.heal.TodayState
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.FeedbackKind
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.screens.PageFoot
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.pageFrame

/** A page whose content scrolls above one or two keys at the foot (DESIGN_SYSTEM "Frames and page layout"). */
@Composable
internal fun FootedPage(foot: (@Composable RowScope.() -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).pageFrame(), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
            content()
            val inset = app.pokeplan.ui.LocalOverlayInset.current
            if (inset > 0.dp) Spacer(Modifier.height(inset))
        }
        if (foot != null) PageFoot(content = foot)
    }
}

/** Opens [section] with its add form showing: what a key on a Today line or Body's Add does. */
internal fun AppModel.openHealForm(section: HealSection, tab: Int = 0) {
    healWellnessTab = tab
    healAdd = true
    healSection = section
}

/**
 * Today's one box (HEAL.md "Today"): a line per shown metric with its state and the one key that logs it, then reading a provider in.
 * A missing value reads "Not logged", never zero.
 */
@Composable
internal fun TodayList(model: AppModel) {
    val data = model.healData
    val today = model.store.today
    val lines = HealRules.todayLines(data, today)
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("Today")
            lines.forEachIndexed { i, line ->
                if (i > 0) HorizontalDivider(color = Pixel.Border)
                TodayRow(model, line)
            }
            if (lines.isEmpty()) PixelButton("Choose what shows", { model.healSection = HealSection.SETTINGS }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            if (data.settings.fieldResearch) {
                val size = app.pokeplan.core.reward.RewardEngine.HEAL_EGG_METER_SIZE
                val points = model.store.healEggMeter()
                PixelBar(points.toFloat() / size, color = Pixel.Tone, label = "Field Egg $points of $size")
            }
        }
    }
    // Screen reading is the main route to Huawei Health data; Health Connect is the fallback (owner, 8 December 2026).
    if (model.health != null || model.huawei != null) PixelButton(
        if (model.huawei != null) "Read Huawei Health" else "Import from Health Connect",
        { model.healSection = HealSection.CONNECTIONS }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true,
    )
}

@Composable
private fun TodayRow(model: AppModel, line: TodayLine) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Text(line.label, style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
            Text(line.text, style = MaterialTheme.typography.bodyMedium, color = if (line.state == TodayState.VALUE) Pixel.Ink else Pixel.InkSoft)
        }
        TodayKey(model, line.metric, Modifier.width(KEY_WIDTH * LocalDensity.current.fontScale.coerceIn(1f, 1.2f)))
    }
}

private val KEY_WIDTH = 132.dp

@Composable
private fun TodayKey(model: AppModel, metric: TodayMetric, modifier: Modifier) {
    val data = model.healData
    val heal = model.heal
    val today = model.store.today
    fun refused(reason: String?) = model.say(reason ?: "Not saved. Check the entry and try again.", FeedbackKind.ERROR)
    when (metric) {
        TodayMetric.ACTIVITY -> PixelButton("Add", { model.openHealForm(HealSection.ACTIVITY) }, modifier, Pixel.InkSoft, compact = true)
        TodayMetric.WATER -> {
            val ml = HealRules.nextDrinkMl(data)
            PixelButton("+ $ml ml", {
                val out = heal.logDrink(ml, HealRules.lastDrink(data)?.drink.orEmpty())
                val added = out.record
                if (added == null) refused(out.refused)
                else { model.haptic(); model.effect(Sfx.HEAL); model.offerUndo("Added: $ml ml") { model.heal.deleteDrink(added.id) } }
            }, modifier, Pixel.Tone, compact = true)
        }
        TodayMetric.SLEEP -> PixelButton("Add", { model.openHealForm(HealSection.WELLNESS, 4) }, modifier, Pixel.InkSoft, compact = true)
        TodayMetric.WEIGHT -> PixelButton("Add", { model.openHealForm(HealSection.WELLNESS, 2) }, modifier, Pixel.InkSoft, compact = true)
        TodayMetric.MEDICATIONS -> {
            val due = HealRules.nextDueDose(data, today)
            if (due == null) PixelButton("Open", { model.healSection = HealSection.RECORDS }, modifier, Pixel.InkSoft, compact = true)
            else PixelButton("Take ${app.pokeplan.ui.AppFormats.time(due.second)}", {
                val out = heal.logDose(due.first.id, today, due.second, DoseStatus.TAKEN)
                val added = out.record
                if (added == null) refused(out.refused)
                else { model.haptic(); model.offerUndo("Taken: ${due.first.name}") { model.heal.deleteDose(added.id) } }
            }, modifier, Pixel.InkSoft, compact = true)
        }
    }
}
