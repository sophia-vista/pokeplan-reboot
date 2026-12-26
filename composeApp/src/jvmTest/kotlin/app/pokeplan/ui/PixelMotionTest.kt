package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PixelMotionTest {
    @Test fun thresholdsStayInRange() {
        for (wipe in listOf(PixelMotion.DISSOLVE, PixelMotion.CIRCLE, PixelMotion.WIPE_BACK)) for (r in 0 until 9) for (c in 0 until 7) {
            val t = PixelMotion.threshold(c, r, 7, 9, wipe)
            assertTrue(t >= 0f && t < 1f, "wipe $wipe at $c,$r gave $t")
        }
    }

    @Test fun everyBlockIsInAtTheEndAndNoneAtTheStart() {
        for (wipe in listOf(PixelMotion.DISSOLVE, PixelMotion.CIRCLE, PixelMotion.WIPE_BACK)) for (r in 0 until 9) for (c in 0 until 7) {
            val t = PixelMotion.threshold(c, r, 7, 9, wipe)
            assertTrue(PixelMotion.shown(t, 1f, false))
            assertFalse(PixelMotion.shown(t, 0f, false))
            assertFalse(PixelMotion.shown(t, 0f, true))
            assertTrue(PixelMotion.shown(t, 1f, true))
        }
    }

    @Test fun enteringAndExitingPagesNeverOverlapOrLeaveAGap() {
        for (wipe in listOf(PixelMotion.DISSOLVE, PixelMotion.CIRCLE, PixelMotion.WIPE_BACK)) for (r in 0 until 9) for (c in 0 until 7) for (step in 0..10) {
            val t = PixelMotion.threshold(c, r, 7, 9, wipe)
            val p = step / 10f
            val enter = PixelMotion.shown(t, p, false)
            val exit = PixelMotion.shown(t, 1f - p, true)
            assertTrue(enter != exit || p == 0f && !enter && exit, "p=$p at $c,$r")
        }
    }

    @Test fun theCircleGrowsFromTheMiddle() {
        val middle = PixelMotion.threshold(3, 4, 7, 9, PixelMotion.CIRCLE)
        val corner = PixelMotion.threshold(0, 0, 7, 9, PixelMotion.CIRCLE)
        assertTrue(middle < corner)
    }

    @Test fun aBackWipeStartsAtTheLeftEdge() {
        assertTrue(PixelMotion.threshold(0, 0, 7, 9, PixelMotion.WIPE_BACK) < PixelMotion.threshold(6, 0, 7, 9, PixelMotion.WIPE_BACK))
    }
}
