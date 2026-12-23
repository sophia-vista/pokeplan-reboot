package app.pokeplan.app.notes

import app.pokeplan.app.World
import app.pokeplan.app.storage.SavedDocument
import app.pokeplan.app.storage.Storage
import app.pokeplan.core.reward.KeptEvent
import app.pokeplan.core.reward.KeptModule
import app.pokeplan.core.reward.Reward
import app.pokeplan.plan.notes.Note
import app.pokeplan.plan.notes.NoteFormat
import app.pokeplan.plan.notes.NoteLink
import app.pokeplan.plan.notes.NotesData
import app.pokeplan.plan.notes.NotesSettings
import kotlin.random.Random
import kotlinx.serialization.json.Json

class NotesStore(
    storage: Storage,
    private val world: World,
    private val now: () -> Long,
    private val today: () -> String,
    private val newId: () -> String = { Random.nextLong().toULong().toString(16) },
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val document = SavedDocument(storage, NotesData.serializer(), json) { NotesData() }

    val data: NotesData get() = document.value

    fun observe(listener: (NotesData) -> Unit): () -> Unit = document.observe(listener)

    fun reload() = document.reload()

    fun note(id: String): Note? = data.notes.firstOrNull { it.id == id }

    fun write(note: Note): List<Reward> {
        val old = note(note.id)
        if (old == null && note.title.isBlank() && note.body.isBlank() && note.fields.isEmpty()) return emptyList()
        if (old != null && old.copy(updatedAtMillis = note.updatedAtMillis, createdAtMillis = note.createdAtMillis, written = note.written) == note) return emptyList()
        val id = note.id.ifBlank { newId() }
        val added = maxOf(0, app.pokeplan.plan.notes.NoteDocs.written(note.body.take(Note.MAX_BODY)) - app.pokeplan.plan.notes.NoteDocs.written(old?.body.orEmpty()))
        val before = old?.written ?: 0
        val written = minOf(REWARD_CHARS, before + added)
        val saved = note.copy(written = written, id = id, title = note.title.take(Note.MAX_TITLE), body = note.body.take(Note.MAX_BODY), createdAtMillis = old?.createdAtMillis ?: now(), updatedAtMillis = now())
        document.update { d -> d.copy(notes = d.notes.filterNot { it.id == id } + saved) }
        if (added > 0) world.wrote(now())
        return if (before < REWARD_CHARS && written >= REWARD_CHARS) pay("plan:note:$id") else emptyList()
    }

    fun saveGoals(goals: List<app.pokeplan.plan.Goal>): Boolean {
        if (goals.isEmpty()) return false
        val body = app.pokeplan.plan.GoalExport.noteBody(goals).take(Note.MAX_BODY)
        document.update { it.copy(notes = it.notes + Note(newId(), app.pokeplan.plan.GoalExport.TITLE, body, createdAtMillis = now(), updatedAtMillis = now())) }
        return true
    }

    fun quizFinished(noteId: String, answered: Int): List<Reward> = if (answered >= REWARD_QUESTIONS) pay("plan:quiz:$noteId:${today()}") else emptyList()

    private fun pay(id: String): List<Reward> = world.kept(KeptEvent(id, KeptModule.PLAN, now())).orEmpty()

    fun link(noteId: String, link: NoteLink) = relink(noteId) { if (link in it) it else it + link }

    fun unlink(noteId: String, link: NoteLink) = relink(noteId) { it - link }

    private fun relink(noteId: String, change: (List<NoteLink>) -> List<NoteLink>) =
        document.update { d -> d.copy(notes = d.notes.map { if (it.id == noteId) it.copy(links = change(it.links)) else it }) }

    fun settings(settings: NotesSettings) = document.update { it.copy(settings = settings) }

    fun clashes(incoming: Note): Boolean = incoming.id.isNotBlank() && note(incoming.id) != null

    fun import(incoming: Note, replace: Boolean): String {
        val id = if (incoming.id.isBlank() || (!replace && clashes(incoming))) newId() else incoming.id
        val old = note(id)
        val saved = incoming.copy(id = id, createdAtMillis = old?.createdAtMillis ?: now(), updatedAtMillis = now(), pinned = old?.pinned ?: false, links = old?.links.orEmpty(), counting = old?.counting.orEmpty(), type = incoming.type ?: old?.type, written = old?.written ?: 0)
        document.update { d -> d.copy(notes = d.notes.filterNot { it.id == id } + saved) }
        return id
    }

    fun pin(id: String, on: Boolean) = change(id) { it.copy(pinned = on) }

    fun setType(id: String, type: app.pokeplan.plan.notes.NoteType) = change(id) { it.copy(type = type) }

    fun stopCounting(id: String, key: String) = change(id) { it.copy(counting = it.counting - key) }

    fun archive(id: String, on: Boolean) = change(id) { it.copy(archived = on) }

    fun trash(id: String) = change(id) { it.copy(trashedAtMillis = now(), pinned = false) }

    fun restore(id: String) = change(id) { it.copy(trashedAtMillis = null) }

    fun deleteForever(id: String) = document.update { d -> d.copy(notes = d.notes.filterNot { it.id == id }) }

    fun emptyTrash() = document.update { d -> d.copy(notes = d.notes.filterNot { it.trashed }) }

    fun erase() = document.update { NotesData() }

    private fun change(id: String, to: (Note) -> Note) = document.update { d -> d.copy(notes = d.notes.map { if (it.id == id) to(it) else it }) }

    fun export(): List<Pair<String, String>> {
        val taken = mutableSetOf<String>()
        return data.notes.filterNot { it.trashed }.map { NoteFormat.fileName(it, taken) to NoteFormat.write(it) }
    }

    companion object {
        const val REWARD_CHARS = 20
        const val REWARD_QUESTIONS = 5
    }
}
