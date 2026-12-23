package app.pokeplan.plan

import app.pokeplan.plan.notes.Note
import app.pokeplan.plan.notes.NoteCountdowns
import app.pokeplan.plan.notes.NoteFields
import app.pokeplan.plan.notes.NoteFormat
import app.pokeplan.plan.notes.NoteType
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class NoteTypesTest {
    private val note = Note(
        "n1", "Cloud Practitioner", type = NoteType.CERTIFICATION,
        fields = mapOf(NoteFields.STATUS to "Booked", NoteFields.EXAM to "2027-03-12"),
    )

    @Test
    fun aDateCountsDownOnlyWhenSwitchedOn() {
        assertEquals(emptyList(), NoteCountdowns.of(listOf(note)))
        val on = note.copy(counting = setOf(NoteFields.EXAM, NoteFields.EXPIRES))
        assertEquals(listOf(Countdown("note:n1:exam date", "Cloud Practitioner", LocalDate(2027, 3, 12))), NoteCountdowns.of(listOf(on)))
        assertEquals(emptyList(), NoteCountdowns.of(listOf(on.copy(type = NoteType.PLAIN))))
        assertEquals("n1" to NoteFields.EXAM, NoteCountdowns.target("note:n1:exam date"))
    }

    @Test
    fun aSubscriptionRepeatsAndAnUntitledNoteKeepsItsWordsToItself() {
        val sub = Note("s", body = "secret words", type = NoteType.SUBSCRIPTION, fields = mapOf(NoteFields.RENEWS to "2027-01-05", NoteFields.EVERY to "Year"), counting = setOf(NoteFields.RENEWS))
        assertEquals(listOf(Countdown("note:s:renews on", "Subscription", LocalDate(2027, 1, 5), 12)), NoteCountdowns.of(listOf(sub)))
    }

    @Test
    fun fieldsTravelInTheFile() {
        val read = NoteFormat.read("a.md", NoteFormat.write(note)) as NoteFormat.Read.Ok
        assertEquals(note.fields, read.note.fields)
        assertEquals(NoteType.CERTIFICATION, read.note.type)
        assertEquals(emptySet(), read.note.counting)
    }
}
