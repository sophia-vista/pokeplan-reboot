package app.pokeplan.app.platform

fun interface FileSaver {
    fun save(name: String, text: String): String
}
