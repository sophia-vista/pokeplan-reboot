package app.pokeplan.link

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
data class Person(
    val id: String,
    val name: String,
    val preferred: String = "",
    val phone: String = "",
    val email: String = "",
    val organization: String = "",
    val role: String = "",
    val address: String = "",
    val category: String = "",
    val tags: List<String> = emptyList(),
    val favorite: Boolean = false,
    val createdMillis: Long = 0,
    val updatedMillis: Long = 0,
    val sourceId: String = "",
    val isMe: Boolean = false,
    val profile: Profile = Profile(),
    val avatar: Int = 0,
    /** The groups this person belongs to ([LinkSettings.groups] ids); any number, optional. */
    val groupIds: List<String> = emptyList(),
    /** Put away (LINK.md 2.1): out of the People list and the pickers, its reminders stopped; its memories, dates and photos stay. Never the Me card. */
    val archived: Boolean = false,
    /** Further numbers and addresses (REP-043). [phone] and [email] stay the main ones: Call, Message and Email use them. */
    val morePhones: List<String> = emptyList(),
    val moreEmails: List<String> = emptyList(),
    /** The slambook question set picked for this person; blank follows the category (REP-217). */
    val questionSet: String = "",
) {
    val phones: List<String> get() = (listOf(phone) + morePhones).filter { it.isNotBlank() }
    val emails: List<String> get() = (listOf(email) + moreEmails).filter { it.isNotBlank() }
}

/** A named group of people the player makes (Family, Climbing club). Never a score or a ranking. */
@Serializable
data class LinkGroup(val id: String, val name: String)

/**
 * A date as precisely as the player knows it: a full day, a month, a year, or nothing; [approximate] marks a
 * remembered "around then" without inventing a day. Month without a year and day without a month are not allowed;
 * everything blank is an unknown date.
 */
@Serializable
data class PartialDate(
    val year: Int? = null,
    val month: Int? = null,
    val day: Int? = null,
    val approximate: Boolean = false,
) {
    val known: Boolean get() = year != null || month != null || day != null
}

/** One memory in the archive: an event, gathering, trip, milestone or everyday experience worth keeping. */
@Serializable
data class Memory(
    val id: String,
    val title: String,
    val note: String = "",
    val date: PartialDate = PartialDate(),
    val time: String = "",
    val place: String = "",
    val personIds: List<String> = emptyList(),
    val eraIds: List<String> = emptyList(),
    val createdMillis: Long = 0,
    val updatedMillis: Long = 0,
    /** The photo the player chose to stand for the memory in previews (the timeline row); null or a photo that is gone means its first photo. Additive, no schema step. */
    val coverId: String? = null,
)

/** One photo in a memory: the image is a base64 string (PNG, JPEG or WebP), stored once and referenced from its memory. */
@Serializable
data class MemoryPhoto(
    val id: String,
    val memoryId: String,
    val caption: String = "",
    val mime: String = "image/png",
    /** The image bytes as standard base64, with no `data:` prefix. */
    val data: String,
    val addedMillis: Long = 0,
    /** Quarter turns clockwise the player gave the photo (0 to 3); the stored image is never changed, so a turn can always be undone. */
    val rotation: Int = 0,
    /** Who the player says is in this picture, chosen by hand from the memory's people (never worked out from the image). Empty means not tagged. */
    val personIds: List<String> = emptyList(),
)

/** A life chapter the player makes by hand; [start] and [end] may each be partial or open. Eras may overlap. */
@Serializable
data class Era(
    val id: String,
    val title: String,
    val note: String = "",
    val start: PartialDate = PartialDate(),
    val end: PartialDate = PartialDate(),
    val createdMillis: Long = 0,
    val updatedMillis: Long = 0,
)

/**
 * An explicit connection between two people the player recorded (REP-084): "family", "colleague", the player's own word. It has no
 * direction (the one word is shown on both profiles), is never inferred, and is never a score. [aId] and [bId] are two different people.
 */
@Serializable
data class PersonConnection(val id: String, val aId: String, val bId: String, val label: String, val createdMillis: Long = 0) {
    fun involves(personId: String): Boolean = aId == personId || bId == personId
    fun otherThan(personId: String): String = if (aId == personId) bId else aId
}

@Serializable
data class PersonNote(val id: String, val personId: String, val text: String, val atMillis: Long = 0)

@Serializable
enum class DateKind(val label: String) { BIRTHDAY("Birthday"), ANNIVERSARY("Anniversary"), MILESTONE("Milestone"), CUSTOM("Date") }

@Serializable
data class ImportantDate(
    val id: String,
    val kind: DateKind,
    val title: String,
    val month: Int,
    val day: Int,
    val year: Int? = null,
    val annual: Boolean = true,
    val personId: String? = null,
    val note: String = "",
    val createdMillis: Long = 0,
    val remindDays: Int? = null,
    /** The other person of a couple's [DateKind.ANNIVERSARY]: one record held by both, so it shows on both profiles and reminds once. Null for every other date. */
    val partnerId: String? = null,
) {
    fun involves(id: String): Boolean = personId == id || partnerId == id
}

@Serializable
enum class FollowUpStatus { OPEN, COMPLETED, CANCELLED }

@Serializable
data class FollowUp(
    val id: String,
    val title: String,
    val personId: String? = null,
    val due: LocalDate? = null,
    val note: String = "",
    val status: FollowUpStatus = FollowUpStatus.OPEN,
    val createdMillis: Long = 0,
    val updatedMillis: Long = 0,
    val completedMillis: Long? = null,
    val completedDay: LocalDate? = null,
    val paid: Boolean = false,
    val converted: Boolean = false,
    val remind: Boolean = false,
)

enum class FollowUpState(val label: String) { UPCOMING("Upcoming"), DUE("Due"), COMPLETED("Completed"), CANCELLED("Cancelled") }

@Serializable
data class LinkSettings(
    val postcardTrail: Boolean = true,
    val safari: Boolean = true,
    val tutorialSeen: Boolean = false,
    val categories: List<String> = emptyList(),
    /** Set once the one-time repair that gives the main category back to people a group replaced it for has run (0.243.0). */
    val categoriesRestored: Boolean = false,
    val groups: List<LinkGroup> = emptyList(),
    /** The player's own arrangement of people (ids), used by the "My order" sort; people not listed follow by name. */
    val order: List<String> = emptyList(),
    val reminders: Boolean = false,
    val reminderHour: Int = 9,
    val reminderNames: Boolean = false,
    /** The slambook question sets the player customised, one per category; a category without one uses its starting set. */
    val questionSets: List<QuestionSet> = emptyList(),
    /** The Memories gallery's view: columns (2 to 6), whether tiles show titles, the sort ([GallerySort] name) and its direction. */
    val galleryColumns: Int = 3,
    val galleryTitles: Boolean = true,
    val gallerySort: String = "MEMORY_DATE",
    val galleryDescending: Boolean = true,
)

@Serializable
data class LinkData(
    val people: List<Person> = emptyList(),
    val notes: List<PersonNote> = emptyList(),
    val dates: List<ImportantDate> = emptyList(),
    val followUps: List<FollowUp> = emptyList(),
    val memories: List<Memory> = emptyList(),
    val eras: List<Era> = emptyList(),
    val photos: List<MemoryPhoto> = emptyList(),
    val connections: List<PersonConnection> = emptyList(),
    val settings: LinkSettings = LinkSettings(),
)

enum class LinkKinds(val label: String) {
    PEOPLE("People, notes, groups, connections"),
    DATES("Important dates"),
    FOLLOW_UPS("To dos"),
    MEMORIES("Memories and eras"),
}

/**
 * What a search result is. The order is the order the results are grouped in. [MEMORY], [ERA] and [PHOTO] came with the archive search
 * (Sprint 2): a [PHOTO] hit is a caption, and its id is the id of the memory the photo belongs to, so it opens that memory.
 */
enum class HitKind(val label: String, val plural: String) {
    PERSON("Person", "People"), NOTE("Note", "Notes"), MEMORY("Memory", "Memories"), ERA("Chapter", "Chapters"),
    PHOTO("Photo caption", "Photo captions"), DATE("Date", "Dates"), FOLLOW_UP("To do", "To dos"),
    CONNECTION("Connection", "Connections"),
}

/**
 * One search result. The fields after [detail] say what the record belongs to, so a [SearchFilter] can narrow results: the people it
 * names, the chapters it is in, the year it falls in and, for a date or follow-up, whether it is still open.
 */
data class Hit(
    val kind: HitKind, val id: String, val title: String, val detail: String = "",
    val personIds: List<String> = emptyList(), val eraIds: List<String> = emptyList(), val year: Int? = null, val status: SearchStatus? = null,
)

/** Whether a date or follow-up is still ahead ([OPEN]: a date, or a follow-up not yet finished) or finished ([DONE]: completed or cancelled). */
enum class SearchStatus(val label: String) { OPEN("Open"), DONE("Done") }

/**
 * Narrows a search (LINK.md 2.5). An empty [kinds] means every kind. Each other field keeps only the results that belong to it; a result
 * with nothing to compare (a chapter has no person, a person has no year) is left out when that field is set.
 */
data class SearchFilter(
    val kinds: Set<HitKind> = emptySet(),
    val category: String? = null,
    val personId: String? = null,
    val eraId: String? = null,
    val year: Int? = null,
    val status: SearchStatus? = null,
) {
    val isEmpty: Boolean get() = this == SearchFilter()
}

data class Upcoming(val date: ImportantDate, val day: LocalDate, val daysAway: Int, val years: Int?)

/**
 * Narrows the Memories timeline (owner's Sprint list, 28 November 2026; search added 29 November 2026): words to find (in a memory's
 * title, note, place, the names of the people it names and its photo captions), a person who was there, a chapter, and a range of years.
 * A memory with no year is left out once a year bound is set, since it cannot be placed in the range.
 */
data class TimelineFilter(
    val personId: String? = null, val eraId: String? = null, val fromYear: Int? = null, val toYear: Int? = null,
    val query: String = "",
) {
    val isEmpty: Boolean get() = this == TimelineFilter()
}

/**
 * What an archive check found (owner's Sprint list, 28 November 2026): references that point at something that is not there. Counting
 * only; the check never reads a name, a note or a photo.
 */
data class IntegrityReport(
    /** A memory, date, follow-up, note, connection, group or ordering entry that names a person who is gone. */
    val missingPeople: Int = 0,
    /** A memory that names a chapter that is gone. */
    val missingChapters: Int = 0,
    /** A photo whose memory is gone: it is kept, in a "Recovered photos" memory, never deleted. */
    val orphanPhotos: Int = 0,
    /** A person that carries a group that is gone. */
    val missingGroups: Int = 0,
    /** Two records of one kind sharing an id: reported, never changed. */
    val duplicateIds: Int = 0,
) {
    val fixable: Int get() = missingPeople + missingChapters + orphanPhotos + missingGroups
    val isClean: Boolean get() = fixable == 0 && duplicateIds == 0
}
