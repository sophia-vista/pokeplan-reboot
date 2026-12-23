package app.pokeplan.world.story

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RegionalChoicesTest {
    private val choices = mapOf(
        "johto-2-union" to ("johto-close" to "johto-lead"),
        "hoenn-3-tide" to ("hoenn-blue" to "hoenn-share"),
        "sinnoh-4-camp" to ("sinnoh-thanks" to "sinnoh-bite"),
        "unova-3-camp" to ("unova-tight" to "unova-loose"),
        "kalos-2-story" to ("kalos-first" to "kalos-galette"),
        "alola-1-iki" to ("alola-wear" to "alola-share"),
        "galar-1-camp" to ("galar-berry" to "galar-fire"),
        "paldea-1-dusk" to ("paldea-suits" to "paldea-safe"),
        "hisui-1-village" to ("hisui-stew" to "hisui-glad"),
    )
    private val callbacks = mapOf(
        "johto-5-ascent" to ("johto-close" to "johto-lead"),
        "hoenn-5-climb" to ("hoenn-blue" to "hoenn-share"),
        "sinnoh-5-home" to ("sinnoh-thanks" to "sinnoh-bite"),
        "unova-5-end" to ("unova-tight" to "unova-loose"),
        "kalos-5-end" to ("kalos-first" to "kalos-galette"),
        "alola-5-malasada" to ("alola-wear" to "alola-share"),
        "galar-5-dawn" to ("galar-berry" to "galar-fire"),
        "paldea-5-steps" to ("paldea-suits" to "paldea-safe"),
        "hisui-5-ledger" to ("hisui-stew" to "hisui-glad"),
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
