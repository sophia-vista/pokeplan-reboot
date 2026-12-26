package app.pokeplan.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CopyBudgetTest {
    private val root = File("src/commonMain/kotlin/app/pokeplan/ui")
    private val budgetFile = File("src/jvmTest/resources/copy-budget.txt")

    private val reading = setOf(
        "screens/Help.kt", "WhatsNew.kt", "world/StoryPlayer.kt", "world/StoryCues.kt", "screens/Cutscenes.kt", "screens/Onboarding.kt",
        "world/SkyBarks.kt", "screens/Credits.kt",
    )

    private val answers = listOf(
        "contentDescription", "stateDescription", "onClickLabel", "onLongClickLabel", "say(", "Report(", "error", "takes =", "reject",
        "Confirm(", "\"Delete", "\"Erase", "\"Remove", "throw ", "require(", "check(", "Log.", "println",
    )

    private val template = Regex("\\$\\{[^}]*\\}|\\$[A-Za-z_][A-Za-z0-9_.]*")

    private fun words(s: String) = template.replace(s, "x").trim().split(Regex("\\s+")).count { it.any(Char::isLetter) }

    private fun long(lines: List<String>): List<String> = SourceScan.code(lines)
        .filter { (_, line) -> "copy-ok" !in line && answers.none { it in line } }
        .mapNotNull { (i, line) -> SourceScan.literals(line).firstOrNull { words(it) >= 8 }?.let { "${i + 1}: \"$it\"" } }

    private fun budget(): Map<String, Int> =
        budgetFile.readLines().filter { it.isNotBlank() }.associate { line -> line.substringAfter(' ') to line.substringBefore(' ').toInt() }

    @Test
    fun noScreenGainsASentenceLongCaption() {
        val files = SourceScan.kotlinUnder(root, atLeast = 250)
        assertEquals(emptySet(), reading - files.keys, "These reading pages moved or are gone: correct the list")
        val found = files.filterKeys { it !in reading }.mapValues { (_, lines) -> long(lines) }.filterValues { it.isNotEmpty() }
        val counts = found.mapValues { it.value.size }
        if (System.getenv("UPDATE_COPY_BUDGET") == "1") {
            val old = if (budgetFile.exists()) budget() else counts
            budgetFile.writeText(counts.toSortedMap().map { (path, n) -> "${minOf(n, old[path] ?: 0)} $path\n" }.filter { !it.startsWith("0 ") }.joinToString(""))
        }
        val problems = SourceScan.budgetProblems(counts, budget())
        val detail = problems.filter { "(budget" in it }.flatMap { p -> found.getValue(p.substringBefore(": ")).map { p.substringBefore(": ") + ":" + it } }
        assertTrue(
            problems.isEmpty(),
            "Captions of eight or more words: cut them, or fix the layout that needs them. After removing some, run with UPDATE_COPY_BUDGET=1.\n" + (problems + detail).joinToString("\n"),
        )
    }

    @Test
    fun theRuleCatchesALongCaptionAndNothingElse() {
        assertEquals(1, long(listOf("Text(\"This caption has far too many words in it\")")).size)
        val fine = listOf(
            "Text(\"This caption has only seven words here\")",
            "model.say(\"This answer may have as many words as it needs\")",
            "Text(\"This one was read and allowed by the owner\") // copy-ok",
            "// Text(\"This caption has far too many words in it\")",
        )
        assertEquals(emptyList(), long(fine))
    }
}
