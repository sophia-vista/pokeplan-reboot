package app.pokeplan.ui.base

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.app.base.BaseStore
import app.pokeplan.base.BaseRules
import app.pokeplan.base.ChoreState
import app.pokeplan.base.ChoreView
import app.pokeplan.base.EntryStatus
import app.pokeplan.base.Quantity
import app.pokeplan.base.RecordStatus
import app.pokeplan.base.RestockLine
import app.pokeplan.base.ScheduleView
import app.pokeplan.base.Supply
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Report
import app.pokeplan.ui.screens.Actions
import app.pokeplan.ui.screens.ArchivedRecords
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.SectionGroup
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TickButton
import kotlinx.datetime.LocalDate

/** The due words of one row: a plain day, never a count of days late. */
private fun choreDue(v: ChoreView, today: LocalDate): String = when (v.state) {
    ChoreState.OVERDUE -> "Due since ${v.dueDay?.short()}"
    ChoreState.DUE -> "Due today"
    ChoreState.UPCOMING -> (if (v.entry?.status == EntryStatus.DEFERRED) "Put off, " else "Due ") + v.dueDay?.short().orEmpty()
    ChoreState.ANYTIME -> "Whenever"
    ChoreState.DONE -> if (v.entry?.day == today) "Done today" else "Done, ${v.entry?.day?.short()}"
    ChoreState.SKIPPED -> if (v.entry?.day == today) "Skipped today" else "Skipped, ${v.entry?.day?.short()}"
    ChoreState.PAUSED -> "Paused"
    ChoreState.ARCHIVED -> "Archived"
}

private fun upkeepDue(v: ScheduleView, today: LocalDate): String = when {
    v.schedule.nextDue < today -> "Due since ${v.schedule.nextDue.short()}"
    v.schedule.nextDue == today -> "Due today"
    else -> "Due ${v.schedule.nextDue.short()}"
}

/** The day a row's bar starts filling: the last time it was done, or the day it was added. */
private fun barStart(model: AppModel, row: BaseRules.PageRow): LocalDate {
    val data = model.baseData
    val chore = row.chore?.chore
    return if (chore != null) BaseRules.lastDone(data, chore.id) ?: model.base.dayOf(chore.createdMillis)
    else {
        val s = row.upkeep!!.schedule
        data.maintenance.filter { it.scheduleId == s.id }.maxOfOrNull { it.day } ?: model.base.dayOf(s.createdMillis)
    }
}

@Composable
private fun DueRow(model: AppModel, row: BaseRules.PageRow, open: Boolean, onClick: () -> Unit) {
    val today = model.store.today
    val view = row.chore
    val done = view != null && view.state == ChoreState.DONE
    val finished = done || view?.state == ChoreState.SKIPPED
    val words = if (view != null) choreDue(view, today) else upkeepDue(row.upkeep!!, today)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        TickButton(
            if (finished) "Undo ${row.title}" else "Mark ${row.title} done",
            {
                val entry = view?.entry
                if (finished && entry != null) model.base.undo(entry.id)
                else if (view != null) tickChore(model, view) else tickMaintenance(model, row.upkeep!!.schedule)
            },
            Pixel.InkSoft, done = finished,
        )
        Column(
            Modifier.weight(1f).heightIn(min = Spacing.Target).clickable(onClickLabel = if (open) "Hide options" else "Show options", onClick = onClick).padding(vertical = Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.XS),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                Text(row.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
                Text(words, Modifier.widthIn(max = 140.dp), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, textAlign = TextAlign.End)
            }
            val due = row.due
            // A record with no due day, or a one-time chore already finished, has nothing left to fill towards.
            if (due != null && !(finished && due == view?.entry?.dueDay)) {
                val from = view?.entry?.takeIf { finished }?.day ?: barStart(model, row)
                PixelBar(BaseRules.dueFraction(from, due, today), color = accent, label = "${row.title}, $words")
            }
        }
    }
}

/** Chores and upkeep in one list by area (`MODULES/BASE.md`, "How the pages look"). */
@Composable
internal fun ChoresPage(model: AppModel, focus: String?) {
    val data = model.baseData
    var openId by remember { mutableStateOf(focus) }
    val groups = BaseRules.choresPage(data, model.store.today)
    if (groups.isEmpty()) {
        PixelTitle(if (data.chores.isEmpty()) "No chores yet" else "Nothing on the list")
        if (data.chores.isEmpty()) ExampleChips(BaseRules.STARTER_CHORES) { t -> if (model.base.addChore(t).record != null) model.haptic() }
    }
    groups.forEach { (area, rows) ->
        SectionGroup {
            SectionLabel(area)
            rows.forEachIndexed { i, row ->
                if (i > 0) Rule()
                androidx.compose.runtime.key(row.id) {
                    DueRow(model, row, openId == row.id) { openId = if (openId == row.id) null else row.id }
                    if (openId == row.id) {
                        val view = row.chore
                        if (view != null) ChoreOptions(model, view, model.store.today) { openId = null }
                        else ScheduleOptions(model, row.upkeep!!.schedule) { openId = null }
                    }
                }
            }
        }
    }
    PixelButton("Done before", { model.baseSection = BaseSection.HISTORY }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
}

@Composable
private fun SupplyRow(model: AppModel, s: Supply, onList: Boolean, open: Boolean, onOpen: () -> Unit) {
    val home = model.base
    val low = BaseRules.isLow(s)
    fun step(delta: Long) {
        val before = model.baseData
        if (home.adjust(s.id, delta) == null) { model.haptic(); model.offerUndo("Stock: ${s.name}") { home.restore(before) } }
    }
    val quantity = s.quantityMilli
    // The count stays beside the name, as drawn, so this is not a RecordRow (which would drop keys this wide under the text).
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).heightIn(min = Spacing.Target).clickable(onClickLabel = if (open) "Hide options" else "Show options", onClick = onOpen).padding(vertical = Spacing.S)) {
            Text(s.name, style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
            val detail = if (low) (if (onList) "Low, on the list" else "Low") else s.unit
            if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodyMedium, color = if (low) Pixel.Warning else Pixel.InkSoft)
        }
        if (quantity == null) PixelButton("Count", onOpen, color = Pixel.InkSoft, compact = true)
        else {
            PixelButton("−", { step(-BaseStore.ONE) }, Modifier.widthIn(min = Spacing.Target).semantics { contentDescription = "One less ${s.name}" }, Pixel.InkSoft, enabled = quantity >= BaseStore.ONE, compact = true)
            Text(Quantity.format(quantity), Modifier.widthIn(min = 40.dp), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
            PixelButton("+", { step(BaseStore.ONE) }, Modifier.widthIn(min = Spacing.Target).semantics { contentDescription = "One more ${s.name}" }, Pixel.InkSoft, compact = true)
        }
    }
}

/** Supplies by area with a count on each row, and the way to the shopping list. */
@Composable
internal fun StockPage(model: AppModel, focus: String?) {
    val home = model.base
    val data = model.baseData
    var openId by remember { mutableStateOf(focus) }
    var showArchived by remember { mutableStateOf(false) }
    val active = data.supplies.filter { !it.archived }.sortedBy { it.name.lowercase() }
    val listed = BaseRules.restockList(data)
    val onList = listed.mapNotNull { it.supply?.id }.toSet()
    RecordRow(
        "Shopping list", trail = { Text(if (listed.isEmpty()) "Empty" else "${listed.size} to buy", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) },
        onClick = { model.baseSection = BaseSection.SHOPPING }, onClickLabel = "Open the shopping list",
    )
    if (active.isEmpty()) PixelTitle("No supplies yet")
    val names = data.areas.associate { it.id to it.name }
    val grouped = active.groupBy { names[it.areaId] ?: BaseRules.EVERYWHERE }
    (data.areas.map { it.name } + BaseRules.EVERYWHERE).distinct().forEach { area ->
        val supplies = grouped[area] ?: return@forEach
        SectionGroup {
            SectionLabel(area)
            supplies.forEachIndexed { i, s ->
                if (i > 0) Rule()
                androidx.compose.runtime.key(s.id) {
                    SupplyRow(model, s, s.id in onList, openId == s.id) { openId = if (openId == s.id) null else s.id }
                    if (openId == s.id) SupplyOptions(model, s, onShopping = { model.baseSection = BaseSection.SHOPPING }) { openId = null }
                }
            }
        }
    }
    ArchivedRecords(data.supplies.filter { it.archived }, showArchived, { showArchived = !showArchived }, { it.name }, accent, { home.setSupplyArchived(it.id, false) }) { s ->
        val before = model.baseData; home.deleteSupply(s.id); model.offerUndo("Deleted: ${s.name}") { home.restore(before) }
    }
}

/** What the Shopping page holds between its body and the keys at its foot: whether Put away is asking for amounts, and those amounts. */
internal class ShoppingState {
    var asking by mutableStateOf(false)
    val amounts = mutableStateMapOf<String, Long>()
}

private fun putAway(model: AppModel, state: ShoppingState) {
    val before = model.baseData
    val count = before.basket.size
    val refusal = model.base.putAway(state.amounts.toMap())
    if (refusal != null) { model.showFeedback(refusal, app.pokeplan.ui.FeedbackKind.SAVED, sticky = false); return }
    state.asking = false
    state.amounts.clear()
    model.haptic()
    model.offerUndo("Put away: $count") { model.base.restore(before) }
}

@Composable
internal fun RowScope.ShoppingFoot(model: AppModel, state: ShoppingState) {
    val data = model.baseData
    val clipboard = LocalClipboardManager.current
    if (state.asking) {
        PixelButton("Cancel", { state.asking = false; state.amounts.clear() }, Modifier.weight(1f), Pixel.InkSoft)
        PixelButton("Save", { putAway(model, state) }, Modifier.weight(1f), accent, main = true)
    } else {
        PixelButton(
            "Copy list", { clipboard.setText(AnnotatedString(BaseRules.restockText(data))); model.say("Copied the shopping list.") },
            Modifier.weight(1f), Pixel.InkSoft, enabled = BaseRules.restockList(data).isNotEmpty(),
        )
        PixelButton("Put away", {
            val ticked = BaseRules.restockList(data).filter { BaseRules.basketKey(it) in data.basket }
            // With no supply to count there is nothing to ask.
            if (ticked.any { it.supply != null }) state.asking = true else putAway(model, state)
        }, Modifier.weight(1f), accent, enabled = data.basket.isNotEmpty(), main = true)
    }
}

/** The one screen Put away asks on: how much to add to each ticked supply, starting at 1. */
@Composable
private fun AmountList(state: ShoppingState, lines: List<RestockLine>) {
    PixelTitle("How much did you get?")
    lines.forEachIndexed { i, line ->
        if (i > 0) Rule()
        val key = BaseRules.basketKey(line)
        val supply = line.supply
        if (supply == null) RecordRow(line.name, "Comes off the list")
        else {
            val amount = state.amounts[key] ?: BaseStore.ONE
            RecordRow(
                line.name, supply.unit,
                trail = {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        PixelButton("−", { state.amounts[key] = amount - BaseStore.ONE }, Modifier.widthIn(min = Spacing.Target).semantics { contentDescription = "One less ${line.name}" }, Pixel.InkSoft, enabled = amount >= BaseStore.ONE, compact = true)
                        Text(Quantity.format(amount), Modifier.widthIn(min = 40.dp), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                        PixelButton("+", { state.amounts[key] = amount + BaseStore.ONE }, Modifier.widthIn(min = Spacing.Target).semantics { contentDescription = "One more ${line.name}" }, Pixel.InkSoft, compact = true)
                    }
                },
            )
        }
    }
}

/** The shopping list: low supplies and hand-written lines by area, ticked into the basket as they are picked up. */
@Composable
internal fun ShoppingPage(model: AppModel, state: ShoppingState) {
    val home = model.base
    val data = model.baseData
    val groups = BaseRules.restockGroups(data)
    if (state.asking) {
        AmountList(state, groups.flatMap { it.lines }.filter { BaseRules.basketKey(it) in data.basket })
        return
    }
    val stock = data.supplies.filter { !it.archived }.sortedBy { it.name.lowercase() }
    var name by rememberSaveable { mutableStateOf("") }
    var supplyId by remember { mutableStateOf<String?>(null) }
    var refused by remember { mutableStateOf<String?>(null) }
    FormGroup {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
            PixelField(name, { name = it.take(BaseRules.TITLE_MAX) }, Modifier.weight(1f), placeholder = "Add something to buy", singleLine = true, keyboardOptions = wordKeys)
            PixelButton("Add", {
                if (home.addRestock(name, supplyId) == null) refused = "That supply is already on the list."
                else { name = ""; supplyId = null; refused = null }
            }, color = accent, enabled = name.isNotBlank(), main = true)
        }
        // Offered only while something is being typed, to tie that line to a supply.
        if (stock.isNotEmpty() && name.isNotBlank()) PixelDropdown(
            listOf<String?>(null) + stock.map { it.id }, supplyId, { id -> stock.firstOrNull { it.id == id }?.name ?: "Not stock" }, { supplyId = it },
            Modifier.fillMaxWidth(), key = accent, label = "Count in stock",
        )
    }
    refused?.let { Report(model, it, NoticeTone.WARNING) }
    if (groups.isEmpty()) PixelTitle("Nothing to buy")
    groups.forEach { group ->
        SectionGroup {
            SectionLabel(if (group.title == BaseRules.RESTOCK_OTHER) BaseRules.EVERYWHERE else group.title)
            group.lines.forEachIndexed { i, line ->
                if (i > 0) Rule()
                val key = BaseRules.basketKey(line)
                val ticked = key in data.basket
                val supply = line.supply
                val entry = line.entry
                val left = supply?.quantityMilli?.let { "${Quantity.format(it)} left" }
                RecordRow(
                    line.name, listOfNotNull("Low".takeIf { line.low }, left).joinToString(", "),
                    lead = { TickButton(if (ticked) "Take ${line.name} out of the basket" else "Put ${line.name} in the basket", { home.setInBasket(key, !ticked) }, Pixel.InkSoft, done = ticked) },
                    trail = {
                        if (entry != null && !line.low) app.pokeplan.ui.theme.PixelIconButton(
                            "close", "Clear ${line.name} from the list",
                            { val before = model.baseData; home.removeRestock(entry.id); model.offerUndo("Cleared: ${line.name}") { home.restore(before) } }, Pixel.InkSoft,
                        )
                    },
                    onClick = { home.setInBasket(key, !ticked) }, onClickLabel = if (ticked) "Take out of the basket" else "Put in the basket",
                )
            }
        }
    }
}

/** Behind "Done before": what is paused, what was done, and what is archived. Nothing here is due. */
@Composable
internal fun DoneBeforePage(model: AppModel) {
    val home = model.base
    val data = model.baseData
    val today = model.store.today
    var showArchived by remember { mutableStateOf(false) }
    val pausedChores = BaseRules.views(data, today).filter { it.state == ChoreState.PAUSED }
    val pausedUpkeep = BaseRules.schedules(data, today).filter { it.schedule.status == RecordStatus.PAUSED }
    var openId by remember { mutableStateOf<String?>(null) }
    if (pausedChores.isNotEmpty() || pausedUpkeep.isNotEmpty()) SectionGroup {
        SectionLabel("Paused")
        pausedChores.forEach { v ->
            RecordRow(v.chore.title, trail = { PixelButton("Resume", { home.setChoreStatus(v.chore.id, RecordStatus.ACTIVE) }, color = Pixel.InkSoft, compact = true) }, onClick = { openId = if (openId == v.chore.id) null else v.chore.id }, onClickLabel = "Show options")
            if (openId == v.chore.id) ChoreOptions(model, v, today) { openId = null }
        }
        pausedUpkeep.forEach { v ->
            RecordRow(v.schedule.title, trail = { PixelButton("Resume", { home.setScheduleStatus(v.schedule.id, RecordStatus.ACTIVE) }, color = Pixel.InkSoft, compact = true) }, onClick = { openId = if (openId == v.schedule.id) null else v.schedule.id }, onClickLabel = "Show options")
            if (openId == v.schedule.id) ScheduleOptions(model, v.schedule) { openId = null }
        }
    }
    val history = BaseRules.history(data).take(60)
    SectionGroup {
        SectionLabel("Chores")
        if (history.isEmpty()) Text("Nothing here yet", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        history.forEachIndexed { i, e ->
            if (i > 0) Rule()
            val title = data.chores.firstOrNull { it.id == e.choreId }?.title ?: "Chore"
            val word = when (e.status) {
                EntryStatus.DONE -> "Done"
                EntryStatus.SKIPPED -> "Skipped"
                EntryStatus.DEFERRED -> "Put off" + (e.deferTo?.let { " to ${it.short()}" } ?: "")
            }
            RecordRow(title, listOfNotNull("$word, ${e.day.short()}", e.note.takeIf { it.isNotBlank() }).joinToString(", "))
        }
        ArchivedRecords(data.chores.filter { it.status == RecordStatus.ARCHIVED }, showArchived, { showArchived = !showArchived }, { it.title }, accent, { home.setChoreStatus(it.id, RecordStatus.ACTIVE) }) { c ->
            val before = model.baseData; home.deleteChore(c.id); model.offerUndo("Deleted: ${c.title}") { home.restore(before) }
        }
    }
    UpkeepHistory(model)
}
