package app.pokeplan.kit

/**
 * Quick fill: one question about one record, answered with a swipe or a key (REP-119, `DESIGN_SYSTEM.md` 12D).
 * Every module builds its own cards from its own records and saves an answer through the store call that a hand
 * edit already uses, so a card knows nothing about rewards, stores or screens.
 */
enum class FillEntry {
    /** A suggested answer to accept (right) or skip (left); [FillCard.choices] may offer others. */
    CONFIRM,

    /** No suggestion: one of [FillCard.choices] is picked. */
    PICK,

    /** A short typed answer; [FillCard.suggestion] is only a hint and swiping right needs something typed. */
    TEXT,

    /** A typed number (digits and one decimal mark); the module parses it with its own rule. */
    NUMBER,
}

/** One answer a card offers: [key] is what the module saves, [label] what the player reads. */
data class FillChoice(val key: String, val label: String)

/**
 * [id] is stable ("module:record:field") so a skipped card is the same card next time. [module] is the module's
 * name as `Module.name` in the UI. [title] and [detail] describe the record, [question] the missing field.
 */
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
) {
    /** Whether swiping right can save without the player choosing or typing anything first. */
    val acceptsAtOnce: Boolean get() = entry == FillEntry.CONFIRM && suggestion != null
}

/** What the deck did with one card, kept so the last action can be undone. */
sealed interface FillStep {
    val card: FillCard

    data class Answered(override val card: FillCard, val answer: String) : FillStep
    data class Skipped(override val card: FillCard) : FillStep
}

/**
 * The deck in play: the cards still to ask, in order, and what was done. Pure and immutable. A skipped card goes to
 * the back once; skipped twice it waits until the deck is opened again (it is never lost and never asked in a loop).
 */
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

    /** The deck after [answer] was saved for the current card. */
    fun answer(answer: String): FillDeck {
        val card = current ?: return this
        return copy(cards = cards.drop(1), history = history + FillStep.Answered(card, answer))
    }

    /** The deck after the current card was put off. */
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

    /** The deck as it was before the last [answer] or [skip]; the caller reverses a saved answer itself. */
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
        /** A deck of [cards] with repeats of one id dropped. */
        fun of(cards: List<FillCard>): FillDeck = FillDeck(cards.distinctBy { it.id })
    }
}

/** The text a TEXT card may save: trimmed and cut to the card's limit, null when nothing is left. */
fun FillCard.cleanText(raw: String): String? = Names.tidy(raw, maxText).ifEmpty { null }
