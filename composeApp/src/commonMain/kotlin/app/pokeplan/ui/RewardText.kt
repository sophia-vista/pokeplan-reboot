package app.pokeplan.ui

import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.reward.CandyType
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.reward.Reward

fun isWorldSource(source: String): Boolean = source.startsWith("World")

enum class Acquisition { EGG, ARRIVAL, FIELD, LEDGER, HABITAT, POSTCARD, SAFARI, MET }

fun acquisitionOf(how: app.pokeplan.app.Origin.How?): Acquisition = when (how) {
    app.pokeplan.app.Origin.How.CARE_EGG -> Acquisition.ARRIVAL
    app.pokeplan.app.Origin.How.FIELD_EGG -> Acquisition.FIELD
    app.pokeplan.app.Origin.How.LEDGER_EGG -> Acquisition.LEDGER
    app.pokeplan.app.Origin.How.HABITAT_EGG -> Acquisition.HABITAT
    app.pokeplan.app.Origin.How.POSTCARD_EGG -> Acquisition.POSTCARD
    app.pokeplan.app.Origin.How.SAFARI -> Acquisition.SAFARI
    null, app.pokeplan.app.Origin.How.STARTER, app.pokeplan.app.Origin.How.FOCUS_EGG, app.pokeplan.app.Origin.How.TASK_EGG,
    app.pokeplan.app.Origin.How.POKEMON_CENTER, app.pokeplan.app.Origin.How.SAFARI_EGG, app.pokeplan.app.Origin.How.BEFRIENDED -> Acquisition.EGG
    else -> Acquisition.MET
}

private fun logPrefixes(module: LifeModule): List<String> {
    val store = app.pokeplan.app.GameStore
    return when (module) {
        LifeModule.PLAN -> listOf("")
        LifeModule.CARE -> listOf(store.CARE_LOG_PREFIX)
        LifeModule.HEAL -> listOf(store.HEAL_LOG_PREFIX)
        LifeModule.MINT -> listOf(store.MINT_LOG_PREFIX)
        LifeModule.BASE -> listOf(store.BASE_LOG_PREFIX, store.OLD_BASE_LOG_PREFIX)
        LifeModule.LINK -> listOf(store.LINK_LOG_PREFIX)
    }
}

private fun methodOfSource(source: String): PokemonMethod? =
    PokemonMethod.entries.firstOrNull { m -> logPrefixes(m.module).any { source == it + m.label } }

fun acquisitionOfSource(source: String): Acquisition {
    val method = methodOfSource(source)
    return when {
        method == PokemonMethod.POKEMON_CENTER -> Acquisition.EGG
        method == PokemonMethod.POKE_RADAR -> Acquisition.FIELD
        method != null && method.module != LifeModule.CARE -> Acquisition.MET
        source.startsWith("Quest: ") || source == app.pokeplan.app.special.SPECIAL_SOURCE || isWorldSource(source) -> Acquisition.MET
        else -> moduleAcquisition(source)
    }
}

private fun moduleAcquisition(source: String): Acquisition = when {
    source.startsWith(app.pokeplan.app.GameStore.HEAL_LOG_PREFIX) -> Acquisition.FIELD
    source.startsWith(app.pokeplan.app.GameStore.MINT_LOG_PREFIX) -> Acquisition.LEDGER
    source.startsWith(app.pokeplan.app.GameStore.BASE_LOG_PREFIX) || source.startsWith(app.pokeplan.app.GameStore.OLD_BASE_LOG_PREFIX) -> Acquisition.HABITAT
    source == app.pokeplan.app.GameStore.SAFARI_SOURCE -> Acquisition.SAFARI
    source.startsWith(app.pokeplan.app.GameStore.LINK_LOG_PREFIX) -> Acquisition.POSTCARD
    source.startsWith(app.pokeplan.app.GameStore.CARE_LOG_PREFIX) && source != app.pokeplan.app.GameStore.CARE_FRIEND_SOURCE -> Acquisition.ARRIVAL
    else -> Acquisition.EGG
}

fun rewardWhy(source: String): String {
    val gameStore = app.pokeplan.app.GameStore
    return when {
        source.startsWith("Task: ") -> "Done: " + source.removePrefix("Task: ")
        source.startsWith("Step: ") -> "For a step: " + source.removePrefix("Step: ")
        source.startsWith("Event: ") -> "For the event: " + source.removePrefix("Event: ")
        source.startsWith("Goal: ") -> "For reaching the goal: " + source.removePrefix("Goal: ")
        source.startsWith("Focus: ") -> "For focusing, " + source.removePrefix("Focus: ")
        source.startsWith(gameStore.HEAL_LOG_PREFIX) -> "For keeping up with Heal"
        source.startsWith(gameStore.MINT_LOG_PREFIX) -> "For keeping up with Mint"
        source.startsWith(gameStore.BASE_LOG_PREFIX) || source.startsWith(gameStore.OLD_BASE_LOG_PREFIX) -> "For looking after your home"
        source.startsWith(gameStore.LINK_LOG_PREFIX) -> "For keeping in touch"
        source.startsWith(gameStore.CARE_LOG_PREFIX) -> "For taking care of yourself"
        else -> source
    }
}

fun nextPokemonStep(source: String, progress: Map<String, Int>): String? {
    val store = app.pokeplan.app.GameStore
    val module = mapOf(
        store.HEAL_LOG_PREFIX to LifeModule.HEAL, store.MINT_LOG_PREFIX to LifeModule.MINT,
        store.BASE_LOG_PREFIX to LifeModule.BASE, store.OLD_BASE_LOG_PREFIX to LifeModule.BASE,
        store.LINK_LOG_PREFIX to LifeModule.LINK, store.CARE_LOG_PREFIX to LifeModule.CARE,
    ).entries.firstOrNull { source.startsWith(it.key) }?.value ?: return null
    val (method, done) = PokemonMethod.entries.filter { it.module == module }
        .mapNotNull { m -> progress[m.name]?.takeIf { it in 1 until m.needed }?.let { m to it } }
        .maxByOrNull { (m, n) -> n.toFloat() / m.needed } ?: return null
    return "Next Pokémon: ${method.label}, $done of ${method.needed} ${method.action}."
}

fun Reward.describe(source: String = ""): String = when (this) {
    is Reward.Hatched -> {
        val name = Dex.species(pokemon.speciesId).name
        when {
            isWorldSource(source) -> if (pokemon.isShiny) "A shiny $name joined you!" else "$name joined you!"
            acquisitionOfSource(source) == Acquisition.ARRIVAL -> if (pokemon.isShiny) "A shiny $name wandered over!" else "A new friend wandered over: $name!"
            acquisitionOfSource(source) == Acquisition.FIELD -> "Poké Radar found ${if (pokemon.isShiny) "a shiny " else ""}$name!"
            acquisitionOfSource(source) == Acquisition.HABITAT -> if (pokemon.isShiny) "A shiny $name dropped into your Secret Base!" else "$name dropped into your Secret Base!"
            acquisitionOfSource(source) == Acquisition.POSTCARD -> "Delibird mail brought ${if (pokemon.isShiny) "a shiny " else ""}$name!"
            acquisitionOfSource(source) == Acquisition.SAFARI -> "A Friend Safari had ${if (pokemon.isShiny) "a shiny " else ""}$name!"
            acquisitionOfSource(source) == Acquisition.LEDGER -> "Gimmighoul coins drew ${if (pokemon.isShiny) "a shiny " else ""}$name!"
            acquisitionOfSource(source) == Acquisition.MET -> if (pokemon.isShiny) "A shiny $name joined you!" else "$name joined you!"
            pokemon.isShiny -> "A shiny $name hatched!"
            fromTask -> "A Task Egg hatched: $name!"
            else -> "Your egg hatched: $name!"
        }
    }
    is Reward.Candies -> "$amount ${if (type == CandyType.SUPER) "Super" else "Exp."} ${if (amount == 1) "Candy" else "Candies"}"
    is Reward.Coins -> "$amount Poké"
    is Reward.Poke -> "$amount Poké"
    is Reward.ItemDrop -> "${Items.name(itemId)}" + if (amount > 1) " x$amount" else ""
    is Reward.Evs -> "Training: +$points"
    is Reward.Friendship -> "Friendship +$amount"
    is Reward.Exp -> "$name +$points exp"
    is Reward.Decoration -> "A new decoration"
}
