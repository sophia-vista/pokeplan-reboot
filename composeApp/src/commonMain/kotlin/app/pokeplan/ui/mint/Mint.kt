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

enum class MintSection(val label: String, val icon: String) {
    ACCOUNTS("Accounts", "member-card"), ACTIVITY("Activity", "journal"), PLANS("Plans", "heart-scale"),
    REVIEW("Review", "scope-lens"), IMPORT("Import", "town-map"), SETTINGS("Settings", "storage-key"),
}

internal val zone: TimeZone get() = TimeZone.currentSystemDefault()
internal val accent: androidx.compose.ui.graphics.Color @Composable get() = ModuleAccent.MINT.accent
internal fun percentText(basisPoints: Int): String {
    if (basisPoints == 0) return ""
    val fraction = (basisPoints % 100).toString().padStart(2, '0').trimEnd('0')
    return if (fraction.isEmpty()) (basisPoints / 100).toString() else "${basisPoints / 100}.$fraction"
}

@Composable
internal fun MintLine(onClick: (() -> Unit)? = null, onClickLabel: String? = null, trail: @Composable () -> Unit = {}, content: @Composable () -> Unit) {
    // The figure sits beside the text; when it would take over half the row (large text), it drops under the text instead, so a payee keeps its name.
    androidx.compose.ui.layout.Layout(
        content = { Column { content() }; trail() },
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target)
            .let { if (onClick != null) it.clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick) else it }
            .padding(vertical = Spacing.S),
    ) { measurables, constraints ->
        val maxW = constraints.maxWidth
        val gap = Spacing.M.roundToPx()
        val t = measurables.getOrNull(1)?.measure(androidx.compose.ui.unit.Constraints(maxWidth = maxW))
        val tw = t?.width ?: 0
        val th = t?.height ?: 0
        if (tw * 2 <= maxW) {
            val c = measurables[0].measure(androidx.compose.ui.unit.Constraints(maxWidth = if (t == null) maxW else maxW - gap - tw))
            val h = maxOf(c.height, th, constraints.minHeight)
            layout(maxW, h) { c.placeRelative(0, (h - c.height) / 2); t?.placeRelative(maxW - tw, (h - th) / 2) }
        } else {
            val c = measurables[0].measure(androidx.compose.ui.unit.Constraints(maxWidth = maxW))
            val between = Spacing.XS.roundToPx()
            layout(maxW, c.height + between + th) { c.placeRelative(0, 0); t?.placeRelative(maxW - tw, c.height + between) }
        }
    }
}

internal fun mintSubtitle(model: AppModel): String {
    val n = model.mintData.accounts.count { it.status == AccountStatus.ACTIVE }
    return if (n == 0) "money in and out" else if (n == 1) "1 account" else "$n accounts"
}

@Composable
internal fun MintScreen(model: AppModel, openPokemon: (String) -> Unit = {}) {
    ScreenLockGate(model, Module.MINT, model.mintData.settings.gate) { ScreenSwitch(model.mintSection, depth = { if (it == null) 0 else 1 }) { section -> MintPage(model, section, openPokemon) } }
}

/** The Activity search and filter, held by the page so the pull-down block and the list share them. */
internal class ActivityFind {
    var query by mutableStateOf("")
    var filter by mutableStateOf<TxType?>(null)
    var account by mutableStateOf<String?>(null)
    var category by mutableStateOf<String?>(null)
    var status by mutableStateOf<TxStatus?>(null)
    var showFilter by mutableStateOf(false)
    /** A date range (label, first day, last day inclusive): This month, Last month, This week, or a budget's own period. */
    var range by mutableStateOf<Triple<String, LocalDate, LocalDate>?>(null)
    /** How many of the filters (not the search words) are on. */
    val filters: Int get() = listOf(filter, account, category, status, range).count { it != null }
    val active: Boolean get() = query.isNotBlank() || filters > 0
    fun clearFilters() { filter = null; account = null; category = null; status = null; range = null }
    fun clear() { query = ""; clearFilters(); showFilter = false }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun MintPage(model: AppModel, section: MintSection?, openPokemon: (String) -> Unit) {
    if (section == null) {
        val toModules = { model.module = null }
        BackHandler(enabled = true, onBack = toModules)
        MintMenu(model, toModules, openPokemon)
        return
    }
    val scroll = rememberScrollState()
    // "Records" on an account opens Activity already filtered to it; the hand-off is used once.
    val find = remember { ActivityFind().also { f -> if (section == MintSection.ACTIVITY) model.mintFilterAccount?.let { f.account = it; f.showFilter = true }; model.mintFilterQuery?.let { f.query = it }; model.mintFilterCategory?.let { f.category = it; f.showFilter = true }; model.mintFilterRange?.let { f.range = it } } }
    val reveal = rememberPullReveal(scroll, keepOpen = { find.active }, onClose = { find.clear() })
    LaunchedEffect(Unit) { model.mintFilterAccount = null; model.mintFilterQuery = null; model.mintFilterCategory = null; model.mintFilterRange = null; if (find.active && section == MintSection.ACTIVITY) reveal.show() }
    SectionScaffold(
        section.label, null, onBack = { model.mintSection = null }, icon = section.icon, color = Module.MINT.look.header,
        scrollState = scroll, bodyModifier = if (section == MintSection.ACTIVITY) Modifier.pullReveal(reveal) else Modifier,
    ) {
        when (section) {
            MintSection.ACCOUNTS -> AccountsView(model)
            MintSection.ACTIVITY -> ActivityView(
                model, find, reveal, startAmount = model.mintStartAmount.orEmpty(), startPayee = model.mintStartPayee.orEmpty(),
                startAccount = model.mintStartAccount, startCategory = model.mintStartCategory,
            )
            MintSection.PLANS -> PlansPlace(model)
            MintSection.REVIEW -> MintReviewView(model)
            MintSection.IMPORT -> MintImportView(model)
            MintSection.SETTINGS -> MintSettingsView(model)
        }
    }
}

/** Plans is one place with two halves (MINT.md 3): the budgets, and the bills and income. */
@Composable
private fun PlansPlace(model: AppModel) {
    val bills = model.mintPlansTab == 1
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        TabButton("Budgets", !bills, { model.mintPlansTab = 0 }, Modifier.weight(1f))
        TabButton("Bills and income", bills, { model.mintPlansTab = 1 }, Modifier.weight(1f))
    }
    if (bills) BillsView(model) else BudgetsView(model)
}

@Composable
private fun MintMenu(model: AppModel, onBack: () -> Unit, openPokemon: (String) -> Unit) {
    val data = model.mintData
    val imports = data.transactions.mapNotNull { it.importBatch }.toSet().size
    val activeBudgets = data.budgets.count { it.status == PlanStatus.ACTIVE }
    val plansDetail = if (activeBudgets == 0) billsDetail(model) else "${if (activeBudgets == 1) "1 budget" else "$activeBudgets budgets"}, ${billsDetail(model)}"
    val sections = listOf(
        MenuEntry(MintSection.ACCOUNTS.name, MintSection.ACCOUNTS.icon, "Accounts", if (data.accounts.isEmpty()) "add one" else "${data.accounts.count { it.status == AccountStatus.ACTIVE }} open", tint = ModuleAccent.MINT.accent),
        MenuEntry(MintSection.ACTIVITY.name, MintSection.ACTIVITY.icon, "Activity", if (data.transactions.isEmpty()) "add a purchase" else "${data.transactions.size} records", tint = ModuleAccent.MINT.accent),
        MenuEntry(MintSection.PLANS.name, MintSection.PLANS.icon, "Plans", plansDetail, tint = ModuleAccent.MINT.accent),
        MenuEntry(MintSection.REVIEW.name, MintSection.REVIEW.icon, "Review", reviewDetail(model), tint = ModuleAccent.MINT.accent),
    ) + listOfNotNull(
        MenuEntry(MintSection.IMPORT.name, MintSection.IMPORT.icon, "Import", if (imports == 0) "CSV from a file or paste" else "$imports imports", tint = ModuleAccent.MINT.accent),
        MenuEntry(MintSection.SETTINGS.name, MintSection.SETTINGS.icon, "Settings", "Privacy and data", tint = Pixel.InkSoft),
    )
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(Module.MINT.label, mark = { app.pokeplan.ui.screens.ModuleMark(Module.MINT) }, onBack = onBack, color = Module.MINT.look.header, trailing = { SectionsKey(Module.MINT.label, sections, model.mintSection?.name) { key -> model.mintStartType = null; model.mintSection = MintSection.valueOf(key) } })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).pageFrame(),
            verticalArrangement = Arrangement.spacedBy(Spacing.L),
        ) {
            ModuleLeadStage(model, Module.MINT, model.data.player.mintLead, model.store.moduleEvent(app.pokeplan.app.GameStore.MINT_LOG_PREFIX), openPokemon = openPokemon)
            FirstRecordEgg(model, Tutorials.MINT_TALLY, data.accounts.size + data.transactions.size)
            app.pokeplan.ui.screens.QuickFillEntry(model, Module.MINT)
            OverviewCard(model)
            PendingReview(model)
            OutbreakPanel(model)
            MintPartyPanel(model, openPokemon)
        }
    }
}

private fun reviewDetail(model: AppModel): String {
    val n = model.mint.reviewInbox().size
    return if (n == 0) "nothing to look at" else if (n == 1) "1 to look at" else "$n to look at"
}

private fun billsDetail(model: AppModel): String {
    val today = model.store.today
    val open = MintRules.upcoming(model.mintData, today, 7).size + dueBills(model, 7).size
    return if (model.mintData.bills.isEmpty() && model.mintData.plans.isEmpty()) "optional" else if (open == 0) "none due soon" else "$open to settle"
}

@Composable
internal fun OverviewCard(model: AppModel) {
    val data = model.mintData
    val mint = model.mint
    val today = model.store.today
    if (data.accounts.none { it.status == AccountStatus.ACTIVE }) {
        TextBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                PixelTitle("Add your first account")
                PixelButton("Add account", { model.mintSection = MintSection.ACCOUNTS }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent)
            }
        }
        return
    }
    val position = MintRules.netPosition(data, today)
    val currency = data.settings.currency
    val days = app.pokeplan.mint.OverviewCounts.days(data, today)
    val available = MintRules.available(data, currency, today, days)
    val upcoming = MintRules.upcoming(data, today, days).filter { !it.bill.income }.distinctBy { it.bill.id }.take(3)
    val leadsWithAvailable = available.liquidMinor != 0L || available.billsCount > 0
    var breakdown by remember { mutableStateOf(false) }
    if (breakdown) Dialog({ breakdown = false }, DialogProperties(usePlatformDefaultWidth = false)) {
        BackHandler(true) { breakdown = false }
        Box(Modifier.fillMaxSize().padding(Spacing.L), contentAlignment = Alignment.Center) { OverviewBreakdownBox(model, currency) { breakdown = false } }
    }
    val hidden = data.settings.hideValues
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { PixelTitle("Overview") }
                PixelButton("Breakdown", { breakdown = true }, color = Pixel.InkSoft, compact = true)
                app.pokeplan.ui.theme.PixelIconButton(if (hidden) "eye-off" else "eye", if (hidden) "Show values" else "Hide values", { mint.setHideValues(!hidden) }, Pixel.InkSoft)
            }
            Column(Modifier.clickable(onClickLabel = "Tap for the breakdown", role = Role.Button) { breakdown = true }, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (leadsWithAvailable) {
                SectionLabel("Available")
                Text(mint.show(available.availableMinor, currency), style = MaterialTheme.typography.titleLarge)
                position.forEach { (cur, minor) -> LabelValueRow("Net position", mint.show(minor, cur), soft = true) }
                if (available.installmentsCount > 0) LabelValueRow("Credit bills due", "${mint.show(available.installmentsMinor, currency)} (${available.installmentsCount})", soft = true)
            } else {
                SectionLabel("Net position")
                position.forEach { (cur, minor) -> Text(mint.show(minor, cur), style = MaterialTheme.typography.titleLarge) }
            }
            if (data.settings.overviewUpcoming) {
                upcoming.forEach { o ->
                    LabelValueRow(o.bill.name, if (o.dueDay == today) "Today" else if (o.state == OccurrenceState.OVERDUE) "Overdue" else o.dueDay.short(), soft = true)
                }
                // A card's own statement cycle is an obligation too, so it shows beside the bills (MINT.md 5.6D).
                mint.cardObligationsWithin(days).take(3).forEach { (account, cycle) ->
                    LabelValueRow(
                        account.name + " statement",
                        if (cycle.dueDay == today) "Today" else if (cycle.state(today) == app.pokeplan.mint.CardCycles.State.OVERDUE) "Overdue" else cycle.dueDay.short(),
                        soft = true,
                    )
                }
            }
            // Accounts and budgets, a few of each; the full lists are in their own sections.
            val accounts = remember(data.accounts, data.transactions) {
                MintRules.balances(data).filter { it.account.status == AccountStatus.ACTIVE && !it.account.hideFromTotal }.take(4)
            }
            if (data.settings.overviewAccounts && accounts.isNotEmpty()) {
                SectionLabel("Accounts")
                accounts.forEach { b -> LabelValueRow(b.account.name, mint.show(b.postedMinor, b.account.currency), soft = true) }
            }
            val budgets = data.budgets.filter { it.status == PlanStatus.ACTIVE }.take(3)
            if (data.settings.overviewBudgets && budgets.isNotEmpty()) {
                SectionLabel("Budgets")
                budgets.forEach { b ->
                    val p = MintRules.progress(data, b, today, model.data.settings.weekStart)
                    val label = data.categories.firstOrNull { it.id == b.categoryId }?.name ?: "Everything"
                    LabelValueRow(label, if (p.remainingMinor >= 0) "${mint.show(p.remainingMinor, b.currency)} left" else "${mint.show(-p.remainingMinor, b.currency)} over", soft = true)
                    PixelBar((p.percent ?: 0) / 100f, color = ModuleAccent.MINT.accent, label = "$label: ${p.percent ?: 0} percent used")
                }
            }
            }
        }
    }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("Quick actions")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelButton("Expense", { model.mintStartType = TxType.EXPENSE; model.mintSection = MintSection.ACTIVITY }, Modifier.weight(1f), ModuleAccent.MINT.accent, compact = true)
                PixelButton("Income", { model.mintStartType = TxType.INCOME; model.mintSection = MintSection.ACTIVITY }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                PixelButton("Transfer", { model.mintStartType = TxType.TRANSFER; model.mintSection = MintSection.ACTIVITY }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            }
            val repeatable = remember(data.transactions) { data.transactions.filter { it.status == TxStatus.POSTED && it.type in setOf(TxType.EXPENSE, TxType.INCOME) }.maxByOrNull { it.atMillis } }
            repeatable?.let { last ->
                PixelButton("Again: " + last.payee.ifBlank { last.type.label } + " " + mint.show(last.amountMinor, last.currency), {
                    model.mintStartType = last.type
                    model.mintStartAmount = Money.plain(last.amountMinor, last.currency)
                    model.mintStartPayee = last.payee
                    model.mintStartCategory = last.categoryId
                    model.mintStartAccount = last.accountId
                    model.mintSection = MintSection.ACTIVITY
                }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            }
            PixelButton("Insights and review", { model.mintSection = MintSection.REVIEW }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        }
    }
}
