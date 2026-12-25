package app.pokeplan.ui.mint

import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.DisposableEffect
import app.pokeplan.ui.screens.LabelValueRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.pokeplan.app.Tutorials
import app.pokeplan.mint.AccountStatus
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.Money
import app.pokeplan.mint.OccurrenceState
import app.pokeplan.mint.PlanStatus
import app.pokeplan.mint.TxStatus
import app.pokeplan.mint.TxType
import app.pokeplan.ui.AppModel
import androidx.compose.runtime.LaunchedEffect
import app.pokeplan.ui.screens.pullReveal
import app.pokeplan.ui.screens.rememberPullReveal
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.pageFrame
import app.pokeplan.ui.theme.TextBox
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import app.pokeplan.ui.pokemon.MintPartyPanel
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.FirstRecordEgg
import app.pokeplan.ui.screens.MenuEntry
import app.pokeplan.ui.screens.ModuleMenuKey
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.ModuleLeadStage
import app.pokeplan.ui.screens.ScreenLockGate
import app.pokeplan.ui.screens.ScreenSwitch
import app.pokeplan.ui.screens.SectionScaffold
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

internal fun balanceText(mint: app.pokeplan.app.mint.MintStore, a: app.pokeplan.mint.FinancialAccount, minor: Long): String = when {
    !a.type.liability || minor == 0L -> mint.show(minor, a.currency)
    minor > 0 -> mint.show(minor, a.currency) + " owed"
    else -> mint.show(-minor, a.currency) + " in credit"
}

internal fun mintSubtitle(model: AppModel): String {
    val n = model.mintData.accounts.count { it.status == AccountStatus.ACTIVE }
    return if (n == 0) "no accounts yet" else if (n == 1) "1 account" else "$n accounts"
}

@Composable
internal fun MintScreen(model: AppModel, openPokemon: (String) -> Unit = {}) {
    ScreenLockGate(model, Module.MINT, model.mintData.settings.gate) { ScreenSwitch(model.mintSection, depth = { if (it == null) 0 else 1 }) { section -> MintPage(model, section, openPokemon) } }
}

internal class ActivityFind {
    var query by mutableStateOf("")
    var filter by mutableStateOf<TxType?>(null)
    var account by mutableStateOf<String?>(null)
    var category by mutableStateOf<String?>(null)
    var status by mutableStateOf<TxStatus?>(null)
    var showFilter by mutableStateOf(false)
    var range by mutableStateOf<Triple<String, LocalDate, LocalDate>?>(null)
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
    val find = remember { ActivityFind().also { f -> if (section == MintSection.ACTIVITY) model.mintFilterAccount?.let { f.account = it; f.showFilter = true }; model.mintFilterQuery?.let { f.query = it }; model.mintFilterCategory?.let { f.category = it; f.showFilter = true }; model.mintFilterRange?.let { f.range = it } } }
    val reveal = rememberPullReveal(scroll, keepOpen = { find.active }, onClose = { find.clear() })
    LaunchedEffect(Unit) { model.mintFilterAccount = null; model.mintFilterQuery = null; model.mintFilterCategory = null; model.mintFilterRange = null; if (find.active && section == MintSection.ACTIVITY) reveal.show() }
    val place = when (section) { MintSection.REVIEW -> MintSection.ACCOUNTS; MintSection.IMPORT -> MintSection.ACTIVITY; else -> section }
    val page = remember { MintPageState() }
    androidx.compose.runtime.CompositionLocalProvider(LocalMintPage provides page) { SectionScaffold(
        page.title ?: place.label, null, onBack = { model.mintSection = null }, icon = place.icon, color = Module.MINT.look.header,
        scrollState = scroll, bodyModifier = if (section == MintSection.ACTIVITY) Modifier.pullReveal(reveal) else Modifier,
        trailing = { MintMenuKey(model) }, foot = page.foot,
    ) {
        if (section == MintSection.REVIEW) Halves(model, section, "Accounts" to MintSection.ACCOUNTS, "Reconcile" to MintSection.REVIEW)
        if (section == MintSection.IMPORT) Halves(model, section, "Transactions" to MintSection.ACTIVITY, "Import" to MintSection.IMPORT)
        when (section) {
            MintSection.ACCOUNTS -> AccountsView(model)
            MintSection.ACTIVITY -> ActivityView(
                model, find, reveal, startAmount = model.mintStartAmount.orEmpty(), startPayee = model.mintStartPayee.orEmpty(),
                startAccount = model.mintStartAccount, startCategory = model.mintStartCategory,
            )
            MintSection.PLANS -> PlansPlace(model)
            MintSection.REVIEW -> MintReviewView(model, reports = false)
            MintSection.IMPORT -> MintImportView(model)
            MintSection.SETTINGS -> app.pokeplan.ui.screens.SettingsFrame(model, app.pokeplan.ui.screens.Module.MINT) { MintSettingsView(model) }
        }
    } }
}

@Composable
private fun Halves(model: AppModel, current: MintSection, vararg views: Pair<String, MintSection>) {
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        views.forEach { (label, section) -> TabButton(label, current == section, { model.mintSection = section }, Modifier.weight(1f)) }
    }
}

@Composable
private fun PlansPlace(model: AppModel) {
    if (model.mintPlansTab == 2) {
        app.pokeplan.ui.screens.UpTo { model.mintPlansTab = 0 }
        MintReviewView(model, reports = true)
        return
    }
    val page = LocalMintPage.current
    if (model.mintPlansTab == 3) {
        app.pokeplan.ui.screens.UpTo { model.mintPlansTab = page?.plansBack ?: 0 }
        MintTitle("All bills")
        BillsView(model, startManage = true)
        return
    }
    DisposableEffect(page) { onDispose { page?.add = null } }
    page?.add?.let { what ->
        val close = { page.add = null }
        when (what) {
            MintAdd.BUDGET -> MintBudgetForm(model, onClose = close)
            MintAdd.TARGET -> MintTargetForm(model, onClose = close)
            MintAdd.BILL -> MintBillForm(model, onClose = close)
        }
        return
    }
    MintScene(model, MintPlaceScene.PLANS)
    var choosing by remember { mutableStateOf(false) }
    MintFoot {
        if (!choosing) PixelButton("Add", { choosing = true }, Modifier.weight(1f), ModuleAccent.MINT.accent, main = true)
        else listOf("Budget" to MintAdd.BUDGET, "Savings" to MintAdd.TARGET, "Bill or income" to MintAdd.BILL).forEach { (label, what) ->
            PixelButton(label, { page?.add = what; choosing = false }, Modifier.weight(1f), ModuleAccent.MINT.accent, compact = true)
        }
    }
    val month = app.pokeplan.kit.Calendars.monthName(model.store.today.monthNumber, short = false)
    val budgets = @Composable { Text("Budgets, $month", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium); BudgetsView(model) }
    val bills = @Composable { Text("Bills", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium); BillsView(model) }
    if (model.mintPlansTab == 1) { bills(); budgets() } else { budgets(); bills() }
    MintLine(onClick = { model.mintPlansTab = 2 }, onClickLabel = "Open Reports", trail = { app.pokeplan.ui.Glyph("chevron-right", Pixel.InkSoft, size = Spacing.L) }) {
        Text("Reports", style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun MintMenuKey(model: AppModel) {
    val sections = listOf(MintSection.ACCOUNTS, MintSection.ACTIVITY, MintSection.PLANS, MintSection.SETTINGS)
        .map { MenuEntry(it.name, it.icon, it.label, tint = if (it == MintSection.SETTINGS) Pixel.InkSoft else ModuleAccent.MINT.accent) }
    val current = when (val s = model.mintSection) { MintSection.REVIEW -> MintSection.ACCOUNTS; MintSection.IMPORT -> MintSection.ACTIVITY; else -> s }
    ModuleMenuKey(model, Module.MINT, sections, current?.name) { key -> model.mintStartType = null; model.mintSection = key?.let(MintSection::valueOf) }
}

@Composable
private fun MintMenu(model: AppModel, onBack: () -> Unit, openPokemon: (String) -> Unit) {
    val data = model.mintData
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(Module.MINT.label, mark = { app.pokeplan.ui.screens.ModuleMark(Module.MINT) }, onBack = onBack, color = Module.MINT.look.header, trailing = { MintMenuKey(model) })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).pageFrame(),
            verticalArrangement = Arrangement.spacedBy(Spacing.L),
        ) {
            val empty = data.accounts.isEmpty() && data.transactions.isEmpty()
            val active = data.accounts.any { it.status == AccountStatus.ACTIVE }
            app.pokeplan.ui.screens.TodayStack(
                scene = {
                    if (empty) app.pokeplan.ui.SceneStage(Module.MINT.look.scene, app.pokeplan.ui.theme.Sizes.TodayScene) {}
                    else ModuleLeadStage(model, Module.MINT, model.data.player.mintLead, model.store.moduleEvent(app.pokeplan.app.GameStore.MINT_LOG_PREFIX), openPokemon = openPokemon)
                    FirstRecordEgg(model, Tutorials.MINT_TALLY, data.accounts.size + data.transactions.size)
                },
                today = {
                    if (empty) app.pokeplan.ui.theme.LeadBox {
                        Text("See what you have and owe.", style = MaterialTheme.typography.bodyLarge)
                        PixelButton("Add account", { model.mintSection = MintSection.ACCOUNTS }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent, main = true)
                    } else {
                        OverviewCard(model)
                        PendingReview(model)
                    }
                },
                actions = { if (!empty && active) MintKeys(model) },
                lines = {
                    app.pokeplan.ui.screens.QuickFillEntry(model, Module.MINT, line = true)
                    if (!empty && active) MintMore(model)
                    if (!empty) app.pokeplan.ui.pokemon.MethodPanel(model, app.pokeplan.core.life.LifeModule.MINT, line = true, found = false)
                },
                party = { if (!empty) MintPartyPanel(model, openPokemon) },
                found = {
                    if (!empty) {
                        OutbreakPanel(model)
                        app.pokeplan.ui.pokemon.MethodPanel(model, app.pokeplan.core.life.LifeModule.MINT, found = true)
                    }
                },
            )
        }
    }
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
                PixelButton("Add account", { model.mintSection = MintSection.ACCOUNTS }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent, main = true)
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
    app.pokeplan.ui.theme.LeadBox {
            SectionLabel("Today")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Text(if (leadsWithAvailable) "Available" else "Net position", style = MaterialTheme.typography.bodyLarge) }
                PixelButton(if (hidden) "Show" else "Hide", { mint.setHideValues(!hidden) }, color = Pixel.InkSoft, compact = true)
            }
            Column(Modifier.clickable(onClickLabel = "Tap for the breakdown", role = Role.Button) { breakdown = true }, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                if (leadsWithAvailable) {
                    Text(mint.show(available.availableMinor, currency), style = MaterialTheme.typography.titleLarge)
                    position.forEach { (cur, minor) -> LabelValueRow("Net position", mint.show(minor, cur) + " >", soft = true) }
                    if (available.installmentsCount > 0) LabelValueRow("Credit bills due", "${mint.show(available.installmentsMinor, currency)} (${available.installmentsCount})", soft = true)
                } else {
                    position.forEach { (cur, minor) -> Text(mint.show(minor, cur), style = MaterialTheme.typography.titleLarge) }
                }
            }
        val statements = if (data.settings.overviewUpcoming) mint.cardObligationsWithin(days).take(3) else emptyList()
        val due = if (data.settings.overviewUpcoming) upcoming else emptyList()
        if (due.isNotEmpty() || statements.isNotEmpty()) Column {
            HorizontalDivider(color = Pixel.Border)
            Text(data.settings.overviewWindow.label, style = MaterialTheme.typography.titleSmall)
            val open = { model.mintSection = MintSection.PLANS }
            due.forEach { o ->
                val day = if (o.dueDay == today) "Today" else if (o.state == OccurrenceState.OVERDUE) "Overdue" else o.dueDay.short()
                MintLine(onClick = open, onClickLabel = "Open Plans", trail = { Text(o.remainingMinor?.let { mint.show(it, o.bill.currency) } ?: "Pay", style = MaterialTheme.typography.titleSmall) }) {
                    IconRow("journal", o.bill.name, day)
                }
            }
            statements.forEach { (account, cycle) ->
                val day = if (cycle.dueDay == today) "Today" else if (cycle.state(today) == app.pokeplan.mint.CardCycles.State.OVERDUE) "Overdue" else cycle.dueDay.short()
                MintLine(onClick = open, onClickLabel = "Open Plans", trail = { Text(mint.show(cycle.remainingMinor, account.currency), style = MaterialTheme.typography.titleSmall) }) {
                    IconRow(accountIcon(account.type), account.name + " statement", day)
                }
            }
        }
    }
}

@Composable
private fun MintKeys(model: AppModel) {
    val data = model.mintData
    val mint = model.mint
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            PixelButton("Expense", { model.mintStartType = TxType.EXPENSE; model.mintSection = MintSection.ACTIVITY }, Modifier.weight(1f), ModuleAccent.MINT.accent, compact = true, main = true)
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
    }
}

@Composable
private fun MintMore(model: AppModel) {
    val data = model.mintData
    val mint = model.mint
    val today = model.store.today
    val accounts = remember(data.accounts, data.transactions) {
        MintRules.balances(data).filter { it.account.status == AccountStatus.ACTIVE && !it.account.hideFromTotal }.take(4)
    }
    val budgets = data.budgets.filter { it.status == PlanStatus.ACTIVE }.take(3)
    val showAccounts = data.settings.overviewAccounts && accounts.isNotEmpty()
    val showBudgets = data.settings.overviewBudgets && budgets.isNotEmpty()
    if (showAccounts || showBudgets) app.pokeplan.ui.theme.Accordion("Accounts and budgets") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (showAccounts) {
                SectionLabel("Accounts")
                accounts.forEach { b -> LabelValueRow(b.account.name, balanceText(mint, b.account, b.postedMinor), soft = true) }
            }
            if (showBudgets) {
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

@Composable
internal fun IconRow(icon: String, title: String, detail: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
        app.pokeplan.ui.ItemIcon(icon, size = 28.dp, description = null)
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
}
