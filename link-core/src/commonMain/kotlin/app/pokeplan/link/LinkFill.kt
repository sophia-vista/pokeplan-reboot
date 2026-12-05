package app.pokeplan.link

import app.pokeplan.kit.FillCard
import app.pokeplan.kit.FillChoice
import app.pokeplan.kit.FillEntry

/**
 * Quick fill cards for LINK (REP-119): a person with no category, when the player has made categories to pick from.
 * Only what the player already named is offered; nothing is guessed from a name. The player's own card is left out.
 */
object LinkFill {
    const val MAX_CARDS = 30

    fun cards(data: LinkData): List<FillCard> {
        val names = data.settings.categories.map { it.trim() }.filter { it.isNotEmpty() }
        if (names.isEmpty()) return emptyList()
        return data.people
            .filter { !it.isMe && it.category.isBlank() && it.name.isNotBlank() }
            .sortedWith(compareByDescending<Person> { it.favorite }.thenByDescending { it.updatedMillis })
            .take(MAX_CARDS)
            .map { p ->
                FillCard(
                    id = "LINK:${p.id}:category", module = "LINK",
                    title = p.preferred.ifBlank { p.name },
                    detail = listOf(p.organization, p.role).filter { it.isNotBlank() }.joinToString(", "),
                    question = "Which group is this person in?",
                    entry = FillEntry.PICK, choices = names.map { FillChoice(it, it) },
                )
            }
    }
}
