package app.pokeplan.ui.mint

import app.pokeplan.ui.integrations.BILL_EVENT_TITLE
import app.pokeplan.ui.integrations.startEvent
import app.pokeplan.ui.integrations.canStart
import app.pokeplan.ui.integrations.LinkedRecordsSection
import app.pokeplan.integrations.RecordRef
import app.pokeplan.ui.screens.LabelValueRow
import app.pokeplan.kit.Periods
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.PixelShape
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.pokeplan.mint.CardStyle
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import app.pokeplan.ui.BackHandler
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import app.pokeplan.ui.media.MediaItem
import app.pokeplan.ui.media.MediaSources
import app.pokeplan.ui.media.PhotoViewerConfig
import app.pokeplan.ui.media.ViewerBackdrop
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.pokeplan.app.Tutorials
import app.pokeplan.mint.AccountStatus
import app.pokeplan.mint.AccountType
import app.pokeplan.mint.Budget
import app.pokeplan.mint.BudgetPeriod
import app.pokeplan.mint.CategoryKind
import app.pokeplan.mint.FinancialAccount
import app.pokeplan.mint.Frequency
import app.pokeplan.mint.Installments
import app.pokeplan.mint.MintKinds
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.EarnSchedule
import app.pokeplan.mint.Money
import app.pokeplan.mint.Occurrence
import app.pokeplan.mint.OccurrenceState
import app.pokeplan.mint.PlanStatus
import app.pokeplan.mint.SettleStatus
import app.pokeplan.mint.Transaction
import app.pokeplan.mint.TransactionSplit
import app.pokeplan.mint.TxStatus
import app.pokeplan.mint.TxType
import app.pokeplan.plan.toLocalDateTime
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Report
import app.pokeplan.ui.Sfx
import app.pokeplan.app.platform.DeviceGate
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.screens.PullRevealSlot
import app.pokeplan.ui.screens.PullRevealState
import app.pokeplan.ui.screens.pullReveal
import app.pokeplan.ui.screens.rememberPullReveal
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Notice
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.DigitsField
import app.pokeplan.ui.theme.DecimalField
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.pageFrame
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.ToggleRow
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.ui.pokemon.MintPartyPanel
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.screens.FirstRecordEgg
import app.pokeplan.ui.screens.MenuEntry
import app.pokeplan.ui.screens.MenuGrid
import app.pokeplan.ui.screens.SectionsKey
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.ModuleLeadStage
import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.FormBox
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.FormDivider
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.PermissionBox
import app.pokeplan.ui.screens.PixelMomentField
import app.pokeplan.ui.screens.ScreenLockGate
import app.pokeplan.ui.screens.ScreenSwitch
import app.pokeplan.ui.screens.SectionGroup
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.ChoiceChip
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.short

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BillsView(model: AppModel, openInstallments: Boolean = false, startAdding: Boolean = false, startIncome: Boolean = false, startFrequency: Frequency = Frequency.MONTHLY, startManage: Boolean = false) {
    val mint = model.mint
    val data = model.mintData
    val today = model.store.today
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var frequency by remember { mutableStateOf(startFrequency) }
    var day1 by remember { mutableStateOf("15") }
    var day2 by remember { mutableStateOf("30") }
    var workday by remember { mutableStateOf(false) }
    var estimate by remember { mutableStateOf(false) }
    var firstDue by remember { mutableStateOf<LocalDate?>(null) }
    var editId by remember { mutableStateOf<String?>(null) }
    var editName by remember { mutableStateOf("") }
    var editAmount by remember { mutableStateOf("") }
    var editFirst by remember { mutableStateOf<LocalDate?>(null) }
    var editFrequency by remember { mutableStateOf(Frequency.MONTHLY) }
    var editDay1 by remember { mutableStateOf("15") }
    var editDay2 by remember { mutableStateOf("30") }
    var editWorkday by remember { mutableStateOf(false) }
    var editEstimate by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var openKey by remember { mutableStateOf<String?>(null) }
    var partial by remember { mutableStateOf("") }
    var paidOn by remember { mutableStateOf<LocalDate?>(null) }
    var manage by remember { mutableStateOf(startManage) }
    var showSettled by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(startAdding) }
    var incomeNew by remember { mutableStateOf(startIncome) }
    var moreBill by remember { mutableStateOf(false) }
    var moreEditBill by remember { mutableStateOf(false) }
    var incomeCategory by remember { mutableStateOf<String?>(null) }
    var recordKey by remember { mutableStateOf<String?>(null) }
    var recordAccount by remember { mutableStateOf<String?>(null) }
    // A bill opened from a link or the agenda (REP-122): its options open on the next occurrence, or its edit form when none is coming up.
    val wanted = remember { model.openRequest?.takeIf { it.module == RecordRef.BILL }?.id }
    androidx.compose.runtime.LaunchedEffect(wanted) {
        if (wanted == null) return@LaunchedEffect
        model.openRequest = null
        val o = MintRules.upcoming(data, today, 45).firstOrNull { it.bill.id == wanted }
        val b = data.bills.firstOrNull { it.id == wanted }
        if (o != null) {
            openKey = o.bill.id + o.dueDay
            partial = (o.payment?.paidMinor ?: o.bill.expectedMinor.takeIf { o.bill.estimate })?.let { Money.plain(it, o.bill.currency) }.orEmpty()
        } else if (b != null) {
            manage = true; editId = b.id; editName = b.name; editAmount = b.expectedMinor?.let { Money.plain(it, b.currency) }.orEmpty(); editFirst = b.firstDue; editFrequency = b.frequency
            MintRules.semiDays(b).let { d -> editDay1 = d.getOrElse(0) { 15 }.toString(); editDay2 = d.getOrElse(1) { 30 }.toString() }; editWorkday = b.workday; editEstimate = b.estimate
        }
    }
    fun settle(o: Occurrence, status: SettleStatus, paid: Long, label: String) {
        val before = model.mintData
        if (mint.settle(o.bill.id, o.dueDay, status, paid, paidDay = paidOn ?: defaultReceivedDay(o, today))) { paidOn = null; openKey = null; model.offerUndo("$label: ${o.bill.name}") { mint.restore(before) } }
    }
    val currency = data.settings.currency
    val upcoming = MintRules.upcoming(data, today, 45).distinctBy { it.bill.id }
    SectionGroup {
    if (upcoming.isNotEmpty()) TextBox {
        Column {
            upcoming.forEachIndexed { i, o ->
                if (i > 0) HorizontalDivider(color = Pixel.Border)
                val key = o.bill.id + o.dueDay
                OccurrenceRow(model, o, openKey == key) { openKey = if (openKey == key) null else key; partial = (o.payment?.paidMinor ?: o.bill.expectedMinor.takeIf { o.bill.estimate })?.let { Money.plain(it, o.bill.currency) }.orEmpty(); paidOn = null }
                if (openKey == key) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.padding(bottom = Spacing.S)) {
                    val full = o.remainingMinor ?: o.bill.expectedMinor
                    val inc = o.bill.income
                    val est = o.bill.estimate
                    val anyAmount = full == null || est
                    if (est) DecimalField(partial, { partial = it }, 16, Modifier.fillMaxWidth(), label = (if (inc) "Amount received" else "Amount paid") + (o.bill.expectedMinor?.let { " (estimate ${mint.show(it, o.bill.currency)})" } ?: ""), large = true, prefix = o.bill.currency, placeholder = "0.00")
                    else if (full == null) DecimalField(partial, { partial = it }, 16, Modifier.fillMaxWidth(), label = if (inc) "Amount received" else "Amount paid", large = true, prefix = o.bill.currency, placeholder = "0.00")
                    else DecimalField(partial, { partial = it }, 16, Modifier.fillMaxWidth(), label = if (inc) "Received so far" else "Paid so far", large = true, prefix = o.bill.currency, placeholder = "0.00")
                    FieldLabel(if (inc) "Received on" else "Settled on")
                    PixelDateField(paidOn ?: defaultReceivedDay(o, today), today, ModuleAccent.MINT.accent, { paidOn = it }, presets = listOf("Today" to 0, "Yesterday" to -1), max = today)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        PixelButton(if (inc) "Received" else "Paid", {
                            val paid = if (anyAmount) Money.parse(partial, o.bill.currency) else o.bill.expectedMinor
                            if (paid != null) { settle(o, SettleStatus.PAID, paid, if (inc) "Received" else "Paid"); model.effect(Sfx.CANDY) }
                        }, Modifier.weight(1f), if (recordKey == key) Pixel.InkSoft else ModuleAccent.MINT.accent, enabled = !anyAmount || Money.parse(partial, o.bill.currency) != null, compact = true)
                        if (full != null && !est) PixelButton(if (inc) "Part received" else "Part", { Money.parse(partial, o.bill.currency)?.let { settle(o, SettleStatus.PARTIAL, it, if (inc) "Part received" else "Part paid") } }, Modifier.weight(1f), Pixel.InkSoft, enabled = Money.parse(partial, o.bill.currency) != null, compact = true)
                        PixelButton("Skip", { settle(o, SettleStatus.SKIPPED, 0, "Skipped") }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                        if (o.payment != null) PixelButton("Undo", { mint.unsettle(o.bill.id, o.dueDay); openKey = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    }
                    Text("Paid/Received settles reminder only.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    Text("Record it to update balance.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    LinkedRecordsSection(model, RecordRef(RecordRef.BILL, o.bill.id), listOf(RecordRef.MEMORY, RecordRef.EVENT, RecordRef.JOURNAL, RecordRef.CHORE))
                    // A calendar event started from this bill: its day and the title "Bill due", never the name or an amount (REP-121).
                    if (canStart(model, app.pokeplan.ui.screens.Module.PLAN)) PixelButton(
                        "Add to calendar", { startEvent(model, RecordRef(RecordRef.BILL, o.bill.id), BILL_EVENT_TITLE, o.dueDay) },
                        Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true,
                    )
                    val accounts = data.accounts.filter { it.status == AccountStatus.ACTIVE && it.currency == o.bill.currency }
                    val amountToRecord = if (anyAmount) Money.parse(partial, o.bill.currency) else o.bill.expectedMinor
                    if (accounts.isNotEmpty()) {
                        if (recordKey != key) PixelButton(if (inc) "Save as received" else "Save as paid", { recordKey = key; recordAccount = o.bill.accountId?.takeIf { id -> accounts.any { it.id == id } } ?: accounts.first().id }, Modifier.fillMaxWidth(), Pixel.InkSoft, enabled = amountToRecord != null, compact = true)
                        else {
                            PixelDropdown(accounts.map { it.id }, recordAccount, { id -> accounts.firstOrNull { it.id == id }?.name ?: "" }, { id -> if (id != null) recordAccount = id }, Modifier.fillMaxWidth(), key = accent, label = "Account")
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                                PixelButton("Save", {
                                    val before = model.mintData
                                    val out = amountToRecord?.let { mint.settleAndRecord(o.bill.id, o.dueDay, it, recordAccount, paidOn ?: defaultReceivedDay(o, today)) }
                                    if (out?.record != null) { paidOn = null; openKey = null; recordKey = null; model.effect(Sfx.CANDY); model.offerUndo((if (inc) "Received and recorded: " else "Paid and recorded: ") + o.bill.name) { mint.restore(before) } }
                                    else model.say(out?.refused ?: "Check the amount.")
                                }, Modifier.weight(1f), ModuleAccent.MINT.accent, enabled = amountToRecord != null && recordAccount != null, compact = true)
                                PixelButton("Cancel", { recordKey = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                            }
                        }
                    }
                }
            }
        }
    }
    CardStatementsDueBox(model)
    InstallmentsDueBox(model, openInstallments)
    val settled = MintRules.settled(data, today)
    if (settled.isNotEmpty()) TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton(if (showSettled) "Hide settled" else "Settled lately (${settled.size})", { showSettled = !showSettled; openKey = null }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            if (showSettled) settled.forEachIndexed { i, o ->
                if (i > 0) HorizontalDivider(color = Pixel.Border)
                val key = "settled" + o.bill.id + o.dueDay
                val p = o.payment
                OccurrenceRow(model, o, openKey == key, paid = true) {
                    openKey = if (openKey == key) null else key
                    partial = p?.takeIf { it.status != SettleStatus.SKIPPED }?.let { Money.plain(it.paidMinor, o.bill.currency) } ?: o.bill.expectedMinor?.let { Money.plain(it, o.bill.currency) }.orEmpty()
                    paidOn = p?.settledDay
                }
                if (openKey == key) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.padding(bottom = Spacing.S)) {
                    val minor = Money.parse(partial, o.bill.currency)
                    val inc = o.bill.income
                    DecimalField(partial, { partial = it }, 16, Modifier.fillMaxWidth(), label = if (inc) "Amount received" else "Amount paid", large = true, prefix = o.bill.currency, placeholder = "0.00")
                    FieldLabel(if (inc) "Received on" else "Settled on")
                    PixelDateField(paidOn ?: today, today, ModuleAccent.MINT.accent, { paidOn = it }, presets = listOf("Today" to 0, "Yesterday" to -1), max = today)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        PixelButton(if (inc) "Received" else "Paid", { minor?.let { settle(o, SettleStatus.PAID, it, if (inc) "Received" else "Paid") } }, Modifier.weight(1f), ModuleAccent.MINT.accent, enabled = minor != null, compact = true)
                        if (o.bill.expectedMinor != null) PixelButton(if (inc) "Part received" else "Part", { minor?.let { settle(o, SettleStatus.PARTIAL, it, if (inc) "Part received" else "Part paid") } }, Modifier.weight(1f), Pixel.InkSoft, enabled = minor != null, compact = true)
                        if (o.state != OccurrenceState.SKIPPED) PixelButton("Skip", { settle(o, SettleStatus.SKIPPED, 0, "Skipped") }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                        PixelButton("Undo", { val before = model.mintData; mint.unsettle(o.bill.id, o.dueDay); openKey = null; model.offerUndo("Unsettled: ${o.bill.name}") { mint.restore(before) } }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    }
                }
            }
        }
    }
    }
    SectionGroup {
    if (!adding) {
        PixelButton("Add bill or income", { adding = true }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent)
    } else FormBox {
        FormStack {
            PixelTitle(if (incomeNew) "Add income" else "Add bill")
            PixelChoice(listOf(false, true), incomeNew, { if (it == true) "Income expected" else "Bill to pay" }, { if (it != null) { incomeNew = it; if (!it) incomeCategory = null } }, label = "Kind", key = accent)
            PixelField(name, { name = it.take(MintRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Name", singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
            DecimalField(
                amount, { amount = it }, 16, Modifier.fillMaxWidth(), label = if (incomeNew) "Expected amount" else "Amount", placeholder = "Varies",
                large = true, prefix = currency,
            )
            FormDivider()
            FormGroup {
                PixelDropdown(Frequency.entries.toList(), frequency, { it?.label ?: "" }, { f -> if (f != null) frequency = f }, Modifier.fillMaxWidth(), key = accent, label = "Repeats")
                if (frequency == Frequency.SEMI_MONTHLY) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelField(day1, { day1 = dayInput(it) }, Modifier.weight(1f), label = "Day 1", singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    PixelField(day2, { day2 = dayInput(it) }, Modifier.weight(1f), label = "Day 2", singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                FieldLabel(if (frequency == Frequency.SEMI_MONTHLY) "First payday" else "First due")
                PixelDateField(firstDue ?: today, today, ModuleAccent.MINT.accent, { firstDue = it }, presets = listOf("Today" to 0, "In a week" to 7, "In a month" to 30))
            }
            FormDisclosure("Additional details", moreBill, { moreBill = !moreBill }) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    if (incomeNew) {
                        val incomeCategories = data.categories.filter { it.kind == CategoryKind.INCOME && !it.archived }
                        PixelDropdown(listOf<String?>(null) + incomeCategories.map { it.id }, incomeCategory, { id -> incomeCategories.firstOrNull { it.id == id }?.name ?: "None" }, { incomeCategory = it }, Modifier.fillMaxWidth(), key = accent, label = "Category")
                    }
                    ToggleRow("Move to a working day", workday, detail = "Paid on the nearest weekday on or before, skipping holidays") { workday = it }
                    if (incomeNew) ToggleRow("Estimated amount", estimate, detail = "You enter the real amount when it arrives") { estimate = it }
                }
            }
            FormSave("Save", {
                val minor = if (amount.isBlank()) null else Money.parse(amount, currency)
                if (amount.isNotBlank() && minor == null) message = "Check the amount."
                else {
                    val out = mint.addBill(name, currency, frequency, firstDue ?: today, minor, categoryId = incomeCategory.takeIf { incomeNew }, income = incomeNew, days = if (frequency == Frequency.SEMI_MONTHLY) listOf(day1.toIntOrNull() ?: 15, day2.toIntOrNull() ?: 30) else emptyList(), workday = workday, estimate = estimate && incomeNew)
                    message = out.refused
                    if (out.record != null) { name = ""; amount = ""; firstDue = null; incomeCategory = null; workday = false; estimate = false; adding = false; model.haptic() }
                }
            }, ModuleAccent.MINT.accent, enabled = name.isNotBlank())
            PixelButton("Cancel", { adding = false; message = null }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            message?.let { Report(model, it, NoticeTone.WARNING) }
        }
    }
    if (data.bills.isNotEmpty()) TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton(if (manage) "Hide bills" else "All bills", { manage = !manage }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            if (manage) data.bills.forEachIndexed { i, b ->
                if (i > 0) HorizontalDivider(color = Pixel.Border)
                MintLine(
                    trail = { Text(b.expectedMinor?.let { (if (b.estimate) "≈ " else "") + mint.show(it, b.currency) } ?: "varies", style = MaterialTheme.typography.titleSmall) },
                    onClick = { editId = if (editId == b.id) null else b.id; editName = b.name; editAmount = b.expectedMinor?.let { Money.plain(it, b.currency) }.orEmpty(); editFirst = b.firstDue; editFrequency = b.frequency; MintRules.semiDays(b).let { d -> editDay1 = d.getOrElse(0) { 15 }.toString(); editDay2 = d.getOrElse(1) { 30 }.toString() }; editWorkday = b.workday; editEstimate = b.estimate }, onClickLabel = "Edit",
                ) {
                    Text(b.name, style = MaterialTheme.typography.bodyLarge)
                    Text("${if (b.income) "income · " else ""}${b.frequency.label.lowercase()}${if (b.status != PlanStatus.ACTIVE) " · ${b.status.name.lowercase()}" else ""}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    if (b.frequency == Frequency.SEMI_MONTHLY || b.workday) {
                        val next = MintRules.upcoming(data, today, 60).filter { it.bill.id == b.id }.take(4)
                        if (next.isNotEmpty()) Text("Next: " + next.joinToString(" · ") { it.payDay.short() }, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    }
                }
                if (editId == b.id) {
                    val scheduleOpen = data.billPayments.none { it.billId == b.id }
                    val minor = if (editAmount.isBlank()) null else Money.parse(editAmount, b.currency)
                    FormStack(Modifier.padding(bottom = Spacing.S)) {
                        PixelField(editName, { editName = it.take(MintRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Name", singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
                        DecimalField(
                            editAmount, { editAmount = it }, 16, Modifier.fillMaxWidth(), label = "Amount", placeholder = "Varies",
                            large = true, prefix = b.currency,
                        )
                        FormDivider()
                        if (scheduleOpen) FormGroup {
                            PixelDropdown(Frequency.entries.toList(), editFrequency, { it?.label ?: "" }, { f -> if (f != null) editFrequency = f }, Modifier.fillMaxWidth(), key = accent, label = "Repeats")
                            if (editFrequency == Frequency.SEMI_MONTHLY) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                PixelField(editDay1, { editDay1 = dayInput(it) }, Modifier.weight(1f), label = "Day 1", singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                                PixelField(editDay2, { editDay2 = dayInput(it) }, Modifier.weight(1f), label = "Day 2", singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                            }
                            FieldLabel("First due")
                            PixelDateField(editFirst ?: b.firstDue, today, ModuleAccent.MINT.accent, { editFirst = it }, presets = listOf("Today" to 0, "In a week" to 7, "In a month" to 30))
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
                        FormSave("Save", { if (mint.updateBill(b.copy(name = editName, expectedMinor = minor, firstDue = editFirst ?: b.firstDue, frequency = editFrequency, days = if (editFrequency == Frequency.SEMI_MONTHLY) listOf(editDay1.toIntOrNull() ?: 15, editDay2.toIntOrNull() ?: 30) else b.days, workday = editWorkday, estimate = editEstimate && b.income)).let { r -> message = r.refused; r.record != null }) editId = null }, ModuleAccent.MINT.accent, enabled = editName.isNotBlank() && (editAmount.isBlank() || minor != null))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        PixelButton(if (b.status == PlanStatus.PAUSED) "Resume" else "Pause", { mint.setBillStatus(b.id, if (b.status == PlanStatus.PAUSED) PlanStatus.ACTIVE else PlanStatus.PAUSED) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                        if (data.settings.billReminders) PixelButton(if (b.remind) "Reminders on" else "Reminders off", { mint.setBillRemind(b.id, !b.remind) }, Modifier.weight(1f), if (b.remind) ModuleAccent.MINT.accent else Pixel.InkSoft, compact = true)
                        PixelButton("Payments", { model.mintFilterQuery = b.name; model.mintSection = MintSection.ACTIVITY }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                        PixelButton("Delete", { val before = model.mintData; mint.deleteBill(b.id); model.offerUndo("Deleted: ${b.name}") { mint.restore(before) } }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    }
                }
            }
        }
    }
    }
}

private fun defaultReceivedDay(o: Occurrence, today: LocalDate): LocalDate = if (o.bill.income && o.payDay <= today) o.payDay else today

@Composable
private fun OccurrenceRow(model: AppModel, o: Occurrence, open: Boolean, paid: Boolean = false, onClick: () -> Unit) {
    val amount = if (paid) o.payment?.paidMinor?.takeIf { o.state != OccurrenceState.SKIPPED } else o.remainingMinor ?: o.bill.expectedMinor
    val today = model.store.today
    fun shown(m: Long) = (if (o.bill.income) "+" else "") + (if (o.bill.estimate && !paid) "≈ " else "") + model.mint.show(m, o.bill.currency)
    MintLine(
        trail = {
            Text(
                if (paid) amount?.let { shown(it) }.orEmpty() else if (o.payDay == today) "Today" else if (o.state == OccurrenceState.OVERDUE) "Overdue" else o.payDay.short(),
                style = MaterialTheme.typography.titleSmall,
            )
        },
        onClick = onClick, onClickLabel = if (open) "Hide options" else "Show options",
    ) {
        Text(o.bill.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
        val stateLabel = if (o.bill.income && o.state == OccurrenceState.PAID) "Received" else o.state.label
        val line = if (paid) "$stateLabel · ${o.payDay.short()}" else amount?.let { shown(it) } ?: "varies"
        Text(line, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        if (o.payDay != o.dueDay) Text("${o.payDay.short()} · for the ${ordinal(o.dueDay.dayOfMonth)}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}
