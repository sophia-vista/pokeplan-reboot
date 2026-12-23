package app.pokeplan.link

import app.pokeplan.kit.FillCard
import app.pokeplan.kit.FillChoice
import app.pokeplan.kit.FillEntry

object LinkFill {
    const val MAX_CARDS = 30

    const val GROUP = "group"
    const val BIRTHDAY = "birthday"
    const val CONTACT = "contact"

    val BUILT_IN_GROUPS = listOf("Family", "Friends", "Work")

    fun cards(data: LinkData): List<FillCard> {
        val own = data.settings.groups.map { it.name }
        val choices = (BUILT_IN_GROUPS + own).distinctBy { it.lowercase() }.map { FillChoice(it, it) }
        return data.people
            .filter { !it.isMe && !it.archived && it.name.isNotBlank() }
            .sortedWith(compareByDescending<Person> { it.favorite }.thenByDescending { it.updatedMillis })
            .asSequence()
            .flatMap { p ->
                val detail = LinkRules.groupNames(data, p).ifEmpty { listOf(p.category, p.organization, p.role) }.filter { it.isNotBlank() }.joinToString(", ")
                fun card(kind: String, question: String, entry: FillEntry, choices: List<FillChoice> = emptyList()) =
                    FillCard("LINK:${p.id}:$kind", "LINK", p.preferred.ifBlank { p.name }, detail, question, entry, choices = choices)
                listOfNotNull(
                    card(GROUP, "Which group is this person in?", FillEntry.PICK, choices).takeIf { p.groupIds.isEmpty() && p.category.isBlank() },
                    card(BIRTHDAY, "When is their birthday?", FillEntry.DATE).takeIf { data.birthdayOf(p.id) == null },
                    card(CONTACT, "How do you reach them?", FillEntry.TEXT).copy(fieldLabel = "Phone or email").takeIf { p.phones.isEmpty() && p.emails.isEmpty() },
                )
            }
            .take(MAX_CARDS)
            .toList()
    }

    fun date(year: Int?, month: Int, day: Int): String = "${year ?: ""}/$month/$day"

    fun readDate(answer: String): Triple<Int?, Int, Int>? {
        val parts = answer.split("/")
        if (parts.size != 3) return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        return Triple(parts[0].toIntOrNull(), month, day)
    }
}
