package app.pokeplan.app.ai

import app.pokeplan.app.GameStore
import app.pokeplan.app.link.LinkStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.link.FollowUpStatus
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LinkTargetsTest {

    private fun link(): LinkStore {
        val clock = FakeClock(LocalDateTime(2026, 11, 7, 18, 0).toInstant(TimeZone.UTC).toEpochMilliseconds())
        val game = GameStore(MemoryStorage(), clock, TimeZone.UTC, Random(7))
        game.start("Sophia", 25)
        return LinkStore(MemoryStorage(), clock, game, TimeZone.UTC, rng = Random(3))
    }

    private fun LinkStore.target(id: String) = linkTargets { this }.single { it.id == id }

    @Test
    fun aMemoryIsAddedUndoneAndNotAddedTwice() {
        val s = link()
        val ana = assertNotNull(s.addPerson("Ana").record)
        val t = s.target("link.memory")
        val values = mapOf("title" to "Lunch", "text" to "Ramen", "date" to "2026-11-01", "person" to "Ana")
        val added = t.add(values)
        assertEquals(listOf(ana.id), s.data.memories.single().personIds)
        assertFailsWith<AiRefused> { t.add(values) }
        assertTrue(assertNotNull(added.undo)())
        assertTrue(s.data.memories.isEmpty())
    }

    @Test
    fun aDateIsAddedUndoneAndRefusesABadDay() {
        val s = link()
        val t = s.target("link.date")
        assertFailsWith<AiRefused> { t.check(mapOf("title" to "Recital", "date" to "2026-02-30")) }
        val added = t.add(mapOf("title" to "Recital", "date" to "2027-01-04"))
        assertEquals(4, s.data.dates.single().day)
        assertTrue(assertNotNull(added.undo)())
        assertTrue(s.data.dates.isEmpty())
    }

    @Test
    fun aFollowUpIsAddedUndoneAndRefusesAnUnknownPerson() {
        val s = link()
        val t = s.target("link.followup")
        assertFailsWith<AiRefused> { t.add(mapOf("title" to "Call back", "person" to "Nobody")) }
        assertTrue(s.data.followUps.isEmpty())
        val added = t.add(mapOf("title" to "Call back", "day" to "2026-11-10"))
        assertEquals(1, s.data.followUps.size)
        assertTrue(assertNotNull(added.undo)())
        assertTrue(s.data.followUps.isEmpty())
    }

    @Test
    fun aToDoIsExportedWithCodesChangedOnlyByApplyAndUndone() {
        val s = link()
        val ana = assertNotNull(s.addPerson("Ana Reyes").record)
        val f = assertNotNull(s.addFollowUp("Send Ana the photos", ana.id, null).record)
        val edits = assertNotNull(s.target("link.followup").edits)
        val exported = edits.export().toString()
        assertTrue("Ana" !in exported && "Reyes" !in exported)
        assertTrue("Send {${ana.id}} the photos" in exported)

        fun item(was: String, fields: String) =
            Json.parseToJsonElement("""{"op":"update","to":"link.followup","id":"${f.id}","was":$was,"fields":$fields}""") as JsonObject

        val move = item("""{"day":null}""", """{"day":"2026-11-13"}""")
        edits.propose(move)
        assertEquals(f, s.data.followUps.single())
        val changed = edits.apply(move)
        assertEquals(13, s.data.followUps.single().due?.dayOfMonth)
        // The same file again no longer matches what was exported.
        assertFailsWith<AiRefused> { edits.apply(move) }
        assertTrue(assertNotNull(changed.undo)())
        assertEquals(null, s.data.followUps.single().due)

        val renamed = item("""{"title":"Send {${ana.id}} the photos"}""", """{"title":"Print photos for {${ana.id}}","done":true}""")
        edits.apply(renamed)
        assertEquals("Print photos for Ana", s.data.followUps.single().title)
        assertEquals(FollowUpStatus.COMPLETED, s.data.followUps.single().status)
        assertFailsWith<AiRefused> { edits.apply(renamed) }
    }
}
