package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.world.maisonAct
import app.pokeplan.app.world.maisonSettle
import app.pokeplan.core.pokemon.Items
import app.pokeplan.world.DuelAction
import app.pokeplan.world.DuelIntent
import app.pokeplan.world.Maison
import app.pokeplan.world.MaisonChallenge
import app.pokeplan.world.MaisonLine
import app.pokeplan.world.MaisonStyle
import app.pokeplan.world.MaisonTeams
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.TimeZone

class MaisonStoreTest {
    private fun store() = GameStore(MemoryStorage(), { 1_700_000_000_000L }, TimeZone.UTC, Random(5)).also { it.start("Red", 25) }

    @Test
    fun diancieJoinsThePcOnceWhenTheWallIsFull() {
        val s = store()
        s.maisonSettle(true)
        val had = s.data.player.pokemon.size
        val wall = s.maisonAct {
            it.copy(superBest = MaisonLine.entries.associateWith { Maison.LINE_TROPHY }, styleBest = MaisonStyle.entries.associateWith { Maison.STYLE_TROPHY })
        }
        assertTrue(wall.diancie)
        assertEquals(had + 1, s.data.player.pokemon.size)
        assertEquals(Maison.DIANCIE, s.data.player.pokemon.last().speciesId)
        s.maisonAct { it.copy(charge = 1) }
        s.maisonSettle(true)
        assertEquals(had + 1, s.data.player.pokemon.size)
    }

    @Test
    fun aBorrowedCopyNeverChangesYourPokemon() {
        val s = store()
        val before = s.data.player
        s.maisonSettle(true)
        s.maisonAct { Maison.setTeam(it, MaisonLine.SINGLES, MaisonTeams.suggest(it, MaisonLine.SINGLES, s.data.player.pokemon)) }
        assertEquals(before.pokemon, s.data.player.pokemon)
        assertEquals(before.coins, s.data.player.coins)
        assertEquals(before.inventory, s.data.player.inventory)
    }

    @Test
    fun aChallengerWinPaysItsPrizeAndFirstRecruitOnce() {
        val s = store()
        s.maisonSettle(true)
        s.maisonAct { MaisonChallenge.start(it.copy(duelWins = 1), false, Items.BOTTLE_CAP) }
        assertEquals(0L, s.data.world.battlePoints)
        val had = s.data.player.pokemon.size
        val caps = s.data.player.inventory[Items.BOTTLE_CAP]
        val state = s.maisonAct {
            val duel = it.duel!!
            MaisonChallenge.act(it.copy(duel = duel.copy(foeHp = listOf(1, 0, 0), intent = DuelIntent.STRIKE)), DuelAction.ATTACK)
        }
        assertTrue(state.duel!!.won)
        assertEquals(caps + 1, s.data.player.inventory[Items.BOTTLE_CAP])
        assertEquals(had + 1, s.data.player.pokemon.size)
        assertEquals(0, state.passes)
        s.maisonAct { MaisonChallenge.act(it, DuelAction.ATTACK) }
        assertEquals(6L, s.data.world.battlePoints)
        assertEquals(caps + 1, s.data.player.inventory[Items.BOTTLE_CAP])
        assertEquals(had + 1, s.data.player.pokemon.size)
    }
}
