package app.pokeplan.plan.notes

import app.pokeplan.plan.Countdown
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

enum class NoteType(val label: String) {
    PLAIN("Plain"), REVIEWER("Reviewer"), CHECKLIST("Checklist"), REFERENCE("Reference"),
    CERTIFICATION("Certification"), SUBSCRIPTION("Subscription"), COURSE("Book or course"), MEETING("Meeting"),
}

enum class NoteFieldKind { DATE, CHOICE, TEXT }

data class NoteField(val key: String, val kind: NoteFieldKind, val choices: List<String> = emptyList(), val counts: Boolean = false) {
    val label: String get() = key.replaceFirstChar(Char::uppercase)
}

object NoteFields {
    const val STATUS = "status"
    const val EXAM = "exam date"
    const val EXPIRES = "expires"
    const val RENEWS = "renews on"
    const val EVERY = "every"
    const val CANCEL = "cancel at"
    const val PROGRESS = "progress"
    const val FINISHED = "finished on"
    const val DATE = "date"
    const val WITH = "with"
    const val MAX_TEXT = 200

    private val REPEATS = mapOf("Once" to 0, "Month" to 1, "3 months" to 3, "Year" to 12)

    fun of(type: NoteType): List<NoteField> = when (type) {
        NoteType.CERTIFICATION -> listOf(
            NoteField(STATUS, NoteFieldKind.CHOICE, listOf("Planned", "Studying", "Booked", "Passed", "Not passed")),
            NoteField(EXAM, NoteFieldKind.DATE, counts = true),
            NoteField(EXPIRES, NoteFieldKind.DATE, counts = true),
        )
        NoteType.SUBSCRIPTION -> listOf(
            NoteField(RENEWS, NoteFieldKind.DATE, counts = true),
            NoteField(EVERY, NoteFieldKind.CHOICE, REPEATS.keys.toList()),
            NoteField(CANCEL, NoteFieldKind.TEXT),
        )
        NoteType.COURSE -> listOf(
            NoteField(STATUS, NoteFieldKind.CHOICE, listOf("To start", "In progress", "Finished")),
            NoteField(PROGRESS, NoteFieldKind.TEXT),
            NoteField(FINISHED, NoteFieldKind.DATE),
        )
        NoteType.MEETING -> listOf(NoteField(DATE, NoteFieldKind.DATE, counts = true), NoteField(WITH, NoteFieldKind.TEXT))
        else -> emptyList()
    }

    val keys: Set<String> = NoteType.entries.flatMap { of(it) }.map { it.key }.toSet()

    fun date(value: String?): LocalDate? = value?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    fun months(every: String?): Int = REPEATS[every] ?: 0

    fun starting(type: NoteType): String = when (type) {
        NoteType.MEETING -> "## Follow ups\n\n- [ ] "
        NoteType.REVIEWER -> "## Topic\n\n<details><summary>Question</summary>\nAnswer\n</details>"
        NoteType.CHECKLIST -> "- [ ] "
        else -> ""
    }
}

object NoteCountdowns {
    const val PREFIX = "note:"

    fun id(noteId: String, key: String) = "$PREFIX$noteId:$key"

    fun target(countdownId: String): Pair<String, String>? =
        countdownId.takeIf { it.startsWith(PREFIX) }?.removePrefix(PREFIX)?.let { it.substringBeforeLast(':') to it.substringAfterLast(':') }

    fun of(notes: List<Note>): List<Countdown> = notes.flatMap { note ->
        val type = note.shownType
        NoteFields.of(type).filter { it.counts && it.key in note.counting }.mapNotNull { field ->
            val date = NoteFields.date(note.fields[field.key]) ?: return@mapNotNull null
            val months = if (type == NoteType.SUBSCRIPTION) NoteFields.months(note.fields[NoteFields.EVERY]) else 0
            Countdown(id(note.id, field.key), note.title.ifBlank { type.label }, date, months)
        }
    }
}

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
    val fields: Map<String, String> = emptyMap(),
    val counting: Set<String> = emptySet(),
) {
    val shownType: NoteType
        get() = type ?: if (MarkdownBlocks.parse(body).any { it.kind == BlockKind.QUIZ || it.kind == BlockKind.REVEAL }) NoteType.REVIEWER else NoteType.PLAIN

    val ticks: Pair<Int, Int>
        get() = MarkdownBlocks.parse(body).filter { it.kind == BlockKind.CHECK }.let { c -> c.count { it.done } to c.size }

    val trashed: Boolean get() = trashedAtMillis != null

    val shownTitle: String
        get() = title.ifBlank { MarkdownBlocks.parse(body).firstOrNull { it.text.isNotBlank() && it.kind != BlockKind.QUIZ && it.kind != BlockKind.RAW && it.kind != BlockKind.TABLE }?.text?.let(Inline::plain)?.take(60) ?: "Untitled" }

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
