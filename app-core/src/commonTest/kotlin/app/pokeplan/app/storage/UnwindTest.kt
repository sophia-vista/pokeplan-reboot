package app.pokeplan.app.storage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class UnwindTest {
    @Serializable data class Row(val id: String, val name: String)
    @Serializable data class Doc(val rows: List<Row> = emptyList(), val days: List<String> = emptyList(), val marks: Map<String, Int> = emptyMap(), val mood: Int = 0)

    private fun undo(before: Doc, after: Doc, now: Doc) = unwound(Doc.serializer(), Json, before, after, now)

    private val a = Row("a", "A")
    private val b = Row("b", "B")
    private val c = Row("c", "C")

    @Test
    fun aRowAddedAfterADeleteSurvivesUndo() =
        assertEquals(listOf(a, b, c), undo(Doc(listOf(a, b)), Doc(listOf(b)), Doc(listOf(b, c))).rows)

    @Test
    fun aLaterEditOfAnotherRowSurvivesUndo() =
        assertEquals(listOf(a, Row("b", "B2")), undo(Doc(listOf(a, b)), Doc(listOf(Row("a", "X"), b)), Doc(listOf(Row("a", "X"), Row("b", "B2")))).rows)

    @Test
    fun undoOfAnAddRemovesOnlyThatRow() =
        assertEquals(listOf(a, c), undo(Doc(listOf(a)), Doc(listOf(a, b)), Doc(listOf(a, b, c))).rows)

    @Test
    fun laterChangesElsewhereSurvive() {
        val before = Doc(days = listOf("1"), marks = mapOf("x" to 1), mood = 2)
        val after = before.copy(days = listOf("1", "2"))
        val now = after.copy(days = listOf("1", "2", "3"), marks = mapOf("x" to 1, "y" to 1), mood = 5)
        assertEquals(Doc(days = listOf("1", "3"), marks = mapOf("x" to 1, "y" to 1), mood = 5), undo(before, after, now))
    }

    @Test
    fun aValueChangedAgainSinceKeepsTheNewerOne() =
        assertEquals(9, undo(Doc(mood = 1), Doc(mood = 2), Doc(mood = 9)).mood)

    @Test
    fun withNothingSinceUndoIsExact() {
        val before = Doc(listOf(a, b, c), listOf("2", "1"), mapOf("x" to 1), 3)
        val after = Doc(listOf(c), emptyList(), emptyMap(), 4)
        assertEquals(before, undo(before, after, after))
    }
}
