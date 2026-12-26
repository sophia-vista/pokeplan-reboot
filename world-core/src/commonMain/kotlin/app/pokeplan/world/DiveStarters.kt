package app.pokeplan.world

import kotlin.random.Random

object DiveStarters {
    const val OFFERED = 3

    val pool = listOf(
        1, 4, 7,
        152, 155, 158,
        252, 255, 258,
        387, 390, 393,
        495, 498, 501,
        650, 653, 656,
        722, 725, 728,
        810, 813, 816,
        906, 909, 912,
    )

    fun offer(progress: DiveProgress, seed: Long): DiveProgress =
        if (progress.offer.size == OFFERED) progress else progress.copy(offer = pool.shuffled(Random(seed)).take(OFFERED))

    fun taken(progress: DiveProgress): DiveProgress = progress.copy(offer = emptyList())
}
