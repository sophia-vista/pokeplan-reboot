package app.pokeplan.world

class WallPieces(private val around: List<Pair<Int, Int>>) {
    private fun bit(dx: Int, dy: Int): Int = 1 shl around.indexOf(dx to dy)

    private val corners = around.filter { (dx, dy) -> dx != 0 && dy != 0 }.map { (dx, dy) -> bit(dx, dy) to (bit(dx, 0) or bit(0, dy)) }

    private fun reduce(mask: Int): Int = corners.fold(mask) { left, (corner, sides) -> if (left and sides == sides) left else left and corner.inv() }

    val masks: List<Int> = (0..255).map(::reduce).distinct().sorted()

    private val pieces = IntArray(256) { masks.indexOf(reduce(it)) }

    fun piece(same: (Int, Int) -> Boolean): Int {
        var mask = 0
        around.forEachIndexed { i, (dx, dy) -> if (same(dx, dy)) mask = mask or (1 shl i) }
        return pieces[mask]
    }

    companion object {
        val BY_ROW = WallPieces(listOf(-1 to -1, 0 to -1, 1 to -1, -1 to 0, 1 to 0, -1 to 1, 0 to 1, 1 to 1))
        val CLOCKWISE = WallPieces(listOf(0 to -1, 1 to -1, 1 to 0, 1 to 1, 0 to 1, -1 to 1, -1 to 0, -1 to -1))
    }
}
