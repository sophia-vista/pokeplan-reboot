package app.pokeplan.ui.base

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.app.base.BaseStore
import app.pokeplan.base.Asset
import app.pokeplan.base.BaseRules
import app.pokeplan.base.ChoreState
import app.pokeplan.base.ChoreView
import app.pokeplan.base.EntryStatus
import app.pokeplan.base.Quantity
import app.pokeplan.base.RecordStatus
import app.pokeplan.base.Supply
import app.pokeplan.base.WarrantyState
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.FormHeadline
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.SectionGroup
import app.pokeplan.ui.screens.SettingLine
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TickButton
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus

private const val DAYS_SHOWN = 14

@Composable
private fun Caption(text: String, modifier: Modifier = Modifier) {
    if (text.isNotEmpty()) Text(text, modifier, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
}

/** A record page's less-used keys, so nothing the list once offered is lost. */
@Composable
private fun More(id: String, content: @Composable () -> Unit) {
    var open by remember(id) { mutableStateOf(false) }
    FormDisclosure("More", open, { open = !open }) { content() }
}

/** Done and Skip for a chore that is waiting. */
@Composable
internal fun RowScope.ChoreFoot(model: AppModel, v: ChoreView) {
    val waiting = v.state != ChoreState.DONE && v.state != ChoreState.SKIPPED && v.state != ChoreState.PAUSED
    PixelButton("Done", { tickChore(model, v) }, Modifier.weight(1f), accent, enabled = waiting, main = true)
    PixelButton("Skip today", { model.base.skip(v.chore.id) }, Modifier.weight(1f), Pixel.InkSoft, enabled = waiting)
}

/** One chore: when it is due and was last done, its last 14 days without a judgement, then its settings. */
@Composable
internal fun ChorePage(model: AppModel, v: ChoreView, onEdit: () -> Unit, onGone: () -> Unit) {
    val home = model.base
    val data = model.baseData
    val today = model.store.today
    val chore = v.chore
    val done = BaseRules.history(data, chore.id).filter { it.status == EntryStatus.DONE }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        FormHeadline(choreDue(v, today))
        Caption(done.firstOrNull()?.let { last ->
            val day = when (last.day) { today -> "today"; today.minus(1, DateTimeUnit.DAY) -> "yesterday"; else -> last.day.short() }
            "Last done $day" + if (last.atMillis > 0) ", ${home.timeOf(last.atMillis)}" else ""
        } ?: "Not done yet")
    }
    val days = done.map { it.day }.toSet()
    val window = (DAYS_SHOWN - 1 downTo 0).map { today.minus(it, DateTimeUnit.DAY) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Caption("Last $DAYS_SHOWN days")
        Row(
            Modifier.fillMaxWidth().semantics { contentDescription = "Done on ${window.count { it in days }} of the last $DAYS_SHOWN days" },
            horizontalArrangement = Arrangement.spacedBy(Spacing.XS),
        ) {
            window.forEach { day -> Box(Modifier.weight(1f).height(32.dp).background(if (day in days) accent else Pixel.Border)) }
        }
    }
    Column {
        SettingLine("Repeats", repeatText(chore.recurrence).ifEmpty { "Does not repeat" }, onEdit)
        SettingLine("Area", areaName(data, chore.areaId).orEmpty(), onEdit, placeholder = "Everywhere")
        if (chore.status == RecordStatus.ACTIVE) SettingLine("Reminder", if (chore.remind) "On" else "Off", { home.setChoreRemind(chore.id, !chore.remind) })
        SettingLine("Note", chore.instructions, onEdit, placeholder = "Add")
    }
    More(chore.id) { ChoreOptions(model, v, today, page = true, onDone = { if (model.baseData.chores.none { it.id == chore.id && it.status != RecordStatus.ARCHIVED }) onGone() }) }
}

/** One supply: what is left in large figures, whether it is low, its settings, then its last changes. */
@Composable
internal fun SupplyPage(model: AppModel, s: Supply, onEdit: () -> Unit, onGone: () -> Unit) {
    val home = model.base
    val data = model.baseData
    fun step(delta: Long) {
        val before = model.baseData
        if (home.adjust(s.id, delta) == null) { model.haptic(); model.offerUndo("Stock: ${s.name}") { home.restore(before) } }
    }
    val quantity = s.quantityMilli
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Caption(areaName(data, s.areaId).orEmpty())
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.L), verticalAlignment = Alignment.CenterVertically) {
            PixelButton("−", { step(-BaseStore.ONE) }, Modifier.widthIn(min = 64.dp).semantics { contentDescription = "One less ${s.name}" }, Pixel.InkSoft, enabled = quantity != null && quantity >= BaseStore.ONE)
            Text(quantity?.let(Quantity::format) ?: "?", Modifier.widthIn(min = 72.dp), style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
            PixelButton("+", { step(BaseStore.ONE) }, Modifier.widthIn(min = 64.dp).semantics { contentDescription = "One more ${s.name}" }, Pixel.InkSoft, enabled = quantity != null)
        }
        Caption(if (quantity == null) "Not counted yet. Use Adjust stock under More." else "${s.unit} left".trim())
        if (BaseRules.isLow(s)) {
            val listed = s.id in BaseRules.restockList(data).mapNotNull { it.supply?.id }
            Text(if (listed) "Low. It is on your shopping list." else "Low.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Warning)
        }
    }
    Column {
        SettingLine("Low at", s.lowMilli?.let { "${Quantity.format(it)} ${s.unit}".trim() }.orEmpty(), onEdit, placeholder = "Not set")
        SettingLine("Area", areaName(data, s.areaId).orEmpty(), onEdit, placeholder = "Everywhere")
        SettingLine("Unit", s.unit, onEdit, placeholder = "Add")
    }
    val changes = home.recentAdjustments(s.id)
    if (changes.isNotEmpty()) SectionGroup {
        SectionLabel("Lately")
        changes.take(10).forEachIndexed { i, a ->
            if (i > 0) Rule()
            RecordRow(
                a.reason.ifBlank { "Changed" }, home.dayOf(a.atMillis).short(),
                trail = { Caption(a.afterMilli?.let { "${Quantity.format(it)} left" } ?: "Not counted") },
            )
        }
    }
    More(s.id) { SupplyOptions(model, s, onShopping = { model.baseSection = BaseSection.SHOPPING }, page = true, onDone = { if (model.baseData.supplies.none { it.id == s.id && !it.archived }) onGone() }) }
}

/** Log care and Add care at the foot of an item's page. */
@Composable
internal fun RowScope.ItemFoot(onLog: () -> Unit, onAdd: () -> Unit) {
    PixelButton("Log care", onLog, Modifier.weight(1f), accent, main = true)
    PixelButton("Add care", onAdd, Modifier.weight(1f), Pixel.InkSoft)
}

/** One item: its warranty first, then its next care with a tick, what was done before, and its details. */
@Composable
internal fun ItemPage(model: AppModel, a: Asset, onEdit: () -> Unit, onGone: () -> Unit) {
    val data = model.baseData
    val today = model.store.today
    Caption(listOfNotNull(areaName(data, a.areaId), listOf(a.brand, a.model).filter { it.isNotBlank() }.joinToString(" ").takeIf { it.isNotBlank() }).joinToString(", "))
    data.warranties.filter { it.assetId == a.id }.minByOrNull { it.expiryDay ?: LocalDate(9999, 12, 31) }?.let { w ->
        val state = BaseRules.warrantyState(w, today)
        val left = w.expiryDay?.let { today.daysUntil(it) }
        val headline = when {
            state == WarrantyState.ENDING && left != null -> if (left == 0) "Warranty ends today" else "Warranty ends in $left ${if (left == 1) "day" else "days"}"
            left != null && left < 0 -> "Warranty ended"
            else -> "Covered by warranty"
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).background(Pixel.Panel)) {
            Box(Modifier.width(Spacing.XS).fillMaxHeight().background(if (state == WarrantyState.ENDING) Pixel.Warning else accent))
            Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text(headline, style = MaterialTheme.typography.titleMedium)
                Caption(listOfNotNull(w.provider.takeIf { it.isNotBlank() }, w.expiryDay?.let { "until ${it.short()}" }).joinToString(", "))
            }
        }
    }
    val care = BaseRules.schedules(data, today).filter { it.schedule.assetId == a.id && it.schedule.status == RecordStatus.ACTIVE }
    if (care.isNotEmpty()) SectionGroup {
        SectionLabel("Next care")
        care.forEachIndexed { i, v ->
            if (i > 0) Rule()
            val due = v.schedule.nextDue
            RecordRow(
                v.schedule.title,
                listOfNotNull(if (due < today) "Due since ${due.short()}" else if (due == today) "Due today" else "Due ${due.short()}", repeatText(v.schedule.recurrence).takeIf { it.isNotEmpty() }).joinToString(", "),
                lead = { TickButton("Mark ${v.schedule.title} done", { tickMaintenance(model, v.schedule) }, Pixel.InkSoft) },
            )
        }
    }
    var openRecord by remember(a.id) { mutableStateOf<String?>(null) }
    var editingRecord by remember(a.id) { mutableStateOf<String?>(null) }
    val history = BaseRules.maintenanceHistory(data, a.id).take(10)
    if (history.isNotEmpty()) SectionGroup {
        SectionLabel("Done before")
        history.forEachIndexed { i, r ->
            if (i > 0) Rule()
            RecordRow(
                r.title, listOfNotNull(r.day.short(), r.notes.takeIf { it.isNotBlank() }).joinToString(", "),
                trail = { Caption(r.cost) },
                onClick = { openRecord = if (openRecord == r.id) null else r.id; editingRecord = null }, onClickLabel = if (openRecord == r.id) "Hide options" else "Show options",
            )
            if (openRecord == r.id && editingRecord != r.id) RowKeys({ editingRecord = r.id }, null)
            if (editingRecord == r.id) MaintenanceRecordForm(model, r) { editingRecord = null; openRecord = null }
        }
    }
    Column {
        SectionLabel("Details")
        SettingLine("Serial no.", a.serial, onEdit, placeholder = "Add")
        SettingLine("Bought", a.purchaseDay?.short().orEmpty(), onEdit, placeholder = "Add")
        SettingLine("Category", a.category, onEdit, placeholder = "Add")
        SettingLine("Notes", a.notes, onEdit, placeholder = "Add")
    }
    More(a.id) { AssetDetail(model, a, page = true, onDone = { if (model.baseData.assets.none { it.id == a.id && !it.archived }) onGone() }) }
}
