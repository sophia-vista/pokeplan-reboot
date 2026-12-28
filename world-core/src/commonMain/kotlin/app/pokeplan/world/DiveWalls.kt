package app.pokeplan.world

object DiveWalls {
    const val ACROSS = 8
    val count = WallPieces.BY_ROW.masks.size

    fun piece(wall: (Int, Int) -> Boolean): Int = WallPieces.BY_ROW.piece(wall)
}
