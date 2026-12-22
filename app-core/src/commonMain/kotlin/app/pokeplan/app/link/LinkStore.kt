package app.pokeplan.app.link

import app.pokeplan.kit.Names
import app.pokeplan.core.reward.KeptEvent
import app.pokeplan.core.reward.KeptModule
import app.pokeplan.core.reward.LinkEvent
import app.pokeplan.core.reward.LinkMoment
import app.pokeplan.core.reward.Reward
import app.pokeplan.core.reward.SafariEvent
import app.pokeplan.core.reward.SafariRules
import app.pokeplan.core.reward.OutbreakOption
import app.pokeplan.app.SafariDay
import app.pokeplan.kit.Check
import app.pokeplan.link.DateKind
import app.pokeplan.link.Era
import app.pokeplan.link.FollowUp
import app.pokeplan.link.FollowUpState
import app.pokeplan.link.FollowUpStatus
import app.pokeplan.link.ImportantDate
import app.pokeplan.link.LinkData
import app.pokeplan.link.LinkGroup
import app.pokeplan.link.LinkKinds
import app.pokeplan.link.LinkRules
import app.pokeplan.link.LinkSettings
import app.pokeplan.link.MemoryRichness
import app.pokeplan.link.SafariGate
import app.pokeplan.link.Memory
import app.pokeplan.link.MemoryPhoto
import app.pokeplan.link.PersonConnection
import app.pokeplan.link.PartialDate
import app.pokeplan.link.Person
import app.pokeplan.link.Profile
import app.pokeplan.link.ProfileKit
import app.pokeplan.link.birthdayOf
import app.pokeplan.link.PersonNote
import app.pokeplan.link.Sort
import app.pokeplan.plan.toLocalDateTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.random.Random
import app.pokeplan.app.FollowUpTask
import app.pokeplan.app.LinkWorld
import app.pokeplan.app.Logged
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.SavedDocument
import app.pokeplan.app.storage.Storage
import app.pokeplan.kit.newId

class LinkStore(
    private val storage: Storage,
    private val clock: Clock,
    private val world: LinkWorld,
    private val zone: TimeZone = TimeZone.currentSystemDefault(),
    private val rng: Random = Random,
) {
    private val document = SavedDocument(storage, LinkData.serializer(), json) { LinkData() }

    val data: LinkData get() = document.value

    /** Gives the main category back to people a group replaced it for, once (0.243.0), and keeps one birthday per person (0.352.0); nothing to do after that. */
    private fun migrate() {
        val next = LinkRules.withOneBirthday(LinkRules.withCategoriesBack(document.value))
        if (next != document.value) document.update { next }
    }

    init { migrate() }

    fun observe(listener: (LinkData) -> Unit): () -> Unit = document.observe(listener)

    private val nowMillis: Long get() = clock.nowMillis()
    val today: LocalDate get() = nowMillis.toLocalDateTime(zone).date

    fun reload() = document.reload()

    fun sync() = document.sync()

    private fun update(change: (LinkData) -> LinkData) = document.update(change)

    fun restore(snapshot: LinkData) = update { snapshot }

    private fun newId(): String = newId(nowMillis, rng)

    private fun pay(id: String, ref: String): List<Reward>? =
        if (!data.settings.postcardTrail) null else world.link(LinkEvent("link:followup:$id", LinkMoment.FOLLOW_UP, nowMillis, ref))

    /** A created record pays the small flat "record kept" reward once; the id holds only the kind and the random record id (LINK 9.2). */
    private fun keptRewards(kind: String, recordId: String): List<Reward> =
        if (!data.settings.postcardTrail) emptyList()
        else world.kept(KeptEvent("link:$kind:$recordId", KeptModule.LINK, nowMillis)).orEmpty()

    /** A brand-new memory pays once, by how much it holds; editing, importing or re-saving it never pays again (LINK 9.6). */
    private fun payMemory(m: Memory, photoCount: Int): List<Reward>? {
        if (!data.settings.postcardTrail) return null
        val details = MemoryRichness.details(m, photoCount)
        val kind = when {
            details >= MemoryRichness.VIVID_FROM -> LinkMoment.MEMORY_VIVID
            details >= MemoryRichness.RICH_FROM -> LinkMoment.MEMORY_RICH
            else -> LinkMoment.MEMORY
        }
        return world.link(LinkEvent("link:memory:${m.id}", kind, nowMillis, m.id))
    }

    val safariOn: Boolean get() = data.settings.postcardTrail && data.settings.safari

    fun safariPool(personId: String): List<OutbreakOption> =
        if (data.people.none { it.id == personId }) emptyList() else SafariRules.pool(LinkRules.safariRef(personId), LinkRules.safariSpread(data))

    private fun safariEvent(personId: String) =
        SafariEvent("link:safari:${LinkRules.safariRef(personId)}:${app.pokeplan.app.life.LifeLedger.gameDay(nowMillis, zone).toEpochDays()}", nowMillis, LinkRules.safariRef(personId), LinkRules.safariSpread(data))

    fun safariToday(personId: String): SafariDay = world.safariDay(safariEvent(personId).id)

    /** A person's Safari is open for visits once their card holds enough filled-in details ([SafariGate]). */
    fun safariReady(personId: String): Boolean = SafariGate.ready(data, personId)

    fun safariMissing(personId: String): Int = SafariGate.missing(data, personId)

    fun visitSafari(personId: String): List<Reward>? =
        if (!safariOn || data.people.none { it.id == personId } || !safariReady(personId)) null else world.safari(safariEvent(personId))

    fun addPerson(
        name: String, preferred: String = "", phone: String = "", email: String = "", organization: String = "", role: String = "", address: String = "",
        category: String = "", tags: List<String> = emptyList(), favorite: Boolean = false, pays: Boolean = true,
    ): Logged<Person> {
        val p = Person(
            newId(), name.trim(), preferred.trim(), phone.trim(), email.trim(), organization.trim(), role.trim(), address.trim(), category.trim(),
            Names.distinct(tags), favorite, nowMillis, nowMillis,
        )
        (LinkRules.checkPerson(p) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { it.copy(people = it.people + p) }
        migrate()
        return Logged(data.people.firstOrNull { it.id == p.id } ?: p, rewards = if (pays) keptRewards("person", p.id) else emptyList())
    }

    fun updatePerson(p: Person): Logged<Person> {
        val old = data.people.firstOrNull { it.id == p.id } ?: return Logged(null, "That person is gone.")
        fun others(main: String, more: List<String>) = (listOf(main) + more).map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val phones = others(p.phone, p.morePhones) // a cleared main number is taken by the next one
        val emails = others(p.email, p.moreEmails)
        val next = old.copy(
            name = p.name.trim(), preferred = p.preferred.trim(), phone = phones.firstOrNull().orEmpty(), email = emails.firstOrNull().orEmpty(),
            morePhones = phones.drop(1), moreEmails = emails.drop(1), organization = p.organization.trim(),
            role = p.role.trim(), address = p.address.trim(), category = p.category.trim(), tags = Names.distinct(p.tags),
            favorite = p.favorite, updatedMillis = nowMillis,
            groupIds = p.groupIds.filter { id -> data.settings.groups.any { it.id == id } }.distinct(),
        )
        (LinkRules.checkPerson(next) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { d -> d.copy(people = d.people.map { if (it.id == p.id) next else it }) }
        migrate()
        return Logged(data.people.firstOrNull { it.id == p.id } ?: next)
    }

    fun createMe(name: String): Logged<Person> {
        data.people.firstOrNull { it.isMe }?.let { return Logged(it) }
        val out = addPerson(name.ifBlank { "Me" }, category = "Me", pays = false)
        val made = out.record ?: return out
        val me = made.copy(isMe = true)
        update { d -> d.copy(people = d.people.map { if (it.id == me.id) me else it }) }
        return Logged(me)
    }

    fun updateProfile(personId: String, profile: Profile): Logged<Person> {
        val old = data.people.firstOrNull { it.id == personId } ?: return Logged(null, "That person is gone.")
        val next = old.copy(profile = ProfileKit.tidy(profile), updatedMillis = nowMillis)
        update { d -> d.copy(people = d.people.map { if (it.id == personId) next else it }) }
        return Logged(next)
    }

    fun setBirthday(personId: String, month: Int, day: Int, year: Int?): Logged<ImportantDate> {
        val old = data.birthdayOf(personId)
        return if (old == null) addDate(DateKind.BIRTHDAY, "Birthday", month, day, year, annual = true, personId = personId)
        else updateDate(old.copy(month = month, day = day, year = year))
    }

    fun setAvatar(id: String, speciesId: Int) = update { d -> d.copy(people = d.people.map { if (it.id == id) it.copy(avatar = speciesId.coerceAtLeast(0)) else it }) }

    /** Puts a person away or brings them back; the Me card cannot be archived. Their records stay, their reminders stop. */
    fun setArchived(id: String, archived: Boolean) = update { d -> d.copy(people = d.people.map { if (it.id == id && !it.isMe) it.copy(archived = archived) else it }) }

    fun setFavorite(id: String, favorite: Boolean) = update { d -> d.copy(people = d.people.map { if (it.id == id) it.copy(favorite = favorite) else it }) }

    fun possibleDuplicates(name: String, phone: String = "", email: String = "", exceptId: String? = null) = LinkRules.possibleDuplicates(data, name, phone, email, exceptId)

    fun directory(query: String = "", category: String? = null, tag: String? = null, favoritesOnly: Boolean = false, sort: Sort = Sort.NAME, group: String? = null, archivedOnly: Boolean = false) =
        LinkRules.directory(data, query, category, tag, favoritesOnly, sort, group, archivedOnly)

    /** Makes a group (a suggested one or the player's own); a name already used is refused. */
    fun addGroup(name: String): Logged<LinkGroup> {
        (LinkRules.checkGroup(data, name) as? Check.Refused)?.let { return Logged(null, it.reason) }
        val group = LinkGroup(newId(), name.trim())
        settings { it.copy(groups = it.groups + group) }
        return Logged(group)
    }

    fun renameGroup(id: String, name: String): Logged<LinkGroup> {
        val old = data.settings.groups.firstOrNull { it.id == id } ?: return Logged(null, "That group is gone.")
        (LinkRules.checkGroup(data, name, exceptId = id) as? Check.Refused)?.let { return Logged(null, it.reason) }
        val next = old.copy(name = name.trim())
        settings { s -> s.copy(groups = s.groups.map { if (it.id == id) next else it }) }
        return Logged(next)
    }

    /** Moves a group one place up (-1) or down (+1) in the player's order; the order is what the directory's Group sort follows. Membership is untouched. */
    fun moveGroup(id: String, step: Int) = settings { s ->
        val from = s.groups.indexOfFirst { it.id == id }
        val to = from + step
        if (from < 0 || to !in s.groups.indices) s else s.copy(groups = s.groups.toMutableList().also { it.add(to, it.removeAt(from)) })
    }

    /** Deletes the group only: nobody is deleted, they just stop being in it. */
    fun deleteGroup(id: String) = update { d ->
        d.copy(
            people = d.people.map { p -> if (id in p.groupIds) p.copy(groupIds = p.groupIds - id) else p },
            settings = d.settings.copy(groups = d.settings.groups.filterNot { it.id == id }),
        )
    }

    fun setGroups(personId: String, groupIds: List<String>) = update { d ->
        val known = d.settings.groups.map { it.id }.toSet()
        d.copy(people = d.people.map { if (it.id == personId) it.copy(groupIds = groupIds.filter { g -> g in known }.distinct(), updatedMillis = nowMillis) else it })
    }

    /** "My order": move a person one place up or down among the people the screen shows. Only the player arranges anyone. */
    fun moveInOrder(personId: String, visible: List<String>, step: Int) {
        val order = LinkRules.moved(data, visible, personId, step)
        if (order != data.settings.order) settings { it.copy(order = order) }
    }

    fun deletePerson(id: String, keepDates: Boolean, keepFollowUps: Boolean) = update { d ->
        d.copy(
            people = d.people.filterNot { it.id == id },
            notes = d.notes.filterNot { it.personId == id },
            // A couple's anniversary is also the other person's, so it stays with them whatever is chosen here.
            dates = d.dates.mapNotNull { dt ->
                when {
                    dt.partnerId == id -> dt.copy(partnerId = null)
                    dt.personId != id -> dt
                    dt.partnerId != null -> dt.copy(personId = dt.partnerId, partnerId = null)
                    keepDates -> dt.copy(personId = null)
                    else -> null
                }
            },
            followUps = if (keepFollowUps) d.followUps.map { if (it.personId == id) it.copy(personId = null) else it } else d.followUps.filterNot { it.personId == id },
            memories = d.memories.map { m -> if (id in m.personIds) m.copy(personIds = m.personIds - id) else m },
            photos = d.photos.map { ph -> if (id in ph.personIds) ph.copy(personIds = ph.personIds - id) else ph },
            connections = d.connections.filterNot { it.involves(id) },
            settings = if (id in d.settings.order) d.settings.copy(order = d.settings.order - id) else d.settings,
        )
    }

    fun addNote(personId: String, text: String): Logged<PersonNote> {
        if (data.people.none { it.id == personId }) return Logged(null, "That person is gone.")
        (LinkRules.checkNote(text) as? Check.Refused)?.let { return Logged(null, it.reason) }
        val n = PersonNote(newId(), personId, text.trim(), nowMillis)
        update { it.copy(notes = it.notes + n, people = it.people.map { p -> if (p.id == personId) p.copy(updatedMillis = nowMillis) else p }) }
        return Logged(n, rewards = keptRewards("note", n.id))
    }

    fun updateNote(id: String, text: String): Logged<PersonNote> {
        val old = data.notes.firstOrNull { it.id == id } ?: return Logged(null, "That note is gone.")
        (LinkRules.checkNote(text) as? Check.Refused)?.let { return Logged(null, it.reason) }
        val next = old.copy(text = text.trim())
        update { d -> d.copy(notes = d.notes.map { if (it.id == id) next else it }) }
        return Logged(next)
    }

    fun deleteNote(id: String) = update { d -> d.copy(notes = d.notes.filterNot { it.id == id }) }

    fun notesOf(personId: String): List<PersonNote> = data.notes.filter { it.personId == personId }.sortedByDescending { it.atMillis }

    fun addDate(kind: DateKind, title: String, month: Int, day: Int, year: Int? = null, annual: Boolean = true, personId: String? = null, note: String = "", remindDays: Int? = null, partnerId: String? = null): Logged<ImportantDate> {
        val remind = remindDays?.takeIf { it in LinkRules.REMIND_PRESETS }
        val me = personId?.takeIf { id -> data.people.any { it.id == id } }
        // An anniversary of someone with exactly one partner is that couple's anniversary, so it is saved once for both.
        val partner = if (kind != DateKind.ANNIVERSARY || me == null) null
        else partnerId ?: LinkRules.partnersOf(data, me).singleOrNull()?.id
        val d = ImportantDate(newId(), kind, title.trim(), month, day, year, annual, me, note.trim(), nowMillis, remind, partner)
        (LinkRules.checkDate(d) as? Check.Refused)?.let { return Logged(null, it.reason) }
        (LinkRules.checkDateIn(data, d) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { it.copy(dates = it.dates + d, settings = if (remind != null) it.settings.copy(reminders = true) else it.settings) }
        return Logged(d, rewards = keptRewards("date", d.id))
    }

    fun updateDate(d: ImportantDate): Logged<ImportantDate> {
        val old = data.dates.firstOrNull { it.id == d.id } ?: return Logged(null, "That date is gone.")
        val me = d.personId?.takeIf { id -> data.people.any { it.id == id } }
        val next = old.copy(
            kind = d.kind, title = d.title.trim(), month = d.month, day = d.day, year = d.year, annual = d.annual,
            personId = me, note = d.note.trim(),
            partnerId = d.partnerId.takeIf { d.kind == DateKind.ANNIVERSARY && me != null },
        )
        (LinkRules.checkDate(next) as? Check.Refused)?.let { return Logged(null, it.reason) }
        (LinkRules.checkDateIn(data, next, old) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { dd -> dd.copy(dates = dd.dates.map { if (it.id == d.id) next else it }) }
        return Logged(next)
    }

    fun deleteDate(id: String) = update { d -> d.copy(dates = d.dates.filterNot { it.id == id }) }

    fun connectionsOf(personId: String): List<Pair<PersonConnection, Person>> = LinkRules.connectionsOf(data, personId)

    /** Records how two people are connected, on both profiles; refused for the same person, a missing one, a blank or a repeated word. */
    fun addConnection(aId: String, bId: String, label: String): Logged<PersonConnection> {
        (LinkRules.checkConnection(data, aId, bId, label) as? Check.Refused)?.let { return Logged(null, it.reason) }
        val c = PersonConnection(newId(), aId, bId, label.trim(), nowMillis)
        update { d -> shareAnniversary(d.copy(connections = d.connections + c), c) }
        return Logged(c, rewards = keptRewards("connection", c.id))
    }

    fun updateConnection(id: String, label: String): Logged<PersonConnection> {
        val old = data.connections.firstOrNull { it.id == id } ?: return Logged(null, "That connection is gone.")
        (LinkRules.checkConnection(data, old.aId, old.bId, label, exceptId = id) as? Check.Refused)?.let { return Logged(null, it.reason) }
        val c = old.copy(label = label.trim())
        update { d -> shareAnniversary(d.copy(connections = d.connections.map { if (it.id == id) c else it }), c) }
        return Logged(c)
    }

    /**
     * Two people who just became partners share one anniversary instead of two: each one's own anniversary on the same day becomes a
     * single record held by both (the older one, with its year and reminder), and a lone anniversary of either becomes theirs together.
     * Different days are left alone for the player to settle, and a couple that already has a shared anniversary changes nothing.
     */
    private fun shareAnniversary(d: LinkData, c: PersonConnection): LinkData {
        if (!LinkRules.isPartnerWord(c.label)) return d
        if (d.dates.any { it.kind == DateKind.ANNIVERSARY && it.partnerId != null && it.involves(c.aId) && it.involves(c.bId) }) return d
        val solos = d.dates.filter { it.kind == DateKind.ANNIVERSARY && it.partnerId == null && (it.personId == c.aId || it.personId == c.bId) }
        val a = solos.filter { it.personId == c.aId }
        val b = solos.filter { it.personId == c.bId }
        fun with(x: ImportantDate, other: String) = x.copy(partnerId = other)
        if (a.size == 1 && b.size == 1 && a[0].month == b[0].month && a[0].day == b[0].day) {
            val (keep, drop) = if (a[0].createdMillis <= b[0].createdMillis) a[0] to b[0] else b[0] to a[0]
            val shared = with(keep, drop.personId!!).copy(year = keep.year ?: drop.year, remindDays = keep.remindDays ?: drop.remindDays)
            return d.copy(dates = d.dates.mapNotNull { if (it.id == keep.id) shared else if (it.id == drop.id) null else it })
        }
        val only = solos.singleOrNull() ?: return d
        val other = if (only.personId == c.aId) c.bId else c.aId
        return d.copy(dates = d.dates.map { if (it.id == only.id) with(it, other) else it })
    }

    fun removeConnection(id: String) = update { d -> d.copy(connections = d.connections.filterNot { it.id == id }) }

    fun memories(): List<Memory> = LinkRules.memoryOrder(data.memories)

    fun memoriesOf(personId: String): List<Memory> = LinkRules.memoriesOf(data, personId)

    fun memoriesInEra(eraId: String): List<Memory> = LinkRules.memoriesInEra(data, eraId)

    fun eras(): List<Era> = LinkRules.eraOrder(data.eras)

    fun onThisDay(day: LocalDate = today): List<Memory> = LinkRules.onThisDay(data, day)

    fun metUp(personId: String): LocalDate? = LinkRules.metUpOf(data, personId)

    fun addMemory(
        title: String, date: PartialDate = PartialDate(), note: String = "", time: String = "", place: String = "",
        personIds: List<String> = emptyList(), eraIds: List<String> = emptyList(),
    ): Logged<Memory> {
        val m = Memory(
            newId(), title.trim(), note.trim(), date, time.trim(), place.trim(),
            personIds.filter { id -> data.people.any { it.id == id } }.distinct(),
            eraIds.filter { id -> data.eras.any { it.id == id } }.distinct(),
            nowMillis, nowMillis,
        )
        (LinkRules.checkMemory(m) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { it.copy(memories = it.memories + m) }
        return Logged(m)
    }

    fun updateMemory(m: Memory): Logged<Memory> {
        val old = data.memories.firstOrNull { it.id == m.id } ?: return Logged(null, "That memory is gone.")
        val next = old.copy(
            title = m.title.trim(), note = m.note.trim(), date = m.date, time = m.time.trim(), place = m.place.trim(),
            personIds = m.personIds.filter { id -> data.people.any { it.id == id } }.distinct(),
            eraIds = m.eraIds.filter { id -> data.eras.any { it.id == id } }.distinct(),
            updatedMillis = nowMillis,
        )
        (LinkRules.checkMemory(next, LinkRules.photosOf(data, m.id).size) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { d -> d.copy(memories = d.memories.map { if (it.id == m.id) next else it }) }
        return Logged(next)
    }

    /** A picture waiting in a form for Save: [image] is base64, as the picture pickers give it. */
    data class NewPhoto(val image: String, val mime: String = "image/png", val caption: String = "", val personIds: List<String> = emptyList(), val cover: Boolean = false)

    /**
     * Saves a memory and every photo change the form staged as ONE write (owner's Sprint 1 list): the text, the added
     * pictures, the removed pictures and the edited captions all land together or not at all, so a refusal anywhere
     * (a picture that is too big, a memory with nothing in it) leaves the archive exactly as it was, and Cancel is
     * simply not calling this. [id] null makes a new memory. Photos of other memories are never touched: a removal
     * or a caption edit naming a picture that is not this memory's is ignored.
     */
    fun saveMemory(
        id: String?, title: String, date: PartialDate = PartialDate(), note: String = "", time: String = "", place: String = "",
        personIds: List<String> = emptyList(), eraIds: List<String> = emptyList(),
        addPhotos: List<NewPhoto> = emptyList(), removePhotoIds: Set<String> = emptySet(), captions: Map<String, String> = emptyMap(),
        photoPeople: Map<String, List<String>> = emptyMap(), coverPhotoId: String? = null,
    ): Logged<Memory> {
        val old = id?.let { want -> data.memories.firstOrNull { it.id == want } ?: return Logged(null, "That memory is gone.") }
        val memoryId = old?.id ?: newId()
        // A photo can only show people the memory names: an untick in the memory takes the tag off its pictures too.
        val here = personIds.filter { pid -> data.people.any { it.id == pid } }.distinct()
        fun tags(wanted: List<String>) = wanted.filter { it in here }.distinct()
        val kept = data.photos.filter { it.memoryId == memoryId && it.id !in removePhotoIds }
            .map { p -> (captions[p.id]?.let { p.copy(caption = it.trim()) } ?: p).let { it.copy(personIds = tags(photoPeople[p.id] ?: it.personIds)) } }
        val added = addPhotos.map { MemoryPhoto(newId(), memoryId, it.caption.trim(), it.mime, it.image, nowMillis, personIds = tags(it.personIds)) }
        // The cover: a new picture marked as cover, else the named one ("" clears it; null leaves the memory's choice), and only a photo the memory keeps.
        val wanted = addPhotos.indexOfFirst { it.cover }.takeIf { it >= 0 }?.let { added[it].id } ?: (coverPhotoId ?: old?.coverId).takeIf { !it.isNullOrEmpty() }
        val cover = wanted?.takeIf { w -> (kept + added).any { it.id == w } }
        if (kept.size + added.size > LinkRules.PHOTOS_PER_MEMORY_MAX) return Logged(null, "A memory keeps up to ${LinkRules.PHOTOS_PER_MEMORY_MAX} photos.")
        // A kept photo whose bytes live in a file has empty data here; its image was checked when it was added.
        (kept + added).forEach { p -> (LinkRules.checkPhoto(p, 0, stored = p.data.isEmpty() && p in kept) as? Check.Refused)?.let { return Logged(null, it.reason) } }
        val next = Memory(
            memoryId, title.trim(), note.trim(), date, time.trim(), place.trim(),
            here,
            eraIds.filter { eid -> data.eras.any { it.id == eid } }.distinct(),
            old?.createdMillis ?: nowMillis, nowMillis, cover,
        )
        (LinkRules.checkMemory(next, kept.size + added.size) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { d ->
            d.copy(
                memories = if (old == null) d.memories + next else d.memories.map { if (it.id == memoryId) next else it },
                photos = d.photos.filterNot { it.memoryId == memoryId } + kept + added,
            )
        }
        val rewards = if (old == null) payMemory(next, kept.size + added.size) else null
        return Logged(next, rewards = rewards.orEmpty())
    }

    fun deleteMemory(id: String) = update { d ->
        d.copy(memories = d.memories.filterNot { it.id == id }, photos = d.photos.filterNot { it.memoryId == id })
    }

    fun photosOf(memoryId: String): List<MemoryPhoto> = LinkRules.photosOf(data, memoryId)

    /** A memory's name in a list or picker: its title, else its note, date or what it holds (a memory may have no title). */
    fun memoryLabel(m: Memory): String = LinkRules.memoryLabel(m, LinkRules.photosOf(data, m.id).size)

    fun photosOfPerson(personId: String): List<MemoryPhoto> = LinkRules.photosOfPerson(data, personId)

    /** Adds a picture to a memory; [image] is the base64 the picture picker gave the UI. */
    fun addPhoto(memoryId: String, image: String, mime: String = "image/png", caption: String = ""): Logged<MemoryPhoto> {
        if (data.memories.none { it.id == memoryId }) return Logged(null, "That memory is gone.")
        val p = MemoryPhoto(newId(), memoryId, caption.trim(), mime, image, nowMillis)
        (LinkRules.checkPhoto(p, LinkRules.photosOf(data, memoryId).size) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { d ->
            d.copy(photos = d.photos + p, memories = d.memories.map { if (it.id == memoryId) it.copy(updatedMillis = nowMillis) else it })
        }
        return Logged(p)
    }

    fun updatePhotoCaption(id: String, caption: String): Logged<MemoryPhoto> {
        val old = data.photos.firstOrNull { it.id == id } ?: return Logged(null, "That picture is gone.")
        val next = old.copy(caption = Names.tidy(caption, LinkRules.PHOTO_CAPTION_MAX))
        update { d -> d.copy(photos = d.photos.map { if (it.id == id) next else it }) }
        return Logged(next)
    }

    /** Keeps the photo turned [turns] quarter turns clockwise (any integer; stored as 0 to 3). The image itself is untouched. */
    fun setPhotoRotation(id: String, turns: Int): Logged<MemoryPhoto> {
        val old = data.photos.firstOrNull { it.id == id } ?: return Logged(null, "That picture is gone.")
        val next = old.copy(rotation = ((turns % 4) + 4) % 4)
        if (next != old) update { d -> d.copy(photos = d.photos.map { if (it.id == id) next else it }) }
        return Logged(next)
    }

    fun addEra(title: String, start: PartialDate = PartialDate(), end: PartialDate = PartialDate(), note: String = ""): Logged<Era> {
        val e = Era(newId(), title.trim(), note.trim(), start, end, nowMillis, nowMillis)
        (LinkRules.checkEra(e) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { it.copy(eras = it.eras + e) }
        return Logged(e, rewards = keptRewards("era", e.id))
    }

    fun updateEra(e: Era): Logged<Era> {
        val old = data.eras.firstOrNull { it.id == e.id } ?: return Logged(null, "That era is gone.")
        val next = old.copy(title = e.title.trim(), note = e.note.trim(), start = e.start, end = e.end, updatedMillis = nowMillis)
        (LinkRules.checkEra(next) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { d -> d.copy(eras = d.eras.map { if (it.id == e.id) next else it }) }
        return Logged(next)
    }

    /** Deletes the era only: its memories stay, without it. */
    fun deleteEra(id: String) = update { d ->
        d.copy(
            eras = d.eras.filterNot { it.id == id },
            memories = d.memories.map { m -> if (id in m.eraIds) m.copy(eraIds = m.eraIds - id) else m },
        )
    }

    fun upcoming(withinDays: Int = LinkRules.DATES_SOON_DAYS) = LinkRules.upcoming(data, today, withinDays)

    fun allDates() = LinkRules.allDates(data, today)

    fun planImport(cards: List<app.pokeplan.link.ContactCard>) = app.pokeplan.link.ContactImport.plan(data, cards)

    /** What [cards] say differently from the people they belong to (REP-043): [links] is contact id to person, beside the known ones. */
    fun contactChanges(cards: List<app.pokeplan.link.ContactCard>, links: Map<String, String> = emptyMap()): List<app.pokeplan.link.PersonChanges> =
        cards.mapNotNull { c ->
            val p = data.people.firstOrNull { it.id == links[c.sourceId] } ?: data.people.firstOrNull { c.sourceId.isNotBlank() && it.sourceId == c.sourceId }
                ?: return@mapNotNull null
            val found = app.pokeplan.link.ContactImport.changes(p, c, data.dates.any { it.personId == p.id && it.kind == DateKind.BIRTHDAY })
            if (found.isEmpty()) null else app.pokeplan.link.PersonChanges(p.id, c, found)
        }

    /** Writes what the player picked for one person. Returns how many values changed. */
    fun applyContactChanges(
        found: app.pokeplan.link.PersonChanges, choices: List<app.pokeplan.link.ChangeChoice>, remindDays: Int? = null,
    ): Int {
        val remind = remindDays?.takeIf { it in LinkRules.REMIND_PRESETS }
        val picks = found.changes.zip(choices).filter { (change, choice) -> if (change.extra) choice.keepOther else choice.useTheirs || choice.keepOther }
        if (picks.isEmpty()) return 0
        var count = 0
        update { d0 ->
            count = 0
            val p = d0.people.firstOrNull { it.id == found.personId } ?: return@update d0
            val next = app.pokeplan.link.ContactImport.apply(p, picks, nowMillis)
            if ((LinkRules.checkPerson(next) as? Check.Refused) != null) return@update d0
            var d = d0.copy(people = d0.people.map { if (it.id == p.id) next else it })
            count = picks.count { it.first.field != app.pokeplan.link.ContactField.BIRTHDAY }
            val b = found.card.birthday
            if (b != null && picks.any { it.first.field == app.pokeplan.link.ContactField.BIRTHDAY } && d.dates.none { it.personId == p.id && it.kind == DateKind.BIRTHDAY }) {
                val date = ImportantDate(newId(), DateKind.BIRTHDAY, "Birthday", b.month, b.day, b.year, true, p.id, "", nowMillis, remind)
                if (LinkRules.checkDate(date) == Check.Ok) {
                    d = d.copy(dates = d.dates + date, settings = if (remind != null) d.settings.copy(reminders = true) else d.settings)
                    count++
                }
            }
            d
        }
        return count
    }

    /** [d] with [p] in the groups named, making a LINK group only for a name it does not have (REP-079). */
    private fun joinGroups(d: LinkData, p: Person, names: List<String>): LinkData {
        var groups = d.settings.groups
        var ids = p.groupIds
        for (raw in names) {
            val name = Names.tidy(raw, LinkRules.TAG_MAX)
            if (name.isBlank()) continue
            val group = groups.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: LinkGroup(newId(), name).also { groups = groups + it }
            if (group.id !in ids) ids = ids + group.id
        }
        if (ids == p.groupIds && groups == d.settings.groups) return d
        return d.copy(
            settings = d.settings.copy(groups = groups),
            people = d.people.map { if (it.id == p.id) it.copy(groupIds = ids, updatedMillis = nowMillis) else it },
        )
    }

    fun importContacts(picks: List<app.pokeplan.link.ImportPick>, remindDays: Int? = null, withGroups: Boolean = false): app.pokeplan.link.ImportResult {
        val remind = remindDays?.takeIf { it in LinkRules.REMIND_PRESETS }
        var added = 0; var linked = 0; var birthdays = 0; var skipped = 0
        update { d0 ->
            added = 0; linked = 0; birthdays = 0; skipped = 0
            var d = d0
            for (pick in picks) {
                val c = pick.card
                val existing = (pick.linkTo ?: d.people.firstOrNull { c.sourceId.isNotBlank() && it.sourceId == c.sourceId }?.id)?.let { id -> d.people.firstOrNull { it.id == id } }
                if (pick.linkTo != null && existing == null) { skipped++; continue }
                val person = if (existing != null) {
                    val filled = app.pokeplan.link.ContactImport.fill(existing, c, nowMillis)
                    if ((LinkRules.checkPerson(filled) as? Check.Refused) != null) { skipped++; continue }
                    if (filled != existing) { d = d.copy(people = d.people.map { if (it.id == existing.id) filled else it }); linked++ } else skipped++
                    filled
                } else {
                    val p = app.pokeplan.link.ContactImport.newPerson(c, newId(), nowMillis)
                    if ((LinkRules.checkPerson(p) as? Check.Refused) != null) { skipped++; continue }
                    d = d.copy(people = d.people + p); added++
                    p
                }
                if (withGroups) d = joinGroups(d, person, c.groups)
                val b = c.birthday
                if (b != null && d.dates.none { it.personId == person.id && it.kind == DateKind.BIRTHDAY }) {
                    val date = ImportantDate(newId(), DateKind.BIRTHDAY, "Birthday", b.month, b.day, b.year, true, person.id, "", nowMillis, remind)
                    if (LinkRules.checkDate(date) == Check.Ok) { d = d.copy(dates = d.dates + date); birthdays++ }
                }
            }
            if (remind != null && birthdays > 0) d = d.copy(settings = d.settings.copy(reminders = true))
            d
        }
        return app.pokeplan.link.ImportResult(added, linked, birthdays, skipped)
    }

    fun addFollowUp(title: String, personId: String? = null, due: LocalDate? = null, note: String = ""): Logged<FollowUp> {
        val f = FollowUp(newId(), title.trim(), personId?.takeIf { id -> data.people.any { it.id == id } }, due, note.trim(), createdMillis = nowMillis, updatedMillis = nowMillis)
        (LinkRules.checkFollowUp(f) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { it.copy(followUps = it.followUps + f) }
        return Logged(f, rewards = keptRewards("followup", f.id))
    }

    fun updateFollowUp(f: FollowUp): Logged<FollowUp> {
        val old = data.followUps.firstOrNull { it.id == f.id } ?: return Logged(null, "That to do is gone.")
        val next = old.copy(title = f.title.trim(), personId = f.personId?.takeIf { id -> data.people.any { it.id == id } }, due = f.due, note = f.note.trim(), updatedMillis = nowMillis)
        (LinkRules.checkFollowUp(next) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { d -> d.copy(followUps = d.followUps.map { if (it.id == f.id) next else it }) }
        return Logged(next)
    }

    private fun change(id: String, to: (FollowUp) -> FollowUp) = update { d -> d.copy(followUps = d.followUps.map { if (it.id == id) to(it) else it }) }

    fun complete(id: String): Logged<FollowUp> {
        val f = data.followUps.firstOrNull { it.id == id } ?: return Logged(null, "That to do is gone.")
        if (f.status != FollowUpStatus.OPEN) return Logged(null, "That to do is not open.")
        if (world.followUpTask(f.id) != null) return Logged(null, IN_PLAN)
        val before = data
        val pays = LinkRules.pays(before, f)
        change(id) { it.copy(status = FollowUpStatus.COMPLETED, completedMillis = nowMillis, completedDay = today, updatedMillis = nowMillis) }
        val rewards = if (pays) pay(f.id, f.id) else null
        if (rewards != null) change(id) { it.copy(paid = true) }
        return Logged(data.followUps.first { it.id == id }, rewards = rewards.orEmpty())
    }

    fun convertToPlan(id: String): FollowUpTask? {
        val f = data.followUps.firstOrNull { it.id == id }?.takeIf { it.status == FollowUpStatus.OPEN } ?: return null
        val task = world.planFollowUp(f.id, f.title, f.due) ?: return null
        if (!f.converted) change(id) { it.copy(converted = true, updatedMillis = nowMillis) }
        return task
    }

    fun planTask(id: String): FollowUpTask? = world.followUpTask(id)

    fun syncFromPlan() {
        val tasks = data.followUps.filter { it.converted }.mapNotNull { f -> world.followUpTask(f.id)?.let { f.id to it } }.toMap()
        if (tasks.none { (id, t) -> data.followUps.first { it.id == id }.status.let { s -> (t.done && s == FollowUpStatus.OPEN) || (!t.done && s == FollowUpStatus.COMPLETED) } }) return
        update { d ->
            d.copy(followUps = d.followUps.map { f ->
                val t = tasks[f.id] ?: return@map f
                when {
                    t.done && f.status == FollowUpStatus.OPEN -> {
                        val at = t.doneAtMillis ?: nowMillis
                        f.copy(status = FollowUpStatus.COMPLETED, completedMillis = at, completedDay = at.toLocalDateTime(zone).date, updatedMillis = nowMillis)
                    }
                    !t.done && f.status == FollowUpStatus.COMPLETED -> f.copy(status = FollowUpStatus.OPEN, updatedMillis = nowMillis)
                    else -> f
                }
            })
        }
    }

    fun reopen(id: String) = if (world.followUpTask(id) != null) Unit else change(id) { if (it.status == FollowUpStatus.OPEN) it else it.copy(status = FollowUpStatus.OPEN, updatedMillis = nowMillis) }

    fun cancel(id: String) = if (world.followUpTask(id) != null) Unit else change(id) { if (it.status == FollowUpStatus.OPEN) it.copy(status = FollowUpStatus.CANCELLED, completedMillis = nowMillis, updatedMillis = nowMillis) else it }

    fun deleteFollowUp(id: String) = update { d -> d.copy(followUps = d.followUps.filterNot { it.id == id }) }

    fun openFollowUps(personId: String? = null) = LinkRules.open(data, today, personId)

    fun dueNow(): List<FollowUp> = openFollowUps().filter { LinkRules.state(it, today) == FollowUpState.DUE && world.followUpTask(it.id) == null }

    fun followUpHistory(personId: String? = null) = LinkRules.history(data, personId)

    fun search(text: String, filter: app.pokeplan.link.SearchFilter = app.pokeplan.link.SearchFilter()) = LinkRules.search(data, text, filter)

    private fun settings(change: (LinkSettings) -> LinkSettings) = update { it.copy(settings = change(it.settings)) }

    fun setPostcardTrail(on: Boolean) = settings { it.copy(postcardTrail = on) }

    fun setSafari(on: Boolean) = settings { it.copy(safari = on) }

    fun setGalleryView(columns: Int, titles: Boolean, sort: String, descending: Boolean) = settings {
        it.copy(galleryColumns = columns.coerceIn(2, 6), galleryTitles = titles, gallerySort = sort, galleryDescending = descending)
    }

    fun markTutorialSeen() = settings { it.copy(tutorialSeen = true) }

    /** Adds a word of the player's own to the main category list, beside the starting ones. */
    /** The slambook questions offered for a category (blank for the general set): the player's own set, else the starting one. */
    fun questionsFor(category: String): List<String> = ProfileKit.questionsFor(data.settings, category)

    /** Saves the player's version of a category's question set; answers already written are untouched, and no other set changes. */
    fun setQuestions(category: String, questions: List<String>) = settings { ProfileKit.withQuestions(it, category, questions) }

    /** The slambook set picked for one person; answers stay whatever is picked. */
    fun pickQuestions(personId: String, set: String) = update { d ->
        d.copy(people = d.people.map { if (it.id == personId) it.copy(questionSet = set.ifBlank { "General" }, updatedMillis = nowMillis) else it })
    }

    fun resetQuestions(category: String) = settings { ProfileKit.withQuestions(it, category, null) }

    fun setReminders(on: Boolean) = settings { it.copy(reminders = on) }

    fun setReminderHour(hour: Int) = settings { it.copy(reminderHour = hour.coerceIn(0, 23)) }

    fun setReminderNames(on: Boolean) = settings { it.copy(reminderNames = on) }

    fun setDateRemind(id: String, days: Int?) {
        if (days != null && days !in LinkRules.REMIND_PRESETS) return
        update { d -> d.copy(dates = d.dates.map { if (it.id == id) it.copy(remindDays = days) else it }, settings = if (days != null) d.settings.copy(reminders = true) else d.settings) }
    }

    fun setFollowUpRemind(id: String, on: Boolean) {
        if (on && data.followUps.firstOrNull { it.id == id }?.converted == true) return
        change(id) { it.copy(remind = on) }
    }

    /** Counts references to things that are gone; changes nothing. */
    fun checkIntegrity(): app.pokeplan.link.IntegrityReport = LinkRules.integrity(data)

    /**
     * Drops references to what is gone and keeps every photo: photos whose memory is gone move, nine at a time, into new "Recovered photos"
     * memories. Returns what was found before the repair, so the screen can say what it fixed; one write, all or nothing.
     */
    fun repair(): app.pokeplan.link.IntegrityReport {
        val found = LinkRules.integrity(data)
        if (found.fixable == 0) return found
        update { d ->
            val clean = LinkRules.withoutDanglingLinks(d)
            val live = clean.memories.map { it.id }.toSet()
            val orphans = clean.photos.filter { it.memoryId !in live }
            if (orphans.isEmpty()) clean
            else {
                val homes = orphans.chunked(LinkRules.PHOTOS_PER_MEMORY_MAX).mapIndexed { i, chunk ->
                    Memory(newId(), if (i == 0) "Recovered photos" else "Recovered photos ${i + 1}", createdMillis = nowMillis, updatedMillis = nowMillis) to chunk
                }
                val moved = homes.flatMap { (home, chunk) -> chunk.map { it.id to home.id } }.toMap()
                clean.copy(memories = clean.memories + homes.map { it.first }, photos = clean.photos.map { p -> moved[p.id]?.let { p.copy(memoryId = it) } ?: p })
            }
        }
        return found
    }

    /** The export carries every photo's bytes inline as base64, wherever the store keeps them. */
    fun export(kinds: Set<LinkKinds> = LinkKinds.entries.toSet()): String = LinkExport.json(withPhotoBytes(data), kinds)

    /** A photo's image: the inline base64 when it has one (added this session), otherwise the file the store keeps it in; null when neither exists. */
    @OptIn(ExperimentalEncodingApi::class)
    fun photoBytes(photo: MemoryPhoto): ByteArray? =
        if (photo.data.isNotEmpty()) runCatching { Base64.decode(photo.data) }.getOrNull() else storage.photo(photo.id)

    @OptIn(ExperimentalEncodingApi::class)
    private fun withPhotoBytes(d: LinkData): LinkData =
        if (d.photos.none { it.data.isEmpty() }) d
        else d.copy(photos = d.photos.map { p -> if (p.data.isNotEmpty()) p else storage.photo(p.id)?.let { p.copy(data = Base64.encode(it)) } ?: p })

    /** Erasing is final (no Undo), so the files of photos no longer in the data go at once instead of after the usual grace. */
    private fun dropPhotoFiles() = storage.sweepPhotos(data.photos.map { it.id }.toSet(), 0L)

    fun erase(kind: LinkKinds) { update { LinkExport.without(it, kind) }; if (kind == LinkKinds.MEMORIES) dropPhotoFiles() }

    fun eraseAll() { update { d -> LinkKinds.entries.fold(d) { acc, k -> LinkExport.without(acc, k) } }; dropPhotoFiles() }

    fun resetAll() { update { LinkData() }; dropPhotoFiles() }

    companion object {
        const val IN_PLAN = "This one is in Plan now. Finish it there."

        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    }
}

object LinkExport {
    private val pretty = Json { encodeDefaults = true; prettyPrint = true }

    private val fields: Map<LinkKinds, List<String>> = mapOf(
        LinkKinds.PEOPLE to listOf("people", "notes", "connections"),
        LinkKinds.DATES to listOf("dates"),
        LinkKinds.FOLLOW_UPS to listOf("followUps"),
        LinkKinds.MEMORIES to listOf("memories", "eras", "photos"),
    )

    fun json(data: LinkData, kinds: Set<LinkKinds>): String {
        val all = LinkStore.json.encodeToJsonElement(LinkData.serializer(), data) as JsonObject
        val chosen = all.filterKeys { key -> fields.any { (kind, names) -> kind in kinds && key in names } }
        // The group names go with the people, since each person's groups are ids into this list.
        val groups = if (LinkKinds.PEOPLE in kinds) mapOf("groups" to LinkStore.json.encodeToJsonElement(ListSerializer(LinkGroup.serializer()), data.settings.groups)) else emptyMap()
        return pretty.encodeToString(JsonObject.serializer(), JsonObject(mapOf("format" to JsonPrimitive("pokelife-link-export")) + chosen + groups))
    }

    fun without(d: LinkData, kind: LinkKinds): LinkData = when (kind) {
        LinkKinds.PEOPLE -> d.copy(
            people = emptyList(), notes = emptyList(), connections = emptyList(), dates = d.dates.map { it.copy(personId = null) }, followUps = d.followUps.map { it.copy(personId = null) },
            memories = d.memories.map { it.copy(personIds = emptyList()) },
            settings = d.settings.copy(groups = emptyList(), order = emptyList(), categories = emptyList()),
        )
        LinkKinds.DATES -> d.copy(dates = emptyList())
        LinkKinds.FOLLOW_UPS -> d.copy(followUps = emptyList())
        LinkKinds.MEMORIES -> d.copy(memories = emptyList(), eras = emptyList(), photos = emptyList())
    }
}
