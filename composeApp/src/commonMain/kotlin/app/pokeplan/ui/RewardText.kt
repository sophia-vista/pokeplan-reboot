package app.pokeplan.ui

import app.pokeplan.app.Origin
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.reward.CandyType
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.reward.Reward

fun isWorldSource(source: String): Boolean = source.startsWith("World")

enum class Acquisition { EGG, ARRIVAL, FIELD, LEDGER, HABITAT, POSTCARD, SAFARI, MET }

fun acquisitionOf(how: Origin.How?): Acquisition = when (how) {
    Origin.How.CARE_EGG -> Acquisition.ARRIVAL
    Origin.How.FIELD_EGG -> Acquisition.FIELD
    Origin.How.LEDGER_EGG -> Acquisition.LEDGER
    Origin.How.HABITAT_EGG -> Acquisition.HABITAT
    Origin.How.POSTCARD_EGG -> Acquisition.POSTCARD
    Origin.How.SAFARI -> Acquisition.SAFARI
    null, Origin.How.STARTER, Origin.How.FOCUS_EGG, Origin.How.TASK_EGG,
    Origin.How.POKEMON_CENTER, Origin.How.SAFARI_EGG, Origin.How.BEFRIENDED -> Acquisition.EGG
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

private val recruitSources = mapOf(
    "rescue-base" to "Rescue Base",
    "deep-dive" to "Guild Expedition",
    "maison-challenger" to "Battle Maison",
)

fun rewardSourceLabel(source: String): String = recruitSources[source] ?: source

fun acquisitionOfSource(source: String, how: Origin.How? = null): Acquisition {
    if (how != null) return acquisitionOf(how)
    val method = methodOfSource(source)
    return when {
        method == PokemonMethod.POKEMON_CENTER -> Acquisition.EGG
        method == PokemonMethod.POKE_RADAR -> Acquisition.FIELD
        method != null && method.module != LifeModule.CARE -> Acquisition.MET
        source.startsWith("Quest: ") || source == app.pokeplan.app.special.SPECIAL_SOURCE || isWorldSource(source) -> Acquisition.MET
        else -> moduleAcquisition(source)
    }
}

private val planEggSources = setOf("Focus", "Task", "Step", "Goal", "Event")

private fun moduleAcquisition(source: String): Acquisition = when {
    source.startsWith(app.pokeplan.app.GameStore.HEAL_LOG_PREFIX) -> Acquisition.FIELD
    source.startsWith(app.pokeplan.app.GameStore.MINT_LOG_PREFIX) -> Acquisition.LEDGER
    source.startsWith(app.pokeplan.app.GameStore.BASE_LOG_PREFIX) || source.startsWith(app.pokeplan.app.GameStore.OLD_BASE_LOG_PREFIX) -> Acquisition.HABITAT
    source == app.pokeplan.app.GameStore.SAFARI_SOURCE -> Acquisition.SAFARI
    source.startsWith(app.pokeplan.app.GameStore.LINK_LOG_PREFIX) -> Acquisition.POSTCARD
    source == app.pokeplan.app.GameStore.CARE_FRIEND_SOURCE -> Acquisition.EGG
    source.startsWith(app.pokeplan.app.GameStore.CARE_LOG_PREFIX) -> Acquisition.ARRIVAL
    source.isEmpty() || source.substringBefore(": ") in planEggSources -> Acquisition.EGG
    else -> Acquisition.MET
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
        else -> rewardSourceLabel(source)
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

internal fun Acquisition.arrivalText(name: String, shiny: Boolean): String = when (this) {
    Acquisition.ARRIVAL -> if (shiny) "A shiny $name wandered over!" else "A new friend wandered over: $name!"
    Acquisition.FIELD -> "Poké Radar found ${if (shiny) "a shiny " else ""}$name!"
    Acquisition.HABITAT -> if (shiny) "A shiny $name dropped into your Secret Base!" else "$name dropped into your Secret Base!"
    Acquisition.POSTCARD -> "Delibird mail brought ${if (shiny) "a shiny " else ""}$name!"
    Acquisition.SAFARI -> "A Friend Safari had ${if (shiny) "a shiny " else ""}$name!"
    Acquisition.LEDGER -> "Gimmighoul coins drew ${if (shiny) "a shiny " else ""}$name!"
    Acquisition.MET -> if (shiny) "A shiny $name joined you!" else "$name joined you!"
    Acquisition.EGG -> if (shiny) "A shiny $name hatched!" else "Your egg hatched: $name!"
}

fun Reward.describe(source: String = "", origins: Map<String, Origin> = emptyMap()): String = when (this) {
    is Reward.Hatched -> {
        val name = Dex.species(pokemon.speciesId).name
        val how = origins[pokemon.id]?.how
        val acquisition = acquisitionOfSource(source, how)
        if (acquisition == Acquisition.EGG && !pokemon.isShiny && (how == Origin.How.TASK_EGG || (how == null && fromTask))) {
            "A Task Egg hatched: $name!"
        } else acquisition.arrivalText(name, pokemon.isShiny)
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
