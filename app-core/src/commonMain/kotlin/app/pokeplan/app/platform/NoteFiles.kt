package app.pokeplan.app.platform

data class NoteFile(val name: String, val text: String)

interface NoteFiles {
    fun pick(done: (files: List<NoteFile>, problem: String?) -> Unit)

    fun export(files: List<NoteFile>): String
}
