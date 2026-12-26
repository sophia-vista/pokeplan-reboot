package app.pokeplan.ui

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SourceScanTest {
    @Test
    fun aFolderWithTooFewFilesFails() {
        val root = createTempDirectory("scan").toFile()
        try {
            File(root, "One.kt").writeText("val a = 1\r\nval b = 2\r\n")
            assertEquals(mapOf("One.kt" to listOf("val a = 1", "val b = 2")), SourceScan.kotlinUnder(root, 1))
            assertFailsWith<AssertionError> { SourceScan.kotlinUnder(root, 2) }
            assertFailsWith<AssertionError> { SourceScan.kotlinUnder(File(root, "moved"), 1) }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun aBudgetFailsWhenItIsBrokenAndWhenItIsStale() {
        assertEquals(emptyList(), SourceScan.budgetProblems(mapOf("a.kt" to 2), mapOf("a.kt" to 2)))
        assertEquals(listOf("a.kt: 3 (budget 2)"), SourceScan.budgetProblems(mapOf("a.kt" to 3), mapOf("a.kt" to 2)))
        assertEquals(listOf("a.kt: 1, so lower its budget from 2"), SourceScan.budgetProblems(mapOf("a.kt" to 1), mapOf("a.kt" to 2)))
        assertEquals(listOf("gone.kt: 0, so lower its budget from 1"), SourceScan.budgetProblems(emptyMap(), mapOf("gone.kt" to 1)))
    }

    @Test
    fun commentsAreNotCode() {
        val lines = listOf("val a = 1", "// \"no\"", "/*", "\"no\"", "*/", "val b = 2")
        assertEquals(listOf("val a = 1", "val b = 2"), SourceScan.code(lines).map { it.value })
    }
}
