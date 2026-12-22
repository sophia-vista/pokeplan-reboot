package app.pokeplan.ui.launcher

import app.pokeplan.ui.Place
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/**
 * The launcher's side panel (`FEATURES/LAUNCHER.md` 8.5): what a component is, what a layout holds, the presets, the edit
 * operations and the text form stored in the launcher preferences. Pure Kotlin: nothing here draws or reads the phone.
 */
enum class PanelType(val label: String) {
    QUICK_ACTION("Quick actions"), APP_SHORTCUT("App shortcuts"), MINI_UTILITY("Mini utilities"), INFO_CARD("Information"),
    MODULE_SHORTCUT("Modules"), CUSTOM_GROUP("Groups"), CHECKLIST("Checklists"), LINK("Links"),
}

enum class PanelSize(val label: String) { HALF("Half"), FULL("Full"), TALL("Tall") }

enum class PanelVisibility(val label: String) { ALWAYS("Always"), RELEVANT("When relevant"), HIDDEN("Hidden") }

enum class PanelDensity(val label: String) { COMFORTABLE("Comfortable"), COMPACT("Compact") }

enum class PanelMode(val label: String) { DAILY("Daily life"), TRAVEL("Travel"), WORK("Work"), STUDY("Study"), GAMING("Gaming"), CUSTOM("Custom") }

/** Where a quick action or module shortcut goes. [place] null means the launcher handles it itself. */
enum class PanelTarget(val label: String, val icon: String, val place: Place?, val quick: Boolean, val blurb: String) {
    ADD_TASK("Add task", "oaks-letter", Place.PLANNER, true, "Opens Plan on a new task"),
    ADD_EXPENSE("Add expense", "amulet-coin", Place.MINT, true, "Opens Mint on a new expense"),
    ADD_JOURNAL("Add journal entry", "journal", Place.CARE, true, "Opens Care on a new journal entry"),
    START_FOCUS("Start Focus", "mystery-egg", Place.FOCUS, true, "Opens Focus"),
    CHECK_IN("Check in", "soothe-bell", Place.CARE, true, "Opens Care's check-in"),
    ALL_APPS("All apps", "town-map", null, true, "Opens the app list"),
    PLAN("Plan", "journal", Place.PLANNER, false, "Plan's tasks"),
    MINT_ACTIVITY("Mint activity", "amulet-coin", Place.MINT, false, "Mint's activity list"),
    MINT_ACCOUNTS("Mint accounts", "member-card", Place.MINT, false, "Mint's accounts"),
    HEAL("Heal", "potion", Place.HEAL, false, "Heal"),
    CARE("Care", "soothe-bell", Place.CARE, false, "Care"),
    CARE_CALM("Calm", "oaks-parcel", Place.CARE, false, "Care's calm tools"),
    BASE("Base", "chipped-pot", Place.BASE, false, "Base"),
    LINK("Link", "link-cord", Place.LINK, false, "Link"),
    GEAR("Gear", "explorer-kit", Place.GEAR, false, "Gear's tools"),
    WORLD("World", "town-map", Place.WORLD, false, "World"),
    POKEMON("Pokémon", "poke-ball", Place.COLLECTION, false, "Your Pokémon");

    companion object {
        fun of(name: String): PanelTarget? = entries.firstOrNull { it.name == name }
    }
}

/** An installed-app role the panel can resolve to whichever app of that kind is installed. */
enum class PanelRole(val label: String, val packages: List<String>) {
    MAPS("Maps", listOf("com.google.android.apps.maps")),
    TRANSLATE("Translate", listOf("com.google.android.apps.translate")),
    BROWSER("Browser", listOf("com.android.chrome", "org.mozilla.firefox", "com.brave.browser", "com.microsoft.emmx", "com.sec.android.app.sbrowser", "com.opera.browser", "com.duckduckgo.mobile.android")),
    WALLET("Wallet", listOf("com.google.android.apps.walletnfcrel"));

    fun resolve(apps: List<LauncherApp>): LauncherApp? = packages.firstNotNullOfOrNull { pkg -> apps.firstOrNull { it.key.startsWith("$pkg/") } }

    companion object {
        const val PREFIX = "role:"
        fun of(arg: String): PanelRole? = if (arg.startsWith(PREFIX)) entries.firstOrNull { it.name == arg.removePrefix(PREFIX).uppercase() } else null
    }
}

enum class PanelKind(
    val type: PanelType, val label: String, val sizes: List<PanelSize>, val blurb: String,
    /** Needs a setting before it shows anything useful (an app, a list, a link). */
    val configurable: Boolean = false,
    /** The Glance home-screen widget that shares this component's definition, if there is one (8.5). */
    val widget: String? = null,
) {
    ACTION(PanelType.QUICK_ACTION, "Quick action", listOf(PanelSize.HALF, PanelSize.FULL), "A button that opens a form in the owning module"),
    APP(PanelType.APP_SHORTCUT, "App", listOf(PanelSize.HALF, PanelSize.FULL), "Launches an installed app", configurable = true),
    MODULE(PanelType.MODULE_SHORTCUT, "Module", listOf(PanelSize.HALF, PanelSize.FULL), "Opens a module or a place in one"),
    WORLD_CLOCK(PanelType.MINI_UTILITY, "World clock", listOf(PanelSize.FULL, PanelSize.TALL), "The time in up to four places", configurable = true),
    CURRENCY(PanelType.MINI_UTILITY, "Currency converter", listOf(PanelSize.FULL, PanelSize.TALL), "Two currencies, from Gear's saved rates", configurable = true),
    CALCULATOR(PanelType.MINI_UTILITY, "Calculator", listOf(PanelSize.FULL, PanelSize.TALL), "A line to calculate in; tall adds keys"),
    TIMER(PanelType.MINI_UTILITY, "Timer", listOf(PanelSize.FULL), "Quick starts for Gear's timer"),
    NEXT(PanelType.INFO_CARD, "Next up", listOf(PanelSize.HALF, PanelSize.FULL), "The next event or task today"),
    AGENDA(PanelType.INFO_CARD, "Agenda", listOf(PanelSize.FULL, PanelSize.TALL), "Today's events and tasks", widget = "Today"),
    WEATHER(PanelType.INFO_CARD, "Weather", listOf(PanelSize.HALF, PanelSize.FULL, PanelSize.TALL), "The forecast for the launcher's place"),
    ACTIVITY(PanelType.INFO_CARD, "Today so far", listOf(PanelSize.HALF, PanelSize.FULL), "Tasks done and still open today"),
    CHECKLIST(PanelType.CHECKLIST, "Checklist", listOf(PanelSize.FULL, PanelSize.TALL), "A Plan list and its open tasks", configurable = true),
    LINK(PanelType.LINK, "Link", listOf(PanelSize.HALF, PanelSize.FULL), "A web page or a file you choose", configurable = true),
    STOPWATCH(PanelType.MINI_UTILITY, "Stopwatch", listOf(PanelSize.FULL), "Start, lap and reset Gear's stopwatch"),
    DICE(PanelType.MINI_UTILITY, "Dice and coin", listOf(PanelSize.HALF, PanelSize.FULL), "Roll a die or flip a coin"),
    UNITS(PanelType.MINI_UTILITY, "Unit converter", listOf(PanelSize.FULL, PanelSize.TALL), "Length, weight, temperature and more", configurable = true),
    CLOCK_CARD(PanelType.INFO_CARD, "Date and time", listOf(PanelSize.FULL), "The launcher's clock and date"),
    CALENDAR(PanelType.INFO_CARD, "Calendar", listOf(PanelSize.FULL, PanelSize.TALL), "A month, with your events marked"),
    BUDDY(PanelType.INFO_CARD, "Buddy", listOf(PanelSize.FULL), "Your buddy and how it is doing", widget = "Buddy"),
    BATTERY(PanelType.INFO_CARD, "Battery", listOf(PanelSize.HALF, PanelSize.FULL), "Charge level and whether it is charging"),
    FOCUS_NOW(PanelType.INFO_CARD, "Focus now", listOf(PanelSize.HALF, PanelSize.FULL), "The running Focus session, if any", widget = "Focus"),
    FAVORITES(PanelType.APP_SHORTCUT, "Favorite apps", listOf(PanelSize.FULL, PanelSize.TALL), "The apps you pinned in All apps"),
    OFTEN(PanelType.APP_SHORTCUT, "Often used apps", listOf(PanelSize.FULL, PanelSize.TALL), "The apps you open most"),
    TRIP(PanelType.INFO_CARD, "Trip", listOf(PanelSize.FULL), "A destination you set once: day of the trip, local time and currency", configurable = true),
    GROUP(PanelType.CUSTOM_GROUP, "Group", listOf(PanelSize.FULL, PanelSize.TALL), "Your own set of shortcuts", configurable = true);

    val defaultSize: PanelSize get() = sizes.first()

    /** A group may hold only things that open something. */
    val groupable: Boolean get() = this == ACTION || this == APP || this == MODULE || this == LINK

    companion object {
        fun of(name: String): PanelKind? = entries.firstOrNull { it.name == name }
    }
}

/** A shortcut inside a custom group. */
data class PanelItem(val kind: PanelKind, val arg: String, val label: String = "")

data class PanelComponent(
    val id: String,
    val kind: PanelKind,
    val arg: String = "",
    val size: PanelSize = kind.defaultSize,
    val visibility: PanelVisibility = PanelVisibility.ALWAYS,
    /** The user's own name for it; empty uses the kind's. */
    val label: String = "",
    val items: List<PanelItem> = emptyList(),
) {
    val shown: Boolean get() = visibility != PanelVisibility.HIDDEN
}

/**
 * The destination a Trip card holds: typed by the user, never read from a location, calendar or Mint.
 * Stored in the component's arg as `name|start|end|currency|timeZone|language`; dates are ISO (2026-12-24) or empty.
 */
data class PanelTrip(
    val name: String = "", val start: String = "", val end: String = "",
    val currency: String = "", val timeZone: String = "", val language: String = "",
) {
    fun encode(): String = listOf(name, start, end, currency, timeZone, language).joinToString("|") { it.replace('|', ' ').replace('\t', ' ').replace('\n', ' ').trim() }

    /** "Day 3 of 10", "In 12 days", "Back in 2 days" style line for the card; empty when no dates are set. */
    fun dayLine(today: LocalDate): String {
        val a = date(start) ?: return ""
        val b = date(end)
        val toStart = today.daysUntil(a)
        return when {
            toStart > 0 -> if (toStart == 1) "Starts tomorrow" else "Starts in $toStart days"
            b == null -> "Day ${-toStart + 1}"
            today > b -> "Trip ended"
            else -> "Day ${-toStart + 1} of ${a.daysUntil(b) + 1}"
        }
    }

    companion object {
        fun decode(arg: String): PanelTrip {
            val f = arg.split('|')
            fun at(i: Int) = f.getOrNull(i)?.trim().orEmpty()
            return PanelTrip(at(0), at(1).takeIf { date(it) != null }.orEmpty(), at(2).takeIf { date(it) != null }.orEmpty(), at(3).uppercase(), at(4), at(5))
        }

        /** The World clock place id that means "the trip's time zone". */
        const val CLOCK_ID = "trip"

        fun date(text: String): LocalDate? = try { LocalDate.parse(text.trim()) } catch (e: Exception) { null }
    }
}

/** Days are ISO numbers (1 = Monday to 7 = Sunday); minutes count from midnight. A window past midnight runs into the next day. */
data class PanelSchedule(val days: Set<Int>, val fromMinute: Int, val toMinute: Int) {
    private val wraps: Boolean get() = toMinute <= fromMinute

    /** The epoch day the window covering this moment began on, or null when no window covers it. */
    fun windowStart(epochDay: Long, isoDay: Int, minute: Int): Long? {
        val yesterday = if (isoDay == 1) 7 else isoDay - 1
        return when {
            !wraps -> if (isoDay in days && minute in fromMinute until toMinute) epochDay else null
            isoDay in days && minute >= fromMinute -> epochDay
            yesterday in days && minute < toMinute -> epochDay - 1
            else -> null
        }
    }

    companion object {
        val WORKDAYS = setOf(1, 2, 3, 4, 5)
        fun clamp(days: Set<Int>, from: Int, to: Int): PanelSchedule? {
            val d = days.filter { it in 1..7 }.toSet()
            return if (d.isEmpty()) null else PanelSchedule(d, from.coerceIn(0, 1439), to.coerceIn(0, 1439))
        }
    }
}

data class PanelLayout(
    val id: String,
    val name: String,
    val mode: PanelMode = PanelMode.CUSTOM,
    val density: PanelDensity = PanelDensity.COMFORTABLE,
    val schedule: PanelSchedule? = null,
    val components: List<PanelComponent> = emptyList(),
) {
    fun component(id: String): PanelComponent? = components.firstOrNull { it.id == id }

    /** The destination the Currency and World clock components follow, if the layout has a Trip card with one set. */
    val trip: PanelTrip? get() = components.firstOrNull { it.kind == PanelKind.TRIP && it.shown }?.let { PanelTrip.decode(it.arg) }?.takeIf { it.name.isNotBlank() }

    fun nextId(): String = "c" + ((components.flatMap { c -> listOf(c.id) }.mapNotNull { it.removePrefix("c").toIntOrNull() }.maxOrNull() ?: 0) + 1)
}

/**
 * Every layout, which one the user picked, and (for schedules) in which window they picked it, so a scheduled layout
 * takes over when a window begins and the user's own pick holds until that window ends.
 */
data class PanelState(
    val layouts: List<PanelLayout> = listOf(PanelPresets.create(PanelMode.DAILY, "l1")),
    val activeId: String = layouts.first().id,
    val heldWindow: String = "",
) {
    val active: PanelLayout get() = layouts.firstOrNull { it.id == activeId } ?: layouts.first()

    /** The layout to show when the panel opens at this moment. */
    fun effective(epochDay: Long, isoDay: Int, minute: Int): PanelLayout {
        val hit = layouts.firstNotNullOfOrNull { l -> l.schedule?.windowStart(epochDay, isoDay, minute)?.let { l to windowKey(l, it) } }
            ?: return active
        return if (hit.second == heldWindow) active else hit.first
    }

    /** The user picks a layout: it holds through the window they are in now. */
    fun pick(id: String, epochDay: Long, isoDay: Int, minute: Int): PanelState {
        if (layouts.none { it.id == id }) return this
        val key = layouts.firstNotNullOfOrNull { l -> l.schedule?.windowStart(epochDay, isoDay, minute)?.let { windowKey(l, it) } }.orEmpty()
        return copy(activeId = id, heldWindow = key)
    }

    private fun update(id: String, f: (PanelLayout) -> PanelLayout): PanelState = copy(layouts = layouts.map { if (it.id == id) f(it) else it })

    private fun edit(layoutId: String, f: (List<PanelComponent>) -> List<PanelComponent>): PanelState =
        update(layoutId) { l -> l.copy(components = f(l.components)) }

    private fun change(layoutId: String, id: String, f: (PanelComponent) -> PanelComponent): PanelState =
        edit(layoutId) { list -> list.map { if (it.id == id) f(it) else it } }

    fun add(layoutId: String, kind: PanelKind, arg: String = "", label: String = "", size: PanelSize = kind.defaultSize, items: List<PanelItem> = emptyList()): PanelState {
        val layout = layouts.firstOrNull { it.id == layoutId } ?: return this
        if (layout.components.size >= MAX_COMPONENTS) return this
        // The same shortcut twice adds nothing; groups and links may repeat because their arguments are the user's own.
        if (kind != PanelKind.GROUP && kind != PanelKind.LINK && layout.components.any { it.kind == kind && it.arg == arg }) return this
        val c = PanelComponent(layout.nextId(), kind, clean(arg), size.takeIf { it in kind.sizes } ?: kind.defaultSize, label = clean(label).take(MAX_LABEL), items = items.take(MAX_GROUP))
        return edit(layoutId) { it + c }
    }

    fun remove(layoutId: String, id: String) = edit(layoutId) { l -> l.filterNot { it.id == id } }

    fun move(layoutId: String, id: String, toIndex: Int) = edit(layoutId) { list ->
        val from = list.indexOfFirst { it.id == id }
        if (from < 0) list else list.toMutableList().also { m -> val c = m.removeAt(from); m.add(toIndex.coerceIn(0, m.size), c) }
    }

    fun moveBy(layoutId: String, id: String, delta: Int): PanelState {
        val at = layouts.firstOrNull { it.id == layoutId }?.components?.indexOfFirst { it.id == id } ?: -1
        return if (at < 0) this else move(layoutId, id, at + delta)
    }

    /** Moves a whole line of the editor (REP-222) past its neighbour: the quick actions travel together. */
    fun moveUnit(layoutId: String, id: String, delta: Int): PanelState {
        val layout = layouts.firstOrNull { it.id == layoutId } ?: return this
        val units = PanelUnits.of(layout.components).toMutableList()
        val from = units.indexOfFirst { u -> u.any { it.id == id } }
        val to = from + delta
        if (from < 0 || to !in units.indices) return this
        units.add(to, units.removeAt(from))
        return edit(layoutId) { units.flatten() }
    }

    fun resize(layoutId: String, id: String, size: PanelSize) = change(layoutId, id) { if (size in it.kind.sizes) it.copy(size = size) else it }

    fun cycleSize(layoutId: String, id: String): PanelState {
        val c = layouts.firstOrNull { it.id == layoutId }?.component(id) ?: return this
        return resize(layoutId, id, c.kind.sizes[(c.kind.sizes.indexOf(c.size) + 1) % c.kind.sizes.size])
    }

    fun setVisibility(layoutId: String, id: String, v: PanelVisibility) = change(layoutId, id) { it.copy(visibility = v) }
    fun setArg(layoutId: String, id: String, arg: String) = change(layoutId, id) { it.copy(arg = clean(arg)) }
    fun setLabel(layoutId: String, id: String, label: String) = change(layoutId, id) { it.copy(label = clean(label).take(MAX_LABEL)) }

    fun addToGroup(layoutId: String, id: String, item: PanelItem): PanelState = change(layoutId, id) { c ->
        if (c.kind != PanelKind.GROUP || !item.kind.groupable || c.items.size >= MAX_GROUP || c.items.any { it.kind == item.kind && it.arg == item.arg }) c
        else c.copy(items = c.items + item.copy(arg = clean(item.arg), label = clean(item.label).take(MAX_LABEL)))
    }

    fun removeFromGroup(layoutId: String, id: String, index: Int): PanelState = change(layoutId, id) { c -> c.copy(items = c.items.filterIndexed { i, _ -> i != index }) }

    // Layouts

    fun addLayout(mode: PanelMode, name: String = mode.label): PanelState {
        if (layouts.size >= MAX_LAYOUTS) return this
        val id = freshLayoutId()
        return copy(layouts = layouts + PanelPresets.create(mode, id).copy(name = clean(name).take(MAX_NAME).ifBlank { mode.label }), activeId = id, heldWindow = "")
    }

    fun blankLayout(name: String): PanelState {
        if (layouts.size >= MAX_LAYOUTS) return this
        val id = freshLayoutId()
        return copy(layouts = layouts + PanelLayout(id, clean(name).take(MAX_NAME).ifBlank { "My panel" }), activeId = id, heldWindow = "")
    }

    fun duplicate(layoutId: String): PanelState {
        val src = layouts.firstOrNull { it.id == layoutId } ?: return this
        if (layouts.size >= MAX_LAYOUTS) return this
        val id = freshLayoutId()
        return copy(layouts = layouts + src.copy(id = id, name = (src.name + " copy").take(MAX_NAME), schedule = null), activeId = id, heldWindow = "")
    }

    fun rename(layoutId: String, name: String) = clean(name).take(MAX_NAME).let { n -> if (n.isBlank()) this else update(layoutId) { it.copy(name = n) } }

    fun deleteLayout(layoutId: String): PanelState {
        if (layouts.size <= 1 || layouts.none { it.id == layoutId }) return this
        val rest = layouts.filterNot { it.id == layoutId }
        return copy(layouts = rest, activeId = if (activeId == layoutId) rest.first().id else activeId, heldWindow = if (activeId == layoutId) "" else heldWindow)
    }

    fun setDensity(layoutId: String, d: PanelDensity) = update(layoutId) { it.copy(density = d) }
    fun setMode(layoutId: String, m: PanelMode) = update(layoutId) { it.copy(mode = m) }
    fun setSchedule(layoutId: String, s: PanelSchedule?) = update(layoutId) { it.copy(schedule = s) }

    private fun freshLayoutId(): String = "l" + ((layouts.mapNotNull { it.id.removePrefix("l").toIntOrNull() }.maxOrNull() ?: 0) + 1)

    private fun windowKey(l: PanelLayout, startDay: Long) = "${l.id}@$startDay"

    // Storage: lines in the launcher preferences, `Q` (which), `N` (a layout), `C` (a component), `T` (a group's item).

    fun encode(): String = buildString {
        append("Q ").append(activeId).append('\t').append(heldWindow).append('\n')
        layouts.forEach { l ->
            append("N ").append(l.id).append('\t').append(l.name).append('\t').append(l.mode.name).append('\t').append(l.density.name).append('\t')
                .append(l.schedule?.days?.sorted()?.joinToString(",").orEmpty()).append('\t').append(l.schedule?.fromMinute ?: "").append('\t').append(l.schedule?.toMinute ?: "").append('\n')
            l.components.forEach { c ->
                append("C ").append(l.id).append('\t').append(c.id).append('\t').append(c.kind.name).append('\t').append(c.arg).append('\t').append(c.size.name).append('\t').append(c.visibility.name).append('\t').append(c.label).append('\n')
                c.items.forEach { i -> append("T ").append(l.id).append('\t').append(c.id).append('\t').append(i.kind.name).append('\t').append(i.arg).append('\t').append(i.label).append('\n') }
            }
        }
    }

    companion object {
        const val MAX_COMPONENTS = 24
        const val MAX_LAYOUTS = 8
        const val MAX_GROUP = 8
        const val MAX_NAME = 24
        const val MAX_LABEL = 24

        internal fun clean(s: String) = s.replace('\t', ' ').replace('\n', ' ').trim()

        /** Reads the `Q`, `N`, `C` and `T` lines; anything it does not know is dropped. Null when there are no layouts. */
        fun decode(lines: List<String>): PanelState? {
            var active = ""
            var held = ""
            val order = mutableListOf<String>()
            val heads = mutableMapOf<String, PanelLayout>()
            val comps = mutableMapOf<String, MutableList<PanelComponent>>()
            for (line in lines) {
                if (line.length < 3) continue
                val f = line.substring(2).split('\t')
                when (line[0]) {
                    'Q' -> { active = f.getOrElse(0) { "" }; held = f.getOrElse(1) { "" } }
                    'N' -> {
                        val id = f.getOrNull(0)?.takeIf { it.isNotBlank() } ?: continue
                        if (id in heads || heads.size >= MAX_LAYOUTS) continue
                        val days = f.getOrElse(4) { "" }.split(',').mapNotNull { it.toIntOrNull() }.toSet()
                        val from = f.getOrNull(5)?.toIntOrNull()
                        val to = f.getOrNull(6)?.toIntOrNull()
                        heads[id] = PanelLayout(
                            id, f.getOrElse(1) { "" }.ifBlank { "Panel" }.take(MAX_NAME),
                            PanelMode.entries.firstOrNull { it.name == f.getOrNull(2) } ?: PanelMode.CUSTOM,
                            PanelDensity.entries.firstOrNull { it.name == f.getOrNull(3) } ?: PanelDensity.COMFORTABLE,
                            if (from != null && to != null) PanelSchedule.clamp(days, from, to) else null,
                        )
                        order += id
                    }
                    'C' -> {
                        val layout = f.getOrNull(0)?.takeIf { it in heads } ?: continue
                        val kind = f.getOrNull(2)?.let { PanelKind.of(it) } ?: continue
                        val list = comps.getOrPut(layout) { mutableListOf() }
                        val id = f.getOrNull(1)?.takeIf { it.isNotBlank() } ?: continue
                        if (list.size >= MAX_COMPONENTS || list.any { it.id == id }) continue
                        val size = PanelSize.entries.firstOrNull { it.name == f.getOrNull(4) }?.takeIf { it in kind.sizes } ?: kind.defaultSize
                        list += PanelComponent(id, kind, f.getOrElse(3) { "" }, size, PanelVisibility.entries.firstOrNull { it.name == f.getOrNull(5) } ?: PanelVisibility.ALWAYS, f.getOrElse(6) { "" }.take(MAX_LABEL))
                    }
                    'T' -> {
                        val list = comps[f.getOrNull(0)] ?: continue
                        val at = list.indexOfFirst { it.id == f.getOrNull(1) }
                        val kind = f.getOrNull(2)?.let { PanelKind.of(it) }?.takeIf { it.groupable } ?: continue
                        if (at < 0 || list[at].kind != PanelKind.GROUP || list[at].items.size >= MAX_GROUP) continue
                        list[at] = list[at].copy(items = list[at].items + PanelItem(kind, f.getOrElse(3) { "" }, f.getOrElse(4) { "" }.take(MAX_LABEL)))
                    }
                }
            }
            if (order.isEmpty()) return null
            val layouts = order.map { heads.getValue(it).copy(components = comps[it].orEmpty()) }
            return PanelState(layouts, active.takeIf { a -> layouts.any { it.id == a } } ?: layouts.first().id, held)
        }
    }
}

object PanelPresets {
    private fun c(i: Int, kind: PanelKind, arg: String = "", size: PanelSize = kind.defaultSize, label: String = "", vis: PanelVisibility = PanelVisibility.ALWAYS, items: List<PanelItem> = emptyList()) =
        PanelComponent("c$i", kind, arg, size, vis, label, items)

    private fun role(r: PanelRole) = PanelRole.PREFIX + r.name.lowercase()

    /** A fresh copy of a preset layout; the user edits their copy, never the preset. */
    fun create(mode: PanelMode, id: String): PanelLayout = when (mode) {
        PanelMode.DAILY -> PanelLayout(id, "Daily life", mode, components = listOf(
            c(1, PanelKind.ACTION, PanelTarget.ADD_TASK.name), c(2, PanelKind.ACTION, PanelTarget.START_FOCUS.name),
            c(3, PanelKind.ACTION, PanelTarget.ADD_JOURNAL.name), c(4, PanelKind.ACTION, PanelTarget.ADD_EXPENSE.name),
            c(5, PanelKind.NEXT, size = PanelSize.FULL, vis = PanelVisibility.RELEVANT), c(8, PanelKind.TIMER), c(6, PanelKind.WEATHER, size = PanelSize.FULL),
            // LN3 (REP-158): the module tiles fold into one group, so the next task and weather keep the page.
            c(7, PanelKind.GROUP, label = "Modules", items = listOf(PanelTarget.PLAN, PanelTarget.CARE, PanelTarget.HEAL, PanelTarget.MINT_ACTIVITY, PanelTarget.BASE, PanelTarget.LINK).map { PanelItem(PanelKind.MODULE, it.name) }),
            c(21, PanelKind.FAVORITES, vis = PanelVisibility.RELEVANT), c(22, PanelKind.ACTIVITY, size = PanelSize.FULL, vis = PanelVisibility.HIDDEN),
        ))
        PanelMode.TRAVEL -> PanelLayout(id, "Travel", mode, components = listOf(
            c(30, PanelKind.TRIP, vis = PanelVisibility.RELEVANT),
            c(1, PanelKind.CURRENCY, size = PanelSize.FULL),
            c(2, PanelKind.APP, role(PanelRole.TRANSLATE)), c(3, PanelKind.APP, role(PanelRole.MAPS)),
            c(4, PanelKind.WORLD_CLOCK, "local,${PanelTrip.CLOCK_ID},UTC,Europe/London", PanelSize.TALL),
            c(5, PanelKind.WEATHER, size = PanelSize.FULL),
            c(6, PanelKind.CHECKLIST, "Travel", PanelSize.FULL, "Travel checklist"),
            c(7, PanelKind.APP, role(PanelRole.WALLET), label = "Travel documents"),
            c(8, PanelKind.LINK, "", label = "Documents link"),
            c(9, PanelKind.AGENDA, size = PanelSize.FULL, vis = PanelVisibility.RELEVANT),
            c(10, PanelKind.ACTION, PanelTarget.ADD_EXPENSE.name), c(11, PanelKind.ACTION, PanelTarget.ADD_TASK.name),
            c(20, PanelKind.UNITS), c(21, PanelKind.BATTERY),
        ))
        PanelMode.WORK -> PanelLayout(id, "Work", mode, components = listOf(
            c(1, PanelKind.ACTION, PanelTarget.START_FOCUS.name), c(2, PanelKind.ACTION, PanelTarget.ADD_TASK.name),
            c(3, PanelKind.AGENDA, size = PanelSize.TALL), c(4, PanelKind.TIMER),
            c(5, PanelKind.MODULE, PanelTarget.PLAN.name), c(6, PanelKind.MODULE, PanelTarget.LINK.name),
            c(7, PanelKind.CALCULATOR), c(8, PanelKind.WORLD_CLOCK, "local,UTC", PanelSize.FULL),
            c(9, PanelKind.ACTION, PanelTarget.ADD_JOURNAL.name),
            c(20, PanelKind.FOCUS_NOW, size = PanelSize.FULL), c(21, PanelKind.STOPWATCH), c(22, PanelKind.CALENDAR, size = PanelSize.FULL, vis = PanelVisibility.HIDDEN),
        ))
        PanelMode.STUDY -> PanelLayout(id, "Study", mode, components = listOf(
            c(1, PanelKind.ACTION, PanelTarget.START_FOCUS.name), c(2, PanelKind.ACTION, PanelTarget.ADD_TASK.name),
            c(3, PanelKind.TIMER), c(4, PanelKind.CHECKLIST, "Study", PanelSize.FULL, "Study list"),
            c(5, PanelKind.NEXT, size = PanelSize.FULL, vis = PanelVisibility.RELEVANT), c(6, PanelKind.CALCULATOR, size = PanelSize.TALL),
            c(7, PanelKind.ACTION, PanelTarget.ADD_JOURNAL.name), c(8, PanelKind.ACTION, PanelTarget.CHECK_IN.name),
            c(9, PanelKind.APP, role(PanelRole.TRANSLATE)), c(10, PanelKind.APP, role(PanelRole.BROWSER)),
            c(20, PanelKind.FOCUS_NOW, size = PanelSize.FULL), c(21, PanelKind.UNITS),
        ))
        PanelMode.GAMING -> PanelLayout(id, "Gaming", mode, components = listOf(
            c(1, PanelKind.MODULE, PanelTarget.POKEMON.name), c(2, PanelKind.MODULE, PanelTarget.WORLD.name),
            c(3, PanelKind.ACTIVITY, size = PanelSize.FULL), c(4, PanelKind.ACTION, PanelTarget.START_FOCUS.name),
            c(5, PanelKind.ACTION, PanelTarget.ALL_APPS.name), c(6, PanelKind.TIMER),
            c(7, PanelKind.MODULE, PanelTarget.GEAR.name), c(8, PanelKind.NEXT, size = PanelSize.FULL, vis = PanelVisibility.RELEVANT),
            c(20, PanelKind.BUDDY), c(21, PanelKind.DICE), c(22, PanelKind.OFTEN, vis = PanelVisibility.RELEVANT), c(23, PanelKind.BATTERY),
        ))
        PanelMode.CUSTOM -> PanelLayout(id, "My panel", mode)
    }

    /** Study and Gaming are gone (REP-222); [create] still knows them, and layouts made from them keep their parts. */
    val offered = listOf(PanelMode.DAILY, PanelMode.WORK, PanelMode.TRAVEL)
}

/** Every component the picker offers ready-made; the ones that need a choice (an app, a list, a link, a group) are made in the editor. */
class PanelChoice(val kind: PanelKind, val arg: String, val label: String, val blurb: String)

object PanelCatalog {
    val ready: List<PanelChoice> = buildList {
        PanelTarget.entries.filter { it.quick }.forEach { add(PanelChoice(PanelKind.ACTION, it.name, it.label, it.blurb)) }
        PanelKind.entries.filter { it.type == PanelType.MINI_UTILITY || it.type == PanelType.INFO_CARD || it == PanelKind.FAVORITES || it == PanelKind.OFTEN }.forEach { add(PanelChoice(it, "", it.label, it.blurb)) }
        PanelTarget.entries.filter { !it.quick }.forEach { add(PanelChoice(PanelKind.MODULE, it.name, it.label, it.blurb)) }
        PanelRole.entries.forEach { add(PanelChoice(PanelKind.APP, PanelRole.PREFIX + it.name.lowercase(), it.label, "Opens whichever ${it.label.lowercase()} app is installed")) }
    }

    val needsChoice: List<PanelKind> = listOf(PanelKind.APP, PanelKind.CHECKLIST, PanelKind.LINK, PanelKind.GROUP)

    fun byType(): Map<PanelType, List<PanelChoice>> = ready.groupBy { it.kind.type }
}

/** Which links the panel will open: nothing that runs code or reads another app's private files. */
object PanelLinks {
    private val schemes = setOf("http", "https", "content", "geo", "mailto")

    fun safe(uri: String): String? {
        val text = uri.trim()
        val scheme = text.substringBefore(':', "").lowercase()
        return if (':' in text && scheme in schemes && text.length <= 2048) text else null
    }

    /** What a person types without a scheme ("example.com/trip") is taken as a web address. */
    fun typed(text: String): String? {
        val t = text.trim()
        if (t.isEmpty() || ' ' in t) return null
        return safe(if (':' in t) t else "https://$t")
    }
}

/** The editor's lines: every quick action is one line together, where the first of them sits; any other part is its own. */
object PanelUnits {
    fun of(components: List<PanelComponent>): List<List<PanelComponent>> {
        val actions = components.filter { it.kind == PanelKind.ACTION }
        return components.mapNotNull { c ->
            if (c.kind != PanelKind.ACTION) listOf(c) else actions.takeIf { c.id == it.first().id }
        }
    }
}

/** "Mon to Fri, 9:00 to 18:00", as the layout list says when a layout opens by itself. */
fun PanelSchedule.summary(time: (Int) -> String): String {
    val names = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val sorted = days.sorted()
    val run = sorted.size > 2 && sorted.last() - sorted.first() == sorted.size - 1
    val when_ = if (sorted.size == 7) "Every day" else if (run) "${names[sorted.first() - 1]} to ${names[sorted.last() - 1]}" else sorted.joinToString(", ") { names[it - 1] }
    return "$when_, ${time(fromMinute)} to ${time(toMinute)}"
}

/** Packs components into display rows: two half-size components share a row, everything else has its own. Hidden ones are left out. */
object PanelRows {
    fun pack(components: List<PanelComponent>): List<List<PanelComponent>> {
        val rows = mutableListOf<MutableList<PanelComponent>>()
        for (c in components) {
            val last = rows.lastOrNull()
            if (c.size == PanelSize.HALF && last != null && last.size == 1 && last[0].size == PanelSize.HALF) last += c else rows += mutableListOf(c)
        }
        return rows
    }
}
