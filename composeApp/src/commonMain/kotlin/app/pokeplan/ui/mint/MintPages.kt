package app.pokeplan.ui.mint

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.pokeplan.mint.AccountType
import app.pokeplan.mint.Transaction
import app.pokeplan.mint.TxType
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Spacing

/** The real item art that stands for a category (the seeded ones by id), an account and a record (MINT.md, "Today screen"). */
internal fun categoryIcon(categoryId: String?): String = when (categoryId) {
    "cat-food" -> "sweet-apple"
    "cat-dining" -> "leftovers"
    "cat-transport" -> "town-map"
    "cat-bills" -> "journal"
    "cat-rent" -> "storage-key"
    "cat-health" -> "potion"
    "cat-shopping" -> "seal-bag"
    "cat-school" -> "scope-lens"
    "cat-fun" -> "gb-sounds"
    "cat-family" -> "heart-scale"
    "cat-care" -> "soothe-bell"
    "cat-salary" -> "amulet-coin"
    "cat-business" -> "member-card"
    "cat-gift-in" -> "heart-scale"
    "cat-interest" -> "star-piece"
    "cat-other-in" -> "gimmighoul-coin"
    else -> "oval-stone"
}

internal fun accountIcon(type: AccountType): String = when (type) {
    AccountType.BANK, AccountType.DIGITAL_BANK -> "member-card"
    AccountType.EWALLET -> "explorer-kit"
    AccountType.CASH -> "amulet-coin"
    AccountType.CREDIT_CARD -> "oaks-letter"
    AccountType.PAY_LATER -> "journal"
    AccountType.LOAN, AccountType.OTHER_LIABILITY -> "oaks-parcel"
    AccountType.OTHER_ASSET -> "star-piece"
}

internal fun recordIcon(t: Transaction): String = when {
    t.type == TxType.TRANSFER -> "link-cord"
    t.categoryId != null -> categoryIcon(t.categoryId)
    t.type == TxType.INCOME -> "gimmighoul-coin"
    else -> "oval-stone"
}

/** A heading with its figure at the end of the line. */
@Composable
internal fun HeadedFigure(title: String, figure: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Text(figure, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.End)
    }
}

/** A key with an item on it, for picking a category. */
@Composable
internal fun IconKey(label: String, icon: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(PixelShape).background(if (selected) accent.copy(alpha = 0.18f) else Pixel.Paper)
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else Pixel.Border, PixelShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .defaultMinSize(minHeight = Spacing.Target).padding(vertical = Spacing.S, horizontal = Spacing.XS),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        ItemIcon(icon, size = 28.dp, description = null)
        Text(label, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

/** Lays [items] out in rows of [columns] keys of equal width. */
@Composable
internal fun <T> KeyGrid(items: List<T>, columns: Int, key: @Composable (T, Modifier) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        items.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                row.forEach { key(it, Modifier.weight(1f)) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** One bar split by share, strongest first. The words under it say the same, so it is silent to a screen reader. */
@Composable
internal fun ShareBar(percents: List<Int>) {
    Row(Modifier.fillMaxWidth().height(12.dp).border(1.dp, Pixel.Border).padding(Spacing.XS / 4).clearAndSetSemantics { }) {
        percents.forEachIndexed { i, percent ->
            if (percent > 0) Box(Modifier.weight(percent.toFloat()).fillMaxHeight().background(accent.copy(alpha = (1f - i * 0.25f).coerceAtLeast(0.25f))))
        }
    }
}

/** What a page under Mint hands up to its scaffold: the keys at the foot, a title while a form is open, and what Add asked for. */
internal class MintPageState {
    var foot by mutableStateOf<(@Composable RowScope.() -> Unit)?>(null)
    var title by mutableStateOf<String?>(null)
    var add by mutableStateOf<MintAdd?>(null)
}

internal enum class MintAdd { BUDGET, TARGET, BILL }

internal val LocalMintPage = staticCompositionLocalOf<MintPageState?> { null }

/** [content] at the foot of the page. A page drawn without a scaffold (a test) shows it where it is called. */
@Composable
internal fun MintFoot(content: @Composable RowScope.() -> Unit) {
    val page = LocalMintPage.current
    if (page == null) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), content = content)
        return
    }
    val latest by rememberUpdatedState(content)
    DisposableEffect(page) {
        val shown: @Composable RowScope.() -> Unit = { latest() }
        page.foot = shown
        onDispose { if (page.foot === shown) page.foot = null }
    }
}

@Composable
internal fun MintTitle(title: String) {
    val page = LocalMintPage.current ?: return
    DisposableEffect(page, title) {
        page.title = title
        onDispose { page.title = null }
    }
}

/** A quiet key that is only its words. */
@Composable
internal fun TextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.defaultMinSize(minWidth = Spacing.Target, minHeight = Spacing.Target).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.CenterStart) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

/** One line of a form: what it is, what it holds, and a tap that opens the field under it. */
@Composable
internal fun FieldRow(label: String, value: String, open: Boolean, onToggle: () -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).clickable(onClickLabel = if (open) "Close $label" else "Change $label", role = Role.Button, onClick = onToggle),
            horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text("$value >", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        HorizontalDivider(color = Pixel.Border)
    }
}
