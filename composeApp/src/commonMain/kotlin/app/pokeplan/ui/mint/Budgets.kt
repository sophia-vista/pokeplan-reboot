package app.pokeplan.ui.mint

import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.screens.FormSetting
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.kept
import app.pokeplan.ui.screens.formDraft
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.plan.EventTitleField
import app.pokeplan.mint.BudgetPeriod
import app.pokeplan.mint.CategoryKind
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.Money
import app.pokeplan.mint.PlanStatus
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Report
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.DecimalField
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.ToggleRow
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.FormBox
import app.pokeplan.ui.screens.FormDivider
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.SectionGroup
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.screens.stillMotion

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BudgetsView(model: AppModel) {
    val mint = model.mint
    val data = model.mintData
    val today = model.store.today
    var openId by remember { mutableStateOf<String?>(null) }
    var newAmount by remember { mutableStateOf<String?>(null) }
    var newPeriod by remember { mutableStateOf(BudgetPeriod.MONTHLY) }
    var newExcluded by remember { mutableStateOf(emptyList<String>()) }
    var leaveOpen by remember { mutableStateOf(false) }
    var editMessage by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    var addingTarget by remember { mutableStateOf(false) }
    var openTargetId by remember { mutableStateOf<String?>(null) }
    var editTargetName by remember { mutableStateOf("") }
    var editTargetAmount by remember { mutableStateOf<String?>(null) }
    var editTargetAccounts by remember { mutableStateOf(emptyList<String>()) }
    var editTargetHasDay by remember { mutableStateOf(false) }
    var editTargetDay by remember { mutableStateOf(today) }
    var editTargetMessage by remember { mutableStateOf<String?>(null) }
    val currency = data.settings.currency
    val budgets = data.budgets.filter { it.status != PlanStatus.ARCHIVED }
    val page = LocalMintPage.current
    fun deleteBudget(id: String) {
        val before = model.mintData
        mint.deleteBudget(id)
        openId = null
        model.offerUndo("Deleted: budget", mint.undoTo(before))
    }
    fun deleteTarget(id: String) {
        val before = model.mintData
        mint.deleteSavingsTarget(id)
        openTargetId = null
        model.offerUndo("Deleted: savings target", mint.undoTo(before))
    }
    SectionGroup {
    if (budgets.isNotEmpty()) Column {
            budgets.forEachIndexed { i, b ->
                if (i > 0) Rule()
                val p = MintRules.progress(data, b, today, model.data.settings.weekStart)
                val label = (data.categories.firstOrNull { it.id == b.categoryId }?.name ?: "Everything") + if (b.period != BudgetPeriod.MONTHLY) ", ${b.period.label.lowercase()}" else ""
                Column(Modifier.padding(vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    androidx.compose.runtime.key(b.id) {
                        app.pokeplan.ui.screens.SwipeRow({ deleteBudget(b.id) }, "Delete budget", model.stillMotion()) {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                MintLine(
                                    trail = {
                                        Text(
                                            if (b.status == PlanStatus.PAUSED) "paused"
                                            else if (p.remainingMinor >= 0) "${mint.show(b.plannedMinor + p.carriedMinor - p.remainingMinor, b.currency)} of ${mint.show(b.plannedMinor + p.carriedMinor, b.currency)}"
                                            else "${mint.show(-p.remainingMinor, b.currency)} over",
                                            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                                        )
                                    },
                                    onClick = { openId = if (openId == b.id) null else b.id; newAmount = null; newPeriod = b.period; newExcluded = b.excluded; leaveOpen = false; editMessage = null }, onClickLabel = "Show options",
                                ) { Text(label, style = MaterialTheme.typography.bodyLarge) }
                                PixelBar((p.percent ?: 0) / 100f, color = ModuleAccent.MINT.accent, label = "$label: ${p.percent ?: 0} percent used")
                                if (p.carriedMinor != 0L) Text(
                                    if (p.carriedMinor > 0) "Carried from the period before: ${mint.show(p.carriedMinor, b.currency)}" else "Overspent the period before by ${mint.show(-p.carriedMinor, b.currency)}",
                                    style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                                )
                                MintRules.pace(p, today)?.takeIf { it > b.plannedMinor || openId == b.id }?.let { pace ->
                                    Text(
                                        "At this pace the period reaches ${mint.show(pace, b.currency)}" + if (pace > b.plannedMinor) ", over the plan." else ".",
                                        style = MaterialTheme.typography.bodyMedium, color = if (pace > b.plannedMinor) Pixel.Warning else Pixel.InkSoft,
                                    )
                                }
                            }
                        }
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
                            amountShown(newAmount, b.plannedMinor, b.currency, data.settings.hideValues), { newAmount = it }, 16, Modifier.fillMaxWidth(), label = "Planned amount",
                            large = true, prefix = b.currency, placeholder = if (data.settings.hideValues) HIDDEN_AMOUNT else "0.00",
                        )
                        FormDivider()
                        var line by remember(b.id) { mutableStateOf<String?>(null) }
                        GroupBox {
                            FormSetting("Period", newPeriod.label, line, { line = it }) {
                                PixelChoice(BudgetPeriod.entries.toList(), newPeriod, { it?.label ?: "" }, { if (it != null) { newPeriod = it; line = null } }, label = "Period", key = accent)
                            }
                        }
                        val current = data.budgets.firstOrNull { it.id == b.id } ?: b
                        if (b.categoryId == null) LeaveOut(data, newExcluded, leaveOpen, { leaveOpen = !leaveOpen }) { newExcluded = it }
                        ToggleRow("Carry what is left into the next period", current.rollover) { mint.setBudgetRollover(b.id, it) }
                        if (current.rollover) Text("A period's leftover, or overspend, moves into the next one.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        editMessage?.let { Report(model, it, NoticeTone.WARNING) }
                        FormSave("Save", {
                            val minor = amountEdited(newAmount, b.plannedMinor, b.currency, data.settings.hideValues)
                            val out = minor?.let { mint.updateBudget(b.id, it, newPeriod, newExcluded) }
                            editMessage = if (minor == null) "Check the amount." else out?.refused
                            if (out?.record != null) openId = null
                        }, ModuleAccent.MINT.accent, enabled = amountEdited(newAmount, b.plannedMinor, b.currency, data.settings.hideValues) != null)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                            PixelButton(if (b.status == PlanStatus.PAUSED) "Resume" else "Pause", { mint.setBudgetStatus(b.id, if (b.status == PlanStatus.PAUSED) PlanStatus.ACTIVE else PlanStatus.PAUSED); openId = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                            PixelButton("Delete", { deleteBudget(b.id) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                        }
                        }
                    }
                }
            }
    }
    val targets = data.savingsTargets.filter { it.status != PlanStatus.ARCHIVED }
    if (targets.isNotEmpty()) {
        Column {
            Text("Saving for", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            targets.forEachIndexed { index, target ->
                if (index > 0) Rule()
                val progress = MintRules.savingsProgress(data, target)
                Column(Modifier.padding(vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    androidx.compose.runtime.key(target.id) {
                        app.pokeplan.ui.screens.SwipeRow({ deleteTarget(target.id) }, "Delete savings target", model.stillMotion()) {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                MintLine(
                                    trail = { Text(if (target.status == PlanStatus.PAUSED) "paused" else "${progress.percent}%") },
                                    onClick = {
                                        openTargetId = if (openTargetId == target.id) null else target.id
                                        editTargetName = target.name
                                        editTargetAmount = null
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
                                        (target.targetDay?.let { ", by ${it.short()}" } ?: "") +
                                        (if (contributed > 0) ", moved in " + mint.show(contributed, target.currency) + " in 30 days" else ""),
                                    style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                                )
                                PixelBar(progress.percent / 100f, color = ModuleAccent.MINT.accent, label = "${target.name}: ${progress.percent} percent saved")
                            }
                        }
                    }
                    if (openTargetId == target.id) {
                        FormStack {
                            PixelField(editTargetName, { editTargetName = it.take(MintRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Target name", singleLine = true, large = true)
                            var line by remember(target.id) { mutableStateOf<String?>(null) }
                            GroupBox {
                                val typed = editTargetAmount
                                val shownAmount = typed?.takeUnless { untouched(it, data.settings.hideValues) }?.let { if (it.isBlank()) "" else "${target.currency} $it" } ?: mint.show(target.targetMinor, target.currency)
                                FormSetting("Target amount", shownAmount, line, { line = it }) {
                                    DecimalField(
                                        amountShown(editTargetAmount, target.targetMinor, target.currency, data.settings.hideValues), { editTargetAmount = it }, 16, Modifier.fillMaxWidth(), label = "Target amount",
                                        prefix = target.currency, placeholder = if (data.settings.hideValues) HIDDEN_AMOUNT else null,
                                    )
                                }
                                FormSetting("Accounts", if (editTargetAccounts.isEmpty()) "" else "${editTargetAccounts.size} chosen", line, { line = it }, "Choose") {
                                    Text("One active target per account.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                                    SavingsAccountChoices(model, target.currency, editTargetAccounts) { editTargetAccounts = it }
                                }
                                FormSetting("Target date", if (editTargetHasDay) AppFormats.date(editTargetDay) else "", line, { line = it }, "None") {
                                    ToggleRow("Set a target date", editTargetHasDay) { editTargetHasDay = it }
                                    if (editTargetHasDay) PixelDateField(editTargetDay, today, ModuleAccent.MINT.accent, { editTargetDay = it ?: editTargetDay }, min = today)
                                }
                            }
                            FormSave("Save target", {
                                val amountMinor = amountEdited(editTargetAmount, target.targetMinor, target.currency, data.settings.hideValues)
                                val result = if (amountMinor == null) null else mint.updateSavingsTarget(
                                    target.copy(name = editTargetName, targetMinor = amountMinor, accountIds = editTargetAccounts, targetDay = editTargetDay.takeIf { editTargetHasDay }),
                                )
                                editTargetMessage = if (amountMinor == null) "Check the amount." else result?.refused
                                if (result?.record != null) openTargetId = null
                            }, ModuleAccent.MINT.accent, enabled = editTargetName.isNotBlank() && amountEdited(editTargetAmount, target.targetMinor, target.currency, data.settings.hideValues) != null)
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
                            PixelButton("Delete target", { deleteTarget(target.id) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                        }
                    }
                }
            }
        }
    }
    if (!adding && page == null) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Add budget", { adding = true; addingTarget = false }, Modifier.weight(1f), ModuleAccent.MINT.accent, compact = true, main = true)
            PixelButton("Add savings target", { addingTarget = true; adding = false }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
    }
    if (adding) MintBudgetForm(model) { adding = false }
    if (addingTarget) MintTargetForm(model) { addingTarget = false }
    }
}

@Composable
private fun LeaveOut(data: app.pokeplan.mint.MintData, excluded: List<String>, open: Boolean, onToggle: () -> Unit, onChange: (List<String>) -> Unit) {
    val categories = data.categories.filter { it.kind == CategoryKind.EXPENSE && !it.archived }
    val names = categories.filter { it.id in excluded }.joinToString(", ") { it.name }
    app.pokeplan.ui.screens.FormDisclosure("Leave out", open, onToggle, detail = names.ifEmpty { "Nothing. Every category counts." }) {
        Column {
            categories.forEach { c ->
                app.pokeplan.ui.theme.CheckRow(c.name, c.id in excluded) { onChange(if (c.id in excluded) excluded - c.id else excluded + c.id) }
            }
        }
    }
}

@Composable
internal fun MintBudgetForm(model: AppModel, onClose: () -> Unit) {
    val draft = model.formDraft("mint:budget")
    @Suppress("NAME_SHADOWING") val onClose = draft.then(onClose)
    app.pokeplan.ui.screens.UpTo(onClose)
    val mint = model.mint
    val data = model.mintData
    val currency = data.settings.currency
    val accent = ModuleAccent.MINT.accent
    var categoryId by draft.kept("categoryId") { mutableStateOf<String?>(null) }
    var period by draft.kept("period") { mutableStateOf(BudgetPeriod.MONTHLY) }
    var amount by draft.kept("amount") { mutableStateOf("") }
    var usualPick by draft.kept("usualPick") { mutableStateOf<Long?>(null) }
    var excluded by draft.kept("excluded") { mutableStateOf(emptyList<String>()) }
    var leaveOpen by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var editing by draft.kept("editing") { mutableStateOf<String?>(null) }
    MintTitle("Add budget")
    FormStack {
        DecimalField(amount, { amount = it }, 16, Modifier.fillMaxWidth(), label = "Planned amount", large = true, prefix = currency, placeholder = if (usualPick != null) HIDDEN_AMOUNT else "0.00")
        val usual = remember(categoryId, data.transactions) { mint.suggestedBudget(categoryId, currency) }
        if (usual > 0) PixelButton("Use " + mint.show(usual, currency) + ", the usual month", { if (data.settings.hideValues) { usualPick = usual; amount = "" } else amount = Money.plain(usual, currency) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        GroupBox {
            val categories = data.categories.filter { it.kind == CategoryKind.EXPENSE && !it.archived }
            FormSetting("Category", categories.firstOrNull { it.id == categoryId }?.name ?: "Everything", editing, { editing = it }) {
                PixelDropdown(listOf<String?>(null) + categories.map { it.id }, categoryId, { id -> categories.firstOrNull { it.id == id }?.name ?: "Everything" }, { categoryId = it; amount = ""; usualPick = null; editing = null }, Modifier.fillMaxWidth(), key = accent)
            }
            FormSetting("Period", period.label, editing, { editing = it }) {
                PixelChoice(BudgetPeriod.entries.toList(), period, { it?.label ?: "" }, { if (it != null) { period = it; editing = null } }, key = accent)
            }
        }
        if (categoryId == null) LeaveOut(data, excluded, leaveOpen, { leaveOpen = !leaveOpen }) { excluded = it }
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
    MintFoot {
        FormSave("Save", {
            val minor = if (amount.isBlank()) usualPick else Money.parse(amount, currency)
            val out = minor?.let { mint.addBudget(it, currency, period, categoryId, excluded) }
            message = if (minor == null) "Check the amount." else out?.refused
            if (out?.record != null) { model.haptic(); onClose() }
        }, accent, Modifier.weight(1f), enabled = amount.isNotBlank() || usualPick != null)
    }
}

@Composable
internal fun MintTargetForm(model: AppModel, onClose: () -> Unit) {
    val draft = model.formDraft("mint:target")
    @Suppress("NAME_SHADOWING") val onClose = draft.then(onClose)
    app.pokeplan.ui.screens.UpTo(onClose)
    val mint = model.mint
    val today = model.store.today
    val currency = model.mintData.settings.currency
    val accent = ModuleAccent.MINT.accent
    var name by draft.kept("name") { mutableStateOf("") }
    var amount by draft.kept("amount") { mutableStateOf("") }
    var accounts by draft.kept("accounts") { mutableStateOf(emptyList<String>()) }
    var hasDay by draft.kept("hasDay") { mutableStateOf(false) }
    var day by draft.kept("day") { mutableStateOf(today) }
    var message by remember { mutableStateOf<String?>(null) }
    var editing by draft.kept("editing") { mutableStateOf<String?>(null) }
    MintTitle("Add savings target")
    FormStack {
        EventTitleField(name, "Name") { name = it.take(MintRules.NAME_MAX) }
        GroupBox {
            FormSetting("Target amount", if (amount.isBlank()) "" else "$currency $amount", editing, { editing = it }) {
                DecimalField(amount, { amount = it }, 16, Modifier.fillMaxWidth(), label = "Target amount", large = true, prefix = currency, placeholder = "0.00")
            }
            FormSetting("Accounts", if (accounts.isEmpty()) "" else "${accounts.size} chosen", editing, { editing = it }, "Choose") {
                Text("One active target per account.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                SavingsAccountChoices(model, currency, accounts) { accounts = it }
            }
            FormSetting("Target date", if (hasDay) AppFormats.date(day) else "", editing, { editing = it }, "None") {
                ToggleRow("Set a target date", hasDay) { hasDay = it }
                if (hasDay) PixelDateField(day, today, accent, { day = it ?: day }, min = today)
            }
        }
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
    MintFoot {
        FormSave("Save", {
            val minor = Money.parse(amount, currency)
            val result = if (minor == null) null else mint.addSavingsTarget(name, minor, currency, accounts, day.takeIf { hasDay })
            message = if (minor == null) "Check the amount." else result?.refused
            if (result?.record != null) { model.haptic(); onClose() }
        }, accent, Modifier.weight(1f), enabled = name.isNotBlank() && Money.parse(amount, currency) != null)
    }
}
