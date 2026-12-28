package app.pokeplan.ui.battle

import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.Sfx
import app.pokeplan.world.AceSide
import app.pokeplan.world.AceView
import app.pokeplan.world.MaisonBattle
import app.pokeplan.world.MaisonChallenger
import app.pokeplan.world.MaisonDuel
import app.pokeplan.world.MaisonMon
import app.pokeplan.world.StadiumFight
import app.pokeplan.world.StadiumRound
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BattleSoundsTest {
    @Test
    fun theBiggestNewsOfATurnIsTheOneHeard() {
        assertEquals(Sfx.BATTLE_WON, BattleSounds.of(true, fainted = true, landed = true, strength = 2.0))
        assertEquals(Sfx.BATTLE_LOST, BattleSounds.of(false, fainted = true, landed = true, strength = 2.0))
        assertEquals(Sfx.FAINT, BattleSounds.of(null, fainted = true, landed = true, strength = 2.0))
        assertEquals(Sfx.HIT_STRONG, BattleSounds.of(null, fainted = false, landed = true, strength = 2.0))
        assertEquals(Sfx.HIT_WEAK, BattleSounds.of(null, fainted = false, landed = true, strength = 0.5))
        assertEquals(Sfx.HIT, BattleSounds.of(null, fainted = false, landed = true))
        assertNull(BattleSounds.of(null, fainted = false, landed = false, strength = 2.0))
    }

    @Test
    fun theAceTournamentHearsWhatItsOwnLinesSay() {
        fun view(foeHp: Int, vararg told: String) = AceView(told = told.toList(), mine = listOf(AceSide(hp = 90, maxhp = 100)), foe = listOf(AceSide(hp = foeHp, maxhp = 100, fainted = foeHp == 0)))
        val start = view(100)
        assertEquals(Sfx.HIT, BattleSounds.of(start, view(70, "Garchomp used Earthquake.")))
        assertEquals(Sfx.HIT_STRONG, BattleSounds.of(start, view(30, "Garchomp used Earthquake.", "It's super effective!")))
        assertEquals(Sfx.HIT_WEAK, BattleSounds.of(start, view(90, "Garchomp used Earthquake.", "It's not very effective.")))
        assertEquals(Sfx.FAINT, BattleSounds.of(start, view(0, "It's super effective!", "Foe Pikachu fainted.")))
        assertNull(BattleSounds.of(start, view(100, "It missed.")))
        assertEquals(Sfx.BATTLE_WON, BattleSounds.of(start, view(0).copy(over = true, won = true)))
        assertEquals(Sfx.BATTLE_LOST, BattleSounds.of(start, view(40).copy(over = true)))
    }

    @Test
    fun aMaisonDuelHearsTheHitTheFaintAndTheEnd() {
        val mine = Dex.defaultForm(25)
        val duel = MaisonDuel(MaisonChallenger.HIKER, 1, listOf(MaisonMon(mine.identifier)))
        val hit = if (MaisonBattle.strength(mine, Dex.defaultForm(MaisonChallenger.HIKER.team.first())) > 1.0) Sfx.HIT_STRONG else Sfx.HIT_WEAK
        assertEquals(hit, BattleSounds.of(duel, duel.copy(foeHp = listOf(900, 1000, 1000))))
        assertEquals(Sfx.HIT, BattleSounds.of(duel, duel.copy(hp = listOf(700))))
        assertEquals(Sfx.FAINT, BattleSounds.of(duel, duel.copy(foeHp = listOf(0, 1000, 1000))))
        assertEquals(Sfx.BATTLE_WON, BattleSounds.of(duel, duel.copy(foeHp = listOf(0, 0, 0))))
        assertEquals(Sfx.BATTLE_LOST, BattleSounds.of(duel, duel.copy(hp = listOf(0))))
        assertNull(BattleSounds.of(duel, duel.copy(turn = 1)))
    }

    @Test
    fun aStadiumRoundIsHeardOnce() {
        fun round(foe: Int, foeHp: Int, strength: Double) = StadiumRound(foe, 100, 120, foeHp, 60, "", false, strength)
        val fight = StadiumFight(listOf(1, 4), listOf(round(0, 30, 2.0), round(0, 0, 2.0), round(1, 50, 0.6), round(1, 50, 0.6), round(1, 0, 1.0)), won = true)
        assertEquals(listOf(Sfx.HIT_STRONG, Sfx.FAINT, Sfx.HIT_WEAK, Sfx.HIT, Sfx.BATTLE_WON), fight.rounds.indices.map { BattleSounds.of(fight, it) })
        assertNull(BattleSounds.of(fight, 5))
        assertEquals(Sfx.BATTLE_LOST, BattleSounds.of(fight.copy(won = false), 4))
    }
}
