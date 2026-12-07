package app.pokeplan.app.integrations

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.integrations.EventEnrichment
import app.pokeplan.integrations.EventKeys
import app.pokeplan.integrations.LinkDirectory
import app.pokeplan.integrations.LinkEntry
import app.pokeplan.integrations.LinkSource
import app.pokeplan.integrations.Links
import app.pokeplan.integrations.RecordLabel
import app.pokeplan.integrations.RecordRef
import app.pokeplan.integrations.SourceSnapshot
import kotlinx.datetime.LocalDate
import kotlinx.serialization.encodeToString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The two-way link list (REP-121): one pair is one link from either end, bounded, never to itself, and pruning never trusts a locked module. */
class RecordLinksTest {
    private val memory = RecordRef(RecordRef.MEMORY, "m1")
    private val journal = RecordRef(RecordRef.JOURNAL, "j1")
    private val bill = RecordRef(RecordRef.BILL, "b1")
    private val chore = RecordRef(RecordRef.CHORE, "c1")
    private val event = RecordRef(RecordRef.EVENT, "series-1")

    @Test fun aPairIsOneLinkFromEitherEndAndNeverToItselfOrTwice() {
        val store = IntegrationStore(MemoryStorage())
        assertTrue(store.linkRecords(memory, journal))
        assertFalse(store.linkRecords(journal, memory), "the same pair the other way round is the same link")
        assertFalse(store.linkRecords(memory, memory))
        assertFalse(store.linkRecords(memory, RecordRef(RecordRef.JOURNAL, " ")))
        assertEquals(1, store.data.links.size)
        assertEquals(listOf(journal), store.linksOf(memory)); assertEquals(listOf(memory), store.linksOf(journal))
        store.unlinkRecords(journal, memory)
        assertTrue(store.data.links.isEmpty())
    }

    @Test fun eachRecordHoldsAtMostTwelveLinksAndTheOthersAreUnaffected() {
        val store = IntegrationStore(MemoryStorage())
        (1..30).forEach { store.linkRecords(bill, RecordRef(RecordRef.MEMORY, "m$it")) }
        assertEquals(Links.MAX, store.linksOf(bill).size)
        assertTrue(store.linkRecords(chore, RecordRef(RecordRef.MEMORY, "m30")), "a record at its limit does not block others")
    }

    @Test fun anEventsMemoriesAndGoalsMoveIntoTheListOnFirstReadAndTheRestOfItsAdditionsStay() {
        val storage = MemoryStorage()
        val old = IntegrationData(
            eventPeople = listOf(EventPeople("series-1", listOf("p1"))),
            enrichments = listOf(
                EventEnrichment("series-1", notes = "Bring cake", taskIds = listOf("t1"), records = listOf(RecordRef(RecordRef.MEMORY, "m1"), RecordRef(RecordRef.GOAL, "g1"))),
                EventEnrichment(EventKeys.device(3, 42), records = listOf(RecordRef(RecordRef.MEMORY, "m1")), seen = SourceSnapshot("Choir", "2026-11-28")),
            ),
        )
        storage.save(IntegrationStore.json.encodeToString(IntegrationData.serializer(), old))
        val store = IntegrationStore(storage)
        assertEquals(listOf("m1"), store.memoriesOf("series-1"))
        assertEquals(setOf("series-1", EventKeys.device(3, 42)), store.eventsOfMemory("m1").toSet())
        assertEquals(listOf(RecordRef(RecordRef.GOAL, "g1")), store.linksOf(event).filter { it.module == RecordRef.GOAL })
        val e = store.enrichmentOf("series-1")!!
        assertEquals("Bring cake", e.notes); assertEquals(listOf("t1"), e.taskIds); assertTrue(e.records.isEmpty())
        assertEquals(listOf("p1"), store.peopleOf("series-1"))
        assertEquals("Choir", store.enrichmentOf(EventKeys.device(3, 42))!!.seen!!.title, "a phone event keeps what it looked like")
    }

    @Test fun aLockedOrOpeningModuleIsNeverPrunedAgainstButAnOpenOneDropsWhatIsGone() {
        val store = IntegrationStore(MemoryStorage())
        store.linkRecords(memory, journal); store.linkRecords(memory, bill); store.linkRecords(event, chore)
        // CARE and MINT are locked (left out of the readable map): their links stay although the module "reads as empty".
        store.prune(setOf("series-1"), emptySet(), readable = mapOf(RecordRef.MEMORY to { id: String -> id == "m1" }, RecordRef.CHORE to { _: String -> false }))
        assertEquals(setOf(journal, bill), store.linksOf(memory).toSet(), "links into locked modules are kept")
        assertTrue(store.linksOf(chore).isEmpty(), "a chore that is gone from an open BASE drops its link")
        // A deleted memory in an open LINK drops its links; a deleted PLAN event drops its own.
        store.prune(setOf("series-1"), emptySet(), readable = mapOf(RecordRef.MEMORY to { _: String -> false }))
        assertTrue(store.data.links.isEmpty())
    }

    @Test fun aPhoneCalendarEventIsNeverPrunedWhateverPlanHolds() {
        val store = IntegrationStore(MemoryStorage())
        val phone = RecordRef(RecordRef.EVENT, EventKeys.device(3, 42))
        store.linkRecords(phone, memory)
        store.prune(emptySet(), emptySet(), readable = mapOf(RecordRef.MEMORY to { _: String -> true }))
        assertEquals(listOf(memory), store.linksOf(phone))
    }

    @Test fun discardingAnEventTakesItsLinksButNotTheOtherRecords() {
        val store = IntegrationStore(MemoryStorage())
        store.linkRecords(event, memory); store.linkRecords(memory, journal)
        store.discard("series-1")
        assertNull(store.data.links.firstOrNull { event in it })
        assertEquals(listOf(journal), store.linksOf(memory))
    }

    @Test fun linkingNeverPaysOrWritesAnythingButIds() {
        val store = IntegrationStore(MemoryStorage())
        store.linkRecords(memory, journal); store.linkRecords(bill, event)
        val text = IntegrationStore.json.encodeToString(IntegrationData.serializer(), store.data)
        // Only module names and opaque ids are in the document: no title, amount, note or journal text can be.
        assertTrue(text.contains("\"j1\"") && text.contains("\"b1\""))
        assertFalse(text.contains("amount", ignoreCase = true) || text.contains("minor", ignoreCase = true))
    }

    @Test fun anArchivedRecordKeepsItsLinksIsNotOfferedAndReadsAsArchived() {
        val store = IntegrationStore(MemoryStorage())
        store.linkRecords(memory, bill)
        val dir = LinkDirectory(mapOf(
            RecordRef.BILL to LinkSource({ true }, { listOf(LinkEntry("b1", "Internet", LocalDate(2026, 12, 20), archived = true), LinkEntry("b2", "Water")) }),
            RecordRef.MEMORY to LinkSource({ true }, { listOf(LinkEntry("m1", "Dinner")) }),
        ))
        store.prune(emptySet(), emptySet(), readable = dir.live())
        assertEquals(listOf(bill), store.linksOf(memory), "archiving a bill must not delete its links")
        assertEquals(RecordLabel.Found("Internet (archived)", LocalDate(2026, 12, 20)), dir.label(bill))
        assertEquals(listOf("Water"), dir.candidates(RecordRef.BILL).map { it.label }, "an archived record is not offered to link to")
    }

    @Test fun theDirectoryReadsAnUnreadableModuleAsUnavailableAndAMissingRecordAsMissing() {
        var careOpen = false
        val dir = LinkDirectory(mapOf(
            RecordRef.JOURNAL to LinkSource({ careOpen }, { listOf(LinkEntry("j1", "Journal entry", LocalDate(2026, 12, 3))) }),
            RecordRef.BILL to LinkSource({ true }, { listOf(LinkEntry("b1", "Internet", LocalDate(2026, 12, 20))) }),
        ))
        assertEquals(RecordLabel.Unavailable("a CARE entry"), dir.label(journal), "locked CARE shows only a generic name")
        assertEquals(RecordLabel.Found("Internet", LocalDate(2026, 12, 20)), dir.label(bill))
        assertEquals(RecordLabel.Missing, dir.label(RecordRef(RecordRef.BILL, "gone")))
        assertEquals(RecordLabel.Unavailable("a record"), dir.label(RecordRef("nope", "x")))
        assertTrue(dir.candidates(RecordRef.JOURNAL).isEmpty(), "nothing is offered from a locked module")
        assertEquals(setOf(RecordRef.BILL), dir.live().keys, "only readable modules are pruned against")
        careOpen = true
        assertEquals(RecordLabel.Found("Journal entry", LocalDate(2026, 12, 3)), dir.label(journal))
        assertEquals(listOf("Internet"), dir.candidates(RecordRef.BILL, "int").map { it.label })
    }

    @Test fun anActivityLinkReadsAsActivityWhenHealIsOpenAndAsAGenericNameWhenItIsNot() {
        val activity = RecordRef(RecordRef.ACTIVITY, "a1")
        var healOpen = false
        val dir = LinkDirectory(mapOf(RecordRef.ACTIVITY to LinkSource({ healOpen }, { listOf(LinkEntry("a1", "Activity", LocalDate(2026, 12, 5))) })))
        assertEquals(RecordLabel.Unavailable("a HEAL record"), dir.label(activity))
        healOpen = true
        assertEquals(RecordLabel.Found("Activity", LocalDate(2026, 12, 5)), dir.label(activity), "the label is never the type, length, distance or note")
        val store = IntegrationStore(MemoryStorage())
        assertTrue(store.linkRecords(memory, activity))
        assertEquals(listOf(activity), store.linksOf(memory))
        assertEquals(listOf(memory), store.linksOf(activity))
    }
}
