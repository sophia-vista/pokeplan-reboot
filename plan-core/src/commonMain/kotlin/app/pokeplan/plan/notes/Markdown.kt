package app.pokeplan.plan.notes

enum class BlockKind { TEXT, HEADING, BULLET, NUMBER, CHECK, REVEAL, QUIZ, RAW }

/**
 * One editable piece of a note. A line block is [prefix] + [text]; a reveal, quiz or unknown block keeps the lines it was read
 * from in [raw], so reading and writing a note changes nothing that was not edited.
 */
data class Block(
    val kind: BlockKind,
    val text: String = "",
    val prefix: String = "",
    val answer: String = "",
    val raw: String? = null,
) {
    val done: Boolean get() = kind == BlockKind.CHECK && (prefix.contains("[x]") || prefix.contains("[X]"))
    val level: Int get() = if (kind == BlockKind.HEADING) prefix.count { it == '#' } else 0

    fun markdown(): String = raw ?: when (kind) {
        BlockKind.REVEAL -> "<details><summary>$text</summary>\n$answer\n</details>"
        else -> prefix + text
    }

    fun withText(value: String): Block = copy(text = value, raw = null)
    fun withAnswer(value: String): Block = copy(answer = value, raw = null)
    fun toggled(): Block = if (kind != BlockKind.CHECK) this else copy(prefix = if (done) prefix.replace("[x]", "[ ]").replace("[X]", "[ ]") else prefix.replace("[ ]", "[x]"))

    /** The same words as another kind of line; quiz and unknown blocks are left alone. */
    fun becomes(to: BlockKind, level: Int = 2): Block {
        if (kind == BlockKind.QUIZ || kind == BlockKind.RAW) return this
        val prefix = when (to) {
            BlockKind.HEADING -> "#".repeat(level) + " "
            BlockKind.BULLET -> "- "
            BlockKind.NUMBER -> "1. "
            BlockKind.CHECK -> "- [ ] "
            else -> ""
        }
        return Block(to, text, prefix, if (to == BlockKind.REVEAL) answer else "")
    }
}

object MarkdownBlocks {
    private val heading = Regex("^(#{1,6} )(.*)$")
    private val check = Regex("^(\\s*[-*] \\[[ xX]] ?)(.*)$")
    private val bullet = Regex("^(\\s*[-*+] )(.*)$")
    private val number = Regex("^(\\s*\\d{1,3}[.)] )(.*)$")
    private val summary = Regex("<summary>(.*?)</summary>", RegexOption.IGNORE_CASE)

    fun parse(body: String): List<Block> {
        val lines = body.split("\n")
        val out = mutableListOf<Block>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trim()
            if (trimmed.startsWith("```")) {
                var end = i + 1
                while (end < lines.size && !lines[end].trim().startsWith("```")) end++
                val raw = lines.subList(i, minOf(end + 1, lines.size)).joinToString("\n")
                val quiz = trimmed.removePrefix("```").trim().equals("quiz", true)
                out += Block(if (quiz) BlockKind.QUIZ else BlockKind.RAW, if (quiz) lines.subList(i + 1, minOf(end, lines.size)).joinToString("\n") else raw, raw = raw)
                i = end + 1
                continue
            }
            if (trimmed.startsWith("<details", true)) {
                var end = i
                while (end < lines.size && !lines[end].contains("</details>", true)) end++
                if (end < lines.size) {
                    val raw = lines.subList(i, end + 1).joinToString("\n")
                    val question = summary.find(raw)
                    if (question != null) {
                        val answer = raw.substring(question.range.last + 1).substringBeforeLast("</").trim()
                        out += Block(BlockKind.REVEAL, question.groupValues[1].trim(), answer = answer, raw = raw)
                        i = end + 1
                        continue
                    }
                }
            }
            if (trimmed.startsWith("|")) {
                var end = i
                while (end + 1 < lines.size && lines[end + 1].trim().startsWith("|")) end++
                val raw = lines.subList(i, end + 1).joinToString("\n")
                out += Block(BlockKind.RAW, raw, raw = raw)
                i = end + 1
                continue
            }
            out += lineBlock(line)
            i++
        }
        return out
    }

    private fun lineBlock(line: String): Block {
        for ((kind, pattern) in listOf(BlockKind.HEADING to heading, BlockKind.CHECK to check, BlockKind.BULLET to bullet, BlockKind.NUMBER to number)) {
            val m = pattern.matchEntire(line) ?: continue
            return Block(kind, m.groupValues[2], m.groupValues[1])
        }
        return Block(BlockKind.TEXT, line)
    }

    fun write(blocks: List<Block>): String = blocks.joinToString("\n") { it.markdown() }
}

/** Bold (`**`) and italic (`*`) in one line: the marks to hide and the words they style. */
object Inline {
    data class Span(val start: Int, val end: Int, val bold: Boolean)
    data class Styled(val spans: List<Span>, val marks: List<IntRange>)

    private val pattern = Regex("\\*\\*([^*\\n]+?)\\*\\*|(?<![*\\w])\\*([^*\\s](?:[^*\\n]*?[^*\\s])?)\\*(?![*\\w])")

    fun read(text: String): Styled {
        val spans = mutableListOf<Span>()
        val marks = mutableListOf<IntRange>()
        for (m in pattern.findAll(text)) {
            val bold = m.value.startsWith("**")
            val width = if (bold) 2 else 1
            val first = m.range.first
            val last = m.range.last
            marks += first until first + width
            marks += last - width + 1..last
            spans += Span(first + width, last - width + 1, bold)
        }
        return Styled(spans, marks)
    }

    /** The text without its marks. */
    fun plain(text: String): String {
        val hidden = read(text).marks
        return text.filterIndexed { i, _ -> hidden.none { i in it } }
    }
}
