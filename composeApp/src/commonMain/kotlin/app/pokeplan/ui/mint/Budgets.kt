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
internal fun BudgetsView(model: AppModel) {
    val mint = model.mint
    val data = model.mintData
    val today = model.store.today
    var categoryId by remember { mutableStateOf<String?>(null) }
    var period by remember { mutableStateOf(BudgetPeriod.MONTHLY) }
    var amount by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var openId by remember { mutableStateOf<String?>(null) }
    var newAmount by remember { mutableStateOf("") }
    var newPeriod by remember { mutableStateOf(BudgetPeriod.MONTHLY) }
    var editMessage by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    var addingTarget by remember { mutableStateOf(false) }
    var targetName by remember { mutableStateOf("") }
    var targetAmount by remember { mutableStateOf("") }
    var targetAccounts by remember { mutableStateOf(emptyList<String>()) }
    var targetHasDay by remember { mutableStateOf(false) }
    var targetDay by remember { mutableStateOf(today) }
    var targetMessage by remember { mutableStateOf<String?>(null) }
    var openTargetId by remember { mutableStateOf<String?>(null) }
    var editTargetName by remember { mutableStateOf("") }
    var editTargetAmount by remember { mutableStateOf("") }
    var editTargetAccounts by remember { mutableStateOf(emptyList<String>()) }
    var editTargetHasDay by remember { mutableStateOf(false) }
    var editTargetDay by remember { mutableStateOf(today) }
    var editTargetMessage by remember { mutableStateOf<String?>(null) }
    val currency = data.settings.currency
    val budgets = data.budgets.filter { it.status != PlanStatus.ARCHIVED }
    SectionGroup {
    if (budgets.isNotEmpty()) TextBox {
        Column {
            budgets.forEachIndexed { i, b ->
                if (i > 0) HorizontalDivider(color = Pixel.Border)
                val p = MintRules.progress(data, b, today, model.data.settings.weekStart)
                val label = (data.categories.firstOrNull { it.id == b.categoryId }?.name ?: "Everything") + if (b.period != BudgetPeriod.MONTHLY) " · ${b.period.label.lowercase()}" else ""
                Column(Modifier.padding(vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    MintLine(
                        trail = {
                            Text(
                                if (b.status == PlanStatus.PAUSED) "paused" else if (p.remainingMinor >= 0) "${mint.show(p.remainingMinor, b.currency)} left" else "${mint.show(-p.remainingMinor, b.currency)} over",
                                style = MaterialTheme.typography.titleSmall,
                            )
                        },
                        onClick = { openId = if (openId == b.id) null else b.id; newAmount = Money.plain(b.plannedMinor, b.currency); newPeriod = b.period; editMessage = null }, onClickLabel = "Show options",
                    ) { Text(label, style = MaterialTheme.typography.bodyLarge) }
                    PixelBar((p.percent ?: 0) / 100f, color = ModuleAccent.MINT.accent, label = "$label: ${p.percent ?: 0} percent used")
                    if (p.carriedMinor != 0L) Text(
                        if (p.carriedMinor > 0) "Carried from the period before: ${mint.show(p.carriedMinor, b.currency)}" else "Overspent the period before by ${mint.show(-p.carriedMinor, b.currency)}",
                        style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                    )
                    MintRules.pace(p, today)?.let { pace ->
                        Text(
                            "At this pace the period reaches ${mint.show(pace, b.currency)}" + if (pace > b.plannedMinor) ", over the plan." else ".",
                            style = MaterialTheme.typography.bodyMedium, color = if (pace > b.plannedMinor) Pixel.Warning else Pixel.InkSoft,
                        )
                    }
                    if (openId == b.id) {
                        FormStack {
                        val recordsName = data.categories.firstOrNull { it.id == b.categoryId }?.name ?: "everything"
                        PixelButton("Records in $recordsName, ${if (b.period == BudgetPeriod.WEEKLY) "this week" else "this month"}", {
                            val (start, end) = MintRules.periodOf(b.period, model.store.today, model.data.settings.weekStart)
                            model.mintFilterCategory = b.categoryId
                            model.mintFilterRange = Triple(if (b.period == BudgetPeriod.WEEKLY) "This week" else "This month", start, end.minus(DatePeriod(days = 1)))
                            model.mintSection = MintSection.ACTIVITY
                        }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                        DecimalField(
                            newAmount, { newAmount = it }, 16, Modifier.fillMaxWidth(), label = "Planned amount",
                            large = true, prefix = b.currency, placeholder = "0.00",
                        )
                        FormDivider()
                        PixelChoice(BudgetPeriod.entries.toList(), newPeriod, { it?.label ?: "" }, { if (it != null) newPeriod = it }, label = "Period", key = accent)
                        val current = data.budgets.firstOrNull { it.id == b.id } ?: b
                        ToggleRow("Carry what is left into the next period", current.rollover) { mint.setBudgetRollover(b.id, it) }
                        if (current.rollover) Text("A period's leftover, or overspend, moves into the next one.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        editMessage?.let { Report(model, it, NoticeTone.WARNING) }
                        FormSave("Save", {
                            val minor = Money.parse(newAmount, b.currency)
                            val out = minor?.let { mint.updateBudget(b.id, it, newPeriod) }
                            editMessage = if (minor == null) "Check the amount." else out?.refused
                            if (out?.record != null) openId = null
                        }, ModuleAccent.MINT.accent, enabled = Money.parse(newAmount, b.currency) != null)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                            PixelButton(if (b.status == PlanStatus.PAUSED) "Resume" else "Pause", { mint.setBudgetStatus(b.id, if (b.status == PlanStatus.PAUSED) PlanStatus.ACTIVE else PlanStatus.PAUSED); openId = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                            PixelButton("Delete", { val before = model.mintData; mint.deleteBudget(b.id); openId = null; model.offerUndo("Deleted: budget") { mint.restore(before) } }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                        }
                        }
                    }
                }
            }
        }
    }
    val targets = data.savingsTargets.filter { it.status != PlanStatus.ARCHIVED }
    if (targets.isNotEmpty()) {
    TextBox {
        Column {
            PixelTitle("Savings targets")
            targets.forEachIndexed { index, target ->
                if (index > 0) HorizontalDivider(color = Pixel.Border)
                val progress = MintRules.savingsProgress(data, target)
                Column(Modifier.padding(vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    MintLine(
                        trail = { Text(if (target.status == PlanStatus.PAUSED) "paused" else "${progress.percent}%") },
                        onClick = {
                            openTargetId = if (openTargetId == target.id) null else target.id
                            editTargetName = target.name
                            editTargetAmount = Money.plain(target.targetMinor, target.currency)
                            editTargetAccounts = target.accountIds
                            editTargetHasDay = target.targetDay != null
                            editTargetDay = target.targetDay ?: today
                            editTargetMessage = null
                        },
                        onClickLabel = "Show savings target options",
                    ) { Text(target.name, style = MaterialTheme.typography.bodyLarge) }
                    val contributed = mint.savingsContributed(target.id)
                    Text(
                        "${mint.show(progress.savedMinor, target.currency)} of ${mint.show(target.targetMinor, target.currency)}" +
                            (target.targetDay?.let { " · by ${it.short()}" } ?: "") +
                            (if (contributed > 0) " · moved in " + mint.show(contributed, target.currency) + " in 30 days" else ""),
                        style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                    )
                    PixelBar(progress.percent / 100f, color = ModuleAccent.MINT.accent, label = "${target.name}: ${progress.percent} percent saved")
                    if (openTargetId == target.id) {
                        FormStack {
                            PixelField(editTargetName, { editTargetName = it.take(MintRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Target name", singleLine = true)
                            DecimalField(
                                editTargetAmount, { editTargetAmount = it }, 16, Modifier.fillMaxWidth(), label = "Target amount",
                                prefix = target.currency,
                            )
                            Text("One active target per account.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                            SavingsAccountChoices(model, target.currency, editTargetAccounts) { editTargetAccounts = it }
                            ToggleRow("Set a target date", editTargetHasDay) { editTargetHasDay = it }
                            if (editTargetHasDay) PixelDateField(editTargetDay, today, ModuleAccent.MINT.accent, { editTargetDay = it ?: editTargetDay }, min = today)
                            FormSave("Save target", {
                                val amountMinor = Money.parse(editTargetAmount, target.currency)
                                val result = if (amountMinor == null) null else mint.updateSavingsTarget(
                                    target.copy(name = editTargetName, targetMinor = amountMinor, accountIds = editTargetAccounts, targetDay = editTargetDay.takeIf { editTargetHasDay }),
                                )
                                editTargetMessage = if (amountMinor == null) "Check the amount." else result?.refused
                                if (result?.record != null) openTargetId = null
                            }, ModuleAccent.MINT.accent, enabled = editTargetName.isNotBlank() && Money.parse(editTargetAmount, target.currency) != null)
                            editTargetMessage?.let { Report(model, it, NoticeTone.WARNING) }
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                PixelButton(
                                    if (target.status == PlanStatus.PAUSED) "Resume" else "Pause",
                                    {
                                        editTargetMessage = mint.setSavingsTargetStatus(
                                            target.id, if (target.status == PlanStatus.PAUSED) PlanStatus.ACTIVE else PlanStatus.PAUSED,
                                        )
                                        if (editTargetMessage == null) openTargetId = null
                                    },
                                    Modifier.weight(1f), Pixel.InkSoft, compact = true,
                                )
                                PixelButton("Archive", {
                                    editTargetMessage = mint.setSavingsTargetStatus(target.id, PlanStatus.ARCHIVED)
                                    if (editTargetMessage == null) openTargetId = null
                                }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                            }
                            PixelButton("Delete target", {
                                val before = model.mintData
                                mint.deleteSavingsTarget(target.id)
                                openTargetId = null
                                model.offerUndo("Deleted: savings target") { mint.restore(before) }
                            }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                        }
                    }
                }
            }
        }
    }
    }
    if (!adding) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Add budget", { adding = true; addingTarget = false }, Modifier.weight(1f), ModuleAccent.MINT.accent, compact = true)
            PixelButton("Add savings target", { addingTarget = true; adding = false }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
    }
    if (adding) FormBox {
        FormStack {
            PixelTitle("Add budget")
            DecimalField(
                amount, { amount = it }, 16, Modifier.fillMaxWidth(), label = "Planned amount",
                large = true, prefix = currency, placeholder = "0.00",
            )
            FormDivider()
            FormGroup {
                val budgetCategories = data.categories.filter { it.kind == CategoryKind.EXPENSE && !it.archived }
                PixelDropdown(listOf<String?>(null) + budgetCategories.map { it.id }, categoryId, { id -> budgetCategories.firstOrNull { it.id == id }?.name ?: "Everything" }, { categoryId = it; amount = "" }, Modifier.fillMaxWidth(), key = accent, label = "Category")
                PixelChoice(BudgetPeriod.entries.toList(), period, { it?.label ?: "" }, { if (it != null) period = it }, label = "Period", key = accent)
                val usual = remember(categoryId, data.transactions) { mint.suggestedBudget(categoryId, currency) }
                if (usual > 0) PixelButton("Use " + mint.show(usual, currency) + ", the usual month", { amount = Money.plain(usual, currency) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            }
            FormSave("Save", {
                val minor = Money.parse(amount, currency)
                val out = minor?.let { mint.addBudget(it, currency, period, categoryId) }
                message = if (minor == null) "Check the amount." else out?.refused
                if (out?.record != null) { amount = ""; adding = false; model.haptic() }
            }, ModuleAccent.MINT.accent, enabled = amount.isNotBlank())
            message?.let { Report(model, it, NoticeTone.WARNING) }
        }
    }
    if (addingTarget) FormBox {
        FormStack {
            PixelTitle("Add savings target")
            PixelField(targetName, { targetName = it.take(MintRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Target name", singleLine = true)
            DecimalField(
                targetAmount, { targetAmount = it }, 16, Modifier.fillMaxWidth(), label = "Target amount",
                large = true, prefix = currency, placeholder = "0.00",
            )
            FormDivider()
            Text("One active target per account.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            SavingsAccountChoices(model, currency, targetAccounts) { targetAccounts = it }
            ToggleRow("Set a target date", targetHasDay) { targetHasDay = it }
            if (targetHasDay) PixelDateField(targetDay, today, ModuleAccent.MINT.accent, { targetDay = it ?: targetDay }, min = today)
            FormSave("Save target", {
                val minor = Money.parse(targetAmount, currency)
                val result = if (minor == null) null else mint.addSavingsTarget(targetName, minor, currency, targetAccounts, targetDay.takeIf { targetHasDay })
                targetMessage = if (minor == null) "Check the amount." else result?.refused
                if (result?.record != null) {
                    targetName = ""
                    targetAmount = ""
                    targetAccounts = emptyList()
                    targetHasDay = false
                    addingTarget = false
                    model.haptic()
                }
            }, ModuleAccent.MINT.accent, enabled = targetName.isNotBlank() && Money.parse(targetAmount, currency) != null)
            targetMessage?.let { Report(model, it, NoticeTone.WARNING) }
            PixelButton("Cancel", { addingTarget = false }, Modifier.fillMaxWidth(), Pixel.InkSoft)
        }
    }
    }
}
