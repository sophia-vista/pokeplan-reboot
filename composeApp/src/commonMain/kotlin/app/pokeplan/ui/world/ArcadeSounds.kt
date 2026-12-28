package app.pokeplan.ui.world

import app.pokeplan.ui.Sfx
import app.pokeplan.world.BallMerge
import app.pokeplan.world.GuessThePokemon
import app.pokeplan.world.SoundMemory
import app.pokeplan.world.SpriteMemory
import app.pokeplan.world.VoltorbFlip
import app.pokeplan.world.WordGuess

internal object ArcadeSounds {
    fun answer(right: Boolean): Sfx = if (right) Sfx.GOOD_MARK else Sfx.WRONG

    fun flip(before: VoltorbFlip.Round, after: VoltorbFlip.Round): Sfx? = when {
        after.flipped == before.flipped && after.hitVoltorb == before.hitVoltorb -> null
        after.hitVoltorb -> Sfx.VOLTORB
        else -> Sfx.CARD
    }

    fun flip(before: SpriteMemory.Board, after: SpriteMemory.Board): Sfx? = when {
        after == before -> null
        after.matched.size > before.matched.size -> Sfx.GOOD_MARK
        else -> Sfx.CARD
    }

    fun merge(before: BallMerge.Board, after: BallMerge.Board): Sfx? =
        if (after.moves != before.moves && after.slides.any { it.merged }) Sfx.BALLS_MERGED else null

    fun echo(check: SoundMemory.Check): Sfx? = if (check == SoundMemory.Check.MORE) null else answer(check == SoundMemory.Check.DONE)

    fun word(answer: String, guesses: List<String>): Sfx? = when {
        guesses.lastOrNull() == answer -> Sfx.GOOD_MARK
        guesses.size >= WordGuess.TRIES -> Sfx.WRONG
        else -> null
    }

    fun guess(round: GuessThePokemon.Round): Sfx? = if (round.over) answer(round.won) else null
}
