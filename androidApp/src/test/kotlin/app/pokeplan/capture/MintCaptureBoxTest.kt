package app.pokeplan.capture

import app.pokeplan.AndroidTestBase
import app.pokeplan.FakeAndroidKeyStore
import app.pokeplan.data.KeystoreMintKey
import app.pokeplan.mint.CaptureCandidate
import app.pokeplan.mint.CaptureChannel
import app.pokeplan.mint.TxType
import kotlinx.datetime.LocalDate
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class MintCaptureBoxTest : AndroidTestBase() {
    private var seq = 0
    private fun alert(ref: String = "a${seq++}", at: Long = System.currentTimeMillis()) = CaptureCandidate(
        ref = ref, source = "GCASH", channel = CaptureChannel.MESSAGE, type = TxType.EXPENSE, amountMinor = 25_000,
        currency = "PHP", payee = "SM CITY", note = "From GCash", day = LocalDate(2026, 11, 25), atMillis = at,
    )

    private fun box() = File(context.filesDir, "mint-capture.sealed")

    @Test
    fun theBoxIsSealedOnDiskAndTakesEachAlertOnce() {
        assertEquals(1, MintCaptureBox.add(context, listOf(alert("one"))), "it says one is waiting")
        assertTrue(box().isFile)
        val onDisk = box().readText()
        assertTrue(onDisk.startsWith("m1."), "the box is sealed with MINT's own key")
        assertFalse(onDisk.contains("SM CITY"), "no merchant is ever on disk in the clear")
        assertFalse(onDisk.contains("amountMinor"), "no JSON of the record is ever on disk")
        assertEquals(listOf("one"), take().map { it.ref })
        assertTrue(take().isEmpty())
        assertFalse(box().exists())
    }

    @Test
    fun theSameAlertIsHeldOnce() {
        val a = alert("same")
        assertEquals(1, MintCaptureBox.add(context, listOf(a)))
        assertEquals(1, MintCaptureBox.add(context, listOf(a)), "the same alert does not make a second wait")
        assertEquals(listOf("same"), take().map { it.ref })
    }

    @Test
    fun theBoxKeepsTheNewestForty() {
        repeat(45) { i -> MintCaptureBox.add(context, listOf(alert("a$i"))) }
        val held = take()
        assertEquals(40, held.size)
        assertEquals("a44", held.last().ref)
        assertFalse(held.any { it.ref == "a0" }, "the oldest ones go first")
    }

    @Test
    fun anAlertOlderThanAWeekIsNotHeld() {
        MintCaptureBox.add(context, listOf(alert("old", at = System.currentTimeMillis() - 8L * 86_400_000L)))
        assertTrue(take().isEmpty())
    }

    @Test
    fun withoutTheKeyNothingIsWrittenInTheClear() {
        FakeAndroidKeyStore.available = false
        MintCaptureBox.add(context, listOf(alert("nothing")))
        assertFalse(box().exists(), "with no key the box fails closed")
        FakeAndroidKeyStore.available = true
    }

    @After fun keyIsBack() { FakeAndroidKeyStore.available = true }

    private fun take() = MintCaptureBox.waiting(context).also { found -> MintCaptureBox.done(context, found.map { it.ref }.toSet()) }

    private fun captureFiles() = context.filesDir.listFiles().orEmpty().filter { it.name.startsWith("mint-capture") }

    private fun damage() = box().readText().also { box().writeText(it.dropLast(8) + "AAAAAAAA") }

    private fun setAside() = captureFiles().single { it.name != "mint-capture.sealed" }

    @Test
    fun aKeyThatFailsOnceLosesNothing() {
        MintCaptureBox.add(context, listOf(alert("one")))
        val sealed = box().readText()
        FakeAndroidKeyStore.available = false
        assertTrue(take().isEmpty())
        assertEquals(0, MintCaptureBox.add(context, listOf(alert("lost"))), "an alert that cannot be sealed is not kept")
        assertEquals(sealed, box().readText(), "the waiting alerts are untouched")
        FakeAndroidKeyStore.available = true
        assertEquals(listOf("one"), take().map { it.ref })
        assertTrue(captureFiles().isEmpty())
    }

    @Test
    fun aNewAlertSetsABoxThatCannotBeOpenedAsideStillSealed() {
        MintCaptureBox.add(context, listOf(alert("old")))
        val whole = damage()
        assertEquals(1, MintCaptureBox.add(context, listOf(alert("new"))))
        assertTrue(captureFiles().all { it.readText().startsWith("m1.") && "SM CITY" !in it.readText() }, "every copy stays sealed")
        assertEquals(listOf("new"), take().map { it.ref })
        setAside().writeText(whole)
        assertEquals(listOf("old"), take().map { it.ref }, "it comes back once it opens")
        assertTrue(captureFiles().isEmpty())
    }

    @Test
    fun aKeyThatFailsBetweenReadingAndSettlingLosesNothing() {
        MintCaptureBox.add(context, listOf(alert("placed"), alert("unplaced")))
        assertEquals(listOf("placed", "unplaced"), MintCaptureBox.waiting(context).map { it.ref })
        FakeAndroidKeyStore.available = false
        MintCaptureBox.done(context, setOf("placed"))
        FakeAndroidKeyStore.available = true
        assertEquals(listOf("placed", "unplaced"), MintCaptureBox.waiting(context).map { it.ref }, "nothing leaves until it can be sealed again")
        MintCaptureBox.done(context, setOf("placed"))
        assertEquals(listOf("unplaced"), MintCaptureBox.waiting(context).map { it.ref })
        assertTrue(box().readText().startsWith("m1."))
    }

    @Test
    fun anAlertStaysUntilItsRecordIsOnTheDisk() {
        MintCaptureBox.add(context, listOf(alert("one")))
        app.pokeplan.LiveStore.writeFailed = true
        try { MintCaptureBox.doneOnceSaved(context, setOf("one")) } finally { app.pokeplan.LiveStore.writeFailed = false }
        assertEquals(listOf("one"), MintCaptureBox.waiting(context).map { it.ref })
        MintCaptureBox.doneOnceSaved(context, setOf("one"))
        assertTrue(captureFiles().isEmpty())
    }

    @Test
    fun anExpiredAlertLeavesABoxThatStillHoldsANewOne() {
        val both = listOf(alert("old", at = System.currentTimeMillis() - 8L * 86_400_000L), alert("new"))
        val items = Json.encodeToString(ListSerializer(CaptureCandidate.serializer()), both)
        box().writeText(KeystoreMintKey.cipher(create = true).seal("{\"items\":$items}"))
        assertEquals(listOf("new"), MintCaptureBox.waiting(context).map { it.ref })
        assertFalse("\"old\"" in KeystoreMintKey.cipher().open(box().readText())!!, "it is gone from the file too")
    }

    @Test
    fun aWriteThatFailsKeepsTheOldBox() {
        MintCaptureBox.add(context, listOf(alert("one")))
        val sealed = box().readText()
        val inTheWay = File(context.filesDir, "mint-capture.sealed.tmp").apply { mkdirs(); resolve("x").writeText("x") }
        assertEquals(0, MintCaptureBox.add(context, listOf(alert("two"))))
        assertEquals(sealed, box().readText())
        inTheWay.deleteRecursively()
    }

    @Test
    fun aFileThatNeverOpensIsKeptAWeekAndNoLonger() {
        MintCaptureBox.add(context, listOf(alert("old")))
        damage()
        MintCaptureBox.add(context, listOf(alert("new")))
        damage()
        assertTrue(take().isEmpty())
        assertEquals(2, captureFiles().size, "kept to try again")
        captureFiles().forEach { it.setLastModified(System.currentTimeMillis() - 8L * 86_400_000L) }
        MintCaptureBox.add(context, listOf(alert("newest")))
        assertEquals(1, captureFiles().size, "a new alert clears them too, with Mint closed")
        assertEquals(listOf("newest"), take().map { it.ref })
    }

    @Test
    fun erasingRemovesTheBoxAndWhatWasSetAside() {
        for (erase in listOf<() -> Unit>({ MintCaptureBox.clear(context) }, { app.pokeplan.DeviceReset.clear(context) })) {
            MintCaptureBox.add(context, listOf(alert("old")))
            damage()
            MintCaptureBox.add(context, listOf(alert("new")))
            File(context.filesDir, "mint-capture.sealed.tmp").writeText("m1.x")
            assertEquals(3, captureFiles().size)
            erase()
            assertTrue(captureFiles().isEmpty())
        }
    }
}
