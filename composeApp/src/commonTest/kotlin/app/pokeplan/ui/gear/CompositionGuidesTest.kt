package app.pokeplan.ui.gear

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GEAR 5.24: the guide catalogue and the camera maths that do not need a camera. */
class CompositionGuidesTest {
    private val aspects = listOf(0.75f, 0.5625f, 1f, 1.3333f, 1.7778f)
    private val slack = 0.0015f

    private fun inside(v: Float) = v >= -slack && v <= 1f + slack

    /** A guide's numbers to four places, so 1 - (1 - x) matches x despite float rounding. */
    private fun snap(guides: List<Guide>): List<String> = guides.map { g ->
        fun f(v: Float) = (kotlin.math.round(v * 10_000f) / 10_000f).toString()
        when (g) {
            is Guide.Line -> "L ${f(g.x1)} ${f(g.y1)} ${f(g.x2)} ${f(g.y2)} ${g.faint}"
            is Guide.Ring -> "R ${f(g.cx)} ${f(g.cy)} ${f(g.r)}"
            is Guide.Box -> "B ${f(g.left)} ${f(g.top)} ${f(g.right)} ${f(g.bottom)}"
            is Guide.Shade -> "S ${f(g.left)} ${f(g.top)} ${f(g.right)} ${f(g.bottom)}"
            is Guide.Curve -> "C " + g.points.joinToString(" ") { (x, y) -> "${f(x)},${f(y)}" }
            is Guide.Mark -> "M ${f(g.cx)} ${f(g.cy)}"
            is Guide.Label -> "T ${f(g.x)} ${f(g.y)} ${g.text}"
        }
    }

    @Test
    fun theCatalogueHasTwentyGuidesWithUniqueIds() {
        val all = CompositionGuides.all
        assertEquals(20, all.size)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(7, all.count { it.group == GuideGroup.GRIDS })
        assertEquals(6, all.count { it.group == GuideGroup.POINTS })
        assertEquals(7, all.count { it.group == GuideGroup.LINES })
        assertTrue(all.all { it.name.isNotBlank() && it.tip.isNotBlank() && it.description.isNotBlank() && it.orientations >= 1 })
        all.forEach { assertEquals(it, CompositionGuides.byId(it.id)) }
        assertNull(CompositionGuides.byId("nope"))
    }

    @Test
    fun everyShapeOfEveryGuideInEveryOrientationStaysInsideTheFrame() {
        CompositionGuides.all.forEach { t ->
            for (o in 0 until t.orientations) for (a in aspects) {
                val guides = t.guides(o, a)
                assertTrue(guides.isNotEmpty(), "${t.id} draws something")
                guides.forEach { g ->
                    val ok = when (g) {
                        is Guide.Line -> inside(g.x1) && inside(g.x2) && inside(g.y1) && inside(g.y2)
                        is Guide.Ring -> inside(g.cx) && inside(g.cy) && g.r > 0f && g.r < 0.5f
                        is Guide.Box -> inside(g.left) && inside(g.right) && inside(g.top) && inside(g.bottom) && g.left < g.right && g.top < g.bottom
                        is Guide.Shade -> inside(g.left) && inside(g.right) && inside(g.top) && inside(g.bottom) && g.left < g.right && g.top < g.bottom
                        is Guide.Curve -> g.points.size > 2 && g.points.all { (x, y) -> inside(x) && inside(y) }
                        is Guide.Mark -> inside(g.cx) && inside(g.cy)
                        is Guide.Label -> inside(g.x) && inside(g.y) && g.text.isNotBlank()
                    }
                    assertTrue(ok, "${t.id} orientation $o aspect $a: $g")
                }
            }
        }
    }

    @Test
    fun thirdsSitAtOneThirdAndPhiAtZeroPointThreeEightTwo() {
        fun verticals(id: String) = CompositionGuides.byId(id)!!.guides().filterIsInstance<Guide.Line>().filter { it.x1 == it.x2 }.map { it.x1 }.sorted()
        fun horizontals(id: String) = CompositionGuides.byId(id)!!.guides().filterIsInstance<Guide.Line>().filter { it.y1 == it.y2 }.map { it.y1 }.sorted()
        listOf(verticals("thirds"), horizontals("thirds")).forEach { l -> assertEquals(2, l.size); assertEquals(1f / 3f, l[0], 1e-4f); assertEquals(2f / 3f, l[1], 1e-4f) }
        listOf(verticals("phi"), horizontals("phi")).forEach { l -> assertEquals(2, l.size); assertEquals(0.382f, l[0], 1e-3f); assertEquals(0.618f, l[1], 1e-3f) }
        assertEquals(4, CompositionGuides.byId("thirds")!!.guides().count { it is Guide.Mark })
    }

    @Test
    fun anOrientationCycleReturnsToTheStartAndEachStepLooksDifferent() {
        CompositionGuides.all.forEach { t ->
            var o = 0
            val seen = mutableListOf<List<Guide>>()
            repeat(t.orientations) { seen += t.guides(o, 0.75f); o = t.next(o) }
            assertEquals(0, o, "${t.id} cycles back to its first orientation")
            assertEquals(t.orientations, seen.toSet().size, "${t.id} has ${t.orientations} different orientations")
        }
        val one = CompositionGuides.byId("point-1")!!
        assertEquals(listOf(1f / 3f), listOf(one.guides(0).filterIsInstance<Guide.Ring>().single().cx))
        assertEquals(1 - 1f / 3f, one.guides(3).filterIsInstance<Guide.Ring>().single().cy, 1e-4f)
    }

    @Test
    fun mirroringTwiceGivesTheOriginal() {
        CompositionGuides.all.forEach { t ->
            val g = t.guides(0, 0.75f)
            assertEquals(snap(g), snap(CompositionGuides.mirrorX(CompositionGuides.mirrorX(g))), t.id)
            assertEquals(snap(g), snap(CompositionGuides.mirrorY(CompositionGuides.mirrorY(g))), t.id)
        }
    }

    @Test
    fun theSpiralWindsInToItsEyeWithoutJumps() {
        val spiral = CompositionGuides.byId("spiral")!!
        val eye = CompositionGuides.spiralEye()
        assertTrue(eye.first in 0.55f..0.85f && eye.second in 0.15f..0.85f, "the eye is inside the frame: $eye")
        for (o in 0 until spiral.orientations) {
            val curve = spiral.guides(o).filterIsInstance<Guide.Curve>().single().points
            curve.zipWithNext().forEach { (a, b) ->
                val d = sqrt((a.first - b.first) * (a.first - b.first) + (a.second - b.second) * (a.second - b.second))
                assertTrue(d < 0.12f, "no gap in the curve at orientation $o: $a to $b")
            }
            val mark = spiral.guides(o).filterIsInstance<Guide.Mark>().single()
            val end = curve.last()
            assertTrue(abs(end.first - mark.cx) < 0.06f && abs(end.second - mark.cy) < 0.06f, "the curve ends at the eye (orientation $o)")
        }
        // The four orientations put the eye in four different corners of the frame's middle.
        assertEquals(4, (0 until 4).map { o -> spiral.guides(o).filterIsInstance<Guide.Mark>().single().let { it.cx to it.cy } }.toSet().size)
    }

    @Test
    fun theGoldenTrianglesPerpendicularsMeetTheDiagonalAtARightAngle() {
        val t = CompositionGuides.byId("golden-triangle")!!
        for (a in aspects) {
            val lines = t.guides(0, a).filterIsInstance<Guide.Line>()
            assertEquals(3, lines.size)
            // On screen the frame is 'a' wide and 1 tall.
            val dx = a; val dy = 1f
            lines.drop(1).forEach { l ->
                val px = (l.x2 - l.x1) * a; val py = l.y2 - l.y1
                assertEquals(0f, px * dx + py * dy, 2e-3f, "right angle at aspect $a")
            }
        }
    }

    @Test
    fun linksRunFromRingEdgeToRingEdge() {
        val t = CompositionGuides.byId("triangle-1")!!
        val g = t.guides(0, 1f)
        val rings = g.filterIsInstance<Guide.Ring>()
        val dashed = g.filterIsInstance<Guide.Line>().filter { !it.faint }
        assertEquals(3, rings.size)
        assertEquals(3, dashed.size)
        // The first link leaves the top ring below its centre and arrives above the lower-left ring's centre.
        assertTrue(dashed[0].y1 > rings[0].cy && dashed[0].y2 < rings[1].cy)
    }

    @Test
    fun theStripPutsFavouritesFirstAndFiltersByGroup() {
        val strip = CompositionGuides.strip(GuideFilter.ALL, listOf("odds", "thirds", "gone"))
        assertEquals(listOf("odds", "thirds"), strip.take(2).map { it.id })
        assertEquals(CompositionGuides.all.size, strip.size)
        assertEquals(listOf("odds", "thirds"), CompositionGuides.strip(GuideFilter.FAVOURITES, listOf("odds", "thirds", "gone")).map { it.id })
        assertTrue(CompositionGuides.strip(GuideFilter.FAVOURITES, emptyList()).isEmpty())
        val points = CompositionGuides.strip(GuideFilter.POINTS, listOf("odds"))
        assertEquals("odds", points.first().id)
        assertTrue(points.all { it.group == GuideGroup.POINTS })
        assertEquals(6, points.size)
    }

    @Test
    fun horizonStartsTheLevelLineAndSuggestedZoomsAreSane() {
        assertTrue(CompositionGuides.byId("horizon")!!.levelByDefault)
        assertEquals(1, CompositionGuides.all.count { it.levelByDefault })
        CompositionGuides.all.mapNotNull { it.suggestedZoom }.forEach { assertTrue(it in 1f..3f) }
        assertEquals(1f, CompositionGuides.byId("flat-lay")!!.suggestedZoom)
        assertNull(CompositionGuides.byId("thirds")!!.suggestedZoom)
    }

    @Test
    fun zoomChipsAreOnlyWhatTheCameraCanReach() {
        assertEquals(listOf(".5", "1x", "2x", "3x", "5x"), ZoomChips.build(0.5f, 5f, 1f).map { it.label })
        assertEquals(listOf(".6", "1x", "2x", "3x", "5x", "10x"), ZoomChips.build(0.6f, 10f, 1f).map { it.label })
        assertEquals(listOf("1x", "2x", "3x"), ZoomChips.build(1f, 3.4f, 1f).map { it.label })
        assertEquals("1x", ZoomChips.build(1f, 1f, 1f).single().label)
        assertTrue(ZoomChips.build(2f, 1f, 1f).isEmpty())
        // Between two steps the current zoom gets a chip of its own, and that one is selected.
        val between = ZoomChips.build(0.5f, 5f, 2.7f)
        assertEquals(listOf(".5", "1x", "2x", "2.7x", "3x", "5x"), between.map { it.label })
        assertEquals(listOf("2.7x"), between.filter { it.selected }.map { it.label })
        assertEquals(1, ZoomChips.build(0.5f, 5f, 1f).count { it.selected })
        assertEquals("2x", ZoomChips.label(2f)); assertEquals(".5", ZoomChips.label(0.5f)); assertEquals("1.5x", ZoomChips.label(1.5f))
    }

    @Test
    fun aSuggestedZoomIsOnlyUsedWhenThePhoneCanReachIt() {
        assertEquals(2f, ZoomChips.suggest(2f, 0.6f, 10f))
        assertNull(ZoomChips.suggest(3f, 0.6f, 2f))
        assertNull(ZoomChips.suggest(null, 0.6f, 2f))
        assertNull(ZoomChips.suggest(1f, 2f, 5f))
    }

    @Test
    fun theLevelLineReadsRollWhicheverWayUpThePhoneIsHeld() {
        assertEquals(0f, CameraLevel.rollDegrees(floatArrayOf(0f, 9.8f, 0f))!!, 0.01f)
        val tenth = CameraLevel.rollDegrees(floatArrayOf(-1.70f, 9.65f, 0f))!!
        assertEquals(10f, tenth, 0.2f)
        assertEquals(-10f, CameraLevel.rollDegrees(floatArrayOf(1.70f, 9.65f, 0f))!!, 0.2f)
        // Held sideways: judged against its own horizon, so straight on its side is level.
        assertEquals(0f, CameraLevel.rollDegrees(floatArrayOf(9.8f, 0f, 0f))!!, 0.01f)
        assertEquals(0f, CameraLevel.rollDegrees(floatArrayOf(-9.8f, 0f, 0f))!!, 0.01f)
        assertEquals(0f, CameraLevel.rollDegrees(floatArrayOf(0f, -9.8f, 0f))!!, 0.01f)
        // Lying flat: no horizon.
        assertNull(CameraLevel.rollDegrees(floatArrayOf(0.1f, 0.1f, 9.8f)))
        assertNull(CameraLevel.rollDegrees(floatArrayOf(1f)))
        assertTrue(CameraLevel.isLevel(0.9f)); assertTrue(CameraLevel.isLevel(-1f)); assertFalse(CameraLevel.isLevel(1.2f))
    }

    @Test
    fun theSavedFrameFitsTheBoxAndExposureStaysInTheCamerasRange() {
        assertEquals(300f to 400f, FrameFit.fit(300f, 1000f, 0.75f))
        assertEquals(300f to 225f, FrameFit.fit(300f, 300f, 4f / 3f).let { (w, h) -> w to kotlin.math.round(h) .toFloat() })
        assertEquals(0f to 0f, FrameFit.fit(0f, 10f, 1f))
        assertEquals(0.75f, PhotoShape.R4_3.frameAspect(true), 1e-4f)
        assertEquals(4f / 3f, PhotoShape.R4_3.frameAspect(false), 1e-4f)
        assertEquals(9f / 16f, PhotoShape.R16_9.frameAspect(true), 1e-4f)
        assertEquals(1f, PhotoShape.R1_1.frameAspect(true))
        assertEquals(PhotoShape.R4_3, PhotoShape.R1_1.next())
        assertEquals(CameraFlash.OFF, CameraFlash.ON.next())
        assertEquals(12, FrameFit.exposureIndex(1f, -12, 12)); assertEquals(-12, FrameFit.exposureIndex(-1f, -12, 12))
        assertEquals(6, FrameFit.exposureIndex(0.5f, -12, 12)); assertEquals(0, FrameFit.exposureIndex(0f, -12, 12))
        assertEquals(0, FrameFit.exposureIndex(1f, 0, 0)); assertEquals(12, FrameFit.exposureIndex(5f, -12, 12))
        assertNotEquals(PhotoShape.R4_3, PhotoShape.R16_9)
    }
}
