package app.pokeplan

import app.pokeplan.data.LiveDocuments

object BackupNotes {
    private val fileNames = mapOf(LiveDocuments.LINK to "Link photo", LiveDocuments.NOTES to "note file", LiveDocuments.BASE to "recipe photo")

    fun names(leftOut: List<String>): List<String> = leftOut.map { it.replaceFirstChar(Char::uppercase) }

    fun files(missing: Map<String, Int>): List<String> = missing.map { (name, n) -> "$n ${fileNames[name] ?: "file"}${if (n == 1) "" else "s"}" }

    fun without(leftOut: List<String>, missing: Map<String, Int> = emptyMap()): String = listOfNotNull(
        names(leftOut).takeIf { it.isNotEmpty() }?.let { " without ${it.joinToString(", ")}, which could not be opened" },
        files(missing).takeIf { it.isNotEmpty() }?.let { " without ${it.joinToString(", ")}, which could not be read" },
    ).joinToString(", and")

    fun gone(missing: Map<String, Int>): String = if (missing.isEmpty()) "" else " Not on this phone or in the backup: ${files(missing).joinToString(", ")}."
}
