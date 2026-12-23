package app.pokeplan.plan.notes

object NoteDocs {
    const val MAX_FILE_BYTES = 5L * 1024 * 1024
    const val MAX_TOTAL_BYTES = 30L * 1024 * 1024
    const val MAX_COLUMNS = 6
    const val MAX_ROWS = 50

    val picture = Regex("^!\\[([^\\]]*)]\\(note-file:([A-Za-z0-9]+)\\)$")
    val file = Regex("^\\[([^\\]]*)]\\(note-file:([A-Za-z0-9]+)\\)$")
    val link = Regex("^\\[([^\\]]*)]\\(note:([A-Za-z0-9]+)\\)$")
    private val reference = Regex("note-file:([A-Za-z0-9]+)")

    fun fileIds(body: String): Set<String> = reference.findAll(body).map { it.groupValues[1] }.toSet()

    fun fileIds(notes: List<Note>): Set<String> = notes.flatMap { fileIds(it.body) }.toSet()

    fun written(body: String): Int = body.split("\n").filterNot { l -> val t = l.trim(); picture.matches(t) || file.matches(t) || link.matches(t) }.joinToString("\n").length

    private fun label(text: String) = text.replace('[', '(').replace(']', ')').replace('\n', ' ').take(Note.MAX_TITLE)

    fun pictureLine(name: String, id: String) = "![${label(name)}](note-file:$id)"

    fun fileLine(name: String, id: String) = "[${label(name)}](note-file:$id)"

    fun linkLine(title: String, id: String) = "[${label(title)}](note:$id)"

    fun extension(bytes: ByteArray): String = when {
        bytes.size > 4 && bytes[0] == '%'.code.toByte() && bytes[1] == 'P'.code.toByte() -> "pdf"
        bytes.size > 4 && bytes[1] == 'P'.code.toByte() && bytes[2] == 'N'.code.toByte() -> "png"
        else -> "jpg"
    }

    fun table(raw: String): List<List<String>> {
        val rows = raw.split("\n").map { line ->
            line.trim().removePrefix("|").removeSuffix("|").split(Regex("(?<!\\\\)\\|")).map { it.trim().replace("\\|", "|") }
        }.filterNot { cells -> cells.all { c -> c.isNotEmpty() && c.all { it == '-' || it == ':' } } }
        val width = rows.maxOfOrNull { it.size } ?: 0
        return rows.map { it + List(width - it.size) { "" } }
    }

    fun tableText(rows: List<List<String>>): String {
        if (rows.isEmpty()) return ""
        fun line(cells: List<String>) = cells.joinToString(" | ", "| ", " |") { it.replace("\n", " ").replace("|", "\\|") }
        return (listOf(line(rows.first()), rows.first().joinToString(" | ", "| ", " |") { "---" }) + rows.drop(1).map(::line)).joinToString("\n")
    }
}
