package app.pokeplan.app.platform

data class PdfText(val name: String, val pages: List<String>) {
    val text: String get() = pages.joinToString("\n\n").trim()
}

interface PdfWorkshop {
    fun pick(done: (pdf: PdfText?, problem: String?) -> Unit)

    fun save(name: String, text: String, done: (message: String?) -> Unit)
}
