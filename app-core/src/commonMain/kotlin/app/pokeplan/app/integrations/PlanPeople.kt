package app.pokeplan.app.integrations

import app.pokeplan.integrations.CalendarSyncState
import app.pokeplan.integrations.ChecklistLine
import app.pokeplan.integrations.EventEnrichment
import app.pokeplan.integrations.EventKeys
import app.pokeplan.integrations.Links
import app.pokeplan.integrations.RecordLink
import app.pokeplan.integrations.RecordRef
import app.pokeplan.integrations.SourceSnapshot
import app.pokeplan.kit.Names
import app.pokeplan.app.storage.SavedDocument
import app.pokeplan.app.storage.Storage
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class EventPeople(val eventId: String, val personIds: List<String>)

@Serializable
data class IntegrationData(
    val eventPeople: List<EventPeople> = emptyList(),
    val enrichments: List<EventEnrichment> = emptyList(),
    val links: List<RecordLink> = emptyList(),
    val linkDatesInCalendar: Boolean = true,
    val linkFollowUpsInCalendar: Boolean = true,
    val billsInCalendar: Boolean = false,
    val choresInCalendar: Boolean = true,
    val calendarSync: CalendarSyncState = CalendarSyncState(),
)

class IntegrationStore(storage: Storage) {
    private val document = SavedDocument(storage, IntegrationData.serializer(), json, tidy = { it.foldRecords() }) { IntegrationData() }

    val data: IntegrationData get() = document.value

    fun observe(listener: (IntegrationData) -> Unit): () -> Unit = document.observe(listener)

    fun reload() = document.reload()

    fun peopleOf(eventId: String): List<String> = data.eventPeople.firstOrNull { it.eventId == eventId }?.personIds.orEmpty()

    fun setPeople(eventId: String, personIds: List<String>) {
        val ids = personIds.filter { it.isNotBlank() }.distinct().take(MAX_PEOPLE)
        document.update { d ->
            val others = d.eventPeople.filterNot { it.eventId == eventId }
            d.copy(eventPeople = if (ids.isEmpty()) others else others + EventPeople(eventId, ids))
        }
    }

    fun prune(eventIds: Set<String>, personIds: Set<String>, taskIds: Set<String>? = null, readable: Map<String, (String) -> Boolean> = emptyMap()) {
        val next = prune(data, eventIds, personIds, taskIds, readable)
        if (next != data) document.update { next }
    }

    fun enrichmentOf(key: String): EventEnrichment? = data.enrichmentOf(key)

    private fun edit(key: String, snapshot: SourceSnapshot? = null, change: (EventEnrichment) -> EventEnrichment) = document.update { d ->
        val current = d.enrichmentOf(key) ?: EventEnrichment(key)
        val next = change(current).let { if (snapshot != null) it.copy(seen = snapshot, unavailable = false) else it }
        val others = d.enrichments.filterNot { it.key == key }
        val eventRef = RecordRef(RecordRef.EVENT, key)
        d.copy(enrichments = if (next.isEmpty && d.eventPeople.none { it.eventId == key } && Links.count(d.links, eventRef) == 0) others else others + next)
    }

    fun track(key: String, snapshot: SourceSnapshot) = edit(key, snapshot) { it }

    fun setNotes(key: String, notes: String, snapshot: SourceSnapshot? = null) =
        edit(key, snapshot) { it.copy(notes = notes.take(MAX_NOTES)) }

    fun addLine(key: String, text: String, id: String, snapshot: SourceSnapshot? = null) {
        val clean = Names.tidy(text, MAX_LINE)
        if (clean.isEmpty()) return
        edit(key, snapshot) { if (it.checklist.size >= MAX_LINES) it else it.copy(checklist = it.checklist + ChecklistLine(id, clean)) }
    }

    fun tickLine(key: String, id: String) = edit(key) { e -> e.copy(checklist = e.checklist.map { if (it.id == id) it.copy(done = !it.done) else it }) }

    fun removeLine(key: String, id: String) = edit(key) { e -> e.copy(checklist = e.checklist.filterNot { it.id == id }) }

    fun linkTask(key: String, taskId: String, snapshot: SourceSnapshot? = null) =
        edit(key, snapshot) { if (taskId in it.taskIds || it.taskIds.size >= MAX_LINKS) it else it.copy(taskIds = it.taskIds + taskId) }

    fun unlinkTask(key: String, taskId: String) = edit(key) { it.copy(taskIds = it.taskIds - taskId) }

    fun linkRecord(key: String, ref: RecordRef, snapshot: SourceSnapshot? = null) = linkRecords(RecordRef(RecordRef.EVENT, key), ref, snapshot)

    fun unlinkRecord(key: String, ref: RecordRef) = unlinkRecords(RecordRef(RecordRef.EVENT, key), ref)

    fun linksOf(ref: RecordRef): List<RecordRef> = Links.of(data.links, ref)

    fun linkRecords(x: RecordRef, y: RecordRef, snapshot: SourceSnapshot? = null): Boolean {
        if (!Links.canLink(data.links, x, y)) return false
        document.update { d -> d.copy(links = Links.add(d.links, x, y)) }
        if (snapshot != null) listOf(x, y).firstOrNull { it.module == RecordRef.EVENT }?.let { edit(it.id, snapshot) { e -> e } }
        return true
    }

    fun unlinkRecords(x: RecordRef, y: RecordRef) = document.update { d -> d.copy(links = Links.remove(d.links, x, y)) }

    fun memoriesOf(key: String): List<String> = Links.idsOf(data.links, RecordRef(RecordRef.EVENT, key), RecordRef.MEMORY)

    fun eventsOfMemory(memoryId: String): List<String> = Links.idsOf(data.links, RecordRef(RecordRef.MEMORY, memoryId), RecordRef.EVENT)

    fun linkMemory(key: String, memoryId: String, snapshot: SourceSnapshot? = null) = linkRecord(key, RecordRef(RecordRef.MEMORY, memoryId), snapshot)

    fun unlinkMemory(key: String, memoryId: String) = unlinkRecord(key, RecordRef(RecordRef.MEMORY, memoryId))

    fun seen(updates: Map<String, SourceSnapshot>) {
        if (updates.isEmpty()) return
        document.update { d ->
            d.copy(enrichments = d.enrichments.map { e -> updates[e.key]?.let { e.copy(seen = it, unavailable = false) } ?: e })
        }
    }

    fun markUnavailable(keys: Set<String>) {
        if (keys.isEmpty()) return
        document.update { d -> d.copy(enrichments = d.enrichments.map { if (it.key in keys) it.copy(unavailable = true) else it }) }
    }

    fun keepAsUnavailable(key: String, snapshot: SourceSnapshot) {
        val e = data.enrichmentOf(key) ?: return
        if (e.isEmpty && peopleOf(key).isEmpty()) return
        document.update { d -> d.copy(enrichments = d.enrichments.map { if (it.key == key) it.copy(seen = snapshot, unavailable = true) else it }) }
    }

    fun kept(): List<EventEnrichment> = data.enrichments.filter { it.unavailable }.sortedByDescending { it.seen?.day.orEmpty() }

    fun discard(key: String) = document.update { d ->
        d.copy(
            enrichments = d.enrichments.filterNot { it.key == key }, eventPeople = d.eventPeople.filterNot { it.eventId == key },
            links = Links.removeAll(d.links, RecordRef(RecordRef.EVENT, key)),
        )
    }

    fun setLinkDates(on: Boolean) = document.update { it.copy(linkDatesInCalendar = on) }

    fun setLinkFollowUps(on: Boolean) = document.update { it.copy(linkFollowUpsInCalendar = on) }

    fun setBillsInCalendar(on: Boolean) = document.update { it.copy(billsInCalendar = on) }

    fun setChoresInCalendar(on: Boolean) = document.update { it.copy(choresInCalendar = on) }

    fun setCalendarSync(state: CalendarSyncState) = document.update { it.copy(calendarSync = state) }

    fun changeCalendarSync(change: (CalendarSyncState) -> CalendarSyncState) = document.update { it.copy(calendarSync = change(it.calendarSync)) }

    fun syncedProviderIds(): Set<Long> = data.calendarSync.links.map { it.providerId }.toSet()

    fun resetAll() = document.update { IntegrationData() }

    companion object {
        const val MAX_PEOPLE = 12
        const val MAX_LINKS = 12
        const val MAX_LINES = 30
        const val MAX_LINE = 200
        const val MAX_NOTES = 4_000

        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

        fun prune(d: IntegrationData, eventIds: Set<String>, personIds: Set<String>, taskIds: Set<String>? = null, readable: Map<String, (String) -> Boolean> = emptyMap()): IntegrationData {
            val live = { key: String -> key in eventIds || EventKeys.isDevice(key) || d.enrichmentOf(key)?.unavailable == true }
            val kept = d.eventPeople.mapNotNull { link ->
                if (!live(link.eventId)) null
                else link.personIds.filter { it in personIds }.takeIf { it.isNotEmpty() }?.let { link.copy(personIds = it) }
            }
            val notes = d.enrichments.mapNotNull { e ->
                if (!live(e.key)) null
                else if (taskIds == null) e
                else e.copy(taskIds = e.taskIds.filter { it in taskIds }).takeIf { !it.isEmpty || it.unavailable }
            }
            val links = Links.prune(d.links, readable + (RecordRef.EVENT to live))
            return if (kept == d.eventPeople && notes == d.enrichments && links == d.links) d else d.copy(eventPeople = kept, enrichments = notes, links = links)
        }
    }
}

fun IntegrationData.enrichmentOf(key: String): EventEnrichment? = enrichments.firstOrNull { it.key == key }

internal fun IntegrationData.foldRecords(): IntegrationData {
    if (enrichments.none { it.records.isNotEmpty() }) return this
    var next = links
    enrichments.forEach { e -> e.records.forEach { r -> next = Links.add(next, RecordRef(RecordRef.EVENT, e.key), r) } }
    return copy(enrichments = enrichments.map { if (it.records.isEmpty()) it else it.copy(records = emptyList()) }, links = next)
}

fun IntegrationData.linksOf(ref: RecordRef): List<RecordRef> = Links.of(links, ref)
