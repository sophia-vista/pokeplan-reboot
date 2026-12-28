package app.pokeplan.ui.battle

import app.pokeplan.ui.Sfx
import app.pokeplan.world.AceView
import app.pokeplan.world.MaisonChallenge
import app.pokeplan.world.MaisonDuel
import app.pokeplan.world.StadiumFight
import app.pokeplan.world.VillagePhase
import app.pokeplan.world.VillageRun

object BattleSounds {
    fun of(won: Boolean?, fainted: Boolean, landed: Boolean, strength: Double = 1.0): Sfx? = when {
        won == true -> Sfx.BATTLE_WON
        won == false -> Sfx.BATTLE_LOST
        fainted -> Sfx.FAINT
        !landed -> null
        strength > 1.0 -> Sfx.HIT_STRONG
        strength < 1.0 -> Sfx.HIT_WEAK
        else -> Sfx.HIT
    }

    fun of(before: AceView?, after: AceView): Sfx? {
        val old = before?.let { it.mine + it.foe }.orEmpty()
        val new = after.mine + after.foe
        val hurt = old.size == new.size && new.indices.any { new[it].hp < old[it].hp }
        val strength = if (STRONG in after.told) 2.0 else if (WEAK in after.told) 0.5 else 1.0
        return of(after.won.takeIf { after.over }, new.count { it.fainted } > old.count { it.fainted }, hurt, strength)
    }

    fun of(before: MaisonDuel, after: MaisonDuel): Sfx? {
        val struck = after.foeHp.sum() < before.foeHp.sum()
        val fainted = (after.hp + after.foeHp).count { it <= 0 } > (before.hp + before.foeHp).count { it <= 0 }
        return of(
            after.won.takeIf { after.over }, fainted, struck || after.hp.sum() < before.hp.sum(),
            if (struck) MaisonChallenge.strength(before) else 1.0,
        )
    }

    fun of(fight: StadiumFight, shown: Int): Sfx? {
        val round = fight.rounds.getOrNull(shown) ?: return null
        val before = fight.rounds.getOrNull(shown - 1)
        val struck = round.foeHp < (before?.foeHp?.takeIf { before.foe == round.foe } ?: round.foeMax)
        return of(fight.won.takeIf { shown == fight.rounds.lastIndex }, round.foeHp == 0, true, if (struck) round.strength else 1.0)
    }

    fun of(before: VillageRun?, after: VillageRun): Sfx? = when {
        after.phase == VillagePhase.WON -> Sfx.BATTLE_WON
        after.phase == VillagePhase.LOST -> Sfx.BATTLE_LOST
        before != null && after.gate < before.gate -> Sfx.GATE_HIT
        else -> null
    }

    private const val STRONG = "It's super effective!"
    private const val WEAK = "It's not very effective."
}
