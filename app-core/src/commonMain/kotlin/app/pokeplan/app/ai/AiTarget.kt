package app.pokeplan.app.ai

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

/** How a field is typed and shown. Every value travels as text: DATE `2027-01-04`, TIME `09:30`, DATETIME `2027-01-04T17:00`. */
enum class AiKind { TEXT, NUMBER, DATE, TIME, DATETIME, CHOICE }

/**
 * One thing a new record can hold. [choices] are (value, label) pairs for CHOICE: the screen stores the value, and a file
 * may give either the value or the label (a name of the player's own is matched on the phone, never exported).
 */
data class AiField(
    val key: String,
    val label: String,
    val kind: AiKind = AiKind.TEXT,
    val required: Boolean = false,
    /** The key of a field that must be filled before this one means anything (a time needs a day). */
    val needs: String? = null,
    /** What the prompt for an AI says it takes. Fixed values only: never a name from the player's records. */
    val hint: String = "",
    val choices: () -> List<Pair<String, String>> = { emptyList() },
)

/** What adding made: how to say it, and how to take it back. [undo] is false when the record was changed since. */
data class AiAdded(val title: String, val detail: String = "", val undo: (() -> Boolean)? = null)

/** A change to a record already there: how it reads before the player ticks it. */
data class AiEdit(val title: String, val detail: String)

/**
 * The records of one kind an AI file may also change (REP-236). The export holds codes in place of people's names, and nothing
 * is written until [apply], which the player's tick calls. Both throw [AiRefused] for a record that no longer matches `was`.
 */
interface AiEdits {
    /** The name of the list in the export file. */
    val key: String

    fun export(): JsonArray

    fun propose(item: JsonObject): AiEdit

    fun apply(item: JsonObject): AiChange
}

/** Thrown by [AiTarget.check] and [AiTarget.add] with a line the player can read. */
class AiRefused(val why: String, val field: String? = null) : Exception(why)

/**
 * One kind of record that shared text or an AI file can add (`FEATURES/AI_FORMAT.md`). It only adds. Implementations use
 * the module store's own add function, so rewards and limits are those of a record typed by hand, and they never log a value.
 */
interface AiTarget {
    /** The file's `to`, such as `base.shopping`. */
    val id: String

    /** PLAN, CARE, HEAL, MINT, BASE or LINK. */
    val module: String

    /** The word on the "As" button. */
    val label: String

    /** Money and health: left unticked until the player ticks them. */
    val sensitive: Boolean get() = false

    val fields: List<AiField>

    /** The field a line of shared text fills; null when this kind cannot start from text. */
    val textField: String?

    /** Throws [AiRefused] when [values] cannot be added. Writes nothing. */
    fun check(values: Map<String, String>)

    fun add(values: Map<String, String>): AiAdded

    /** Null for a kind a file can only add to. */
    val edits: AiEdits? get() = null
}

/** Turns [values] into each field's stored form (choice labels become values) and refuses unknown or missing ones. */
fun AiTarget.clean(values: Map<String, String>): Map<String, String> {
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
                (all.firstOrNull { it.first == raw } ?: all.filter { it.second.equals(raw, ignoreCase = true) }.singleOrNull())?.first
                    ?: throw AiRefused("${f.label} is not on this phone.", f.key)
            }
            else -> raw
        }
    }
    return out
}
