package app.pokeplan.link

import app.pokeplan.kit.Check
import app.pokeplan.kit.Calendars
import app.pokeplan.kit.DisplayFormat
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlin.io.encoding.Base64

enum class Sort { NAME, RECENT, MANUAL, GROUP }

object LinkRules {
    const val NAME_MAX = 80
    const val FIELD_MAX = 120
    const val MORE_MAX = 4
    const val NOTE_MAX = 4000
    const val TAGS_MAX = 10
    const val TAG_MAX = 24

    val REMIND_PRESETS = listOf(0, 1, 3, 7)

    const val DATES_SOON_DAYS = 30

    val STARTING_CATEGORIES = listOf("Family", "Friends", "Colleagues", "Work", "School", "Services")

    val LEGACY_CATEGORIES = listOf("Family", "Friends", "Work", "School", "Services", "Friend", "Colleague", "Service provider")

    val STARTING_GROUPS = listOf("Family", "Friends", "Work", "School", "Services")

    const val GROUPS_MAX = 30
    const val CONNECTION_LABEL_MAX = 30
    val CONNECTION_SUGGESTIONS = listOf("Family", "Partner", "Friend", "Colleague", "Neighbour", "Classmate")

    fun mapsUrl(address: String): String? {
        val text = address.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")
        if (text.isEmpty()) return null
        val out = StringBuilder("https://www.google.com/maps/search/?api=1&query=")
        for (b in text.encodeToByteArray()) {
            val c = b.toInt() and 0xFF
            if ((c in 'A'.code..'Z'.code) || (c in 'a'.code..'z'.code) || (c in '0'.code..'9'.code) || c == '-'.code || c == '_'.code || c == '.'.code || c == '~'.code) out.append(c.toChar())
            else out.append('%').append("0123456789ABCDEF"[c shr 4]).append("0123456789ABCDEF"[c and 15])
        }
        return out.toString()
    }

    fun checkName(name: String, what: String = "person"): Check = when {
        name.isBlank() -> Check.Refused("Give the $what a name.")
        name.trim().length > NAME_MAX -> Check.Refused("That name is too long.")
        else -> Check.Ok
    }

    fun withLine(data: LinkData, ids: List<String>, shown: Int = 2): String? {
        val names = ids.mapNotNull { id -> data.people.firstOrNull { it.id == id } }.map { displayName(it).substringBefore(' ') }
        if (names.isEmpty()) return null
        val rest = names.size - shown
        return "with " + names.take(shown).joinToString(", ") + if (rest > 0) " and $rest more" else ""
    }

    fun checkPerson(p: Person): Check {
        (checkName(p.name) as? Check.Refused)?.let { return it }
        if (listOf(p.preferred, p.phone, p.email, p.organization, p.role, p.address, p.category).any { it.length > FIELD_MAX }) return Check.Refused("One of those lines is too long.")
        if (p.morePhones.size > MORE_MAX || p.moreEmails.size > MORE_MAX) return Check.Refused("Keep to $MORE_MAX other numbers and emails.")
        if ((p.morePhones + p.moreEmails).any { it.length > FIELD_MAX }) return Check.Refused("One of those lines is too long.")
        if (p.tags.size > TAGS_MAX || p.tags.any { it.length > TAG_MAX }) return Check.Refused("Keep to $TAGS_MAX short tags.")
        return Check.Ok
    }

    fun tags(text: String): List<String> =
        app.pokeplan.kit.Names.distinct(text.split(',', '#', '\n'), TAG_MAX, TAGS_MAX)

    fun checkNote(text: String): Check = when {
        text.isBlank() -> Check.Refused("Write something first.")
        text.length > NOTE_MAX -> Check.Refused("That note is too long.")
        else -> Check.Ok
    }

    fun checkFollowUp(f: FollowUp): Check {
        (checkName(f.title, "to do") as? Check.Refused)?.let { return it }
        if (f.note.length > NOTE_MAX) return Check.Refused("That note is too long.")
        return Check.Ok
    }

    const val MEMORY_TITLE_MAX = 120

    fun dateProblem(d: PartialDate): String? {
        if (d.day != null && d.month == null) return "Choose a month with that day."
        if (d.month != null && d.year == null) return "Choose a year with that month."
        if (d.year != null && d.year !in 1000..2200) return "That year does not look right."
        if (d.month != null && d.month !in 1..12) return "Choose a month."
        if (d.day != null) {
            val month = d.month ?: return "Choose a month with that day."
            val limit = if (month == 2) (if (d.year != null) Calendars.daysInMonth(d.year, 2) else 29) else Calendars.daysInMonth(2001, month)
            if (d.day !in 1..limit) return "That day is not in that month."
        }
        return null
    }

    fun checkConnection(data: LinkData, aId: String, bId: String, label: String, exceptId: String? = null): Check {
        if (aId == bId) return Check.Refused("Choose another person.")
        if (data.people.none { it.id == aId } || data.people.none { it.id == bId }) return Check.Refused("That person is not here any more.")
        val word = label.trim()
        if (word.isEmpty()) return Check.Refused("Say how they are connected.")
        if (word.length > CONNECTION_LABEL_MAX) return Check.Refused("That word is too long.")
        if (data.connections.any { it.id != exceptId && it.involves(aId) && it.involves(bId) && it.label.equals(word, ignoreCase = true) }) return Check.Refused("They are already connected that way.")
        return Check.Ok
    }

    fun withOneBirthday(d: LinkData): LinkData {
        val extra = d.dates.filter { it.kind == DateKind.BIRTHDAY && it.personId != null }.groupBy { it.personId }.values.filter { it.size > 1 }
        if (extra.isEmpty()) return d
        val drop = mutableSetOf<String>()
        val keep = mutableMapOf<String, ImportantDate>()
        for (group in extra) {
            val sorted = group.sortedWith(compareBy({ it.year == null }, { it.createdMillis }))
            val winner = sorted.first()
            val rest = sorted.drop(1)
            keep[winner.id] = winner.copy(
                remindDays = winner.remindDays ?: rest.firstNotNullOfOrNull { it.remindDays },
                note = winner.note.ifBlank { rest.firstOrNull { it.note.isNotBlank() }?.note.orEmpty() },
            )
            rest.forEach { drop += it.id }
        }
        return d.copy(dates = d.dates.mapNotNull { if (it.id in drop) null else keep[it.id] ?: it })
    }

    val PARTNER_WORDS = setOf("partner", "spouse", "husband", "wife")

    fun isPartnerWord(label: String) = label.trim().lowercase() in PARTNER_WORDS

    fun partnersOf(data: LinkData, personId: String): List<Person> = connectionsOf(data, personId).filter { isPartnerWord(it.first.label) }.map { it.second }.distinctBy { it.id }

    fun datesOf(data: LinkData, personId: String): List<ImportantDate> = data.dates.filter { it.involves(personId) }

    fun dateWho(data: LinkData, d: ImportantDate): String? =
        listOfNotNull(d.personId, d.partnerId).mapNotNull { id -> data.people.firstOrNull { it.id == id }?.let(::displayName) }.takeIf { it.isNotEmpty() }?.joinToString(" & ")

    fun checkDateIn(data: LinkData, next: ImportantDate, old: ImportantDate? = null): Check {
        val me = next.personId
        fun name(id: String) = data.people.firstOrNull { it.id == id }?.let(::displayName) ?: "They"
        if (next.kind == DateKind.BIRTHDAY && me != null && data.dates.any { it.id != next.id && it.kind == DateKind.BIRTHDAY && it.personId == me }) {
            return Check.Refused("${name(me)} already has a birthday. Change that one instead.")
        }
        val partner = next.partnerId ?: return Check.Ok
        if (next.kind != DateKind.ANNIVERSARY || me == null || partner == me) return Check.Refused("Only an anniversary can be shared by two different people.")
        if (data.people.none { it.id == partner }) return Check.Refused("That person is not here any more.")
        if (partner != old?.partnerId && partnersOf(data, me).none { it.id == partner }) return Check.Refused("Connect ${name(me)} and ${name(partner)} as partners first.")
        if (data.dates.any { it.id != next.id && it.kind == DateKind.ANNIVERSARY && ((it.personId == me && it.partnerId == partner) || (it.personId == partner && it.partnerId == me)) }) {
            return Check.Refused("${name(me)} and ${name(partner)} already have an anniversary. Change that one, or save this as a milestone.")
        }
        return Check.Ok
    }

    fun connectionsOf(data: LinkData, personId: String): List<Pair<PersonConnection, Person>> =
        data.connections.filter { it.involves(personId) }
            .mapNotNull { c -> data.people.firstOrNull { it.id == c.otherThan(personId) }?.let { c to it } }
            .sortedWith(compareBy({ displayName(it.second).lowercase() }, { it.first.label.lowercase() }))

    fun checkMemory(m: Memory, photoCount: Int = 0): Check {
        if (m.title.isBlank() && m.note.isBlank() && !m.date.known && photoCount <= 0) {
            return Check.Refused("Add a title, a note, a date or a photo.")
        }
        if (m.title.length > MEMORY_TITLE_MAX) return Check.Refused("That title is too long.")
        if (m.note.length > NOTE_MAX) return Check.Refused("That note is too long.")
        if (m.place.length > FIELD_MAX || m.time.length > 32) return Check.Refused("One of those lines is too long.")
        dateProblem(m.date)?.let { return Check.Refused(it) }
        return Check.Ok
    }

    fun memoryLabel(m: Memory, format: DisplayFormat, photoCount: Int = 0): String {
        m.title.trim().takeIf { it.isNotEmpty() }?.let { return it }
        m.note.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }?.let { return if (it.length > 60) it.take(59).trimEnd() + "…" else it }
        if (m.date.year != null) return dateLabel(m.date, format)
        return if (photoCount > 0) "Photo memory" else "Untitled memory"
    }

    fun checkEra(e: Era): Check {
        (checkName(e.title, "era") as? Check.Refused)?.let { return it }
        if (e.note.length > NOTE_MAX) return Check.Refused("That note is too long.")
        dateProblem(e.start)?.let { return Check.Refused(it) }
        dateProblem(e.end)?.let { return Check.Refused(it) }
        if (e.start.year != null && e.end.year != null && dateKey(e.start) > dateKey(e.end)) return Check.Refused("The start is after the end.")
        return Check.Ok
    }

    fun dateKey(d: PartialDate): Int = (d.year ?: 0) * 10_000 + (d.month ?: 0) * 100 + (d.day ?: 0)

    fun dateLabel(d: PartialDate, format: DisplayFormat): String {
        val year = d.year ?: return "Unknown date"
        val body = when {
            d.month == null -> "$year"
            d.day == null -> "${Calendars.monthName(d.month, short = true)} $year"
            else -> runCatching { format.dayMonthYear(LocalDate(year, d.month, d.day)) }.getOrElse { "${Calendars.monthName(d.month, short = true)} $year" }
        }
        return if (d.approximate) "Around $body" else body
    }

    private val WEEKDAYS = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    fun weekdayLabel(d: PartialDate): String? {
        val year = d.year ?: return null
        val month = d.month ?: return null
        val day = d.day ?: return null
        if (d.approximate) return null
        val date = runCatching { LocalDate(year, month, day) }.getOrNull() ?: return null
        return WEEKDAYS[date.dayOfWeek.ordinal]
    }

    fun timelineDateLine(d: PartialDate, format: DisplayFormat): String = listOfNotNull(dateLabel(d, format), weekdayLabel(d)).joinToString(", ")

    fun eraRangeLabel(e: Era, format: DisplayFormat): String {
        val start = e.start.known
        val end = e.end.known
        return when {
            !start && !end -> "No dates"
            start && !end -> "${dateLabel(e.start, format)} - now"
            !start -> "Until ${dateLabel(e.end, format)}"
            else -> "${dateLabel(e.start, format)} - ${dateLabel(e.end, format)}"
        }
    }

    fun eraKey(e: Era): Int = if (e.end.known) dateKey(e.end) else dateKey(e.start)

    fun eraOrder(eras: List<Era>): List<Era> = eras.sortedWith(compareByDescending<Era> { eraKey(it) }.thenBy { it.title.lowercase() })

    fun memoryOrder(memories: List<Memory>): List<Memory> =
        memories.sortedWith(
            compareByDescending<Memory> { it.date.year ?: Int.MIN_VALUE }
                .thenByDescending { it.date.month ?: 0 }
                .thenByDescending { it.date.day ?: 0 }
                .thenByDescending { it.createdMillis },
        )

    fun yearGroups(memories: List<Memory>): List<Pair<Int?, List<Memory>>> {
        val groups = linkedMapOf<Int?, MutableList<Memory>>()
        memoryOrder(memories).forEach { groups.getOrPut(it.date.year) { mutableListOf() } += it }
        return groups.entries.sortedWith(compareBy<Map.Entry<Int?, MutableList<Memory>>> { it.key == null }.thenByDescending { it.key ?: 0 })
            .map { it.key to it.value.toList() }
    }

    fun memoriesOf(data: LinkData, personId: String): List<Memory> = memoryOrder(data.memories.filter { personId in it.personIds })

    fun memoriesInEra(data: LinkData, eraId: String): List<Memory> = memoryOrder(data.memories.filter { eraId in it.eraIds })

    fun onThisDay(data: LinkData, today: LocalDate): List<Memory> = memoryOrder(
        data.memories.filter { m ->
            m.date.year != null && m.date.month == today.monthNumber && m.date.day == today.dayOfMonth && m.date.year < today.year
        },
    )

    fun metUpOf(data: LinkData, personId: String): LocalDate? = memoryOrder(memoriesOf(data, personId))
        .firstOrNull { it.date.year != null && it.date.month != null && it.date.day != null }
        ?.let { LocalDate(it.date.year!!, it.date.month!!, it.date.day!!) }

    fun lastMetLine(data: LinkData, personId: String?, format: DisplayFormat): String? =
        personId?.let { metUpOf(data, it) }?.let { "Last met ${dateLabel(PartialDate(it.year, it.monthNumber, it.dayOfMonth), format)}" }

    const val PHOTO_CAPTION_MAX = 200
    const val PHOTOS_PER_MEMORY_MAX = 9

    const val PHOTO_MAX_CHARS = 1_400_000

    val PHOTO_MIMES = listOf("image/png", "image/jpeg", "image/webp")

    fun photosOf(data: LinkData, memoryId: String): List<MemoryPhoto> =
        data.photos.filter { it.memoryId == memoryId }.sortedBy { it.addedMillis }

    fun coverOf(data: LinkData, memoryId: String): MemoryPhoto? {
        val photos = photosOf(data, memoryId)
        val chosen = data.memories.firstOrNull { it.id == memoryId }?.coverId
        return photos.firstOrNull { it.id == chosen } ?: photos.firstOrNull()
    }

    fun photosOfPerson(data: LinkData, personId: String): List<MemoryPhoto> {
        val memories = data.memories.filter { personId in it.personIds }.map { it.id }.toSet()
        val inMemories = data.photos.filter { it.memoryId in memories }
        val tagged = inMemories.filter { it.personIds.isNotEmpty() }.map { it.memoryId }.toSet()
        return inMemories.filter { it.memoryId !in tagged || personId in it.personIds }.sortedBy { it.addedMillis }
    }

    fun photoPeople(data: LinkData, photo: MemoryPhoto): List<String> =
        photo.personIds.mapNotNull { id -> data.people.firstOrNull { it.id == id }?.let(::displayName) }

    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    fun checkPhoto(p: MemoryPhoto, existing: Int = 0, stored: Boolean = false): Check {
        if (existing >= PHOTOS_PER_MEMORY_MAX) return Check.Refused("A memory keeps up to $PHOTOS_PER_MEMORY_MAX photos.")
        if (p.caption.length > PHOTO_CAPTION_MAX) return Check.Refused("That caption is too long.")
        if (p.mime !in PHOTO_MIMES) return Check.Refused("That is not a picture LINK keeps.")
        if (stored && p.data.isEmpty()) return Check.Ok
        if (p.data.isBlank()) return Check.Refused("That picture is empty.")
        if (p.data.length > PHOTO_MAX_CHARS) return Check.Refused("That picture is too big to keep.")
        val bytes = runCatching { Base64.decode(p.data) }.getOrNull() ?: return Check.Refused("That picture could not be read.")
        if (bytes.isEmpty()) return Check.Refused("That picture is empty.")
        return Check.Ok
    }

    fun observed(month: Int, day: Int, year: Int): LocalDate =
        Calendars.clampedDate(year, month, day)

    fun checkDate(d: ImportantDate): Check {
        (checkName(d.title, "date") as? Check.Refused)?.let { return it }
        if (d.month !in 1..12) return Check.Refused("Choose a month.")
        val limit = if (d.month == 2) (if (d.year != null) Calendars.daysInMonth(d.year, 2) else 29) else Calendars.daysInMonth(2001, d.month)
        if (d.day !in 1..limit) return Check.Refused("That day is not in that month.")
        if (d.year != null && d.year !in 1900..2200) return Check.Refused("That year does not look right.")
        if (!d.annual && d.year == null) return Check.Refused("A one-time date needs its year.")
        if (d.note.length > NOTE_MAX) return Check.Refused("That note is too long.")
        return Check.Ok
    }

    fun next(d: ImportantDate, today: LocalDate): Upcoming? {
        val year = d.year
        if (!d.annual) {
            val day = observed(d.month, d.day, year ?: return null)
            return if (day < today) null else Upcoming(d, day, today.daysUntil(day), null)
        }
        var y = today.year
        var day = observed(d.month, d.day, y)
        if (day < today) { y += 1; day = observed(d.month, d.day, y) }
        return Upcoming(d, day, today.daysUntil(day), year?.let { y - it }?.takeIf { it > 0 })
    }

    fun archivedIds(data: LinkData): Set<String> = data.people.filter { it.archived }.map { it.id }.toSet()

    fun dateQuiet(date: ImportantDate, archived: Set<String>): Boolean {
        val named = listOfNotNull(date.personId, date.partnerId)
        return named.isNotEmpty() && named.all { it in archived }
    }

    fun upcoming(data: LinkData, today: LocalDate, withinDays: Int = DATES_SOON_DAYS): List<Upcoming> =
        archivedIds(data).let { gone -> data.dates.filterNot { dateQuiet(it, gone) } }.mapNotNull { next(it, today) }.filter { it.daysAway <= withinDays }.sortedWith(compareBy<Upcoming> { it.daysAway }.thenBy { it.date.title.lowercase() })

    fun metShort(data: LinkData, personId: String, today: LocalDate): String? = metUpOf(data, personId)?.let { day ->
        val month = Calendars.monthName(day.monthNumber, short = true)
        when {
            day.year >= today.year -> "Met $month"
            day.year == today.year - 1 -> "Met $month ${day.year}"
            else -> "Met ${day.year}"
        }
    }

    fun onThisDayLine(data: LinkData, m: Memory, today: LocalDate): String {
        val years = m.date.year?.let { today.year - it } ?: 0
        val ago = if (years == 1) "A year ago" else "$years years ago"
        val who = peopleNames(data, m.personIds)
        return if (who.isEmpty()) ago else "$ago, with $who"
    }

    fun peopleNames(data: LinkData, ids: List<String>): String {
        val names = ids.mapNotNull { id -> data.people.firstOrNull { it.id == id }?.let(::displayName) }
        return if (names.size < 2) names.firstOrNull().orEmpty() else names.dropLast(1).joinToString(", ") + " and " + names.last()
    }

    fun dateTitle(data: LinkData, d: ImportantDate): String {
        val who = dateWho(data, d)
        return if (who != null && d.title == d.kind.label) "$who's ${d.title.lowercase()}" else d.title
    }

    fun monthGroups(memories: List<Memory>): List<Pair<Pair<Int?, Int?>, List<Memory>>> =
        memories.groupBy { it.date.year to (if (it.date.year == null) null else it.date.month) }.toList()

    fun reminderMonths(data: LinkData, today: LocalDate): List<Pair<Pair<Int, Int>?, List<Pair<ImportantDate, Upcoming?>>>> {
        val gone = archivedIds(data)
        val (quiet, live) = allDates(data, today).partition { dateQuiet(it.first, gone) }
        val (coming, passed) = live.partition { it.second != null }
        val months = coming.groupBy { (_, u) -> u!!.day.year to u.day.monthNumber }.map { (month, dates) -> (month as Pair<Int, Int>?) to dates }
        val rest = passed + quiet.map { it.first to null }
        return if (rest.isEmpty()) months else months + (null to rest)
    }

    fun allDates(data: LinkData, today: LocalDate): List<Pair<ImportantDate, Upcoming?>> {
        val withNext = data.dates.map { it to next(it, today) }
        val coming = withNext.filter { it.second != null }.sortedWith(compareBy<Pair<ImportantDate, Upcoming?>> { it.second!!.daysAway }.thenBy { it.first.title.lowercase() })
        val past = withNext.filter { it.second == null }.sortedByDescending { observed(it.first.month, it.first.day, it.first.year ?: 0) }
        return coming + past
    }

    fun inDays(n: Int): String = when (n) { 0 -> "today"; 1 -> "tomorrow"; else -> "in $n days" }

    fun state(f: FollowUp, today: LocalDate): FollowUpState = when (f.status) {
        FollowUpStatus.COMPLETED -> FollowUpState.COMPLETED
        FollowUpStatus.CANCELLED -> FollowUpState.CANCELLED
        FollowUpStatus.OPEN -> if (f.due != null && f.due <= today) FollowUpState.DUE else FollowUpState.UPCOMING
    }

    fun open(data: LinkData, today: LocalDate, personId: String? = null): List<FollowUp> =
        data.followUps.filter { it.status == FollowUpStatus.OPEN && (personId == null || it.personId == personId) }
            .sortedWith(compareBy<FollowUp> { it.due == null }.thenBy { it.due ?: today }.thenBy { it.createdMillis })

    fun history(data: LinkData, personId: String? = null): List<FollowUp> =
        data.followUps.filter { it.status != FollowUpStatus.OPEN && (personId == null || it.personId == personId) }
            .sortedByDescending { it.completedMillis ?: it.updatedMillis }

    fun pays(data: LinkData, f: FollowUp): Boolean = data.settings.postcardTrail && !f.paid && !f.converted

    const val SAFARI_PEOPLE_CAP = 20

    fun safariSpread(data: LinkData): Int = data.people.count { !it.isMe }.coerceAtMost(SAFARI_PEOPLE_CAP)

    fun safariRef(personId: String): String {
        var h = -3750763034362895579L
        for (c in "safari:$personId") { h = h xor c.code.toLong(); h *= 1099511628211L }
        return h.toULong().toString(16)
    }

    fun displayName(p: Person): String = p.preferred.ifBlank { p.name }

    fun directory(
        data: LinkData, query: String = "", category: String? = null, tag: String? = null, favoritesOnly: Boolean = false, sort: Sort = Sort.NAME,
        group: String? = null, archivedOnly: Boolean = false,
    ): List<Person> {
        val q = query.trim().lowercase()
        val found = data.people.filter { p ->
            p.archived == archivedOnly && (group == null || group in p.groupIds) &&
                (category == null || p.category.equals(category, ignoreCase = true)) &&
                (tag == null || p.tags.any { it.equals(tag, ignoreCase = true) }) &&
                (!favoritesOnly || p.favorite) &&
                (q.isEmpty() || matches(p, q))
        }
        val ordered = when (sort) {
            Sort.RECENT -> found.sortedByDescending { it.updatedMillis }
            Sort.MANUAL -> manual(data, found)
            Sort.NAME -> found.map { it to displayName(it).lowercase() }.sortedBy { it.second }.map { it.first }
            Sort.GROUP -> found.map { Triple(it, groupRank(data, it), displayName(it).lowercase()) }
                .sortedWith(compareBy<Triple<Person, Int, String>> { it.second }.thenBy { it.third }).map { it.first }
        }
        return ordered.filter { it.isMe } + ordered.filterNot { it.isMe }
    }

    fun groupOf(data: LinkData, p: Person): String? = firstGroupIndex(data, p)?.let { data.settings.groups[it].name }

    private fun firstGroupIndex(data: LinkData, p: Person): Int? =
        p.groupIds.mapNotNull { id -> data.settings.groups.indexOfFirst { it.id == id }.takeIf { it >= 0 } }.minOrNull()

    private fun groupRank(data: LinkData, p: Person): Int = firstGroupIndex(data, p) ?: Int.MAX_VALUE

    private fun manual(data: LinkData, people: List<Person>): List<Person> {
        val rank = data.settings.order.withIndex().associate { it.value to it.index }
        return people.sortedWith(compareBy<Person> { rank[it.id] ?: Int.MAX_VALUE }.thenBy { displayName(it).lowercase() })
    }

    fun fullOrder(data: LinkData): List<String> = manual(data, data.people).map { it.id }

    fun moved(data: LinkData, visible: List<String>, id: String, step: Int): List<String> {
        val full = fullOrder(data).toMutableList()
        val at = visible.indexOf(id)
        val to = at + step
        if (at < 0 || to !in visible.indices || step == 0) return full
        val a = full.indexOf(id)
        val b = full.indexOf(visible[to])
        if (a < 0 || b < 0) return full
        full[a] = visible[to]
        full[b] = id
        return full
    }

    fun checkGroup(data: LinkData, name: String, exceptId: String? = null): Check = when {
        name.isBlank() -> Check.Refused("Give the group a name.")
        name.trim().length > TAG_MAX -> Check.Refused("That group name is too long.")
        data.settings.groups.any { it.id != exceptId && it.name.equals(name.trim(), ignoreCase = true) } -> Check.Refused("There is already a group with that name.")
        exceptId == null && data.settings.groups.size >= GROUPS_MAX -> Check.Refused("That is plenty of groups.")
        else -> Check.Ok
    }

    fun groupNames(data: LinkData, p: Person): List<String> =
        p.groupIds.mapNotNull { id -> data.settings.groups.firstOrNull { it.id == id }?.name }

    fun withCategoriesBack(data: LinkData): LinkData {
        if (data.settings.categoriesRestored) return data
        val people = data.people.map { p ->
            if (p.isMe || p.category.isNotBlank()) p
            else {
                val names = groupNames(data, p).filter { n -> LEGACY_CATEGORIES.any { it.equals(n, ignoreCase = true) } }.distinctBy { it.lowercase() }
                if (names.size == 1) p.copy(category = names.single()) else p
            }
        }
        return data.copy(people = people, settings = data.settings.copy(categoriesRestored = true))
    }

    fun categories(data: LinkData): List<String> =
        (STARTING_CATEGORIES + data.settings.categories + data.people.map { it.category }).filter { it.isNotBlank() }.distinctBy { it.lowercase() }

    private fun digits(s: String) = s.filter { it.isDigit() }

    private fun matches(p: Person, q: String): Boolean {
        if (listOf(p.name, p.preferred, p.organization, p.role, p.category, p.address, *(p.emails + p.phones).toTypedArray(), p.tags.joinToString(" ")).any { it.lowercase().contains(q) }) return true
        val pr = p.profile
        if ((pr.socials.flatMap { listOf(it.platform, it.handle) } + pr.likes + pr.dislikes + pr.answers.map { it.answer } + pr.mbti).any { it.lowercase().contains(q) }) return true
        val d = digits(q)
        return d.length >= 3 && p.phones.any { digits(it).contains(d) }
    }

    fun possibleDuplicates(data: LinkData, name: String, phone: String = "", email: String = "", exceptId: String? = null): List<Person> {
        val n = name.trim().lowercase()
        val d = digits(phone)
        val e = email.trim().lowercase()
        return data.people.filter { p ->
            p.id != exceptId && (
                (n.isNotEmpty() && (p.name.trim().lowercase() == n || p.preferred.trim().lowercase() == n)) ||
                    (d.length >= 7 && p.phones.any { digits(it) == d }) ||
                    (e.isNotEmpty() && p.emails.any { it.trim().lowercase() == e })
                )
        }
    }

    fun search(data: LinkData, text: String, filter: SearchFilter = SearchFilter(), format: DisplayFormat = DisplayFormat()): List<Hit> {
        val query = app.pokeplan.kit.SearchQuery.of(text)
        if (query.isEmpty) return emptyList()
        fun has(vararg parts: String?): Boolean = query.matchesAny(*parts)
        fun person(id: String?): String? = id?.let { i -> data.people.firstOrNull { it.id == i }?.let(::displayName) }
        fun wanted(kind: HitKind) = filter.kinds.isEmpty() || kind in filter.kinds
        val hits = mutableListOf<Hit>()
        if (wanted(HitKind.PERSON)) data.people.filter { matches(it, query.text) }.forEach { p ->
            val answer = p.profile.answers.firstOrNull { it.answer.lowercase().contains(query.text) && !has(p.name, p.preferred, p.organization) }
            hits += Hit(HitKind.PERSON, p.id, displayName(p), answer?.let { "${it.question}: ${it.answer}".take(80) } ?: p.organization.ifBlank { p.category }, personIds = listOf(p.id))
        }
        if (wanted(HitKind.NOTE)) data.notes.filter { has(it.text) }.forEach { n -> hits += Hit(HitKind.NOTE, n.personId, person(n.personId) ?: "Note", n.text.lineSequence().first().take(80), personIds = listOf(n.personId)) }
        if (wanted(HitKind.DATE)) data.dates.filter { has(it.title, it.note, person(it.personId), person(it.partnerId)) }
            .forEach { hits += Hit(HitKind.DATE, it.id, it.title, dateWho(data, it).orEmpty(), personIds = listOfNotNull(it.personId, it.partnerId), year = it.year, status = SearchStatus.OPEN) }
        if (wanted(HitKind.FOLLOW_UP)) data.followUps.filter { has(it.title, it.note, person(it.personId)) }.forEach {
            hits += Hit(HitKind.FOLLOW_UP, it.id, it.title, person(it.personId).orEmpty(), personIds = listOfNotNull(it.personId), year = it.due?.year,
                status = if (it.status == FollowUpStatus.OPEN) SearchStatus.OPEN else SearchStatus.DONE)
        }
        if (wanted(HitKind.MEMORY)) data.memories.filter { m -> has(m.title, m.note, m.place, *m.personIds.map(::person).toTypedArray()) }
            .forEach { m -> hits += Hit(HitKind.MEMORY, m.id, memoryLabel(m, format, photosOf(data, m.id).size), memoryContext(data, m, format), personIds = m.personIds, eraIds = m.eraIds, year = m.date.year) }
        if (wanted(HitKind.ERA)) data.eras.filter { has(it.title, it.note) }.forEach { e -> hits += Hit(HitKind.ERA, e.id, e.title, eraRangeLabel(e, format), eraIds = listOf(e.id)) }
        if (wanted(HitKind.PHOTO)) data.photos.filter { it.caption.isNotBlank() && has(it.caption) }.forEach { p ->
            val memory = data.memories.firstOrNull { it.id == p.memoryId } ?: return@forEach
            hits += Hit(HitKind.PHOTO, memory.id, p.caption.take(80), memoryLabel(memory, format, photosOf(data, memory.id).size), personIds = memory.personIds, eraIds = memory.eraIds, year = memory.date.year)
        }
        if (wanted(HitKind.CONNECTION)) data.connections.filter { has(it.label, person(it.aId), person(it.bId)) && person(it.aId) != null && person(it.bId) != null }.forEach { c ->
            hits += Hit(HitKind.CONNECTION, c.aId, "${person(c.aId)}, ${c.label}, ${person(c.bId)}", "", personIds = listOf(c.aId, c.bId))
        }
        val kept = hits.filter { h ->
            (filter.category == null || h.personIds.any { id -> data.people.firstOrNull { it.id == id }?.category.equals(filter.category, ignoreCase = true) }) &&
                (filter.personId == null || filter.personId in h.personIds) &&
                (filter.eraId == null || filter.eraId in h.eraIds) &&
                (filter.year == null || h.year == filter.year) &&
                (filter.status == null || h.status == filter.status)
        }
        return kept.sortedWith(compareBy<Hit> { it.kind.ordinal }.thenBy { it.title.lowercase() })
    }

    fun filterTimeline(memories: List<Memory>, f: TimelineFilter, data: LinkData? = null): List<Memory> = memories.filter { m ->
        matchesWords(m, f.query, data) &&
            (f.personId == null || f.personId in m.personIds) &&
            (f.eraId == null || f.eraId in m.eraIds) &&
            (f.fromYear == null || (m.date.year ?: Int.MIN_VALUE) >= f.fromYear) &&
            (f.toYear == null || (m.date.year ?: Int.MAX_VALUE) <= f.toYear)
    }

    private fun matchesWords(m: Memory, query: String, data: LinkData?): Boolean {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return true
        val text = buildList {
            add(m.title); add(m.note); add(m.place)
            if (data != null) {
                m.personIds.forEach { id -> data.people.firstOrNull { it.id == id }?.let { add(displayName(it)) } }
                photosOf(data, m.id).forEach { add(it.caption) }
            }
        }
        return text.any { needle in it.lowercase() }
    }

    fun recentPeople(data: LinkData, limit: Int = RECENT_SHOWN): List<Person> = data.people.filter { !it.isMe && it.createdMillis > 0 }.sortedByDescending { it.createdMillis }.take(limit)

    fun recentMemories(data: LinkData, limit: Int = RECENT_SHOWN): List<Memory> = data.memories.filter { it.createdMillis > 0 }.sortedByDescending { it.createdMillis }.take(limit)

    const val RECENT_SHOWN = 3

    fun memoryYears(data: LinkData): List<Int> = data.memories.mapNotNull { it.date.year }.distinct().sortedDescending()

    fun memoryContext(data: LinkData, m: Memory, format: DisplayFormat): String {
        val people = m.personIds.mapNotNull { id -> data.people.firstOrNull { it.id == id }?.let(::displayName) }.joinToString(", ")
        return listOf(if (m.date.year != null) dateLabel(m.date, format) else "", m.place, people).filter { it.isNotBlank() }.joinToString(", ")
    }

    fun hasRecords(data: LinkData): Boolean =
        data.people.isNotEmpty() || data.dates.isNotEmpty() || data.followUps.isNotEmpty() || data.memories.isNotEmpty() || data.eras.isNotEmpty()

    fun integrity(d: LinkData): IntegrityReport {
        val people = d.people.map { it.id }.toSet()
        val eras = d.eras.map { it.id }.toSet()
        val memories = d.memories.map { it.id }.toSet()
        val groups = d.settings.groups.map { it.id }.toSet()
        val missingPeople = d.memories.sumOf { m -> m.personIds.count { it !in people } } +
            d.dates.count { (it.personId != null && it.personId !in people) || (it.partnerId != null && it.partnerId !in people) } + d.followUps.count { it.personId != null && it.personId !in people } +
            d.notes.count { it.personId !in people } + d.connections.count { it.aId !in people || it.bId !in people } +
            d.settings.order.count { it !in people }
        val ids = listOf(d.people.map { it.id }, d.memories.map { it.id }, d.eras.map { it.id }, d.photos.map { it.id }, d.notes.map { it.id }, d.dates.map { it.id }, d.followUps.map { it.id }, d.connections.map { it.id })
        return IntegrityReport(
            missingPeople = missingPeople,
            missingChapters = d.memories.sumOf { m -> m.eraIds.count { it !in eras } },
            orphanPhotos = d.photos.count { it.memoryId !in memories },
            missingGroups = d.people.sumOf { p -> p.groupIds.count { it !in groups } },
            duplicateIds = ids.sumOf { list -> list.size - list.toSet().size },
        )
    }

    fun withoutDanglingLinks(d: LinkData): LinkData {
        val people = d.people.map { it.id }.toSet()
        val eras = d.eras.map { it.id }.toSet()
        val groups = d.settings.groups.map { it.id }.toSet()
        return d.copy(
            people = d.people.map { p -> if (p.groupIds.all { it in groups }) p else p.copy(groupIds = p.groupIds.filter { it in groups }) },
            memories = d.memories.map { m -> if (m.personIds.all { it in people } && m.eraIds.all { it in eras }) m else m.copy(personIds = m.personIds.filter { it in people }, eraIds = m.eraIds.filter { it in eras }) },
            dates = d.dates.map { dt ->
                val me = dt.personId?.takeIf { it in people }
                val partner = dt.partnerId?.takeIf { it in people }
                if (me == dt.personId && partner == dt.partnerId) dt else if (me == null && partner != null) dt.copy(personId = partner, partnerId = null) else dt.copy(personId = me, partnerId = partner.takeIf { me != null })
            },
            followUps = d.followUps.map { if (it.personId != null && it.personId !in people) it.copy(personId = null) else it },
            photos = d.photos.map { ph -> if (ph.personIds.all { it in people }) ph else ph.copy(personIds = ph.personIds.filter { it in people }) },
            notes = d.notes.filter { it.personId in people },
            connections = d.connections.filter { it.aId in people && it.bId in people },
            settings = d.settings.copy(order = d.settings.order.filter { it in people }),
        )
    }
}
