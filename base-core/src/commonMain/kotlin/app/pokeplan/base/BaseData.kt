package app.pokeplan.base

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
enum class RepeatKind(val label: String, val unit: String) {
    ONCE("One time", ""), DAILY("Every day", "day"), WEEKLY("Every week", "week"), MONTHLY("Every month", "month"), YEARLY("Every year", "year"),
}

@Serializable
data class Recurrence(val kind: RepeatKind = RepeatKind.ONCE, val every: Int = 1, val weekdays: List<Int> = emptyList())

@Serializable
enum class RecordStatus { ACTIVE, PAUSED, ARCHIVED }

@Serializable
data class BaseArea(val id: String, val name: String, val archived: Boolean = false)

@Serializable
data class Chore(
    val id: String,
    val title: String,
    val instructions: String = "",
    val areaId: String? = null,
    val category: String = "",
    val recurrence: Recurrence = Recurrence(),
    val firstDue: LocalDate? = null,
    val minutes: Int? = null,
    val status: RecordStatus = RecordStatus.ACTIVE,
    val createdMillis: Long = 0,
    val updatedMillis: Long = 0,
    val remind: Boolean = false,
    val fromDone: Boolean = false,
) {
    val countsFromDone: Boolean get() = fromDone && recurrence.kind != RepeatKind.ONCE && recurrence.weekdays.isEmpty()
}

@Serializable
enum class EntryStatus { DONE, SKIPPED, DEFERRED }

@Serializable
data class ChoreEntry(
    val id: String,
    val choreId: String,
    val dueDay: LocalDate,
    val status: EntryStatus,
    val day: LocalDate,
    val atMillis: Long = 0,
    val note: String = "",
    val deferTo: LocalDate? = null,
    val paid: Boolean = false,
)

enum class ChoreState(val label: String) { OVERDUE("Overdue"), DUE("Due today"), UPCOMING("Upcoming"), ANYTIME("Whenever"), DONE("Done"), SKIPPED("Skipped"), PAUSED("Paused"), ARCHIVED("Archived") }

data class ChoreView(val chore: Chore, val state: ChoreState, val occurrence: LocalDate?, val dueDay: LocalDate?, val entry: ChoreEntry?)

@Serializable
data class Supply(
    val id: String,
    val name: String,
    val category: String = "",
    val quantityMilli: Long? = null,
    val unit: String = "",
    val lowMilli: Long? = null,
    val areaId: String? = null,
    val notes: String = "",
    val lowDismissed: Boolean = false,
    val archived: Boolean = false,
    val createdMillis: Long = 0,
    val updatedMillis: Long = 0,
    val remind: Boolean = false,
)

@Serializable
data class StockAdjustment(val id: String, val supplyId: String, val beforeMilli: Long?, val afterMilli: Long?, val reason: String = "", val atMillis: Long = 0)

@Serializable
data class RestockEntry(val id: String, val name: String, val supplyId: String? = null, val createdMillis: Long = 0, val recipeId: String? = null)

@Serializable
data class Asset(
    val id: String,
    val name: String,
    val category: String = "",
    val brand: String = "",
    val model: String = "",
    val serial: String = "",
    val purchaseDay: LocalDate? = null,
    val areaId: String? = null,
    val notes: String = "",
    val archived: Boolean = false,
    val createdMillis: Long = 0,
    val updatedMillis: Long = 0,
)

@Serializable
enum class SchedulePolicy(val label: String) { FIXED("On the calendar"), AFTER_DONE("After it is done") }

@Serializable
data class MaintenanceSchedule(
    val id: String,
    val title: String,
    val assetId: String? = null,
    val instructions: String = "",
    val recurrence: Recurrence = Recurrence(),
    val policy: SchedulePolicy = SchedulePolicy.FIXED,
    val firstDue: LocalDate,
    val nextDue: LocalDate,
    val status: RecordStatus = RecordStatus.ACTIVE,
    val createdMillis: Long = 0,
    val remind: Boolean = false,
)

@Serializable
data class MaintenanceRecord(
    val id: String,
    val title: String,
    val assetId: String? = null,
    val scheduleId: String? = null,
    val day: LocalDate,
    val notes: String = "",
    val cost: String = "",
    val atMillis: Long = 0,
    val paid: Boolean = false,
)

@Serializable
data class Warranty(
    val id: String,
    val assetId: String,
    val provider: String = "",
    val coverage: String = "",
    val startDay: LocalDate? = null,
    val expiryDay: LocalDate? = null,
    val reference: String = "",
    val notes: String = "",
    val createdMillis: Long = 0,
    val remind: Boolean = false,
)

/** Retired (REP-199). Kept so that old saves and backups still load; the rows are erased once a backup holds them. */
@Serializable
data class Reference(
    val id: String,
    val title: String,
    val text: String = "",
    val category: String = "",
    val areaId: String? = null,
    val assetId: String? = null,
    val createdMillis: Long = 0,
    val updatedMillis: Long = 0,
)

@Serializable
enum class ProjectStatus(val label: String) { THINKING("Thinking"), PLANNED("Planned"), DONE("Done"), DROPPED("Dropped") }

/** Retired (REP-199), like [Reference]. */
@Serializable
data class Project(
    val id: String,
    val name: String,
    val budget: String = "",
    val status: ProjectStatus = ProjectStatus.THINKING,
    val areaId: String? = null,
    val targetDay: LocalDate? = null,
    val note: String = "",
    val mintRef: String? = null,
    val assetId: String? = null,
    val offered: Boolean = false,
    val createdMillis: Long = 0,
    val updatedMillis: Long = 0,
)

/**
 * A saved recipe (`MODULES/BASE.md` 4.4B). Ingredients and steps are one free-text line each; [source] is the page it was imported from, and
 * [imageUrl] is only the picture's link (nothing is downloaded or shown). It pays nothing and tells World nothing.
 */
@Serializable
data class Recipe(
    val id: String,
    val name: String,
    val category: String = "",
    val source: String = "",
    val servings: Int? = null,
    val prepMinutes: Int? = null,
    val cookMinutes: Int? = null,
    val ingredients: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val note: String = "",
    val imageUrl: String = "",
    val createdMillis: Long = 0,
    val updatedMillis: Long = 0,
    val photo: String = "",
    val favorite: Boolean = false,
    val frameworkId: String = "",
    val componentIds: List<String> = emptyList(),
    val learning: List<RecipeLearning> = emptyList(),
    val safety: List<RecipeSafety> = emptyList(),
    val fixedIngredients: List<String> = emptyList(),
)

@Serializable
data class BaseSettings(
    val progression: Boolean = true,
    val tutorialSeen: Boolean = false,
    val units: List<String> = BaseRules.STARTING_UNITS,
    val areasSeeded: Boolean = false,
    val reminders: Boolean = false,
    val reminderHour: Int = 9,
    val maintenanceLeadDays: Int = 1,
    val warrantyLeadDays: Int = 30,
    val reminderNames: Boolean = false,
)

@Serializable
data class BaseData(
    val areas: List<BaseArea> = emptyList(),
    val chores: List<Chore> = emptyList(),
    val entries: List<ChoreEntry> = emptyList(),
    val supplies: List<Supply> = emptyList(),
    val adjustments: List<StockAdjustment> = emptyList(),
    val restock: List<RestockEntry> = emptyList(),
    val assets: List<Asset> = emptyList(),
    val schedules: List<MaintenanceSchedule> = emptyList(),
    val maintenance: List<MaintenanceRecord> = emptyList(),
    val warranties: List<Warranty> = emptyList(),
    val references: List<Reference> = emptyList(),
    val settings: BaseSettings = BaseSettings(),
    val room: List<Placement> = emptyList(),
    val plots: List<Plot> = emptyList(),
    val projects: List<Project> = emptyList(),
    val recipes: List<Recipe> = emptyList(),
    val cookingComponents: List<PersonalComponent> = emptyList(),
    val cookingSubstitutions: List<PersonalSubstitution> = emptyList(),
    val cookingNotes: List<CookingNote> = emptyList(),
    val cookingFavorites: List<String> = emptyList(),
    val cookingFrameworks: List<PersonalFramework> = emptyList(),
    /** Shopping lines ticked into the basket and not yet put away, as [BaseRules.basketKey] keys. */
    val basket: List<String> = emptyList(),
)

enum class BaseKinds(val label: String) {
    AREAS("Areas"),
    CHORES("Chores and their history"),
    SUPPLIES("Supplies and the restocking list"),
    ASSETS("Belongings, maintenance and warranties"),
    PLOTS("Berry plots"),
    RECIPES("Recipes"),
}
