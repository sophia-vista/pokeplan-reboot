package app.pokeplan.app.platform

data class PaperPiece(val text: String, val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val middle: Int get() = (top + bottom) / 2
}

class PaperPage(val picture: ByteArray, val pieces: List<PaperPiece>) {
    val text: String get() = PaperText.lines(pieces)
}

class Paper(val pages: List<PaperPage>) {
    val text: String get() = pages.joinToString("\n\n") { it.text }.trim()

    val words: Int get() = text.split(Regex("\\s+")).count { it.isNotEmpty() }

    operator fun plus(other: Paper): Paper = Paper((pages + other.pages).take(PaperScanner.MAX_PAGES))
}

object PaperText {
    fun lines(pieces: List<PaperPiece>): String {
        val rows = mutableListOf<MutableList<PaperPiece>>()
        pieces.filter { it.text.isNotBlank() }.sortedWith(compareBy({ it.middle }, { it.left })).forEach { piece ->
            val row = rows.lastOrNull()?.takeIf { r -> r.first().let { piece.middle in it.top..it.bottom && it.middle in piece.top..piece.bottom } }
            if (row != null) row += piece else rows += mutableListOf(piece)
        }
        return rows.joinToString("\n") { row -> row.sortedBy { it.left }.joinToString(" ") { it.text.trim() } }
    }
}

interface PaperScanner {
    fun scan(room: Int = MAX_PAGES, done: (paper: Paper?, problem: String?) -> Unit)

    fun fromPicture(done: (paper: Paper?, problem: String?) -> Unit)

    fun savePdf(name: String, paper: Paper, done: (message: String?) -> Unit)

    companion object {
        const val MAX_PAGES = 20
    }
}
