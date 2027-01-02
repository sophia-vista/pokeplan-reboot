package app.pokeplan.ui

enum class SpriteShadow(val rows: IntArray) {
    SMALL(intArrayOf(6, 8, 8, 6)),
    MEDIUM(intArrayOf(6, 12, 14, 14, 12, 6)),
    LARGE(intArrayOf(8, 16, 20, 22, 22, 20, 16, 8));

    val half: Int get() = rows.size / 2

    companion object {
        private const val SLIM = 14
        private const val BROAD = 36

        fun under(width: Int): SpriteShadow = if (width < SLIM) SMALL else if (width <= BROAD) MEDIUM else LARGE
    }
}

class Ground internal constructor(val shadow: SpriteShadow, val rest: Int, private val xs: IntArray, private val ups: IntArray) {
    val points: Int get() = xs.size
    val x: Int get() = xs[0]
    val up: Int get() = ups[0]
    val raised: Int get() = rest - up

    fun right(frame: Int): Int = xs[frame.coerceIn(xs.indices)] - x

    fun down(frame: Int): Int = up - ups[frame.coerceIn(ups.indices)]

    companion object {
        internal val SHEETS = listOf(
            "pmd", "pmd/sleep", "pmd/eat", "pmd/hop", "pmd/walk-down", "pmd/walk-side", "pmd/walk-up", "pmd/walk-diag-down", "pmd/walk-diag-up",
            "pmd/idle-side", "pmd/idle-up", "pmd/hurt", "pmd/hurt-side", "pmd/rotate", "pmd/wake", "pmd/pose", "pmd/deep-breath",
            "pmd/attack", "pmd/attack-side", "pmd/attack-up",
        )

        fun rows(text: String): Map<Int, String> = text.lineSequence().filter { '\t' in it }.associate { it.substringBefore('\t').toInt() to it.substringAfter('\t') }

        fun of(row: String, dir: String): Ground? {
            val cells = row.split('\t')
            val shadow = SpriteShadow.entries.getOrNull(cells[0].toIntOrNull() ?: return null) ?: return null
            fun points(sheet: Int) = cells.getOrNull(sheet + 2)?.takeIf { it.isNotEmpty() }?.split(';')?.map { it.split(',') }
            val feet = cells.getOrNull(1)?.toIntOrNull() ?: return null
            val here = SHEETS.indexOf(dir).takeIf { it >= 0 }?.let(::points) ?: return null
            return Ground(shadow, maxOf(shadow.half, feet), here.map { it[0].toInt() }.toIntArray(), here.map { it[1].toInt() }.toIntArray())
        }

        fun under(width: Int): Ground = SpriteShadow.under(width).let { Ground(it, it.half, intArrayOf(width / 2), intArrayOf(it.half)) }
    }
}

data class HeadPoint(val dx2: Int, val up: Int) {
    fun aboveGround(width: Int, ground: Ground): HeadPoint = HeadPoint(dx2 + width - 2 * ground.x, up + ground.raised)
}

class Footing internal constructor(val left: Int, val top: Int, val shadowX: Int, val shadowY: Int)

fun footing(ground: Ground, height: Int, frame: Int, centreX: Int, line: Int, scale: Int, reach: Int = Int.MAX_VALUE): Footing {
    val down = ground.down(frame)
    val held = if (down <= 0) 0 else (down - reach / scale).coerceAtLeast(0)
    val left = centreX - ground.x * scale
    val top = line - (height + ground.raised + held) * scale
    return Footing(left, top, left + (ground.x + ground.right(frame)) * scale, line - (ground.rest - down + held) * scale)
}

fun lineInside(line: Int, bottom: Int, ground: Ground, scale: Int): Int = minOf(line, bottom + ground.raised * scale)

fun halfPixel(scenePixel: Int): Int = (scenePixel + 1) / 2

fun olderPixel(scenePixel: Int, boxPx: Float, width: Int, height: Int): Int =
    minOf(halfPixel(scenePixel), (boxPx / maxOf(width, height)).toInt()).coerceAtLeast(1)

fun olderFooting(width: Int, height: Int, centreX: Int, line: Int, scale: Int, scenePixel: Int): Footing =
    Footing(centreX - width * scale / 2, line - height * scale, centreX, line - olderShadow(width, scale, scenePixel).half * scenePixel)

fun olderShadow(width: Int, scale: Int, scenePixel: Int): SpriteShadow = SpriteShadow.under(width * scale / scenePixel)

fun standingCentre(boxWidth: Int, width: Int, ground: Ground, scale: Int): Int {
    val spare = boxWidth - width * scale
    val left = if (spare <= 0) spare / 2 else (boxWidth / 2 - ground.x * scale).coerceIn(0, spare)
    return left + ground.x * scale
}
