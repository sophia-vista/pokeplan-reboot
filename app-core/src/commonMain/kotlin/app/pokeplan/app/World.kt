package app.pokeplan.app

import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.core.reward.BefriendEvent
import app.pokeplan.core.reward.CareEvent
import app.pokeplan.core.reward.HealEvent
import app.pokeplan.core.reward.KeptEvent
import app.pokeplan.core.reward.BaseEvent
import app.pokeplan.core.reward.LinkEvent
import app.pokeplan.core.reward.MintEvent
import app.pokeplan.core.reward.Reward
import app.pokeplan.core.reward.SafariEvent

data class SafariDay(val visited: Boolean)

interface KeptWorld {
    val display: app.pokeplan.kit.DisplayFormat get() = app.pokeplan.kit.DisplayFormat()

    fun kept(event: KeptEvent): List<Reward>? = null

    fun wrote(nowMillis: Long) {}
}

interface CareWorld : KeptWorld {
    fun care(event: CareEvent): List<Reward>?

    fun befriend(event: BefriendEvent): List<Reward>? = null

    fun befriendsLeft(): Int = Int.MAX_VALUE

    fun visitorLuck(): Double = 0.0

    fun berries(): Map<String, Int> = emptyMap()

    fun spendBerry(berry: String): Boolean = false
}

interface HealWorld : KeptWorld {
    fun heal(event: HealEvent): List<Reward>? = null

    fun healFound(method: PokemonMethod) = Unit

    fun healGoalReached(kind: String) = Unit
}

interface MintWorld : KeptWorld {
    fun mint(event: MintEvent): List<Reward>? = null

    fun paid(occurrences: List<String>) {}

    fun mintAll(events: List<MintEvent>): List<Reward>? =
        events.mapNotNull { mint(it) }.takeIf { it.isNotEmpty() }?.flatten()
}

interface BaseWorld : KeptWorld {
    fun base(event: BaseEvent): List<Reward>? = null

    fun baseFilled(recordId: String): List<Reward> = emptyList()

    fun baseCooked(recipeId: String) {}

    fun baseRestocked() {}

    fun seedHouse(points: Int) {}

    fun grantBerries(flavor: String, count: Int): Boolean = false
}

interface LinkWorld : KeptWorld {
    fun growTeams(people: Set<String>, earns: Boolean, today: kotlinx.datetime.LocalDate, milestones: (String, kotlinx.datetime.LocalDate, kotlinx.datetime.LocalDate) -> List<kotlinx.datetime.LocalDate>) {}

    fun teamMemory(people: List<String>, today: kotlinx.datetime.LocalDate) {}

    fun joinTeam(personId: String, pokemonId: String, today: kotlinx.datetime.LocalDate): Boolean = false

    fun linkFill(personId: String): List<Reward> = emptyList()

    fun dropTeams(people: Collection<String>) {}

    fun link(event: LinkEvent): List<Reward>? = null

    fun safari(event: SafariEvent): List<Reward>? = null

    fun safariDay(eventId: String): SafariDay = SafariDay(false)

    fun followUpTask(followUpId: String): FollowUpTask? = null

    fun planFollowUp(followUpId: String, title: String, planned: kotlinx.datetime.LocalDate?): FollowUpTask? = null
}

interface World : CareWorld, HealWorld, MintWorld, BaseWorld, LinkWorld

data class FollowUpTask(val taskId: String, val done: Boolean, val doneAtMillis: Long? = null)
