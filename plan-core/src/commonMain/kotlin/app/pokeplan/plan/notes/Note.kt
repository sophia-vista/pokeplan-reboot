package app.pokeplan.plan.notes

import kotlinx.serialization.Serializable

@Serializable
data class Note(
    val id: String,
    val title: String = "",
    val body: String = "",
    val folder: String = "",
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val trashedAtMillis: Long? = null,
    val createdAtMillis: Long = 0,
    val updatedAtMillis: Long = 0,
) {
    val trashed: Boolean get() = trashedAtMillis != null

    /** The title, or the first line with words in it. */
    val shownTitle: String
        get() = title.ifBlank { MarkdownBlocks.parse(body).firstOrNull { it.text.isNotBlank() && it.kind != BlockKind.QUIZ && it.kind != BlockKind.RAW }?.text?.let(Inline::plain)?.take(60) ?: "Untitled" }

    fun matches(query: String): Boolean {
        val q = query.trim()
        return q.isEmpty() || title.contains(q, true) || body.contains(q, true) || folder.contains(q, true) || tags.any { it.contains(q, true) }
    }

    companion object {
        const val MAX_BODY = 200_000
        const val MAX_TITLE = 120
    }
}

@Serializable
data class NotesData(
    val notes: List<Note> = emptyList(),
    /** The local day [writtenChars] counts for, and how much was added that day: a length only, for the once-a-day reward. */
    val writtenDay: String = "",
    val writtenChars: Int = 0,
) {
    /** The notes of one view, pinned first, then the latest edit. */
    fun listed(query: String = "", folder: String? = null, archived: Boolean = false, trashed: Boolean = false): List<Note> =
        notes.filter { it.trashed == trashed && (trashed || it.archived == archived) && (folder == null || it.folder == folder) && it.matches(query) }
            .sortedWith(compareBy<Note>({ !it.pinned }, { -it.updatedAtMillis }))

    val folders: List<String> get() = notes.filterNot { it.trashed }.map { it.folder }.filter { it.isNotBlank() }.distinct().sorted()
}
