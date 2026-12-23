package app.pokeplan.ui.mint

import app.pokeplan.mint.Money
import app.pokeplan.mint.RecordChange

internal const val HIDDEN_AMOUNT = "••••"

internal fun amountShown(typed: String?, stored: Long?, currency: String, hide: Boolean): String =
    typed ?: if (hide || stored == null) "" else Money.plain(stored, currency)

internal fun untouched(typed: String?, hide: Boolean): Boolean = typed == null || (hide && typed.isBlank())

internal fun amountEdited(typed: String?, stored: Long?, currency: String, hide: Boolean): Long? =
    if (untouched(typed, hide)) stored else Money.parse(typed.orEmpty(), currency)

private val changedAmount = Regex("^amount [^ ]+ to [^ ,]+")

internal fun historyDetail(change: RecordChange, hide: Boolean): String =
    if (hide) change.detail.replace(changedAmount, "amount $HIDDEN_AMOUNT") else change.detail
