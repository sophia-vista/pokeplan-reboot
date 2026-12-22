package app.pokeplan.data

import app.pokeplan.app.GameStore
import app.pokeplan.app.notes.NotesStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.storage.Storage
import app.pokeplan.app.storage.Clock
import app.pokeplan.plan.notes.Note
import javax.crypto.spec.SecretKeySpec
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.TimeZone

class NotesSealingTest {
    private val clock = object : Clock { override fun nowMillis() = 1_793_000_000_000L }
    private var day = "2026-12-22"

    private class Document(private val live: LiveDocuments) : Storage {
        override fun load(): String? = live.read("notes")
        override fun save(text: String) = live.write("notes", text, 1)
        override fun keepAside(text: String) = live.keepAside("notes", text, 1)
    }

    private fun cipher(seed: Int) = AesGcmCipher(SecretKeySpec(ByteArray(32) { (it * 3 + seed).toByte() }, "AES"), "pokelife-notes")
    private fun live(seed: Int?) = JvmDatabase.open().also { s -> seed?.let { s.notesCipher = cipher(it) }; s.live.activate(null, null, 1) }
    private fun game() = GameStore(MemoryStorage(), clock, TimeZone.UTC, Random(7)).also { it.start("Tester", 25) }
    private fun notes(s: DataStore, game: GameStore) = NotesStore(Document(s.live), game, { clock.nowMillis() }, { day })
    private val secret = "my very private reviewer words"

    @Test
    fun nothingOfANoteIsStoredOrBackedUpInClear() {
        val s = live(1)
        notes(s, game()).write(Note("n1", "Secret title", secret))
        val snapshot = s.live.snapshot().getValue("notes")
        assertTrue(RowCipher.isSealed(snapshot))
        assertFalse(secret in snapshot || "Secret title" in snapshot)
        assertEquals(secret, notes(s, game()).note("n1")?.body)
    }

    @Test
    fun withoutItsKeyNothingIsReadOrWritten() {
        val s = live(null)
        assertFailsWith<NotesLockedException> { s.live.write("notes", "{}", 1) }
        val other = live(1)
        notes(other, game()).write(Note("n1", body = secret))
        val sealed = other.live.snapshot()
        val here = live(2)
        notes(here, game()).write(Note("mine", body = "kept"))
        assertTrue("notes" in here.live.replaceAll(sealed, 2))
        assertEquals("kept", notes(here, game()).note("mine")?.body)
    }

    @Test
    fun aNotePaysOnceAQuizOnceADayAndImportsNever() {
        val store = notes(live(1), game())
        assertTrue(store.write(Note("a", body = "short")).isEmpty())
        assertTrue(store.write(Note("a", body = "short and now long enough")).isNotEmpty())
        assertTrue(store.write(Note("b", body = "another long note, same day here")).isNotEmpty(), "each note pays, with no daily limit")
        assertTrue(store.quizFinished("a", 4).isEmpty())
        assertTrue(store.quizFinished("a", 5).isNotEmpty())
        assertTrue(store.quizFinished("a", 9).isEmpty())
        assertTrue(store.quizFinished("b", 5).isNotEmpty(), "each quiz pays on its own")
        day = "2026-12-23"
        assertTrue(store.quizFinished("a", 5).isNotEmpty(), "a quiz pays again the next day")
        store.import(Note("", body = "an imported note with plenty of words in it"), replace = false)
        assertTrue(store.write(Note("a", body = "short and now long enough, with a great many more words")).isEmpty(), "one note never pays twice")
        store.write(Note("a", body = ""))
        assertTrue(store.write(Note("a", body = "emptied and then written all over again")).isEmpty())
    }

    @Test
    fun aTypeIsKeptThroughAnEditAndAReplace() {
        val store = notes(live(1), game())
        store.write(Note("a", body = "Router and meter numbers"))
        store.setType("a", app.pokeplan.plan.notes.NoteType.REFERENCE)
        store.write(store.note("a")!!.copy(body = "Router, meter, breaker"))
        store.import(Note("a", body = "New text"), replace = true)
        assertEquals(app.pokeplan.plan.notes.NoteType.REFERENCE, store.note("a")?.shownType)
    }
}
