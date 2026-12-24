package app.pokeplan.ui.mint

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import app.pokeplan.ui.heal.OpenSection
import app.pokeplan.ui.screens.LabelValueRow
import app.pokeplan.kit.Periods
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.fillMaxWidth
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
import app.pokeplan.mint.AccountStatus
import app.pokeplan.mint.BudgetPeriod
import app.pokeplan.mint.Installments
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.Money
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Report
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.DecimalField
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.FormBox
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.SectionGroup
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.short

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MintReviewView(model: AppModel, reports: Boolean) {
    val mint = model.mint
    val data = model.mintData
    val today = model.store.today
    val currency = data.settings.currency
    val (from, end) = MintRules.periodOf(BudgetPeriod.MONTHLY, today)
    val spent = MintRules.spent(data, from, end, currency)
    val earned = MintRules.earned(data, from, end, currency)
    if (reports) SectionGroup {
    app.pokeplan.ui.theme.LeadBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("This month")
            if (data.transactions.none { it.day >= from && it.day < end && it.currency == currency }) Text("Nothing recorded in ${Money.label(currency)} yet.", style = MaterialTheme.typography.bodyLarge)
            else {
                LabelValueRow("Money in", mint.show(earned, currency))
                LabelValueRow("Spent", mint.show(spent.coerceAtLeast(0), currency))
                LabelValueRow("Difference", mint.show(earned - spent, currency))
                val flow = Installments.cashFlow(data, from, end, currency)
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
    OpenSection {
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
                        LabelValueRow(r.payee, mint.show(r.averageMinor, currency) + ", about every " + r.everyDays + " days", soft = true)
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
    if (!reports) SectionGroup {
    var checking by remember { mutableStateOf<String?>(null) }
    val card = remember { BringIntoViewRequester() }
    LaunchedEffect(checking) { if (checking != null) card.bringIntoView() }
    if (data.accounts.any { it.status == AccountStatus.ACTIVE }) Box(Modifier.bringIntoViewRequester(card)) {
        androidx.compose.runtime.key(checking) { FormBox { Accordion("Balance check and reconciliation", startOpen = checking != null) { ReconcileCard(model, checking) } } }
    }
    OpenSection {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("Review")
            val items = mint.reviewInbox()
            if (items.isEmpty()) {
                Text("Nothing needs you right now.", style = MaterialTheme.typography.bodyLarge)
            } else {
                items.forEach { item ->
                    HorizontalDivider(color = Pixel.Border)
                    MintLine(
                        onClick = { if (item.kind == app.pokeplan.mint.ReviewInbox.Kind.BALANCE) checking = item.id.removePrefix("balance:") else openReviewItem(model, item) },
                        onClickLabel = "Open",
                        trail = {
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                PixelIconButton("clock", "Later", { mint.snoozeReview(item.id, 7) }, Pixel.InkSoft)
                                PixelIconButton("close", "Dismiss", { mint.snoozeReview(item.id, 30) }, Pixel.InkSoft)
                            }
                        },
                    ) {
                        Text(item.title, style = MaterialTheme.typography.bodyLarge)
                        Text(item.detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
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
private fun ReconcileCard(model: AppModel, start: String? = null) {
    val mint = model.mint
    val data = model.mintData
    val open = data.accounts.filter { it.status == AccountStatus.ACTIVE }
    if (open.isEmpty()) return
    var accountId by remember { mutableStateOf(start) }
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
                    r.day.short() + ", " + (if (adjusted) "adjusted" else "matched"),
                    "statement " + mint.show(r.statementMinor, cur) + ", Mint " + mint.show(r.bookMinor, cur),
                    soft = true,
                )
                if (r.reason.isNotBlank()) Text(r.reason, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
        message?.let { (text, tone) -> Report(model, text, tone) }
    }
}
