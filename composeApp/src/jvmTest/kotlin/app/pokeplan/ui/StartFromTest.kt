package app.pokeplan.ui

import app.pokeplan.integrations.RecordRef
import app.pokeplan.link.PartialDate
import app.pokeplan.ui.integrations.BILL_EVENT_TITLE
import app.pokeplan.ui.integrations.aboutPrompt
import app.pokeplan.ui.integrations.catchUpTitle
import app.pokeplan.ui.integrations.choreMemoryPreset
import app.pokeplan.ui.integrations.journalMemoryPreset
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StartFromTest {
    @Test fun aMemoryStartedFromAJournalEntryCarriesItsDayAndNothingElse() {
        val p = journalMemoryPreset(LocalDate(2026, 12, 3))
        assertEquals("", p.title, "the entry's text never becomes the memory's title")
        assertEquals(PartialDate(2026, 12, 3), p.date)
        assertTrue(p.personIds.isEmpty()); assertEquals("", p.place)
    }

    @Test fun aMemoryStartedFromAChoreCarriesItsTitleAndADay() {
        val p = choreMemoryPreset("  Paint the fence ", LocalDate(2026, 12, 7))
        assertEquals("Paint the fence", p.title); assertEquals(PartialDate(2026, 12, 7), p.date)
    }

    @Test fun anEventStartedFromABillIsTitledGenericallyAndTheBillNameAndAmountAreNeverInIt() {
        assertEquals("Bill due", BILL_EVENT_TITLE)
    }

    @Test fun theJournalPromptIsTheTitleOfWhatTheEntryIsAbout() {
        assertEquals("About Choir night: ", aboutPrompt(" Choir night "))
    }

    @Test fun theSourceOfALinkIsAnOpaqueRef() {
        val from = RecordRef(RecordRef.BILL, "b1")
        assertEquals("bill", from.module); assertEquals("b1", from.id)
    }

    @Test fun aCatchUpIsTitledWithTheFirstNameOnly() {
        assertEquals("Catch up with Sam", catchUpTitle(" Sam "))
    }
}
