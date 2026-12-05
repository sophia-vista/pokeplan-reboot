package app.pokeplan.mint

import app.pokeplan.kit.FillCard
import app.pokeplan.kit.FillChoice
import app.pokeplan.kit.FillEntry

/**
 * Quick fill cards for MINT (REP-119): a posted expense or income with no category and no split. The suggestion is
 * the category of the newest categorised record with the same payee and type; with none, the card is a pick among
 * the categories used most. Never a transfer or a balance adjustment (they have no category).
 */
object MintFill {
    const val MAX_CARDS = 30
    const val MAX_CHOICES = 12

    fun cards(data: MintData): List<FillCard> {
        val open = data.categories.filter { !it.archived }
        val used = data.transactions.filter { it.categoryId != null }
        return data.transactions
            .filter {
                it.status == TxStatus.POSTED && it.type in setOf(TxType.EXPENSE, TxType.INCOME) &&
                    it.categoryId == null && it.splits.isEmpty()
            }
            .sortedByDescending { it.atMillis }
            .take(MAX_CARDS)
            .mapNotNull { tx ->
                val kind = if (tx.type == TxType.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
                val fit = open.filter { it.kind == kind }
                if (fit.isEmpty()) return@mapNotNull null
                val counts = used.groupingBy { it.categoryId }.eachCount()
                val choices = fit.sortedWith(compareByDescending<Category> { counts[it.id] ?: 0 }.thenBy { it.name.lowercase() })
                    .take(MAX_CHOICES).map { FillChoice(it.id, it.name) }
                val payee = tx.payee.trim()
                val guess = if (payee.isEmpty()) null else used
                    .filter { it.payee.trim().equals(payee, ignoreCase = true) && it.type == tx.type }
                    .maxByOrNull { it.atMillis }?.categoryId
                    ?.let { id -> fit.firstOrNull { it.id == id } }
                    ?.let { FillChoice(it.id, it.name) }
                FillCard(
                    id = "MINT:${tx.id}:category", module = "MINT",
                    title = payee.ifEmpty { tx.note.trim().ifEmpty { tx.type.label } },
                    detail = Money.format(tx.amountMinor, tx.currency, data.settings.hideValues) + " on " + tx.day,
                    question = "Which category?",
                    entry = if (guess != null) FillEntry.CONFIRM else FillEntry.PICK,
                    suggestion = guess, choices = choices.filter { it.key != guess?.key },
                )
            }
    }
}
