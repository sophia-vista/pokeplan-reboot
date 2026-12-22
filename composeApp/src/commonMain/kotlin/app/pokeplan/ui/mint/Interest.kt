package app.pokeplan.ui.mint

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.pokeplan.mint.AccountStatus
import app.pokeplan.mint.AccountType
import app.pokeplan.mint.CaptureCandidate
import app.pokeplan.mint.CaptureScope
import app.pokeplan.mint.EarnSchedule
import app.pokeplan.mint.Money
import app.pokeplan.mint.Transaction
import app.pokeplan.mint.TxType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Report
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.DecimalField
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.ToggleRow

internal fun canEarn(type: AccountType): Boolean = !type.liability && type != AccountType.CASH

internal class EarnDraft(rate: String = "", schedule: EarnSchedule = EarnSchedule.OFF, tax: String = "", autoPost: Boolean = false) {
    var rate by mutableStateOf(rate)
    var schedule by mutableStateOf(schedule)
    var tax by mutableStateOf(tax)
    var autoPost by mutableStateOf(autoPost)

    fun basisPoints(type: AccountType): Pair<Int, Int>? {
        if (!canEarn(type)) return 0 to 0
        val r = if (rate.isBlank()) 0 else percentToBasisPoints(rate) ?: return null
        val t = if (tax.isBlank()) 0 else percentToBasisPoints(tax) ?: return null
        return r to t
    }
}

@Composable
internal fun EarnFields(type: AccountType, draft: EarnDraft) {
    if (!canEarn(type)) return
    PixelDropdown(EarnSchedule.entries.toList(), draft.schedule, { it?.label ?: "" }, { s -> if (s != null) draft.schedule = s }, Modifier.fillMaxWidth(), key = ModuleAccent.MINT.accent, label = "Interest earned")
    if (draft.schedule != EarnSchedule.OFF) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            DecimalField(
                draft.rate, { draft.rate = it }, 6, Modifier.weight(1f), label = "Yearly rate (%)",
            )
            DecimalField(
                draft.tax, { draft.tax = it }, 5, Modifier.weight(1f), label = "Tax withheld (%)",
            )
        }
        ToggleRow("Post without review", draft.autoPost) { draft.autoPost = it }
    }
}

/**
 * The one box that holds every record waiting for the player (MINT.md 4.3E and 10.4): an interest estimate an account
 * made, or a transaction a bank alert the phone read proposed. Either is confirmed, adjusted to the real amount, or
 * skipped; nothing in it is in a balance, a budget or a report until it is confirmed.
 */
@Composable
internal fun PendingReview(model: AppModel) {
    val mint = model.mint
    val capture = model.capture
    var captureProblem by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(model.store.today) { mint.accrueInterest() }
    val cscope = rememberCoroutineScope()
    // What may be read follows the player's accounts: a listed bank that has an account, and any app tied to an account.
    val readScope = remember(model.mintData.accounts) { CaptureScope.of(model.mintData.accounts) }
    // The Android parts that read alerts follow the switches, whichever MINT screen is opened first.
    LaunchedEffect(capture, model.mintData.settings.captureNotifications, model.mintData.settings.captureMessages, readScope) {
        capture?.watch(model.mintData.settings.captureNotifications, model.mintData.settings.captureMessages, readScope)
    }
    // An alert no account claims waits here (and in the sealed box) until the player says which account it belongs to.
    var unplaced by remember { mutableStateOf<List<CaptureCandidate>>(emptyList()) }
    // A bank alert the phone read waits in its own sealed box; it becomes a proposal here, where the player is. While
    // the box is open it looks again every few seconds, so one that arrives now shows without MINT being left and reopened.
    LaunchedEffect(capture) {
        if (capture == null) return@LaunchedEffect
        while (true) {
            val found = capture.take()
            if (found.isNotEmpty()) {
                val results = found.map { it to mint.capture(it) }
                // One no account claims is kept for the player to place; any other refusal is said out loud, not dropped.
                val lost = results.filter { it.second.needsAccount }.map { it.first }
                capture.keep(lost)
                unplaced = lost
                captureProblem = results.filter { !it.second.needsAccount }
                    .mapNotNull { it.second.reason?.takeIf { reason -> reason != "Already recorded." } }.firstOrNull()
            }
            delay(5_000)
        }
    }
    val waiting = mint.toReview()
    if (waiting.isEmpty() && captureProblem == null && unplaced.isEmpty()) return
    var adjusting by remember { mutableStateOf<String?>(null) }
    var amount by remember { mutableStateOf<String?>(null) } // null until typed
    var message by remember { mutableStateOf<String?>(null) }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("To confirm")
            unplaced.forEach { c ->
                UnplacedRow(model, c) { accountId ->
                    // Placed (or skipped): it is a proposal now, or gone, and leaves the sealed box either way.
                    if (accountId != null) mint.capture(c, accountId)
                    unplaced = unplaced.filter { it.ref != c.ref }
                    cscope.launch { capture?.keep(capture.take().filter { it.ref != c.ref }) }
                }
            }
            waiting.forEach { t ->
                PendingRow(model, t, adjusting == t.id, amount, { amount = it }, {
                    adjusting = if (adjusting == t.id) null else t.id
                    amount = null
                }, { message = it }) { adjusting = null }
            }
            if (waiting.size > 1) PixelButton("Confirm all", {
                val before = model.mintData
                mint.confirmAllPending(); model.haptic()
                model.offerUndo("Confirmed: ${waiting.size} records") { mint.restore(before) }
            }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            message?.let { Report(model, it, NoticeTone.WARNING) }
            // An alert MINT could not place is only said while there is nothing else in the box to show.
            if (waiting.isEmpty()) captureProblem?.let { Report(model, it, NoticeTone.WARNING) }
        }
    }
}

/** One alert no account claimed (MINT.md 10.4): the player says which account it belongs to, or skips it. */
@Composable
private fun UnplacedRow(model: AppModel, c: CaptureCandidate, settle: (String?) -> Unit) {
    val mint = model.mint
    val accounts = model.mintData.accounts.filter { it.status == AccountStatus.ACTIVE && it.currency == c.currency }
    HorizontalDivider(color = Pixel.Border)
    MintLine(trail = { Text((if (c.type == TxType.INCOME) "+" else "-") + mint.show(c.amountMinor, c.currency), style = MaterialTheme.typography.titleSmall) }) {
        Text("${c.sourceLabel}, No account", style = MaterialTheme.typography.bodyLarge, maxLines = 1)
        Text(c.payee, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 2)
    }
    Text("Which account is this from?", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    accounts.forEach { a ->
        PixelButton(a.name, { settle(a.id); model.haptic() }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent, compact = true)
    }
    PixelButton("Skip", { settle(null) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
}

@Composable
private fun PendingRow(model: AppModel, t: Transaction, adjusting: Boolean, amount: String?, setAmount: (String) -> Unit, toggle: () -> Unit, problem: (String?) -> Unit, done: () -> Unit) {
    val mint = model.mint
    val account = model.mintData.accounts.firstOrNull { it.id == t.accountId }?.name.orEmpty()
    val from = t.capturedFrom
    HorizontalDivider(color = Pixel.Border)
    MintLine(trail = { Text((if (t.type == TxType.INCOME) "+" else "-") + mint.show(t.amountMinor, t.currency), style = MaterialTheme.typography.titleSmall) }) {
        Text(if (from != null) "$from, $account" else account, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
        Text(if (from != null) t.payee.ifBlank { t.note } else t.note, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 2)
    }
    val hide = model.mintData.settings.hideValues
    if (adjusting) DecimalField(
        amountShown(amount, t.amountMinor, t.currency, hide), { setAmount(it) }, 16, Modifier.fillMaxWidth(), placeholder = if (hide) HIDDEN_AMOUNT else null,
        label = if (from != null) "Amount the bank moved" else "Amount the bank credited",
        prefix = t.currency,
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        PixelButton(if (adjusting) "Save" else "Confirm", {
            val minor = if (adjusting) amountEdited(amount, t.amountMinor, t.currency, hide) else null
            if (adjusting && minor == null) problem("Check the amount.")
            else {
                val out = mint.confirmPending(t.id, minor)
                if (out.record == null) problem(out.refused) else { problem(null); done(); model.haptic() }
            }
        }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        PixelButton(if (adjusting) "Cancel" else "Adjust", toggle, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        if (!adjusting) PixelButton("Skip", { val before = model.mintData; mint.skipPending(t.id); model.offerUndo("Skipped: record") { mint.restore(before) } }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
    }
}
