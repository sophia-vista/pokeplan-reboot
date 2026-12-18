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

private val mainTypes = listOf(TxType.EXPENSE, TxType.INCOME, TxType.TRANSFER)
private val quickTypes = listOf(TxType.EXPENSE, TxType.INCOME, TxType.TRANSFER, TxType.REFUND, TxType.FEE, TxType.ADJUSTMENT)
private data class SplitDraft(val categoryId: String? = null, val amount: String = "")

@Composable
private fun SplitFields(parts: List<SplitDraft>, currency: String, categories: List<Pair<String, String>>, onChange: (List<SplitDraft>) -> Unit) {
    parts.forEachIndexed { index, part ->
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            DecimalField(
                part.amount, { value -> onChange(parts.toMutableList().also { it[index] = part.copy(amount = value) }) }, 16,
                Modifier.weight(1f), label = "Part ${index + 1}",
                prefix = currency,
            )
            PixelDropdown(
                listOf<String?>(null) + categories.map { it.first }, part.categoryId,
                { id -> categories.firstOrNull { it.first == id }?.second ?: "None" },
                { id -> onChange(parts.toMutableList().also { it[index] = part.copy(categoryId = id) }) },
                Modifier.weight(1f), key = accent, label = "Category",
            )
        }
        if (parts.size > 2) PixelButton(
            "Remove part ${index + 1}",
            { onChange(parts.filterIndexed { partIndex, _ -> partIndex != index }) },
            color = Pixel.InkSoft, compact = true,
        )
    }
    if (parts.size < 8) PixelButton(
        "Add split", { onChange(parts + SplitDraft()) },
        Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActivityView(model: AppModel, find: ActivityFind = remember { ActivityFind() }, reveal: PullRevealState = rememberPullReveal(androidx.compose.foundation.rememberScrollState()), startInstallments: Boolean = false, startAmount: String = "", startPayee: String = "", startAccount: String? = null, startCategory: String? = null) {
    val mint = model.mint
    val data = model.mintData
    val open = data.accounts.filter { it.status == AccountStatus.ACTIVE }
    var type by remember { mutableStateOf(model.mintStartType ?: TxType.EXPENSE) }
    var amount by remember { mutableStateOf(startAmount) }
    // Quick capture: an ordinary expense starts on the account and category last used, not on the first one (5.3).
    val newest = remember(data) { data.transactions.sortedByDescending { it.atMillis } }
    val lastExpense = remember(newest) { newest.firstOrNull { it.type == TxType.EXPENSE && it.categoryId != null } }
    var accountId by remember { mutableStateOf< String? >(startAccount ?: newest.firstOrNull { t -> open.any { it.id == t.accountId } }?.accountId) }
    var toId by remember { mutableStateOf(model.mintStartTo) }
    LaunchedEffect(Unit) { model.mintStartType = null; model.mintStartTo = null; model.mintStartAmount = null; model.mintStartAccount = null; model.mintStartPayee = null; model.mintStartCategory = null }
    var categoryId by remember { mutableStateOf< String? >(startCategory ?: lastExpense?.categoryId) }
    // A payee seen before fills the account and category it was last booked to, unless the player has already chosen one here.
    var categoryTouched by remember { mutableStateOf(startCategory != null) }
    var accountTouched by remember { mutableStateOf(startAccount != null) }
    var filledFrom by remember { mutableStateOf<String?>(null) }
    var splitEnabled by remember { mutableStateOf(false) }
    var splitParts by remember { mutableStateOf(listOf(SplitDraft(), SplitDraft())) }
    var up by remember { mutableStateOf(true) }
    var payAt by remember { mutableStateOf<Long?>(null) }
    var more by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(data.transactions.isEmpty() || startInstallments || startAmount.isNotBlank() || startPayee.isNotBlank() || model.mintStartType != null || model.mintStartTo != null) }
    var payee by remember { mutableStateOf(startPayee) }
    fun setPayee(value: String) {
        payee = value.take(MintRules.NAME_MAX * 2)
        val prior = if (type != TxType.EXPENSE || value.isBlank()) null else newest.firstOrNull { it.type == TxType.EXPENSE && it.payee.equals(value.trim(), ignoreCase = true) }
        filledFrom = null
        if (prior == null) return
        var used = false
        if (!categoryTouched && !splitEnabled && prior.categoryId != null) { categoryId = prior.categoryId; used = true }
        if (!accountTouched && open.any { it.id == prior.accountId }) { accountId = prior.accountId; used = true }
        if (used) filledFrom = prior.payee
    }
    var note by remember { mutableStateOf("") }
    var fee by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<Pair<String, NoticeTone>?>(null) }
    var inInstallments by remember { mutableStateOf(startInstallments) }
    var iou by remember { mutableStateOf(false) }
    var refundOfId by remember { mutableStateOf<String?>(null) }
    var amountError by remember { mutableStateOf<String?>(null) }
    val terms = remember { TermsState() }
    var openId by remember { mutableStateOf<String?>(null) }
    val from = open.firstOrNull { it.id == accountId } ?: open.firstOrNull()
    val currency = from?.currency ?: data.settings.currency
    val targets = open.filter { it.id != from?.id && it.currency == from?.currency }
    val to = targets.firstOrNull { it.id == toId } ?: targets.firstOrNull()
    var page by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val listTop = remember { BringIntoViewRequester() }
    var selecting by remember { mutableStateOf(false) }
    var confirmBulkDelete by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var bulkCategory by remember { mutableStateOf<String?>(null) }
    if (open.isEmpty()) {
        EmptyState("Add an account first", icon = "member-card", action = "Add account" to { model.mintSection = MintSection.ACCOUNTS })
        return
    }
    val plansOwed = if (type == TxType.TRANSFER && to != null && Installments.allowedFor(to.type)) mint.planViews().filter { it.plan.accountId == to.id && it.next != null } else emptyList()
    val installmentMode = type == TxType.EXPENSE && inInstallments && from != null && Installments.allowedFor(from.type)
    fun save() {
        val minor = Money.parse(amount, currency)
        if (minor == null || minor <= 0) { amountError = "Type an amount above zero."; message = null; return }
        amountError = null
        val canSplitType = type in setOf(TxType.EXPENSE, TxType.INCOME, TxType.REFUND, TxType.FEE)
        val splits = if (splitEnabled && !installmentMode && canSplitType) {
            val parsed = splitParts.map { part -> part to Money.parse(part.amount, currency) }
            if (parsed.any { it.second == null }) { message = "Check each split amount." to NoticeTone.WARNING; return }
            if (parsed.sumOf { it.second!! } != minor) { message = "Split amounts must add up to the transaction." to NoticeTone.WARNING; return }
            parsed.map { (part, amount) -> TransactionSplit(part.categoryId, amount!!) }
        } else emptyList()
        val feeMinor = if (type == TxType.TRANSFER && fee.isNotBlank()) Money.parse(fee, currency) else 0L
        if (feeMinor == null) { message = "Check the fee." to NoticeTone.WARNING; return }
        val at = payAt ?: model.store.nowMillis
        val day = at.toLocalDateTime(zone).date
        if (installmentMode) {
            val refused = createPlanPurchase(mint, from!!, payee, minor, categoryId, day, terms)
            if (refused != null) message = refused to NoticeTone.WARNING
            else { message = null; model.say("Saved."); payAt = null; amount = ""; payee = ""; note = ""; more = false; inInstallments = false; adding = false; model.haptic() }
            return
        }
        if (plansOwed.isNotEmpty() && from != null && to != null) {
            val out = mint.payPlans(to.id, minor, from.id, day, feeMinor = feeMinor)
            if (out.record == null) message = (out.refused ?: "Could not save. Try again.") to NoticeTone.WARNING
            else { message = null; model.say("Saved."); if (out.rewards.isNotEmpty()) model.effect(Sfx.ITEM_GET); payAt = null; amount = ""; fee = ""; adding = false; model.haptic() }
            return
        }
        val isIou = type == TxType.INCOME && iou
        if (isIou && payee.isBlank()) { message = "Say who paid it back." to NoticeTone.WARNING; return }
        val out = mint.record(
            type, minor, from!!.id, toAccountId = if (type == TxType.TRANSFER) to?.id else null,
            categoryId = categoryId.takeIf { type != TxType.TRANSFER && type != TxType.ADJUSTMENT && splits.isEmpty() },
            payee = payee, note = note, atMillis = at, up = up, refundOf = refundOfId.takeIf { type == TxType.REFUND && splits.isEmpty() },
            splits = splits, feeMinor = feeMinor,
            status = TxStatus.POSTED, iou = isIou,
        )
        if (out.record == null) message = (out.refused ?: "Could not save. Try again.") to NoticeTone.WARNING
        else { message = null; model.say("Saved."); if (out.rewards.isNotEmpty()) model.effect(Sfx.ITEM_GET); payAt = null; amount = ""; fee = ""; payee = ""; note = ""; more = false; splitEnabled = false; iou = false; refundOfId = null; amountError = null; splitParts = listOf(SplitDraft(), SplitDraft()); adding = false; model.haptic() }
    }
    val installmentReady = !installmentMode || (terms.count != null && terms.fee(currency) != null)
    val canSave = amount.isNotBlank() && installmentReady && !(type == TxType.INCOME && iou && payee.isBlank())
    val saveHint = when {
        amount.isBlank() -> "Type an amount to save."
        !installmentReady -> if (terms.count == null) "Choose 1 to ${Installments.MAX_COUNT} installments." else "Check the fee."
        type == TxType.INCOME && iou && payee.isBlank() -> "Say who paid it back."
        else -> null
    }
    val otherTypes = quickTypes.filter { it !in mainTypes }
    PullRevealSlot(reveal, model.data.settings.reduceMotion) {
        TextBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    PixelField(find.query, { find.query = it.take(40); page = 0 }, Modifier.weight(1f), placeholder = "Search", singleLine = true)
                    PixelButton(if (find.filters > 0) "Filter (${find.filters})" else "Filter", { find.showFilter = !find.showFilter }, color = if (find.filters > 0) ModuleAccent.MINT.accent else Pixel.InkSoft, compact = true)
                }
                // With the panel shut, each active filter stays on screen as a key that removes it.
                if (find.filters > 0 && !find.showFilter) FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    find.account?.let { id -> ChoiceChip((data.accounts.firstOrNull { it.id == id }?.name ?: "Account") + " ×", true, { find.account = null; page = 0 }, key = accent) }
                    find.filter?.let { k -> ChoiceChip(k.label + " ×", true, { find.filter = null; page = 0 }, key = accent) }
                    find.category?.let { id -> ChoiceChip((data.categories.firstOrNull { it.id == id }?.name ?: "Category") + " ×", true, { find.category = null; page = 0 }, key = accent) }
                    find.status?.let { st -> ChoiceChip(st.name.lowercase().replaceFirstChar { it.uppercase() } + " ×", true, { find.status = null; page = 0 }, key = accent) }
                    find.range?.let { r -> ChoiceChip(r.first + " ×", true, { find.range = null; page = 0 }, key = accent) }
                }
                if (find.showFilter) FormGroup {
                    PixelDropdown(listOf<String?>(null) + data.accounts.map { it.id }, find.account, { id -> data.accounts.firstOrNull { it.id == id }?.name ?: "All accounts" }, { find.account = it; page = 0 }, Modifier.fillMaxWidth(), key = accent, label = "Account")
                    PixelDropdown(listOf<TxType?>(null) + quickTypes, find.filter, { it?.label ?: "All kinds" }, { find.filter = it; page = 0 }, Modifier.fillMaxWidth(), key = accent, label = "Kind")
                    PixelDropdown(listOf<String?>(null) + data.categories.map { it.id }, find.category, { id -> data.categories.firstOrNull { it.id == id }?.name ?: "All categories" }, { find.category = it; page = 0 }, Modifier.fillMaxWidth(), key = accent, label = "Category")
                    PixelDropdown(listOf<TxStatus?>(null, TxStatus.POSTED, TxStatus.PENDING, TxStatus.EXCLUDED), find.status, { s -> s?.name?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Any status" }, { find.status = it; page = 0 }, Modifier.fillMaxWidth(), key = accent, label = "Status")
                    run {
                        val today = model.store.today
                        val week = app.pokeplan.kit.Periods.weekRange(today, model.data.settings.weekStart)
                        val thisMonth = app.pokeplan.kit.Periods.monthRange(today)
                        val lastStart = app.pokeplan.kit.Periods.monthStart(today).minus(DatePeriod(months = 1))
                        val options = listOf<Triple<String, LocalDate, LocalDate>?>(
                            null,
                            Triple("This month", thisMonth.first, thisMonth.second.minus(DatePeriod(days = 1))),
                            Triple("Last month", lastStart, thisMonth.first.minus(DatePeriod(days = 1))),
                            Triple("This week", week.first, week.second.minus(DatePeriod(days = 1))),
                        )
                        val all = if (find.range != null && options.none { it?.first == find.range?.first }) options + find.range else options
                        PixelDropdown(all, find.range, { it?.first ?: "Any time" }, { find.range = it; page = 0 }, Modifier.fillMaxWidth(), key = accent, label = "Period")
                    }
                    if (find.filters > 0) PixelButton("Clear filters", { find.clearFilters(); page = 0 }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                }
            }
        }
    }
    val duplicates = remember(data) { mint.duplicates() }
    if (duplicates.isNotEmpty()) TextBox {
        Accordion("Possible duplicates (${duplicates.size})") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(
                    "Same account, day, kind and amount. Tap one to open its record and check before deleting anything.",
                    style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                )
                duplicates.take(6).forEach { g ->
                    val accountName = data.accounts.firstOrNull { it.id == g.accountId }?.name.orEmpty()
                    MintLine(onClick = {
                        // Open the first record of the group: the list must show every account and reach it, so the filters and the form step aside.
                        find.clear(); adding = false; selecting = false
                        val at = MintRules.search(data, "", null).indexOfFirst { it.id == g.ids.first() }
                        page = maxOf(at, 0) / PAGE
                        openId = g.ids.first()
                    }, onClickLabel = "Open the first of these records") {
                        Text(
                            g.day.short() + " \u00b7 " + accountName + " \u00b7 " + g.type.label + " " + mint.show(g.amountMinor, g.currency) + " \u00b7 " + g.ids.size + " records",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }
    val found = remember(data, find.query, find.filter, find.account, find.category, find.status, find.range) {
        MintRules.search(data, find.query, find.filter, find.account, find.category, from = find.range?.second, to = find.range?.third, status = find.status)
    }
    // While an entry is being added, the list below is the chosen account's records, so the account the form is on is
    // the only one that can be found there (MINT.md 5.3). With the form closed every account's records are listed.
    val addingOn = if (adding) from else null
    val shown = if (addingOn != null) found.filter { it.accountId == addingOn.id || it.toAccountId == addingOn.id } else found
    SectionGroup {
    if (!adding) PixelButton("Add", { adding = true }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent)
    else FormBox {
        FormStack {
            DecimalField(
                amount, { amount = it; amountError = null }, 16, Modifier.fillMaxWidth(), label = "Amount",
                large = true, prefix = currency, placeholder = "0.00",
            )
            amountError?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Warning) }
            FormDivider()
            FormGroup {
                PixelDropdown(
                    open.map { it.id }, from?.id, { id -> open.firstOrNull { it.id == id }?.name ?: "" },
                    { id -> if (id != null) { accountId = id; accountTouched = true; if (toId == id) toId = null } }, Modifier.fillMaxWidth(), key = accent, label = if (type == TxType.TRANSFER) "From" else "Account",
                )
                if (type == TxType.TRANSFER) {
                    if (targets.isEmpty()) Text("Add a second account in the same currency.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: result
                    if (targets.isNotEmpty()) PixelDropdown(
                        targets.map { it.id }, to?.id, { id -> targets.firstOrNull { it.id == id }?.name ?: "" },
                        { id -> if (id != null) toId = id }, Modifier.fillMaxWidth(), key = accent, label = "To",
                    )
                    if (targets.isNotEmpty()) DecimalField(
                        fee, { fee = it }, 16, Modifier.fillMaxWidth(), label = "Fee (optional)",
                        prefix = currency, placeholder = "0.00",
                    )
                    if (plansOwed.isEmpty() && to?.type?.liability == true) Text("Paying a card is not spending. Owed now and the account you pay from both fall.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    if (plansOwed.isNotEmpty()) Text("Repayment fills earliest due plans first.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                } else if (type == TxType.ADJUSTMENT) {
                    PixelChoice(listOf(true, false), up, { if (it == true) "Balance goes up" else "Balance goes down" }, { if (it != null) up = it }, label = "Change", key = accent)
                } else {
                    if (type == TxType.EXPENSE && from?.type?.liability == true) {
                        Text("Spending on this card: it counts once today and raises what is owed.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    }
                    if (type == TxType.REFUND) {
                        val refundable = data.transactions
                            .filter { it.type == TxType.EXPENSE && it.accountId == from?.id && it.status == TxStatus.POSTED && it.amountMinor > 0 }
                            .sortedByDescending { it.atMillis }.take(12)
                        if (refundable.isNotEmpty()) PixelDropdown(
                            listOf<String?>(null) + refundable.map { it.id }, refundOfId,
                            { id -> refundable.firstOrNull { it.id == id }?.let { r -> r.day.short() + " \u00b7 " + r.payee.ifBlank { "Expense" } } ?: "No record" },
                            { refundOfId = it }, Modifier.fillMaxWidth(), key = accent, label = "Refund of (optional)",
                        )
                    }
                    val kind = if (type == TxType.INCOME && !iou) CategoryKind.INCOME else CategoryKind.EXPENSE
                    val usable = data.categories.filter { it.kind == kind && !it.archived }
                    val recent = data.transactions.sortedByDescending { it.atMillis }.mapNotNull { t -> usable.firstOrNull { it.id == t.categoryId } }.distinct()
                    val ordered = (recent + usable).distinct()
                    if (type == TxType.INCOME) ToggleRow("Paid back by someone (IOU)", iou) {
                        iou = it; categoryId = null; if (it) splitEnabled = false
                    }
                    if (iou) {
                        PixelField(payee, { payee = it.take(MintRules.NAME_MAX * 2) }, Modifier.fillMaxWidth(), label = "Who paid it back", singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
                    }
                    val canSplit = !installmentMode && !iou && type in setOf(TxType.EXPENSE, TxType.INCOME, TxType.REFUND, TxType.FEE)
                    if (canSplit) ToggleRow("Split across categories", splitEnabled) {
                        splitEnabled = it
                        if (it) categoryId = null
                    }
                    if (!splitEnabled || !canSplit) PixelDropdown(
                        listOf<String?>(null) + ordered.map { it.id }, categoryId,
                        { id -> ordered.firstOrNull { it.id == id }?.name ?: "None" }, { id -> categoryId = id; categoryTouched = true },
                        Modifier.fillMaxWidth(), key = accent, label = "Category",
                    ) else SplitFields(splitParts, currency, ordered.map { it.id to it.name }) { splitParts = it }
                }
            }
            if (type == TxType.EXPENSE && from != null && Installments.allowedFor(from.type)) ToggleRow("Pay in installments", inInstallments) {
                inInstallments = it
                if (it) { splitEnabled = false; categoryId = null }
            }
            if (installmentMode && from != null) FormGroup(title = "Installment schedule") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelField(
                        payee, { payee = it.take(MintRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Name (optional)", singleLine = true,
                        placeholder = Installments.DEFAULT_PURCHASE_NAME, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    )
                    InstallmentTerms(model, from, terms, Money.parse(amount, currency), (payAt ?: model.store.nowMillis).toLocalDateTime(zone).date)
                }
            }
            // The common path is Amount, Account, Category (MINT.md 5.3): kind, date, payee and note sit under More, which opens by itself for anything but an expense.
            FormDisclosure("More", more || installmentMode || type != TxType.EXPENSE, { more = !more }) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelChoice(mainTypes, type.takeIf { it in mainTypes }, { it?.label ?: "" }, { t ->
                        if (t != null) {
                            if (t != type) { splitEnabled = false; iou = false }
                            type = t
                            categoryId = null
                        }
                    }, label = "Transaction type", key = accent)
                    PixelMomentField(payAt ?: model.store.nowMillis, { payAt = it }, model.store.nowMillis, ModuleAccent.MINT.accent, label = "When")
                    PixelDropdown(
                        listOf<TxType?>(null) + otherTypes, type.takeIf { it in otherTypes }, { it?.label ?: "Expense, income or transfer" },
                        { t ->
                            if (t != null) {
                                if (t != type) { splitEnabled = false; iou = false }
                                type = t
                                categoryId = null
                            } else if (type in otherTypes) {
                                type = TxType.EXPENSE
                                categoryId = null
                            }
                        },
                        Modifier.fillMaxWidth(), key = accent, label = "Other kind of entry",
                    )
                    if (!installmentMode && !iou) PixelField(payee, { setPayee(it) }, Modifier.fillMaxWidth(), label = "Payee or source", singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
                    if (!installmentMode && !iou) {
                        val recentPayees = remember(newest) { newest.mapNotNull { t -> t.payee.takeIf { p -> p.isNotBlank() } }.distinct().take(5) }
                        if (recentPayees.isNotEmpty()) {
                            Text("Used before", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                recentPayees.forEach { p -> ChoiceChip(p.take(MintRules.NAME_MAX), payee == p, { setPayee(p) }, key = accent) }
                            }
                        }
                    }
                    filledFrom?.let { Text("Account and category filled from your last $it entry. Change them above if not.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
                    PixelField(note, { note = it.take(MintRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                }
            }
            FormSave("Save", ::save, ModuleAccent.MINT.accent, enabled = canSave)
            if (!canSave) saveHint?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
            message?.let { (text, tone) -> Report(model, text, tone) }
            if (data.transactions.isNotEmpty()) PixelButton("Cancel", { adding = false }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        }
    }
    if (data.transactions.isNotEmpty()) {
    val pages = maxOf(1, (shown.size + PAGE - 1) / PAGE)
    val current = page.coerceIn(0, pages - 1)
    val goTo = { p: Int -> page = p.coerceIn(0, pages - 1); openId = null; scope.launch { runCatching { listTop.bringIntoView() } }; Unit }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(Modifier.fillMaxWidth().bringIntoViewRequester(listTop), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelButton(if (selecting) "Done selecting" else "Select several", {
                    selecting = !selecting
                    selected = emptySet(); confirmBulkDelete = false
                    bulkCategory = null
                }, Modifier.weight(1f), if (selecting) ModuleAccent.MINT.accent else Pixel.InkSoft, compact = true)
            }
            if (selecting) {
                val categorisable = data.categories.filter { !it.archived }
                PixelDropdown(
                    listOf<String?>(null) + categorisable.map { it.id }, bulkCategory,
                    { id -> categorisable.firstOrNull { it.id == id }?.name ?: "Choose a category" }, { bulkCategory = it },
                    Modifier.fillMaxWidth(), key = accent, label = "Category for the selected",
                )
                if (selected.isEmpty()) Text("Select the records to change first.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: result
                PixelButton("Categorise ${selected.size}", {
                    val before = model.mintData
                    val changed = mint.categorise(selected, bulkCategory)
                    model.say(if (changed == 0) "Nothing to change." else "Categorised $changed records.")
                    if (changed > 0) model.offerUndo("Categorised: $changed records") { mint.restore(before) }
                    selected = emptySet()
                }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent, enabled = selected.isNotEmpty())
                Text("Transfers and adjustments are never categorised.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                if (confirmBulkDelete) Confirm("Delete ${selected.size} records? Your balances change with them.", "Delete", onConfirm = {
                    val before = model.mintData
                    val (gone, kept) = mint.deleteTransactions(selected)
                    if (gone > 0) model.offerUndo("Deleted: $gone records") { mint.restore(before) }
                    model.say(if (kept > 0) "Deleted $gone. $kept kept: a purchase with a plan cannot be deleted." else "Deleted $gone records.")
                    selected = emptySet(); confirmBulkDelete = false
                }, onKeep = { confirmBulkDelete = false })
                else PixelButton("Delete ${selected.size}", { confirmBulkDelete = true }, Modifier.fillMaxWidth(), Pixel.Danger, enabled = selected.isNotEmpty(), compact = true)
            }
            if (addingOn != null && adding) Text("Showing only " + addingOn.name + ".", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            if (shown.isEmpty()) Text(if (addingOn != null) "Nothing in " + addingOn.name + " yet." else "Nothing matches.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            if (find.active && shown.isNotEmpty()) Text(if (shown.size == 1) "1 record" else "${shown.size} records", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            PageBar(current, pages, goTo)
            Column {
                shown.drop(current * PAGE).take(PAGE).forEachIndexed { i, t ->
                    if (i > 0) HorizontalDivider(color = Pixel.Border)
                    if (selecting) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        PixelButton(if (t.id in selected) "Selected" else "Select", {
                            selected = if (t.id in selected) selected - t.id else selected + t.id
                        }, color = if (t.id in selected) ModuleAccent.MINT.accent else Pixel.InkSoft, compact = true)
                        Box(Modifier.weight(1f)) { TransactionRow(model, t, false) {} }
                    } else {
                        TransactionRow(model, t, openId == t.id) { openId = if (openId == t.id) null else t.id }
                        if (openId == t.id) TransactionOptions(model, t) { openId = null }
                    }
                }
            }
            PageBar(current, pages, goTo)
        }
    }
    }
    }
}

/** Previous, "Page 2 of 6" and Next above and below the Activity list (MINT.md 5.7); nothing when it fits one page. */
@Composable
private fun PageBar(page: Int, pages: Int, onPage: (Int) -> Unit) {
    if (pages <= 1) return
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        PixelButton("Previous", { onPage(page - 1) }, Modifier.weight(1f), Pixel.InkSoft, enabled = page > 0, compact = true)
        Text("Page ${page + 1} of $pages", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        PixelButton("Next", { onPage(page + 1) }, Modifier.weight(1f), Pixel.InkSoft, enabled = page < pages - 1, compact = true)
    }
}

private fun Transaction.signed(): String = when (type) {
    TxType.EXPENSE, TxType.FEE -> "-"
    TxType.INCOME, TxType.REFUND -> "+"
    TxType.ADJUSTMENT -> if (up) "+" else "-"
    TxType.TRANSFER -> ""
}

@Composable
private fun TransactionRow(model: AppModel, t: Transaction, open: Boolean, onClick: () -> Unit) {
    val data = model.mintData
    val category = if (t.splits.isNotEmpty()) "Split (${t.splits.size})" else data.categories.firstOrNull { it.id == t.categoryId }?.name
    val account = data.accounts.firstOrNull { it.id == t.accountId }?.name.orEmpty()
    val to = data.accounts.firstOrNull { it.id == t.toAccountId }?.name
    val planNames = buildList {
        t.planId?.let { id -> data.plans.firstOrNull { it.id == id }?.name?.let(::add) }
        t.planAllocations.forEach { allocation -> data.plans.firstOrNull { it.id == allocation.planId }?.name?.let(::add) }
    }.distinct()
    val plan = planNames.joinToString(", ").takeIf { it.isNotEmpty() }
    val repayment = t.type == TxType.TRANSFER && data.accounts.firstOrNull { it.id == t.toAccountId }?.type?.liability == true
    // Imported records without a time sit at noon; no time is shown for them (MINT.md 5.8 Import).
    val clock = if (app.pokeplan.mint.MintRules.hasClockTime(t)) t.atMillis.toLocalDateTime(zone).let { " " + app.pokeplan.ui.AppFormats.time(it.hour, it.minute) } else ""
    val title = t.payee.ifBlank { category ?: (if (t.type == TxType.FEE) t.feeKind?.label else null) ?: (if (repayment) "Repayment" else t.type.label) }
    val line = listOfNotNull(t.day.short() + clock, if (to != null) "$account to $to" else account, category.takeIf { t.payee.isNotBlank() }, t.feeMinor.takeIf { it > 0 }?.let { "fee " + model.mint.show(it, t.currency) }, (if (t.iou && t.status == TxStatus.PENDING) "IOU, still owed" else if (t.iou && t.status == TxStatus.POSTED) "IOU" else t.status.name.lowercase().takeIf { t.status != TxStatus.POSTED }), plan?.let { "Plan: $it" }, (if (t.unreviewed) "imported, unreviewed" else "imported").takeIf { t.importBatch != null }).joinToString(" · ")
    MintLine(
        trail = { Text(t.signed() + model.mint.show(t.amountMinor, t.currency), style = MaterialTheme.typography.titleSmall) },
        onClick = onClick, onClickLabel = if (open) "Hide options" else "Show options",
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        Text(line, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 3)
    }
}

@Composable
private fun TransactionOptions(model: AppModel, t: Transaction, onDone: () -> Unit) {
    val mint = model.mint
    val planPurchase = mint.planOfPurchase(t.id) != null
    var editing by remember(t.id) { mutableStateOf(false) }
    var asking by remember(t.id) { mutableStateOf(false) }
    var amount by remember(t.id) { mutableStateOf(Money.plain(t.amountMinor, t.currency)) }
    var payee by remember(t.id) { mutableStateOf(t.payee) }
    var note by remember(t.id) { mutableStateOf(t.note) }
    var refused by remember(t.id) { mutableStateOf<String?>(null) }
    var at by remember(t.id) { mutableStateOf(t.atMillis) }
    var categoryId by remember(t.id) { mutableStateOf(t.categoryId) }
    var splitEnabled by remember(t.id) { mutableStateOf(t.splits.isNotEmpty()) }
    var splitParts by remember(t.id) {
        mutableStateOf(t.splits.map { SplitDraft(it.categoryId, Money.plain(it.amountMinor, t.currency)) }.ifEmpty { listOf(SplitDraft(), SplitDraft()) })
    }
    var accountId by remember(t.id) { mutableStateOf(t.accountId) }
    var fee by remember(t.id) { mutableStateOf(if (t.feeMinor > 0) Money.plain(t.feeMinor, t.currency) else "") }
    var moreTx by remember(t.id) { mutableStateOf(t.payee.isNotEmpty() || t.note.isNotEmpty()) }
    var amountError by remember(t.id) { mutableStateOf<String?>(null) }
    var feeError by remember(t.id) { mutableStateOf<String?>(null) }
    var refunding by remember(t.id) { mutableStateOf(false) }
    var refundAmount by remember(t.id) { mutableStateOf("") }
    // The kind can change on a plain record only (MINT.md 5.7): a transfer then also needs its second account.
    val canRetype = !planPurchase && remember(t.id, model.mintData) { mint.kindCanChange(t.id) }
    var kind by remember(t.id) { mutableStateOf(t.type) }
    var toId by remember(t.id) { mutableStateOf(t.toAccountId) }
    val history = remember(model.mintData, t.id) { mint.historyOf(t.id) }
    // Opened under a row near the bottom of the screen, the options would sit off it and the tap would look dead: bring them up.
    val shown = remember(t.id) { BringIntoViewRequester() }
    LaunchedEffect(t.id) { runCatching { shown.bringIntoView() } }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.padding(bottom = Spacing.S).bringIntoViewRequester(shown)) {
        if (editing) {
            val accounts = model.mintData.accounts.filter { (it.status == AccountStatus.ACTIVE && it.currency == t.currency) || it.id == t.accountId }
            FormStack {
                if (planPurchase) Text("Change the purchase from its plan.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                else {
                    DecimalField(
                        amount, { amount = it; amountError = null }, 16, Modifier.fillMaxWidth(), label = "Amount",
                        large = true, prefix = t.currency, placeholder = "0.00",
                    )
                    amountError?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Warning) }
                }
                FormDivider()
                FormGroup {
                    if (canRetype) PixelChoice(mainTypes, kind, { it?.label ?: "" }, { k ->
                        if (k != null && k != kind) {
                            kind = k; categoryId = null; splitEnabled = false
                            if (k == TxType.TRANSFER && toId == null) toId = accounts.firstOrNull { it.id != accountId && it.status == AccountStatus.ACTIVE }?.id
                        }
                    }, label = "Kind", key = accent)
                    if (kind == TxType.TRANSFER) {
                        val targets = accounts.filter { it.id != accountId && it.status == AccountStatus.ACTIVE }
                        if (canRetype && t.type != TxType.TRANSFER) {
                            if (targets.isEmpty()) Text("Add a second account in the same currency.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: result
                            else PixelDropdown(targets.map { it.id }, toId?.takeIf { id -> targets.any { it.id == id } } ?: targets.first().id, { id -> targets.firstOrNull { it.id == id }?.name ?: "" }, { id -> if (id != null) toId = id }, Modifier.fillMaxWidth(), key = accent, label = "To")
                        }
                        DecimalField(
                            fee, { fee = it; feeError = null }, 16, Modifier.fillMaxWidth(), label = "Fee (optional)",
                            prefix = t.currency, placeholder = "0.00",
                        )
                        feeError?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Warning) }
                    }
                    if (!planPurchase && accounts.size > 1 && kind != TxType.TRANSFER) {
                        PixelDropdown(accounts.map { it.id }, accountId, { id -> accounts.firstOrNull { it.id == id }?.name ?: "" }, { id -> if (id != null) accountId = id }, Modifier.fillMaxWidth(), key = accent, label = "Account")
                    }
                    if (kind != TxType.TRANSFER && kind != TxType.ADJUSTMENT) {
                        val categoryKind = if (kind == TxType.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
                        val pickable = model.mintData.categories.filter { it.kind == categoryKind && (!it.archived || it.id == t.categoryId || t.splits.any { part -> part.categoryId == it.id }) }
                        val canSplit = kind in setOf(TxType.EXPENSE, TxType.INCOME, TxType.REFUND, TxType.FEE)
                        if (canSplit) ToggleRow("Split across categories", splitEnabled) {
                            splitEnabled = it
                            if (it) categoryId = null
                        }
                        if (!splitEnabled || !canSplit) {
                            PixelDropdown(listOf<String?>(null) + pickable.map { it.id }, categoryId, { id -> pickable.firstOrNull { it.id == id }?.name ?: "None" }, { categoryId = it }, Modifier.fillMaxWidth(), key = accent, label = "Category")
                        } else SplitFields(splitParts, t.currency, pickable.map { it.id to it.name }) { splitParts = it }
                    }
                }
                PixelMomentField(at, { at = it }, model.store.nowMillis, ModuleAccent.MINT.accent, label = "When")
                FormDisclosure("Additional details", moreTx, { moreTx = !moreTx }) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        PixelField(payee, { payee = it.take(MintRules.NAME_MAX * 2) }, Modifier.fillMaxWidth(), label = if (planPurchase) "Purchase name" else "Payee or source", singleLine = true)
                        PixelField(note, { note = it.take(MintRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note")
                    }
                }
                FormSave("Save", {
                    val minor = if (planPurchase) t.amountMinor else Money.parse(amount, t.currency)
                    val feeMinor = if (kind == TxType.TRANSFER && fee.isNotBlank()) Money.parse(fee, t.currency) else 0L
                    amountError = if (minor == null) "Type an amount above zero." else null
                    feeError = if (feeMinor == null) "Check the fee." else null
                    refused = when {
                        amountError != null -> amountError
                        feeError != null -> feeError
                        else -> null
                    }
                    if (amountError == null && feeError == null) {
                        val checked = minor ?: return@FormSave
                        val checkedFee = feeMinor ?: return@FormSave
                        val splits = if (splitEnabled) {
                            val parsed = splitParts.map { part -> part to Money.parse(part.amount, t.currency) }
                            if (parsed.any { it.second == null }) { refused = "Check each split amount."; return@FormSave }
                            if (parsed.sumOf { it.second!! } != checked) { refused = "Split amounts must add up to the transaction."; return@FormSave }
                            parsed.map { (part, amount) -> TransactionSplit(part.categoryId, amount!!) }
                        } else emptyList()
                        mint.updateTransaction(t.copy(
                            type = kind, amountMinor = checked, feeMinor = checkedFee, payee = payee, note = note, atMillis = at, accountId = accountId,
                            toAccountId = if (kind != TxType.TRANSFER) null else if (t.type == TxType.TRANSFER) t.toAccountId else {
                                accounts.firstOrNull { it.id == toId && it.id != accountId && it.status == AccountStatus.ACTIVE }?.id ?: accounts.firstOrNull { it.id != accountId && it.status == AccountStatus.ACTIVE }?.id
                            },
                            categoryId = categoryId.takeIf { splits.isEmpty() }, splits = splits,
                        )).let { if (it.record != null) { editing = false; model.say("Saved."); model.haptic(); onDone() } else refused = it.refused ?: "Could not save. Try again." }
                    }
                }, ModuleAccent.MINT.accent, enabled = planPurchase || amount.isNotBlank())
                PixelButton("Cancel", { editing = false }, Modifier.fillMaxWidth(), Pixel.InkSoft)
            }
        } else if (asking) {
            Confirm("Delete this record? Your balance changes with it.", "Delete", onConfirm = {
                val before = model.mintData
                if (mint.deleteTransaction(t.id)) {
                    onDone()
                    model.offerUndo("Deleted: record") { mint.restore(before) }
                } else refused = "A purchase with a plan cannot be deleted."
                asking = false
            }, onKeep = { asking = false })
        } else {
            ReceiptAttachment(model, t) { image ->
                val result = mint.updateTransaction(t.copy(receiptImage = image))
                if (result.record != null) { model.say(if (image.isEmpty()) "Receipt removed." else "Receipt saved."); onDone() } else refused = result.refused ?: "Could not save the receipt. Try again."
            }
            if (planPurchase) {
                PixelButton("Edit", { editing = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    PixelButton("Edit", { editing = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    // Stored VOIDED reads as Excluded (D7); Include moves it back to POSTED.
                    val excluded = t.status == TxStatus.EXCLUDED || t.status == TxStatus.VOIDED
                    PixelButton(if (excluded) "Include" else "Exclude", {
                        if (mint.setTransactionStatus(t.id, if (excluded) TxStatus.POSTED else TxStatus.EXCLUDED)) { model.say(if (excluded) "Included." else "Excluded."); onDone() }
                        else refused = "That record can no longer change status."
                    }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    PixelButton("Delete", { asking = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    when (t.status) {
                        TxStatus.PENDING -> PixelButton(if (t.iou) "Mark received" else "Mark posted", {
                            if (mint.setTransactionStatus(t.id, TxStatus.POSTED)) { model.say(if (t.iou) "Marked received." else "Marked posted."); onDone() } else refused = "That record can no longer change status."
                        }, Modifier.weight(1f), ModuleAccent.MINT.accent, compact = true)
                        TxStatus.POSTED -> PixelButton("Mark pending", {
                            if (mint.setTransactionStatus(t.id, TxStatus.PENDING)) { model.say("Marked pending."); onDone() } else refused = "That record can no longer change status."
                        }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                        else -> {}
                    }
                }
                if (t.type == TxType.EXPENSE && t.status == TxStatus.POSTED) {
                    if (refunding) {
                        DecimalField(
                            refundAmount, { refundAmount = it }, 16, Modifier.fillMaxWidth(),
                            label = "Refund amount", prefix = t.currency,
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                            PixelButton("Save refund", {
                                val minor = Money.parse(refundAmount, t.currency)
                                if (minor == null || minor <= 0) refused = "Check the amount."
                                else {
                                    val out = mint.record(
                                        TxType.REFUND, minor, t.accountId, categoryId = t.categoryId, payee = t.payee,
                                        refundOf = t.id,
                                    )
                                    if (out.record == null) refused = out.refused ?: "Could not save the refund. Try again."
                                    else { refunding = false; model.say("Refund saved."); if (out.rewards.isNotEmpty()) model.effect(Sfx.ITEM_GET); model.haptic(); onDone() }
                                }
                            }, Modifier.weight(1f), ModuleAccent.MINT.accent, compact = true)
                            PixelButton("Cancel", { refunding = false }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                        }
                    } else {
                        val refunded = model.mintData.transactions.filter { it.type == TxType.REFUND && it.refundOf == t.id }.sumOf { it.amountMinor }
                        if (refunded < t.amountMinor) PixelButton(
                            "Refund" + if (refunded > 0) " the rest" else " this",
                            { refunding = true; refundAmount = Money.plain(t.amountMinor - refunded, t.currency) },
                            Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true,
                        )
                    }
                }
            }
            if (history.isNotEmpty()) {
                HorizontalDivider(color = Pixel.Border)
                Accordion("History (${history.size})") {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                        history.take(10).forEach { change ->
                            Text(
                                change.kind.replaceFirstChar { it.uppercase() } + " \u00b7 " + change.detail,
                                style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                            )
                        }
                    }
                }
            }
        }
        refused?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

@OptIn(ExperimentalEncodingApi::class)
@Composable
private fun ReceiptAttachment(model: AppModel, transaction: Transaction, onChange: (String) -> Unit) {
    val hide = model.mintData.settings.hideValues
    val image = transaction.receiptImage
    val bitmap = remember(image) { if (image.isEmpty()) null else runCatching { Base64.decode(image).decodeToImageBitmap() }.getOrNull() }
    val viewer = model.imageViewer
    val openFull = {
        model.photoViewer.open(
            listOf(MediaItem("receipt-${transaction.id}", MediaSources.base64(image), title = "Receipt")),
            config = PhotoViewerConfig(allowShare = true, showImageCounter = false, module = ModuleAccent.MINT, shareLabel = "receipt"),
        )
    }
    var removing by remember(transaction.id) { mutableStateOf(false) }
    if (removing) Confirm(
        "Remove the receipt image from this record?", "Remove",
        onConfirm = { onChange(""); removing = false },
        onKeep = { removing = false },
    )
    if (image.isNotEmpty() || (model.images != null && !hide)) TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("Receipt")
            when {
                hide && image.isNotEmpty() -> Text("Hidden", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                bitmap != null -> Image(
                    bitmap, "Receipt image",
                    Modifier.fillMaxWidth(0.45f).aspectRatio(bitmap.width.toFloat() / bitmap.height)
                        .clickable(role = Role.Button, onClickLabel = "Open receipt image") { openFull() },
                    contentScale = ContentScale.Fit, filterQuality = qrFilter(bitmap),
                )
                image.isNotEmpty() -> Text("Could not show this receipt image.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            if (!hide && model.images != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelButton(if (image.isEmpty()) "Attach image" else "Replace", {
                        model.images?.choose { png, problem ->
                            if (png == null) model.say(problem ?: "Could not open that image. Try another.")
                            else onChange(Base64.encode(png))
                        }
                    }, Modifier.weight(1f), if (image.isEmpty()) ModuleAccent.MINT.accent else Pixel.InkSoft, compact = true)
                    if (image.isNotEmpty()) PixelButton("Remove", { removing = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    if (bitmap != null) PixelButton("Open", openFull, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                }
            }
        }
    }
}

@Composable
internal fun SavingsAccountChoices(model: AppModel, currency: String, selected: List<String>, onSelected: (List<String>) -> Unit) {
    val mint = model.mint
    val accounts = model.mintData.accounts.filter {
        it.id in selected || (it.currency == currency && !it.type.liability && it.status == AccountStatus.ACTIVE)
    }
    if (accounts.isEmpty()) Text("Add an open $currency asset account.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    accounts.forEach { account ->
        val balance = MintRules.balance(model.mintData, account).postedMinor.coerceAtLeast(0)
        ToggleRow("${account.name} · ${mint.show(balance, account.currency)}", account.id in selected) { checked ->
            onSelected(if (checked) (selected + account.id).distinct() else selected.filterNot { it == account.id })
        }
    }
}
