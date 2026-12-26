package app.pokeplan.ui

import java.io.File
import kotlin.test.assertTrue

internal object SourceScan {
    private val literal = Regex("\"((?:[^\"\\\\]|\\\\.)*)\"")

    fun kotlinUnder(root: File, atLeast: Int): Map<String, List<String>> {
        val files = root.walkTopDown().filter { it.isFile && it.extension == "kt" }.associate { it.relativeTo(root).invariantSeparatorsPath to it.readLines() }
        assertTrue(files.size >= atLeast, "Only ${files.size} Kotlin files under $root, expected at least $atLeast: the folder moved, so this guard checks nothing")
        return files
    }

    fun code(lines: List<String>): List<IndexedValue<String>> {
        var inComment = false
        return lines.withIndex().filter { (_, raw) ->
            val line = raw.trim()
            if (line.startsWith("/*")) inComment = true
            val skip = inComment || line.startsWith("//") || line.startsWith("*")
            if (line.contains("*/")) inComment = false
            !skip
        }
    }

    fun literals(line: String): List<String> = literal.findAll(line).map { it.groupValues[1] }.toList()

    fun budgetProblems(found: Map<String, Int>, budget: Map<String, Int>): List<String> =
        (found.keys + budget.keys).sorted().mapNotNull { path ->
            val now = found[path] ?: 0
            val allowed = budget[path] ?: 0
            when {
                now > allowed -> "$path: $now (budget $allowed)"
                now < allowed -> "$path: $now, so lower its budget from $allowed"
                else -> null
            }
        }
}
