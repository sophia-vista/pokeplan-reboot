package app.pokeplan.app.plan

import kotlinx.datetime.Instant
import app.pokeplan.plan.RepeatEnd
import app.pokeplan.plan.RepeatMode
import app.pokeplan.kit.Periods
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.reward.CandyType
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.LifeWeight
import app.pokeplan.app.special.SpecialFinds
import app.pokeplan.app.special.settleSpecial
import app.pokeplan.app.life.LifeEvent
import app.pokeplan.app.life.LifeLedger
import app.pokeplan.core.reward.Reward
import app.pokeplan.core.reward.RewardFocus
import app.pokeplan.core.reward.RewardEngine
import app.pokeplan.plan.LinkKind
import app.pokeplan.plan.TaskLink
import app.pokeplan.plan.TaskBulk
import app.pokeplan.plan.PlanEvent
import app.pokeplan.plan.PickForMe
import app.pokeplan.plan.Rank
import app.pokeplan.plan.Recurrence
import app.pokeplan.plan.Repeat
import app.pokeplan.plan.DueReminder
import app.pokeplan.plan.ReminderOffset
import app.pokeplan.plan.Reminders
import app.pokeplan.plan.RecurringTasks
import app.pokeplan.plan.Streaks
import app.pokeplan.plan.Subtask
import app.pokeplan.plan.Task
import app.pokeplan.plan.WeeklyBonus
import app.pokeplan.plan.TaskRules
import app.pokeplan.plan.TaskState
import app.pokeplan.plan.toLocalDateTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import app.pokeplan.kit.newId
import app.pokeplan.app.GameStore
import app.pokeplan.app.GameStore.Companion.keptKey
import app.pokeplan.app.GameStore.Companion.KEPT_PAID_KEPT
import app.pokeplan.app.GameStore.Companion.MAX_SUBTASKS
import app.pokeplan.app.AppData
import app.pokeplan.app.Counters
import app.pokeplan.app.PendingCompletion
import app.pokeplan.app.withOutbreak
import app.pokeplan.core.reward.OutbreakTier
import app.pokeplan.app.TaskSeries
import app.pokeplan.app.upcomingReminders
import app.pokeplan.core.reward.planFill
import app.pokeplan.core.reward.weeklyBonus
import app.pokeplan.app.achieve
import app.pokeplan.app.log
import app.pokeplan.app.noted

fun GameStore.addTask(
    title: String,
    rank: Rank = Rank.C,
    planned: LocalDate? = null,
    due: LocalDateTime? = null,
    estimateMinutes: Int? = null,
    notes: String = "",
    listId: String? = null,
    plannedTime: kotlinx.datetime.LocalTime? = null,
    evening: Boolean = false,
    reward: RewardFocus? = null,
): Task {
    val task = Task(
        id = newId(), title = title.trim(), notes = notes, rank = rank, planned = planned, due = due,
        plannedTime = plannedTime?.takeIf { planned != null }, evening = evening && planned != null,
        estimateMinutes = estimateMinutes, createdAtMillis = nowMillis, listId = listId?.takeIf { id -> data.lists.any { it.id == id } },
        reward = reward ?: data.settings.defaultReward,
    )
    update { it.copy(tasks = it.tasks + task) }
    return task
}

fun GameStore.updateTask(task: Task) = update { d -> d.copy(tasks = d.tasks.map { if (it.id == task.id) task else it }) }

fun GameStore.canMakeEvent(task: Task): Boolean = task.state == TaskState.OPEN && task.link == null && task.seriesId == null && !task.tutorial

fun GameStore.makeEvent(taskId: String): PlanEvent? {
    val task = data.tasks.firstOrNull { it.id == taskId && canMakeEvent(it) } ?: return null
    val day = task.planned ?: task.due?.date ?: today
    val time = task.plannedTime ?: task.due?.time?.takeIf { task.planned == null || task.due?.date == day }
    val event = if (time == null) addAllDayEvent(task.title, day)
    else addEvent(task.title, day, time, task.estimateMinutes ?: PlanEvent.DEFAULT_MINUTES)
    val words = (listOf(task.notes.trim()) + task.subtasks.filter { !it.done }.map { "- " + it.title }).filter { it.isNotEmpty() }.joinToString("\n")
    setEventDetails(event.id, words, "", null)
    deleteTask(taskId)
    return data.events.firstOrNull { it.id == event.id }
}

fun GameStore.undoMakeEvent(eventId: String, taskId: String) {
    deleteEvent(eventId)
    restoreTask(taskId)
}

fun GameStore.duplicateTask(id: String): Task? {
    val src = data.tasks.firstOrNull { it.id == id && it.state != TaskState.DELETED && it.link == null } ?: return null
    val copy = src.copy(
        id = newId(), seriesId = null, tutorial = false, state = TaskState.OPEN, createdAtMillis = nowMillis, completedAtMillis = null,
        deletedAtMillis = null, focusedMinutes = 0, paid = false, link = null, manualOrder = null,
        subtasks = src.subtasks.map { it.copy(id = newId(), done = false, paid = false, createdAtMillis = nowMillis) },
    )
    update { it.copy(tasks = it.tasks + copy) }
    return copy
}

fun GameStore.saveTaskTemplate(taskId: String, name: String? = null): app.pokeplan.plan.TaskTemplate? {
    val src = data.tasks.firstOrNull { it.id == taskId && it.state != TaskState.DELETED && it.link == null } ?: return null
    val template = app.pokeplan.plan.TaskTemplates.from(src, newId(), name ?: src.title)
    val all = app.pokeplan.plan.TaskTemplates.saved(data.taskTemplates, template)
    if (all == data.taskTemplates) return null
    update { it.copy(taskTemplates = all) }
    return all.first { it.name.equals(template.name, ignoreCase = true) }
}

fun GameStore.saveRepeatPreset(repeat: app.pokeplan.plan.Repeat, start: LocalDate): Boolean {
    val all = app.pokeplan.plan.RepeatPresets.saved(data.repeatPresets, repeat, start, newId())
    if (all == data.repeatPresets) return false
    update { it.copy(repeatPresets = all) }
    return true
}

fun GameStore.forgetRepeatPreset(id: String) = update { d -> d.copy(repeatPresets = d.repeatPresets.filterNot { it.id == id }) }

fun GameStore.deleteTaskTemplate(id: String) = update { d -> d.copy(taskTemplates = d.taskTemplates.filterNot { it.id == id }) }

fun GameStore.useTaskTemplate(id: String, planned: LocalDate? = null): Task? {
    val tpl = data.taskTemplates.firstOrNull { it.id == id } ?: return null
    val task = addTask(
        tpl.title, tpl.rank, planned, estimateMinutes = tpl.estimateMinutes, notes = tpl.notes, listId = tpl.listId, reward = tpl.reward,
    )
    tpl.steps.take(MAX_SUBTASKS).forEach { addSubtask(task.id, it) }
    return data.tasks.firstOrNull { it.id == task.id } ?: task
}

fun GameStore.reviewLeftover(taskId: String, choice: app.pokeplan.plan.OutstandingReview.Choice) {
    val task = data.tasks.firstOrNull { it.id == taskId && it.isOpen } ?: return
    if (choice == app.pokeplan.plan.OutstandingReview.Choice.WONT_DO) { wontDo(taskId); return }
    app.pokeplan.plan.OutstandingReview.reschedule(task, choice, now, data.settings.weekStart)?.let(::updateTask)
}

fun GameStore.acceptSuggestions(suggestions: List<app.pokeplan.plan.Suggestion>) {
    suggestions.forEach { scheduleTask(it.taskId, it.day, it.start) }
}

fun GameStore.registerLinkOwner(owner: LinkOwner) { linkOwners[owner.kind] = owner; syncLinks() }

fun GameStore.linkedTask(kind: LinkKind, ref: String): Task? = data.tasks.firstOrNull { it.link?.kind == kind && it.link?.ref == ref && it.state != TaskState.DELETED }

fun GameStore.linkChore(choreId: String): Task? {
    linkedTask(LinkKind.HOME_CHORE, choreId)?.let { return it }
    val owner = linkOwners[LinkKind.HOME_CHORE] ?: return null
    val link = TaskLink(LinkKind.HOME_CHORE, choreId)
    val open = owner.project(link) as? LinkState.Open ?: return null
    val task = Task(
        id = newId(), title = open.title, planned = open.planned, createdAtMillis = nowMillis,
        link = link.copy(occurrence = open.occurrence),
    )
    update { it.copy(tasks = it.tasks + task) }
    return task
}

fun GameStore.convertFollowUp(followUpId: String, title: String, planned: LocalDate? = null, due: LocalDateTime? = null): Task? {
    linkedTask(LinkKind.LINK_FOLLOW_UP, followUpId)?.let { return it }
    val clean = title.trim().ifEmpty { return null }
    val task = Task(
        id = newId(), title = clean, planned = planned, due = due, createdAtMillis = nowMillis,
        link = TaskLink(LinkKind.LINK_FOLLOW_UP, followUpId),
    )
    update { it.copy(tasks = it.tasks + task) }
    return task
}

fun GameStore.unlinkTask(taskId: String) {
    val task = data.tasks.firstOrNull { it.id == taskId && it.link != null } ?: return
    if (task.ownedElsewhere) deleteTask(taskId)
    else update { d -> d.copy(tasks = d.tasks.map { if (it.id == taskId) it.copy(link = null) else it }) }
}

fun GameStore.syncLinks() {
    val now = nowMillis
    val changed = data.tasks.map { t ->
        val link = t.link?.takeIf { t.ownedElsewhere && t.state != TaskState.DELETED } ?: return@map t
        val owner = linkOwners[link.kind] ?: return@map t
        when (val s = owner.project(link)) {
            LinkState.Gone -> TaskRules.delete(t, now)
            LinkState.Inactive -> if (t.state == TaskState.WONT_DO) t else t.copy(state = TaskState.WONT_DO, completedAtMillis = t.completedAtMillis ?: now)
            is LinkState.Open -> t.copy(
                title = s.title, planned = s.planned, state = TaskState.OPEN, completedAtMillis = null,
                link = link.copy(occurrence = s.occurrence),
            )
            is LinkState.Done -> if (t.state == TaskState.DONE && link.occurrence == s.occurrence) t
                else t.copy(state = TaskState.DONE, completedAtMillis = t.completedAtMillis ?: s.atMillis.takeIf { it > 0 } ?: now, link = link.copy(occurrence = s.occurrence))
        }
    }
    if (changed != data.tasks) update { d -> d.copy(tasks = changed) }
}

fun GameStore.moveToList(taskId: String, listId: String?) = update { d ->
    d.copy(tasks = TaskBulk.moveToList(d.tasks, setOf(taskId), listId?.takeIf { id -> d.lists.any { l -> l.id == id } }))
}

fun GameStore.moveTaskInList(taskId: String, delta: Int) = update { d -> d.copy(tasks = TaskBulk.move(d.tasks, taskId, delta)) }

fun GameStore.canMoveTask(taskId: String, delta: Int): Boolean = TaskBulk.canMove(data.tasks, taskId, delta)

fun GameStore.moveTasksToList(ids: Set<String>, listId: String?) = update { d ->
    d.copy(tasks = TaskBulk.moveToList(d.tasks, ids, listId?.takeIf { id -> d.lists.any { l -> l.id == id } }))
}

fun GameStore.planTasksFor(ids: Set<String>, day: LocalDate?) = update { d -> d.copy(tasks = TaskBulk.planFor(d.tasks, ids, day)) }

fun GameStore.archiveTasks(ids: Set<String>): Set<String> {
    val (tasks, did) = TaskBulk.archive(data.tasks, ids)
    if (did.isNotEmpty()) update { it.copy(tasks = tasks) }
    return did
}

fun GameStore.unarchiveTasks(ids: Set<String>) = update { d -> d.copy(tasks = TaskBulk.unarchive(d.tasks, ids)) }

fun GameStore.deleteTasks(ids: Set<String>): Set<String> {
    val (tasks, did) = TaskBulk.delete(data.tasks, ids, nowMillis)
    if (did.isNotEmpty()) update { it.copy(tasks = tasks) }
    return did
}

fun GameStore.restoreTasks(ids: Set<String>) = update { d -> d.copy(tasks = TaskBulk.restore(d.tasks, ids, nowMillis)) }

fun GameStore.restoreTaskStates(before: List<Task>) = update { d -> val by = before.associateBy { it.id }; d.copy(tasks = d.tasks.map { by[it.id] ?: it }) }

fun GameStore.setPlannedTime(taskId: String, time: LocalTime?) = update { d ->
    d.copy(tasks = d.tasks.map { t ->
        if (t.id != taskId) t
        else if (time == null) t.copy(plannedTime = null)
        else t.copy(planned = t.planned ?: t.due?.date ?: today, plannedTime = time)
    })
}

fun GameStore.scheduleTask(taskId: String, day: LocalDate, time: LocalTime) = update { d ->
    d.copy(tasks = d.tasks.map { if (it.id == taskId && it.isOpen) it.copy(planned = day, plannedTime = time) else it })
}

fun GameStore.setEstimate(taskId: String, minutes: Int?) = update { d ->
    d.copy(tasks = d.tasks.map { if (it.id == taskId && it.isOpen) it.copy(estimateMinutes = minutes?.takeIf { m -> m > 0 }) else it })
}

fun GameStore.fillEstimate(taskId: String, minutes: Int): List<Reward> {
    setEstimate(taskId, minutes)
    if (!data.onboarded || !earns(LifeModule.PLAN) || data.tasks.none { it.id == taskId && it.estimateMinutes != null }) return emptyList()
    val key = keptKey("plan:fill:$taskId")
    var paid = emptyList<Reward>()
    update { d ->
        if (key in d.keptPaid) return@update d.also { paid = emptyList() }
        val outcome = RewardEngine.planFill(d.player)
        paid = outcome.rewards
        log("Plan: Quick fill", outcome.rewards, d.copy(player = outcome.state.copy(planLeadId = d.player.planLeadId), keptPaid = (d.keptPaid + key).takeLast(KEPT_PAID_KEPT)))
    }
    return paid
}

fun GameStore.setReminders(taskId: String, reminders: List<ReminderOffset>) =
    update { d -> d.copy(tasks = d.tasks.map { if (it.id == taskId) it.copy(reminders = reminders.distinct().take(Reminders.MAX_PER_TASK)) else it }) }

fun GameStore.upcomingReminders(): List<DueReminder> = data.upcomingReminders(nowMillis, zone)

fun GameStore.deleteTask(id: String) = update { d -> d.copy(tasks = d.tasks.map { if (it.id == id) TaskRules.delete(it, nowMillis) else it }) }

fun GameStore.restoreTask(id: String) = update { d -> d.copy(tasks = d.tasks.map { if (it.id == id) TaskRules.restore(it, nowMillis) else it }) }

fun GameStore.wontDo(id: String) {
    val task = data.tasks.firstOrNull { it.id == id } ?: return
    val link = task.link?.takeIf { task.ownedElsewhere }
    if (link != null) { if (task.isOpen) linkOwners[link.kind]?.skip(link); return }
    update { d -> d.copy(tasks = d.tasks.map { if (it.id == id) TaskRules.wontDo(it, nowMillis) else it }) }
}

fun GameStore.completeTask(id: String): PendingCompletion {
    val task = data.tasks.first { it.id == id }
    val link = task.link?.takeIf { task.ownedElsewhere }
    if (link != null) return completeLinked(task, link)
    val c = TaskRules.complete(task, nowMillis, zone)
    val done = c.task.copy(reward = data.settings.defaultReward)
    val pending = PendingCompletion(task, done, c.pays, c.tier, c.onTime, c.focusedOnIt, c.finalAtMillis)
    update { d -> d.copy(tasks = d.tasks.map { if (it.id == id) done else it }, pending = d.pending + pending) }
    return pending
}

fun GameStore.completeTasks(ids: List<String>): List<PendingCompletion> =
    ids.distinct().filter { id -> data.tasks.any { it.id == id && it.isOpen } }.map { completeTask(it) }

fun GameStore.undoCompletions(ids: List<String>): List<String> = ids.filter { undoCompletion(it) }

private fun GameStore.completeLinked(task: Task, link: TaskLink): PendingCompletion {
    val nothing = PendingCompletion(task, task, false, task.rank.tier, false, false, nowMillis)
    if (!task.isOpen) return nothing
    val owner = linkOwners[link.kind] ?: return nothing
    if (!owner.complete(link)) return nothing
    val done = (data.tasks.firstOrNull { it.id == task.id } ?: task).copy(state = TaskState.DONE, completedAtMillis = nowMillis)
    val pending = PendingCompletion(task, done, false, task.rank.tier, false, false, nowMillis + TaskRules.UNDO_WINDOW_MILLIS)
    update { d -> d.copy(tasks = d.tasks.map { if (it.id == task.id) done else it }, pending = d.pending + pending) }
    return pending
}

fun GameStore.undoCompletion(taskId: String): Boolean {
    val p = data.pending.firstOrNull { it.original.id == taskId } ?: return false
    if (nowMillis >= p.finalAtMillis) return false
    p.original.link?.takeIf { p.original.ownedElsewhere }?.let { link -> linkOwners[link.kind]?.undo(link) }
    update { d -> d.copy(tasks = d.tasks.map { if (it.id == taskId) p.original else it }, pending = d.pending - p) }
    return true
}

fun GameStore.completeSubtask(taskId: String, subtaskId: String): Boolean {
    val task = data.tasks.first { it.id == taskId }
    val (updated, pays) = TaskRules.completeSubtask(task, subtaskId, nowMillis)
    update { d ->
        val withTask = d.copy(tasks = d.tasks.map { if (it.id == taskId) updated else it })
        if (!pays || !earns(LifeModule.PLAN)) withTask else {
            val (bag, overflow) = withTask.player.inventory.addCapped(Items.RARE_CANDY, TaskRules.SUBTASK_RARE_CANDIES)
            val rewards = listOf(Reward.Candies(app.pokeplan.core.reward.CandyType.RARE, TaskRules.SUBTASK_RARE_CANDIES))
            noted(withTask, log("Step: ${task.subtasks.first { it.id == subtaskId }.title}", rewards,
                LifeLedger.lived(withTask.copy(player = withTask.player.copy(inventory = bag, coins = withTask.player.coins + overflow)), LifeEvent("plan:step:$taskId:$subtaskId", LifeModule.PLAN, "step", LifeWeight.QUICK, nowMillis), zone)), "plan:step:$taskId:$subtaskId", "PLAN", taskId, "step", nowMillis)
        }
    }
    return pays
}

fun GameStore.addSubtask(taskId: String, title: String) {
    val clean = title.trim().ifEmpty { return }
    update { d ->
        d.copy(tasks = d.tasks.map { t ->
            if (t.id == taskId && t.subtasks.size < MAX_SUBTASKS) t.copy(subtasks = t.subtasks + Subtask(newId(), clean, createdAtMillis = nowMillis)) else t
        })
    }
}

fun GameStore.renameSubtask(taskId: String, subtaskId: String, title: String) {
    val clean = title.trim().ifEmpty { return }
    update { d -> d.copy(tasks = d.tasks.map { t -> if (t.id == taskId) t.copy(subtasks = t.subtasks.map { if (it.id == subtaskId) it.copy(title = clean) else it }) else t }) }
}

fun GameStore.removeSubtask(taskId: String, subtaskId: String) =
    update { d -> d.copy(tasks = d.tasks.map { t -> if (t.id == taskId) t.copy(subtasks = t.subtasks.filterNot { it.id == subtaskId }) else t }) }

fun GameStore.reopenSubtask(taskId: String, subtaskId: String) =
    update { d -> d.copy(tasks = d.tasks.map { t -> if (t.id == taskId) t.copy(subtasks = t.subtasks.map { if (it.id == subtaskId) it.copy(done = false) else it }) else t }) }

fun GameStore.restoreSubtasks(taskId: String, subtasks: List<Subtask>) =
    update { d -> d.copy(tasks = d.tasks.map { if (it.id == taskId) it.copy(subtasks = subtasks) else it }) }

fun GameStore.addRecurring(template: Task, recurrence: Recurrence) {
    val seriesId = newId()
    val series = TaskSeries(template.copy(id = seriesId, seriesId = seriesId, createdAtMillis = nowMillis), recurrence)
    update { it.copy(series = it.series + series) }
    refresh()
}

fun GameStore.seriesOf(task: Task): TaskSeries? =
    data.series.firstOrNull { it.template.seriesId == task.seriesId && task.seriesId != null || it.firstTaskId == task.id }

fun GameStore.makeRepeating(taskId: String, repeat: Repeat, mode: RepeatMode? = null, end: RepeatEnd? = null): Boolean {
    val task = data.tasks.firstOrNull { it.id == taskId && it.isOpen } ?: return false
    if (task.link != null) return false
    val existing = seriesOf(task)
    if (existing != null) {
        val id = existing.template.seriesId!!
        update { d ->
            d.copy(
                series = d.series.map { s ->
                    val was = s.recurrence
                    if (s.template.seriesId != id || was == null) s else {
                        var next = was.copy(repeat = repeat, mode = mode ?: was.mode, end = end ?: was.end)
                        if (next.mode != was.mode) (task.planned ?: today).let { next = next.copy(start = it, skipped = setOf(it)) }
                        s.copy(recurrence = next)
                    }
                },
                tasks = d.tasks.filterNot { untouchedLaterInstance(it, id) },
            )
        }
    } else {
        val start = task.planned ?: today
        val seriesId = newId()
        val template = task.copy(
            id = seriesId, seriesId = seriesId, planned = null, createdAtMillis = nowMillis, paid = false, focusedMinutes = 0,
            subtasks = task.subtasks.map { it.copy(done = false, paid = false) },
        )
        val recurrence = Recurrence(repeat, start, mode ?: RepeatMode.FIXED, end ?: RepeatEnd.Never, skipped = setOf(start))
        update { d ->
            d.copy(
                series = d.series + TaskSeries(template, recurrence, firstTaskId = task.id),
                tasks = d.tasks.map { if (it.id == task.id && it.planned == null) it.copy(planned = start) else it },
            )
        }
    }
    refresh()
    return true
}

fun GameStore.stopRepeating(taskId: String) {
    val task = data.tasks.firstOrNull { it.id == taskId } ?: return
    val id = seriesOf(task)?.template?.seriesId ?: return
    update { d -> d.copy(series = d.series.filterNot { it.template.seriesId == id }, tasks = d.tasks.filterNot { untouchedLaterInstance(it, id) }) }
}

fun GameStore.applyToFutureRepeats(taskId: String): Boolean {
    val task = data.tasks.firstOrNull { it.id == taskId } ?: return false
    val series = seriesOf(task)?.takeIf { it.recurrence != null } ?: return false
    val id = series.template.seriesId ?: return false
    fun Task.withEdits(): Task = copy(
        title = task.title, notes = task.notes, rank = task.rank, listId = task.listId, plannedTime = task.plannedTime,
        estimateMinutes = task.estimateMinutes, evening = task.evening, icon = task.icon, reminders = task.reminders,
        reward = task.reward, subtasks = task.subtasks.map { s -> s.copy(done = false, paid = subtasks.any { it.id == s.id && it.paid }) },
        due = task.due?.let { d -> kotlinx.datetime.LocalDateTime(due?.date ?: planned ?: d.date, d.time) },
    )
    val from = task.planned ?: today
    update { d ->
        d.copy(
            series = d.series.map { if (it.template.seriesId == id) it.copy(template = it.template.withEdits()) else it },
            tasks = d.tasks.map { t ->
                if (t.id != task.id && t.seriesId == id && untouchedLaterInstance(t, id) && (t.planned ?: today) > from) t.withEdits() else t
            },
        )
    }
    return true
}

private fun GameStore.untouchedLaterInstance(t: Task, seriesId: String): Boolean =
    t.seriesId == seriesId && t.isOpen && (t.planned ?: today) > today && t.focusedMinutes == 0 && t.subtasks.none { it.done }

internal fun GameStore.advanceRepeats() {
    if (data.series.none { it.recurrence?.mode == RepeatMode.AFTER_COMPLETION }) return
    val moved = data.series.map { s ->
        val was = s.recurrence ?: return@map s
        val ours = data.tasks.filter { it.seriesId == s.template.seriesId || it.id == s.firstTaskId }
        val now = RecurringTasks.advanced(was, ours) { Instant.fromEpochMilliseconds(it).toLocalDateTime(zone).date }
        if (now == was) s else s.copy(recurrence = now)
    }
    if (moved != data.series) { update { it.copy(series = moved) }; refresh() }
}

fun GameStore.refresh() {
    val created = data.series.flatMap { s -> s.recurrence?.let { RecurringTasks.instancesToCreate(s.template, it, data.tasks, today, nowMillis, data.settings.weekStart) }.orEmpty() }
    if (created.isNotEmpty()) update { it.copy(tasks = it.tasks + created) }
    resetChecklists()
    syncLinks()
    settleSpecial()
}

private const val OUTBREAK_TASK_TIER = 4

internal fun GameStore.settlePending() {
    val due = data.pending.filter { nowMillis >= it.finalAtMillis }
    if (due.isEmpty()) return
    update { d ->
        var next = d.copy(pending = d.pending - due.toSet())
        for (p in due) {
            val picked = p.done.id == next.pickedTaskId
            val before = next.player.pokemon.size
            if (p.pays && earns(LifeModule.PLAN)) next = achieve(next, p.tier, "Task: ${p.done.title}", "plan:task:${p.done.id}:complete", p.done.id, p.onTime, p.focusedOnIt, picked, p.done.reward, p.done.completedAtMillis ?: nowMillis)
            next = SpecialFinds.found(next, LifeModule.PLAN, next.player.pokemon.size - before, rng)
            if (p.pays && earns(LifeModule.PLAN)) next = weekKept(next, p.done)
            if (p.pays && p.tier >= OUTBREAK_TASK_TIER && earns(LifeModule.PLAN)) next = withOutbreak(next, LifeModule.PLAN, OutbreakTier.GOOD, "plan:task:${p.done.id}")
            if (picked) next = next.copy(pickedTaskId = null)
        }
        next
    }
}

private fun GameStore.weekKept(d: AppData, task: Task): AppData {
    val series = d.series.firstOrNull { (task.seriesId != null && it.template.seriesId == task.seriesId) || it.firstTaskId == task.id } ?: return d
    val recurrence = series.recurrence ?: return d
    val id = series.template.seriesId ?: return d
    fun dayOf(t: Task) = t.planned ?: t.due?.date
    val week = Periods.weekStartOf(dayOf(task) ?: return d, d.settings.weekStart)
    if (Counters.WEEKLY_BONUS.isSet(d.counters, week, id)) return d
    val waiting = d.pending.map { it.done.id }.toSet()
    val done = d.tasks.filter { (it.seriesId == id || it.id == series.firstTaskId) && it.state == TaskState.DONE && it.id !in waiting }
        .filter { t -> t.completedAtMillis?.let { Periods.weekStartOf(Streaks.streakDay(Instant.fromEpochMilliseconds(it).toLocalDateTime(zone)), d.settings.weekStart) } == week }
        .mapNotNull(::dayOf).toSet()
    val days = WeeklyBonus.keptDays(recurrence, week, d.settings.weekStart, done, d.tasks.firstOrNull { it.id == series.firstTaskId }?.let(::dayOf))
    val paid = Counters.WEEKLY_BONUS.get(d.counters, week, "total")
    val candy = minOf(days * WeeklyBonus.CANDY_PER_DAY, WeeklyBonus.CANDY_PER_WEEK - paid)
    if (candy <= 0) return d
    val outcome = RewardEngine.weeklyBonus(d.player, candy)
    val counters = Counters.WEEKLY_BONUS.set(Counters.WEEKLY_BONUS.set(d.counters, week, candy, id), week, paid + candy, "total")
    return log("Every day kept: ${task.title}", outcome.rewards, d.copy(player = outcome.state, counters = counters))
}

fun GameStore.pickForMe(): Task? {
    val open = openTodayTasks()
    val pick = PickForMe.choose(open.filter { it.id != data.pickedTaskId }.ifEmpty { open }, rng)?.task ?: return null
    update { it.copy(pickedTaskId = pick.id) }
    return pick
}
