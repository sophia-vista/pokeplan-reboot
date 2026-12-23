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
    val groupIds: List<String> = emptyList(),
    val archived: Boolean = false,
    val morePhones: List<String> = emptyList(),
    val moreEmails: List<String> = emptyList(),
    val questionSet: String = "",
) {
    val phones: List<String> get() = (listOf(phone) + morePhones).filter { it.isNotBlank() }
    val emails: List<String> get() = (listOf(email) + moreEmails).filter { it.isNotBlank() }
}

@Serializable
data class LinkGroup(val id: String, val name: String)

@Serializable
data class PartialDate(
    val year: Int? = null,
    val month: Int? = null,
    val day: Int? = null,
    val approximate: Boolean = false,
) {
    val known: Boolean get() = year != null || month != null || day != null
}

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
    val coverId: String? = null,
)

@Serializable
data class MemoryPhoto(
    val id: String,
    val memoryId: String,
    val caption: String = "",
    val mime: String = "image/png",
    val data: String,
    val addedMillis: Long = 0,
    val rotation: Int = 0,
    val personIds: List<String> = emptyList(),
)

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
    val categoriesRestored: Boolean = false,
    val groups: List<LinkGroup> = emptyList(),
    val order: List<String> = emptyList(),
    val reminders: Boolean = false,
    val reminderHour: Int = 9,
    val reminderNames: Boolean = false,
    val questionSets: List<QuestionSet> = emptyList(),
    val galleryColumns: Int = 3,
    val galleryTitles: Boolean = true,
    val gallerySort: String = "MEMORY_DATE",
    val galleryDescending: Boolean = true,
    val dateWidgetNames: Boolean = false,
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

enum class HitKind(val label: String, val plural: String) {
    PERSON("Person", "People"), NOTE("Note", "Notes"), MEMORY("Memory", "Memories"), ERA("Chapter", "Chapters"),
    PHOTO("Photo caption", "Photo captions"), DATE("Date", "Dates"), FOLLOW_UP("To do", "To dos"),
    CONNECTION("Connection", "Connections"),
}

data class Hit(
    val kind: HitKind, val id: String, val title: String, val detail: String = "",
    val personIds: List<String> = emptyList(), val eraIds: List<String> = emptyList(), val year: Int? = null, val status: SearchStatus? = null,
)

enum class SearchStatus(val label: String) { OPEN("Open"), DONE("Done") }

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

data class TimelineFilter(
    val personId: String? = null, val eraId: String? = null, val fromYear: Int? = null, val toYear: Int? = null,
    val query: String = "",
) {
    val isEmpty: Boolean get() = this == TimelineFilter()
}

data class IntegrityReport(
    val missingPeople: Int = 0,
    val missingChapters: Int = 0,
    val orphanPhotos: Int = 0,
    val missingGroups: Int = 0,
    val duplicateIds: Int = 0,
) {
    val fixable: Int get() = missingPeople + missingChapters + orphanPhotos + missingGroups
    val isClean: Boolean get() = fixable == 0 && duplicateIds == 0
}
