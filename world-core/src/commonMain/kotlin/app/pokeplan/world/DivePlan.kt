package app.pokeplan.world

import app.pokeplan.core.dex.Dex

enum class DiveStance(val title: String, val does: String, val deals: Double, val takes: Double) {
    CLOSE("Close in", "hits harder, gets hurt more", 1.15, 1.1),
    AWAY("Keep away", "gets hurt less, hits softer", 0.9, 0.75),
    SAVE("Save moves", "keeps moves for strong foes", 1.0, 1.0),
}

enum class DivePrep(val title: String, val does: String) {
    REST("Rest", "Full health"),
    TRAIN("Train", "1 upgrade"),
    SEARCH("Search", "2 items"),
}

object DivePlan {
    private val spoils = listOf(DiveKind.APPLE, DiveKind.PEBBLE)

    fun boss(state: DiveState): Int = DiveRun.places[DiveRun.place(state.seed, state.floor + 1, state.after)].boss

    fun ready(state: DiveState, prep: DivePrep): DiveState = when (prep) {
        DivePrep.REST -> state.copy(hero = state.hero.copy(hp = state.hero.maxHp, ailment = null, ailing = 0))
        DivePrep.TRAIN -> state.copy(picks = state.picks + 1)
        DivePrep.SEARCH -> state.copy(bag = (state.bag + spoils).take(maxOf(state.bagSize, state.bag.size)))
    }

    fun first(state: DiveState, slot: Int): DiveState {
        val move = state.moves.getOrNull(slot) ?: return state
        return state.copy(first = if (state.first == move) 0 else move)
    }

    fun scout(state: DiveState): List<String> {
        val boss = boss(state)
        val mine = DeepDive.attacks(state)
        val own = Dex.defaultForm(state.hero.species).types
        val hard = mine.filter { DiveMoves.against(it.type, boss) > 1.0 }.maxByOrNull { it.power * DiveMoves.against(it.type, boss) }
        val weak = own.firstOrNull { type -> mine.any { it.type == type } && DiveMoves.against(type, boss) < 1.0 }
        val sick = mine.any { it.type == weak && it.ailment != null && it.ailment != DiveAilment.PARALYSE }
        val far = mine.filter { it.range == DiveRange.LINE || it.range == DiveRange.ROOM }.maxByOrNull { it.power * DiveMoves.against(it.type, boss) }
        return listOfNotNull(
            reach(DiveMoves.attack(DiveMoves.signature(boss))?.range ?: DiveRange.FRONT),
            when {
                hard != null -> "${hard.name} hits it hard" + if (hard == far) ", even from far" else ""
                weak != null -> "Your ${weak.name.lowercase()} is weak here" + if (sick) ", but ailments still work" else ""
                else -> "None of your moves hit it hard"
            },
            far?.takeIf { it != hard }?.let { "${it.name} reaches it from far" },
        )
    }

    private fun reach(range: DiveRange): String = when (range) {
        DiveRange.FRONT, DiveRange.CORNER -> "It hits one square ahead"
        DiveRange.NEAR -> "It hits two squares ahead"
        DiveRange.LINE -> "It hits in a straight line"
        DiveRange.AROUND -> "It hits everyone beside it"
        DiveRange.ROOM -> "It hits the whole room"
    }
}
