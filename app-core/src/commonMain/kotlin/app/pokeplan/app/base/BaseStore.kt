package app.pokeplan.app.base

import app.pokeplan.app.storage.unwound
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.io.encoding.Base64
import app.pokeplan.app.platform.RecipePhotos
import app.pokeplan.kit.Names
import app.pokeplan.core.reward.BaseEvent
import app.pokeplan.core.reward.BaseKind
import app.pokeplan.core.reward.Reward
import app.pokeplan.base.Asset
import app.pokeplan.kit.Check
import app.pokeplan.base.Chore
import app.pokeplan.base.ChoreEntry
import app.pokeplan.base.ChoreState
import app.pokeplan.base.ChoreView
import app.pokeplan.base.EntryStatus
import app.pokeplan.base.House
import app.pokeplan.base.BaseArea
import app.pokeplan.base.BaseData
import app.pokeplan.base.BaseKinds
import app.pokeplan.base.Plot
import app.pokeplan.base.Plots
import app.pokeplan.base.Recipe
import app.pokeplan.base.RecipeRules
import app.pokeplan.base.BaseRules
import app.pokeplan.base.BaseSettings
import app.pokeplan.base.CookingNote
import app.pokeplan.base.CookingPersonalRules
import app.pokeplan.base.PersonalComponent
import app.pokeplan.base.PersonalFramework
import app.pokeplan.base.PersonalSubstitution
import app.pokeplan.base.MaintenanceRecord
import app.pokeplan.base.MaintenanceSchedule
import app.pokeplan.base.Quantity
import app.pokeplan.base.RecordStatus
import app.pokeplan.base.Recurrence
import app.pokeplan.base.RepeatKind
import app.pokeplan.base.RestockEntry
import app.pokeplan.base.SchedulePolicy
import app.pokeplan.base.StockAdjustment
import app.pokeplan.base.Supply
import app.pokeplan.base.Warranty
import app.pokeplan.plan.toLocalDateTime
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.random.Random
import app.pokeplan.app.BaseWorld
import app.pokeplan.app.Logged
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.SavedDocument
import app.pokeplan.app.storage.Storage
import app.pokeplan.kit.newId

class BaseStore(
    storage: Storage,
    private val clock: Clock,
    private val world: BaseWorld,
    private val zone: TimeZone = TimeZone.currentSystemDefault(),
    private val rng: Random = Random,
) {
    private val document = SavedDocument(storage, BaseData.serializer(), json, tidy = { tidy(it) }) { tidy(BaseData()) }

    val data: BaseData get() = document.value

    init {
        world.seedHouse(House.pastPoints(data))
    }

    fun observe(listener: (BaseData) -> Unit): () -> Unit = document.observe(listener)

    private val nowMillis: Long get() = clock.nowMillis()
    val today: LocalDate get() = nowMillis.toLocalDateTime(zone).date

    fun reload() = document.reload()

    fun sync() = document.sync()

    private fun update(change: (BaseData) -> BaseData) = document.update { BaseRules.pruneBasket(change(it)) }

    fun restore(snapshot: BaseData) = update { snapshot }

    fun undoTo(before: BaseData): () -> Unit {
        val after = data
        return { update { unwound(BaseData.serializer(), json, before, after, it) } }
    }

    private fun newId(): String = newId(nowMillis, rng)

    /** A payment of Habitat Discovery waters one plot (`MODULES/BASE.md` 9.6.3); a payment that did not happen (a replay, a cap, the switch off) waters nothing. */
    private fun pay(kind: BaseKind, id: String, ref: String): List<Reward>? =
        if (!data.settings.progression) null else world.base(BaseEvent("home:${kind.name.lowercase()}:$id", kind, nowMillis, ref))?.also { water() }

    /** The flat "record kept" reward for a record the player created; once per record id, nothing when progression is off. */
    private fun keep(kind: String, recordId: String): List<Reward> =
        if (!data.settings.progression) emptyList()
        else world.kept(app.pokeplan.core.reward.KeptEvent("home:$kind:$recordId", app.pokeplan.core.reward.KeptModule.BASE, nowMillis)).orEmpty()

    private fun water() {
        val plots = Plots.ensure(data.plots, nowMillis, rng)
        val watered = Plots.water(plots, nowMillis) ?: plots
        if (watered != data.plots) update { it.copy(plots = watered) }
    }

    /** The four plots; the first time they are looked at they start growing (9.6.2). */
    fun plots(): List<Plot> {
        val seeded = Plots.ensure(data.plots, nowMillis, rng)
        if (seeded != data.plots) update { it.copy(plots = seeded) }
        return seeded
    }

    /** Gathers a ripe plot into the Bag (9.6.4); the plot starts its next cycle. */
    fun gatherPlot(id: String): Plots.Gathered {
        val result = Plots.gather(plots(), id, nowMillis, rng)
        if (result !is Plots.Gathered.Done) return result
        if (!world.grantBerries(result.flavor, result.count)) return Plots.Gathered.Refused("There is no Bag to put them in yet.")
        update { it.copy(plots = result.plots) }
        return result
    }

    fun addArea(name: String): BaseArea? {
        val n = Names.tidy(name, BaseRules.TITLE_MAX)
        if (n.isEmpty() || Names.isTaken(n, data.areas.filterNot { it.archived }.map { it.name })) return null
        val a = BaseArea(newId(), n)
        update { it.copy(areas = it.areas + a) }
        keep("area", a.id)
        return a
    }

    fun renameArea(id: String, name: String) {
        val n = Names.tidy(name, BaseRules.TITLE_MAX)
        if (n.isNotEmpty()) update { d -> d.copy(areas = d.areas.map { if (it.id == id) it.copy(name = n) else it }) }
    }

    fun setAreaArchived(id: String, archived: Boolean) = update { d -> d.copy(areas = d.areas.map { if (it.id == id) it.copy(archived = archived) else it }) }

    fun moveArea(id: String, up: Boolean) = update { d ->
        val i = d.areas.indexOfFirst { it.id == id }
        val j = if (up) i - 1 else i + 1
        if (i < 0 || j !in d.areas.indices) d else d.copy(areas = d.areas.toMutableList().also { l -> val t = l[i]; l[i] = l[j]; l[j] = t })
    }

    fun deleteArea(id: String) = update { d ->
        d.copy(
            areas = d.areas.filterNot { it.id == id },
            chores = d.chores.map { if (it.areaId == id) it.copy(areaId = null) else it },
            supplies = d.supplies.map { if (it.areaId == id) it.copy(areaId = null) else it },
            assets = d.assets.map { if (it.areaId == id) it.copy(areaId = null) else it },
        )
    }

    fun addChore(
        title: String, recurrence: Recurrence = Recurrence(), firstDue: LocalDate? = null, instructions: String = "", areaId: String? = null,
        category: String = "", minutes: Int? = null, fromDone: Boolean = false,
    ): Logged<Chore> {
        val due = firstDue ?: if (recurrence.kind != RepeatKind.ONCE) today else null
        val c = Chore(newId(), title.trim(), instructions.trim(), areaId, Names.tidy(category, BaseRules.TITLE_MAX), recurrence, due, minutes, createdMillis = nowMillis, updatedMillis = nowMillis, fromDone = fromDone)
        (BaseRules.checkChore(c) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { it.copy(chores = it.chores + c) }
        return Logged(c, rewards = keep("chore", c.id))
    }

    fun updateChore(c: Chore): Logged<Chore> {
        val old = data.chores.firstOrNull { it.id == c.id } ?: return Logged(null, "That chore is gone.")
        val due = c.firstDue ?: if (c.recurrence.kind != RepeatKind.ONCE) old.firstDue ?: today else null
        val next = old.copy(
            title = c.title.trim(), instructions = c.instructions.trim(), areaId = c.areaId, category = Names.tidy(c.category, BaseRules.TITLE_MAX),
            recurrence = c.recurrence, firstDue = due, minutes = c.minutes, updatedMillis = nowMillis, fromDone = c.fromDone,
        )
        (BaseRules.checkChore(next) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { d -> d.copy(chores = d.chores.map { if (it.id == c.id) next else it }) }
        return Logged(next)
    }

    fun setChoreStatus(id: String, status: RecordStatus) = update { d -> d.copy(chores = d.chores.map { if (it.id == id) it.copy(status = status, updatedMillis = nowMillis) else it }) }

    fun deleteChore(id: String) = update { d -> d.copy(chores = d.chores.filterNot { it.id == id }, entries = d.entries.filterNot { it.choreId == id }) }

    fun choreView(id: String): ChoreView? = data.chores.firstOrNull { it.id == id }?.let { BaseRules.view(data, it, today, weekStart) }

    private fun openOccurrence(id: String): Pair<Chore, LocalDate>? {
        val chore = data.chores.firstOrNull { it.id == id } ?: return null
        val v = BaseRules.view(data, chore, today, weekStart)
        if (v.state == ChoreState.DONE || v.state == ChoreState.SKIPPED || v.state == ChoreState.PAUSED || v.state == ChoreState.ARCHIVED) return null
        return chore to (v.occurrence ?: today)
    }

    private fun putEntry(e: ChoreEntry) = update { d -> d.copy(entries = BaseRules.trimEntries(d.entries.filterNot { it.choreId == e.choreId && it.dueDay == e.dueDay } + e, today)) }

    fun complete(choreId: String): Logged<ChoreEntry> {
        val (chore, occurrence) = openOccurrence(choreId) ?: return Logged(null, "That chore is not waiting.")
        val before = data
        val entry = ChoreEntry(newId(), chore.id, occurrence, EntryStatus.DONE, today, nowMillis)
        putEntry(entry)
        val early = chore.countsFromDone && occurrence > today
        val rewards = if (!early && BaseRules.chorePays(before)) pay(BaseKind.CHORE, "${chore.id}:${if (chore.firstDue == null) WHENEVER else occurrence}", entry.id) else null
        if (rewards != null) update { d -> d.copy(entries = d.entries.map { if (it.id == entry.id) it.copy(paid = true) else it }) }
        return Logged(data.entries.first { it.id == entry.id }, rewards = rewards.orEmpty())
    }

    fun skip(choreId: String): Boolean {
        val (chore, occurrence) = openOccurrence(choreId) ?: return false
        putEntry(ChoreEntry(newId(), chore.id, occurrence, EntryStatus.SKIPPED, today, nowMillis))
        return true
    }

    fun defer(choreId: String, to: LocalDate): Boolean {
        if (to <= today) return false
        val (chore, occurrence) = openOccurrence(choreId) ?: return false
        putEntry(ChoreEntry(newId(), chore.id, occurrence, EntryStatus.DEFERRED, today, nowMillis, deferTo = to))
        return true
    }

    fun undo(entryId: String) = update { d -> d.copy(entries = d.entries.filterNot { it.id == entryId }) }

    fun addSupply(name: String, unit: String = "", quantityMilli: Long? = null, lowMilli: Long? = null, category: String = "", areaId: String? = null, notes: String = ""): Logged<Supply> {
        val s = Supply(newId(), name.trim(), Names.tidy(category, BaseRules.TITLE_MAX), quantityMilli, unit.trim(), lowMilli, areaId, notes.trim(), createdMillis = nowMillis, updatedMillis = nowMillis)
        (BaseRules.checkSupply(s) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { it.copy(supplies = it.supplies + s) }
        return Logged(s, rewards = keep("supply", s.id))
    }

    fun updateSupply(s: Supply): Logged<Supply> {
        val old = data.supplies.firstOrNull { it.id == s.id } ?: return Logged(null, "That supply is gone.")
        val next = old.copy(name = s.name.trim(), unit = s.unit.trim(), lowMilli = s.lowMilli, category = Names.tidy(s.category, BaseRules.TITLE_MAX), areaId = s.areaId, notes = s.notes.trim(), updatedMillis = nowMillis)
        (BaseRules.checkSupply(next) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { d -> d.copy(supplies = d.supplies.map { if (it.id == s.id) next else it }) }
        return Logged(next)
    }

    private fun changeQuantity(id: String, after: Long?, reason: String): StockAdjustment? {
        val old = data.supplies.firstOrNull { it.id == id } ?: return null
        val adj = StockAdjustment(newId(), id, old.quantityMilli, after, Names.tidy(reason, BaseRules.TITLE_MAX), nowMillis)
        update { d ->
            d.copy(
                supplies = d.supplies.map { if (it.id == id) it.copy(quantityMilli = after, lowDismissed = false, updatedMillis = nowMillis) else it },
                adjustments = (d.adjustments + adj).takeLast(BaseRules.ADJUSTMENTS_KEPT),
            )
        }
        return adj
    }

    /** The last few stock changes on one supply, newest first. */
    fun recentAdjustments(supplyId: String, limit: Int = BaseRules.ADJUSTMENT_HISTORY): List<StockAdjustment> =
        data.adjustments.filter { it.supplyId == supplyId }.sortedWith(compareByDescending<StockAdjustment> { it.atMillis }).take(limit)

    /** The day a saved timestamp falls on, for showing an adjustment's date. */
    fun dayOf(atMillis: Long): LocalDate = atMillis.toLocalDateTime(zone).date

    fun timeOf(atMillis: Long): String = world.display.time(atMillis.toLocalDateTime(zone).time)

    val weekStart: kotlinx.datetime.DayOfWeek get() = world.display.weekStart

    fun setQuantity(id: String, milli: Long?, reason: String = ""): String? {
        if (data.supplies.none { it.id == id }) return "That supply is gone."
        (BaseRules.checkQuantity(milli) as? Check.Refused)?.let { return it.reason }
        changeQuantity(id, milli, reason)
        return null
    }

    fun fillQuantity(id: String, milli: Long): Logged<Supply> {
        setQuantity(id, milli)?.let { return Logged(null, it) }
        return filled(id)
    }

    fun fillArea(id: String, areaId: String): Logged<Supply> {
        val supply = data.supplies.firstOrNull { it.id == id } ?: return Logged(null, "That supply is gone.")
        if (data.areas.none { it.id == areaId && !it.archived }) return Logged(null, "That area is gone.")
        val out = updateSupply(supply.copy(areaId = areaId))
        return if (out.refused != null) out else filled(id)
    }

    fun clearArea(id: String) {
        data.supplies.firstOrNull { it.id == id }?.let { updateSupply(it.copy(areaId = null)) }
    }

    private fun filled(id: String): Logged<Supply> =
        Logged(data.supplies.firstOrNull { it.id == id }, rewards = if (data.settings.progression) world.baseFilled(id) else emptyList())

    fun adjust(id: String, deltaMilli: Long, reason: String = ""): String? {
        val s = data.supplies.firstOrNull { it.id == id } ?: return "That supply is gone."
        val now = s.quantityMilli ?: return "The quantity is unknown. Set it first."
        val after = now + deltaMilli
        if (after < 0) return "That is more than is left. Set the quantity instead."
        (BaseRules.checkQuantity(after) as? Check.Refused)?.let { return it.reason }
        changeQuantity(id, after, reason)
        return null
    }

    fun dismissLow(id: String) = update { d -> d.copy(supplies = d.supplies.map { if (it.id == id) it.copy(lowDismissed = true) else it }) }

    fun setSupplyArchived(id: String, archived: Boolean) = update { d -> d.copy(supplies = d.supplies.map { if (it.id == id) it.copy(archived = archived, updatedMillis = nowMillis) else it }) }

    fun deleteSupply(id: String) = update { d -> d.copy(supplies = d.supplies.filterNot { it.id == id }, adjustments = d.adjustments.filterNot { it.supplyId == id }, restock = d.restock.filterNot { it.supplyId == id }) }

    fun addRestock(name: String, supplyId: String? = null): RestockEntry? {
        val label = Names.tidy(name, BaseRules.TITLE_MAX).ifEmpty { data.supplies.firstOrNull { it.id == supplyId }?.name ?: return null }
        val linked = supplyId ?: data.supplies.firstOrNull { !it.archived && it.name.equals(label, ignoreCase = true) }?.id
        if (linked != null && data.restock.any { it.supplyId == linked }) return null
        val e = RestockEntry(newId(), label, linked, nowMillis)
        update { it.copy(restock = it.restock + e) }
        return e
    }

    fun renameRestock(id: String, name: String) = update { d ->
        d.copy(restock = d.restock.map { if (it.id == id) it.copy(name = Names.tidy(name, BaseRules.TITLE_MAX).ifEmpty { it.name }) else it })
    }

    fun removeRestock(id: String) = update { d -> d.copy(restock = d.restock.filterNot { it.id == id }) }

    /**
     * Mark a restocking line bought.
     *
     * The stock change goes through the same [changeQuantity] path as any other edit, with the
     * reason "Bought": a low supply is set to [newQuantityMilli], and a hand-written line linked to
     * a supply adds [addMilli] to it. Both null only ticks the line off. The line is then removed,
     * so a double tap cannot count it twice (one adjustment per bought line); undoing it is the
     * caller's snapshot restore, which brings back both the line and the stock.
     *
     * Null says it worked; a message says why it did not.
     */
    fun bought(entryId: String? = null, supplyId: String? = null, addMilli: Long? = null, newQuantityMilli: Long? = null): String? {
        val entry = entryId?.let { id -> data.restock.firstOrNull { it.id == id } }
        if (entryId != null && entry == null) return "That line is bought already."
        val sid = supplyId ?: entry?.supplyId
        if (entryId == null && sid == null) return "That line is gone."
        val supply = sid?.let { id -> data.supplies.firstOrNull { it.id == id } }
        if (entryId == null) {
            if (supply == null || !BaseRules.isLow(supply)) return "That supply is not low."
            if (newQuantityMilli == null && addMilli == null) return "Enter how much there is now."
        }
        if (addMilli != null && newQuantityMilli != null) return "Choose one way to count it."
        val refusal = when {
            supply == null || (addMilli == null && newQuantityMilli == null) -> null
            newQuantityMilli != null -> setQuantity(supply.id, newQuantityMilli, BaseRules.REASON_BOUGHT)
            else -> adjust(supply.id, addMilli!!, BaseRules.REASON_BOUGHT)
        }
        if (refusal != null) return refusal
        update { d -> d.copy(restock = d.restock.filterNot { it.id == entryId || (sid != null && it.supplyId == sid) }) }
        return null
    }

    /** Ticks a shopping line into the basket, or takes it out. [key] is [BaseRules.basketKey]. */
    fun setInBasket(key: String, on: Boolean) = update { d -> d.copy(basket = if (on) (d.basket - key) + key else d.basket - key) }

    /**
     * Puts the basket away. Each ticked supply gains its amount in [amounts] (keyed by [BaseRules.basketKey], 1 when absent; an unknown quantity
     * becomes that amount) and its hand-written line is removed; a line with no supply is just removed. A supply still low stays listed by the low rule.
     * Nothing changes when any amount is refused. Null says it worked; undoing it is the caller's snapshot restore.
     */
    fun putAway(amounts: Map<String, Long> = emptyMap()): String? {
        val lines = BaseRules.restockList(data).filter { BaseRules.basketKey(it) in data.basket }
        if (lines.isEmpty()) return "Nothing is in the basket."
        val counted = lines.mapNotNull { line ->
            val s = line.supply ?: return@mapNotNull null
            val add = amounts[BaseRules.basketKey(line)] ?: ONE
            if (add <= 0) return@mapNotNull null
            val after = (s.quantityMilli ?: 0) + add
            (BaseRules.checkQuantity(after) as? Check.Refused)?.let { return it.reason }
            s.id to after
        }
        counted.forEach { (id, after) -> changeQuantity(id, after, BaseRules.REASON_BOUGHT) }
        val entries = lines.mapNotNull { it.entry?.id }.toSet()
        val supplies = lines.mapNotNull { it.supply?.id }.toSet()
        val keys = lines.map(BaseRules::basketKey).toSet()
        update { d -> d.copy(restock = d.restock.filterNot { it.id in entries || it.supplyId in supplies }, basket = d.basket - keys) }
        if (data.settings.progression) world.baseRestocked()
        return null
    }

    fun addAsset(name: String, category: String = "", brand: String = "", model: String = "", serial: String = "", purchaseDay: LocalDate? = null, areaId: String? = null, notes: String = ""): Logged<Asset> {
        (BaseRules.checkTitle(name, "item") as? Check.Refused)?.let { return Logged(null, it.reason) }
        val a = Asset(newId(), name.trim(), Names.tidy(category, BaseRules.TITLE_MAX), Names.tidy(brand, BaseRules.TITLE_MAX), Names.tidy(model, BaseRules.TITLE_MAX), Names.tidy(serial, BaseRules.TITLE_MAX), purchaseDay, areaId, Names.tidy(notes, BaseRules.NOTE_MAX), createdMillis = nowMillis, updatedMillis = nowMillis)
        update { it.copy(assets = it.assets + a) }
        return Logged(a, rewards = keep("belonging", a.id))
    }

    fun updateAsset(a: Asset): Logged<Asset> {
        val old = data.assets.firstOrNull { it.id == a.id } ?: return Logged(null, "That item is gone.")
        (BaseRules.checkTitle(a.name, "item") as? Check.Refused)?.let { return Logged(null, it.reason) }
        val next = old.copy(
            name = a.name.trim(), category = Names.tidy(a.category, BaseRules.TITLE_MAX), brand = Names.tidy(a.brand, BaseRules.TITLE_MAX), model = Names.tidy(a.model, BaseRules.TITLE_MAX),
            serial = Names.tidy(a.serial, BaseRules.TITLE_MAX), purchaseDay = a.purchaseDay, areaId = a.areaId, notes = Names.tidy(a.notes, BaseRules.NOTE_MAX), updatedMillis = nowMillis,
        )
        update { d -> d.copy(assets = d.assets.map { if (it.id == a.id) next else it }) }
        return Logged(next)
    }

    fun setAssetArchived(id: String, archived: Boolean) = update { d -> d.copy(assets = d.assets.map { if (it.id == id) it.copy(archived = archived, updatedMillis = nowMillis) else it }) }

    fun deleteAsset(id: String) = update { d ->
        d.copy(
            assets = d.assets.filterNot { it.id == id },
            warranties = d.warranties.filterNot { it.assetId == id },
            schedules = d.schedules.map { if (it.assetId == id) it.copy(assetId = null) else it },
            maintenance = d.maintenance.map { if (it.assetId == id) it.copy(assetId = null) else it },
        )
    }

    fun addWarranty(assetId: String, provider: String = "", coverage: String = "", startDay: LocalDate? = null, expiryDay: LocalDate? = null, reference: String = "", notes: String = ""): Logged<Warranty> {
        if (data.assets.none { it.id == assetId }) return Logged(null, "That item is gone.")
        if (startDay != null && expiryDay != null && expiryDay < startDay) return Logged(null, "The end date is before the start.")
        val w = Warranty(newId(), assetId, Names.tidy(provider, BaseRules.TITLE_MAX), Names.tidy(coverage, BaseRules.NOTE_MAX), startDay, expiryDay, Names.tidy(reference, BaseRules.TITLE_MAX), Names.tidy(notes, BaseRules.NOTE_MAX), nowMillis)
        update { it.copy(warranties = it.warranties + w) }
        return Logged(w, rewards = keep("warranty", w.id))
    }

    fun updateWarranty(w: Warranty): Logged<Warranty> {
        val old = data.warranties.firstOrNull { it.id == w.id } ?: return Logged(null, "That warranty is gone.")
        val start = w.startDay; val end = w.expiryDay
        if (start != null && end != null && end < start) return Logged(null, "The end date is before the start.")
        val next = old.copy(provider = Names.tidy(w.provider, BaseRules.TITLE_MAX), coverage = Names.tidy(w.coverage, BaseRules.NOTE_MAX), startDay = w.startDay, expiryDay = w.expiryDay, reference = Names.tidy(w.reference, BaseRules.TITLE_MAX), notes = Names.tidy(w.notes, BaseRules.NOTE_MAX))
        update { d -> d.copy(warranties = d.warranties.map { if (it.id == w.id) next else it }) }
        return Logged(next)
    }

    fun deleteWarranty(id: String) = update { d -> d.copy(warranties = d.warranties.filterNot { it.id == id }) }

    fun addSchedule(title: String, firstDue: LocalDate?, recurrence: Recurrence = Recurrence(), policy: SchedulePolicy = SchedulePolicy.FIXED, assetId: String? = null, instructions: String = ""): Logged<MaintenanceSchedule> {
        (BaseRules.checkTitle(title, "maintenance") as? Check.Refused)?.let { return Logged(null, it.reason) }
        val first = firstDue ?: defaultFirstDue(recurrence)
        (BaseRules.checkRecurrence(recurrence, first) as? Check.Refused)?.let { return Logged(null, it.reason) }
        val s = MaintenanceSchedule(newId(), title.trim(), assetId, Names.tidy(instructions, BaseRules.TEXT_MAX), recurrence, policy, first, first, createdMillis = nowMillis)
        update { it.copy(schedules = it.schedules + s) }
        return Logged(s, rewards = keep("schedule", s.id))
    }

    private fun defaultFirstDue(r: Recurrence): LocalDate {
        val n = maxOf(1, r.every)
        return when (r.kind) {
            RepeatKind.ONCE -> today.plus(7, DateTimeUnit.DAY)
            RepeatKind.DAILY -> today.plus(n, DateTimeUnit.DAY)
            RepeatKind.WEEKLY -> today.plus(n, DateTimeUnit.WEEK)
            RepeatKind.MONTHLY -> today.plus(n, DateTimeUnit.MONTH)
            RepeatKind.YEARLY -> today.plus(n, DateTimeUnit.YEAR)
        }
    }

    fun updateSchedule(s: MaintenanceSchedule): Logged<MaintenanceSchedule> {
        val old = data.schedules.firstOrNull { it.id == s.id } ?: return Logged(null, "That schedule is gone.")
        (BaseRules.checkTitle(s.title, "maintenance") as? Check.Refused)?.let { return Logged(null, it.reason) }
        (BaseRules.checkRecurrence(s.recurrence, s.nextDue) as? Check.Refused)?.let { return Logged(null, it.reason) }
        val next = old.copy(title = s.title.trim(), assetId = s.assetId, instructions = Names.tidy(s.instructions, BaseRules.TEXT_MAX), recurrence = s.recurrence, policy = s.policy, firstDue = if (s.nextDue != old.nextDue || s.recurrence.kind != old.recurrence.kind) s.nextDue else old.firstDue, nextDue = s.nextDue)
        update { d -> d.copy(schedules = d.schedules.map { if (it.id == s.id) next else it }) }
        return Logged(next)
    }

    fun setScheduleStatus(id: String, status: RecordStatus) = update { d -> d.copy(schedules = d.schedules.map { if (it.id == id) it.copy(status = status) else it }) }

    fun deleteSchedule(id: String) = update { d -> d.copy(schedules = d.schedules.filterNot { it.id == id }, maintenance = d.maintenance.map { if (it.scheduleId == id) it.copy(scheduleId = null) else it }) }

    fun completeMaintenance(scheduleId: String, notes: String = "", cost: String = "", day: LocalDate = today): Logged<MaintenanceRecord> {
        val s = data.schedules.firstOrNull { it.id == scheduleId } ?: return Logged(null, "That schedule is gone.")
        if (s.status == RecordStatus.ARCHIVED) return Logged(null, "That schedule is finished.")
        if (day > today) return Logged(null, "That day has not come yet.")
        val before = data
        val r = MaintenanceRecord(newId(), s.title, s.assetId, s.id, day, Names.tidy(notes, BaseRules.NOTE_MAX), Names.tidy(cost, BaseRules.TITLE_MAX), nowMillis)
        update { d -> d.copy(maintenance = d.maintenance + r, schedules = d.schedules.map { if (it.id == s.id) BaseRules.advance(s, day, weekStart) else it }) }
        val rewards = if (BaseRules.maintenancePays(before)) pay(BaseKind.MAINTENANCE, "${s.id}:${s.nextDue}", r.id) else null
        if (rewards != null) update { d -> d.copy(maintenance = d.maintenance.map { if (it.id == r.id) it.copy(paid = true) else it }) }
        return Logged(data.maintenance.first { it.id == r.id }, rewards = rewards.orEmpty())
    }

    fun logMaintenance(title: String, assetId: String? = null, notes: String = "", cost: String = "", day: LocalDate = today): Logged<MaintenanceRecord> {
        (BaseRules.checkTitle(title, "work") as? Check.Refused)?.let { return Logged(null, it.reason) }
        if (day > today) return Logged(null, "That day has not come yet.")
        val before = data
        val r = MaintenanceRecord(newId(), title.trim(), assetId, null, day, Names.tidy(notes, BaseRules.NOTE_MAX), Names.tidy(cost, BaseRules.TITLE_MAX), nowMillis)
        update { it.copy(maintenance = it.maintenance + r) }
        val rewards = if (BaseRules.maintenancePays(before)) pay(BaseKind.MAINTENANCE, r.id, r.id) else null
        if (rewards != null) update { d -> d.copy(maintenance = d.maintenance.map { if (it.id == r.id) it.copy(paid = true) else it }) }
        return Logged(data.maintenance.first { it.id == r.id }, rewards = rewards ?: keep("maintenance", r.id))
    }

    fun updateMaintenanceRecord(r: MaintenanceRecord): Logged<MaintenanceRecord> {
        val old = data.maintenance.firstOrNull { it.id == r.id } ?: return Logged(null, "That record is gone.")
        (BaseRules.checkTitle(r.title, "work") as? Check.Refused)?.let { return Logged(null, it.reason) }
        if (r.day > today) return Logged(null, "That day has not come yet.")
        val next = old.copy(title = r.title.trim(), assetId = r.assetId, day = r.day, notes = Names.tidy(r.notes, BaseRules.NOTE_MAX), cost = Names.tidy(r.cost, BaseRules.TITLE_MAX))
        update { d -> d.copy(maintenance = d.maintenance.map { if (it.id == r.id) next else it }) }
        return Logged(next)
    }

    fun deleteMaintenanceRecord(id: String) = update { d -> d.copy(maintenance = d.maintenance.filterNot { it.id == id }) }

    /**
     * Saves a new recipe (`MODULES/BASE.md` 4.4B) from a form or an import: [draft]'s own id and times are ignored, its text is kept within the limits.
     * It pays only the flat record-kept reward.
     */
    fun addRecipe(draft: Recipe): Logged<Recipe> {
        val r = RecipeRules.tidy(draft.copy(id = newId(), createdMillis = nowMillis, updatedMillis = nowMillis))
        (RecipeRules.check(r) as? Check.Refused)?.let { return Logged(null, it.reason) }
        if (data.recipes.size >= RecipeRules.RECIPES_MAX) return Logged(null, "The recipe book is full (${RecipeRules.RECIPES_MAX}).")
        update { it.copy(recipes = it.recipes + r) }
        return Logged(r, rewards = keep("recipe", r.id))
    }

    fun updateRecipe(r: Recipe): Logged<Recipe> {
        val old = data.recipes.firstOrNull { it.id == r.id } ?: return Logged(null, "That recipe is gone.")
        val next = RecipeRules.tidy(r.copy(createdMillis = old.createdMillis, updatedMillis = nowMillis))
        (RecipeRules.check(next) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { d -> d.copy(recipes = d.recipes.map { if (it.id == r.id) next else it }) }
        return Logged(next)
    }

    var photos: RecipePhotos? = null

    fun cooked(recipeId: String) { if (data.settings.progression) world.baseCooked(recipeId) }

    fun setRecipePhoto(id: String, photo: String) = update { d ->
        d.copy(recipes = d.recipes.map { if (it.id == id) it.copy(photo = photo, updatedMillis = nowMillis) else it })
    }

    fun sweepPhotos() { photos?.sweep(data.recipes.map { it.photo }.filter { it.isNotEmpty() }.toSet()) }

    fun deleteRecipe(id: String) = update { d -> d.copy(recipes = d.recipes.filterNot { it.id == id }) }

    fun toggleRecipeFavorite(id: String) = update { d ->
        d.copy(recipes = d.recipes.map { if (it.id == id) it.copy(favorite = !it.favorite) else it })
    }

    fun addCookingComponent(draft: PersonalComponent): Logged<PersonalComponent> {
        if (data.cookingComponents.size >= CookingPersonalRules.ITEMS_MAX) return Logged(null, "My parts is full.")
        val c = CookingPersonalRules.tidyComponent(draft.copy(id = newId(), createdMillis = nowMillis, updatedMillis = nowMillis))
        (CookingPersonalRules.checkComponent(c) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { it.copy(cookingComponents = it.cookingComponents + c) }
        return Logged(c)
    }

    fun updateCookingComponent(draft: PersonalComponent): Logged<PersonalComponent> {
        val old = data.cookingComponents.firstOrNull { it.id == draft.id } ?: return Logged(null, "That part is gone.")
        val c = CookingPersonalRules.tidyComponent(draft.copy(createdMillis = old.createdMillis, updatedMillis = nowMillis))
        (CookingPersonalRules.checkComponent(c) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { d -> d.copy(cookingComponents = d.cookingComponents.map { if (it.id == c.id) c else it }) }
        return Logged(c)
    }

    fun deleteCookingComponent(id: String) = update { d ->
        d.copy(
            cookingComponents = d.cookingComponents.filterNot { it.id == id },
            cookingSubstitutions = d.cookingSubstitutions.map { if (id in it.targetIds) it.copy(targetIds = it.targetIds - id) else it },
            cookingNotes = d.cookingNotes.filterNot { it.targetId == id },
            cookingFavorites = d.cookingFavorites - id,
        )
    }

    fun saveCookingFramework(draft: PersonalFramework): Logged<PersonalFramework> {
        val old = data.cookingFrameworks.firstOrNull { it.id == draft.id }
        if (old == null && draft.id.isNotEmpty()) return Logged(null, "That framework is gone.")
        if (old == null && data.cookingFrameworks.size >= CookingPersonalRules.ITEMS_MAX) return Logged(null, "My frameworks is full.")
        val ids = draft.slots.associate { it.id to if (it.id.startsWith("new:")) newId() else it.id }
        val f = CookingPersonalRules.tidyFramework(
            draft.copy(
                id = old?.id ?: newId(), createdMillis = old?.createdMillis ?: nowMillis, updatedMillis = nowMillis,
                slots = draft.slots.map { it.copy(id = ids.getValue(it.id)) },
                checkBeforeSlotId = ids[draft.checkBeforeSlotId].orEmpty(),
            ),
        )
        (CookingPersonalRules.checkFramework(f) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { d -> d.copy(cookingFrameworks = if (old == null) d.cookingFrameworks + f else d.cookingFrameworks.map { if (it.id == f.id) f else it }) }
        return Logged(f)
    }

    fun deleteCookingFramework(id: String) = update { d ->
        d.copy(
            cookingFrameworks = d.cookingFrameworks.filterNot { it.id == id },
            cookingNotes = d.cookingNotes.filterNot { it.targetId == id },
            cookingFavorites = d.cookingFavorites - id,
        )
    }

    fun addCookingSubstitution(draft: PersonalSubstitution): Logged<PersonalSubstitution> {
        if (data.cookingSubstitutions.size >= CookingPersonalRules.ITEMS_MAX) return Logged(null, "My substitutions is full.")
        val s = CookingPersonalRules.tidySubstitution(draft.copy(id = newId(), createdMillis = nowMillis, updatedMillis = nowMillis))
        (CookingPersonalRules.checkSubstitution(s) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { it.copy(cookingSubstitutions = it.cookingSubstitutions + s) }
        return Logged(s)
    }

    fun updateCookingSubstitution(draft: PersonalSubstitution): Logged<PersonalSubstitution> {
        val old = data.cookingSubstitutions.firstOrNull { it.id == draft.id } ?: return Logged(null, "That substitution is gone.")
        val s = CookingPersonalRules.tidySubstitution(draft.copy(createdMillis = old.createdMillis, updatedMillis = nowMillis))
        (CookingPersonalRules.checkSubstitution(s) as? Check.Refused)?.let { return Logged(null, it.reason) }
        update { d -> d.copy(cookingSubstitutions = d.cookingSubstitutions.map { if (it.id == s.id) s else it }) }
        return Logged(s)
    }

    fun deleteCookingSubstitution(id: String) = update { d ->
        d.copy(
            cookingSubstitutions = d.cookingSubstitutions.filterNot { it.id == id },
            cookingNotes = d.cookingNotes.filterNot { it.targetId == id },
            cookingFavorites = d.cookingFavorites - id,
        )
    }

    fun setCookingNote(targetId: String, text: String) = update { d ->
        val tidy = CookingPersonalRules.tidyNote(targetId, text)
        val notes = if (tidy.text.isBlank()) d.cookingNotes.filterNot { it.targetId == tidy.targetId }
        else d.cookingNotes.filterNot { it.targetId == tidy.targetId } + tidy.copy(updatedMillis = nowMillis)
        d.copy(cookingNotes = notes)
    }

    fun toggleCookingFavorite(id: String) = update { d ->
        d.copy(cookingFavorites = if (id in d.cookingFavorites) d.cookingFavorites - id else d.cookingFavorites + id)
    }

    /** The saved recipe that came from this page, if any: the same page is never fetched twice (4.4B). */
    fun recipeFromLink(link: String): Recipe? = RecipeRules.findBySource(data.recipes, link)

    /**
     * Puts ingredient lines on the restocking list as hand-written lines (4.4B), skipping any whose name is already on it. Returns how many were added;
     * creates nothing in PLAN or MINT and matches no supply.
     */
    fun addToShopping(lines: List<String>, recipeId: String? = null): Int {
        val fresh = RecipeRules.newShoppingLines(lines, BaseRules.restockList(data).map { it.name })
        if (fresh.isEmpty()) return 0
        val entries = fresh.map { RestockEntry(newId(), it, null, nowMillis, recipeId) }
        update { it.copy(restock = it.restock + entries) }
        return entries.size
    }

    fun search(text: String) = BaseRules.search(data, text)

    private fun settings(change: (BaseSettings) -> BaseSettings) = update { it.copy(settings = change(it.settings)) }

    fun setProgression(on: Boolean) = settings { it.copy(progression = on) }

    fun addUnit(unit: String) = settings { s -> Names.addTo(s.units, unit, 16).let { units -> if (units === s.units) s else s.copy(units = units) } }

    fun setReminders(on: Boolean) = settings { it.copy(reminders = on) }

    fun setReminderHour(hour: Int) = settings { it.copy(reminderHour = hour.coerceIn(0, 23)) }

    fun setMaintenanceLeadDays(days: Int) = settings { it.copy(maintenanceLeadDays = days.coerceIn(0, MAX_LEAD_DAYS)) }

    fun setWarrantyLeadDays(days: Int) = settings { it.copy(warrantyLeadDays = days.coerceIn(0, MAX_WARRANTY_LEAD_DAYS)) }

    fun setReminderNames(on: Boolean) = settings { it.copy(reminderNames = on) }

    fun setChoreRemind(id: String, on: Boolean) = update { d ->
        d.copy(chores = d.chores.map { if (it.id == id) it.copy(remind = on) else it }, settings = if (on && !d.settings.reminders) d.settings.copy(reminders = true) else d.settings)
    }

    fun setScheduleRemind(id: String, on: Boolean) = update { d -> d.copy(schedules = d.schedules.map { if (it.id == id) it.copy(remind = on) else it }) }

    fun setSupplyRemind(id: String, on: Boolean) = update { d -> d.copy(supplies = d.supplies.map { if (it.id == id) it.copy(remind = on) else it }) }

    fun setWarrantyRemind(id: String, on: Boolean) = update { d -> d.copy(warranties = d.warranties.map { if (it.id == id) it.copy(remind = on) else it }) }

    @OptIn(ExperimentalEncodingApi::class)
    fun export(kinds: Set<BaseKinds> = BaseKinds.entries.toSet()): String = BaseExport.json(
        data, kinds,
        if (BaseKinds.RECIPES !in kinds) emptyMap()
        else data.recipes.mapNotNull { r -> photos?.takeIf { r.photo.isNotEmpty() }?.bytes(r.photo)?.let { r.photo to Base64.encode(it) } }.toMap(),
    )

    fun erase(kind: BaseKinds) {
        update { BaseExport.without(it, kind) }
        if (kind == BaseKinds.RECIPES) photos?.eraseAll()
    }

    fun eraseAll() {
        update { d -> BaseKinds.entries.fold(d) { acc, k -> BaseExport.without(acc, k) } }
        photos?.eraseAll()
    }

    fun resetAll() {
        update { BaseData() }
        photos?.eraseAll()
    }

    companion object {
        const val MAX_LEAD_DAYS = 14
        private const val WHENEVER = "whenever"

        /** One unit, in thousandths. */
        const val ONE = 1000L
        const val MAX_WARRANTY_LEAD_DAYS = 90
        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

        internal fun tidy(d: BaseData): BaseData = d.let { d -> if (d.plots.isEmpty()) d else d.copy(plots = Plots.tidy(d.plots)) }.let { d -> if (d.settings.areasSeeded) d else d.copy(
            areas = d.areas + BaseRules.STARTING_AREAS.map { name -> BaseArea("area-" + name.lowercase().replace(' ', '-'), name) }.filter { s -> d.areas.none { it.id == s.id } },
            settings = d.settings.copy(areasSeeded = true),
        ) }

        fun milli(text: String): Long? = Quantity.parse(text)
    }
}

object BaseExport {
    private val pretty = Json { encodeDefaults = true; prettyPrint = true }

    private val fields: Map<BaseKinds, List<String>> = mapOf(
        BaseKinds.AREAS to listOf("areas"),
        BaseKinds.CHORES to listOf("chores", "entries"),
        BaseKinds.SUPPLIES to listOf("supplies", "adjustments", "restock", "basket"),
        BaseKinds.ASSETS to listOf("assets", "schedules", "maintenance", "warranties"),
        BaseKinds.PLOTS to listOf("plots"),
        BaseKinds.RECIPES to listOf("recipes", "cookingComponents", "cookingSubstitutions", "cookingNotes", "cookingFavorites", "cookingFrameworks"),
    )

    fun json(data: BaseData, kinds: Set<BaseKinds>, photos: Map<String, String> = emptyMap()): String {
        val all = BaseStore.json.encodeToJsonElement(BaseData.serializer(), data) as JsonObject
        val chosen = all.filterKeys { key -> fields.any { (kind, names) -> kind in kinds && key in names } }
        return pretty.encodeToString(JsonObject.serializer(), JsonObject(mapOf("format" to JsonPrimitive("pokelife-home-export"), "unit" to JsonPrimitive("quantities are in thousandths of their unit")) + chosen + if (photos.isEmpty()) emptyMap() else mapOf("recipePhotos" to JsonObject(photos.mapValues { JsonPrimitive(it.value) }))))
    }

    fun without(d: BaseData, kind: BaseKinds): BaseData = when (kind) {
        BaseKinds.AREAS -> d.copy(
            areas = emptyList(), chores = d.chores.map { it.copy(areaId = null) }, supplies = d.supplies.map { it.copy(areaId = null) },
            assets = d.assets.map { it.copy(areaId = null) },
        )
        BaseKinds.CHORES -> d.copy(chores = emptyList(), entries = emptyList())
        BaseKinds.SUPPLIES -> d.copy(supplies = emptyList(), adjustments = emptyList(), restock = emptyList(), basket = emptyList())
        BaseKinds.ASSETS -> d.copy(
            assets = emptyList(), schedules = emptyList(), maintenance = emptyList(), warranties = emptyList(),
        )
        BaseKinds.PLOTS -> d.copy(plots = emptyList())
        BaseKinds.RECIPES -> d.copy(recipes = emptyList(), cookingComponents = emptyList(), cookingSubstitutions = emptyList(), cookingNotes = emptyList(), cookingFavorites = emptyList(), cookingFrameworks = emptyList())
    }
}
