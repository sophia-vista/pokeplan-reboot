package app.pokeplan.plan.notes

import kotlinx.serialization.Serializable

enum class NoteType(val label: String) { PLAIN("Plain"), REVIEWER("Reviewer"), CHECKLIST("Checklist"), REFERENCE("Reference") }

enum class NoteLinkKind { TASK, EVENT }

@Serializable
data class NoteLink(val kind: NoteLinkKind, val ref: String)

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
    val type: NoteType? = null,
    val written: Int = 0,
    val links: List<NoteLink> = emptyList(),
) {
    val shownType: NoteType
        get() = type ?: if (MarkdownBlocks.parse(body).any { it.kind == BlockKind.QUIZ || it.kind == BlockKind.REVEAL }) NoteType.REVIEWER else NoteType.PLAIN

    val ticks: Pair<Int, Int>
        get() = MarkdownBlocks.parse(body).filter { it.kind == BlockKind.CHECK }.let { c -> c.count { it.done } to c.size }

    val trashed: Boolean get() = trashedAtMillis != null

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

enum class NoteSort { EDITED, CREATED, TITLE }

@Serializable
data class NotesSettings(
    val sort: NoteSort = NoteSort.EDITED,
    val grid: Boolean = true,
    val openToType: Boolean = true,
    val shuffleQuestions: Boolean = true,
    val shuffleChoices: Boolean = true,
    val perRun: Int = 0,
    val showAnswers: Boolean = true,
    val choiceOnly: Boolean = false,
)

@Serializable
data class NotesData(
    val notes: List<Note> = emptyList(),
    val writtenDay: String = "",
    val writtenChars: Int = 0,
    val settings: NotesSettings = NotesSettings(),
) {
    fun listed(query: String = "", folder: String? = null, archived: Boolean = false, trashed: Boolean = false): List<Note> =
        notes.filter { it.trashed == trashed && (trashed || it.archived == archived) && (folder == null || it.folder == folder) && it.matches(query) }
            .sortedWith(
                compareBy<Note> { !it.pinned }.then(
                    when (settings.sort) {
                        NoteSort.EDITED -> compareByDescending<Note> { it.updatedAtMillis }
                        NoteSort.CREATED -> compareByDescending<Note> { it.createdAtMillis }
                        NoteSort.TITLE -> compareBy<Note> { it.shownTitle.lowercase() }
                    },
                ),
            )

    val folders: List<String> get() = notes.filterNot { it.trashed }.map { it.folder }.filter { it.isNotBlank() }.distinct().sorted()
}
