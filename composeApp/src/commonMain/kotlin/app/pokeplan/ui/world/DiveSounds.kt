package app.pokeplan.ui.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.battle.BattleSounds
import app.pokeplan.world.DiveAct
import app.pokeplan.world.DiveMoves
import app.pokeplan.world.DiveNote
import app.pokeplan.world.DiveRun
import app.pokeplan.world.DiveState
import app.pokeplan.world.DiveStatus
import app.pokeplan.world.grid.REGULAR

internal object DiveSounds {
    private fun strength(act: DiveAct): Double? = act.hits.maxOfOrNull { strength(act.move, it.species) }

    private fun strength(move: Int, target: Int): Double =
        if (move == REGULAR) 1.0 else Dex.move(move)?.let { DiveMoves.against(it.type, target) } ?: 1.0

    private fun sound(strength: Double): Sfx? = BattleSounds.of(null, fainted = false, landed = true, strength = strength)

    fun hit(acts: List<DiveAct>): Sfx? = acts.mapNotNull(::strength).maxOrNull()?.let(::sound)

    fun hits(play: DivePlay): List<Pair<Int, Sfx>> = play.beats.mapNotNull { beat -> hit(listOf(beat.act))?.let { beat.hurtAt to it } }

    fun result(before: DiveState?, after: DiveState): Sfx? {
        val news = before == null || after.turn != before.turn || after.floor != before.floor || after.note != before.note
        return when {
            after.status == DiveStatus.CLEARED || (after.atStairs && after.floor == DiveRun.WIN_FLOOR && before?.atStairs == false) -> Sfx.MISSION_SUCCESS
            after.status == DiveStatus.FAINTED -> Sfx.BATTLE_LOST
            news && after.note == DiveNote.LEVEL -> Sfx.LEVEL_UP
            news && after.note == DiveNote.VAULT || before != null && after.treasure > before.treasure -> Sfx.TREASURE
            news && (after.note == DiveNote.HOUSE || after.note == DiveNote.SHOP_THIEF) -> Sfx.SURPRISE
            after.note == DiveNote.SHOP_PAID && (news || after.poke < before.poke) -> Sfx.BOUGHT
            else -> null
        }
    }
}
