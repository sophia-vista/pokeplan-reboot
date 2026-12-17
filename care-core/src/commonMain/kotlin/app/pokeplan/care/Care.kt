package app.pokeplan.care

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable

@Serializable
data class Routine(
    val id: String,
    val title: String,
    val icon: String? = null,
    val time: LocalTime? = null,
    val days: Set<DayOfWeek> = emptySet(),
    val createdOn: LocalDate,
    val completions: Set<LocalDate> = emptySet(),
    val paidOn: LocalDate? = null,
    val archived: Boolean = false,
    val skipped: Set<LocalDate> = emptySet(),
) {
    fun isDueOn(date: LocalDate): Boolean = !archived && date >= createdOn && (days.isEmpty() || date.dayOfWeek in days)

    fun skippedOn(date: LocalDate): Boolean = date in skipped

    fun plannedOn(date: LocalDate): Boolean = isDueOn(date) && date !in skipped

    fun doneOn(date: LocalDate): Boolean = date in completions

    fun paysOn(date: LocalDate): Boolean = date !in completions && date != paidOn

    fun complete(date: LocalDate): Routine = copy(completions = completions + date, skipped = skipped - date)

    fun skip(date: LocalDate): Routine = copy(skipped = skipped + date, completions = completions - date)

    fun unskip(date: LocalDate): Routine = copy(skipped = skipped - date)

    fun paid(date: LocalDate): Routine = copy(paidOn = date)

    fun undo(date: LocalDate): Routine = copy(completions = completions - date)
}

@Serializable
enum class Emotion(val emoji: String, val label: String) {
    JOY("😊", "Joy"),
    CALM("😌", "Calm"),
    SADNESS("😢", "Sadness"),
    FEAR("😟", "Worry"),
    ANGER("😠", "Anger"),
    SHAME("😳", "Shame"),
}

@Serializable
data class DiaryCard(
    val id: String,
    val day: LocalDate,
    val atMillis: Long,
    val feelings: Map<Emotion, Int> = emptyMap(),
    val urges: Map<String, Int> = emptyMap(),
    val skills: Set<String> = emptySet(),
    val note: String? = null,
    val mood: Int? = null,
)

@Serializable
data class CalmBreak(
    val atMillis: Long,
    val day: LocalDate,
    val seconds: Int,
    val paid: Boolean = false,
)

@Serializable
data class SkillPractice(
    val atMillis: Long,
    val day: LocalDate,
    val skillId: String,
    val paid: Boolean = false,
)

@Serializable
data class JournalEntry(
    val id: String,
    val atMillis: Long,
    val day: LocalDate,
    val text: String,
    val promptId: String? = null,
    val tags: Set<String> = emptySet(),
)

@Serializable
data class CareData(
    val routines: List<Routine> = emptyList(),
    val diary: List<DiaryCard> = emptyList(),
    val breaks: List<CalmBreak> = emptyList(),
    val practices: List<SkillPractice> = emptyList(),
    val journal: List<JournalEntry> = emptyList(),
    val journalDraft: String = "",
    val skippedPrompts: Map<LocalDate, Int> = emptyMap(),
    val rhythmWeeks: Set<LocalDate> = emptySet(),
    val settings: CareSettings = CareSettings(),
    val visitorSeed: Int = 0,
    val visitorsDay: LocalDate? = null,
    val visitors: List<Visitor> = emptyList(),
    val dismissed: List<Visitor> = emptyList(),
    val visit: Visit? = null,
    val met: Set<Int> = emptySet(),
    val friends: List<Friend> = emptyList(),
    val reunion: Reunion? = null,
    val reunionDay: LocalDate? = null,
    val reunionSeen: Map<String, LocalDate> = emptyMap(),
    val play: Map<String, PlayRecord> = emptyMap(),
    /** The player's own safety plan (CARE.md 3.2A). Stored with the other state fields, sealed with CARE; it never pays and no rule reads it. */
    val safetyPlan: SafetyPlan? = null,
)

/** A person or service in a safety plan, typed by the player: a name and the number to call. */
@Serializable
data class SafetyContact(val name: String = "", val phone: String = "")

/**
 * The player's written safety plan (Stanley and Brown's Safety Planning Intervention, 2012: warning signs, coping on your own, people and places
 * that take your mind off things, people to ask for help, professionals, making surroundings safer, reasons to keep going).
 * The app writes none of the content and no number is built in.
 */
@Serializable
data class SafetyPlan(
    val warningSigns: String = "",
    val onMyOwn: String = "",
    val distractions: String = "",
    val peopleToAsk: List<SafetyContact> = emptyList(),
    val professionals: List<SafetyContact> = emptyList(),
    val saferSurroundings: String = "",
    val reasons: String = "",
) {
    val isEmpty: Boolean get() = this == SafetyPlan()

    /** Trimmed and capped: each text part [TEXT_MAX] characters, at most [CONTACTS_MAX] contacts per list, a contact needs a name or a number. */
    fun cleaned(): SafetyPlan {
        fun text(s: String) = s.trim().take(TEXT_MAX)
        fun contacts(l: List<SafetyContact>) = l.map { SafetyContact(it.name.trim().take(NAME_MAX), it.phone.trim().take(PHONE_MAX)) }
            .filter { it.name.isNotEmpty() || it.phone.isNotEmpty() }.take(CONTACTS_MAX)
        return SafetyPlan(
            text(warningSigns), text(onMyOwn), text(distractions), contacts(peopleToAsk), contacts(professionals), text(saferSurroundings), text(reasons),
        )
    }

    companion object {
        const val TEXT_MAX = 600
        const val NAME_MAX = 60
        const val PHONE_MAX = 30
        const val CONTACTS_MAX = 5
    }
}

@Serializable
data class CareSettings(
    val reminders: Boolean = true,
    val urges: List<String> = emptyList(),
)

object CareRules {
    const val BREAK_MIN_SECONDS = 60
    const val BREAK_MAX_SECONDS = 120

    const val RHYTHM_DAYS = 4

    /** "Kept a rhythm" moments that pay: one a week, since the rhythm is a weekly milestone (CARE.md 5). */
    const val RHYTHMS_PAID_PER_WEEK = 1

    fun skillPaysOn(data: CareData, skillId: String, date: LocalDate): Boolean =
        data.practices.none { it.day == date && it.skillId == skillId && it.paid }

    fun careDays(data: CareData, weekStart: LocalDate): Set<LocalDate> {
        val week = (0..6).map { weekStart.plus(DatePeriod(days = it)) }.toSet()
        return (data.routines.flatMap { it.completions } + data.breaks.map { it.day } + data.practices.map { it.day }).filter { it in week }.toSet()
    }

    fun rhythmDue(data: CareData, weekStart: LocalDate): Boolean =
        weekStart !in data.rhythmWeeks && careDays(data, weekStart).size >= RHYTHM_DAYS
}
