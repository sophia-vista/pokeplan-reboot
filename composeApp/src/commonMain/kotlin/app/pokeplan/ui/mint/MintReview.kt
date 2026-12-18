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
internal fun MintReviewView(model: AppModel) {
    val mint = model.mint
    val data = model.mintData
    val today = model.store.today
    val currency = data.settings.currency
    val (from, end) = MintRules.periodOf(BudgetPeriod.MONTHLY, today)
    val spent = MintRules.spent(data, from, end, currency)
    val earned = MintRules.earned(data, from, end, currency)
    SectionGroup {
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("This month")
            if (data.transactions.none { it.day >= from && it.day < end && it.currency == currency }) Text("Nothing recorded in ${Money.label(currency)} yet.", style = MaterialTheme.typography.bodyLarge)
            else {
                LabelValueRow("Money in", mint.show(earned, currency))
                LabelValueRow("Spent", mint.show(spent.coerceAtLeast(0), currency))
                LabelValueRow("Difference", mint.show(earned - spent, currency))
                val flow = Installments.cashFlow(data, from, end, currency)
                // Three figures, one row each: a long sentence in the value column read badly on a phone (27 November 2026).
                LabelValueRow("Cash in", mint.show(flow.inflowMinor, currency))
                LabelValueRow("Cash out", mint.show(flow.outflowMinor, currency))
                LabelValueRow("Net movement", mint.show(flow.netMinor, currency))
                Text("Money that really moved through your wallets and banks; repaying a card or pay later counts as out.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                MintRules.spendingByCategory(data, from, end, currency).take(6).forEach { (id, minor) ->
                    LabelValueRow(data.categories.firstOrNull { it.id == id }?.name ?: "No category", mint.show(minor, currency), soft = true)
                }
            }
        }
    }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("Insights")
            val recurring = remember(data, today) { app.pokeplan.mint.MintInsights.recurring(data, today) }
            val changes = remember(data, today) { app.pokeplan.mint.MintInsights.changes(data, BudgetPeriod.MONTHLY, today, model.data.settings.weekStart).take(4) }
            val merchants = remember(data, today) { app.pokeplan.mint.MintInsights.merchants(data, today) }
            val forecast = remember(data, today) { app.pokeplan.mint.MintInsights.forecast(data, today, 30) }
            if (data.transactions.isEmpty()) {
                Text("Record a few expenses and this fills itself.", style = MaterialTheme.typography.bodyLarge)
            } else {
                if (recurring.isNotEmpty()) {
                    SectionLabel("Looks like a subscription")
                    recurring.take(4).forEach { r ->
                        LabelValueRow(r.payee, mint.show(r.averageMinor, currency) + " · about every " + r.everyDays + " days", soft = true)
                    }
                }
                if (changes.isNotEmpty()) {
                    SectionLabel("Against last month")
                    changes.forEach { c ->
                        val name = data.categories.firstOrNull { it.id == c.categoryId }?.name ?: "No category"
                        val sign = if (c.differenceMinor >= 0) "+" else "-"
                        LabelValueRow(name, sign + mint.show(kotlin.math.abs(c.differenceMinor), currency) + (c.percent?.let { " (" + it + "%)" } ?: ""), soft = true)
                    }
                }
                if (merchants.isNotEmpty()) {
                    SectionLabel("Where it goes")
                    merchants.forEach { m -> LabelValueRow(m.payee, mint.show(m.totalMinor, currency) + " in " + m.count + (if (m.count == 1) " record" else " records"), soft = true) }
                }
                SectionLabel("Next 30 days")
                LabelValueRow("Known payments", mint.show(forecast.comingOutMinor, currency), soft = true)
                LabelValueRow("Usual spending", mint.show(forecast.usualSpendingMinor, currency), soft = true)
                if (forecast.comingInMinor > 0) LabelValueRow("Expected in", mint.show(forecast.comingInMinor, currency), soft = true)
                LabelValueRow("Likely left", mint.show(forecast.netMinor, currency), soft = true)
                Text("A forecast from what is recorded, not a promise.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            Accordion("How available money is worked out") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    app.pokeplan.mint.MintInsights.availableLines(data, currency, today, app.pokeplan.mint.OverviewCounts.days(data, today))
                        .forEach { line -> Text(line, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
                }
            }
        }
    }
    }
    SectionGroup {
    if (data.accounts.any { it.status == AccountStatus.ACTIVE }) FormBox { Accordion("Balance check and reconciliation") { ReconcileCard(model) } }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("Review")
            val items = mint.reviewInbox()
            if (items.isEmpty()) {
                Text("Nothing needs you right now.", style = MaterialTheme.typography.bodyLarge)
            } else {
                items.forEach { item ->
                    HorizontalDivider(color = Pixel.Border)
                    MintLine(trail = { PixelButton("Open", { openReviewItem(model, item) }, color = Pixel.InkSoft, compact = true) }) {
                        Text(item.title, style = MaterialTheme.typography.bodyLarge)
                        Text(item.detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        PixelButton("Later", { mint.snoozeReview(item.id, 7) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                        PixelButton("Dismiss", { mint.snoozeReview(item.id, 30) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    }
                }
            }
            val snoozed = remember(data, today) { mint.reviewSnoozed() }
            if (snoozed.isNotEmpty()) Accordion("Put off (${snoozed.size})") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    snoozed.forEach { snooze ->
                        MintLine(trail = { PixelButton("Bring back", { mint.unsnoozeReview(snooze.id) }, color = Pixel.InkSoft, compact = true) }) {
                            Text(
                                snooze.id.removePrefix("balance:").let { rest -> if (snooze.id.startsWith("balance:")) data.accounts.firstOrNull { it.id == rest }?.let { "Check ${it.name}'s balance" } ?: "Balance check" else rest.replaceFirstChar { it.uppercase() } },
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text("Back on " + snooze.until.short(), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        }
                    }
                }
            }
            HorizontalDivider(color = Pixel.Border)
            val first = model.data.settings.weekStart
            val weekDone = data.reviews.any { Periods.weekStartOf(it.day, first) == Periods.weekStartOf(today, first) }
            PixelButton(if (weekDone) "Reviewed this week" else "Mark this week reviewed", { mint.finishReview(); model.effect(Sfx.ITEM_GET); model.say("Saved.") }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true, enabled = !weekDone && data.accounts.isNotEmpty())
        }
    }
    }
}

/** Opens the place where one review item is dealt with (MINT.md 9.1). */
private fun openReviewItem(model: AppModel, item: app.pokeplan.mint.ReviewInbox.Item) {
    when (item.kind) {
        app.pokeplan.mint.ReviewInbox.Kind.CONFIRM -> model.mintSection = null
        app.pokeplan.mint.ReviewInbox.Kind.IMPORTED -> model.mintSection = MintSection.IMPORT
        app.pokeplan.mint.ReviewInbox.Kind.MISSING,
        app.pokeplan.mint.ReviewInbox.Kind.FEES -> model.mintSection = MintSection.ACTIVITY
        app.pokeplan.mint.ReviewInbox.Kind.UPCOMING -> model.mintSection = MintSection.PLANS
        app.pokeplan.mint.ReviewInbox.Kind.BUDGET -> model.mintSection = MintSection.PLANS
        app.pokeplan.mint.ReviewInbox.Kind.BALANCE -> model.mintSection = MintSection.REVIEW
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReconcileCard(model: AppModel) {
    val mint = model.mint
    val data = model.mintData
    val open = data.accounts.filter { it.status == AccountStatus.ACTIVE }
    if (open.isEmpty()) return
    var accountId by remember { mutableStateOf<String?>(null) }
    var statement by remember { mutableStateOf("") }
    var check by remember { mutableStateOf<app.pokeplan.app.mint.MintStore.BalanceCheck?>(null) }
    var reason by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<Pair<String, NoticeTone>?>(null) }
    val account = open.firstOrNull { it.id == accountId } ?: open.first()
    val book = MintRules.balance(data, account).postedMinor
    val parsed = Money.parse(statement, account.currency)
    val history = mint.reconciliationHistory(account.id).take(4)
    val cur = account.currency
    FormStack {
        PixelDropdown(open.map { it.id }, account.id, { id -> open.firstOrNull { it.id == id }?.name ?: "" }, { id ->
            if (id != null) { accountId = id; check = null; reason = ""; message = null }
        }, Modifier.fillMaxWidth(), key = accent, label = "Account")
        LabelValueRow("In Mint", mint.show(book, cur))
        DecimalField(
            statement, { statement = it; check = null; message = null }, 16, Modifier.fillMaxWidth(),
            label = "Your statement says", large = true, prefix = cur, placeholder = "0.00",
        )
        Text(
            "A check writes nothing. Saving keeps it; a difference needs a reason.",
            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
        )
        FormSave("Check", {
            val reported = Money.parse(statement, cur)
            if (reported == null) { message = "Check the amount." to NoticeTone.WARNING; return@FormSave }
            check = mint.balanceCheck(account.id, reported)
            message = null
        }, if (check?.takeIf { it.account.id == account.id && it.reportedMinor == parsed } == null) ModuleAccent.MINT.accent else Pixel.InkSoft, enabled = parsed != null)
        val shown = check?.takeIf { it.account.id == account.id && it.reportedMinor == parsed }
        if (shown != null) {
            HorizontalDivider(color = Pixel.Border)
            if (shown.matches) {
                Text("They match: Mint has " + mint.show(shown.bookMinor, cur) + ".", style = MaterialTheme.typography.bodyLarge)
                PixelButton("Save reconciliation", {
                    mint.reconcile(account.id, shown.reportedMinor)
                    model.effect(Sfx.ITEM_GET); model.say("Saved."); check = null; statement = ""; message = null
                }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent, compact = true)
            } else {
                Text(
                    "Mint has " + mint.show(shown.bookMinor, cur) + "; the statement says " + mint.show(shown.reportedMinor, cur) + ". The statement is " +
                        mint.show(kotlin.math.abs(shown.differenceMinor), cur) + " " + (if (shown.differenceMinor > 0) "higher" else "lower") + ".",
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (shown.causes.isNotEmpty()) {
                    SectionLabel("What may explain it")
                    shown.causes.forEach { cause -> Text("\u2022 " + cause, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
                }
                PixelField(
                    reason, { reason = it.take(MintRules.NOTE_MAX) }, Modifier.fillMaxWidth(),
                    label = "Why the difference (needed to adjust)", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                FormSave("Save with the adjustment", {
                    if (reason.isBlank()) { message = "Say what the difference is for, in a few words." to NoticeTone.WARNING; return@FormSave }
                    val out = mint.reconcile(account.id, shown.reportedMinor, acceptAdjustment = true, reason = reason)
                    if (out.record == null) message = (out.refused ?: "Could not save. Try again.") to NoticeTone.WARNING
                    else { model.effect(Sfx.ITEM_GET); model.say("Adjustment recorded. Saved."); check = null; statement = ""; reason = ""; message = null }
                }, ModuleAccent.MINT.accent, enabled = reason.isNotBlank())
                PixelButton("Not now", { check = null }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            }
        }
        if (history.isNotEmpty()) {
            HorizontalDivider(color = Pixel.Border)
            SectionLabel("Earlier checks")
            history.forEach { r ->
                val adjusted = r.adjustmentTxId != null
                LabelValueRow(
                    r.day.short() + " \u00b7 " + (if (adjusted) "adjusted" else "matched"),
                    "statement " + mint.show(r.statementMinor, cur) + " \u00b7 Mint " + mint.show(r.bookMinor, cur),
                    soft = true,
                )
                if (r.reason.isNotBlank()) Text(r.reason, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
        message?.let { (text, tone) -> Report(model, text, tone) }
    }
}
