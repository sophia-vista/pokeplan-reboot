package app.pokeplan.link

import app.pokeplan.kit.Check
import app.pokeplan.kit.Names

data class ContactBirthday(val month: Int, val day: Int, val year: Int? = null)

data class ContactCard(
    val sourceId: String,
    val name: String,
    val phones: List<String> = emptyList(),
    val emails: List<String> = emptyList(),
    val organization: String = "",
    val birthday: ContactBirthday? = null,
    /** The phone's own contact groups this contact is in; LINK takes them only when the player ticks it (REP-079). */
    val groups: List<String> = emptyList(),
)

enum class ImportKind(val label: String) { NEW("New"), KNOWN("Already in Link"), MAYBE("Maybe already in Link") }

data class ImportRow(val card: ContactCard, val kind: ImportKind, val matches: List<Person> = emptyList())

data class ContactImportPlan(val rows: List<ImportRow>, val unnamed: Int = 0)

data class ImportPick(val card: ContactCard, val linkTo: String? = null)

data class ImportResult(val added: Int = 0, val linked: Int = 0, val birthdays: Int = 0, val skipped: Int = 0)

enum class ContactField(val label: String) { PHONE("Number"), EMAIL("Email"), COMPANY("Company"), BIRTHDAY("Birthday") }

/**
 * One way a contact differs from the person LINK already holds (REP-043). [mine] blank means LINK has nothing there; [extra] is a
 * further number or address that can only be kept beside the main one.
 */
data class ContactChange(val field: ContactField, val mine: String, val theirs: String, val extra: Boolean = false)

/** What the player picked for one change: [useTheirs] replaces LINK's value, [keepOther] keeps the unpicked one as another. */
data class ChangeChoice(val useTheirs: Boolean = false, val keepOther: Boolean = false)

data class PersonChanges(val personId: String, val card: ContactCard, val changes: List<ContactChange>)

object ContactImport {
    fun parseBirthday(raw: String): ContactBirthday? {
        val t = raw.trim()
        val parts: List<String> = when {
            t.startsWith("--") -> {
                val rest = t.removePrefix("--")
                if (rest.contains('-')) listOf("") + rest.split('-') else if (rest.length == 4) listOf("", rest.take(2), rest.drop(2)) else return null
            }
            Regex("""\d{4}-\d{1,2}-\d{1,2}.*""").matches(t) -> t.take(10).split('-')
            else -> return null
        }
        if (parts.size != 3) return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].take(2).toIntOrNull() ?: return null
        val year = parts[0].toIntOrNull()?.takeIf { it in 1900..2200 }
        val probe = ImportantDate("", DateKind.BIRTHDAY, "Birthday", month, day, year)
        return if (LinkRules.checkDate(probe) == Check.Ok) ContactBirthday(month, day, year) else null
    }

    fun plan(data: LinkData, cards: List<ContactCard>): ContactImportPlan {
        val named = cards.filter { it.name.isNotBlank() }.distinctBy { it.sourceId.ifBlank { it.name + it.phones } }
        val rows = named.map { c ->
            val known = c.sourceId.isNotBlank().let { has -> if (has) data.people.firstOrNull { it.sourceId == c.sourceId } else null }
            if (known != null) ImportRow(c, ImportKind.KNOWN, listOf(known))
            else {
                val maybe = (listOf(LinkRules.possibleDuplicates(data, c.name)) +
                    c.phones.map { LinkRules.possibleDuplicates(data, "", phone = it) } +
                    c.emails.map { LinkRules.possibleDuplicates(data, "", email = it) }).flatten().distinctBy { it.id }
                if (maybe.isEmpty()) ImportRow(c, ImportKind.NEW) else ImportRow(c, ImportKind.MAYBE, maybe)
            }
        }
        return ContactImportPlan(rows, cards.count { it.name.isBlank() })
    }

    private fun phoneKey(v: String): String = v.filter { it.isDigit() }.ifEmpty { v.trim() }
    private fun emailKey(v: String): String = v.trim().lowercase()

    private fun tidied(values: List<String>, key: (String) -> String): List<String> =
        values.map { Names.tidy(it, LinkRules.FIELD_MAX) }.filter { it.isNotBlank() }.distinctBy(key)

    fun newPerson(c: ContactCard, id: String, nowMillis: Long): Person {
        val phones = tidied(c.phones, ::phoneKey)
        val emails = tidied(c.emails, ::emailKey)
        return Person(
            id = id, name = Names.tidy(c.name, LinkRules.NAME_MAX), phone = phones.firstOrNull().orEmpty(), email = emails.firstOrNull().orEmpty(),
            organization = Names.tidy(c.organization, LinkRules.FIELD_MAX), createdMillis = nowMillis, updatedMillis = nowMillis, sourceId = c.sourceId,
            morePhones = phones.drop(1).take(LinkRules.MORE_MAX), moreEmails = emails.drop(1).take(LinkRules.MORE_MAX),
        )
    }

    /** Fills only what LINK left blank; nothing the player wrote changes, and further values wait for [changes]. */
    fun fill(p: Person, c: ContactCard, nowMillis: Long): Person {
        val next = p.copy(
            phone = p.phone.ifBlank { tidied(c.phones, ::phoneKey).firstOrNull().orEmpty() },
            email = p.email.ifBlank { tidied(c.emails, ::emailKey).firstOrNull().orEmpty() },
            organization = p.organization.ifBlank { Names.tidy(c.organization, LinkRules.FIELD_MAX) },
            sourceId = p.sourceId.ifBlank { c.sourceId },
        )
        return if (next == p) p else next.copy(updatedMillis = nowMillis)
    }

    /** How [c] differs from [p]; [hasBirthday] is whether LINK already holds one (a different one is left alone). */
    fun changes(p: Person, c: ContactCard, hasBirthday: Boolean): List<ContactChange> {
        val out = mutableListOf<ContactChange>()
        fun many(field: ContactField, main: String, held: List<String>, theirs: List<String>, key: (String) -> String) {
            val have = held.map(key).toSet()
            tidied(theirs, key).forEachIndexed { i, v ->
                if (key(v) !in have) out += if (i == 0) ContactChange(field, main, v) else ContactChange(field, main, v, extra = true)
            }
        }
        many(ContactField.PHONE, p.phone, p.phones, c.phones, ::phoneKey)
        many(ContactField.EMAIL, p.email, p.emails, c.emails, ::emailKey)
        val company = Names.tidy(c.organization, LinkRules.FIELD_MAX)
        if (company.isNotBlank() && !company.equals(p.organization.trim(), ignoreCase = true)) out += ContactChange(ContactField.COMPANY, p.organization, company)
        val b = c.birthday
        if (b != null && !hasBirthday) out += ContactChange(ContactField.BIRTHDAY, "", listOfNotNull(b.day, b.month, b.year).joinToString("/"))
        return out
    }

    /** The choice a change starts with: a blank in LINK is filled, everything LINK holds stays. */
    fun startingChoice(change: ContactChange): ChangeChoice = ChangeChoice(useTheirs = !change.extra && change.mine.isBlank())

    /** [p] with the picked changes. A birthday is a date of its own, added by the store. */
    fun apply(p: Person, picks: List<Pair<ContactChange, ChangeChoice>>, nowMillis: Long): Person {
        var next = p
        for ((change, choice) in picks) {
            val kept = change.extra && choice.keepOther
            next = when (change.field) {
                ContactField.PHONE -> {
                    val (main, more) = merged(next.phone, next.morePhones, change, choice, kept)
                    next.copy(phone = main, morePhones = more)
                }
                ContactField.EMAIL -> {
                    val (main, more) = merged(next.email, next.moreEmails, change, choice, kept)
                    next.copy(email = main, moreEmails = more)
                }
                ContactField.COMPANY -> if (choice.useTheirs) next.copy(organization = change.theirs) else next
                ContactField.BIRTHDAY -> next
            }
        }
        return if (next == p) p else next.copy(updatedMillis = nowMillis)
    }

    private fun merged(main: String, more: List<String>, change: ContactChange, choice: ChangeChoice, extra: Boolean): Pair<String, List<String>> {
        var first = main
        var rest = more
        if (change.extra) {
            if (extra) rest = rest + change.theirs
        } else if (choice.useTheirs) {
            if (choice.keepOther && first.isNotBlank()) rest = listOf(first) + rest
            first = change.theirs
        } else if (choice.keepOther) rest = rest + change.theirs
        if (first.isBlank() && rest.isNotEmpty()) { first = rest.first(); rest = rest.drop(1) }
        return first to rest.filter { it != first }.distinct().take(LinkRules.MORE_MAX)
    }
}
