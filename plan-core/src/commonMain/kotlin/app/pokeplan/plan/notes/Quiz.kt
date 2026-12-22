package app.pokeplan.plan.notes

import kotlin.random.Random
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull

sealed interface Question {
    val q: String
    val explain: String

    /** The right answer in words, for the screen after an answer and for the back of a flashcard. */
    val answerText: String

    data class Choice(override val q: String, val choices: List<String>, val answers: Set<String>, override val explain: String = "") : Question {
        override val answerText: String get() = choices.filter { it in answers }.joinToString(", ")
    }

    data class TrueFalse(override val q: String, val answer: Boolean, override val explain: String = "") : Question {
        override val answerText: String get() = if (answer) "True" else "False"
    }

    data class Typed(override val q: String, val accepted: List<String>, override val explain: String = "") : Question {
        override val answerText: String get() = accepted.first()
    }

    data class Matching(override val q: String, val pairs: List<Pair<String, String>>, override val explain: String = "") : Question {
        override val answerText: String get() = pairs.joinToString("\n") { "${it.first}: ${it.second}" }
    }
}

sealed interface Response {
    data class Picked(val choices: Set<String>) : Response
    data class Truth(val value: Boolean) : Response
    data class Text(val value: String) : Response
    data class Pairs(val chosen: Map<String, String>) : Response
}

fun Question.isRight(r: Response): Boolean = when (this) {
    is Question.Choice -> r is Response.Picked && r.choices == answers
    is Question.TrueFalse -> r is Response.Truth && r.value == answer
    is Question.Typed -> r is Response.Text && accepted.any { tidy(it) == tidy(r.value) }
    is Question.Matching -> r is Response.Pairs && pairs.all { r.chosen[it.first] == it.second }
}

private fun tidy(s: String) = s.trim().lowercase().replace(Regex("\\s+"), " ")

data class Quiz(val title: String = "", val questions: List<Question> = emptyList())

sealed interface QuizRead {
    data class Ok(val quiz: Quiz) : QuizRead
    data class Bad(val problem: String) : QuizRead
}

object Quizzes {
    const val MAX_QUESTIONS = 500

    /** Every quiz block of a note as one quiz; null when the note has none. */
    fun of(body: String): QuizRead? {
        val blocks = MarkdownBlocks.parse(body).filter { it.kind == BlockKind.QUIZ }
        if (blocks.isEmpty()) return null
        val all = mutableListOf<Question>()
        var title = ""
        blocks.forEach { b ->
            when (val read = parse(b.text)) {
                is QuizRead.Bad -> return read
                is QuizRead.Ok -> { all += read.quiz.questions; if (title.isBlank()) title = read.quiz.title }
            }
        }
        return QuizRead.Ok(Quiz(title, all))
    }

    fun parse(text: String): QuizRead {
        val root = runCatching { Json.parseToJsonElement(text) as JsonObject }.getOrNull() ?: return QuizRead.Bad("The quiz is not valid JSON.")
        val list = root["questions"] as? JsonArray ?: return QuizRead.Bad("The quiz has no \"questions\" list.")
        if (list.isEmpty()) return QuizRead.Bad("The quiz has no questions.")
        if (list.size > MAX_QUESTIONS) return QuizRead.Bad("A quiz holds at most $MAX_QUESTIONS questions.")
        val out = list.mapIndexed { i, e ->
            question(e).getOrElse { return QuizRead.Bad("Question ${i + 1}: ${it.message}") }
        }
        return QuizRead.Ok(Quiz(root.string("title").orEmpty(), out))
    }

    /** Why [question] cannot be saved, or null when it can. */
    fun problem(question: Question): String? = question(json(question)).exceptionOrNull()?.message

    /**
     * [body] with question number [at] (counted over every quiz block) changed to [question], or taken out when that is null.
     * An [at] past the last one adds it to the last quiz block, or to a new one at the end. Everything else in the note, unknown
     * fields of a quiz included, stays as it is. Null when the quiz cannot be read, the question is not valid, or there is no room.
     */
    fun edited(body: String, at: Int, question: Question?): String? {
        if (question != null && problem(question) != null) return null
        val blocks = MarkdownBlocks.parse(body).toMutableList()
        val quizzes = blocks.indices.filter { blocks[it].kind == BlockKind.QUIZ }
        val total = when (val all = of(body)) { null -> 0; is QuizRead.Bad -> return null; is QuizRead.Ok -> all.quiz.questions.size }
        if (at < 0 || (question == null && at >= total)) return null
        if (at >= total) {
            requireNotNull(question)
            val last = quizzes.lastOrNull()
            if (last == null) {
                val quiz = block(JsonObject(mapOf("questions" to JsonArray(listOf(json(question))))))
                return if (body.isBlank()) quiz else body.trimEnd('\n') + "\n\n" + quiz
            }
            val root = Json.parseToJsonElement(blocks[last].text) as JsonObject
            val list = root["questions"] as JsonArray
            if (list.size >= MAX_QUESTIONS) return null
            blocks[last] = rebuilt(root, list + json(question))
            return MarkdownBlocks.write(blocks)
        }
        var left = at
        for (i in quizzes) {
            val root = Json.parseToJsonElement(blocks[i].text) as JsonObject
            val list = (root["questions"] as JsonArray).toMutableList()
            if (left >= list.size) { left -= list.size; continue }
            if (question == null) list.removeAt(left)
            else list[left] = JsonObject((list[left] as JsonObject).filterKeys { it !in FIELDS } + json(question))
            if (list.isEmpty()) blocks.removeAt(i) else blocks[i] = rebuilt(root, list)
            return MarkdownBlocks.write(blocks)
        }
        return null
    }

    private val FIELDS = setOf("type", "q", "choices", "answer", "pairs", "explain")

    private fun rebuilt(root: JsonObject, list: List<JsonElement>) = block(JsonObject(root + ("questions" to JsonArray(list)))).let { MarkdownBlocks.parse(it).single() }

    /** A quiz block with one question on each line, so the file stays readable. */
    private fun block(root: JsonObject): String = buildString {
        append("```quiz\n{")
        root.filterKeys { it != "questions" }.forEach { (k, v) -> append(JsonPrimitive(k)).append(": ").append(v).append(", ") }
        append("\"questions\": [\n")
        append((root["questions"] as JsonArray).joinToString(",\n") { "  $it" })
        append("\n]}\n```")
    }

    private fun json(question: Question): JsonObject = buildMap<String, JsonElement> {
        fun texts(l: Collection<String>) = JsonArray(l.map(::JsonPrimitive))
        put("type", JsonPrimitive(when (question) { is Question.Choice -> "choice"; is Question.TrueFalse -> "truefalse"; is Question.Typed -> "typed"; is Question.Matching -> "matching" }))
        put("q", JsonPrimitive(question.q))
        when (question) {
            is Question.Choice -> {
                put("choices", texts(question.choices))
                put("answer", question.answers.singleOrNull()?.let(::JsonPrimitive) ?: texts(question.choices.filter { it in question.answers }))
            }
            is Question.TrueFalse -> put("answer", JsonPrimitive(question.answer))
            is Question.Typed -> put("answer", texts(question.accepted))
            is Question.Matching -> put("pairs", JsonArray(question.pairs.map { texts(listOf(it.first, it.second)) }))
        }
        if (question.explain.isNotBlank()) put("explain", JsonPrimitive(question.explain))
    }.let(::JsonObject)

    private fun JsonObject.string(name: String): String? = (this[name] as? JsonPrimitive)?.contentOrNull

    private fun JsonElement?.strings(): List<String> = when (this) {
        is JsonArray -> mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        is JsonPrimitive -> listOfNotNull(contentOrNull)
        else -> emptyList()
    }

    private fun question(e: JsonElement): Result<Question> = runCatching {
        val o = e as? JsonObject ?: error("it is not an object.")
        val q = o.string("q")?.takeIf { it.isNotBlank() } ?: error("it has no \"q\" text.")
        val explain = o.string("explain").orEmpty()
        when (val type = o.string("type")) {
            "choice" -> {
                val choices = o["choices"].strings().distinct()
                val answers = o["answer"].strings().toSet()
                require(choices.size >= 2) { "it needs at least two different choices." }
                require(answers.isNotEmpty() && choices.containsAll(answers)) { "every answer must be one of the choices." }
                Question.Choice(q, choices, answers, explain)
            }
            "truefalse" -> Question.TrueFalse(q, (o["answer"] as? JsonPrimitive)?.booleanOrNull ?: error("its answer must be true or false."), explain)
            "typed" -> {
                val accepted = o["answer"].strings().filter { it.isNotBlank() }
                require(accepted.isNotEmpty()) { "it has no answer." }
                Question.Typed(q, accepted, explain)
            }
            "matching" -> {
                val pairs = (o["pairs"] as? JsonArray)?.map { p -> p.strings().let { require(it.size == 2) { "each pair needs two entries." }; it[0] to it[1] } }.orEmpty()
                require(pairs.size >= 2 && pairs.map { it.first }.distinct().size == pairs.size) { "it needs at least two pairs with different left sides." }
                Question.Matching(q, pairs, explain)
            }
            else -> error("unknown type \"$type\".")
        }
    }
}

/** One run through a quiz, held in memory only: nothing about results is kept. Questions may be skipped and taken in any order. */
data class QuizSession(
    val questions: List<Question>,
    val at: Int = 0,
    /** The answers given so far, by question number. */
    val answers: Map<Int, Response> = emptyMap(),
    val finished: Boolean = false,
    /** Whether an answer is marked at once, which also makes it final; else it can be changed until the end. */
    val showAnswers: Boolean = true,
) {
    val current: Question get() = questions[at]
    val response: Response? get() = answers[at]
    val unanswered: Int get() = questions.size - answers.size
    val right: Int get() = questions.indices.count { isRight(it) == true }
    /** Once finished, what was wrong or left open; before that, only what was wrong. */
    val missed: List<Question> get() = questions.filterIndexed { i, _ -> isRight(i).let { it == false || (it == null && finished) } }

    fun isRight(i: Int): Boolean? = answers[i]?.let { questions[i].isRight(it) }

    /** Whether question [i] is marked, and so takes no more answers. */
    fun marked(i: Int = at): Boolean = finished || (showAnswers && i in answers)

    fun answer(r: Response): QuizSession = if (marked()) this else copy(answers = answers + (at to r))

    fun goTo(i: Int): QuizSession = copy(at = i.coerceIn(questions.indices))

    fun finish(): QuizSession = if (answers.isEmpty()) this else copy(finished = true)

    companion object {
        /** A run of [questions]: shuffled and cut short as [settings] say. */
        fun start(questions: List<Question>, settings: NotesSettings = NotesSettings(), random: Random = Random.Default): QuizSession {
            val ordered = if (settings.shuffleQuestions) questions.shuffled(random) else questions
            val cut = if (settings.perRun > 0) ordered.take(settings.perRun) else ordered
            return QuizSession(if (settings.shuffleChoices) cut.map { if (it is Question.Choice) it.copy(choices = it.choices.shuffled(random)) else it } else cut, showAnswers = settings.showAnswers)
        }
    }
}
