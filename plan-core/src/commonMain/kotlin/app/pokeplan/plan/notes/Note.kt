package app.pokeplan.plan.notes

import kotlinx.serialization.Serializable

/** What a note is for. Only a [REVIEWER] has Study and quizzes. */
enum class NoteType(val label: String) { PLAIN("Plain"), REVIEWER("Reviewer"), CHECKLIST("Checklist"), REFERENCE("Reference") }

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
    /** The type the player chose; null while none was, see [shownType]. */
    val type: NoteType? = null,
    /** Characters typed into this note by hand, counted up to what earns its one reward. A length only. */
    val written: Int = 0,
) {
    /** A note nobody gave a type is a reviewer when it holds a quiz or a hidden answer, else plain. */
    val shownType: NoteType
        get() = type ?: if (MarkdownBlocks.parse(body).any { it.kind == BlockKind.QUIZ || it.kind == BlockKind.REVEAL }) NoteType.REVIEWER else NoteType.PLAIN

    /** Ticked and all check lines. */
    val ticks: Pair<Int, Int>
        get() = MarkdownBlocks.parse(body).filter { it.kind == BlockKind.CHECK }.let { c -> c.count { it.done } to c.size }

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

enum class NoteSort { EDITED, CREATED, TITLE }

/** What the player chose for Notes and quizzes (`MODULES/PLAN.md` 9A). Kept in the sealed notes document, so backups carry it. */
@Serializable
data class NotesSettings(
    val sort: NoteSort = NoteSort.EDITED,
    val grid: Boolean = true,
    /** A plain note opens ready to type. One with hidden answers or a quiz always opens to read. */
    val openToType: Boolean = true,
    val shuffleQuestions: Boolean = true,
    val shuffleChoices: Boolean = true,
    /** Questions in one quiz run; 0 is all of them. */
    val perRun: Int = 0,
    /** Off: no answer is shown until the run ends. */
    val showAnswers: Boolean = true,
    /** The text copied for an AI asks for multiple choice only. Other types still import. */
    val choiceOnly: Boolean = false,
)

@Serializable
data class NotesData(
    val notes: List<Note> = emptyList(),
    /** No longer used: the writing reward was once a day before rules version 45. Kept so older saves read the same. */
    val writtenDay: String = "",
    val writtenChars: Int = 0,
    val settings: NotesSettings = NotesSettings(),
) {
    /** The notes of one view, pinned first, then the latest edit. */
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
