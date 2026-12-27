package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import kotlin.random.Random
import kotlinx.serialization.Serializable

@Serializable
data class DiveAlly(val unit: DiveUnit, val moves: List<Int> = emptyList(), val pp: List<Int> = emptyList())

@Serializable
enum class DiveAskKind(val title: String) {
    EVOLVE("The evolution chamber glows"),
    JOIN("It wants to join you"),
    SPRING("A clear spring"),
    STRAY("A lost Pokémon"),
    CHEST("A sealed chest"),
    STONE("A humming stone"),
}

@Serializable
data class DiveAsk(val kind: DiveAskKind, val species: Int = 0)

data class DiveOption(val title: String, val does: String)

object DiveEvents {
    const val MOST_ALLIES = 2
    const val JOIN_ODDS = 8
    const val EVOLVE_UNTIL = 10
    const val GROW_HP = 20
    const val STONE_HUNGER = 30
    const val CHEST_PER_FLOOR = 20
    const val STRAY_PER_FLOOR = 8
    private val found = listOf(DiveAskKind.SPRING, DiveAskKind.STRAY, DiveAskKind.CHEST, DiveAskKind.STONE)

    fun waiting(state: DiveState): DiveAsk? = state.asks.firstOrNull()?.takeIf { state.status == DiveStatus.PLAYING }

    fun evolutions(species: Int): List<Int> = Dex.evolutionsFrom(species).map { it.to }.distinct()

    fun meet(seed: Long, floor: Int, foes: List<Int>): DiveAsk {
        val random = Random(seed * 13 + floor)
        val kind = found[random.nextInt(found.size)]
        return DiveAsk(kind, if (kind == DiveAskKind.STRAY) foes[random.nextInt(foes.size)] else 0)
    }

    fun joins(state: DiveState, species: Int): Boolean =
        !state.thief && species != DeepDive.KECLEON && state.allies.size < MOST_ALLIES &&
            state.asks.none { it.kind == DiveAskKind.JOIN } && Random(state.seed * 97 + state.floor * 1_000L + state.beaten).nextInt(JOIN_ODDS) == 0

    fun options(state: DiveState): List<DiveOption> {
        val ask = waiting(state) ?: return emptyList()
        val room = state.allies.size < MOST_ALLIES
        return when (ask.kind) {
            DiveAskKind.EVOLVE -> evolutions(state.hero.species).map { DiveOption("Evolve into ${name(it)}", "For this run only") }
                .ifEmpty { listOf(DiveOption("Grow stronger", "$GROW_HP more health and an upgrade")) }
            DiveAskKind.JOIN -> listOfNotNull(
                DiveOption("Welcome ${name(ask.species)}", "It fights beside you this run").takeIf { room },
                DiveOption("Say goodbye", "Carry on as you are"),
            )
            DiveAskKind.SPRING -> listOf(DiveOption("Drink", "Full health"), DiveOption("Wash your food", "Full belly"))
            DiveAskKind.STRAY -> listOfNotNull(
                DiveOption("Take ${name(ask.species)} along", "It fights beside you this run").takeIf { room },
                DiveOption("Show it the way out", "${state.floor * STRAY_PER_FLOOR} treasure in thanks"),
            )
            DiveAskKind.CHEST -> listOf(
                DiveOption("Force it open", "${state.floor * CHEST_PER_FLOOR} treasure, a quarter of your health"),
                DiveOption("Leave it", "Nothing happens"),
            )
            DiveAskKind.STONE -> listOf(
                DiveOption("Touch it", "An upgrade, but you get hungry"),
                DiveOption("Leave it", "Nothing happens"),
            )
        }
    }

    fun choose(state: DiveState, at: Int): DiveState {
        val ask = waiting(state) ?: return state
        val options = options(state)
        if (at !in options.indices) return state
        val now = state.copy(asks = state.asks.drop(1), note = DiveNote.NONE)
        val room = state.allies.size < MOST_ALLIES
        val first = at == 0
        return when (ask.kind) {
            DiveAskKind.EVOLVE -> evolve(now, at)
            DiveAskKind.JOIN -> if (first && room) DeepDive.join(now, ask.species) else now
            DiveAskKind.SPRING ->
                if (first) now.copy(hero = now.hero.copy(hp = now.hero.maxHp, ailment = null, ailing = 0))
                else now.copy(belly = DeepDive.BELLY)
            DiveAskKind.STRAY ->
                if (first && room) DeepDive.join(now, ask.species) else now.copy(treasure = now.treasure + now.floor * STRAY_PER_FLOOR)
            DiveAskKind.CHEST -> if (!first) now else now.copy(
                treasure = now.treasure + now.floor * CHEST_PER_FLOOR,
                hero = now.hero.copy(hp = (now.hero.hp - now.hero.maxHp / 4).coerceAtLeast(1)),
            )
            DiveAskKind.STONE -> if (!first) now else now.copy(picks = now.picks + 1, belly = (now.belly - STONE_HUNGER).coerceAtLeast(0))
        }
    }

    private fun evolve(state: DiveState, at: Int): DiveState {
        val into = evolutions(state.hero.species).getOrNull(at)
            ?: return state.copy(picks = state.picks + 1, hero = state.hero.copy(hp = state.hero.hp + GROW_HP, maxHp = state.hero.maxHp + GROW_HP))
        val level = DeepDive.level(state)
        val more = (DiveStats.heroHp(into, level) - DiveStats.heroHp(state.hero.species, level)).coerceAtLeast(0)
        val hero = state.hero.copy(species = into, hp = state.hero.hp + more, maxHp = state.hero.maxHp + more)
        return DeepDive.relearn(state.copy(hero = hero, note = DiveNote.EVOLVED, noteSpecies = into))
    }

    private fun name(species: Int) = Dex.species(species).name
}
