package app.pokeplan.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SharedPartsTest {
    private val root = File("src/commonMain/kotlin/app/pokeplan/ui")
    private val budgetFile = File("src/jvmTest/resources/shared-parts-budget.txt")

    private class Job(val pattern: Regex, val use: String)

    private val jobs = mapOf(
        "tap" to Job(Regex("\\.clickable\\b"), "a shared row or key (RecordRow, FactRow, SettingLine, PixelButton)"),
        "divider" to Job(Regex("\\bHorizontalDivider\\("), "Rule"),
        "popup" to Job(Regex("(?<![A-Za-z])Dialog\\("), "NavSheet"),
        "date" to Job(Regex("\\b(month|dayOfWeek)\\.name\\b"), "AppFormats"),
        "timer" to Job(Regex("% 60\\)\\.toString\\(\\)\\.padStart"), "formatHms"),
        "game" to Job(Regex("\\bmodel\\.playing = true"), "GameSession"),
        "badge" to Job(Regex("""\bText\(\s*(?:"\$\{)?\w+\.badge\b"""), "CountBadge"),
    )

    private val shared = setOf(
        "screens/Components.kt", "screens/Form.kt", "screens/Menu.kt", "screens/ModuleNav.kt", "screens/ModuleParts.kt",
        "screens/SideMenu.kt", "screens/Tabs.kt", "world/WorldGameKit.kt", "gear/TimeFormat.kt",
    )

    private fun count(lines: List<String>, job: Job): Int =
        SourceScan.code(lines).count { (_, line) -> !line.startsWith("import ") && job.pattern.containsMatchIn(line) }

    private fun budget(): Map<String, Int> =
        budgetFile.readLines().filter { it.isNotBlank() }.associate { line -> line.substringAfter(' ') to line.substringBefore(' ').toInt() }

    @Test
    fun noScreenGainsAHandMadeCopyOfASharedPart() {
        val files = SourceScan.kotlinUnder(root, atLeast = 250)
        assertEquals(emptySet(), shared - files.keys, "These shared files moved or are gone: correct the list")
        val counts = files.filterKeys { !it.startsWith("theme/") }
            .flatMap { (path, lines) ->
                jobs.filterKeys { path !in shared || it == "badge" }
                    .map { (name, job) -> "$name $path" to count(lines, job) }
            }
            .filter { it.second > 0 }.toMap()
        if (System.getenv("UPDATE_SHARED_PARTS") == "1") {
            val old = if (budgetFile.exists()) budget() else counts
            budgetFile.writeText(counts.toSortedMap().map { (key, n) -> minOf(n, old[key] ?: 0) to key }.filter { it.first > 0 }.joinToString("") { (n, key) -> "$n $key\n" })
        }
        val problems = SourceScan.budgetProblems(counts, budget())
        assertTrue(
            problems.isEmpty(),
            "Hand-made copies of shared parts (DESIGN_SYSTEM.md, \"Shared parts\"). After removing some, run with UPDATE_SHARED_PARTS=1.\n" +
                problems.joinToString("\n") { "$it. Use ${jobs.getValue(it.substringBefore(' ')).use}" },
        )
    }

    @Test
    fun theRulesCatchCopiesAndNothingElse() {
        fun hits(line: String) = jobs.filterValues { count(listOf(line), it) > 0 }.keys
        assertEquals(setOf("tap"), hits("Modifier.clickable(role = Role.Button) { open() }"))
        assertEquals(setOf("divider"), hits("HorizontalDivider(color = Pixel.Border)"))
        assertEquals(setOf("popup"), hits("if (open) Dialog(close) {"))
        assertEquals(setOf("date"), hits("Text(day.month.name)"))
        assertEquals(setOf("timer"), hits("\"\${left / 60}:\${(left % 60).toString().padStart(2, '0')}\""))
        assertEquals(setOf("game"), hits("model.playing = true"))
        assertEquals(setOf("badge"), hits("Text(\"\${entry.badge}\", style = label)"))
        assertEquals(emptySet(), hits("Box(Modifier.background(Pixel.Red, DialogueShape))"))
        listOf("import androidx.compose.foundation.clickable", "PmdConfirmDialog(title)", "Modifier.quietClickable { }", "// Dialog(close)").forEach {
            assertEquals(emptySet(), hits(it), it)
        }
    }
}
