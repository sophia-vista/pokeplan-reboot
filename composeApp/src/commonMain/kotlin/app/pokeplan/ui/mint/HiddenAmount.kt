package app.pokeplan.ui.mint

import app.pokeplan.mint.Money
import app.pokeplan.mint.RecordChange

/*
 * An amount field over a figure MINT already knows, under Hide amounts (MINT.md). The figure never enters the field's state:
 * [typed] stays null until the player types, so while hidden the field is empty and what is saved is the figure itself.
 * A null [stored] means there is no figure, and the field behaves as any blank one.
 */

internal const val HIDDEN_AMOUNT = "••••"

/** What the field holds. */
internal fun amountShown(typed: String?, stored: Long?, currency: String, hide: Boolean): String =
    typed ?: if (hide || stored == null) "" else Money.plain(stored, currency)

/** Whether the field still stands for [stored]: nothing typed, or, hidden, nothing left in it. */
internal fun untouched(typed: String?, hide: Boolean): Boolean = typed == null || (hide && typed.isBlank())

/** What Save takes: [stored] while the field is untouched, else the typed amount. Null when there is none or the text is no amount. */
internal fun amountEdited(typed: String?, stored: Long?, currency: String, hide: Boolean): Long? =
    if (untouched(typed, hide)) stored else Money.parse(typed.orEmpty(), currency)

private val changedAmount = Regex("^amount [^ ]+ to [^ ,]+")

/** A history line's words. The stored line names both figures; hidden, they are dots, on screen and to a screen reader. */
internal fun historyDetail(change: RecordChange, hide: Boolean): String =
    if (hide) change.detail.replace(changedAmount, "amount $HIDDEN_AMOUNT") else change.detail
