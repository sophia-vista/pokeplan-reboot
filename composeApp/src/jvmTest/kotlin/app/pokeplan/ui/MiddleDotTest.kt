package app.pokeplan.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MiddleDotTest {
    private val separator = Regex(" (·|\\\\u00[Bb]7) ")

    private fun offenders(lines: List<String>) =
        SourceScan.code(lines).filter { (_, line) -> SourceScan.literals(line).any(separator::containsMatchIn) }.map { (i, line) -> "${i + 1}: ${line.trim()}" }

    @Test
    fun noCopyUsesAMiddleDotAsASeparator() {
        val found = SourceScan.kotlinUnder(File("src/commonMain/kotlin/app/pokeplan"), atLeast = 250).flatMap { (path, lines) -> offenders(lines).map { "$path:$it" } }
        assertTrue(found.isEmpty(), "Middle dot separators (use a comma, DESIGN_SYSTEM 5.7):\n" + found.joinToString("\n"))
    }

    @Test
    fun theRuleCatchesASeparatorAndNothingElse() {
        assertEquals(2, offenders(listOf("Text(\"2 tasks · 3 done\")", "Text(\"2 tasks \\u00b7 3 done\")")).size)
        assertEquals(0, offenders(listOf("Text(\"2 tasks, 3 done\")", "Text(\"·\")", "// \"a · b\"", "val a = b · c")).size)
    }
}
