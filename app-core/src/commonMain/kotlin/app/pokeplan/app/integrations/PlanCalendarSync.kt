package app.pokeplan.app.integrations

import app.pokeplan.integrations.CalendarSync
import app.pokeplan.integrations.CalendarSyncState
import app.pokeplan.integrations.CalendarWriter
import app.pokeplan.integrations.LocalChange
import app.pokeplan.integrations.ProviderEvent
import app.pokeplan.integrations.ProviderRow
import app.pokeplan.integrations.SourceSnapshot
import app.pokeplan.integrations.SyncOutcome
import app.pokeplan.integrations.TargetCalendar
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.newStoreLock
import app.pokeplan.plan.PlanEvent
import kotlinx.datetime.TimeZone
import app.pokeplan.app.plan.applyEventChanges
import app.pokeplan.app.plan.newEventId

data class SyncReport(val outcome: SyncOutcome, val applied: Int, val before: List<PlanEvent>, val note: String) {
    val changedPlan: Boolean get() = outcome.pulled + outcome.removedHere > 0
}

class PlanCalendarSync(
    private val store: GameStore,
    private val integrations: IntegrationStore,
    private val writer: CalendarWriter,
    private val zone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) {
    private val lock = newStoreLock()
    private var running = false
    private var removeWhenDone = false

    val state: CalendarSyncState get() = integrations.data.calendarSync

    val enabled: Boolean get() = state.enabled && state.calendarId != null

    fun calendars(): List<TargetCalendar> = writer.writableCalendars()

    fun enable(calendar: TargetCalendar): SyncReport? {
        lock.withLock { removeWhenDone = false }
        integrations.changeCalendarSync { s ->
            CalendarSyncState(enabled = true, calendarId = calendar.id, calendarName = calendar.name, links = if (s.calendarId == calendar.id) s.links else emptyList(), importNew = s.importNew)
        }
        return sync()
    }

    fun setImport(on: Boolean) = integrations.changeCalendarSync { it.copy(importNew = on) }

    fun disable(removeFromCalendar: Boolean) {
        integrations.changeCalendarSync { it.copy(enabled = false, lastNote = "") }
        val busy = lock.withLock { running.also { if (it) removeWhenDone = removeFromCalendar } }
        if (removeFromCalendar && !busy) removeLinked()
    }

    private fun removeLinked() {
        val calendar = state.calendarId ?: return
        val refused = state.links.filterNot { writer.delete(it.providerId) }
        val held = if (refused.isEmpty()) emptyMap() else writer.read(calendar, refused.map { it.providerId }.toSet())
        val left = refused.filter { held == null || held[it.providerId]?.deleted == false }
        integrations.changeCalendarSync { it.copy(links = left) }
    }

    fun canEdit(calendarId: Long, providerId: Long): Boolean =
        enabled && state.calendarId == calendarId && state.links.none { it.providerId == providerId }

    fun open(calendarId: Long, providerId: Long): ProviderRow? {
        if (!canEdit(calendarId, providerId)) return null
        return writer.read(calendarId, setOf(providerId))?.get(providerId)?.takeUnless { it.deleted }
    }

    fun saveEvent(calendarId: Long, providerId: Long, event: ProviderEvent): Boolean =
        canEdit(calendarId, providerId) && writer.update(providerId, event)

    fun deleteEvent(calendarId: Long, providerId: Long): Boolean =
        canEdit(calendarId, providerId) && writer.delete(providerId)

    fun saveOccurrence(calendarId: Long, providerId: Long, originalStartMillis: Long, event: ProviderEvent): Boolean =
        canEdit(calendarId, providerId) && writer.saveOccurrence(providerId, originalStartMillis, event)

    fun deleteOccurrence(calendarId: Long, providerId: Long, originalStartMillis: Long): Boolean =
        canEdit(calendarId, providerId) && writer.cancelOccurrence(providerId, originalStartMillis)

    fun sync(): SyncReport? {
        val taken = lock.withLock { if (running) false else { running = true; true } }
        if (!taken) return null
        try {
            val s = state
            if (!s.enabled || s.calendarId == null) return null
            val before = store.data.events
            val outcome = CalendarSync.run(before, s, writer, zone(), store.today, store::newEventId)
            if (outcome == null) {
                integrations.changeCalendarSync { if (it.enabled && it.calendarId == s.calendarId) it.copy(lastNote = "The calendar could not be read") else it }
                return null
            }
            val replace = outcome.changes.filterIsInstance<LocalChange.Replace>().map { it.old to it.new }
            val remove = outcome.changes.filterIsInstance<LocalChange.Remove>().map { it.old }
            val add = outcome.changes.filterIsInstance<LocalChange.Add>().map { it.event }
            val calendarName = s.calendarName
            remove.forEach { integrations.keepAsUnavailable(it.id, SourceSnapshot(it.title, it.day.toString(), calendarName)) }
            val applied = store.applyEventChanges(replace, remove, add)
            val stillHere = store.data.events.map { it.id }.toSet()
            remove.filter { it.id in stillHere }.forEach { integrations.seen(mapOf(it.id to SourceSnapshot(it.title, it.day.toString(), calendarName))) }
            val landed = store.data.events.map { it.id }.toSet()
            val links = outcome.links.filter { l -> l.eventId in landed || add.none { it.id == l.eventId } }
            val note = noteOf(outcome)
            integrations.changeCalendarSync { now ->
                when {
                    now.calendarId != s.calendarId -> now
                    !now.enabled -> now.copy(links = links)
                    else -> now.copy(links = links, lastSyncMillis = store.nowMillis, lastNote = note)
                }
            }
            return SyncReport(outcome, applied, before, note)
        } finally {
            val remove = lock.withLock { running = false; removeWhenDone.also { removeWhenDone = false } }
            if (remove) removeLinked()
        }
    }

    private fun noteOf(o: SyncOutcome): String = when {
        o.failed > 0 -> "${o.failed} could not be written"
        o.quiet -> "Up to date"
        else -> listOfNotNull(
            "sent ${o.pushed + o.created}".takeIf { o.pushed + o.created > 0 },
            "got ${o.pulled}".takeIf { o.pulled > 0 },
            "brought in ${o.imported}".takeIf { o.imported > 0 },
            "linked ${o.matched}".takeIf { o.matched > 0 },
            "removed ${o.removedHere + o.removedInCalendar}".takeIf { o.removedHere + o.removedInCalendar > 0 },
            "${o.unreadable} left as the calendar has it".takeIf { o.unreadable > 0 },
            "${o.waiting} more next time".takeIf { o.waiting > 0 },
        ).joinToString(", ").replaceFirstChar { it.uppercase() }
    }
}
