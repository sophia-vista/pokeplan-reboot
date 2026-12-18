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
internal fun AccountsView(model: AppModel) {
    val mint = model.mint
    val data = model.mintData
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(AccountType.BANK) }
    var currency by remember { mutableStateOf(data.settings.currency) }
    var opening by remember { mutableStateOf("") }
    var limit by remember { mutableStateOf("") }
    var statementDay by remember { mutableStateOf("") }
    var dueDay by remember { mutableStateOf("") }
    var annualApr by remember { mutableStateOf("") }
    var interestGraceDays by remember { mutableStateOf("0") }
    val earn = remember { EarnDraft() }
    var more by remember { mutableStateOf(false) }
    var suffix by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("") }
    var card by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<Pair<String, NoticeTone>?>(null) }
    var open by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(data.accounts.isEmpty()) }
    var typesInfo by remember { mutableStateOf(false) }
    if (typesInfo) AccountTypesInfo { typesInfo = false }
    fun save() {
        val minor = if (opening.isBlank()) 0L else Money.parse(opening, currency)
        if (minor == null) { message = "Check the opening balance." to NoticeTone.WARNING; return }
        val limitMinor = if (Installments.allowedFor(type) && limit.isNotBlank()) Money.parse(limit, currency) else 0L
        if (limitMinor == null) { message = "Check the credit limit." to NoticeTone.WARNING; return }
        val aprBps = if (Installments.allowedFor(type) && annualApr.isNotBlank()) percentToBasisPoints(annualApr) else 0
        if (aprBps == null) { message = "Check the annual rate." to NoticeTone.WARNING; return }
        val grace = if (Installments.allowedFor(type)) interestGraceDays.toIntOrNull() ?: 0 else 0
        if (grace !in 0..MintRules.MAX_GRACE_DAYS) { message = "Enter a grace period from 0 to ${MintRules.MAX_GRACE_DAYS} days." to NoticeTone.WARNING; return }
        val earnBps = earn.basisPoints(type)
        if (earnBps == null) { message = "Check the interest rate and tax." to NoticeTone.WARNING; return }
        val first = data.accounts.none { it.status == AccountStatus.ACTIVE }
        val out = mint.addAccount(
            name, type, currency, minor, suffix = suffix, group = group, card = card, limitMinor = limitMinor,
            statementDay = if (Installments.allowedFor(type)) statementDay.toIntOrNull() ?: 0 else 0,
            dueDay = if (Installments.allowedFor(type)) dueDay.toIntOrNull() ?: 0 else 0,
            annualAprBasisPoints = aprBps, interestGraceDays = grace,
            earnRateBasisPoints = earnBps.first, earnSchedule = if (canEarn(type)) earn.schedule else EarnSchedule.OFF, earnTaxBasisPoints = earnBps.second, earnAutoPost = earn.autoPost,
        )
        if (out.record == null) message = (out.refused ?: "Could not save. Try again.") to NoticeTone.WARNING
        else {
            message = null; name = ""; opening = ""; limit = ""; statementDay = ""; dueDay = ""; annualApr = ""; interestGraceDays = "0"; earn.rate = ""; earn.tax = ""; earn.schedule = EarnSchedule.OFF; earn.autoPost = false; suffix = ""; group = ""; card = ""; more = false; adding = false; model.haptic()
            if (first) model.mintSection = null
        }
    }
    if (!adding) {
        SectionGroup {
            AccountList(model, open) { open = it }
            PixelButton("Add account", { adding = true }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent)
        }
        return
    }
    SectionGroup {
    AccountList(model, open) { open = it }
    FormBox {
        FormStack {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { PixelTitle("Where is this money?") }
                PixelButton("?", { typesInfo = true }, Modifier.semantics { contentDescription = "How account types work" }, Pixel.InkSoft, compact = true)
            }
            PixelField(name, { name = it.take(MintRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Name", placeholder = "GCash", singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
            FormDivider()
            FormGroup {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelDropdown(AccountType.entries.toList(), type, { it?.label ?: "" }, { t -> if (t != null) type = t }, Modifier.weight(2f), key = accent, label = "Type")
                    PixelDropdown(Money.common.take(6), currency, { it ?: "" }, { c -> if (c != null) currency = c }, Modifier.weight(1f), key = accent, label = "Currency")
                }
                DecimalField(
                    opening, { opening = it }, 16, Modifier.fillMaxWidth(),
                    label = if (Installments.allowedFor(type)) "Starting balance owed" else if (type.liability) "Amount owed now" else "Balance now",
                )
                if (Installments.allowedFor(type)) DecimalField(
                    limit, { limit = it }, 16, Modifier.fillMaxWidth(),
                    label = "Credit limit",
                )
                if (Installments.allowedFor(type)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelField(statementDay, { statementDay = dayInput(it) }, Modifier.weight(1f), label = "Statement day", singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    PixelField(dueDay, { dueDay = dayInput(it) }, Modifier.weight(1f), label = "Due day", singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                if (Installments.allowedFor(type)) {
                    DecimalField(
                        annualApr, { annualApr = it }, 6, Modifier.fillMaxWidth(),
                        label = "Annual rate for estimated interest (%)",
                    )
                    DigitsField(
                        interestGraceDays, { interestGraceDays = it }, 3, Modifier.fillMaxWidth(),
                        label = "Grace period (days)",
                    )
                    Text("Simple APR/365 estimate; not a lender quote.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
                EarnFields(type, earn)
            }
            FormDisclosure("Additional details", more, { more = !more }) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    CardColorPicker(card) { card = it }
                    PixelField(group, { group = it.take(MintRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Group", singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                    PixelField(suffix, { suffix = it.filter(Char::isLetterOrDigit).take(MintRules.SUFFIX_MAX) }, Modifier.fillMaxWidth(), label = "Last ${MintRules.SUFFIX_MAX} digits", singleLine = true)
                }
            }
            FormSave("Save", ::save, ModuleAccent.MINT.accent, enabled = name.isNotBlank())
            if (data.accounts.isNotEmpty()) PixelButton("Cancel", { adding = false; message = null }, Modifier.fillMaxWidth(), Pixel.InkSoft)
            message?.let { (text, tone) -> Report(model, text, tone) }
        }
    }
    }
}

@Composable
internal fun cardColor(style: CardStyle): Color = when (style) {
    CardStyle.PLAIN -> Pixel.InkSoft
    CardStyle.BLUE -> Pixel.Blue
    CardStyle.GREEN -> Pixel.Green
    CardStyle.GOLD -> Pixel.Warning
    CardStyle.VIOLET -> if (Pixel.dark) Color(0xFFA98CF0) else Color(0xFF6E45C2)
    CardStyle.SLATE -> Pixel.Ink
}


private val accountTypeNotes = listOf(
    AccountType.BANK to "Money in a bank. The balance is what you have.",
    AccountType.EWALLET to "An app wallet such as GCash or Maya.",
    AccountType.DIGITAL_BANK to "A bank that lives in an app.",
    AccountType.CASH to "Notes and coins you carry or keep at home.",
    AccountType.CREDIT_CARD to "Money you owe. The balance is what you owe.",
    AccountType.PAY_LATER to "Money you owe a buy-now-pay-later service such as SPayLater (BNPL). It is a credit line, not a wallet; you repay it in installments.",
    AccountType.LOAN to "Money you owe and pay back over time.",
    AccountType.OTHER_ASSET to "Anything else you own that has a value.",
    AccountType.OTHER_LIABILITY to "Anything else you owe.",
                    )

@Composable
private fun AccountTypesInfo(onClose: () -> Unit) {
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().padding(Spacing.L), contentAlignment = Alignment.Center) {
            TextBox {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                    PixelTitle("Account types")
                    accountTypeNotes.forEach { (t, note) ->
                        Column {
                            Text(t.label, style = MaterialTheme.typography.titleSmall)
                            Text(note, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        }
                    }
                    PixelButton("Close", onClose, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AccountOptions(model: AppModel, a: FinancialAccount, startEditing: Boolean = false, onDone: () -> Unit) {
    val mint = model.mint
    val hasPlans = model.mintData.plans.any { it.accountId == a.id }
    val accountTypes = AccountType.entries.filter { it.liability == a.type.liability && (!hasPlans || Installments.allowedFor(it)) }
    var asking by remember(a.id) { mutableStateOf(false) }
    var editing by remember(a.id) { mutableStateOf(startEditing) }
    var name by remember(a.id) { mutableStateOf(a.name) }
    var type by remember(a.id) { mutableStateOf(a.type) }
    var currency by remember(a.id) { mutableStateOf(a.currency) }
    var opening by remember(a.id) { mutableStateOf(Money.plain(a.openingMinor, a.currency)) }
    var statementDay by remember(a.id) { mutableStateOf(if (a.statementDay > 0) a.statementDay.toString() else "") }
    var dueDay by remember(a.id) { mutableStateOf(if (a.dueDay > 0) a.dueDay.toString() else "") }
    var annualApr by remember(a.id) { mutableStateOf(percentText(a.annualAprBasisPoints)) }
    var interestGraceDays by remember(a.id) { mutableStateOf(a.interestGraceDays.toString()) }
    val earn = remember(a.id) { EarnDraft(percentText(a.earnRateBasisPoints), a.earnSchedule, percentText(a.earnTaxBasisPoints), a.earnAutoPost) }
    var limit by remember(a.id) { mutableStateOf(if (a.limitMinor > 0) Money.plain(a.limitMinor, a.currency) else "") }
    var institution by remember(a.id) { mutableStateOf(a.institution) }
    var group by remember(a.id) { mutableStateOf(a.group) }
    var suffix by remember(a.id) { mutableStateOf(a.suffix) }
    var card by remember(a.id) { mutableStateOf(a.card) }
    var hideTotal by remember(a.id) { mutableStateOf(a.hideFromTotal) }
    var appPackage by remember(a.id) { mutableStateOf(a.appPackage) }
    var refused by remember(a.id) { mutableStateOf<String?>(null) }
    var removingQr by remember(a.id) { mutableStateOf(false) }
    var moreEdit by remember(a.id) { mutableStateOf(a.institution.isNotEmpty() || a.group.isNotEmpty() || a.suffix.isNotEmpty()) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.padding(bottom = Spacing.S)) {
        if (!editing && !asking && a.receiveQr.isNotEmpty()) ReceiveMoney(model, a) { refused = it }
        if (editing) {
            val locked = mint.hasHistory(a.id)
            val minor = Money.parse(opening.ifBlank { "0" }, currency)
            FormStack {
                PixelField(name, { name = it.take(MintRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Name", singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
                FormGroup {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        PixelDropdown(accountTypes, type, { it?.label ?: "" }, { t -> if (t != null) type = t }, Modifier.weight(2f), key = accent, label = "Type")
                        if (!locked) PixelDropdown(
                            Money.common.take(6), currency, { it ?: "" },
                            { c -> if (c != null && c != currency) { opening = Money.parse(opening.ifBlank { "0" }, currency)?.let { m -> Money.plain(m, c) } ?: opening; currency = c } },
                            Modifier.weight(1f), key = accent, label = "Currency",
                        )
                    }
                    DecimalField(
                        opening, { opening = it }, 16, Modifier.fillMaxWidth(),
                        label = if (Installments.allowedFor(type)) "Starting balance owed" else if (type.liability) "Amount owed when you started tracking" else "Balance when you started tracking",
                    )
                    if (Installments.allowedFor(type)) DecimalField(
                        limit, { limit = it }, 16, Modifier.fillMaxWidth(),
                        label = "Credit limit",
                    )
                    if (Installments.allowedFor(type)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        PixelField(statementDay, { statementDay = dayInput(it) }, Modifier.weight(1f), label = "Statement day", singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        PixelField(dueDay, { dueDay = dayInput(it) }, Modifier.weight(1f), label = "Due day", singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    }
                    if (Installments.allowedFor(type)) {
                        DecimalField(
                            annualApr, { annualApr = it }, 6, Modifier.fillMaxWidth(),
                            label = "Annual rate for estimated interest (%)",
                        )
                        DigitsField(
                            interestGraceDays, { interestGraceDays = it }, 3, Modifier.fillMaxWidth(),
                            label = "Grace period (days)",
                        )
                        Text("Simple APR/365 estimate; not a lender quote.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    }
                    EarnFields(type, earn)
                }
                ToggleRow("Hide from total", hideTotal) { hideTotal = it }
                FormDisclosure("Additional details", moreEdit, { moreEdit = !moreEdit }) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        CardColorPicker(card) { card = it }
                        if (model.images != null) ReceiveMoneyEdit(model, a, removingQr, { removingQr = it }) { refused = it }
                        model.appLauncher?.let { AppPick(it, appPackage) { appPackage = it } }
                        PixelField(institution, { institution = it.take(MintRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Bank or provider", singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
                        PixelField(group, { group = it.take(MintRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Group", singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                        PixelField(suffix, { suffix = it.filter(Char::isLetterOrDigit).take(MintRules.SUFFIX_MAX) }, Modifier.fillMaxWidth(), label = "Last ${MintRules.SUFFIX_MAX} digits", singleLine = true)
                    }
                }
                FormSave("Save", {
                    val limitMinor = if (Installments.allowedFor(type) && limit.isNotBlank()) Money.parse(limit, currency) else 0L
                    val aprBps = if (Installments.allowedFor(type) && annualApr.isNotBlank()) percentToBasisPoints(annualApr) else 0
                    val grace = if (Installments.allowedFor(type)) interestGraceDays.toIntOrNull() ?: 0 else 0
                    val earnBps = earn.basisPoints(type)
                    if (earnBps == null) refused = "Check the interest rate and tax."
                    else if (minor == null) refused = "Check the balance."
                    else if (limitMinor == null) refused = "Check the credit limit."
                    else if (aprBps == null) refused = "Check the annual rate."
                    else if (grace !in 0..MintRules.MAX_GRACE_DAYS) refused = "Enter a grace period from 0 to ${MintRules.MAX_GRACE_DAYS} days."
                    else mint.updateAccount(a.copy(
                        limitMinor = limitMinor, statementDay = if (Installments.allowedFor(type)) statementDay.toIntOrNull() ?: 0 else 0,
                        dueDay = if (Installments.allowedFor(type)) dueDay.toIntOrNull() ?: 0 else 0,
                        annualAprBasisPoints = aprBps, interestGraceDays = grace,
                        earnRateBasisPoints = earnBps?.first ?: 0, earnSchedule = if (canEarn(type)) earn.schedule else EarnSchedule.OFF, earnTaxBasisPoints = earnBps?.second ?: 0, earnAutoPost = earn.autoPost,
                        name = name, type = type, currency = currency, openingMinor = minor,
                        institution = institution, group = group, suffix = suffix, card = card,
                        hideFromTotal = hideTotal, appPackage = appPackage,
                    ))
                        .let { if (it.record != null) { editing = false; refused = null; onDone() } else refused = it.refused }
                }, ModuleAccent.MINT.accent, enabled = name.isNotBlank())
                PixelButton("Cancel", { editing = false; refused = null }, Modifier.fillMaxWidth(), Pixel.InkSoft)
            }
        } else if (asking) {
            Confirm("Delete ${a.name}? An account with records cannot be deleted.", "Delete", onConfirm = { val before = model.mintData; refused = mint.deleteAccount(a.id); asking = false; if (refused == null) { model.offerUndo("Deleted: ${a.name}") { mint.restore(before) }; onDone() } }, onKeep = { asking = false })
        } else Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (Installments.allowedFor(a.type)) {
                CreditLine(model, a) { refused = it }
                CreditStatements(model, a)
            }
            val launcher = model.appLauncher
            val appLabel = if (a.appPackage.isNotEmpty()) launcher?.label(a.appPackage) else null
            if (launcher != null && appLabel != null) PixelButton(
                "Open ${if (appLabel.length > 14) appLabel.take(13) + "…" else appLabel}",
                { if (!launcher.open(a.appPackage)) refused = "Could not open that app. Is it installed?" }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent, compact = true,
            )
            QuickBalance(model, a)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelButton("Edit", { editing = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                when (a.status) {
                    AccountStatus.ACTIVE -> PixelButton("Archive", { mint.setAccountStatus(a.id, AccountStatus.ARCHIVED); onDone() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    AccountStatus.ARCHIVED -> PixelButton("Restore", { mint.setAccountStatus(a.id, AccountStatus.ACTIVE); onDone() }, Modifier.weight(1f), ModuleAccent.MINT.accent, compact = true)
                    AccountStatus.CLOSED -> PixelButton("Restore", { refused = mint.reopenAccount(a.id); if (refused == null) onDone() }, Modifier.weight(1f), ModuleAccent.MINT.accent, compact = true)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelButton("Records", { model.mintFilterAccount = a.id; model.mintSection = MintSection.ACTIVITY }, Modifier.weight(1f), ModuleAccent.MINT.accent, compact = true)
                PixelButton("Delete", { asking = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            }
            if (a.status == AccountStatus.CLOSED) Text("Archived", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            mint.accountDeletionReason(a.id)?.let { reason -> Text(reason, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
        }
        refused?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

/**
 * Updating a balance from the account itself (MINT.md 4.4, 5.8): type what the bank app shows, compare it with Mint,
 * and record the reconciliation — with the reason an adjustment needs — without leaving the account.
 */
@Composable
private fun QuickBalance(model: AppModel, a: FinancialAccount) {
    val mint = model.mint
    var open by remember(a.id) { mutableStateOf(false) }
    var text by remember(a.id) { mutableStateOf("") }
    var reason by remember(a.id) { mutableStateOf("") }
    var check by remember(a.id) { mutableStateOf<app.pokeplan.app.mint.MintStore.BalanceCheck?>(null) }
    var note by remember(a.id) { mutableStateOf<String?>(null) }
    val fresh = mint.accountFreshness(a.id)
    val line = buildList {
        fresh?.lastActivity?.let { add("moved " + agoText(it, model.store.today)) }
        add("checked " + (fresh?.lastChecked?.let { agoText(it, model.store.today) } ?: "never"))
    }.joinToString(" · ")
    if (!open) {
        Text(line, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        PixelButton("Update the balance", { open = true; check = null; note = null }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    } else {
        Text(line, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        DecimalField(
            text, { text = it; check = null; note = null }, 16, Modifier.fillMaxWidth(),
            label = "Balance in the bank app", prefix = a.currency,
        )
        val shown = check
        if (shown != null) {
            if (shown.matches) {
                Text("It matches: " + mint.show(shown.bookMinor, a.currency) + ".", style = MaterialTheme.typography.bodyLarge)
                PixelButton("Save check", {
                    mint.reconcile(a.id, shown.reportedMinor)
                    note = null; open = false; model.say("Saved."); model.haptic()
                }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent, compact = true)
            } else {
                Text(
                    "Mint has " + mint.show(shown.bookMinor, a.currency) + "; the bank says " + mint.show(shown.reportedMinor, a.currency) + " — " +
                        mint.show(kotlin.math.abs(shown.differenceMinor), a.currency) + " " + (if (shown.differenceMinor > 0) "higher" else "lower") + ".",
                    style = MaterialTheme.typography.bodyLarge,
                )
                shown.causes.forEach { cause -> Text("\u2022 " + cause, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
                PixelField(
                    reason, { reason = it.take(MintRules.NOTE_MAX) }, Modifier.fillMaxWidth(),
                    label = "Why the difference (needed to adjust)", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                FormSave("Save adjustment", {
                    if (reason.isBlank()) { note = "Say what the difference is for, in a few words."; return@FormSave }
                    val out = mint.reconcile(a.id, shown.reportedMinor, acceptAdjustment = true, reason = reason)
                    if (out.record == null) note = out.refused ?: "Could not save. Try again."
                    else { note = null; open = false; reason = ""; text = ""; model.say("Adjustment recorded."); model.haptic() }
                }, ModuleAccent.MINT.accent, enabled = reason.isNotBlank())
                if (reason.isBlank()) Text("Say what the difference is for.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            PixelButton("Compare", {
                val reported = Money.parse(text, a.currency)
                if (reported == null) note = "Check the amount."
                else { check = mint.balanceCheck(a.id, reported); note = null }
            }, Modifier.weight(1f), ModuleAccent.MINT.accent, compact = true)
            PixelButton("Cancel", { open = false; check = null; note = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
        note?.let { message -> Report(model, message, NoticeTone.WARNING) }
    }
}

@Composable
private fun CreditStatements(model: AppModel, account: FinancialAccount) {
    val mint = model.mint
    val today = model.store.today
    val records = model.mintData.creditStatements.filter { it.accountId == account.id }.sortedByDescending { it.statementDay }
    var adding by remember(account.id) { mutableStateOf(false) }
    var statementDay by remember(account.id) { mutableStateOf(today) }
    var statementBalance by remember(account.id) { mutableStateOf("") }
    var minimumPayment by remember(account.id) { mutableStateOf("") }
    var dueDay by remember(account.id) { mutableStateOf(today.plus(DatePeriod(days = 14))) }
    var message by remember(account.id) { mutableStateOf<String?>(null) }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("Statements")
            Text("Reference only; balance unchanged.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Text("Interest estimated when you record a statement.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            records.forEach { statement ->
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    Text(
                        "${statement.statementDay.short()} · ${mint.show(statement.statementBalanceMinor, account.currency)} statement · ${mint.show(statement.minimumPaymentMinor, account.currency)} minimum",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        "Due ${statement.dueDay.short()}" +
                            (if (statement.estimatedInterestTxId == null) "" else " · estimated interest recorded"),
                        style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                    )
                }
            }
            if (account.status == AccountStatus.ACTIVE) {
                PixelButton(if (adding) "Cancel" else "Save statement", { adding = !adding; message = null }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent, compact = true)
                if (adding) FormStack {
                    val cardCycle = mint.currentCardCycle(account.id)
                    if (cardCycle != null && cardCycle.billedMinor > 0 && cardCycle.statementId == null) PixelButton("Use the card's cycle", {
                        statementDay = cardCycle.statementDay
                        statementBalance = Money.plain(cardCycle.billedMinor, account.currency)
                        dueDay = cardCycle.dueDay
                    }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                    FieldLabel("Statement date")
                    PixelDateField(statementDay, today, ModuleAccent.MINT.accent, { statementDay = it ?: statementDay }, min = account.openingDay)
                    DecimalField(
                        statementBalance, { statementBalance = it }, 16, Modifier.fillMaxWidth(), label = "Statement balance",
                        prefix = account.currency,
                    )
                    DecimalField(
                        minimumPayment, { minimumPayment = it }, 16, Modifier.fillMaxWidth(), label = "Minimum payment",
                        prefix = account.currency,
                    )
                    FieldLabel("Payment due date")
                    PixelDateField(dueDay, today, ModuleAccent.MINT.accent, { dueDay = it ?: dueDay }, min = statementDay)
                    message?.let { Report(model, it, NoticeTone.WARNING) }
                    FormSave("Save statement", {
                        val balance = Money.parse(statementBalance, account.currency)
                        val minimum = Money.parse(minimumPayment, account.currency)
                        if (balance == null || minimum == null) message = "Check both statement amounts."
                        else {
                            val result = mint.recordCreditStatement(account.id, statementDay, balance, minimum, dueDay)
                            val saved = result.record
                            message = result.refused
                            if (saved != null) {
                                adding = false
                                statementBalance = ""
                                minimumPayment = ""
                                model.say(if (saved.estimatedInterestTxId == null) "Statement saved." else "Statement saved with an estimated interest record.")
                            }
                        }
                    }, ModuleAccent.MINT.accent, enabled = Money.parse(statementBalance, account.currency) != null && Money.parse(minimumPayment, account.currency) != null)
                }
            }
        }
    }
}

@OptIn(ExperimentalEncodingApi::class)
@Composable
private fun ReceiveMoney(model: AppModel, a: FinancialAccount, problem: (String?) -> Unit) {
    val hide = model.mintData.settings.hideValues
    val bitmap = remember(a.receiveQr) { if (a.receiveQr.isEmpty()) null else runCatching { Base64.decode(a.receiveQr).decodeToImageBitmap() }.getOrNull() }
    // The QR opens in the shared viewer: light field, hard edges, full brightness while it is up, and Share.
    val openFull = {
        model.photoViewer.open(
            listOf(MediaItem("receive-${a.id}", MediaSources.base64(a.receiveQr), title = "${a.name} QR code")),
            config = PhotoViewerConfig(
                allowShare = true, showImageCounter = false, backdrop = ViewerBackdrop.LIGHT, crisp = true, brightScreen = true,
                module = ModuleAccent.MINT, shareLabel = "QR code",
            ),
        )
    }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S), horizontalAlignment = Alignment.CenterHorizontally) {
            PixelTitle("Receive money", Modifier.fillMaxWidth())
            val desc = if (hide) "Receive money QR code for ${a.name}, hidden" else "Receive money QR code for ${a.name}"
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (hide) Box(Modifier.fillMaxWidth(0.7f).aspectRatio(1f).clip(PixelShape).background(Pixel.Border).semantics { contentDescription = desc }, contentAlignment = Alignment.Center) {
                    Text("Hidden", style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
                }
                else if (bitmap != null) Image(
                    bitmap, desc,
                    Modifier.fillMaxWidth().aspectRatio(bitmap.width.toFloat() / bitmap.height)
                        .clickable(role = Role.Button, onClickLabel = "Open receive money QR code full screen") { openFull() },
                    contentScale = ContentScale.Fit, filterQuality = qrFilter(bitmap),
                )
                else Text("Could not show it", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            if (!hide && bitmap != null) PixelButton("Open", openFull, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent, compact = true)
        }
    }
}

@OptIn(ExperimentalEncodingApi::class)
@Composable
private fun ReceiveMoneyEdit(model: AppModel, a: FinancialAccount, removing: Boolean, setRemoving: (Boolean) -> Unit, problem: (String?) -> Unit) {
    val mint = model.mint
    val bitmap = remember(a.receiveQr) { if (a.receiveQr.isEmpty()) null else runCatching { Base64.decode(a.receiveQr).decodeToImageBitmap() }.getOrNull() }
    fun choose() {
        model.images?.choose { png, why ->
            if (png == null) { problem(why); return@choose }
            val out = mint.setReceiveQr(a.id, Base64.encode(png))
            problem(if (out.record == null) (out.refused ?: "Could not save the picture. Try again.") else null)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        FieldLabel("Receive money")
        if (a.receiveQr.isEmpty()) PixelButton("Add QR code", { choose() }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent, compact = true)
        else {
            if (bitmap != null) Image(bitmap, "Receive money QR code for ${a.name}", Modifier.fillMaxWidth(0.4f).aspectRatio(bitmap.width.toFloat() / bitmap.height), contentScale = ContentScale.Fit, filterQuality = qrFilter(bitmap))
            if (removing) Confirm("Remove this QR code?", "Remove", onConfirm = { mint.setReceiveQr(a.id, ""); setRemoving(false) }, onKeep = { setRemoving(false) })
            else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelButton("Replace", { choose() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                PixelButton("Remove", { setRemoving(true) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            }
        }
    }
}

internal fun qrFilter(b: androidx.compose.ui.graphics.ImageBitmap) =
    if (b.width.toFloat() / b.height in 0.9f..1.1f) FilterQuality.None else FilterQuality.Medium

internal const val PAGE = 25
