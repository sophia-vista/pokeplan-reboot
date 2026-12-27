package app.pokeplan.ui.base

import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.screens.stillMotion
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import app.pokeplan.ui.theme.PixelShape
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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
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
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TickButton
import kotlinx.datetime.LocalDate

/** The due words of one row: a plain day, never a count of days late. */
internal fun choreDue(v: ChoreView, today: LocalDate): String = when (v.state) {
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

@Composable
private fun DueRow(model: AppModel, row: BaseRules.PageRow, open: Boolean, onClick: () -> Unit) {
    val today = model.store.today
    val view = row.chore
    val finished = isFinished(row)
    val overdue = if (view != null) view.state == ChoreState.OVERDUE else row.upkeep!!.schedule.nextDue < today
    val words = if (view != null) choreDue(view, today) else upkeepDue(row.upkeep!!, today)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        TickButton(
            if (finished) "Undo ${row.title}" else "Mark ${row.title} done",
            {
                val entry = view?.entry
                if (finished && entry != null) model.base.undo(entry.id)
                else if (view != null) tickChore(model, view) else tickMaintenance(model, row.upkeep!!.schedule)
            },
            done = finished,
        )
        Row(
            Modifier.weight(1f).heightIn(min = Spacing.Target).rowTap(if (open) "Hide options" else "Show options", onClick = onClick).padding(vertical = Spacing.S),
            horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(row.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
            Text(words, Modifier.widthIn(max = 140.dp), style = MaterialTheme.typography.bodyMedium, color = if (overdue) Pixel.Warning else Pixel.InkSoft, textAlign = TextAlign.End)
        }
    }
}

private fun isFinished(row: BaseRules.PageRow): Boolean = row.chore?.state == ChoreState.DONE || row.chore?.state == ChoreState.SKIPPED

private fun isLater(row: BaseRules.PageRow, today: LocalDate): Boolean =
    row.chore?.state == ChoreState.UPCOMING || row.upkeep?.let { it.schedule.nextDue > today } == true

/** Chores and upkeep in one list by area (`MODULES/BASE.md`, "How the pages look"). */
@Composable
internal fun ChoresPage(model: AppModel, focus: String?, onOpen: (String) -> Unit) {
    val data = model.baseData
    var openId by remember { mutableStateOf(focus) }
    val groups = BaseRules.choresPage(data, model.store.today, app.pokeplan.ui.AppFormats.weekStart)
    if (groups.isEmpty()) {
        PixelTitle(if (data.chores.isEmpty()) "No chores yet" else "Nothing on the list")
        if (data.chores.isEmpty()) ExampleChips(BaseRules.STARTER_CHORES) { t ->
            val out = model.base.addChore(t)
            if (out.record != null) model.saved() else model.refused(out.refused ?: "Could not save. Try again.")
        }
    }
    val today = model.store.today
    @Composable
    fun areas(keep: (BaseRules.PageRow) -> Boolean) = groups.forEach { (area, all) ->
        val rows = all.filter(keep)
        if (rows.isNotEmpty()) SectionGroup {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                SectionLabel(area, Modifier.weight(1f))
                val areaId = data.areas.firstOrNull { it.name == area }?.id
                BaseRules.lastDoneIn(data, areaId)?.let { Text("Last done ${it.short()}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
            }
            rows.forEachIndexed { i, row ->
                if (i > 0) Rule()
                androidx.compose.runtime.key(row.id) {
                    app.pokeplan.ui.screens.SwipeRow(
                        { row.chore?.let { deleteWithUndo(model, it.chore) } ?: deleteWithUndo(model, row.upkeep!!.schedule) },
                        if (row.chore != null) "Delete chore" else "Delete upkeep", model.stillMotion(),
                    ) {
                        DueRow(model, row, openId == row.id) { if (row.chore != null) onOpen(row.id) else openId = if (openId == row.id) null else row.id }
                    }
                    if (openId == row.id && row.upkeep != null) ScheduleOptions(model, row.upkeep!!.schedule) { openId = null }
                }
            }
        }
    }
    val every = groups.flatMap { it.second }
    val later = every.filter { !isFinished(it) && isLater(it, today) }
    val done = every.filter { isFinished(it) }
    if (every.isNotEmpty() && later.size + done.size == every.size) PixelTitle("Nothing due")
    areas { !isFinished(it) && !isLater(it, today) }
    if (later.isNotEmpty()) Accordion("Not due yet", count = later.size, startOpen = later.any { it.id == focus }) {
        SectionGroup { areas { !isFinished(it) && isLater(it, today) } }
    }
    if (done.isNotEmpty()) Accordion("Done", count = done.size) {
        SectionGroup { areas { isFinished(it) } }
    }
    RecordRow(
        "Done before", trail = { app.pokeplan.ui.Glyph("chevron-right", Pixel.InkSoft, size = Spacing.L) },
        onClick = { model.baseSection = BaseSection.HISTORY },
    )
}

@Composable
private fun SupplyRow(model: AppModel, s: Supply, onList: Boolean, onOpen: () -> Unit) {
    val home = model.base
    val low = BaseRules.isLow(s)
    fun step(delta: Long) {
        val before = model.baseData
        if (home.adjust(s.id, delta) == null) { model.haptic(); model.offerUndo("Stock: ${s.name}", home.undoTo(before)) }
    }
    val quantity = s.quantityMilli
    CountRow(
        s.name, if (low) (if (onList) "Low, on the list" else "Low") else s.unit, warn = low, amount = quantity,
        onLess = { step(-BaseStore.ONE) }, onMore = { step(BaseStore.ONE) },
        onClick = onOpen, onClickLabel = "Open",
    ) { PixelButton("Count", onOpen, color = Pixel.InkSoft, compact = true) }
}

/** A name with its count and the minus and plus beside it, as drawn. Not a [RecordRow], which drops keys this wide under the text. */
@Composable
private fun CountRow(
    name: String, detail: String, amount: Long?, onLess: () -> Unit, onMore: () -> Unit, warn: Boolean = false,
    onClick: (() -> Unit)? = null, onClickLabel: String? = null, uncounted: @Composable () -> Unit = {},
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        val tap = if (onClick == null) Modifier else Modifier.rowTap(onClickLabel, onClick = onClick)
        Column(Modifier.weight(1f).heightIn(min = Spacing.Target).then(tap).padding(vertical = Spacing.S)) {
            Text(name, style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
            if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodyMedium, color = if (warn) Pixel.Warning else Pixel.InkSoft)
        }
        if (amount == null) uncounted()
        else {
            PixelButton("−", onLess, Modifier.widthIn(min = Spacing.Target).semantics { contentDescription = "One less $name" }, Pixel.InkSoft, enabled = amount >= BaseStore.ONE, compact = true)
            Text(Quantity.format(amount), Modifier.widthIn(min = 40.dp), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
            PixelButton("+", onMore, Modifier.widthIn(min = Spacing.Target).semantics { contentDescription = "One more $name" }, Pixel.InkSoft, compact = true)
        }
    }
}

/** Supplies by area with a count on each row, and the way to the shopping list. */
@Composable
internal fun StockPage(model: AppModel, onOpen: (String) -> Unit) {
    val home = model.base
    val data = model.baseData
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
                    app.pokeplan.ui.screens.SwipeRow({ deleteWithUndo(model, s) }, "Delete supply", model.stillMotion()) {
                        SupplyRow(model, s, s.id in onList) { onOpen(s.id) }
                    }
                }
            }
        }
    }
    ArchivedRecords(data.supplies.filter { it.archived }, showArchived, { showArchived = !showArchived }, { it.name }, accent, { home.setSupplyArchived(it.id, false) }, model.stillMotion()) { deleteWithUndo(model, it) }
}

val LocalShareText = staticCompositionLocalOf<((String) -> Unit)?> { null }

/** What the Shopping page holds between its body and the keys at its foot: whether Put away is asking for amounts, and those amounts. */
internal class ShoppingState {
    var asking by mutableStateOf(false)
    val amounts = mutableStateMapOf<String, Long>()
}

private fun putAway(model: AppModel, state: ShoppingState) {
    val before = model.baseData
    val count = before.basket.size
    val refusal = model.base.putAway(state.amounts.toMap())
    if (refusal != null) { model.refused(refusal); return }
    state.asking = false
    state.amounts.clear()
    model.haptic()
    model.offerUndo("Put away: $count", model.base.undoTo(before))
}

@Composable
internal fun RowScope.ShoppingFoot(model: AppModel, state: ShoppingState) {
    val data = model.baseData
    val clipboard = LocalClipboardManager.current
    val share = LocalShareText.current
    if (state.asking) app.pokeplan.ui.screens.UpTo { state.asking = false; state.amounts.clear() }
    if (state.asking) {
        PixelButton("Save", { putAway(model, state) }, Modifier.weight(1f), accent, main = true)
    } else {
        val count = data.basket.size
        PixelButton(if (share != null) "Share list" else "Copy list", {
            val text = BaseRules.restockText(data)
            if (share != null) share(text) else { clipboard.setText(AnnotatedString(text)); model.say("Copied the shopping list.") }
        }, Modifier.weight(1f), Pixel.InkSoft, enabled = BaseRules.restockList(data).isNotEmpty())
        PixelButton(if (count > 0) "Put away $count" else "Put away", {
            val ticked = BaseRules.restockList(data).filter { BaseRules.basketKey(it) in data.basket }
            // With no supply to count there is nothing to ask.
            if (ticked.any { it.supply != null }) state.asking = true else putAway(model, state)
        }, Modifier.weight(1f), accent, enabled = count > 0, main = true)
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
            CountRow(line.name, supply.unit, amount, onLess = { state.amounts[key] = amount - BaseStore.ONE }, onMore = { state.amounts[key] = amount + BaseStore.ONE })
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
    fun add() {
        if (name.isBlank()) return
        if (home.addRestock(name, supplyId) == null) refused = model.warned("That supply is already on the list.")
        else { name = ""; supplyId = null; refused = null; model.saved() }
    }
    FormGroup {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
            PixelField(
                name, { name = it.take(BaseRules.TITLE_MAX) }, Modifier.weight(1f), placeholder = "Add something", singleLine = true,
                keyboardOptions = wordKeys.copy(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { add() }),
            )
            PixelButton("Add", { add() }, color = accent, enabled = name.isNotBlank(), main = true)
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
        val lines = group.lines.filter { BaseRules.basketKey(it) !in data.basket }
        if (lines.isNotEmpty()) SectionGroup {
            SectionLabel(group.title)
            lines.forEachIndexed { i, line ->
                if (i > 0) Rule()
                androidx.compose.runtime.key(BaseRules.basketKey(line)) { ShoppingLine(model, line, ticked = false) }
            }
        }
    }
    val basket = groups.flatMap { it.lines }.filter { BaseRules.basketKey(it) in data.basket }
    if (basket.isNotEmpty()) SectionGroup {
        SectionLabel("In the basket, ${basket.size}")
        basket.forEachIndexed { i, line ->
            if (i > 0) Rule()
            androidx.compose.runtime.key(BaseRules.basketKey(line)) { ShoppingLine(model, line, ticked = true) }
        }
    }
}

@Composable
private fun ShoppingLine(model: AppModel, line: RestockLine, ticked: Boolean) {
    val home = model.base
    val data = model.baseData
    val key = BaseRules.basketKey(line)
    val entry = line.entry
    val recipe = entry?.recipeId?.let { id -> data.recipes.firstOrNull { it.id == id }?.name }
    val detail = recipe?.let { "for $it" } ?: line.supply?.quantityMilli?.let { "${Quantity.format(it)} left" }
    fun toggle() = home.setInBasket(key, !ticked)
    val clear: (() -> Unit)? = if (entry == null || line.low) null else {
        {
            val before = model.baseData
            home.removeRestock(entry.id)
            model.offerUndo("Cleared: ${line.name}", home.undoTo(before))
        }
    }
    @Composable
    fun row() {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            TickButton(if (ticked) "Take ${line.name} out of the basket" else "Put ${line.name} in the basket", ::toggle, done = ticked)
            Row(
                Modifier.weight(1f).heightIn(min = Spacing.Target).rowTap(if (ticked) "Take out of the basket" else "Put in the basket", onClick = ::toggle).padding(vertical = Spacing.S),
                horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    line.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
                    color = if (ticked) Pixel.InkSoft else Pixel.Ink, textDecoration = if (ticked) TextDecoration.LineThrough else null,
                )
                if (detail != null) Text(detail, Modifier.widthIn(max = 140.dp), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, textAlign = TextAlign.End)
            }
            if (clear != null) app.pokeplan.ui.theme.PixelIconButton("close", "Clear ${line.name} from the list", clear, Pixel.InkSoft)
        }
    }
    if (clear == null) row()
    else app.pokeplan.ui.screens.SwipeRow(clear, "Clear ${line.name} from the list", model.stillMotion()) { row() }
}

/** Behind "Done before": what is paused, what was done, and what is archived. Nothing here is due. */
@Composable
private fun DoneByWeek(weeks: List<Pair<kotlinx.datetime.LocalDate, Int>>) {
    SectionGroup {
        SectionLabel("Done each week")
        val max = (weeks.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
        Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
            weeks.forEachIndexed { i, (start, count) ->
                val now = i == weeks.lastIndex
                Column(
                    Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = "${if (now) "This week" else "Week of ${start.short()}"}: $count done" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("$count", style = MaterialTheme.typography.labelMedium)
                    Box(Modifier.fillMaxWidth().height((96 * count / max + 4).dp).background(accent, PixelShape))
                    Text(if (now) "now" else app.pokeplan.ui.AppFormats.dayMonth(start), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun DoneBeforePage(model: AppModel) {
    val home = model.base
    val data = model.baseData
    val today = model.store.today
    var showArchived by remember { mutableStateOf(false) }
    val pausedChores = BaseRules.views(data, today, app.pokeplan.ui.AppFormats.weekStart).filter { it.state == ChoreState.PAUSED }
    val pausedUpkeep = BaseRules.schedules(data, today).filter { it.schedule.status == RecordStatus.PAUSED }
    var openId by remember { mutableStateOf<String?>(null) }
    if (pausedChores.isNotEmpty() || pausedUpkeep.isNotEmpty()) SectionGroup {
        SectionLabel("Paused")
        pausedChores.forEach { v ->
            androidx.compose.runtime.key(v.chore.id) {
                app.pokeplan.ui.screens.SwipeRow({ deleteWithUndo(model, v.chore) }, "Delete chore", model.stillMotion()) {
                    RecordRow(v.chore.title, trail = { PixelButton("Resume", { home.setChoreStatus(v.chore.id, RecordStatus.ACTIVE) }, color = Pixel.InkSoft, compact = true) }, onClick = { openId = if (openId == v.chore.id) null else v.chore.id }, onClickLabel = "Show options")
                }
                if (openId == v.chore.id) ChoreOptions(model, v, today) { openId = null }
            }
        }
        pausedUpkeep.forEach { v ->
            androidx.compose.runtime.key(v.schedule.id) {
                app.pokeplan.ui.screens.SwipeRow({ deleteWithUndo(model, v.schedule) }, "Delete upkeep", model.stillMotion()) {
                    RecordRow(v.schedule.title, trail = { PixelButton("Resume", { home.setScheduleStatus(v.schedule.id, RecordStatus.ACTIVE) }, color = Pixel.InkSoft, compact = true) }, onClick = { openId = if (openId == v.schedule.id) null else v.schedule.id }, onClickLabel = "Show options")
                }
                if (openId == v.schedule.id) ScheduleOptions(model, v.schedule) { openId = null }
            }
        }
    }
    DoneByWeek(BaseRules.doneByWeek(data, today, app.pokeplan.ui.AppFormats.weekStart))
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
        ArchivedRecords(data.chores.filter { it.status == RecordStatus.ARCHIVED }, showArchived, { showArchived = !showArchived }, { it.title }, accent, { home.setChoreStatus(it.id, RecordStatus.ACTIVE) }, model.stillMotion()) { deleteWithUndo(model, it) }
    }
    UpkeepHistory(model)
}
