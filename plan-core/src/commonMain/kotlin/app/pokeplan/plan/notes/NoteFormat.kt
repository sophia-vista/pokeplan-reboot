package app.pokeplan.plan.notes

/** The note file of `FEATURES/NOTES_FORMAT.md`: front matter and Markdown, or a bare quiz as JSON. */
object NoteFormat {
    sealed interface Read {
        data class Ok(val note: Note) : Read
        data class Bad(val problem: String) : Read
    }

    /** [id] is empty when the file names none. A broken quiz block is refused here, so it is found at import and not at study time. */
    fun read(fileName: String, text: String): Read {
        var body = text.removePrefix("\uFEFF").replace("\r\n", "\n")
        val stem = fileName.substringAfterLast('/').substringBeforeLast('.')
        if (body.isBlank()) return Read.Bad("That file is empty.")
        if (fileName.endsWith(".json", true)) {
            return when (val q = Quizzes.parse(body)) {
                is QuizRead.Bad -> Read.Bad(q.problem)
                is QuizRead.Ok -> Read.Ok(Note("", q.quiz.title.ifBlank { stem }.take(Note.MAX_TITLE), "```quiz\n${body.trim()}\n```"))
            }
        }
        var note = Note("", stem.take(Note.MAX_TITLE))
        if (body.startsWith("---\n")) {
            val end = body.indexOf("\n---", 3)
            if (end > 0) {
                body.substring(4, maxOf(4, end)).split("\n").forEach { line ->
                    val value = line.substringAfter(':', "").trim().removeSurrounding("\"")
                    when (line.substringBefore(':').trim().lowercase()) {
                        "title" -> note = note.copy(title = value.take(Note.MAX_TITLE))
                        "folder" -> note = note.copy(folder = value)
                        "tags" -> note = note.copy(tags = value.removeSurrounding("[", "]").split(',').map { it.trim() }.filter { it.isNotEmpty() })
                        "id" -> note = note.copy(id = value)
                        "type" -> note = note.copy(type = NoteType.entries.firstOrNull { it.label.equals(value, true) })
                    }
                }
                body = body.substring(end + 4).trimStart('\n')
            }
        }
        if (body.length > Note.MAX_BODY) return Read.Bad("That note is too long.")
        (Quizzes.of(body) as? QuizRead.Bad)?.let { return Read.Bad(it.problem) }
        return Read.Ok(note.copy(body = body.trimEnd('\n')))
    }

    fun write(note: Note): String = buildString {
        append("---\n")
        fun line(name: String, value: String) { if (value.isNotBlank()) append(name).append(": ").append(value.replace('\n', ' ')).append('\n') }
        line("id", note.id)
        line("title", note.title)
        line("folder", note.folder)
        line("tags", note.tags.joinToString(", "))
        line("type", note.type?.label.orEmpty().lowercase())
        append("---\n\n")
        append(note.body)
        append('\n')
    }

    /** A file path for one note inside an export: its folder, then its title, made safe and unique. */
    fun fileName(note: Note, taken: MutableSet<String> = mutableSetOf()): String {
        fun safe(s: String) = s.map { if (it.isLetterOrDigit() || it in " -_()") it else '-' }.joinToString("").trim().take(60)
        val folder = safe(note.folder).let { if (it.isEmpty()) "" else "$it/" }
        val stem = safe(note.shownTitle).ifEmpty { "note" }
        var name = "$folder$stem.md"
        var n = 2
        while (!taken.add(name.lowercase())) name = "$folder$stem ($n).md".also { n++ }
        return name
    }

    /** What the player gives an outside AI agent. */
    fun prompt(choiceOnly: Boolean): String {
        if (!choiceOnly) return PROMPT
        return PROMPT.lines().filterNot { l -> listOf("truefalse", "typed", "matching").any { "\"type\": \"$it\"" in l } }.joinToString("\n")
            .replace("\"answer\": [\"EC2\", \"Lambda\"]},", "\"answer\": [\"EC2\", \"Lambda\"]}")
            .replace("Use only these four question types.", "Write every question as \"choice\" (multiple choice), with three or four choices.")
    }

    val PROMPT = """
Write one Markdown file for my notes app. Put a short reviewer first, then a quiz.
Start with front matter:
---
title: Cloud basics
folder: Certifications
tags: aws, exam
---
The reviewer is ordinary Markdown: # headings, - bullets, 1. numbers, - [ ] check lines, **bold**, *italic*.
To hide an answer until tapped: <details><summary>Question</summary>
Answer
</details>
The quiz is one fenced block named quiz holding JSON:
```quiz
{"title": "Cloud basics", "questions": [
  {"type": "choice", "q": "Which service stores objects?", "choices": ["S3", "EC2", "IAM"], "answer": "S3", "explain": "S3 is object storage."},
  {"type": "choice", "q": "Which are compute?", "choices": ["EC2", "Lambda", "S3"], "answer": ["EC2", "Lambda"]},
  {"type": "truefalse", "q": "IAM is global.", "answer": true},
  {"type": "typed", "q": "What does VPC stand for?", "answer": ["Virtual Private Cloud"]},
  {"type": "matching", "q": "Match each service.", "pairs": [["S3", "Storage"], ["EC2", "Servers"]]}
]}
```
"explain" is optional. Use only these four question types.
""".trim()
}
