package app.pokeplan.app.ai

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AiNamesTest {
    private class Fake(private val names: List<String>) : AiTarget {
        override val id = "mint.expense"
        override val module = "MINT"
        override val label = "Expense"
        override val textField: String? = null
        override val fields = listOf(AiField("account", "Account", AiKind.CHOICE) { names.mapIndexed { i, n -> "id$i" to n } })
        override fun check(values: Map<String, String>) = Unit
        override fun add(values: Map<String, String>) = AiAdded("x")
    }

    @Test fun masksEachWord() {
        assertEquals("G***h", AiNames.mask("GCash"))
        assertEquals("E***g o***t", AiNames.mask("Eating out"))
        assertEquals("T***", AiNames.mask("TV"))
    }

    @Test fun namesAreOnlyThereWhenAsked() {
        val targets = listOf(Fake(listOf("GCash", "BPI")))
        assertTrue("GCash" !in AiAnswers.prompt(targets))
        assertTrue("Accounts: G***h, B***I" in AiAnswers.prompt(targets, AiNames.Mode.MASKED))
        assertTrue("Accounts: GCash, BPI" in AiAnswers.prompt(targets, AiNames.Mode.FULL))
        assertTrue("plan.task" !in AiAnswers.prompt(targets))
    }

    @Test fun alikeNamesShowMoreOrAreLeftOut() {
        val listing = AiNames.listing(listOf(Fake(listOf("Gcash", "Gmash", "Cash", "Cosh", "Cush", "Coah"))), AiNames.Mode.MASKED)
        assertEquals(listOf("Accounts: Gc***h, Gm***h, Ca***h, Cu***h"), listing.lines)
        assertEquals(2, listing.leftOut)
    }

    @Test fun aMaskedNameFindsItsRecordOnlyWhenOneFits() {
        val choices = listOf("a" to "Gcash", "b" to "Gmash", "c" to "BPI")
        assertEquals("c", AiNames.match(choices, "b***i"))
        assertEquals("a", AiNames.match(choices, "Gc***h"))
        assertNull(AiNames.match(choices, "G***h"))
    }

    @Test fun cleanTurnsAMaskedNameIntoTheRecord() {
        assertEquals(mapOf("account" to "id0"), Fake(listOf("GCash")).clean(mapOf("account" to "G***h")))
    }
}
