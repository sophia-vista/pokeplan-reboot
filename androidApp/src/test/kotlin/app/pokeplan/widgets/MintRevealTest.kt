package app.pokeplan.widgets

import app.pokeplan.AndroidTestBase
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class MintRevealTest : AndroidTestBase() {
    @Test fun theMintWidgetsShowFiguresOnlyForAFewSecondsAfterATap() {
        val now = 1_000_000L
        assertFalse(MintReveal.shown(context, now), "dots until tapped")

        MintReveal.show(context, now)
        assertTrue(MintReveal.shown(context, now + 1))
        assertFalse(MintReveal.shown(context, now + MintReveal.SHOWN_MILLIS), "and dots again afterwards")
        assertFalse(MintReveal.shown(context, now - 3_600_000L), "a clock set back does not keep them on show")
    }
}
