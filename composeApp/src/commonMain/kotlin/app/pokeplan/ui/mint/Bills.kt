package app.pokeplan.ui.mint

import app.pokeplan.ui.Sfx
import app.pokeplan.ui.screens.FormSetting
import app.pokeplan.ui.screens.Rule
import app.pokeplan.kit.Calendars
import app.pokeplan.ui.screens.kept
import app.pokeplan.ui.screens.formDraft
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.plan.EventTitleField
import app.pokeplan.ui.integrations.BILL_EVENT_TITLE
import app.pokeplan.ui.integrations.startEvent
import app.pokeplan.ui.integrations.canStart
import app.pokeplan.ui.integrations.LinkedRecordsSection
import app.pokeplan.integrations.RecordRef
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import app.pokeplan.mint.AccountStatus
import app.pokeplan.mint.CategoryKind
import app.pokeplan.mint.Frequency
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.Money
import app.pokeplan.mint.Occurrence
import app.pokeplan.mint.OccurrenceState
import app.pokeplan.mint.PlanStatus
import app.pokeplan.mint.SettleStatus
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Report
import androidx.compose.runtime.LaunchedEffect
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.DecimalField
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.ToggleRow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.FormBox
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.FormDivider
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.SectionGroup
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.screens.stillMotion

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BillsView(model: AppModel, openInstallments: Boolean = false, startAdding: Boolean = false, startIncome: Boolean = false, startFrequency: Frequency = Frequency.MONTHLY, startManage: Boolean = false) {
    val mint = model.mint
    val data = model.mintData
    val today = model.store.today
    var editId by remember { mutableStateOf<String?>(null) }
    var editName by remember { mutableStateOf("") }
    var editAmount by remember { mutableStateOf<String?>(null) }
    var editFirst by remember { mutableStateOf<LocalDate?>(null) }
    var editFrequency by remember { mutableStateOf(Frequency.MONTHLY) }
    var editDay1 by remember { mutableStateOf("15") }
    var editDay2 by remember { mutableStateOf("30") }
    var editWorkday by remember { mutableStateOf(false) }
    var editEstimate by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var openKey by remember { mutableStateOf<String?>(null) }
    var partial by remember { mutableStateOf<String?>(null) }
    val hide = data.settings.hideValues
    var paidOn by remember { mutableStateOf<LocalDate?>(null) }
    var manage by remember { mutableStateOf(startManage) }
    var showSettled by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(startAdding) }
    var moreEditBill by remember { mutableStateOf(false) }
    val page = LocalMintPage.current
    val alone = page != null && manage
    fun startEdit(b: app.pokeplan.mint.Bill) {
        editId = b.id; editName = b.name; editAmount = null; editFirst = b.firstDue; editFrequency = b.frequency
        MintRules.semiDays(b).let { d -> editDay1 = d.getOrElse(0) { 15 }.toString(); editDay2 = d.getOrElse(1) { 30 }.toString() }; editWorkday = b.workday; editEstimate = b.estimate
    }
    fun openAll() {
        if (page == null) manage = !manage else { page.plansBack = model.mintPlansTab; model.mintPlansTab = 3 }
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (alone) page?.editBill?.let { id -> data.bills.firstOrNull { it.id == id }?.let { startEdit(it) }; page.editBill = null }
    }
    val wanted = remember { model.openRequest?.takeIf { it.module == RecordRef.BILL }?.id }
    androidx.compose.runtime.LaunchedEffect(wanted) {
        if (wanted == null) return@LaunchedEffect
        model.openRequest = null
        val o = MintRules.upcoming(data, today, 45).firstOrNull { it.bill.id == wanted }
        val b = data.bills.firstOrNull { it.id == wanted }
        if (o != null) {
            openKey = o.bill.id + o.dueDay
            partial = null
        } else if (b != null) {
            if (page == null) { manage = true; startEdit(b) } else { page.editBill = b.id; openAll() }
        }
    }
    fun settle(o: Occurrence, status: SettleStatus, paid: Long, label: String) {
        val before = model.mintData
        if (mint.settle(o.bill.id, o.dueDay, status, paid, paidDay = paidOn ?: defaultReceivedDay(o, today))) {
            paidOn = null; openKey = null
            if (status == SettleStatus.SKIPPED) model.offerUndo("$label: ${o.bill.name}", mint.undoTo(before))
            else model.done("$label: ${o.bill.name}", Sfx.BOUGHT, mint.undoTo(before))
        }
    }
    fun pay(o: Occurrence, amount: Long, from: String?) {
        val before = model.mintData
        val day = paidOn ?: defaultReceivedDay(o, today)
        val total = amount + (o.payment?.takeIf { it.status == SettleStatus.PARTIAL }?.paidMinor ?: 0L)
        val expected = o.bill.expectedMinor.takeIf { !o.bill.estimate }
        val status = if (expected == null) SettleStatus.PAID else SettleStatus.PARTIAL
        val verb = if (o.bill.income) "Received" else "Paid"
        val label = if (expected != null && total < expected) (if (o.bill.income) "Part received" else "Part paid") else verb
        if (from == null) {
            if (!mint.settle(o.bill.id, o.dueDay, status, total, paidDay = day)) return
        } else {
            val out = mint.settleAndRecord(o.bill.id, o.dueDay, amount, from, day)
            val tx = out.record ?: return model.refused(out.refused ?: "Check the amount.")
            mint.settle(o.bill.id, o.dueDay, status, total, tx.id, day)
        }
        paidOn = null; openKey = null
        model.done((if (from == null) label else "$label and recorded") + ": ${o.bill.name}", Sfx.BOUGHT, mint.undoTo(before))
    }
    fun delete(b: app.pokeplan.mint.Bill) {
        val before = model.mintData
        mint.deleteBill(b.id)
        model.offerUndo("Deleted: ${b.name}", mint.undoTo(before))
    }
    val currency = data.settings.currency
    val upcoming = MintRules.upcoming(data, today, 45).distinctBy { it.bill.id }
    if (!alone) SectionGroup {
    if (upcoming.isNotEmpty()) Column {
            upcoming.forEachIndexed { i, o ->
                val key = o.bill.id + o.dueDay
                if (i > 0 && openKey != key && openKey != upcoming[i - 1].let { it.bill.id + it.dueDay }) Rule()
                BoxedWhen(openKey == key) {
                OccurrenceRow(model, o, openKey == key) { openKey = if (openKey == key) null else key; partial = null; paidOn = null }
                if (openKey == key) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.padding(bottom = Spacing.S)) {
                    val inc = o.bill.income
                    val full = o.remainingMinor ?: o.bill.expectedMinor
                    val entered = amountEdited(partial, full, o.bill.currency, hide)
                    val accounts = data.accounts.filter { it.status == AccountStatus.ACTIVE && it.currency == o.bill.currency }
                    val amountRow = if (inc) "Received" else "Paid"
                    var from by remember { mutableStateOf(o.bill.accountId?.takeIf { id -> accounts.any { it.id == id } }) }
                    var editing by remember { mutableStateOf(amountRow.takeIf { full == null }) }
                    var more by remember { mutableStateOf(false) }
                    val day = paidOn ?: defaultReceivedDay(o, today)
                    Column {
                        val typed = partial
                        val value = if (typed == null || untouched(typed, hide)) full?.let { mint.show(it, o.bill.currency) }.orEmpty() else entered?.let { mint.show(it, o.bill.currency) } ?: typed
                        FormSetting(amountRow, value, editing, { editing = it }) {
                            DecimalField(
                                amountShown(partial, full, o.bill.currency, hide), { partial = it }, 16, Modifier.fillMaxWidth(),
                                label = (if (inc) "Amount received" else "Amount paid") + (o.bill.expectedMinor?.takeIf { o.bill.estimate }?.let { " (estimate ${mint.show(it, o.bill.currency)})" } ?: ""),
                                large = true, prefix = o.bill.currency, placeholder = if (hide && full != null) HIDDEN_AMOUNT else "0.00",
                            )
                        }
                        FormSetting("On", if (day == today) "Today" else day.short(), editing, { editing = it }) {
                            PixelDateField(day, today, ModuleAccent.MINT.accent, { paidOn = it }, presets = listOf("Today" to 0, "Yesterday" to -1), max = today)
                        }
                        if (accounts.isNotEmpty()) FormSetting(if (inc) "Put it in" else "Take it from", accounts.firstOrNull { it.id == from }?.name ?: "No account", editing, { editing = it }) {
                            PixelDropdown(listOf<String?>(null) + accounts.map { it.id }, from, { id -> accounts.firstOrNull { it.id == id }?.name ?: "No account" }, { from = it; editing = null }, Modifier.fillMaxWidth(), key = accent)
                        }
                    }
                    val account = from?.takeIf { id -> accounts.any { it.id == id } }
                    PixelButton(if (inc) "Received" else "Paid", { entered?.let { pay(o, it, account) } }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent, enabled = entered != null, compact = true, main = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        PixelButton("Skip", { settle(o, SettleStatus.SKIPPED, 0, "Skipped") }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                        PixelButton(if (more) "Less" else "More", { more = !more }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    }
                    if (more) {
                        if (full != null && !o.bill.estimate) PixelButton(
                            if (inc) "Part received" else "Part",
                            { if (entered != null && entered < full) pay(o, entered, account) else editing = amountRow },
                            Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true,
                        )
                        if (o.payment != null) PixelButton("Undo", { val before = model.mintData; mint.unsettle(o.bill.id, o.dueDay); openKey = null; model.offerUndo("Unsettled: ${o.bill.name}", mint.undoTo(before)) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                        LinkedRecordsSection(model, RecordRef(RecordRef.BILL, o.bill.id), listOf(RecordRef.MEMORY, RecordRef.EVENT, RecordRef.JOURNAL, RecordRef.CHORE))
                        if (canStart(model, app.pokeplan.ui.screens.Module.PLAN)) PixelButton(
                            "Add to calendar", { startEvent(model, RecordRef(RecordRef.BILL, o.bill.id), BILL_EVENT_TITLE, o.dueDay) },
                            Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true,
                        )
                    }
                }
                }
            }
    }
    CardStatementsDueBox(model)
    InstallmentsDueBox(model, openInstallments)
    val settled = MintRules.settled(data, today)
    if (settled.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            TextLink(if (showSettled) "Hide settled" else "Settled lately (${settled.size})", { showSettled = !showSettled; openKey = null })
            if (showSettled) settled.forEachIndexed { i, o ->
                val key = "settled" + o.bill.id + o.dueDay
                if (i > 0 && openKey != key && openKey != settled[i - 1].let { "settled" + it.bill.id + it.dueDay }) Rule()
                val p = o.payment
                BoxedWhen(openKey == key) {
                OccurrenceRow(model, o, openKey == key, paid = true) {
                    openKey = if (openKey == key) null else key
                    partial = null
                    paidOn = p?.settledDay
                }
                if (openKey == key) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.padding(bottom = Spacing.S)) {
                    val prefill = p?.takeIf { it.status != SettleStatus.SKIPPED }?.paidMinor ?: o.bill.expectedMinor
                    val minor = amountEdited(partial, prefill, o.bill.currency, hide)
                    val inc = o.bill.income
                    DecimalField(amountShown(partial, prefill, o.bill.currency, hide), { partial = it }, 16, Modifier.fillMaxWidth(), label = if (inc) "Amount received" else "Amount paid", large = true, prefix = o.bill.currency, placeholder = if (hide && prefill != null) HIDDEN_AMOUNT else "0.00")
                    var line by remember(key) { mutableStateOf<String?>(null) }
                    val settledOn = paidOn ?: today
                    Column {
                        FormSetting(if (inc) "Received on" else "Settled on", if (settledOn == today) "Today" else settledOn.short(), line, { line = it }) {
                            PixelDateField(settledOn, today, ModuleAccent.MINT.accent, { paidOn = it }, presets = listOf("Today" to 0, "Yesterday" to -1), max = today)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        PixelButton(if (inc) "Received" else "Paid", { minor?.let { settle(o, SettleStatus.PAID, it, if (inc) "Received" else "Paid") } }, Modifier.weight(1f), ModuleAccent.MINT.accent, enabled = minor != null, compact = true)
                        if (o.bill.expectedMinor != null) PixelButton(if (inc) "Part received" else "Part", { minor?.let { settle(o, SettleStatus.PARTIAL, it, if (inc) "Part received" else "Part paid") } }, Modifier.weight(1f), Pixel.InkSoft, enabled = minor != null, compact = true)
                        if (o.state != OccurrenceState.SKIPPED) PixelButton("Skip", { settle(o, SettleStatus.SKIPPED, 0, "Skipped") }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                        PixelButton("Undo", { val before = model.mintData; mint.unsettle(o.bill.id, o.dueDay); openKey = null; model.offerUndo("Unsettled: ${o.bill.name}", mint.undoTo(before)) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    }
                }
                }
            }
    }
    }
    SectionGroup {
    if (!adding && page == null) {
        PixelButton("Add bill or income", { adding = true }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent)
    } else if (adding) MintBillForm(model, startIncome, startFrequency) { adding = false }
    if (data.bills.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (!alone) MintLine(onClick = { openAll() }, onClickLabel = if (manage) "Hide bills" else "Open all bills", trail = { app.pokeplan.ui.Glyph("chevron-right", Pixel.InkSoft, size = Spacing.L) }) {
                Text(if (manage) "Hide bills" else "All bills", style = MaterialTheme.typography.bodyLarge)
            }
            if (manage) data.bills.forEachIndexed { i, b ->
                if (i > 0) Rule()
                androidx.compose.runtime.key(b.id) {
                    app.pokeplan.ui.screens.SwipeRow({ delete(b) }, "Delete bill", model.stillMotion()) {
                        MintLine(
                            trail = { Text(b.expectedMinor?.let { (if (b.estimate) "≈ " else "") + mint.show(it, b.currency) } ?: "varies", style = MaterialTheme.typography.titleSmall) },
                            onClick = { if (editId == b.id) editId = null else startEdit(b) }, onClickLabel = "Edit",
                        ) {
                            Text(b.name, style = MaterialTheme.typography.bodyLarge)
                            Text("${if (b.income) "income, " else ""}${b.frequency.label.lowercase()}${if (b.status != PlanStatus.ACTIVE) ", ${b.status.name.lowercase()}" else ""}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                            if (b.frequency == Frequency.SEMI_MONTHLY || b.workday) {
                                val next = MintRules.upcoming(data, today, 60).filter { it.bill.id == b.id }.take(4)
                                if (next.isNotEmpty()) Text("Next: " + next.joinToString(", ") { it.payDay.short() }, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                            }
                        }
                    }
                }
                if (editId == b.id) {
                    val scheduleOpen = data.billPayments.none { it.billId == b.id }
                    val typed = editAmount
                    val minor = if (untouched(typed, hide)) b.expectedMinor else if (typed.isNullOrBlank()) null else Money.parse(typed, b.currency)
                    FormStack(Modifier.padding(bottom = Spacing.S)) {
                        PixelField(editName, { editName = it.take(MintRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Name", singleLine = true, large = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
                        var line by remember { mutableStateOf<String?>(null) }
                        Column {
                            val shownAmount = typed?.takeUnless { untouched(it, hide) }?.let { if (it.isBlank()) "" else "${b.currency} $it" } ?: b.expectedMinor?.let { mint.show(it, b.currency) }.orEmpty()
                            FormSetting("Amount", shownAmount, line, { line = it }, "Varies") {
                                DecimalField(
                                    amountShown(editAmount, b.expectedMinor, b.currency, hide), { editAmount = it }, 16, Modifier.fillMaxWidth(), label = "Amount", placeholder = if (hide && b.expectedMinor != null) HIDDEN_AMOUNT else "Varies",
                                    large = true, prefix = b.currency,
                                )
                            }
                            if (scheduleOpen) {
                                FormSetting("Repeats", editFrequency.label, line, { line = it }) {
                                    PixelDropdown(Frequency.entries.toList(), editFrequency, { it?.label ?: "" }, { f -> if (f != null) { editFrequency = f; line = null } }, Modifier.fillMaxWidth(), key = accent, label = "Repeats")
                                }
                                if (editFrequency == Frequency.SEMI_MONTHLY) FormSetting("Paydays", "$editDay1 and $editDay2", line, { line = it }) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                        PixelField(editDay1, { editDay1 = dayInput(it) }, Modifier.weight(1f), label = "Day 1", singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                                        PixelField(editDay2, { editDay2 = dayInput(it) }, Modifier.weight(1f), label = "Day 2", singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                                    }
                                }
                                FormSetting("First due", AppFormats.date(editFirst ?: b.firstDue), line, { line = it }) {
                                    PixelDateField(editFirst ?: b.firstDue, today, ModuleAccent.MINT.accent, { editFirst = it }, presets = listOf("Today" to 0, "In a week" to 7, "In a month" to 30))
                                }
                            }
                        }
                        FormDisclosure("Additional details", moreEditBill, { moreEditBill = !moreEditBill }) {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                ToggleRow("Move to a working day", editWorkday, detail = "Paid on the nearest weekday on or before, skipping holidays") { editWorkday = it }
                                if (b.income) ToggleRow("Estimated amount", editEstimate, detail = "You enter the real amount when it arrives") { editEstimate = it }
                            }
                        }
                        Text(
                            "Changes apply from the next occurrence on. An occurrence already settled keeps what was paid, and its payment record stays.",
                            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                        )
                        message?.let { Report(model, it, NoticeTone.WARNING) }
                        FormSave("Save", { if (mint.updateBill(b.copy(name = editName, expectedMinor = minor, firstDue = editFirst ?: b.firstDue, frequency = editFrequency, days = if (editFrequency == Frequency.SEMI_MONTHLY) listOf(editDay1.toIntOrNull() ?: 15, editDay2.toIntOrNull() ?: 30) else b.days, workday = editWorkday, estimate = editEstimate && b.income)).let { r -> message = r.refused; r.record != null }) editId = null }, ModuleAccent.MINT.accent, enabled = editName.isNotBlank() && (untouched(typed, hide) || typed.isNullOrBlank() || minor != null))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        PixelButton(if (b.status == PlanStatus.PAUSED) "Resume" else "Pause", { mint.setBillStatus(b.id, if (b.status == PlanStatus.PAUSED) PlanStatus.ACTIVE else PlanStatus.PAUSED) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                        if (data.settings.billReminders) PixelButton(if (b.remind) "Reminders on" else "Reminders off", { mint.setBillRemind(b.id, !b.remind) }, Modifier.weight(1f), if (b.remind) ModuleAccent.MINT.accent else Pixel.InkSoft, compact = true)
                        PixelButton("Payments", { model.mintFilterQuery = b.name; model.mintSection = MintSection.ACTIVITY }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                        PixelButton("Delete", { delete(b) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    }
                }
            }
    }
    }
}

private fun defaultReceivedDay(o: Occurrence, today: LocalDate): LocalDate = if (o.bill.income && o.payDay <= today) o.payDay else today

@Composable
private fun BoxedWhen(boxed: Boolean, content: @Composable () -> Unit) {
    if (boxed) TextBox { Column { content() } } else content()
}

@Composable
private fun OccurrenceRow(model: AppModel, o: Occurrence, open: Boolean, paid: Boolean = false, onClick: () -> Unit) {
    val amount = if (paid) o.payment?.paidMinor?.takeIf { o.state != OccurrenceState.SKIPPED } else o.remainingMinor ?: o.bill.expectedMinor
    val today = model.store.today
    fun shown(m: Long) = (if (o.bill.income) "+" else "") + (if (o.bill.estimate && !paid) "≈ " else "") + model.mint.show(m, o.bill.currency)
    val day = if (o.payDay == today) "Today" else if (o.state == OccurrenceState.OVERDUE) "Overdue" else o.payDay.short()
    val stateLabel = if (o.bill.income && o.state == OccurrenceState.PAID) "Received" else o.state.label
    MintLine(
        trail = { Text(amount?.let { shown(it) } ?: if (paid) "" else "Pay", style = MaterialTheme.typography.titleSmall) },
        onClick = onClick, onClickLabel = if (open) "Hide options" else "Show options",
    ) {
        val line = if (paid) "$stateLabel, ${o.payDay.short()}" else "$day, ${o.bill.frequency.label.lowercase()}"
        IconRow(if (o.bill.income) "amulet-coin" else "journal", o.bill.name, line)
        if (o.payDay != o.dueDay) Text("${o.payDay.short()}, for the ${Calendars.ordinal(o.dueDay.dayOfMonth)}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

@Composable
internal fun MintBillForm(model: AppModel, startIncome: Boolean = false, startFrequency: Frequency = Frequency.MONTHLY, onClose: () -> Unit) {
    val draft = model.formDraft("mint:bill:$startIncome:$startFrequency")
    @Suppress("NAME_SHADOWING") val onClose = draft.then(onClose)
    app.pokeplan.ui.screens.UpTo(onClose)
    val mint = model.mint
    val data = model.mintData
    val today = model.store.today
    val currency = data.settings.currency
    val accent = ModuleAccent.MINT.accent
    var name by draft.kept("name") { mutableStateOf("") }
    var amount by draft.kept("amount") { mutableStateOf("") }
    var frequency by draft.kept("frequency") { mutableStateOf(startFrequency) }
    var day1 by draft.kept("day1") { mutableStateOf("15") }
    var day2 by draft.kept("day2") { mutableStateOf("30") }
    var workday by draft.kept("workday") { mutableStateOf(false) }
    var estimate by draft.kept("estimate") { mutableStateOf(false) }
    var firstDue by draft.kept("firstDue") { mutableStateOf<LocalDate?>(null) }
    var incomeNew by draft.kept("incomeNew") { mutableStateOf(startIncome) }
    var more by draft.kept("more") { mutableStateOf(false) }
    var incomeCategory by draft.kept("incomeCategory") { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var editing by draft.kept("editing") { mutableStateOf<String?>(null) }
    MintTitle(if (incomeNew) "Add income" else "Add bill")
    FormStack {
        EventTitleField(name, "Name") { name = it.take(MintRules.NAME_MAX) }
        Column {
            FormSetting("Kind", if (incomeNew) "Income expected" else "Bill to pay", editing, { editing = it }) {
                PixelChoice(listOf(false, true), incomeNew, { if (it == true) "Income expected" else "Bill to pay" }, { if (it != null) { incomeNew = it; if (!it) incomeCategory = null; editing = null } }, key = accent)
            }
            val amountLabel = if (incomeNew) "Expected amount" else "Amount"
            FormSetting(amountLabel, if (amount.isBlank()) "" else "$currency $amount", editing, { editing = it }, "Varies") {
                DecimalField(amount, { amount = it }, 16, Modifier.fillMaxWidth(), label = amountLabel, placeholder = "Varies", large = true, prefix = currency)
            }
            FormSetting("Repeats", frequency.label, editing, { editing = it }) {
                PixelDropdown(Frequency.entries.toList(), frequency, { it?.label ?: "" }, { f -> if (f != null) { frequency = f; editing = null } }, Modifier.fillMaxWidth(), key = accent)
            }
            if (frequency == Frequency.SEMI_MONTHLY) FormSetting("Paydays", "$day1 and $day2", editing, { editing = it }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelField(day1, { day1 = dayInput(it) }, Modifier.weight(1f), label = "Day 1", singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    PixelField(day2, { day2 = dayInput(it) }, Modifier.weight(1f), label = "Day 2", singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
            }
            val dueLabel = if (frequency == Frequency.SEMI_MONTHLY) "First payday" else "First due"
            FormSetting(dueLabel, AppFormats.date(firstDue ?: today), editing, { editing = it }) {
                PixelDateField(firstDue ?: today, today, accent, { firstDue = it }, presets = listOf("Today" to 0, "In a week" to 7, "In a month" to 30))
            }
        }
        FormDisclosure("Additional details", more, { more = !more }) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                if (incomeNew) {
                    val incomeCategories = data.categories.filter { it.kind == CategoryKind.INCOME && !it.archived }
                    PixelDropdown(listOf<String?>(null) + incomeCategories.map { it.id }, incomeCategory, { id -> incomeCategories.firstOrNull { it.id == id }?.name ?: "None" }, { incomeCategory = it }, Modifier.fillMaxWidth(), key = accent, label = "Category")
                }
                ToggleRow("Move to a working day", workday, detail = "Paid on the nearest weekday on or before, skipping holidays") { workday = it }
                if (incomeNew) ToggleRow("Estimated amount", estimate, detail = "You enter the real amount when it arrives") { estimate = it }
            }
        }
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
    MintFoot {
        FormSave("Save", {
            val minor = if (amount.isBlank()) null else Money.parse(amount, currency)
            if (amount.isNotBlank() && minor == null) message = "Check the amount."
            else {
                val out = mint.addBill(name, currency, frequency, firstDue ?: today, minor, categoryId = incomeCategory.takeIf { incomeNew }, income = incomeNew, days = if (frequency == Frequency.SEMI_MONTHLY) listOf(day1.toIntOrNull() ?: 15, day2.toIntOrNull() ?: 30) else emptyList(), workday = workday, estimate = estimate && incomeNew)
                message = out.refused
                if (out.record != null) { model.haptic(); onClose() }
            }
        }, accent, Modifier.weight(1f), enabled = name.isNotBlank())
    }
}
