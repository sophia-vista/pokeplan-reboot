package app.pokeplan.plan

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable

@Serializable
data class TrackedState(val id: String, val word: String, val color: Long)

data class DayState(val state: TrackedState?, val clash: Boolean = false)

@Serializable
data class Tracker(
    val id: String,
    val name: String,
    val states: List<TrackedState>,
    val since: LocalDate,
    val pattern: Map<Int, String> = emptyMap(),
    val words: Map<String, String> = emptyMap(),
    val set: Map<LocalDate, String> = emptyMap(),
    val kept: Map<LocalDate, String> = emptyMap(),
    val placed: Map<LocalDate, String> = emptyMap(),
) {
    init {
        require(name.isNotBlank()) { "a tracker needs a name" }
    }

    companion object {
        val COLORS: List<Long> = listOf(0xFF0F766EL, 0xFFB45309L, 0xFF6D3FD9L, 0xFF1D4ED8L, 0xFFB91C1CL, 0xFF15803DL, 0xFFBE185DL, 0xFF475569L)
    }

    private fun named(id: String?) = states.firstOrNull { it.id == id }

    fun on(day: LocalDate, titles: List<String> = emptyList()): DayState {
        (set[day] ?: kept[day])?.let { return DayState(named(it)) }
        if (day < since) return DayState(null)
        val found = words.filter { (word, state) -> named(state) != null && titles.any { it.contains(word, ignoreCase = true) } }.values.toSet()
        if (found.size > 1) return DayState(null, clash = true)
        return DayState(named(found.singleOrNull() ?: placed[day]?.takeIf { named(it) != null } ?: pattern[day.dayOfWeek.isoDayNumber]))
    }

    fun setDays(from: LocalDate, to: LocalDate, state: String?): Tracker {
        val days = generateSequence(from) { it.plus(1, DateTimeUnit.DAY) }.takeWhile { it <= to }.toList()
        return if (state == null) copy(set = set - days.toSet(), kept = kept - days.toSet())
        else copy(set = set + days.associateWith { state })
    }

    fun changedTo(next: Tracker, today: LocalDate, titles: Map<LocalDate, List<String>>): Tracker {
        val base = next.copy(since = since, set = set, kept = kept, placed = placed)
        if (next.pattern == pattern && next.words == words) return base
        val past = generateSequence(since) { it.plus(1, DateTimeUnit.DAY) }.takeWhile { it < today }
            .filter { it !in set && it !in kept }
            .associateWith { on(it, titles[it].orEmpty()).state?.id.orEmpty() }
        return base.copy(kept = kept + past)
    }

    fun counts(days: List<LocalDate>, titles: Map<LocalDate, List<String>> = emptyMap()): List<Pair<TrackedState, Int>> {
        val found = days.mapNotNull { on(it, titles[it].orEmpty()).state?.id }
        return states.map { s -> s to found.count { it == s.id } }.filter { it.second > 0 }.sortedByDescending { it.second }
    }
}
