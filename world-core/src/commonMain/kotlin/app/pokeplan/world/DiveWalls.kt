package app.pokeplan.world

object DiveWalls {
    const val ACROSS = 8
    private val neighbours = listOf(-1 to -1, 0 to -1, 1 to -1, -1 to 0, 1 to 0, -1 to 1, 0 to 1, 1 to 1)
    private val corners = listOf(Triple(0, 1, 3), Triple(2, 1, 4), Triple(5, 6, 3), Triple(7, 6, 4))

    private fun reduce(mask: Int): Int = corners.fold(mask) { left, (corner, a, b) ->
        if (mask shr a and 1 == 1 && mask shr b and 1 == 1) left else left and (1 shl corner).inv()
    }

    private val order = (0..255).map(::reduce).distinct().sorted()
    val count = order.size

    fun piece(wall: (Int, Int) -> Boolean): Int {
        var mask = 0
        neighbours.forEachIndexed { i, (dx, dy) -> if (wall(dx, dy)) mask = mask or (1 shl i) }
        return order.indexOf(reduce(mask))
    }
}
