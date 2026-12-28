package app.pokeplan.ui.world

import app.pokeplan.core.dex.PokemonType
import app.pokeplan.ui.theme.Pixel
import kotlin.test.Test
import kotlin.test.assertEquals

class TeamPickerTest {
    private fun face(name: String, species: String, level: Int, vararg types: PokemonType) =
        TeamFace(name, 1, false, name, species, types.toList(), level)

    private val faces = listOf(
        face("Zap", "Pikachu", 12, PokemonType.ELECTRIC),
        face("gengar", "Gengar", 40, PokemonType.GHOST, PokemonType.POISON),
        face("Ember", "Charizard", 36, PokemonType.FIRE, PokemonType.FLYING),
    )

    private fun names(sort: TeamSort = TeamSort.BEST, type: PokemonType? = null, query: String = "") = teamFound(faces, sort, type, query).map { it.name }

    @Test
    fun theFirstOrderIsTheGamesOwnAndTheOthersSort() {
        assertEquals(listOf("Zap", "gengar", "Ember"), names())
        assertEquals(listOf("gengar", "Ember", "Zap"), names(TeamSort.LEVEL))
        assertEquals(listOf("Ember", "gengar", "Zap"), names(TeamSort.NAME))
    }

    @Test
    fun aTypeOrANicknameOrASpeciesNarrowsTheGrid() {
        assertEquals(listOf("gengar"), names(type = PokemonType.POISON))
        assertEquals(listOf("Zap"), names(query = " pika "))
        assertEquals(listOf("Ember"), names(query = "EMB"))
        assertEquals(emptyList(), names(type = PokemonType.WATER))
    }

    @Test
    fun healthTurnsYellowUnderHalfAndRedUnderAQuarter() {
        assertEquals(Pixel.Green, healthColor(0.5f))
        assertEquals(Pixel.Warning, healthColor(0.49f))
        assertEquals(Pixel.Warning, healthColor(0.25f))
        assertEquals(Pixel.Danger, healthColor(0.24f))
    }
}
