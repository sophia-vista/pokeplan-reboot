package app.pokeplan.kit

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QuickFillTest {
    private fun card(id: String, entry: FillEntry = FillEntry.CONFIRM, suggestion: FillChoice? = FillChoice("k", "K")) =
        FillCard(id, "MINT", "Title $id", "", "Category", entry, suggestion)

    @Test fun answerMovesOnAndCounts() {
        val deck = FillDeck.of(listOf(card("a"), card("b")))
        val next = deck.answer("x")
        assertEquals("b", next.current?.id)
        assertEquals(1, next.answered)
        assertEquals(1, next.left)
        assertTrue(next.answer("y").done)
    }

    @Test fun skipGoesToTheBackOnceThenWaits() {
        var deck = FillDeck.of(listOf(card("a"), card("b")))
        deck = deck.skip()
        assertEquals(listOf("b", "a"), deck.cards.map { it.id })
        deck = deck.skip().skip()
        assertEquals(listOf("b"), deck.cards.map { it.id })
        assertTrue(deck.skip().done, "a card skipped twice is not asked a third time")
    }

    @Test fun undoRestoresAnAnswerAndASkip() {
        val deck = FillDeck.of(listOf(card("a"), card("b")))
        assertEquals(deck.cards, deck.answer("x").undo().cards)
        val skipped = deck.skip()
        val back = skipped.undo()
        assertEquals(deck.cards, back.cards)
        assertTrue(back.skippedOnce.isEmpty())
        assertFalse(back.canUndo)
    }

    @Test fun undoOfTheSecondSkipKeepsTheFirst() {
        val twice = FillDeck.of(listOf(card("a"))).skip().skip()
        assertTrue(twice.done)
        val back = twice.undo()
        assertEquals(listOf("a"), back.cards.map { it.id })
        assertTrue("a" in back.skippedOnce)
    }

    @Test fun repeatedIdsAreDropped() {
        assertEquals(1, FillDeck.of(listOf(card("a"), card("a"))).left)
    }

    @Test fun onlyAConfirmWithASuggestionAcceptsAtOnce() {
        assertTrue(card("a").acceptsAtOnce)
        assertFalse(card("a", FillEntry.PICK, null).acceptsAtOnce)
        assertFalse(card("a", FillEntry.TEXT).acceptsAtOnce)
        assertFalse(card("a", suggestion = null).acceptsAtOnce)
    }

    @Test fun textIsTidiedAndBlankIsNothing() {
        val c = card("a", FillEntry.TEXT, null).copy(maxText = 5)
        assertEquals("abcde", c.cleanText("  abcdefgh "))
        assertNull(c.cleanText("   "))
    }

    @Test fun anEmptyDeckIsDoneAndIgnoresActions() {
        val deck = FillDeck.of(emptyList())
        assertTrue(deck.done)
        assertEquals(deck, deck.skip())
        assertEquals(deck, deck.answer("x"))
        assertEquals(deck, deck.undo())
    }
}
