package app.pokeplan.world.story

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Johto, Hoenn and Sinnoh each have one small choice in a quiet scene and a callback in their last chapter (REP-037). */
class RegionalChoicesTest {
    private val choices = mapOf(
        "johto-2-union" to ("johto-close" to "johto-lead"),
        "hoenn-3-tide" to ("hoenn-blue" to "hoenn-share"),
        "sinnoh-4-camp" to ("sinnoh-thanks" to "sinnoh-bite"),
    )
    private val callbacks = mapOf(
        "johto-5-ascent" to ("johto-close" to "johto-lead"),
        "hoenn-5-climb" to ("hoenn-blue" to "hoenn-share"),
        "sinnoh-5-home" to ("sinnoh-thanks" to "sinnoh-bite"),
    )

    @Test
    fun theChoiceOffersTwoFlagsAndTheDefaultTakesTheFirst() {
        choices.forEach { (id, flags) ->
            val scene = StoryCatalog.scene(id)!!
            val choice = scene.events.filterIsInstance<SceneEvent.Choice>().single()
            assertEquals(listOf(flags.first, flags.second), choice.options.map { it.flag }, id)
            val end = SceneState.finalOf(scene)
            assertTrue(flags.first in end.flags && flags.second !in end.flags, id)
            assertTrue(flags.second in SceneState.start(scene, setOf(flags.second)).flags, id)
        }
    }

    @Test
    fun theLastChapterOnlyAnswersTheFlagTheChoiceSet() {
        callbacks.forEach { (id, flags) ->
            val scene = StoryCatalog.scene(id)!!
            val branches = scene.events.filterIsInstance<SceneEvent.Branch>().map { it.flag }
            assertEquals(listOf(flags.first, flags.second), branches, id)
        }
        assertTrue(StoryCatalog.problems().isEmpty())
    }
}
