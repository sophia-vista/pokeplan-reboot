package app.pokeplan.integrations.huawei

import app.pokeplan.heal.HealRules
import app.pokeplan.heal.ReadingGroup
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

object HuaweiWalk {
    enum class Scan { NEW, ALL }

    data class Card(val titles: List<String>, val scrolls: Int, val week: Boolean = false, val allDataScrolls: Int = 0, val entries: Int = 0, val pills: List<List<String>> = emptyList(), val menuItems: List<String> = emptyList()) {
        val allData: Boolean get() = allDataScrolls > 0
        val title: String get() = titles.first()
        fun matches(text: String) = HuaweiWalk.canonical(text) in titles.map(HuaweiWalk::canonical)
    }

    const val EXERCISE_SCROLLS = 8
    const val EXERCISE_SCROLLS_ALL = 20

    val CARDS = listOf(
        Card(listOf("Exercise records"), EXERCISE_SCROLLS),
        Card(listOf("Heart"), scrolls = 2, allDataScrolls = 3),
        Card(listOf("Weight"), scrolls = 2, allDataScrolls = 3),
        Card(listOf("Sleep"), scrolls = 2, week = true, allDataScrolls = ALL_DATA_SCROLLS, entries = SLEEP_ENTRIES),
        Card(listOf("Skin temperature"), scrolls = 1, allDataScrolls = ALL_DATA_SCROLLS),
        Card(listOf("Emotional wellbeing"), scrolls = 1, allDataScrolls = 3, pills = listOf(listOf("Emotion", "Emotions"), listOf("Stress"))),
        Card(listOf("SpO₂", "SpO2"), scrolls = 1, allDataScrolls = ALL_DATA_SCROLLS),
        Card(listOf("Cycle Calendar"), scrolls = 1, menuItems = listOf("Period records")),
    )

    const val ALL_DATA_SCROLLS = 14
    const val ALL_DATA_SCROLLS_ALL = 30
    const val ALL_DATA_DAYS = 90

    const val SLEEP_ENTRIES = 14
    const val SLEEP_ENTRIES_ALL = 31

    val STEPS = Card(listOf("Steps"), scrolls = 2, allDataScrolls = ALL_DATA_SCROLLS)
    const val STEPS_ID = "time_strength_layout_middle"

    val MENU_DESCRIPTIONS = listOf("more items", "more", "more options", "more actions", "overflow")
    const val ALL_DATA = "All data"

    fun isMenuButton(description: String) = description.trim().lowercase() in MENU_DESCRIPTIONS

    const val LOOK_ALL_DATA_SCROLLS = 2

    const val LOOK_SCROLLS = 1

    val SKIP = setOf("Health Clovers", "Activity rings")

    const val HOME_SCROLLS = 14

    fun remaining(opened: Set<String>) = CARDS.filter { canonical(it.title) !in opened.map(::canonical) }

    fun cardFor(text: String): Card? {
        val t = canonical(text)
        if (t.isEmpty() || canonical(t) in SKIP.map(::canonical)) return null
        return CARDS.firstOrNull { it.matches(text) } ?: Card(listOf(text.trim()), LOOK_SCROLLS, allDataScrolls = LOOK_ALL_DATA_SCROLLS)
    }

    fun isWanted(card: Card) = CARDS.any { canonical(it.title) == canonical(card.title) }

    fun pageScrolls(card: Card, scan: Scan): Int = when {
        scan == Scan.ALL && canonical(card.title) == canonical("Exercise records") -> EXERCISE_SCROLLS_ALL
        scan == Scan.ALL -> maxOf(card.scrolls, 3)
        else -> card.scrolls
    }

    fun allDataBudget(card: Card, scan: Scan): Int = if (scan == Scan.ALL) maxOf(card.allDataScrolls, ALL_DATA_SCROLLS_ALL) else card.allDataScrolls

    fun entryBudget(card: Card, scan: Scan): Int = if (scan == Scan.ALL && card.entries > 0) maxOf(card.entries, SLEEP_ENTRIES_ALL) else card.entries

    fun allDataIsFarEnough(capture: ScreenCapture, nowMillis: Long, zone: TimeZone): Boolean {
        val oldest = HuaweiRecords.oldestAllDataDay(capture, nowMillis, zone) ?: return false
        return oldest < kotlinx.datetime.Instant.fromEpochMilliseconds(nowMillis).toLocalDateTime(zone).date.minus(ALL_DATA_DAYS, kotlinx.datetime.DateTimeUnit.DAY)
    }

    fun exerciseIsOldEnough(capture: ScreenCapture, nowMillis: Long, zone: TimeZone): Boolean {
        val oldest = HuaweiRecords.oldestExerciseStart(capture, nowMillis, zone) ?: return false
        return oldest < nowMillis - HealRules.IMPORT_FRESH_MILLIS
    }

    fun stopExercise(capture: ScreenCapture, known: Known, scan: Scan, nowMillis: Long, zone: TimeZone): Boolean =
        scan == Scan.NEW && (exerciseIsOldEnough(capture, nowMillis, zone) || exerciseIsKnown(capture, known, nowMillis, zone))

    data class Known(
        val today: LocalDate? = null,
        val newestWorkoutStart: Long? = null,
        val nightDays: Set<LocalDate> = emptySet(),
        val newestDay: Map<ReadingGroup, LocalDate> = emptyMap(),
        val newestWeightDay: LocalDate? = null,
    )

    fun skipCard(card: Card, known: Known): Boolean {
        val today = known.today ?: return false
        val yesterday = today.minus(1, kotlinx.datetime.DateTimeUnit.DAY)
        return when (canonical(card.title)) {
            "Sleep" -> today in known.nightDays
            "Skin temperature" -> known.newestDay[ReadingGroup.SKIN_TEMPERATURE]?.let { it >= yesterday } == true
            "SpO2" -> known.newestDay[ReadingGroup.SPO2]?.let { it >= yesterday } == true
            "Steps" -> known.newestDay[ReadingGroup.STEPS]?.let { it >= yesterday } == true
            "Weight" -> known.newestWeightDay?.let { it >= today } == true
            else -> false
        }
    }

    fun skipCard(card: Card, known: Known, scan: Scan): Boolean = scan == Scan.NEW && skipCard(card, known)

    fun knownDay(card: Card, known: Known): LocalDate? = when (canonical(card.title)) {
        "Skin temperature" -> known.newestDay[ReadingGroup.SKIN_TEMPERATURE]
        "SpO2" -> known.newestDay[ReadingGroup.SPO2]
        "Sleep" -> known.nightDays.maxOrNull()
        "Steps" -> known.newestDay[ReadingGroup.STEPS]?.minus(1, kotlinx.datetime.DateTimeUnit.DAY)
        else -> null
    }

    fun allDataIsKnown(capture: ScreenCapture, knownDay: LocalDate?, nowMillis: Long, zone: TimeZone): Boolean {
        knownDay ?: return false
        val oldest = HuaweiRecords.oldestAllDataDay(capture, nowMillis, zone) ?: return false
        return oldest <= knownDay
    }

    fun stopAllData(capture: ScreenCapture, card: Card, known: Known, scan: Scan, nowMillis: Long, zone: TimeZone): Boolean =
        scan == Scan.NEW && (allDataIsFarEnough(capture, nowMillis, zone) || allDataIsKnown(capture, knownDay(card, known), nowMillis, zone))

    fun exerciseIsKnown(capture: ScreenCapture, known: Known, nowMillis: Long, zone: TimeZone): Boolean {
        val newest = known.newestWorkoutStart ?: return false
        val oldest = HuaweiRecords.oldestExerciseStart(capture, nowMillis, zone) ?: return false
        return oldest <= newest
    }

    fun canonical(text: String): String = text.trim().replace('\u2082', '2').replace('\u00b2', '2').replace('\u2072', '2')
}
