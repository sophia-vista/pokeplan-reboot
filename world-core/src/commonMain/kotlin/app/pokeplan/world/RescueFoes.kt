package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.dex.PokemonType.*
import kotlin.random.Random

class RescueTheme(val title: String, val types: List<PokemonType>, val foes: List<Int>, val bosses: List<Int>, val tiles: List<String>)

object RescueFoes {
    const val EVOLVE_BANDS = 5

    val themes = listOf(
        RescueTheme("Meadow", listOf(GRASS, NORMAL), listOf(43, 69, 187, 191, 285, 19, 161, 263, 399, 506), listOf(143, 465, 154), listOf("apple-woods", "lush-prairie")),
        RescueTheme("Shore", listOf(WATER, ICE), listOf(72, 98, 118, 129, 116, 220, 361, 363, 582, 318), listOf(130, 131, 473), listOf("drenched-bluff", "beach-cave")),
        RescueTheme("Volcano", listOf(FIRE, ROCK), listOf(74, 95, 218, 228, 322, 77, 299, 524, 636, 58), listOf(59, 248, 146), listOf("craggy-coast", "dark-hill")),
        RescueTheme("Power Plant", listOf(ELECTRIC, PSYCHIC), listOf(81, 100, 179, 309, 63, 96, 177, 325, 517, 605), listOf(145, 150, 466), listOf("amp-plains", "concealed-ruins")),
        RescueTheme("Dojo", listOf(FIGHTING, GROUND), listOf(56, 66, 27, 50, 296, 307, 328, 532, 551, 231), listOf(68, 383, 448), listOf("tiny-woods", "dusk-forest")),
        RescueTheme("Swamp", listOf(POISON, BUG), listOf(23, 41, 88, 109, 10, 13, 167, 265, 316, 543), listOf(89, 169, 212), listOf("deep-dusk-forest", "dusk-forest")),
        RescueTheme("Ruins", listOf(GHOST, DARK), listOf(92, 200, 353, 355, 302, 198, 261, 562, 624, 509), listOf(94, 359, 477), listOf("deep-sealed-ruin", "dark-hill-deep")),
        RescueTheme("Sky Peak", listOf(FLYING, DRAGON), listOf(16, 276, 396, 333, 147, 371, 443, 714, 21, 163), listOf(149, 373, 384), listOf("crystal-crossing", "lush-prairie")),
        RescueTheme("Forge", listOf(STEEL, FAIRY), listOf(35, 39, 175, 303, 304, 374, 436, 599, 209, 280), listOf(376, 36, 306), listOf("crystal-cave", "crystal-cave-deep")),
    )

    fun theme(seed: Long, teams: Int, band: Int): RescueTheme =
        themes.shuffled(Random(seed * 1009 + teams * 31 + band / themes.size))[band % themes.size]

    private fun grown(species: Int, times: Int): Int =
        if (times <= 0) species else Dex.evolutionsFrom(species).firstOrNull()?.let { grown(it.to, times - 1) } ?: species

    fun foe(seed: Long, teams: Int, floor: Int): Int {
        val band = RescueBase.band(floor)
        val theme = theme(seed, teams, band)
        return if (RescueBase.isBoss(floor)) theme.bosses[(band / themes.size + band) % theme.bosses.size]
        else grown(theme.foes[floor % theme.foes.size], (band / EVOLVE_BANDS).coerceAtMost(2))
    }
}
