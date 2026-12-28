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
    LOW("Your health is low. What now?"),
    GUARD("Something strong guards a chest."),
    SHOP("Welcome! Welcome! ♪"),
}

@Serializable
data class DiveAsk(val kind: DiveAskKind, val species: Int = 0)

data class DiveOption(val title: String, val does: String, val kind: DiveKind? = null, val species: Int = 0)

object DiveEvents {
    const val MOST_ALLIES = 2
    const val JOIN_ODDS = 8
    const val WELCOME_ODDS = 4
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
            state.asks.none { it.kind == DiveAskKind.JOIN } && Random(state.seed * 97 + state.floor * 1_000L + state.beaten).nextInt(if (DivePerks.rank(state, DivePerk.WELCOME) > 0) WELCOME_ODDS else JOIN_ODDS) == 0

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
            DiveAskKind.LOW -> low(state).map { it.first }
            DiveAskKind.GUARD -> guard(state, ask.species).map { it.first }
            DiveAskKind.SHOP -> shop(state).map { it.first }
        }
    }

    private fun low(state: DiveState): List<Pair<DiveOption, (DiveState) -> DiveState>> {
        val apples = state.bag.count { it == DiveKind.APPLE }
        val near = state.foes.count { !it.asleep && DeepDive.visible(state, it.spot) }
        val boss = state.foes.any { it.boss }
        return listOfNotNull(
            (DiveOption("Eat an Apple", "${DeepDive.APPLE_HEAL} health back. " + if (apples == 1) "It is your last one" else "You have $apples", DiveKind.APPLE) to { s: DiveState -> eat(s) }).takeIf { apples > 0 },
            (DiveOption("Throw a Pebble", "${DeepDive.PEBBLE_DAMAGE} damage to the nearest foe", DiveKind.PEBBLE) to { s: DiveState -> toss(s) }).takeIf { boss && DiveKind.PEBBLE in state.bag },
            (DiveOption("Run for the stairs", "No more fights or loot on this floor") to { s: DiveState -> s.copy(fleeing = true) }).takeIf { !boss },
            DiveOption("Fight on", if (near == 1) "One foe left in sight" else "$near foes in sight", species = state.foes.firstOrNull { !it.asleep && DeepDive.visible(state, it.spot) }?.species ?: 0) to { s: DiveState -> s },
        )
    }

    private fun guard(state: DiveState, species: Int): List<Pair<DiveOption, (DiveState) -> DiveState>> = listOfNotNull(
        DiveOption("Fight ${name(species)}", "Hard. The chest holds an upgrade", species = species) to { s: DiveState -> s.copy(heed = DiveHeed.FIGHT) },
        DiveOption("Go around it", "Safe, and the chest stays shut") to { s: DiveState -> s.copy(heed = DiveHeed.PASS) },
        (DiveOption("Throw a Pebble first", "It wakes up hurt. Uses 1 Pebble", DiveKind.PEBBLE) to { s: DiveState -> toss(s.copy(heed = DiveHeed.FIGHT), DeepDive.KEEPER_ID) }).takeIf { DiveKind.PEBBLE in state.bag },
    )

    private fun shop(state: DiveState): List<Pair<DiveOption, (DiveState) -> DiveState>> {
        val wares = state.items.filter { it.price > 0 }.distinctBy { it.kind }
        val offers = wares.filter { it.price <= state.poke && (it.kind == DiveKind.GUMMI || state.bag.size < state.bagSize) }.map { item ->
            DiveOption(item.kind.title, "${item.price} Poké. ${item.kind.does}", item.kind) to { s: DiveState -> buy(s, item) }
        }
        return offers + listOfNotNull(
            (DiveOption("Take it all and run", "${DeepDive.GUARDS} Kecleon will chase you", species = DeepDive.KECLEON) to { s: DiveState -> DeepDive.steal(s) }).takeIf { wares.isNotEmpty() },
            DiveOption("Move on", "Come back another time") to { s: DiveState -> s },
        )
    }

    private fun buy(state: DiveState, item: DiveItem): DiveState {
        val paid = state.copy(poke = state.poke - item.price, items = state.items - item, note = DiveNote.SHOP_PAID)
        val held = if (item.kind == DiveKind.GUMMI) paid.copy(gummis = paid.gummis + 1) else paid.copy(bag = paid.bag + item.kind)
        return if (held.items.any { it.price > 0 }) held.copy(asks = listOf(DiveAsk(DiveAskKind.SHOP, DeepDive.KECLEON)) + held.asks) else held
    }

    private fun eat(state: DiveState): DiveState = DeepDive.use(state.copy(alarmed = false), state.bag.indexOf(DiveKind.APPLE))

    private fun toss(state: DiveState, at: Int? = null): DiveState = DeepDive.use(state, state.bag.indexOf(DiveKind.PEBBLE), at)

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
            DiveAskKind.LOW -> low(state)[at].second(now)
            DiveAskKind.GUARD -> guard(state, ask.species)[at].second(now)
            DiveAskKind.SHOP -> shop(state)[at].second(now)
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
