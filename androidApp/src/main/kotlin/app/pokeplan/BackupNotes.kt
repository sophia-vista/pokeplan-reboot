package app.pokeplan

object BackupNotes {
    fun names(leftOut: List<String>): List<String> = leftOut.map { it.replaceFirstChar(Char::uppercase) }

    fun without(leftOut: List<String>): String = if (leftOut.isEmpty()) "" else " without ${names(leftOut).joinToString(", ")}, which could not be opened"
}
