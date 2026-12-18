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
internal fun MintSettingsView(model: AppModel) {
    val mint = model.mint
    val settings = model.mintData.settings
    val scope = rememberCoroutineScope()
    var note by remember { mutableStateOf<String?>(null) }
    var asking by remember { mutableStateOf<MintKinds?>(null) }
    var askingAll by remember { mutableStateOf(false) }
    SectionGroup {
    AiReaderSettings(model)
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("Pokémon finds")
            ToggleRow("Find Pokémon from logging and reviews", settings.progression) { mint.setProgression(it) }
        }
    }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("Bill reminders")
            ToggleRow("Remind me about bills", settings.billReminders) { mint.setBillReminders(it) }
            if (settings.billReminders) run {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    val early = listOf(0 to "On the day", 1 to "1 day before", 2 to "2 days before", 3 to "3 days before", 7 to "A week before")
                    PixelDropdown(early.map { it.first }, settings.billReminderDays, { d -> early.firstOrNull { it.first == d }?.second ?: "" }, { d -> if (d != null) mint.setBillReminderDays(d) }, Modifier.weight(3f), key = accent, label = "How early")
                    PixelDropdown(listOf(8, 9, 12, 18, 20), settings.billReminderHour, { h -> if (h == null) "" else app.pokeplan.ui.AppFormats.hour(h) }, { h -> if (h != null) mint.setBillReminderHour(h) }, Modifier.weight(2f), key = accent, label = "At")
                }
                ToggleRow("Name the bill", settings.billReminderNames) { mint.setBillReminderNames(it) }
            }
        }
    }
    }
    SectionGroup {
    Accordion("Overview") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            OverviewCountsBox(model)
            ToggleRow("Accounts on the Overview", settings.overviewAccounts) { mint.setOverviewAccounts(it) }
            ToggleRow("Budgets on the Overview", settings.overviewBudgets) { mint.setOverviewBudgets(it) }
            ToggleRow("Coming up on the Overview", settings.overviewUpcoming) { mint.setOverviewUpcoming(it) }
            val staleChoices = listOf(7, 14, 30, 60, 90)
            PixelDropdown(staleChoices, settings.reviewStaleDays, { d -> if (d == null) "" else "Ask after $d days" }, { d -> if (d != null) mint.setReviewStaleDays(d) }, Modifier.fillMaxWidth(), key = accent, label = "Check a balance")
        }
    }
    Accordion("Days off") { PaydaysAndHolidays(model) }
    TextBox { Accordion("Categories", summary = model.mintData.categories.size.toString()) { CategoriesContent(model) } }
    }
    SectionGroup {
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("Privacy")
            ToggleRow("Hide amounts", settings.hideValues) { mint.setHideValues(it) }
            PixelDropdown(Money.common, settings.currency, { it ?: "" }, { c -> if (c != null) mint.setCurrency(c) }, Modifier.fillMaxWidth(), key = accent, label = "Currency")
        }
    }
    CaptureSettings(model)
    }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            val files = model.files
            Accordion("Export") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    if (files != null) {
                        PixelButton("Export everything", { note = files.save("pokelife-mint.json", mint.export()) }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent, compact = true)
                        PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            MintKinds.entries.forEach { k -> PixelButton("Export ${k.label.lowercase()}", { note = files.save("pokelife-mint-${k.name.lowercase()}.json", mint.export(setOf(k))) }, color = Pixel.InkSoft, compact = true) }
                        }
                    }
                    note?.let { Report(model, it) }
                }
            }
            Accordion("Erase data", startOpen = asking != null || askingAll) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    MintKinds.entries.forEach { k ->
                        if (asking == k) Confirm(
                            if (k == MintKinds.ACCOUNTS) "Erase all accounts and the records that belong to them? This cannot be undone." else "Erase all ${k.label.lowercase()}? This cannot be undone.",
                            "Erase", "Keep them", onConfirm = {
                                mint.erase(k)
                                // A waiting bank alert is MINT data too: erasing records must not leave one to come back.
                                if (k == MintKinds.ACCOUNTS || k == MintKinds.TRANSACTIONS) model.capture?.let { c -> scope.launch { c.erase() } }
                                asking = null
                            }, onKeep = { asking = null },
                        ) else PixelButton("Erase ${k.label.lowercase()}", { asking = k; askingAll = false }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                    }
                    if (askingAll) Confirm("Erase every Mint record? This cannot be undone.", "Erase all", "Keep them", onConfirm = {
                        mint.eraseAll()
                        model.capture?.let { c -> scope.launch { c.erase() } }
                        askingAll = false
                    }, onKeep = { askingAll = false })
                    else PixelButton("Erase all Mint records", { askingAll = true; asking = null }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                }
            }
        }
    }
}

/**
 * Turning MINT's reading of bank alerts on and off (MINT.md 10.4, INTEGRATIONS_AND_PRIVACY.md 7.3). Each source is its
 * own switch, off until the player turns it on, and Android's own permission is asked for first: nothing is read while
 * it is off, and what is read never leaves the phone.
 */
@Composable
private fun CaptureSettings(model: AppModel) {
    // Desktop and web have no bank alert to read: the whole box is Android's.
    val capture = model.capture ?: return
    val mint = model.mint
    val settings = model.mintData.settings
    val scope = rememberCoroutineScope()
    var note by remember { mutableStateOf<String?>(null) }
    var erasing by remember { mutableStateOf(false) }
    // Android binds a notification listener and wakes a receiver only while their part is switched on.
    val readScope = remember(model.mintData.accounts) { app.pokeplan.mint.CaptureScope.of(model.mintData.accounts) }
    LaunchedEffect(settings.captureNotifications, settings.captureMessages, readScope) {
        capture.watch(settings.captureNotifications, settings.captureMessages, readScope)
    }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("Capture from messages")
            Text(
                "An alert from your bank or wallet can become a record here without typing it. Reading happens on this phone only and nothing is uploaded. " +
                    "MINT reads only the banks on its list that you have an account for, and any app you pick on an account (Edit account, Additional details, App), and only the amount, the merchant, the account's last digits and the day: the rest of the message is dropped at once and never kept. " +
                    "What it reads is never posted by itself; it waits in the \"To confirm\" box, where you confirm, adjust or skip it. " +
                    "While one waits, a notification says only that a transaction is waiting: never an amount, a bank or a merchant.",
                style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
            )
            ToggleRow("Bank notifications", settings.captureNotifications) { on ->
                mint.setCaptureNotifications(on)
                if (on && !capture.notificationsGranted()) capture.openNotificationSettings()
            }
            PermissionBox(
                "Android shares notification access with every app, so MINT drops all but your banks' alerts.",
                allowed = !settings.captureNotifications || capture.notificationsGranted(),
                onAllow = { capture.openNotificationSettings() },
                onOpenSettings = { capture.openNotificationSettings() },
                denied = true,
            )
            ToggleRow("Bank text messages", settings.captureMessages) { on ->
                when {
                    !on -> mint.setCaptureMessages(false)
                    capture.messagesGranted() -> mint.setCaptureMessages(true)
                    else -> capture.requestMessages { granted -> mint.setCaptureMessages(granted); if (!granted) note = "Text messages were not allowed." }
                }
            }
            PermissionBox(
                "Allow reading text messages, then switch this on again.",
                allowed = !settings.captureMessages || capture.messagesGranted(),
                onAllow = { capture.requestMessages { granted -> mint.setCaptureMessages(granted); if (!granted) note = "Text messages were not allowed." } },
            )
            PermissionBox(
                "Notifications are off, so MINT cannot tell you when one arrives.",
                allowed = !(settings.captureNotifications || settings.captureMessages) || capture.alertNotificationsAllowed(),
                onAllow = { capture.requestAlertNotifications { granted -> if (!granted) note = "Notifications were not allowed." } },
            )
            val waiting = model.mintData.transactions.count { it.status == TxStatus.PENDING && it.captureRef != null }
            if (erasing) Confirm(
                "Erase the $waiting alerts still waiting? The rest of MINT is untouched.",
                "Erase", "Keep them",
                onConfirm = { scope.launch { capture.erase() }; mint.eraseCaptured(); erasing = false; note = null },
                onKeep = { erasing = false },
            ) else PixelButton(
                if (waiting == 0) "Erase captured alerts" else "Erase $waiting captured alerts",
                { erasing = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true,
            )
            note?.let { Report(model, it, NoticeTone.WARNING) }
        }
    }
}

@Composable
private fun NewCategoryRow(mint: app.pokeplan.app.mint.MintStore, kind: CategoryKind, onAdded: (app.pokeplan.mint.Category) -> Unit) {
    var name by remember { mutableStateOf("") }
    var refused by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        PixelField(name, { name = it.take(MintRules.NAME_MAX); refused = false }, Modifier.weight(1f), label = "Add category", placeholder = "Category name", singleLine = true)
        PixelButton("Add", { mint.addCategory(name, kind)?.let(onAdded) ?: run { refused = true } }, color = ModuleAccent.MINT.accent, enabled = name.isNotBlank())
    }
    if (refused) Text("There is already one with that name.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
}

@Composable
private fun CategoriesContent(model: AppModel) {
    val mint = model.mint
    val data = model.mintData
    var kind by remember { mutableStateOf(CategoryKind.EXPENSE) }
    var editing by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<String?>(null) }
    var openId by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    run {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                ChoiceChip("Spending", kind == CategoryKind.EXPENSE, { kind = CategoryKind.EXPENSE }, Modifier.weight(1f), key = accent)
                ChoiceChip("Income", kind == CategoryKind.INCOME, { kind = CategoryKind.INCOME }, Modifier.weight(1f), key = accent)
            }
            Column {
                data.categories.filter { it.kind == kind }.sortedBy { it.archived }.forEachIndexed { i, c ->
                    if (i > 0) HorizontalDivider(color = Pixel.Border)
                    MintLine(onClick = { openId = if (openId == c.id) null else c.id; editing = null; deleting = null }, onClickLabel = "Show options") {
                        Text(if (c.archived) "${c.name} (put away)" else c.name, style = MaterialTheme.typography.bodyLarge, color = if (c.archived) Pixel.InkSoft else Pixel.Ink)
                    }
                    if (openId == c.id) Column(Modifier.padding(bottom = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        if (editing == c.id) {
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                                PixelField(draft, { draft = it.take(MintRules.NAME_MAX) }, Modifier.weight(1f), label = "Name", singleLine = true)
                                PixelButton("Save", { mint.renameCategory(c.id, draft); editing = null; openId = null }, color = ModuleAccent.MINT.accent, enabled = draft.isNotBlank())
                            }
                        } else if (deleting == c.id) {
                            Text("Delete ${c.name}?", style = MaterialTheme.typography.bodyLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                PixelButton("Delete", { val before = model.mintData; note = mint.deleteCategory(c.id); if (note == null) model.offerUndo("Deleted: ${c.name}") { mint.restore(before) }; deleting = null; openId = null }, Modifier.weight(1f), Pixel.Danger, compact = true)
                                PixelButton("Keep it", { deleting = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                            }
                        } else Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                            PixelButton("Rename", { editing = c.id; draft = c.name; deleting = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                            PixelButton(if (c.archived) "Bring back" else "Put away", { mint.setCategoryArchived(c.id, !c.archived); openId = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                            PixelButton("Delete", { deleting = c.id; note = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                        }
                    }
                }
            }
            note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
            NewCategoryRow(mint, kind) { }
        }
    }
}
