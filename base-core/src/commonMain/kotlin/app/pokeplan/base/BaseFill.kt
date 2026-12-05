package app.pokeplan.base

import app.pokeplan.kit.FillCard
import app.pokeplan.kit.FillEntry

/** Quick fill cards for BASE (REP-119): a supply whose amount on hand was never entered. Typed, never guessed. */
object BaseFill {
    const val MAX_CARDS = 30

    fun cards(data: BaseData): List<FillCard> =
        data.supplies
            .filter { !it.archived && it.quantityMilli == null && it.name.isNotBlank() }
            .sortedByDescending { it.updatedMillis }
            .take(MAX_CARDS)
            .map { s ->
                FillCard(
                    id = "BASE:${s.id}:quantity", module = "BASE", title = s.name,
                    detail = s.category,
                    question = if (s.unit.isBlank()) "How many are there?" else "How many ${s.unit} are there?",
                    entry = FillEntry.NUMBER, maxText = 12,
                )
            }
}
