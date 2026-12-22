package app.pokeplan.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Place
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.base.BaseSection
import app.pokeplan.ui.care.CareSection
import app.pokeplan.ui.care.MoodKeys
import app.pokeplan.ui.heal.HealSection
import app.pokeplan.ui.mint.MintSection
import app.pokeplan.ui.theme.LoadingDots
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing

/** A block of Home the player can switch off in Settings. Saved by name in `Settings.hiddenHomeBlocks`. */
enum class HomeBlock(val label: String) { ON_THIS_DAY("On this day"), QUICK_FILL("Quick fill"), MINI_QUESTS("Mini-quests"), RECENT("Recently") }

internal fun addTaskFromHome(model: AppModel) {
    model.open(Place.PLANNER, false)
    model.addTaskRequested = true
}

/** Home's two keys, pinned above the tabs where a thumb reaches: the one everyday action, and everything else in a sheet. */
@Composable
internal fun HomeActionBar(model: AppModel, go: (Place) -> Unit) {
    var more by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.Page, vertical = Spacing.S), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelButton("Add task", { model.addTaskRequested = true; go(Place.PLANNER) }, Modifier.weight(2f), ModuleAccent.PLAN.accent, main = true)
        PixelButton("More", { more = true }, Modifier.weight(1f), Pixel.InkSoft)
    }
    if (more) NavSheet("More", { more = false }) { MoreActions(model, { more = false; go(it) }) { more = false } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoreActions(model: AppModel, go: (Place) -> Unit, close: () -> Unit) {
    model.careData; model.healData
    val off = model.data.settings.lockedModules + model.data.settings.hiddenModules
    val careOn = Module.CARE.name !in off
    val healOn = Module.HEAL.name !in off
    if ((careOn && !model.careReady) || (healOn && !model.healReady)) LoadingDots(color = Pixel.InkSoft, description = "Opening")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (Module.MINT.name !in off && !model.mintData.settings.gate) PixelButton("Add expense", { go(Place.MINT); model.mintSection = MintSection.ACTIVITY }, color = Pixel.InkSoft, compact = true)
        if (healOn) {
            PixelButton("+250 ml", {
                val before = model.healData
                model.heal.logDrink(250); model.haptic(); model.effect(Sfx.HEAL); model.offerUndo("Water logged") { model.heal.restore(before) }
                close()
            }, color = Pixel.InkSoft, enabled = model.healReady, compact = true)
            PixelButton("Log health", { go(Place.HEAL); model.healReadingGroup = null; model.healPeriodOpen = false; model.healSection = null }, color = Pixel.InkSoft, compact = true)
        }
        if (careOn && model.careReady && model.care.diaryToday() == null) PixelButton("Check in", { go(Place.CARE); model.reflectJournal = false; model.careSection = CareSection.DREAM }, color = Pixel.InkSoft, compact = true)
        if (Module.BASE.name !in off) PixelButton("Add chore", { go(Place.BASE); model.baseSection = BaseSection.CHORES }, color = Pixel.InkSoft, compact = true)
        if (Module.LINK.name !in off) {
            PixelButton("Add person", { go(Place.LINK); app.pokeplan.ui.link.addPersonNow(model) }, color = Pixel.InkSoft, compact = true)
            PixelButton("Add memory", { go(Place.LINK); app.pokeplan.ui.link.addMemoryNow(model) }, color = Pixel.InkSoft, compact = true)
        }
    }
    val mood = if (!careOn || !model.careReady) -1 else model.care.diaryToday()?.mood
    if (mood != -1) MoodKeys(mood) { model.care.setMood(it); model.haptic() }
    RestDayRow(model)
}

@Composable
private fun RestDayRow(model: AppModel) {
    val store = model.store
    val day = store.streakDay
    if (day in model.data.activeDays) return
    val resting = day in model.data.restDays
    var refused by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(
            if (resting) "Rest day" else if (refused) "No rest days left this month" else "Rest day",
            Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
        )
        PixelButton(if (resting) "Undo" else "Rest today", { refused = !store.toggleRestDay(day) }, color = Pixel.InkSoft, compact = true)
    }
}
