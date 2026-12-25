package app.pokeplan.app.ai

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonElement
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

enum class AiKind { TEXT, NUMBER, DATE, TIME, DATETIME, CHOICE }

data class AiField(
    val key: String,
    val label: String,
    val kind: AiKind = AiKind.TEXT,
    val required: Boolean = false,
    val needs: String? = null,
    val hint: String = "",
    val past: Boolean = false,
    val choices: () -> List<Pair<String, String>> = { emptyList() },
)

data class AiAdded(val title: String, val detail: String = "", val undo: (() -> Boolean)? = null)

data class AiMark(val leaves: Boolean, val place: String, val day: LocalDate, val minor: Long)

data class AiEdit(val title: String, val detail: String)

interface AiEdits {
    val key: String

    fun export(): JsonArray

    fun propose(item: JsonObject): AiEdit

    fun apply(item: JsonObject): AiChange
}

class AiRefused(val why: String, val field: String? = null) : Exception(why)

interface AiTarget {
    val id: String

    val module: String

    val label: String

    val sensitive: Boolean get() = false

    val fields: List<AiField>

    val textField: String?

    fun check(values: Map<String, String>)

    fun add(values: Map<String, String>): AiAdded

    val addedLast: Boolean get() = false

    fun marks(values: Map<String, String>): Set<AiMark> = emptySet()

    fun recorded(marks: Set<AiMark>): String? = null

    val edits: AiEdits? get() = null
}

fun AiTarget.clean(values: Map<String, String>, today: LocalDate? = null, monthFirst: Boolean = false): Map<String, String> {
    val known = fields.associateBy { it.key }
    values.keys.firstOrNull { it !in known }?.let { throw AiRefused("It has a field PokéLife does not know.") }
    val out = mutableMapOf<String, String>()
    for (f in fields) {
        val raw = values[f.key]?.trim().orEmpty()
        if (raw.isEmpty()) {
            if (f.required) throw AiRefused("${f.label} is needed.", f.key)
            continue
        }
        if (raw.length > 10_000) throw AiRefused("${f.label} is too long.", f.key)
        out[f.key] = when (f.kind) {
            AiKind.CHOICE -> f.choices().let { all ->
                AiNames.match(all, raw)
                    ?: throw AiRefused("${f.label} is not on this phone.", f.key)
            }
            AiKind.DATE -> today?.let { AiWords.date(raw, it, f.past, monthFirst)?.toString() } ?: raw
            AiKind.TIME -> today?.let { AiWords.time(raw) } ?: raw
            AiKind.DATETIME -> today?.let { AiWords.dateTime(raw, it, monthFirst) } ?: raw
            else -> raw
        }
    }
    return out
}

internal fun values(of: JsonElement?): Map<String, String?> = (of as? JsonObject ?: throw AiRefused("It does not say what to change."))
    .mapValues { (_, v) -> if (v == JsonNull) null else (v as? JsonPrimitive)?.content ?: throw AiRefused("A value could not be read.") }
