package app.pokeplan.ui.gear

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * GEAR 5.24 Composition Camera: the guide catalogue and its geometry. Pure data and maths, no drawing and no camera, so the
 * rules (every shape inside the frame, thirds at 1/3, phi at 0.382, orientation cycles that return to the start) run under JVM test.
 * Coordinates are 0..1 of the visible frame, x to the right and y down; a Ring's radius is a fraction of the frame's shorter side.
 */

/** One thing drawn over the live view. [faint] marks context lines (the thirds under a point guide) so the guide itself stands out. */
sealed interface Guide {
    data class Line(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val faint: Boolean = false) : Guide
    data class Ring(val cx: Float, val cy: Float, val r: Float) : Guide
    data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float) : Guide
    data class Shade(val left: Float, val top: Float, val right: Float, val bottom: Float) : Guide
    data class Curve(val points: List<Pair<Float, Float>>) : Guide
    data class Mark(val cx: Float, val cy: Float) : Guide
    data class Label(val x: Float, val y: Float, val text: String) : Guide
}

enum class GuideGroup(val label: String) { GRIDS("Grids"), POINTS("Points"), LINES("Lines and space") }

/** What the strip filters by: everything, the favourites, a scene (GEAR 5.24A.8), or one group. [sceneId] is set for the scene chips. */
enum class GuideFilter(val label: String, val sceneId: String? = null) {
    ALL("All"), FAVOURITES("Favourites"),
    FOOD("Food", "food"), PORTRAIT("Portrait", "portrait"), STREET("Street", "street"), LANDSCAPE("Landscape", "landscape"),
    ARCHITECTURE("Architecture", "architecture"), PETS("Pets", "pets"), SELFIE("Selfie", "selfie"),
    GRIDS("Grids"), POINTS("Points"), LINES("Lines and space"),
}

/** A scene: a few guides in a chosen order for one kind of picture; the first one is selected on choosing the scene. */
class GuideScene(val id: String, val name: String, val guideIds: List<String>, val front: Boolean = false)

/** A template: a name, a group, how many orientations it cycles through, a tip, and an optional suggested zoom. */
class GuideTemplate(
    val id: String,
    val name: String,
    val group: GuideGroup,
    val orientations: Int,
    val tip: String,
    /** The guide in words, for the info sheet and for screen readers. */
    val description: String,
    val suggestedZoom: Float? = null,
    /** The level line starts on with this template (Horizon). */
    val levelByDefault: Boolean = false,
    private val build: (orientation: Int, aspect: Float) -> List<Guide>,
) {
    /** The shapes for [orientation] (wrapped into range) in a frame [aspect] wide for every 1 tall. */
    fun guides(orientation: Int = 0, aspect: Float = 0.75f): List<Guide> = build(orientation.mod(orientations), aspect)

    /** The next orientation, wrapping to the first. */
    fun next(orientation: Int): Int = (orientation.mod(orientations) + 1) % orientations
}

object CompositionGuides {
    private const val PHI = 0.618034f
    private const val PHI_LOW = 0.381966f
    private const val THIRD = 1f / 3f

    val all: List<GuideTemplate> = listOf(
        // Grids
        GuideTemplate("thirds", "Thirds", GuideGroup.GRIDS, 1,
            "Put the subject on a crossing, not in the middle.",
            "A grid of two lines across and two down, with a dot where they cross.",
        ) { _, _ -> grid(THIRD, 1 - THIRD) },
        GuideTemplate("phi", "Phi grid", GuideGroup.GRIDS, 1,
            "Like the thirds, with the lines pulled a little toward the middle.",
            "A grid of two lines across and two down at 38 and 62 percent, with a dot where they cross.",
        ) { _, _ -> grid(PHI_LOW, PHI) },
        GuideTemplate("spiral", "Golden spiral", GuideGroup.GRIDS, 4,
            "Let the eye of the spiral land on the part you most want seen; the curve leads the viewer in.",
            "A spiral that winds in from one edge toward a point, drawn over the frame.",
        ) { o, _ -> spiral(o) },
        GuideTemplate("golden-triangle", "Golden triangle", GuideGroup.GRIDS, 2,
            "Line the main subject along the long diagonal, with the supporting detail at the other two triangles.",
            "A long diagonal from one corner to the other, and a line from each of the other two corners meeting it at a right angle.",
        ) { o, a -> goldenTriangle(o, a) },
        GuideTemplate("diagonals", "Diagonals", GuideGroup.GRIDS, 1,
            "Diagonals add movement; run a line of subjects or a table edge along one.",
            "Two lines from corner to opposite corner, crossing in the middle.",
        ) { _, _ -> listOf(Guide.Line(0f, 0f, 1f, 1f), Guide.Line(1f, 0f, 0f, 1f)) },
        GuideTemplate("center", "Centre", GuideGroup.GRIDS, 1,
            "A centred subject feels calm and formal; keep the background quiet.",
            "A cross through the middle of the frame with a circle on the centre.",
        ) { _, _ -> listOf(Guide.Line(0.5f, 0f, 0.5f, 1f), Guide.Line(0f, 0.5f, 1f, 0.5f), Guide.Ring(0.5f, 0.5f, 0.12f)) },
        GuideTemplate("symmetry", "Symmetry", GuideGroup.GRIDS, 3,
            "Make both sides match: reflections, doorways, a table laid evenly.",
            "A line down the middle, or across the middle, or both, to check that the two halves match.",
        ) { o, _ ->
            when (o) {
                0 -> listOf(Guide.Line(0.5f, 0f, 0.5f, 1f))
                1 -> listOf(Guide.Line(0f, 0.5f, 1f, 0.5f))
                else -> listOf(Guide.Line(0.5f, 0f, 0.5f, 1f), Guide.Line(0f, 0.5f, 1f, 0.5f))
            }
        },
        GuideTemplate("radial", "Radial", GuideGroup.GRIDS, 1,
            "Lines fanning out from the middle: put the subject at the centre and let the surroundings lead the eye in.",
            "Eight lines running from a small circle in the middle out to the corners and edge middles.",
        ) { _, _ -> radial() },
        GuideTemplate("golden-rect", "Golden rectangles", GuideGroup.GRIDS, 4,
            "The nested boxes of the golden spiral: place the main subject in the largest box and the detail in the smaller ones.",
            "The frame cut again and again into a large box and a smaller one, winding in toward a point, without the curve.",
        ) { o, _ -> mirrored(spiralParts().second + spiralEye().let { Guide.Mark(it.first, it.second) }, o) },
        GuideTemplate("fifths", "Fifths", GuideGroup.GRIDS, 1,
            "A finer grid for crowded scenes and busy tables: line subjects up on the lines and keep the spaces between calm.",
            "A grid of four lines across and four down, a fifth of the frame apart.",
        ) { _, _ -> listOf(0.2f, 0.4f, 0.6f, 0.8f).flatMap { v -> listOf(Guide.Line(v, 0f, v, 1f), Guide.Line(0f, v, 1f, v)) } },
        // Points
        GuideTemplate("point-1", "1 point", GuideGroup.POINTS, 4,
            "One clear subject on a power point, with room around it. Tap the guide again to move it to the next corner.",
            "One dashed circle on a point where two thirds lines cross, with the thirds grid faint behind it.",
            suggestedZoom = 2f,
        ) { o, _ ->
            val (x, y) = when (o) { 0 -> THIRD to THIRD; 1 -> (1 - THIRD) to THIRD; 2 -> THIRD to (1 - THIRD); else -> (1 - THIRD) to (1 - THIRD) }
            thirdsFaint() + Guide.Ring(x, y, 0.15f)
        },
        GuideTemplate("point-2", "2 point", GuideGroup.POINTS, 2,
            "A big subject and a small one on a diagonal: a plate and a drink, a face and a hand.",
            "A large and a small dashed circle on a slanting line, joined by a dashed line.",
            suggestedZoom = 2f,
        ) { o, a ->
            val rings = listOf(Guide.Ring(0.32f, 0.64f, 0.20f), Guide.Ring(0.70f, 0.32f, 0.12f))
            val out = thirdsFaint() + rings + link(rings[0], rings[1], a)
            if (o == 1) mirrorX(out) else out
        },
        GuideTemplate("odds", "Odds", GuideGroup.POINTS, 2,
            "Three things look more natural than two or four. Vary their size and keep them close.",
            "Three dashed circles of different sizes in a staggered row.",
            suggestedZoom = 2f,
        ) { o, _ ->
            val out = thirdsFaint() + listOf(Guide.Ring(0.24f, 0.60f, 0.11f), Guide.Ring(0.52f, 0.42f, 0.15f), Guide.Ring(0.78f, 0.64f, 0.09f))
            if (o == 1) mirrorX(out) else out
        },
        GuideTemplate("triangle-1", "Triangle 1", GuideGroup.POINTS, 2,
            "Three subjects at the corners of a triangle hold the eye inside the frame. Tap again to turn it upside down.",
            "Three dashed circles at the corners of a triangle with its sides dashed, the point at the top.",
            suggestedZoom = 2f,
        ) { o, a ->
            val rings = listOf(Guide.Ring(0.50f, 0.26f, 0.12f), Guide.Ring(0.28f, 0.66f, 0.12f), Guide.Ring(0.72f, 0.66f, 0.12f))
            val out = thirdsFaint() + rings + link(rings[0], rings[1], a) + link(rings[1], rings[2], a) + link(rings[2], rings[0], a)
            if (o == 1) mirrorY(out) else out
        },
        GuideTemplate("triangle-2", "Triangle 2", GuideGroup.POINTS, 2,
            "A lopsided triangle feels more casual: the biggest subject first, the others leading away from it.",
            "Three dashed circles of different sizes at the corners of a leaning triangle with its sides dashed.",
            suggestedZoom = 2f,
        ) { o, a ->
            val rings = listOf(Guide.Ring(0.70f, 0.30f, 0.12f), Guide.Ring(0.27f, 0.62f, 0.12f), Guide.Ring(0.65f, 0.79f, 0.08f))
            val out = thirdsFaint() + rings + link(rings[0], rings[1], a) + link(rings[1], rings[2], a) + link(rings[2], rings[0], a)
            if (o == 1) mirrorX(out) else out
        },
        GuideTemplate("flat-lay", "Flat lay", GuideGroup.POINTS, 2,
            "Shoot straight down: the plate near the middle, the extras around it, nothing sliding off the edge.",
            "A big dashed circle near the middle for the plate and three small ones around it, for a shot from straight above.",
            suggestedZoom = 1f,
        ) { o, _ ->
            val out = listOf(Guide.Ring(0.46f, 0.54f, 0.26f), Guide.Ring(0.18f, 0.20f, 0.09f), Guide.Ring(0.84f, 0.24f, 0.08f), Guide.Ring(0.82f, 0.84f, 0.09f))
            if (o == 1) mirrorX(out) else out
        },
        GuideTemplate("eye-line", "Eye line", GuideGroup.POINTS, 1,
            "For people: put the eyes on the line, leave a little room above the head, and keep the shoulders inside the frame.",
            "A line a third from the top for the eyes, and a circle above the middle for the head with room above it.",
            suggestedZoom = 2f,
        ) { _, _ ->
            val y = THIRD
            thirdsFaint() + listOf(Guide.Line(0f, y, 1f, y), Guide.Label(0.04f, y - 0.04f, "Eyes"), Guide.Ring(0.5f, 0.37f, 0.17f))
        },
        GuideTemplate("pattern", "Pattern", GuideGroup.POINTS, 2,
            "Repetition is a picture by itself: line the pattern up square to the frame, and let one thing break it.",
            "A regular grid of small circles with one larger circle that breaks the pattern.",
        ) { o, _ ->
            val xs = listOf(0.2f, 0.5f, 0.8f); val ys = listOf(0.2f, 0.4f, 0.6f, 0.8f)
            val out = xs.flatMap { x -> ys.map { y -> Guide.Ring(x, y, 0.05f) } }.filter { !(it.cx == 0.8f && it.cy == 0.6f) } + Guide.Ring(0.8f, 0.6f, 0.11f)
            if (o == 1) mirrorX(out) else out
        },
        // Lines and space
        GuideTemplate("leading-lines", "Leading lines", GuideGroup.LINES, 4,
            "Roads, rails, table edges: let them point at the subject. Tap again to move the point they run to.",
            "Five lines running in from the edges toward one point on a thirds crossing.",
        ) { o, _ ->
            val vx = 1 - THIRD; val vy = THIRD
            val sources = listOf(0f to 0.55f, 0f to 0.95f, 0.30f to 1f, 0.65f to 1f, 1f to 0.80f)
            val out = sources.map { (sx, sy) -> Guide.Line(sx, sy, sx + (vx - sx) * 0.9f, sy + (vy - sy) * 0.9f) } + Guide.Mark(vx, vy)
            when (o) { 1 -> mirrorX(out); 2 -> mirrorY(out); 3 -> mirrorY(mirrorX(out)); else -> out }
        },
        GuideTemplate("s-curve", "S-curve", GuideGroup.LINES, 2,
            "A winding road, a river or a draped cloth pulls the eye through the picture; let the curve run with the S.",
            "A smooth S-shaped curve running from the bottom corner to the opposite top corner.",
        ) { o, _ ->
            val out = listOf(Guide.Curve(bezier(0.18f to 1f, 0.95f to 0.75f, 0.05f to 0.25f, 0.82f to 0f, 40)))
            if (o == 1) mirrorX(out) else out
        },
        GuideTemplate("frame-in-frame", "Frame in frame", GuideGroup.LINES, 1,
            "Use a doorway, window or arch to frame the subject; keep the subject inside the inner box.",
            "A dashed box set in from every edge, with a circle in the middle of it.",
        ) { _, _ -> listOf(Guide.Box(0.12f, 0.12f, 0.88f, 0.88f), Guide.Ring(0.5f, 0.5f, 0.12f)) },
        GuideTemplate("negative-space", "Negative space", GuideGroup.LINES, 2,
            "Leave the shaded part empty: a plain wall, sky or table. The quiet area is what makes the subject stand out.",
            "Two thirds of the frame shaded to show empty space, with a circle for the subject in the other third.",
        ) { o, _ ->
            val out = listOf(Guide.Shade(THIRD, 0f, 1f, 1f), Guide.Ring(THIRD / 2, 0.52f, 0.12f), Guide.Line(THIRD, 0f, THIRD, 1f))
            if (o == 1) mirrorX(out) else out
        },
        GuideTemplate("fill-frame", "Fill the frame", GuideGroup.LINES, 1,
            "Get closer until the subject fills the circle. Move your feet before you zoom.",
            "A dashed box set in a little from every edge, with corner marks and a large circle in the middle.",
            suggestedZoom = 2f,
        ) { _, _ -> fillFrame() },
        GuideTemplate("horizon", "Horizon", GuideGroup.LINES, 2,
            "Put the horizon on a third, not the middle: low for more sky, high for more ground. Keep it level.",
            "One line across the frame on a third, with the level line switched on to show if the phone is tilted.",
            levelByDefault = true,
        ) { o, _ ->
            val y = if (o == 0) 1 - THIRD else THIRD
            listOf(Guide.Line(0f, y, 1f, y), Guide.Label(0.04f, y - 0.03f, "Horizon"))
        },
        GuideTemplate("layers", "Layers", GuideGroup.LINES, 1,
            "Put something in the front, the middle and the back; the layers give the picture depth.",
            "Two lines across the frame splitting it into back, middle and front, each named.",
        ) { _, _ ->
            listOf(
                Guide.Line(0f, THIRD, 1f, THIRD), Guide.Line(0f, 1 - THIRD, 1f, 1 - THIRD),
                Guide.Label(0.04f, 0.14f, "Back"), Guide.Label(0.04f, 0.50f, "Middle"), Guide.Label(0.04f, 0.86f, "Front"),
            )
        },
        GuideTemplate("lead-room", "Lead room", GuideGroup.LINES, 2,
            "Leave space in front of a moving or looking subject: the room it is going into balances the picture.",
            "A subject circle on one side, an arrow from it, and a shaded area of empty space on the other side for it to look or move into.",
            suggestedZoom = 2f,
        ) { o, _ ->
            val out = listOf(Guide.Shade(0.50f, 0.10f, 0.96f, 0.90f), Guide.Ring(0.28f, 0.55f, 0.13f), Guide.Line(0.44f, 0.55f, 0.72f, 0.55f), Guide.Label(0.60f, 0.46f, "Room"))
            if (o == 1) mirrorX(out) else out
        },
        GuideTemplate("vanishing", "Vanishing point", GuideGroup.LINES, 2,
            "Look for lines that run away from you: a street, a corridor, a table. Put the point they meet at the centre of interest.",
            "Four lines from the corners meeting at one point, and a horizon line through it.",
        ) { o, _ ->
            val vx = 0.5f; val vy = 0.40f
            val out = listOf(0f to 0f, 1f to 0f, 0f to 1f, 1f to 1f).map { (sx, sy) -> Guide.Line(sx, sy, sx + (vx - sx) * 0.86f, sy + (vy - sy) * 0.86f) } +
                Guide.Line(0f, vy, 1f, vy, faint = true) + Guide.Mark(vx, vy)
            if (o == 1) mirrorY(out) else out
        },
        GuideTemplate("z-path", "Z-path", GuideGroup.LINES, 2,
            "Let the eye travel across the picture in a Z: a first subject top left, a second bottom right, and a line between them.",
            "A Z-shaped path from the top left across to the top right, down to the bottom left and across to the bottom right, with a dot at each corner of the Z.",
        ) { o, _ ->
            val pts = listOf(0.12f to 0.14f, 0.88f to 0.14f, 0.12f to 0.86f, 0.88f to 0.86f)
            val out = listOf(Guide.Curve(pts)) + pts.map { Guide.Mark(it.first, it.second) }
            if (o == 1) mirrorX(out) else out
        },
    )

    /** The scenes (GEAR 5.24A.8): presets that pick a few guides, in order, for one kind of picture. */
    val scenes: List<GuideScene> = listOf(
        GuideScene("food", "Food", listOf("flat-lay", "triangle-2", "point-2", "negative-space", "diagonals")),
        GuideScene("portrait", "Portrait", listOf("eye-line", "thirds", "lead-room", "center", "negative-space")),
        GuideScene("street", "Street", listOf("golden-triangle", "leading-lines", "frame-in-frame", "layers", "lead-room")),
        GuideScene("landscape", "Landscape", listOf("horizon", "thirds", "layers", "s-curve", "spiral", "vanishing")),
        GuideScene("architecture", "Architecture", listOf("symmetry", "vanishing", "leading-lines", "frame-in-frame", "diagonals", "center")),
        GuideScene("pets", "Pets", listOf("point-1", "fill-frame", "odds", "lead-room", "center")),
        GuideScene("selfie", "Selfie", listOf("thirds", "eye-line", "center", "fill-frame"), front = true),
    )

    fun scene(id: String): GuideScene? = scenes.firstOrNull { it.id == id }

    private val index: Map<String, GuideTemplate> = all.associateBy { it.id }

    fun byId(id: String): GuideTemplate? = index[id]

    /** The strip for [filter]: favourites first (in the order they were starred), then the rest in catalogue order. */
    fun strip(filter: GuideFilter, favourites: List<String>): List<GuideTemplate> {
        val starred = favourites.mapNotNull { index[it] }.distinct()
        val rest = all.filter { it !in starred }
        val ordered = starred + rest
        filter.sceneId?.let { id -> return scene(id)?.guideIds?.mapNotNull { index[it] }.orEmpty() }
        return when (filter) {
            GuideFilter.ALL -> ordered
            GuideFilter.FAVOURITES -> starred
            GuideFilter.GRIDS -> ordered.filter { it.group == GuideGroup.GRIDS }
            GuideFilter.POINTS -> ordered.filter { it.group == GuideGroup.POINTS }
            GuideFilter.LINES -> ordered.filter { it.group == GuideGroup.LINES }
            else -> ordered
        }
    }

    // --- builders -------------------------------------------------------------------------------------------------------

    private fun grid(a: Float, b: Float): List<Guide> =
        listOf(Guide.Line(a, 0f, a, 1f), Guide.Line(b, 0f, b, 1f), Guide.Line(0f, a, 1f, a), Guide.Line(0f, b, 1f, b)) +
            listOf(a, b).flatMap { x -> listOf(a, b).map { y -> Guide.Mark(x, y) } }

    private fun thirdsFaint(): List<Guide> = listOf(
        Guide.Line(THIRD, 0f, THIRD, 1f, faint = true), Guide.Line(1 - THIRD, 0f, 1 - THIRD, 1f, faint = true),
        Guide.Line(0f, THIRD, 1f, THIRD, faint = true), Guide.Line(0f, 1 - THIRD, 1f, 1 - THIRD, faint = true),
    )

    private fun fillFrame(): List<Guide> {
        val i = 0.06f; val m = 0.05f
        return listOf(
            Guide.Box(i, i, 1 - i, 1 - i), Guide.Ring(0.5f, 0.5f, 0.30f),
            Guide.Line(i, i, i + m, i), Guide.Line(i, i, i, i + m), Guide.Line(1 - i, i, 1 - i - m, i), Guide.Line(1 - i, i, 1 - i, i + m),
            Guide.Line(i, 1 - i, i + m, 1 - i), Guide.Line(i, 1 - i, i, 1 - i - m), Guide.Line(1 - i, 1 - i, 1 - i - m, 1 - i), Guide.Line(1 - i, 1 - i, 1 - i, 1 - i - m),
        )
    }

    /** The long diagonal and a perpendicular to it from each of the other two corners (true right angles for this frame shape). */
    private fun goldenTriangle(orientation: Int, aspect: Float): List<Guide> {
        val a = if (aspect > 0f) aspect else 1f
        // Work in a frame 'a' wide and 1 tall so the right angles are right on screen, then scale x back to 0..1.
        fun foot(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Pair<Float, Float> {
            val dx = bx - ax; val dy = by - ay
            val t = ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)
            return (ax + t * dx) to (ay + t * dy)
        }
        val (f1x, f1y) = foot(a, 0f, 0f, 0f, a, 1f)
        val (f2x, f2y) = foot(0f, 1f, 0f, 0f, a, 1f)
        val out = listOf(Guide.Line(0f, 0f, 1f, 1f), Guide.Line(1f, 0f, f1x / a, f1y), Guide.Line(0f, 1f, f2x / a, f2y))
        return if (orientation == 1) mirrorX(out) else out
    }

    /** Orientation bit 0 mirrors a guide left to right, bit 1 top to bottom. */
    private fun mirrored(guides: List<Guide>, orientation: Int): List<Guide> {
        var out = guides
        if (orientation and 1 == 1) out = mirrorX(out)
        if (orientation and 2 == 2) out = mirrorY(out)
        return out
    }

    private fun spiral(orientation: Int): List<Guide> {
        val eye = spiralEye()
        return mirrored(listOf(Guide.Curve(spiralParts().first), Guide.Mark(eye.first, eye.second)), orientation)
    }

    /** Eight lines from a small circle in the middle to the four corners and the four edge middles. */
    private fun radial(): List<Guide> {
        val ends = listOf(0f to 0f, 0.5f to 0f, 1f to 0f, 1f to 0.5f, 1f to 1f, 0.5f to 1f, 0f to 1f, 0f to 0.5f)
        return ends.map { (ex, ey) -> Guide.Line(0.5f + (ex - 0.5f) * 0.16f, 0.5f + (ey - 0.5f) * 0.16f, ex, ey) } + Guide.Ring(0.5f, 0.5f, 0.05f)
    }

    /**
     * The golden spiral stretched to the frame: a square-ish slab is cut from the frame at 0.618 of its width, then 0.618 of the
     * height from the top of what is left, then from the right, then the bottom, and so on, with a quarter ellipse in each slab.
     * Returns the curve and the lines of the cuts (the golden rectangles).
     */
    private fun spiralParts(): Pair<List<Pair<Float, Float>>, List<Guide>> {
        val pts = ArrayList<Pair<Float, Float>>()
        val cuts = ArrayList<Guide>()
        var x0 = 0f; var y0 = 0f; var x1 = 1f; var y1 = 1f
        for (step in 0 until 9) {
            val w = x1 - x0; val h = y1 - y0
            val side = step % 4 // 0 left, 1 top, 2 right, 3 bottom
            val slab: FloatArray // a, b, c, d = left, right, top, bottom of the slab
            val cx: Float; val cy: Float; val sx: Float; val sy: Float; val ex: Float; val ey: Float
            when (side) {
                0 -> { val xs = x0 + PHI * w; cuts += Guide.Line(xs, y0, xs, y1); slab = floatArrayOf(x0, xs, y0, y1); cx = xs; cy = y1; sx = x0; sy = y1; ex = xs; ey = y0; x0 = xs }
                1 -> { val ys = y0 + PHI * h; cuts += Guide.Line(x0, ys, x1, ys); slab = floatArrayOf(x0, x1, y0, ys); cx = x0; cy = ys; sx = x0; sy = y0; ex = x1; ey = ys; y0 = ys }
                2 -> { val xs = x1 - PHI * w; cuts += Guide.Line(xs, y0, xs, y1); slab = floatArrayOf(xs, x1, y0, y1); cx = xs; cy = y0; sx = x1; sy = y0; ex = xs; ey = y1; x1 = xs }
                else -> { val ys = y1 - PHI * h; cuts += Guide.Line(x0, ys, x1, ys); slab = floatArrayOf(x0, x1, ys, y1); cx = x1; cy = ys; sx = x1; sy = y1; ex = x0; ey = ys; y1 = ys }
            }
            val rx = abs(sx - cx).let { if (it == 0f) abs(ex - cx) else it }
            val ry = abs(sy - cy).let { if (it == 0f) abs(ey - cy) else it }
            val a0 = atan2((sy - cy) / (if (ry == 0f) 1f else ry), (sx - cx) / (if (rx == 0f) 1f else rx))
            val a1 = atan2((ey - cy) / (if (ry == 0f) 1f else ry), (ex - cx) / (if (rx == 0f) 1f else rx))
            var sweep = a1 - a0
            while (sweep > PI) sweep -= (2 * PI).toFloat()
            while (sweep < -PI) sweep += (2 * PI).toFloat()
            val n = 14
            for (i in 0..n) {
                if (step > 0 && i == 0) continue // the previous arc ended here
                val t = a0 + sweep * i / n
                pts += (cx + rx * cos(t)) to (cy + ry * sin(t))
            }
            if (slab[1] - slab[0] < 0.004f || slab[3] - slab[2] < 0.004f) break
        }
        return pts to cuts
    }

    /** Where the spiral winds to: the middle of the rectangle left after the same cuts the spiral makes. */
    internal fun spiralEye(): Pair<Float, Float> {
        var x0 = 0f; var y0 = 0f; var x1 = 1f; var y1 = 1f
        for (step in 0 until 12) {
            val w = x1 - x0; val h = y1 - y0
            when (step % 4) { 0 -> x0 += PHI * w; 1 -> y0 += PHI * h; 2 -> x1 -= PHI * w; else -> y1 -= PHI * h }
        }
        return ((x0 + x1) / 2) to ((y0 + y1) / 2)
    }

    private fun bezier(p0: Pair<Float, Float>, p1: Pair<Float, Float>, p2: Pair<Float, Float>, p3: Pair<Float, Float>, steps: Int): List<Pair<Float, Float>> =
        (0..steps).map { i ->
            val t = i.toFloat() / steps; val u = 1 - t
            val x = u * u * u * p0.first + 3 * u * u * t * p1.first + 3 * u * t * t * p2.first + t * t * t * p3.first
            val y = u * u * u * p0.second + 3 * u * u * t * p1.second + 3 * u * t * t * p2.second + t * t * t * p3.second
            x to y
        }

    /** A dashed line between two rings, from edge to edge, true to the frame's [aspect] so a gap of one radius looks like one radius. */
    private fun link(a: Guide.Ring, b: Guide.Ring, aspect: Float): Guide {
        val asp = if (aspect > 0f) aspect else 1f
        val unit = min(asp, 1f) // a ring's radius is a fraction of the shorter side, which is 'asp' wide when the frame is tall
        val ax = a.cx * asp; val bx = b.cx * asp
        val dx = bx - ax; val dy = b.cy - a.cy
        val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1e-4f)
        val ux = dx / len; val uy = dy / len
        val ra = a.r * unit; val rb = b.r * unit
        return Guide.Line((ax + ux * ra) / asp, a.cy + uy * ra, (bx - ux * rb) / asp, b.cy - uy * rb)
    }

    fun mirrorX(guides: List<Guide>): List<Guide> = guides.map {
        when (it) {
            is Guide.Line -> it.copy(x1 = 1 - it.x1, x2 = 1 - it.x2)
            is Guide.Ring -> it.copy(cx = 1 - it.cx)
            is Guide.Box -> it.copy(left = 1 - it.right, right = 1 - it.left)
            is Guide.Shade -> it.copy(left = 1 - it.right, right = 1 - it.left)
            is Guide.Curve -> it.copy(points = it.points.map { (x, y) -> (1 - x) to y })
            is Guide.Mark -> it.copy(cx = 1 - it.cx)
            is Guide.Label -> it
        }
    }

    fun mirrorY(guides: List<Guide>): List<Guide> = guides.map {
        when (it) {
            is Guide.Line -> it.copy(y1 = 1 - it.y1, y2 = 1 - it.y2)
            is Guide.Ring -> it.copy(cy = 1 - it.cy)
            is Guide.Box -> it.copy(top = 1 - it.bottom, bottom = 1 - it.top)
            is Guide.Shade -> it.copy(top = 1 - it.bottom, bottom = 1 - it.top)
            is Guide.Curve -> it.copy(points = it.points.map { (x, y) -> x to (1 - y) })
            is Guide.Mark -> it.copy(cy = 1 - it.cy)
            is Guide.Label -> it
        }
    }
}

/** The picture shapes. In a portrait frame the long side is up; [frameAspect] gives width over height. */
enum class PhotoShape(val label: String, val long: Int, val short: Int) {
    R4_3("4:3", 4, 3), R16_9("16:9", 16, 9), R1_1("1:1", 1, 1);

    fun frameAspect(portrait: Boolean): Float = if (portrait) short.toFloat() / long else long.toFloat() / short

    fun next(): PhotoShape = entries[(ordinal + 1) % entries.size]
}

enum class CameraFlash(val label: String) {
    OFF("Flash off"), AUTO("Flash auto"), ON("Flash on");

    fun next(): CameraFlash = entries[(ordinal + 1) % entries.size]
}

/** The zoom chips: .5, 1, 2, 3, 5 and 10 times, only those the camera can reach, plus the current zoom when it sits between them. */
object ZoomChips {
    class Chip(val ratio: Float, val label: String, val selected: Boolean)

    private val steps = listOf(0.5f, 1f, 2f, 3f, 5f, 10f)

    fun build(min: Float, max: Float, current: Float): List<Chip> {
        if (max < min || max <= 0f) return emptyList()
        val reach = steps.filter { it >= min - 0.05f && it <= max + 0.001f }.toMutableList()
        // A wide lens that stops short of 0.5 (0.6 is common) still gets its own chip, at the camera's own widest zoom.
        if (min < 0.95f && reach.none { abs(it - min) < 0.05f }) reach += round(min * 10f) / 10f
        reach.sort()
        val ratios = if (reach.none { abs(it - current) < 0.05f } && current in min..max) (reach + current).sorted() else reach
        // The chip nearest the current zoom is the selected one.
        val nearest = ratios.minByOrNull { abs(it - current) }
        return ratios.map { Chip(it, label(it), it == nearest) }
    }

    fun label(ratio: Float): String {
        if (ratio < 1f) return trim(ratio).removePrefix("0")
        return trim(ratio) + "x"
    }

    private fun trim(v: Float): String {
        val tenths = round(v * 10f).toInt()
        return if (tenths % 10 == 0) (tenths / 10).toString() else "${tenths / 10}.${tenths % 10}"
    }

    /** A suggested zoom made to fit the camera: null when the camera cannot reach it. */
    fun suggest(zoom: Float?, min: Float, max: Float): Float? = zoom?.takeIf { it >= min - 0.001f && it <= max + 0.001f }
}

/** The level line: how far the phone is rolled from upright (or from sideways), and whether that is level. */
object CameraLevel {
    const val LEVEL_WITHIN = 1f

    /**
     * The roll in degrees, clockwise positive, from the accelerometer's gravity reading, whichever way up the phone is held:
     * the angle is folded into -45..45 so a phone held sideways is judged against its own horizon.
     */
    fun rollDegrees(g: FloatArray): Float? {
        if (g.size < 3) return null
        val x = g[0]; val y = g[1]
        if (sqrt(x * x + y * y) < 2f) return null // lying flat: no horizon to hold
        val theta = atan2(-x.toDouble(), y.toDouble()) * 180.0 / PI
        val folded = ((theta + 45.0) - floor((theta + 45.0) / 90.0) * 90.0) - 45.0
        return folded.toFloat()
    }

    fun isLevel(roll: Float): Boolean = abs(roll) <= LEVEL_WITHIN
}

/** The shape of the saved photo inside the preview: kept apart so the rule (what you see is what is saved) can be tested. */
object FrameFit {
    /** The largest frame of [aspect] (width over height) that fits in a box [boxW] by [boxH]; returns width to height. */
    fun fit(boxW: Float, boxH: Float, aspect: Float): Pair<Float, Float> {
        if (boxW <= 0f || boxH <= 0f || aspect <= 0f) return 0f to 0f
        val w = min(boxW, boxH * aspect)
        return w to w / aspect
    }

    /** The exposure index the camera is asked for when the person drags the sun to [level] (-1..1) inside its [lowest]..[highest] range. */
    fun exposureIndex(level: Float, lowest: Int, highest: Int): Int {
        val l = level.coerceIn(-1f, 1f)
        return if (l >= 0f) round(l * max(highest, 0)).toInt() else round(-l * min(lowest, 0)).toInt()
    }
}

/** GEAR 5.24A.1: how the phone is held, and what that does to the guide. `q` is clockwise quarter turns of the phone from upright (0 to 3). */
object DeviceTurns {
    /**
     * The held orientation for the orientation sensor's [degrees] (clockwise from upright; negative means unknown). It stays at [current]
     * until the phone is more than 55 degrees from that quarter (45 plus 10 of hysteresis), so a phone near a boundary does not flip back and forth.
     */
    fun fromDegrees(degrees: Int, current: Int): Int {
        val cur = current.mod(4)
        if (degrees < 0) return cur
        val diff = ((degrees - cur * 90 + 540) % 360) - 180
        return if (abs(diff) <= 55) cur else ((degrees + 45) / 90) % 4
    }

    /** The value of `Surface.ROTATION_*` for a still capture of a phone held [q] turns clockwise (the numbers are 0 to 3, as in Android). */
    fun surfaceRotation(q: Int): Int = (4 - q.mod(4)) % 4

    /** Turns relative to a screen that is itself turned [displayTurns] counter-clockwise from the phone's natural upright. */
    fun relativeToDisplay(q: Int, displayTurns: Int): Int = (q + displayTurns).mod(4)

    /** Whether the saved photo is a portrait picture when the window is [windowPortrait] and the phone is held [q] turns round. */
    fun photoPortrait(windowPortrait: Boolean, q: Int): Boolean = windowPortrait xor (q.mod(2) == 1)

    /** A point of the saved photo's frame, as a point of the window: the phone turned clockwise puts the photo's top on the window's left. */
    fun point(x: Float, y: Float, q: Int): Pair<Float, Float> = when (q.mod(4)) {
        0 -> x to y
        1 -> y to (1 - x)
        2 -> (1 - x) to (1 - y)
        else -> (1 - y) to x
    }

    /** [guides] (built for the saved photo's frame) laid onto the window for [q]. Rings keep their size: the shorter side is the same. */
    fun onWindow(guides: List<Guide>, q: Int): List<Guide> {
        if (q.mod(4) == 0) return guides
        fun p(x: Float, y: Float) = point(x, y, q)
        return guides.map { g ->
            when (g) {
                is Guide.Line -> { val a = p(g.x1, g.y1); val b = p(g.x2, g.y2); g.copy(x1 = a.first, y1 = a.second, x2 = b.first, y2 = b.second) }
                is Guide.Ring -> { val c = p(g.cx, g.cy); g.copy(cx = c.first, cy = c.second) }
                is Guide.Box -> { val a = p(g.left, g.top); val b = p(g.right, g.bottom); Guide.Box(min(a.first, b.first), min(a.second, b.second), max(a.first, b.first), max(a.second, b.second)) }
                is Guide.Shade -> { val a = p(g.left, g.top); val b = p(g.right, g.bottom); Guide.Shade(min(a.first, b.first), min(a.second, b.second), max(a.first, b.first), max(a.second, b.second)) }
                is Guide.Curve -> g.copy(points = g.points.map { (x, y) -> p(x, y) })
                is Guide.Mark -> { val c = p(g.cx, g.cy); g.copy(cx = c.first, cy = c.second) }
                is Guide.Label -> { val c = p(g.x, g.y); g.copy(x = c.first, y = c.second) }
            }
        }
    }

    /** The angle, in degrees clockwise on the screen, to draw the level line at: a vertical line when held sideways, tilted against the [roll]. */
    fun levelLineAngle(roll: Float, q: Int): Float = 90f * (q.mod(2)) - roll
}

/** The level tick (GEAR 5.24A.2): fires once on entering level, and not again until the roll has gone past [LEAVE] and come back. */
class LevelWatch {
    private var inside = false

    /** True exactly when [roll] has just become level. */
    fun update(roll: Float?): Boolean {
        if (roll == null) { inside = false; return false }
        val a = abs(roll)
        if (!inside && a <= ENTER) { inside = true; return true }
        if (inside && a > LEAVE) inside = false
        return false
    }

    companion object {
        const val ENTER = CameraLevel.LEVEL_WITHIN
        const val LEAVE = 1.5f
    }
}
