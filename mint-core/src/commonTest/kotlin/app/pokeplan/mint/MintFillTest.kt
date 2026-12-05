package app.pokeplan.mint

import app.pokeplan.kit.FillEntry
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MintFillTest {
    private val day = LocalDate(2026, 12, 1)
    private fun tx(id: String, payee: String = "", category: String? = null, type: TxType = TxType.EXPENSE, at: Long = 1, status: TxStatus = TxStatus.POSTED) =
        Transaction(id, type, 1000, "PHP", at, day, "a", categoryId = category, payee = payee, status = status)
    private val cats = listOf(Category("food", "Food", CategoryKind.EXPENSE), Category("fun", "Fun", CategoryKind.EXPENSE), Category("pay", "Pay", CategoryKind.INCOME))

    @Test fun anUncategorisedPostedRecordGetsACard() {
        val cards = MintFill.cards(MintData(categories = cats, transactions = listOf(tx("1", "Cafe"))))
        assertEquals(1, cards.size)
        assertEquals("MINT:1:category", cards[0].id)
        assertEquals(FillEntry.PICK, cards[0].entry)
        assertEquals(listOf("food", "fun"), cards[0].choices.map { it.key }.sorted())
    }

    @Test fun theSamePayeeSuggestsItsLastCategory() {
        val data = MintData(categories = cats, transactions = listOf(tx("old", "cafe", "fun", at = 5), tx("older", "Cafe", "food", at = 1), tx("new", "Cafe", at = 9)))
        val card = MintFill.cards(data).single()
        assertEquals(FillEntry.CONFIRM, card.entry)
        assertEquals("fun", card.suggestion?.key)
        assertTrue(card.choices.none { it.key == "fun" })
    }

    @Test fun skipsWhatNeedsNoCategoryOrIsNotPosted() {
        val data = MintData(
            categories = cats,
            transactions = listOf(tx("t", type = TxType.TRANSFER), tx("p", status = TxStatus.PENDING), tx("c", category = "food"), tx("v", status = TxStatus.VOIDED)),
        )
        assertTrue(MintFill.cards(data).isEmpty())
    }

    @Test fun incomeOnlyOffersIncomeCategoriesAndNoCategoriesMeansNoCard() {
        val inc = MintFill.cards(MintData(categories = cats, transactions = listOf(tx("i", type = TxType.INCOME)))).single()
        assertEquals(listOf("pay"), inc.choices.map { it.key })
        assertTrue(MintFill.cards(MintData(transactions = listOf(tx("1")))).isEmpty())
    }

    @Test fun anArchivedSuggestionIsNotOffered() {
        val data = MintData(categories = listOf(Category("food", "Food", CategoryKind.EXPENSE, archived = true), Category("fun", "Fun", CategoryKind.EXPENSE)), transactions = listOf(tx("o", "X", "food", at = 2), tx("n", "X", at = 3)))
        assertEquals(FillEntry.PICK, MintFill.cards(data).single().entry)
    }

    @Test fun newestFirstAndCapped() {
        val many = (1..40).map { tx("t$it", at = it.toLong()) }
        val cards = MintFill.cards(MintData(categories = cats, transactions = many))
        assertEquals(MintFill.MAX_CARDS, cards.size)
        assertEquals("MINT:t40:category", cards.first().id)
    }
}
