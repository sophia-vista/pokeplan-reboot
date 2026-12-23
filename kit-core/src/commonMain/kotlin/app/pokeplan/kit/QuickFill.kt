package app.pokeplan.kit

enum class FillEntry {
    CONFIRM,

    PICK,

    TEXT,

    NUMBER,

    DATE,
}

data class FillChoice(val key: String, val label: String)

data class FillCard(
    val id: String,
    val module: String,
    val title: String,
    val detail: String,
    val question: String,
    val entry: FillEntry,
    val suggestion: FillChoice? = null,
    val choices: List<FillChoice> = emptyList(),
    val maxText: Int = 80,
    val fieldLabel: String = "",
) {
    val acceptsAtOnce: Boolean get() = entry == FillEntry.CONFIRM && suggestion != null
}

sealed interface FillStep {
    val card: FillCard

    data class Answered(override val card: FillCard, val answer: String) : FillStep
    data class Skipped(override val card: FillCard) : FillStep
}

data class FillDeck(
    val cards: List<FillCard>,
    val skippedOnce: Set<String> = emptySet(),
    val history: List<FillStep> = emptyList(),
) {
    val current: FillCard? get() = cards.firstOrNull()
    val left: Int get() = cards.size
    val answered: Int get() = history.count { it is FillStep.Answered }
    val done: Boolean get() = cards.isEmpty()
    val canUndo: Boolean get() = history.isNotEmpty()

    fun answer(answer: String): FillDeck {
        val card = current ?: return this
        return copy(cards = cards.drop(1), history = history + FillStep.Answered(card, answer))
    }

    fun skip(): FillDeck {
        val card = current ?: return this
        val again = card.id !in skippedOnce
        val rest = cards.drop(1)
        return copy(
            cards = if (again) rest + card else rest,
            skippedOnce = skippedOnce + card.id,
            history = history + FillStep.Skipped(card),
        )
    }

    fun undo(): FillDeck {
        val last = history.lastOrNull() ?: return this
        val without = if (last is FillStep.Skipped) cards.filterNot { it.id == last.card.id } else cards
        val wasFirstSkip = last is FillStep.Skipped && history.count { it is FillStep.Skipped && it.card.id == last.card.id } == 1
        return copy(
            cards = listOf(last.card) + without,
            skippedOnce = if (wasFirstSkip) skippedOnce - last.card.id else skippedOnce,
            history = history.dropLast(1),
        )
    }

    companion object {
        fun of(cards: List<FillCard>): FillDeck = FillDeck(cards.distinctBy { it.id })
    }
}

fun FillCard.cleanText(raw: String): String? = Names.tidy(raw, maxText).ifEmpty { null }
