package app.pokeplan.ui.mint

import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.screens.Rule
import app.pokeplan.app.platform.AppLauncher
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.pokeplan.mint.AccountStatus
import app.pokeplan.mint.CardStyle
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.pokeplan.mint.AccountBalance
import app.pokeplan.mint.MintRules
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.screens.stillMotion

private class AccountGroup(val name: String, val rows: List<AccountBalance>)

private fun groupsOf(active: List<AccountBalance>): List<AccountGroup> =
    active.groupBy { it.account.group.trim() }.map { (g, rows) -> AccountGroup(g, rows) }

internal fun deleteAccount(model: AppModel, a: app.pokeplan.mint.FinancialAccount): String? {
    val mint = model.mint
    val before = model.mintData
    val refused = mint.deleteAccount(a.id)
    if (refused == null) model.offerUndo("Deleted: ${a.name}", mint.undoTo(before))
    return refused
}

@Composable
internal fun AccountList(model: AppModel, open: String?, startArranging: Boolean = false, setOpen: (String?) -> Unit) {
    val mint = model.mint
    val data = model.mintData
    val balances = remember(data.accounts, data.transactions) { MintRules.balances(data) }
    val active = balances.filter { it.account.status == AccountStatus.ACTIVE }
    val rest = balances.filter { it.account.status != AccountStatus.ACTIVE }
    if (active.isEmpty() && rest.isEmpty()) return
    var arranging by remember { mutableStateOf(startArranging) }
    val sides = listOf(false, true).map { owed -> groupsOf(active.filter { it.account.type.liability == owed }) }
    val headed = active.any { it.account.group.isNotBlank() }
    val mode = arranging && balances.size >= 2
    fun apply(side: Int, next: List<AccountGroup>) {
        val both = sides.mapIndexed { k, groups -> if (k == side) next else groups }
        mint.arrangeAccounts(both.flatten().flatMap { g -> g.rows.map { it.account.id } })
    }
    fun moveGroup(side: Int, i: Int, by: Int) { apply(side, sides[side].toMutableList().also { it.add(i + by, it.removeAt(i)) }) }
    fun moveRow(side: Int, gi: Int, ri: Int, by: Int) {
        apply(side, sides[side].mapIndexed { k, g -> if (k != gi) g else AccountGroup(g.name, g.rows.toMutableList().also { it.add(ri + by, it.removeAt(ri)) }) })
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        if (balances.size >= 2) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            PixelIconButton(if (mode) "check" else "drag-and-drop", if (mode) "Done arranging" else "Arrange", { arranging = !arranging }, Pixel.InkSoft)
        }
        sides.forEachIndexed { side, groups ->
            if (groups.isEmpty()) return@forEachIndexed
            val owed = side == 1
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                HeadedFigure(
                    if (owed) "What you owe" else "What you have",
                    MintRules.sideTotals(balances, owed).entries.joinToString(", ") { (c, m) -> mint.show(m, c) },
                )
                app.pokeplan.ui.theme.GroupBox {
                        var first = true
                        groups.forEachIndexed { gi, g ->
                            if (headed) {
                                if (!first) Rule()
                                first = false
                                GroupHeading(model, g, mode, gi > 0, gi < groups.lastIndex, { moveGroup(side, gi, -1) }, { moveGroup(side, gi, 1) })
                            }
                            g.rows.forEachIndexed { ri, b ->
                                if (!first) Rule()
                                first = false
                                AccountRow(model, b, setOpen, mode, ri > 0, ri < g.rows.lastIndex, { moveRow(side, gi, ri, -1) }, { moveRow(side, gi, ri, 1) })
                            }
                        }
                }
            }
        }
        if (rest.isNotEmpty()) app.pokeplan.ui.theme.GroupBox {
                rest.forEachIndexed { i, b ->
                    if (i > 0) Rule()
                    AccountRow(model, b, setOpen, false, false, false, {}, {})
                }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupHeading(model: AppModel, g: AccountGroup, arranging: Boolean, canUp: Boolean, canDown: Boolean, up: () -> Unit, down: () -> Unit) {
    val mint = model.mint
    val sums = linkedMapOf<String, Long>()
    g.rows.filter { !it.account.hideFromTotal }.forEach { b ->
        sums[b.account.currency] = (sums[b.account.currency] ?: 0L) + if (b.account.type.liability) -b.postedMinor else b.postedMinor
    }
    val subtotal = sums.entries.joinToString(", ") { (c, m) -> mint.show(m, c) }
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).padding(top = Spacing.S),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.Center, itemVerticalAlignment = Alignment.CenterVertically) {
            FieldLabel(g.name.ifBlank { "Other" })
            if (subtotal.isNotEmpty() && g.rows.size > 1) Text(subtotal, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }
        if (arranging) {
            Row {
                MoveKey("arrow-up", "Move ${g.name.ifBlank { "Other" }} group up", canUp, up)
                MoveKey("arrow-down", "Move ${g.name.ifBlank { "Other" }} group down", canDown, down)
            }
        }
    }
}

@Composable
private fun MoveKey(glyph: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(Spacing.Target).clickable(enabled = enabled, role = Role.Button, onClick = onClick).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { app.pokeplan.ui.Glyph(glyph, if (enabled) Pixel.InkSoft else Pixel.Border, size = 16.dp) }
}

private fun creditDue(model: AppModel, a: app.pokeplan.mint.FinancialAccount) =
    if (a.type.liability && a.limitMinor > 0) model.mint.cardObligationsWithin(60).firstOrNull { it.first.id == a.id }?.second?.dueDay else null

private fun shortLine(model: AppModel, b: AccountBalance): String {
    val mint = model.mint
    val a = b.account
    val flags = listOfNotNull(
        a.status.name.lowercase().takeIf { a.status != AccountStatus.ACTIVE },
        "pending ${mint.show(b.pendingMinor, a.currency)}".takeIf { b.pendingMinor != 0L },
        "not in total".takeIf { a.hideFromTotal },
    )
    if (flags.isNotEmpty()) return flags.joinToString(", ")
    creditDue(model, a)?.let { return "Due " + it.short() }
    MintRules.leftToSpend(a, b.postedMinor)?.let { return "${mint.show(it, a.currency)} left" }
    return if (a.suffix.isNotEmpty()) "Ends ${a.suffix}" else a.type.label
}

@Composable
internal fun AccountSummary(model: AppModel, a: app.pokeplan.mint.FinancialAccount) {
    val mint = model.mint
    val data = model.mintData
    val b = MintRules.balances(data).firstOrNull { it.account.id == a.id } ?: return
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        HeadedFigure("Balance", balanceText(mint, a, b.postedMinor))
        if (a.limitMinor > 0 && a.type.liability && !data.settings.hideValues) {
            val used = (b.postedMinor.coerceAtLeast(0).toFloat() / a.limitMinor).coerceIn(0f, 1f)
            app.pokeplan.ui.theme.PixelBar(used, color = ModuleAccent.MINT.accent, label = "${a.name}: ${(used * 100).toInt()} percent of the limit used")
        }
        val cardLine = if (a.type.liability && a.limitMinor > 0) listOfNotNull(creditDue(model, a)?.let { "Due " + it.short() }, "limit " + mint.show(a.limitMinor, a.currency)).joinToString(", ") else null
        val meta = listOfNotNull(
            (cardLine ?: if (a.suffix.isNotEmpty()) "Ends ${a.suffix}" else a.type.label) + (MintRules.leftToSpend(a, b.postedMinor)?.let { ", ${mint.show(it, a.currency)} left" } ?: ""),
            a.status.name.lowercase().takeIf { a.status != AccountStatus.ACTIVE },
            "pending ${mint.show(b.pendingMinor, a.currency)}".takeIf { b.pendingMinor != 0L },
            "not in total".takeIf { a.hideFromTotal },
        ).joinToString(", ")
        Text(meta, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

@Composable
private fun AccountRow(
    model: AppModel, b: AccountBalance, setOpen: (String?) -> Unit,
    arranging: Boolean, canUp: Boolean, canDown: Boolean, up: () -> Unit, down: () -> Unit,
) {
    val mint = model.mint
    val a = b.account
    val line: @Composable () -> Unit = {
        MintLine(
            trail = {
                if (arranging) Row {
                    MoveKey("arrow-up", "Move ${a.name} up", canUp, up)
                    MoveKey("arrow-down", "Move ${a.name} down", canDown, down)
                } else Text(balanceText(mint, a, b.postedMinor), style = MaterialTheme.typography.titleSmall)
            },
            onClick = if (arranging) null else ({ setOpen(a.id) }), onClickLabel = "Open account",
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                app.pokeplan.ui.ItemIcon(accountIcon(a.type), size = 28.dp, description = null)
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        if (CardStyle.customRgb(a.card) != null || CardStyle.of(a.card) != CardStyle.PLAIN) Box(Modifier.size(10.dp).background(accountColor(a.card)))
                        Text(a.name, style = MaterialTheme.typography.bodyLarge)
                    }
                    Text(if (arranging) balanceText(mint, a, b.postedMinor) else shortLine(model, b), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
            }
        }
    }
    if (arranging) line() else androidx.compose.runtime.key(a.id) {
        app.pokeplan.ui.screens.SwipeRow({ deleteAccount(model, a)?.let { model.refused(it) } }, "Delete account", model.stillMotion()) { line() }
    }
}

@Composable
internal fun AppPick(launcher: AppLauncher, selected: String, onPick: (String) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    if (choosing) AppChooser(launcher, { choosing = false }) { onPick(it); choosing = false }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        FieldLabel("App")
        Text(
            "Opens from this account. With \"Capture from messages\" on, MINT also reads this app's transaction alerts for this account.",
            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
        )
        if (selected.isEmpty()) PixelButton("Choose app", { choosing = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        else {
            Text(launcher.label(selected) ?: selected, style = MaterialTheme.typography.bodyLarge)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelButton("Change", { choosing = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                PixelButton("Remove", { onPick("") }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            }
        }
    }
}

@Composable
internal fun AppChooser(launcher: AppLauncher, onClose: () -> Unit, onPick: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    val apps = remember { launcher.installed().sortedBy { it.label.lowercase() } }
    val found = apps.filter { it.label.contains(query.trim(), ignoreCase = true) }
    NavSheet("Choose an app", onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelField(query, { query = it.take(40) }, Modifier.fillMaxWidth(), label = "Search apps", singleLine = true)
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                items(found, key = { it.packageName }) { app ->
                    Rule()
                    Text(
                        app.label, Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).rowTap(null) { onPick(app.packageName) }.padding(vertical = Spacing.S),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelButton("None", { onPick("") }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            }
        }
    }
}
