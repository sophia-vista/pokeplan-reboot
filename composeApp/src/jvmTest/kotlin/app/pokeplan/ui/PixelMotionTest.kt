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

class PixelMotionLookTest {
    /** A still of each mode half-way, so the look can be checked by eye: build/screenshots/pixel-motion-*.png. */
    @Test fun halfWayStills() {
        for ((name, mode) in listOf("dissolve" to PixelMotion.DISSOLVE, "circle" to PixelMotion.CIRCLE, "wipe-back" to PixelMotion.WIPE_BACK)) {
            val scene = androidx.compose.ui.ImageComposeScene(width = 360, height = 640, density = androidx.compose.ui.unit.Density(1f, 1f)) {
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFFF4F1EA))) {
                    androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().pixelDissolve({ 0.5f }, mode)) {
                        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFF2E5AA8)))
                    }
                }
            }
            val bytes = scene.render(1_000_000_000L).encodeToData(org.jetbrains.skia.EncodedImageFormat.PNG)!!.bytes
            java.io.File("build/screenshots/pixel-motion-$name.png").apply { parentFile.mkdirs() }.writeBytes(bytes)
            scene.close()
        }
    }
}
