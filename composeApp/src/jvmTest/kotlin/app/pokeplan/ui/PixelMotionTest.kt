package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Rule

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

class PixelMotionLookTest {
    @get:Rule val uiThread = UiThread()
    private fun colours(progress: Float, mode: Int): Set<Int> {
        val scene = ImageComposeScene(width = 360, height = 640, density = Density(1f, 1f)) {
            Box(Modifier.fillMaxSize().background(Color.White)) {
                Box(Modifier.fillMaxSize().pixelDissolve({ progress }, mode)) { Box(Modifier.fillMaxSize().background(Color.Blue)) }
            }
        }
        val bitmap = Bitmap.makeFromImage(scene.render(1_000_000_000L))
        scene.close()
        return (0 until 640 step 5).flatMap { y -> (0 until 360 step 5).map { x -> bitmap.getColor(x, y) } }.toSet()
    }

    @Test
    fun halfWayEachMotionShowsBothPages() {
        for (mode in listOf(PixelMotion.DISSOLVE, PixelMotion.CIRCLE, PixelMotion.WIPE_BACK)) {
            assertTrue(colours(0.5f, mode).containsAll(setOf(0xFFFFFFFF.toInt(), 0xFF0000FF.toInt())), "$mode")
        }
    }
}
