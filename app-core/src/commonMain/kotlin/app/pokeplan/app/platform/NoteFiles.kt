package app.pokeplan.app.platform

/** One text file going into or out of Notes; [name] may hold a folder. */
data class NoteFile(val name: String, val text: String)

interface NoteFiles {
    /** The system file picker: one `.md`, `.txt`, `.json` or `.zip`. No files and no problem means the person backed out. */
    fun pick(done: (files: List<NoteFile>, problem: String?) -> Unit)

    /** Hands the files out through the share sheet, several as one zip. Returns the line to show. */
    fun export(files: List<NoteFile>): String
}
