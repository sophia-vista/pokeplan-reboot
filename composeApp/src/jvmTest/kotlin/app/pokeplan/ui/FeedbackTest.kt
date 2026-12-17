package app.pokeplan.ui

import app.pokeplan.app.storage.Clock
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.MemoryStorage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FeedbackTest {
    private val clock = object : Clock { override fun nowMillis() = 1_700_000_000_000L }
    private fun model() = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25) })

    @Test
    fun theNewestLineReplacesTheOldOneAndRepeatsAreSeenAgain() {
        val m = model()
        m.say("Saved.")
        val first = m.feedback!!.serial
        m.say("Saved.")
        assertEquals(FeedbackKind.SAVED, m.feedback!!.kind)
        assertEquals(true, m.feedback!!.serial > first, "the same words again are a new line, so the bar shows them again")
    }

    @Test
    fun anErrorStaysOverASavedLineThatArrivesWithIt() {
        val m = model()
        m.say("That could not be saved.", FeedbackKind.ERROR)
        m.say("Saved.")
        assertEquals("That could not be saved.", m.feedback!!.text)
        m.say("Another problem.", FeedbackKind.ERROR)
        assertEquals("Another problem.", m.feedback!!.text)
    }

    @Test
    fun aLineIsTakenDownOnlyByItsOwnWordsOrSerial() {
        val m = model()
        m.say("One")
        m.dropFeedback("Two")
        assertEquals("One", m.feedback!!.text)
        m.dropFeedback(m.feedback!!.serial + 1)
        assertEquals("One", m.feedback!!.text)
        m.dropFeedback("One")
        assertNull(m.feedback)
    }

    @Test
    fun aSavedLineThatArrivesBehindAClosingWarningShowsWhenItGoes() {
        val m = model()
        m.showFeedback("Check the split.", FeedbackKind.ERROR, sticky = true)
        m.say("Saved.")
        assertEquals("Check the split.", m.feedback!!.text, "the warning is still the line while its form is open")
        m.dropFeedback("Check the split.")
        assertEquals("Saved.", m.feedback!!.text, "the form closed with the save, so its line is not lost")
        assertEquals(FeedbackKind.SAVED, m.feedback!!.kind)
    }

    @Test
    fun aHeldLineIsForgottenWhenSomethingNewShowsFirst() {
        val m = model()
        m.showFeedback("Check the split.", FeedbackKind.ERROR, sticky = true)
        m.say("Saved.")
        m.showFeedback("Another problem.", FeedbackKind.ERROR, sticky = true)
        m.dropFeedback("Another problem.")
        assertNull(m.feedback)
    }

    @Test
    fun aFailedBackgroundWriteIsSaidOnceAndNotOnEveryTick() {
        val m = model()
        app.pokeplan.app.storage.StoreWrites.acknowledge()
        m.tick()
        assertNull(m.feedback, "nothing failed, nothing said")
        app.pokeplan.app.storage.StoreWrites.raiseForTest()
        m.tick()
        assertEquals(SAVE_FAILED_LINE, m.feedback!!.text)
        assertEquals(FeedbackKind.ERROR, m.feedback!!.kind)
        val serial = m.feedback!!.serial
        m.tick()
        assertEquals(serial, m.feedback!!.serial, "a failure already shown is not shown again")
    }
}
