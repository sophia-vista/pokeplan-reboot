package app.pokeplan.plan

import kotlinx.datetime.LocalDate
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProjectProgressTest {
    private fun task(id: String, list: String?, state: TaskState) = Task(id = id, title = id, listId = list, state = state, createdAtMillis = 0)

    @Test
    fun progressCountsOnlyItsOwnOpenAndDoneTasks() {
        val tasks = listOf(
            task("a", "p", TaskState.DONE), task("b", "p", TaskState.OPEN), task("c", "p", TaskState.ARCHIVED),
            task("d", "p", TaskState.WONT_DO), task("e", "p", TaskState.DELETED), task("f", "other", TaskState.DONE), task("g", null, TaskState.OPEN),
        )
        assertEquals(1 to 2, ProjectProgress.of("p", tasks))
        assertEquals(0 to 0, ProjectProgress.of("none", tasks))
    }

    @Test
    fun theLineNamesStatusAndTargetOnlyWhenTheyAreWorthSaying() {
        val tasks = listOf(task("a", "p", TaskState.DONE), task("b", "p", TaskState.OPEN))
        val active = TaskList("p", "Kitchen", project = ProjectStatus.ACTIVE)
        assertEquals("Kitchen, 1 of 2 done", ProjectProgress.line(active, tasks) { "x" })
        val held = active.copy(project = ProjectStatus.ON_HOLD, projectTarget = LocalDate(2027, 1, 5))
        assertEquals("Kitchen, 1 of 2 done, on hold, target 5 Jan", ProjectProgress.line(held, tasks) { "5 Jan" })
    }

    @Test
    fun aProjectIsATasksListWithAStatusAndAnOldSaveStillLoads() {
        assertFalse(TaskList("p", "Plain").isProject)
        assertTrue(TaskList("p", "P", project = ProjectStatus.ACTIVE).isProject)
        assertFalse(TaskList("p", "P", kind = ListKind.CHECKLIST, project = ProjectStatus.ACTIVE).isProject)
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
        val old = json.decodeFromString<TaskList>("""{"id":"x","name":"Old"}""")
        assertEquals(null, old.project)
        val round = TaskList("p", "P", project = ProjectStatus.COMPLETED, projectTarget = LocalDate(2027, 2, 1))
        assertEquals(round, json.decodeFromString<TaskList>(json.encodeToString(round)))
    }
}
