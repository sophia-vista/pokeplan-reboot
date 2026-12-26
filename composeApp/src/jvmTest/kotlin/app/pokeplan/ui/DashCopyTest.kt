package app.pokeplan.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class DashCopyTest {
    private val dash = Regex("[\u2013\u2014]|\\\\u201[34]")
    private val reads = Regex("""\bRegex\(|\.replace\(""")
    private val allowed = mapOf(
        "composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/UnitCatalog.kt: \"\u2014\"" to 1,
        "base-core/src/commonMain/kotlin/app/pokeplan/base/RecipeImport.kt: \"\u2013\"" to 1,
        "base-core/src/commonMain/kotlin/app/pokeplan/base/RecipeImport.kt: \"\u2014\"" to 1,
    )

    private fun offenders(lines: List<String>): List<String> =
        SourceScan.code(lines).filterNot { (_, line) -> reads.containsMatchIn(line) }.flatMap { (_, line) -> SourceScan.literals(line).filter(dash::containsMatchIn) }

    @Test
    fun noTextUsesALongDash() {
        val root = File("..")
        val roots = root.listFiles().orEmpty().filter { File(it, "build.gradle.kts").isFile }
            .flatMap { module -> listOf("commonMain", "androidMain", "main").map { File(module, "src/$it/kotlin") } }.filter { it.isDirectory }
        val found = roots.flatMap { dir ->
            SourceScan.kotlinUnder(dir, atLeast = 1).flatMap { (path, lines) -> offenders(lines).map { "${dir.relativeTo(root).invariantSeparatorsPath}/$path: \"$it\"" } }
        }
        assertEquals(true, roots.size >= 12, "only ${roots.size} source folders found")
        assertEquals(emptyList(), SourceScan.budgetProblems(found.groupingBy { it }.eachCount(), allowed), "Use a comma, a colon or \"to\" (or lower the exception)")
    }

    @Test
    fun theRuleCatchesDashesInTextAndNothingElse() {
        assertEquals(3, offenders(listOf("Text(\"9 \u2013 5\")", "Text(\"it \u2014 that\")", "Text(\"9 \\u2013 5\")")).size)
        assertEquals(0, offenders(listOf("Text(\"9 to 5\")", "Text(\"a-b\")", "// \"a \u2014 b\"", "Regex(\"[\u2013\u2014]\")", "x.replace('\u2013', '-')")).size)
    }
}
