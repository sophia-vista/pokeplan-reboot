package app.pokeplan.care

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable

/** One step of a routine; [minutes] is set only when the player chose a timer for it. */
@Serializable
data class RoutineStep(val text: String, val minutes: Int? = null) {
    companion object {
        const val MAX_STEPS = 12
        const val MAX_TEXT = 80
        const val MAX_MINUTES = 60
    }
}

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
    /** Steps gone through one by one; none for a plain routine. */
    val steps: List<RoutineStep> = emptyList(),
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
    val tags: Set<String> = emptySet(),
) {
    /** Nothing chosen or written: such a card is not kept. */
    val isEmpty: Boolean get() = mood == null && feelings.isEmpty() && urges.isEmpty() && skills.isEmpty() && note == null && tags.isEmpty()
}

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
)

@Serializable
data class CareSettings(
    val reminders: Boolean = true,
    val urges: List<String> = emptyList(),
    /** A vibration as each breath turns, for a break with eyes closed. */
    val breathVibrate: Boolean = false,
    /** When to remind to check in, once a day; null is off. */
    val checkInAt: LocalTime? = null,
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
