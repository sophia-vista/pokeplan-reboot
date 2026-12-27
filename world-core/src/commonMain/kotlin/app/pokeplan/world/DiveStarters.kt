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

    const val PRICE = 200

    val partners = listOf(25, 133, 52, 54, 66, 58, 37, 231, 300, 403, 447, 744)

    fun offer(progress: DiveProgress, seed: Long): DiveProgress {
        if (progress.offer.size == OFFERED) return progress
        val first = listOfNotNull(progress.fresh.takeIf { it in progress.unlocked })
        val drawn = (pool + progress.unlocked).filter { it !in first }.shuffled(Random(seed)).take(OFFERED - first.size)
        return progress.copy(offer = first + drawn)
    }

    fun unlock(progress: DiveProgress, species: Int): DiveProgress =
        if (species !in partners || species in progress.unlocked || progress.treasure < PRICE) progress
        else progress.copy(treasure = progress.treasure - PRICE, unlocked = progress.unlocked + species, fresh = species, offer = emptyList())

    fun taken(progress: DiveProgress): DiveProgress = progress.copy(offer = emptyList(), fresh = 0)
}
