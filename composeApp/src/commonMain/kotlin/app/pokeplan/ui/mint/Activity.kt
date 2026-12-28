package app.pokeplan.ui.mint

import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.screens.FormSetting
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.heal.OpenSection
import app.pokeplan.kit.Periods
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import app.pokeplan.ui.media.MediaItem
import app.pokeplan.ui.media.MediaSources
import app.pokeplan.ui.media.PhotoViewerConfig
import app.pokeplan.mint.AccountStatus
import app.pokeplan.mint.CategoryKind
import app.pokeplan.mint.Installments
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.Money
import app.pokeplan.mint.Transaction
import app.pokeplan.mint.TransactionSplit
import app.pokeplan.mint.TxStatus
import app.pokeplan.mint.TxType
import app.pokeplan.plan.toLocalDateTime
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Report
import app.pokeplan.ui.Sfx
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.screens.PullRevealSlot
import app.pokeplan.ui.screens.PullRevealState
import app.pokeplan.ui.screens.rememberPullReveal
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.DecimalField
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.ToggleRow
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.FormBox
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.FormDivider
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.PixelMomentField
import app.pokeplan.ui.screens.SectionGroup
import app.pokeplan.ui.screens.ChoiceChip
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.short

private val mainTypes = listOf(TxType.EXPENSE, TxType.INCOME, TxType.TRANSFER)
private val quickTypes = listOf(TxType.EXPENSE, TxType.INCOME, TxType.TRANSFER, TxType.REFUND, TxType.FEE, TxType.ADJUSTMENT)
/** [amount] is what was typed (null until then); [stored] is the part's saved figure, null for a new part. */
private const val MAX_PARTS = 8

private data class SplitDraft(val categoryId: String? = null, val amount: String? = null, val stored: Long? = null) {
    fun shown(currency: String, hide: Boolean): String = if (stored == null) amount.orEmpty() else amountShown(amount, stored, currency, hide)
    fun minor(currency: String, hide: Boolean): Long? = if (stored == null) Money.parse(amount.orEmpty(), currency) else amountEdited(amount, stored, currency, hide)
}

@Composable
private fun SplitFields(parts: List<SplitDraft>, currency: String, categories: List<Pair<String, String>>, hide: Boolean = false, onChange: (List<SplitDraft>) -> Unit) {
    parts.forEachIndexed { index, part ->
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            DecimalField(
                part.shown(currency, hide), { value -> onChange(parts.toMutableList().also { it[index] = part.copy(amount = value) }) }, 16,
                Modifier.weight(1f), label = "Part ${index + 1}",
                prefix = currency, placeholder = if (hide && part.stored != null) HIDDEN_AMOUNT else null,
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
    if (parts.size < MAX_PARTS) PixelButton(
        "Add split", { onChange(parts + SplitDraft()) },
        Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true,
    )
}

private fun List<SplitDraft>.withRest(total: Long?, currency: String): List<SplitDraft> {
    val last = lastOrNull() ?: return this
    if (last.amount != null || total == null) return this
    val others = dropLast(1).map { it.minor(currency, false) ?: return this }
    val rest = total - others.sum()
    return if (rest > 0) dropLast(1) + last.copy(amount = Money.plain(rest, currency)) else this
}

@Composable
private fun PickedParts(parts: List<SplitDraft>, total: Long?, currency: String, name: (String?) -> String, onChange: (List<SplitDraft>) -> Unit) {
    val shown = parts.withRest(total, currency)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        parts.forEachIndexed { index, part ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
                Text(name(part.categoryId), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                DecimalField(
                    shown[index].amount.orEmpty(), { value -> onChange(parts.toMutableList().also { it[index] = part.copy(amount = value) }) }, 16,
                    Modifier.weight(1f).semantics { contentDescription = "Amount for ${name(part.categoryId)}" }, prefix = currency,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActivityView(model: AppModel, find: ActivityFind = remember { ActivityFind() }, reveal: PullRevealState = rememberPullReveal(androidx.compose.foundation.rememberScrollState()), startInstallments: Boolean = false, startAmount: String = "") {
    val mint = model.mint
    val data = model.mintData
    val open = data.accounts.filter { it.status == AccountStatus.ACTIVE }
    var type by remember { mutableStateOf(model.mintStartType ?: TxType.EXPENSE) }
    // A figure carried in ("Again", "Pay statement") is held aside while hidden: the field stays empty and Save takes it.
    var held by remember { mutableStateOf(if (data.settings.hideValues) startAmount else "") }
    var amount by remember { mutableStateOf(if (data.settings.hideValues) "" else startAmount) }
    // Quick capture: an ordinary expense starts on the account and category last used, not on the first one (5.3).
    val newest = remember(data) { data.transactions.sortedByDescending { it.atMillis } }
    var accountId by remember { mutableStateOf< String? >(newest.firstOrNull { t -> open.any { it.id == t.accountId } }?.accountId) }
    var toId by remember { mutableStateOf(model.mintStartTo) }
    LaunchedEffect(Unit) { model.mintStartType = null; model.mintStartTo = null; model.mintStartAmount = null }
    var categoryId by remember { mutableStateOf< String? >(newest.firstOrNull { it.type == type && it.categoryId != null }?.categoryId) }
    // A payee seen before fills the account and category it was last booked to, unless the player has already chosen one here.
    var categoryTouched by remember { mutableStateOf(false) }
    var accountTouched by remember { mutableStateOf(false) }
    var filledFrom by remember { mutableStateOf<String?>(null) }
    var splitEnabled by remember { mutableStateOf(false) }
    var splitParts by remember { mutableStateOf(listOf(SplitDraft(), SplitDraft())) }
    var up by remember { mutableStateOf(true) }
    var payAt by remember { mutableStateOf<Long?>(null) }
    var more by remember { mutableStateOf(false) }
    var allCategories by remember { mutableStateOf(false) }
    var paidOpen by remember { mutableStateOf(false) }
    var dayOpen by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(data.transactions.isEmpty() || startInstallments || startAmount.isNotBlank() || model.mintStartType != null || model.mintStartTo != null) }
    var payee by remember { mutableStateOf("") }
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
    val entered = amount.ifBlank { held }
    fun save() {
        val minor = Money.parse(entered, currency)
        if (minor == null || minor <= 0) { amountError = "Type an amount above zero."; message = null; return }
        amountError = null
        val canSplitType = type in setOf(TxType.EXPENSE, TxType.INCOME, TxType.REFUND, TxType.FEE)
        val splits = if (splitEnabled && !installmentMode && canSplitType) {
            val parsed = splitParts.withRest(minor, currency).map { part -> part to part.minor(currency, false) }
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
            else { message = null; model.say("Saved."); payAt = null; amount = ""; held = ""; payee = ""; note = ""; more = false; inInstallments = false; adding = false; model.haptic() }
            return
        }
        if (plansOwed.isNotEmpty() && from != null && to != null) {
            val out = mint.payPlans(to.id, minor, from.id, day, feeMinor = feeMinor)
            if (out.record == null) message = (out.refused ?: "Could not save. Try again.") to NoticeTone.WARNING
            else { message = null; model.say("Saved."); if (out.rewards.isNotEmpty()) model.effect(Sfx.ITEM_GET); payAt = null; amount = ""; held = ""; fee = ""; adding = false; model.haptic() }
            return
        }
        val isIou = type == TxType.INCOME && iou
        if (isIou && payee.isBlank()) { message = "Say who paid it back." to NoticeTone.WARNING; return }
        val out = mint.record(
            type, minor, from!!.id, toAccountId = if (type == TxType.TRANSFER) to?.id else null,
            categoryId = categoryId.takeIf { type != TxType.TRANSFER && type != TxType.ADJUSTMENT && splits.isEmpty() },
            payee = payee, note = note, atMillis = at, up = up, refundOf = refundOfId.takeIf { id -> type == TxType.REFUND && splits.isEmpty() && data.transactions.any { it.id == id && it.accountId == from?.id } },
            splits = splits, feeMinor = feeMinor,
            status = TxStatus.POSTED, iou = isIou,
        )
        if (out.record == null) message = (out.refused ?: "Could not save. Try again.") to NoticeTone.WARNING
        else { message = null; model.say("Saved."); if (out.rewards.isNotEmpty()) model.effect(Sfx.ITEM_GET); payAt = null; amount = ""; held = ""; fee = ""; payee = ""; note = ""; more = false; splitEnabled = false; iou = false; refundOfId = null; amountError = null; splitParts = listOf(SplitDraft(), SplitDraft()); adding = false; model.haptic() }
    }
    val installmentReady = !installmentMode || (terms.count != null && terms.fee(currency) != null)
    val canSave = entered.isNotBlank() && installmentReady && !(type == TxType.INCOME && iou && payee.isBlank())
    val saveHint = when {
        entered.isBlank() -> "Type an amount to save."
        !installmentReady -> if (terms.count == null) "Choose 1 to ${Installments.MAX_COUNT} installments." else "Check the fee."
        type == TxType.INCOME && iou && payee.isBlank() -> "Say who paid it back."
        else -> null
    }
    val otherTypes = quickTypes.filter { it !in mainTypes }
    val toggleSelecting = {
        selecting = !selecting
        selected = emptySet(); confirmBulkDelete = false
        bulkCategory = null
    }
    if (data.transactions.isNotEmpty() && !adding) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        ChoiceChip("Search", reveal.open, { if (reveal.open) reveal.close() else { find.showFilter = true; reveal.show() } }, Modifier.weight(1f).semantics { contentDescription = "Search and filter" }, key = accent)
        ChoiceChip("Select", selecting, { toggleSelecting() }, Modifier.weight(1f).semantics { contentDescription = if (selecting) "Done selecting" else "Select several" }, key = accent)
    }
    PullRevealSlot(reveal, model.stillMotion()) {
        OpenSection {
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
    val unreviewed = data.transactions.filter { it.unreviewed }.mapNotNull { it.importBatch }.distinct()
    if (unreviewed.isNotEmpty() && !adding && !selecting) PixelButton("Mark imported records reviewed", { unreviewed.forEach { mint.markBatchReviewed(it) } }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    val duplicates = remember(data) { mint.duplicates() }
    if (duplicates.isNotEmpty() && !selecting && !adding) OpenSection {
        Accordion("Possible duplicates (${duplicates.size})") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(
                    "Same account, day, kind and amount. Different names, plans, or bank times more than 5 minutes apart are left out. Tap one to open its record and check before deleting anything.",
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
                            g.day.short() + ", " + accountName + ", " + g.type.label + " " + mint.show(g.amountMinor, g.currency) + ", " + g.ids.size + " records",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    PixelButton("Not a duplicate", { val before = model.mintData; mint.notDuplicate(g.ids); model.offerUndo("Hidden: possible duplicate", mint.undoTo(before)) }, color = Pixel.InkSoft, compact = true)
                }
            }
        }
    }
    val found = remember(data, find.query, find.filter, find.account, find.category, find.status, find.range) {
        MintRules.search(data, find.query, find.filter, find.account, find.category, from = find.range?.second, to = find.range?.third, status = find.status)
    }
    val shown = found
    if (!adding && !selecting && !find.active) MintScene(model, MintPlaceScene.ACTIVITY)
    if (!adding && !selecting && !find.active && data.transactions.isNotEmpty()) MonthSummary(model)
    SectionGroup {
    if (!adding) MintFoot {
        PixelButton("Add", { adding = true }, Modifier.weight(1f), ModuleAccent.MINT.accent, main = true)
    }
    else {
        MintTitle(type.label)
        if (data.transactions.isNotEmpty()) app.pokeplan.ui.screens.UpTo { adding = false }
        FormStack {
            app.pokeplan.ui.screens.ModuleTabs(mainTypes.map { it.label }, mainTypes.indexOf(type), ModuleAccent.MINT.accent) { i ->
                val t = mainTypes[i]
                if (t != type) { splitEnabled = false; iou = false; type = t; categoryId = null }
            }
            FormGroup {
                DecimalField(
                    amount, { amount = it; amountError = null }, 16, Modifier.fillMaxWidth(), label = "Amount",
                    large = true, prefix = currency, placeholder = if (held.isNotBlank()) HIDDEN_AMOUNT else "0.00",
                )
                amountError?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Warning) }
            }
            val usesCategory = type != TxType.TRANSFER && type != TxType.ADJUSTMENT
            val kind = if (type == TxType.INCOME && !iou) CategoryKind.INCOME else CategoryKind.EXPENSE
            val usable = data.categories.filter { it.kind == kind && !it.archived }
            val recent = newest.mapNotNull { t -> usable.firstOrNull { it.id == t.categoryId } }.distinct()
            val ordered = (recent + usable).distinct()
            val canPickSeveral = !installmentMode && !iou && type in setOf(TxType.EXPENSE, TxType.INCOME, TxType.REFUND, TxType.FEE)
            val picks = if (splitEnabled) splitParts.mapNotNull { it.categoryId } else listOfNotNull(categoryId)
            fun choose(next: List<String>) {
                categoryTouched = true
                splitEnabled = next.size > 1
                categoryId = next.singleOrNull()
                splitParts = if (next.size > 1) next.map { id -> splitParts.firstOrNull { it.categoryId == id } ?: SplitDraft(id) } else listOf(SplitDraft(), SplitDraft())
            }
            fun toggle(id: String) = choose(if (id in picks) picks - id else if (canPickSeveral) (picks + id).takeLast(MAX_PARTS) else listOf(id))
            if (usesCategory) FormGroup {
                // Eight keys and the rest behind More, so a usual record is an amount and two taps.
                val keys = (ordered.take(8) + ordered.filter { it.id in picks }).distinct()
                Text("Category", style = MaterialTheme.typography.titleSmall)
                KeyGrid(keys.map { it.id to it.name } + listOfNotNull((null to "More").takeIf { ordered.size > keys.size }), 3) { (id, name), m ->
                    if (id == null) IconKey(name, "oval-stone", allCategories, { allCategories = !allCategories }, m)
                    else IconKey(name, categoryIcon(id), id in picks, { toggle(id) }, m)
                }
                if (allCategories && ordered.size > keys.size) PixelDropdown(
                    listOf<String?>(null) + ordered.map { it.id }, categoryId,
                    { id -> ordered.firstOrNull { it.id == id }?.name ?: "None" }, { id -> if (id == null) choose(emptyList()) else if (id !in picks) toggle(id) },
                    Modifier.fillMaxWidth(), key = accent, label = "Category",
                )
                if (splitEnabled && canPickSeveral) PickedParts(splitParts, Money.parse(entered, currency), currency, { id -> ordered.firstOrNull { it.id == id }?.name ?: "None" }) { splitParts = it }
            }
            val pickAccount = { id: String -> accountId = id; accountTouched = true; if (toId == id) toId = null }
            val accountLabel = if (type == TxType.TRANSFER) "From" else "Account"
            if (open.size in 2..3) FormGroup {
                Text(accountLabel, style = MaterialTheme.typography.titleSmall)
                KeyGrid(open, 3) { a, m -> IconKey(a.name, accountIcon(a.type), a.id == from?.id, { pickAccount(a.id) }, m) }
            }
            else PixelDropdown(
                open.map { it.id }, from?.id, { id -> open.firstOrNull { it.id == id }?.name ?: "" },
                { id -> if (id != null) pickAccount(id) }, Modifier.fillMaxWidth(), key = accent, label = accountLabel,
            )
            filledFrom?.let { Text("Account and category filled from your last $it entry. Change them above if not.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
            // An ordinary expense has nothing here, and an empty group would still take its gap.
            if (type != TxType.EXPENSE || from?.type?.liability == true) FormGroup {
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
                            { id -> refundable.firstOrNull { it.id == id }?.let { r -> r.day.short() + ", " + r.payee.ifBlank { "Expense" } } ?: "No record" },
                            { refundOfId = it }, Modifier.fillMaxWidth(), key = accent, label = "Refund of (optional)",
                        )
                    }
                    if (type == TxType.INCOME) ToggleRow("Paid back by someone (IOU)", iou) {
                        iou = it; categoryId = null; if (it) splitEnabled = false
                    }
                    if (iou) {
                        PixelField(payee, { payee = it.take(MintRules.NAME_MAX * 2) }, Modifier.fillMaxWidth(), label = "Who paid it back", singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
                    }
                }
            }
            val moreOpen = more || installmentMode || type in otherTypes
            Column {
                if (!installmentMode && !iou && usesCategory) {
                    FieldRow("Paid to", payee.ifBlank { "Optional" }, paidOpen) { paidOpen = !paidOpen }
                    if (paidOpen) PixelField(payee, { setPayee(it) }, Modifier.fillMaxWidth(), label = "Payee or source", singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
                }
                val day = (payAt ?: model.store.nowMillis).toLocalDateTime(zone).date
                FieldRow("Day", if (day == model.store.today) "Today" else day.short(), dayOpen) { dayOpen = !dayOpen }
                if (dayOpen) PixelMomentField(payAt ?: model.store.nowMillis, { payAt = it }, model.store.nowMillis, ModuleAccent.MINT.accent, label = "When")
                FieldRow("More", "Note, kind", moreOpen) { more = !more }
            }
            if (moreOpen) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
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
                    if (!installmentMode && !iou && usesCategory) {
                        val recentPayees = remember(newest) { newest.mapNotNull { t -> t.payee.takeIf { p -> p.isNotBlank() } }.distinct().take(5) }
                        if (recentPayees.isNotEmpty()) FormGroup {
                            Text("Used before", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                recentPayees.forEach { p -> ChoiceChip(p.take(MintRules.NAME_MAX), payee == p, { setPayee(p) }, key = accent) }
                            }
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
                    InstallmentTerms(model, from, terms, Money.parse(entered, currency), (payAt ?: model.store.nowMillis).toLocalDateTime(zone).date)
                }
            }
                    PixelField(note, { note = it.take(MintRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                }
            }
        }
        MintFoot {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                if (!canSave) saveHint?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
                message?.let { (text, tone) -> Report(model, text, tone) }
                FormSave("Save", ::save, ModuleAccent.MINT.accent, enabled = canSave)
            }
        }
    }
    if (data.transactions.isNotEmpty() && !adding) {
    val pages = maxOf(1, (shown.size + PAGE - 1) / PAGE)
    val current = page.coerceIn(0, pages - 1)
    val goTo = { p: Int -> page = p.coerceIn(0, pages - 1); openId = null; scope.launch { runCatching { listTop.bringIntoView() } }; Unit }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            // Where a page change scrolls back to: a small mark, since a list taller than the screen brings no edge into view.
            androidx.compose.foundation.layout.Spacer(Modifier.bringIntoViewRequester(listTop))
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
                    if (changed > 0) model.offerUndo("Categorised: $changed records", mint.undoTo(before))
                    selected = emptySet()
                }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent, enabled = selected.isNotEmpty() && bulkCategory != null)
                Text("Transfers and adjustments are never categorised.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                if (confirmBulkDelete) Confirm("Delete ${selected.size} records? Your balances change with them.", "Delete", onConfirm = {
                    val before = model.mintData
                    val (gone, kept) = mint.deleteTransactions(selected)
                    if (gone > 0) model.offerUndo("Deleted: $gone records", mint.undoTo(before))
                    model.say(if (kept > 0) "Deleted $gone. $kept kept: a purchase with a plan cannot be deleted." else "Deleted $gone records.")
                    selected = emptySet(); confirmBulkDelete = false
                }, onKeep = { confirmBulkDelete = false })
                else PixelButton("Delete ${selected.size}", { confirmBulkDelete = true }, Modifier.fillMaxWidth(), Pixel.Danger, enabled = selected.isNotEmpty(), compact = true)
            }
            if (shown.isEmpty()) Text("Nothing matches.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            if (find.active && shown.isNotEmpty()) Text(if (shown.size == 1) "1 record" else "${shown.size} records", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            PageBar(current, pages, goTo)
            Column {
                val onPage = shown.drop(current * PAGE).take(PAGE)
                onPage.forEachIndexed { i, t ->
                    if (i == 0 || onPage[i - 1].day != t.day) Text(
                        if (t.day == model.store.today) "Today" else t.day.short(),
                        Modifier.fillMaxWidth().padding(top = if (i == 0) 0.dp else Spacing.M).semantics { heading() }, style = MaterialTheme.typography.titleSmall,
                    ) else Rule()
                    if (selecting) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        PixelButton(if (t.id in selected) "Selected" else "Select", {
                            selected = if (t.id in selected) selected - t.id else selected + t.id
                        }, color = if (t.id in selected) ModuleAccent.MINT.accent else Pixel.InkSoft, compact = true)
                        Box(Modifier.weight(1f)) { TransactionRow(model, t, false) {} }
                    } else {
                        val row: @Composable () -> Unit = { TransactionRow(model, t, openId == t.id) { openId = if (openId == t.id) null else t.id } }
                        if (mint.planOfPurchase(t.id) != null) row() else androidx.compose.runtime.key(t.id) {
                            app.pokeplan.ui.screens.SwipeRow(
                                { deleteRecord(model, t.id) { if (openId == t.id) openId = null }?.let { model.refused(it) } },
                                "Delete record", model.stillMotion(),
                            ) { row() }
                        }
                        if (openId == t.id) TransactionOptions(model, t) { openId = null }
                    }
                }
            }
            PageBar(current, pages, goTo)
    }
    }
    }
}

/** This month's spending and where it went. Hide amounts takes the shares too: they are figures. */
@Composable
private fun MonthSummary(model: AppModel) {
    val data = model.mintData
    val today = model.store.today
    val (from, end) = app.pokeplan.kit.Periods.monthRange(today)
    val currency = data.settings.currency
    val spent = remember(data, today) { MintRules.spent(data, from, end, currency) }
    val shares = remember(data, today) { app.pokeplan.mint.MintInsights.shares(data, from, end, currency) }
    Column(Modifier.fillMaxWidth().rowTap("Open Reports") { model.openReports(MintSection.ACTIVITY) }, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            HeadedFigure(app.pokeplan.kit.Calendars.monthName(today.monthNumber, short = false), model.mint.show(spent, currency) + " spent", Modifier.weight(1f))
            app.pokeplan.ui.Glyph("chevron-right", Pixel.InkSoft, size = Spacing.L)
        }
        if (shares.isNotEmpty() && !data.settings.hideValues) {
            ShareBar(shares.map { it.percent })
            Text(
                shares.joinToString("   ") { s ->
                    (if (s.others) "Other" else data.categories.firstOrNull { it.id == s.categoryId }?.name ?: "No category") + " ${s.percent}%"
                },
                style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
            )
        }
    }
}

/** Previous, "Page 2 of 6" and Next above and below the Activity list (MINT.md 5.7); nothing when it fits one page. */
@Composable
internal fun PageBar(page: Int, pages: Int, onPage: (Int) -> Unit) {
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
    val line = listOfNotNull(clock.trim().ifEmpty { null }, if (to != null) "$account to $to" else account, category.takeIf { t.payee.isNotBlank() }, t.feeMinor.takeIf { it > 0 }?.let { "fee " + model.mint.show(it, t.currency) }, (if (t.iou && t.status == TxStatus.PENDING) "IOU, still owed" else if (t.iou && t.status == TxStatus.POSTED) "IOU" else t.status.name.lowercase().takeIf { t.status != TxStatus.POSTED }), plan?.let { "Plan: $it" }, (if (t.unreviewed) "imported, unreviewed" else "imported").takeIf { t.importBatch != null }).joinToString(", ")
    MintLine(
        trail = { Text(t.signed() + model.mint.show(t.amountMinor, t.currency), style = MaterialTheme.typography.titleSmall) },
        onClick = onClick, onClickLabel = if (open) "Hide options" else "Show options",
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
            app.pokeplan.ui.ItemIcon(recordIcon(t), size = 28.dp, description = null)
            Column {
                Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text(line, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 3)
            }
        }
    }
}

private fun deleteRecord(model: AppModel, id: String, onDone: () -> Unit): String? {
    val mint = model.mint
    val before = model.mintData
    if (!mint.deleteTransaction(id)) return "A purchase with a plan cannot be deleted."
    onDone()
    model.offerUndo("Deleted: record", mint.undoTo(before))
    return null
}

@Composable
private fun TransactionOptions(model: AppModel, t: Transaction, onDone: () -> Unit) {
    val mint = model.mint
    val planPurchase = mint.planOfPurchase(t.id) != null
    var editing by remember(t.id) { mutableStateOf(false) }
    val hide = model.mintData.settings.hideValues
    // Null until typed: the stored figures are never copied into the fields, so Hide amounts holds (HiddenAmount.kt).
    var amount by remember(t.id) { mutableStateOf<String?>(null) }
    var payee by remember(t.id) { mutableStateOf(t.payee) }
    var note by remember(t.id) { mutableStateOf(t.note) }
    var refused by remember(t.id) { mutableStateOf<String?>(null) }
    var at by remember(t.id) { mutableStateOf(t.atMillis) }
    var categoryId by remember(t.id) { mutableStateOf(t.categoryId) }
    var splitEnabled by remember(t.id) { mutableStateOf(t.splits.isNotEmpty()) }
    var splitParts by remember(t.id) {
        mutableStateOf(t.splits.map { SplitDraft(it.categoryId, stored = it.amountMinor) }.ifEmpty { listOf(SplitDraft(), SplitDraft()) })
    }
    var accountId by remember(t.id) { mutableStateOf(t.accountId) }
    var fee by remember(t.id) { mutableStateOf<String?>(null) }
    var moreTx by remember(t.id) { mutableStateOf(t.payee.isNotEmpty() || t.note.isNotEmpty()) }
    var amountError by remember(t.id) { mutableStateOf<String?>(null) }
    var feeError by remember(t.id) { mutableStateOf<String?>(null) }
    var refunding by remember(t.id) { mutableStateOf(false) }
    var refundAmount by remember(t.id) { mutableStateOf<String?>(null) }
    var actions by remember(t.id) { mutableStateOf(false) }
    var historyOpen by remember(t.id) { mutableStateOf(false) }
    var line by remember(t.id) { mutableStateOf<String?>(null) }
    // The kind can change on a plain record only (MINT.md 5.7): a transfer then also needs its second account.
    val canRetype = !planPurchase && remember(t.id, model.mintData) { mint.kindCanChange(t.id) }
    var kind by remember(t.id) { mutableStateOf(t.type) }
    var toId by remember(t.id) { mutableStateOf(t.toAccountId) }
    val history = remember(model.mintData, t.id) { mint.historyOf(t.id) }
    // Opened under a row near the bottom of the screen, the options would sit off it and the tap would look dead: bring them up.
    val shown = remember(t.id) { BringIntoViewRequester() }
    LaunchedEffect(t.id) { runCatching { shown.bringIntoView() } }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.padding(bottom = Spacing.S).bringIntoViewRequester(shown)) {
        if (editing) app.pokeplan.ui.screens.UpTo { editing = false; refused = null }
        if (editing) {
            val accounts = model.mintData.accounts.filter { (it.status == AccountStatus.ACTIVE && it.currency == t.currency) || it.id == t.accountId }
            FormStack {
                if (planPurchase) Text("Change the purchase from its plan.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                else {
                    DecimalField(
                        amountShown(amount, t.amountMinor, t.currency, hide), { amount = it; amountError = null }, 16, Modifier.fillMaxWidth(), label = "Amount",
                        large = true, prefix = t.currency, placeholder = if (hide) HIDDEN_AMOUNT else "0.00",
                    )
                    amountError?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Warning) }
                }
                if (!planPurchase && kind == TxType.TRANSFER) {
                    DecimalField(
                        fee ?: if (hide || t.feeMinor <= 0) "" else Money.plain(t.feeMinor, t.currency), { fee = it; feeError = null }, 16, Modifier.fillMaxWidth(), label = "Fee (optional)",
                        prefix = t.currency, placeholder = if (hide) HIDDEN_AMOUNT else "0.00",
                    )
                    feeError?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Warning) }
                }
                Column {
                    if (canRetype) FormSetting("Kind", kind.label, line, { line = it }) {
                        PixelChoice(mainTypes, kind, { it?.label ?: "" }, { k ->
                            if (k != null && k != kind) {
                                kind = k; categoryId = null; splitEnabled = false
                                if (k == TxType.TRANSFER && toId == null) toId = accounts.firstOrNull { it.id != accountId && it.status == AccountStatus.ACTIVE }?.id
                            }
                            line = null
                        }, label = "Kind", key = accent)
                    }
                    if (kind == TxType.TRANSFER && canRetype) {
                        val targets = accounts.filter { it.id != accountId && it.status == AccountStatus.ACTIVE }
                        if (targets.isEmpty()) Text("Add a second account in the same currency.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: result
                        else {
                            val target = targets.firstOrNull { it.id == toId } ?: targets.first()
                            FormSetting("To", target.name, line, { line = it }) {
                                PixelDropdown(targets.map { it.id }, target.id, { id -> targets.firstOrNull { it.id == id }?.name ?: "" }, { id -> if (id != null) toId = id; line = null }, Modifier.fillMaxWidth(), key = accent, label = "To")
                            }
                        }
                    }
                    if (!planPurchase && accounts.size > 1 && (kind != TxType.TRANSFER || canRetype)) {
                        val accountRow = if (kind == TxType.TRANSFER) "From" else "Account"
                        FormSetting(accountRow, accounts.firstOrNull { it.id == accountId }?.name.orEmpty(), line, { line = it }) {
                            PixelDropdown(accounts.map { it.id }, accountId, { id -> accounts.firstOrNull { it.id == id }?.name ?: "" }, { id -> if (id != null) accountId = id; line = null }, Modifier.fillMaxWidth(), key = accent, label = accountRow)
                        }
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
                            FormSetting("Category", pickable.firstOrNull { it.id == categoryId }?.name ?: "None", line, { line = it }) {
                                PixelDropdown(listOf<String?>(null) + pickable.map { it.id }, categoryId, { id -> pickable.firstOrNull { it.id == id }?.name ?: "None" }, { categoryId = it; line = null }, Modifier.fillMaxWidth(), key = accent, label = "Category")
                            }
                        } else SplitFields(splitParts, t.currency, pickable.map { it.id to it.name }, hide) { splitParts = it }
                    }
                    val editZone = kotlinx.datetime.TimeZone.currentSystemDefault()
                    val editDay = at.toLocalDateTime(editZone).date
                    FormSetting("When", if (editDay == model.store.today) "Today" else editDay.short(), line, { line = it }) {
                        PixelMomentField(at, { at = it }, model.store.nowMillis, ModuleAccent.MINT.accent, label = "When")
                    }
                }
                FormDisclosure("Additional details", moreTx, { moreTx = !moreTx }) {
                    Column {
                        val payeeLabel = if (planPurchase) "Purchase name" else "Payee or source"
                        FormSetting(payeeLabel, payee, line, { line = it }) {
                            PixelField(payee, { payee = it.take(MintRules.NAME_MAX * 2) }, Modifier.fillMaxWidth(), label = payeeLabel, singleLine = true)
                        }
                        FormSetting("Note", note, line, { line = it }) {
                            PixelField(note, { note = it.take(MintRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note")
                        }
                    }
                }
                FormSave("Save", {
                    val minor = if (planPurchase) t.amountMinor else amountEdited(amount, t.amountMinor, t.currency, hide)
                    val typedFee = fee
                    val feeMinor = when {
                        kind != TxType.TRANSFER -> 0L
                        typedFee == null || (hide && typedFee.isBlank()) -> t.feeMinor
                        typedFee.isBlank() -> 0L
                        else -> Money.parse(typedFee, t.currency)
                    }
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
                            val parsed = splitParts.map { part -> part to part.minor(t.currency, hide) }
                            if (parsed.any { it.second == null }) { refused = "Check each split amount."; return@FormSave }
                            if (parsed.sumOf { it.second!! } != checked) { refused = "Split amounts must add up to the transaction."; return@FormSave }
                            parsed.map { (part, amount) -> TransactionSplit(part.categoryId, amount!!) }
                        } else emptyList()
                        mint.updateTransaction(t.copy(
                            type = kind, amountMinor = checked, feeMinor = checkedFee, payee = payee, note = note, atMillis = at, accountId = accountId,
                            toAccountId = if (kind != TxType.TRANSFER) null else if (!canRetype) t.toAccountId else {
                                accounts.firstOrNull { it.id == toId && it.id != accountId && it.status == AccountStatus.ACTIVE }?.id ?: accounts.firstOrNull { it.id != accountId && it.status == AccountStatus.ACTIVE }?.id
                            },
                            categoryId = categoryId.takeIf { splits.isEmpty() }, splits = splits,
                        )).let { if (it.record != null) { editing = false; model.say("Saved."); model.haptic(); onDone() } else refused = it.refused ?: "Could not save. Try again." }
                    }
                }, ModuleAccent.MINT.accent, enabled = planPurchase || hide || amount?.isNotBlank() != false)
            }
        } else TextBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                ReceiptAttachment(model, t) { image ->
                    val before = model.mintData
                    val result = mint.updateTransaction(t.copy(receiptImage = image))
                    if (result.record != null) { if (image.isEmpty()) model.offerUndo("Removed: receipt", mint.undoTo(before)) else model.say("Receipt saved."); onDone() } else refused = result.refused ?: "Could not save the receipt. Try again."
                }
                val hasMore = !planPurchase || history.isNotEmpty()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    PixelButton("Edit", { editing = true }, Modifier.weight(1f), ModuleAccent.MINT.accent, compact = true)
                    if (hasMore) PixelButton(if (actions) "Less" else "More", { actions = !actions; refunding = false; historyOpen = false }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                }
                if (actions && hasMore) Column {
                    if (!planPurchase) {
                        if (canRetype) ActionRow("Duplicate") {
                            val before = model.mintData
                            val copy = mint.duplicateTransaction(t.id)
                            if (copy.record != null) { onDone(); model.haptic(); model.offerUndo("Duplicated: record", mint.undoTo(before)) }
                            else refused = copy.refused ?: "Could not copy the record. Try again."
                        }
                        when (t.status) {
                            TxStatus.PENDING -> ActionRow(if (t.iou) "Mark received" else "Mark posted") {
                                if (mint.setTransactionStatus(t.id, TxStatus.POSTED)) { model.say(if (t.iou) "Marked received." else "Marked posted."); onDone() } else refused = "That record can no longer change status."
                            }
                            TxStatus.POSTED -> ActionRow("Mark pending") {
                                if (mint.setTransactionStatus(t.id, TxStatus.PENDING)) { model.say("Marked pending."); onDone() } else refused = "That record can no longer change status."
                            }
                            else -> {}
                        }
                        // Stored VOIDED reads as Excluded (D7); Include moves it back to POSTED.
                        val excluded = t.status == TxStatus.EXCLUDED || t.status == TxStatus.VOIDED
                        ActionRow(if (excluded) "Include" else "Exclude from totals") {
                            if (mint.setTransactionStatus(t.id, if (excluded) TxStatus.POSTED else TxStatus.EXCLUDED)) { model.say(if (excluded) "Included." else "Excluded."); onDone() }
                            else refused = "That record can no longer change status."
                        }
                        if (t.type == TxType.EXPENSE && t.status == TxStatus.POSTED) {
                            // What is left to refund: the field's figure until one is typed.
                            val refunded = model.mintData.transactions.filter { it.type == TxType.REFUND && it.refundOf == t.id }.sumOf { it.amountMinor }
                            val rest = t.amountMinor - refunded
                            if (refunded < t.amountMinor) ActionRow("Refund" + if (refunded > 0) " the rest" else " this") { refunding = !refunding; refundAmount = null }
                            if (refunding) Column(Modifier.padding(vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                DecimalField(
                                    amountShown(refundAmount, rest, t.currency, hide), { refundAmount = it }, 16, Modifier.fillMaxWidth(),
                                    label = "Refund amount", prefix = t.currency, placeholder = if (hide) HIDDEN_AMOUNT else null,
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                                    PixelButton("Save refund", {
                                        val minor = amountEdited(refundAmount, rest, t.currency, hide)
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
                                }
                            }
                        }
                    }
                    if (history.isNotEmpty()) {
                        ActionRow("History (${history.size})") { historyOpen = !historyOpen }
                        if (historyOpen) Column(Modifier.padding(vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                            history.take(10).forEach { change ->
                                Text(
                                    change.kind.replaceFirstChar { it.uppercase() } + ", " + historyDetail(change, hide),
                                    style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                                )
                            }
                        }
                    }
                    if (!planPurchase) PixelButton("Delete", { deleteRecord(model, t.id, onDone)?.let { refused = it } }, Modifier.fillMaxWidth().padding(top = Spacing.S), Pixel.Danger, compact = true)
                }
            }
        }
        refused?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

@Composable
private fun ActionRow(label: String, onClick: () -> Unit) {
    Column {
        MintLine(onClick = onClick, trail = { Text(">", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
        }
        Rule()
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
    var expanded by remember(transaction.id) { mutableStateOf(false) }
    val choose = {
        model.images?.choose { png, problem ->
            if (png == null) model.say(problem ?: "Could not open that image. Try another.")
            else onChange(Base64.encode(png))
        }
        Unit
    }
    if (image.isNotEmpty() || (model.images != null && !hide)) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        FieldRow("Receipt", if (image.isEmpty()) "Attach" else if (hide) "Hidden" else "View", expanded) {
            if (image.isEmpty()) choose() else expanded = !expanded
        }
        if (expanded && image.isNotEmpty()) {
            when {
                hide -> Text("Hidden", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                bitmap != null -> Image(
                    bitmap, "Receipt image",
                    Modifier.fillMaxWidth(0.45f).aspectRatio(bitmap.width.toFloat() / bitmap.height)
                        .clickable(role = Role.Button, onClickLabel = "Open receipt image") { openFull() },
                    contentScale = ContentScale.Fit, filterQuality = qrFilter(bitmap),
                )
                else -> Text("Could not show this receipt image.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            if (!hide && model.images != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelButton("Replace", { choose() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    PixelButton("Remove", { onChange("") }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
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
        ToggleRow("${account.name}, ${mint.show(balance, account.currency)}", account.id in selected) { checked ->
            onSelected(if (checked) (selected + account.id).distinct() else selected.filterNot { it == account.id })
        }
    }
}
