package app.pokeplan.integrations

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
data class EventEnrichment(
    val key: String,
    val notes: String = "",
    val checklist: List<ChecklistLine> = emptyList(),
    val taskIds: List<String> = emptyList(),
    val records: List<RecordRef> = emptyList(),
    val seen: SourceSnapshot? = null,
    val unavailable: Boolean = false,
) {
    val isEmpty: Boolean get() = notes.isBlank() && checklist.isEmpty() && taskIds.isEmpty() && records.isEmpty()
}

@Serializable
data class ChecklistLine(val id: String, val text: String, val done: Boolean = false)

@Serializable
data class RecordRef(val module: String, val id: String) {
    companion object {
        const val GOAL = "goal"

        const val MEMORY = "memory"

        const val EVENT = "event"

        const val JOURNAL = "journal"

        const val BILL = "bill"

        const val CHORE = "chore"

        const val ACTIVITY = "activity"
    }
}

@Serializable
data class SourceSnapshot(val title: String, val day: String, val calendar: String = "")

object EventKeys {
    private const val DEVICE = "device:"

    fun device(calendarId: Long, providerEventId: Long) = "$DEVICE$calendarId:$providerEventId"

    fun ofDeviceEvent(calendarId: Long, displayId: String): String? =
        displayId.substringBefore('@').toLongOrNull()?.takeIf { calendarId >= 0 }?.let { device(calendarId, it) }

    fun isDevice(key: String) = key.startsWith(DEVICE)

    fun parse(key: String): Pair<Long, Long>? {
        if (!isDevice(key)) return null
        val parts = key.removePrefix(DEVICE).split(':')
        val cal = parts.getOrNull(0)?.toLongOrNull() ?: return null
        val id = parts.getOrNull(1)?.toLongOrNull() ?: return null
        return cal to id
    }
}

object EventSources {
    data class Result(val seen: Map<String, SourceSnapshot>, val missing: Set<String>)

    fun reconcile(
        enrichments: List<EventEnrichment>, loaded: Map<String, SourceSnapshot>, range: ClosedRange<LocalDate>, shown: Set<Long>,
        exists: (calendarId: Long, providerId: Long) -> Boolean?,
    ): Result {
        val seen = loaded.filter { (key, snap) -> enrichments.firstOrNull { it.key == key }?.let { it.seen != snap || it.unavailable } ?: false }
        val missing = enrichments.filter { e ->
            val ids = EventKeys.parse(e.key)
            ids != null && !e.unavailable && e.key !in loaded && ids.first in shown &&
                e.seen?.day?.let { runCatching { LocalDate.parse(it) }.getOrNull() }?.let { it in range } == true &&
                exists(ids.first, ids.second) == false
        }.map { it.key }.toSet()
        return Result(seen, missing)
    }
}
