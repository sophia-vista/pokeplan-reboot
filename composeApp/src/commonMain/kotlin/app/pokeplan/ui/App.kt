package app.pokeplan.ui

import androidx.compose.ui.graphics.rememberGraphicsLayer
import app.pokeplan.app.platform.AppLauncher
import app.pokeplan.app.platform.BackupAccess
import app.pokeplan.app.platform.CalendarOverlay
import app.pokeplan.app.platform.CalendarSource
import app.pokeplan.app.platform.ContactSource
import app.pokeplan.app.platform.DeviceGate
import app.pokeplan.app.platform.FileSaver
import app.pokeplan.app.platform.HapticPlayer
import app.pokeplan.app.platform.HealthSource
import app.pokeplan.app.platform.HuaweiReader
import app.pokeplan.app.platform.ImageChooser
import app.pokeplan.app.platform.ImageViewer
import app.pokeplan.app.platform.MotionSource
import app.pokeplan.app.platform.PhoneState
import app.pokeplan.app.platform.PhotoBatchChooser
import app.pokeplan.app.platform.TextFileChooser
import app.pokeplan.app.platform.Torch
import app.pokeplan.ui.world.WorldSection
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.pokeplan.ui.theme.Spacing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.isSystemInDarkTheme
import app.pokeplan.app.ThemeMode
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Density
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.pokeplan.app.AppData
import app.pokeplan.app.care.CareStore
import app.pokeplan.app.heal.HealStore
import app.pokeplan.app.plan.BaseLinkOwner
import app.pokeplan.app.base.BaseStore
import app.pokeplan.app.link.LinkStore
import app.pokeplan.app.mint.MintStore
import app.pokeplan.base.BaseData
import app.pokeplan.link.LinkData
import app.pokeplan.ui.base.BaseSection
import app.pokeplan.ui.base.openRecipeImport
import app.pokeplan.ui.link.LinkSection
import app.pokeplan.mint.MintData
import app.pokeplan.ui.mint.MintSection
import app.pokeplan.heal.HealData
import app.pokeplan.ui.heal.HealSection
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.care.CareData
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Storage
import app.pokeplan.ui.care.CareSection
import app.pokeplan.ui.pokemon.CollectionScreen
import app.pokeplan.ui.screens.Cutscene
import app.pokeplan.ui.screens.CutsceneHost
import app.pokeplan.ui.plan.FocusWatch
import app.pokeplan.ui.screens.HomeScreen
import app.pokeplan.ui.screens.MeScreen
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.settleMiniQuests
import app.pokeplan.app.world.safariSettleAway
import app.pokeplan.ui.screens.LocalReduceMotion
import app.pokeplan.ui.screens.ModulesScreen
import app.pokeplan.ui.screens.ScreenSwitch
import app.pokeplan.ui.screens.OnboardingScreen
import app.pokeplan.ui.screens.StartupLoading
import app.pokeplan.ui.screens.StartupCurtain
import app.pokeplan.ui.screens.startupEvolved
import app.pokeplan.ui.screens.PlanSection
import app.pokeplan.ui.screens.NavButton
import app.pokeplan.ui.screens.UndoBar
import app.pokeplan.plan.Task
import app.pokeplan.plan.TaskState
import androidx.compose.ui.Alignment
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import app.pokeplan.ui.updates.UpdateAccess
import app.pokeplan.ui.updates.UpdateRelease
import app.pokeplan.ui.updates.isNewerRelease
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlin.time.Clock as SystemClock
import app.pokeplan.app.plan.completeTask
import app.pokeplan.app.plan.dismissFocusEnd
import app.pokeplan.app.plan.focusEvent
import app.pokeplan.app.plan.refresh
import app.pokeplan.app.plan.registerLinkOwner
import app.pokeplan.app.plan.startFocus
import app.pokeplan.app.plan.syncLinks
import app.pokeplan.app.plan.followNotes


enum class Tab(val label: String, val icon: String) {
    HOME("Home", "town-map"), MODULES("Modules", "explorer-kit"), COLLECTION("Pokémon", "poke-ball"), ME("Me", "member-card"),
}

/** One hop back from a jump to a record (REP-127): the tab it started on, the key of where it landed, and how to put the start back. */
internal class RecordReturn(val tab: Tab, val landed: String, val restore: () -> Unit)

/** Lets a section's Back honour a pending [RecordReturn]; the lambda runs the section's own Back when there is none. */
val LocalRecordBack = androidx.compose.runtime.staticCompositionLocalOf<((() -> Unit) -> Unit)?> { null }

enum class Place(val tab: Tab) {
    HOME(Tab.HOME), PLAN(Tab.MODULES), PLANNER(Tab.MODULES), FOCUS(Tab.MODULES), COLLECTION(Tab.COLLECTION), PARTY(Tab.COLLECTION), ME(Tab.ME), CARE(Tab.MODULES), HEAL(Tab.MODULES), MINT(Tab.MODULES), BASE(Tab.MODULES), LINK(Tab.MODULES), GEAR(Tab.HOME), WORLD(Tab.MODULES),
}

class AppModel(
    val store: GameStore, val motion: MotionSource? = null,
    private val cries: CryPlayer? = null,
    private val haptics: HapticPlayer? = null,
    val files: FileSaver? = null,
    val calendars: CalendarSource? = null,
    val phone: PhoneState? = null,
    careOpener: () -> CareStore = { CareStore(MemoryStorage(), Clock { store.nowMillis }, store) },
    healOpener: () -> HealStore = { HealStore(MemoryStorage(), Clock { store.nowMillis }, store) },
    mintOpener: () -> MintStore = { MintStore(MemoryStorage(), Clock { store.nowMillis }, store) },
    baseOpener: () -> BaseStore = { BaseStore(MemoryStorage(), Clock { store.nowMillis }, store) },
    linkOpener: () -> LinkStore = { LinkStore(MemoryStorage(), Clock { store.nowMillis }, store) },
    val torch: Torch? = null,
    val capabilities: app.pokeplan.app.platform.DeviceCapabilities = app.pokeplan.app.platform.NoCapabilities,
    val sensors: app.pokeplan.app.platform.SensorFeed? = null,
    val services: app.pokeplan.app.platform.GearServices = app.pokeplan.app.platform.GearServices(),
    /** The live viewfinder of the Composition Camera (GEAR 5.24); null where there is no camera (desktop, web). */
    val camera: app.pokeplan.ui.gear.CameraHost? = null,
    val backups: BackupAccess? = null,
    val gate: DeviceGate? = null,
    val health: HealthSource? = null,
    val textFiles: TextFileChooser? = null,
    val noteFiles: app.pokeplan.app.platform.NoteFiles? = null,
    val noteMedia: app.pokeplan.app.platform.NoteMedia? = null,
    val recipePhotos: app.pokeplan.app.platform.RecipePhotos? = null,
    /** Null when the phone cannot seal notes on this run: they are then locked, never kept in clear. */
    private val notesStorage: Storage? = null,
    private val placesStorage: Storage? = null,
    val placeServices: app.pokeplan.app.platform.PlaceServices? = null,
    val huawei: HuaweiReader? = null,
    val contacts: ContactSource? = null,
    val images: ImageChooser? = null,
    val galleryPhotos: PhotoBatchChooser? = null,
    val filePhotos: PhotoBatchChooser? = null,
    val imageViewer: ImageViewer? = null,
    val appLauncher: AppLauncher? = null,
    val updates: UpdateAccess? = null,
    val launcher: app.pokeplan.ui.launcher.LauncherAccess? = null,
    /** Reads bank alerts on the phone into MINT's pending review (MINT.md 10.4); null on desktop and web. */
    val capture: app.pokeplan.app.platform.MessageCapture? = null,
    /** What ties PLAN and LINK together (people in events, LINK dates in the calendar); neither module holds it. */
    integrationsOpener: () -> app.pokeplan.app.integrations.IntegrationStore = { app.pokeplan.app.integrations.IntegrationStore(MemoryStorage()) },
    /**
     * True on Android, where the module stores open after the first frame, each when its screen or Home needs it
     * (DATA_AND_MIGRATIONS.md 13.4A). False everywhere else: all of them open here, as they always did.
     */
    lazyModules: Boolean = false,
    lockedModules: Set<Module> = emptySet(),
    private val moduleStorage: Map<Module, Storage> = emptyMap(),
) {
    private val lockedAtStart = lockedModules

    /** Modules whose sealed rows cannot be opened on this run: their screens show a locked state. */
    val lockedModules: Set<Module> get() = lockedAtStart + moduleStorage.filterValues { it.locked }.keys

    val closedModules: Set<String> get() = data.settings.lockedModules + lockedModules.map { it.name }

    private val careHandle = ModuleHandle(careOpener) { careData = it.data; it.observe { d -> careData = d } }
    private val healHandle = ModuleHandle(healOpener) { healData = it.data; it.observe { d -> healData = d } }
    private val mintHandle = ModuleHandle(mintOpener) { mintData = it.data; it.observe { d -> mintData = d } }
    private val baseHandle = ModuleHandle(baseOpener) { b ->
        baseData = b.data
        store.registerLinkOwner(BaseLinkOwner(b))
        b.photos = recipePhotos
        b.sweepPhotos()
        b.observe { d -> baseData = d; store.syncLinks() }
    }
    private val linkHandle = ModuleHandle(linkOpener) { linkData = it.data; it.observe { d -> linkData = d } }
    private val integrationsHandle = ModuleHandle(integrationsOpener) { integrationData = it.data; it.observe { d -> integrationData = d } }

    val care: CareStore get() = careHandle.value
    val heal: HealStore get() = healHandle.value
    val mint: MintStore get() = mintHandle.value
    val base: BaseStore get() = baseHandle.value
    val link: LinkStore get() = linkHandle.value

    /** A LINK photo's image bytes (inline, or read from the file the store keeps it in); call off the main thread. Null while LINK is not open. */
    fun linkPhotoBytes(photo: app.pokeplan.link.MemoryPhoto): ByteArray? = if (linkHandle.ready) link.photoBytes(photo) else null
    val integrations: app.pokeplan.app.integrations.IntegrationStore get() = integrationsHandle.value

    /** Whether each module's store is open; a screen or a Home section shows its loading state until it is. */
    val careReady: Boolean get() = careHandle.ready
    val healReady: Boolean get() = healHandle.ready
    val mintReady: Boolean get() = mintHandle.ready
    val baseReady: Boolean get() = baseHandle.ready
    val linkReady: Boolean get() = linkHandle.ready && integrationsHandle.ready
    /** The integration document (the links between modules) is open; it does not need LINK itself (REP-121). */
    val integrationsReady: Boolean get() = integrationsHandle.ready

    /** Whether the stores a module's screens read are open; PLAN and WORLD have none of their own. */
    fun isReady(module: Module): Boolean = when (module) {
        Module.CARE -> careReady
        Module.HEAL -> healReady
        Module.MINT -> mintReady
        Module.BASE -> baseReady
        Module.LINK -> linkReady
        else -> true
    }

    /** Everything Home reads is open. */
    val homeReady: Boolean get() = careReady && healReady && linkReady

    private var linksPruned = false

    val moduleUnlockedAt: MutableMap<String, Long> = mutableMapOf()
    val moduleLeftAt: MutableMap<String, Long> = mutableMapOf()

    var gearOpen: Boolean by mutableStateOf(false)
    var playing: Boolean by mutableStateOf(false)

    /** Quick fill (REP-119): the deck is open, for one module or (null) for every module. */
    var quickFillOpen: Boolean by mutableStateOf(false)
    var encounterOpen: String? by mutableStateOf(null)
    var quickFillModule: app.pokeplan.ui.screens.Module? by mutableStateOf(null)

    /** The one door to the shared full-screen photo viewer (`ui/media/`); every module opens its pictures through it. */
    val photoViewer = app.pokeplan.ui.media.PhotoViewerController()

    /** The newest published build, once [checkForUpdate] has read one. */
    var updateRelease: UpdateRelease? by mutableStateOf(null)
        private set

    /** What the last update check could not do, in words for the About screen. */
    var updateProblem: String? by mutableStateOf(null)
        private set

    /** Whether a check has been made in this process; Home checks on every open, while Me and About only fill in a first check that has not happened yet. */
    var updateChecked: Boolean by mutableStateOf(false)
        private set

    /** The newer build waiting to be installed, or null. */
    val updateAvailable: UpdateRelease?
        get() = updateRelease?.takeIf { isNewerRelease(it, AppVersion.NAME, AppVersion.BUILD.toLong()) }

    /** Reads the newest published build; false when it could not be read or there is nothing newer. */
    suspend fun checkForUpdate(): Boolean {
        val access = updates ?: return false
        val release = access.check()
        updateRelease = release
        updateProblem = if (release == null) access.problem else null
        updateChecked = true
        updateAvailable?.let { access.notifyAvailable(it) }
        return updateAvailable != null
    }

    fun haptic() {
        if (data.settings.haptics) haptics?.tick()
    }

    /** A confirming action's feel: the tick and the sound, each already gated by its own setting. */
    fun confirmFeel(sound: Sfx) {
        haptic()
        effect(sound)
    }

    /**
     * Where the player is, as indexes only (module, then the PLAN, CARE, WORLD, BASE and LINK sections; -1 is none), so it can
     * survive the app being killed. HEAL and MINT only keep the module itself (sealed modules): no section, page or text.
     */
    fun navCode(): String = listOf(
        module?.ordinal ?: -1, planSection?.ordinal ?: -1, careSection?.ordinal ?: -1,
        worldSection?.ordinal ?: -1, baseSection?.ordinal ?: -1, linkSection?.ordinal ?: -1,
        when (carePage) { is app.pokeplan.ui.care.CarePage.CheckIn -> 0; is app.pokeplan.ui.care.CarePage.Write -> 1; else -> -1 },
    ).joinToString(",")

    /** The reverse of [navCode]; an index that no longer exists falls back to the module menu or the module's first screen. */
    fun restoreNav(code: String) {
        val at = code.split(",").map { it.toIntOrNull() ?: -1 }
        module = Module.entries.getOrNull(at.getOrElse(0) { -1 })
        planSection = PlanSection.entries.getOrNull(at.getOrElse(1) { -1 })
        careSection = CareSection.entries.getOrNull(at.getOrElse(2) { -1 })
        worldSection = WorldSection.entries.getOrNull(at.getOrElse(3) { -1 })
        baseSection = BaseSection.entries.getOrNull(at.getOrElse(4) { -1 })
        linkSection = LinkSection.entries.getOrNull(at.getOrElse(5) { -1 })
        carePage = when (at.getOrElse(6) { -1 }) { 0 -> app.pokeplan.ui.care.CarePage.CheckIn(); 1 -> app.pokeplan.ui.care.CarePage.Write(); else -> null }
    }

    fun cry(pokemon: app.pokeplan.core.pokemon.OwnedPokemon) =cry(pokemon.speciesId, CryVoice.individual(pokemon.id) * CryVoice.Voice(gain = CryVoice.LOUD))

    fun cry(speciesId: Int, voice: CryVoice.Voice = CryVoice.NEUTRAL) {
        val volume = data.settings.criesLevel * Loudness.cry(speciesId)
        if (volume <= 0f || phoneQuiet) return
        if (voice == CryVoice.NEUTRAL) cries?.play(speciesId, volume)
        else cries?.playVoiced(speciesId, volume * (voice.gain / CryVoice.LOUD).coerceIn(0f, 1f), voice.pitch, voice.speed)
    }

    fun effect(sound: Sfx) = play(sound, sound.gain(tap = false))

    fun tap(sound: Sfx) = play(sound, sound.gain(tap = true))

    private fun play(sound: Sfx, gain: Float) {
        val volume = data.settings.effectsLevel * Loudness.effect(sound) * gain
        if (volume > 0f && !phoneQuiet) cries?.effect(sound, volume)
    }

    val phoneQuiet: Boolean get() = phone?.hushed == true

    fun completeTask(id: String) {
        if (store.data.tasks.any { it.id == id && it.state == TaskState.OPEN }) confirmFeel(Sfx.SELECT)
        store.completeTask(id)
    }

    var data: AppData by mutableStateOf(store.data)
        private set

    var careData: CareData by mutableStateOf(CareData())
        private set

    var healData: HealData by mutableStateOf(HealData())
        private set

    var mintData: MintData by mutableStateOf(MintData())
        private set

    var healSection: HealSection? by mutableStateOf(null)
    /** Set by a key that opens a HEAL page with its add form showing; the page clears it. */
    var healAdd: Boolean by mutableStateOf(false)

    /** Which half of Heal's Activity place is shown: the exercise and activity log (0) or sleep (1). */

    /** Which view of Heal's Wellness place is shown: the overview of every metric (0), hydration (1), body measurements (2) or readings (3). */
    var healWellnessTab: Int by mutableStateOf(0)

    /** The range (7, 28 or 90 days) the player last picked on a chart; the next chart opens on it. Null until one is picked: each metric then opens on its own default. */
    var healChartRange: Int? by mutableStateOf(null)

    /** The reading group open on the Readings view (an overview card can open one straight away), or null for the list of them. */
    var healReadingGroup: app.pokeplan.heal.ReadingGroup? by mutableStateOf(null)

    /** Whether the Readings view shows the period history instead of its list. */
    var healPeriodOpen: Boolean by mutableStateOf(false)
    var healGoalsOpen: Boolean by mutableStateOf(false)

    var mintSection: MintSection? by mutableStateOf(null)

    /** Which half of Mint's Plans place is shown: the budgets (0) or the bills and income (1). */
    var mintPlansTab: Int by mutableStateOf(0)
    var mintChartSpan: app.pokeplan.mint.TrendSpan? by mutableStateOf(null)
    private var reportsFrom: MintSection? = null

    internal fun openReports(from: MintSection? = null) {
        recordReturn = null
        reportsFrom = from
        mintPlansTab = 2
        mintSection = MintSection.PLANS
    }

    internal fun closeReports() {
        reportsFrom = null
        if (mintPlansTab == 2) mintPlansTab = 0
    }

    internal fun leaveReports() = backOr {
        val back = reportsFrom
        reportsFrom = null
        if (back != null) mintSection = back else mintPlansTab = 0
    }

    var mintStartType: app.pokeplan.mint.TxType? by mutableStateOf(null)
    /** An account whose records Activity should open filtered to (the Records key on an account); read once. */
    var mintFilterAccount: String? by mutableStateOf(null)
    /** A tag tapped on a person: LINK's home search opens on it (used once). */
    /** A bill's "Payments" key: Activity opens searching that name (used once). */
    var mintFilterQuery: String? by mutableStateOf(null)
    var mintFilterCategory: String? by mutableStateOf(null)
    var mintFilterRange: Triple<String, kotlinx.datetime.LocalDate, kotlinx.datetime.LocalDate>? by mutableStateOf(null)
    var linkSearchRequest: String? by mutableStateOf(null)
    var mintStartTo: String? by mutableStateOf(null)
    /** An amount to start an Activity entry with, such as a card statement's minimum (MINT.md 5.6D). */
    var mintStartAmount: String? by mutableStateOf(null)

    var baseData: BaseData by mutableStateOf(BaseData())
        private set

    var baseSection: BaseSection? by mutableStateOf(null)

    var linkData: LinkData by mutableStateOf(LinkData())
        private set

    var integrationData: app.pokeplan.app.integrations.IntegrationData by mutableStateOf(app.pokeplan.app.integrations.IntegrationData())

    /** Counts up after PLAN writes to the phone's calendar, so the Calendar reads its events again. */
    var calendarRevision: Int by mutableStateOf(0)
        private set

    fun calendarChanged() { calendarRevision++ }

    /**
     * After the Calendar reads phone-calendar events: remembers what the events that carry additions look like now, and marks the
     * additions of an event the provider says is gone (they are kept, never deleted; PLAN 8.4).
     */
    fun noteDeviceEvents(events: List<app.pokeplan.plan.CalendarEvent>, range: ClosedRange<kotlinx.datetime.LocalDate>, shown: Set<Long>) {
        val source = calendars ?: return
        val names = source.calendars().associate { it.id to it.name }
        val loaded = events.filter { it.calendarId >= 0 }.mapNotNull { e ->
            app.pokeplan.integrations.EventKeys.ofDeviceEvent(e.calendarId, e.id)?.let { key ->
                key to app.pokeplan.integrations.SourceSnapshot(e.shownTitle, e.start.date.toString(), names[e.calendarId].orEmpty())
            }
        }.toMap()
        val result = app.pokeplan.integrations.EventSources.reconcile(integrations.data.enrichments, loaded, range, shown) { c, id -> source.eventExists(c, id) }
        integrations.seen(result.seen)
        integrations.markUnavailable(result.missing)
    }

    /** The two-way sync of PLAN events with one phone calendar; only where the platform can write to the calendar. */
    val planSync: app.pokeplan.app.integrations.PlanCalendarSync? =
        (calendars as? app.pokeplan.integrations.CalendarWriter)?.let { app.pokeplan.app.integrations.PlanCalendarSync(store, integrations, it) }

    /** The phone calendar's copies of PLAN's own events are hidden, so each event shows once (the PLAN one is the one you edit). */
    fun hideSynced(events: List<app.pokeplan.plan.CalendarEvent>): List<app.pokeplan.plan.CalendarEvent> {
        val sync = integrationData.calendarSync
        if (!sync.enabled || sync.links.isEmpty()) return events
        val mine = sync.links.map { it.providerId }.toSet()
        return events.filterNot { e -> e.calendarId == sync.calendarId && e.id.substringBefore('@').toLongOrNull() in mine }
    }

    /** Outside entries drawn in the PLAN calendar, read-only; PLAN asks them, it does not know what they are. */
    val calendarOverlays: List<CalendarOverlay> = listOf(
        app.pokeplan.ui.integrations.LinkCalendarOverlay(this),
        app.pokeplan.ui.integrations.AgendaCalendarOverlay(this, bills = true), app.pokeplan.ui.integrations.AgendaCalendarOverlay(this, bills = false),
    )

    fun overlayEvents(from: kotlinx.datetime.LocalDate, to: kotlinx.datetime.LocalDate): List<app.pokeplan.plan.CalendarEvent> = calendarOverlays.flatMap { it.events(from, to) }

    /** A tap on an overlay's entry: true when one of them took it. */
    fun openCalendarEntry(id: String): Boolean = calendarOverlays.firstOrNull { it.owns(id) }?.also { it.open(id) } != null

    var linkSection: LinkSection? by mutableStateOf(null)

    var linkPersonId: String? by mutableStateOf(null)
    var linkPersonTab: Int by mutableStateOf(0)

    var feedback: Feedback? by mutableStateOf(null)
        private set
    private var feedbackSerial = 0L

    fun say(text: String, kind: FeedbackKind = FeedbackKind.SAVED, icon: String? = null) = showFeedback(text, kind, sticky = false, icon = icon)

    /** A saved line that arrived while a form's warning was still up: the warning's form is usually closing in that same click, so the line waits and shows when it goes. */
    private var heldLine: Pair<Feedback, Long>? = null

    internal fun showFeedback(text: String, kind: FeedbackKind, sticky: Boolean, icon: String? = null) {
        val current = feedback
        if (current != null && current.kind == FeedbackKind.ERROR && kind == FeedbackKind.SAVED && current.text != text) {
            // The error stays over a saved line, but a sticky one belongs to a form that may close in this very click: keep the line for then.
            if (current.sticky) heldLine = Feedback(text, kind, sticky, ++feedbackSerial) to store.nowMillis
            return
        }
        heldLine = null
        feedback = Feedback(text, kind, sticky, ++feedbackSerial, icon)
    }

    private fun feedbackGone() {
        feedback = null
        val held = heldLine ?: return
        heldLine = null
        if (store.nowMillis - held.second <= HELD_LINE_MILLIS) feedback = held.first
    }

    internal fun dropFeedback(text: String) { if (feedback?.text == text) feedbackGone() }
    internal fun dropFeedback(serial: Long) { if (feedback?.serial == serial) feedbackGone() }

    var deletedTask: Task? by mutableStateOf(null)

    val quickAddDrafts = mutableMapOf<String, String>()
    internal val formDrafts = mutableMapOf<String, MutableMap<String, Any>>()
    /** Quiz questions typed and not yet saved, by note and question; in memory only, as note text is never written unsealed. */
    val questionDrafts = mutableMapOf<String, Any>()

    var undoItems: List<app.pokeplan.ui.screens.UndoItem> by mutableStateOf(emptyList())
        private set

    val undoItem: app.pokeplan.ui.screens.UndoItem? get() = undoItems.lastOrNull()

    fun offerUndo(label: String, undo: () -> Unit) { undoItems = (undoItems + app.pokeplan.ui.screens.UndoItem(label, undo)).takeLast(UNDO_KEPT) }

    fun dropUndo(item: app.pokeplan.ui.screens.UndoItem) { undoItems = undoItems.filterNot { it === item } }

    fun done(label: String, undo: () -> Unit) = done(label, Sfx.SELECT, undo)

    fun done(label: String, sound: Sfx, undo: () -> Unit) {
        confirmFeel(sound)
        offerUndo(label, undo)
    }

    fun saved(text: String = "Saved.", heard: Sfx? = null) {
        if (heard == null) haptic() else confirmFeel(heard)
        say(text)
    }

    fun refused(text: String) {
        confirmFeel(Sfx.ERROR)
        say(text, FeedbackKind.ERROR)
    }

    var calmBreakStartedAt: Long? by mutableStateOf(null)
    /** What the last break said, shown on Calm once the break's own page has closed. */
    var calmBreakResult: String? by mutableStateOf(null)
    var calmBreakSeconds: Int by mutableStateOf(60)

    var focusTaskId: String? by mutableStateOf(null)

    var addTaskRequested: Boolean by mutableStateOf(false)

    /** Set by the Start Focus shortcut (a Samsung routine or the app icon); the session starts once the app is on screen. */
    var startFocusRequested: Boolean by mutableStateOf(false)

    /** Starts what the shortcut asked for: the last length, never Deep Focus, and a session already running is left alone. */
    fun startRequestedFocus() {
        if (!startFocusRequested) return
        startFocusRequested = false
        if (store.data.focus != null) return
        effect(Sfx.FOCUS_START)
        store.startFocus(store.data.settings.defaultFocusMinutes, deepFocus = false)
        store.dismissFocusEnd()
    }

    /** Set by a quick action to open LINK's Memories with the add form open; the screen clears it once it has looked. */
    var addMemoryRequested: Boolean by mutableStateOf(false)

    /** Set by a quick action to open LINK's People with the add form open; the screen clears it once it has looked. */
    var addPersonRequested: Boolean by mutableStateOf(false)

    /** A record being started from another (REP-121): read once by the target screen, which then clears it. */
    internal var startRequest: app.pokeplan.ui.integrations.StartRequest? by mutableStateOf(null)

    /** A record to open on the next draw of its module (REP-122): read once by the screen that lists it, which then clears it. */
    internal var openRequest: app.pokeplan.integrations.RecordRef? by mutableStateOf(null)

    var notes: app.pokeplan.app.notes.NotesStore? by mutableStateOf(null)
        private set
    var notesData: app.pokeplan.plan.notes.NotesData by mutableStateOf(app.pokeplan.plan.notes.NotesData())
        private set
    var notesLocked by mutableStateOf(false)
        private set
    val notesOpen: Boolean get() = module == Module.PLAN && planSection == PlanSection.NOTES

    /** A checklist lives on the task engine; Notes only points to it. */
    fun openChecklist(listId: String) {
        module = Module.PLAN
        checklistToShow = listId
        tasksView = app.pokeplan.ui.plan.TasksView.ALL
        planSection = PlanSection.TASKS
    }
    var checklistToShow: String? by mutableStateOf(null)

    var notesAt: app.pokeplan.ui.plan.notes.NotesAt by mutableStateOf(app.pokeplan.ui.plan.notes.NotesAt.Listing)
    /** Files picked or shared in, waiting to be imported one at a time. */
    var incomingNotes: List<app.pokeplan.app.platform.NoteFile> by mutableStateOf(emptyList())

    fun openNotes(): app.pokeplan.app.notes.NotesStore? {
        notes?.let { return it }
        val storage = notesStorage
        val opened = if (storage == null) null else runCatching {
            app.pokeplan.app.notes.NotesStore(storage, store, now = { kotlin.time.Clock.System.now().toEpochMilliseconds() }, today = { store.streakDay.toString() })
        }.getOrNull()
        if (opened == null) { notesLocked = true; return null }
        notesData = opened.data
        opened.observe { notesData = it; store.followNotes(it.notes) }
        store.followNotes(opened.data.notes)
        noteMedia?.sweep(app.pokeplan.plan.notes.NoteDocs.fileIds(opened.data.notes))
        notes = opened
        return opened
    }

    private var placesStore: app.pokeplan.app.PlacesStore? = null
    var placesData: app.pokeplan.plan.PlacesData by mutableStateOf(app.pokeplan.plan.PlacesData())
        private set

    fun openPlaces(): Boolean {
        if (placesStore != null) return true
        val storage = placesStorage ?: return false
        return runCatching {
            val opened = app.pokeplan.app.PlacesStore(storage)
            placesData = opened.read()
            placesStore = opened
            placeServices?.watch(placesData.places)
        }.isSuccess
    }

    fun changePlaces(to: (app.pokeplan.plan.PlacesData) -> app.pokeplan.plan.PlacesData) {
        if (!openPlaces()) return
        val before = placesData.places
        placesData = placesStore?.change(to) ?: return
        if (placesData.places != before) placeServices?.watch(placesData.places)
    }

    /** What the last AI answer file did, shown until closed (`FEATURES/AI_FORMAT.md`). */
    var aiChanges: List<app.pokeplan.app.ai.AiChange>? by mutableStateOf(null)

    /** Something shared in, shown on the Add to PokéLife screen until the player decides. */
    var pendingShare: PendingShare? by mutableStateOf(null)

    fun openSharedNotes(files: List<app.pokeplan.app.platform.NoteFile>) {
        incomingNotes = files
        open(Place.PLAN, false)
        planSection = app.pokeplan.ui.screens.PlanSection.NOTES
    }

    fun newNoteId(): String = kotlin.random.Random.nextLong().toULong().toString(16)

    /** A web address shared to Recipe (PokéLife): the Recipes tab of Belongings takes it, fetches it once and clears it (`MODULES/BASE.md` 4.4B). */
    var recipeLink: String? by mutableStateOf(null)

    var openPokemonId: String? by mutableStateOf(null)

    /** The tab showing now; MainShell keeps it in step so a jump can remember where it started. */
    var currentTab: Tab by mutableStateOf(Tab.HOME)

    /** A tab to show, set by a jump to a record and taken once by MainShell (REP-127). */
    var tabRequest: Tab? by mutableStateOf(null)

    /**
     * Where Back goes after a jump to a record in another place (REP-127): the first Back on the screen the jump landed on returns
     * there, once. Held in memory only; never saved. It lapses on any tab tap, any other navigation or when the player moves on in the module.
     */
    internal var recordReturn: RecordReturn? by mutableStateOf(null)

    /** Where the player is, in enough detail to tell "still on the screen the jump landed on" from "moved on". */
    internal fun landingKey() = "${navCode()}|${mintSection?.ordinal}|${healSection?.ordinal}|$linkPersonId"

    /** Runs [default] (a screen's own Back) unless a jump to a record is waiting to be undone and the player is still where it landed. */
    fun backOr(default: () -> Unit) {
        val r = recordReturn
        recordReturn = null
        if (r != null && r.landed == landingKey()) { tabRequest = r.tab; r.restore() } else default()
    }

    /** The tab a jump to a Pokémon started from: Back from that Pokémon returns there (null for a plain visit to the tab). */
    var pokemonReturnTab: Tab? by mutableStateOf(null)

    var openParty: Boolean by mutableStateOf(false)

    var module: Module? by mutableStateOf(null)

    private var planSectionState: PlanSection? by mutableStateOf(null)

    var planSection: PlanSection?
        get() = planSectionState
        set(value) { planSectionState = value; openTaskId = null }

    var openTaskId: String? by mutableStateOf(null)
        private set

    var openTaskReorder: Boolean = false
        private set

    fun startNewNote() {
        planSection = PlanSection.NOTES
        notesAt = app.pokeplan.ui.plan.notes.NotesAt.Editing(newNoteId())
    }

    fun openTask(id: String, reorder: Boolean = false) { openTaskId = id; openTaskReorder = reorder }

    fun closeTask() { openTaskId = null }

    var tasksView: app.pokeplan.ui.plan.TasksView by mutableStateOf(app.pokeplan.ui.plan.TasksView.TODAY)

    var eventsView: app.pokeplan.ui.plan.EventsView
        get() = data.settings.eventsView.let { name -> app.pokeplan.ui.plan.EventsView.entries.firstOrNull { it.name == name } } ?: app.pokeplan.ui.plan.EventsView.LIST
        set(value) { if (value != eventsView) store.changeSettings { it.copy(eventsView = value.name) } }

    var careSection: CareSection? by mutableStateOf(null)
    /** The CARE page open over Today or a section: Check in, Write, a day or the visitors. */
    var carePage: app.pokeplan.ui.care.CarePage? by mutableStateOf(null)

    var meRequest: String? by mutableStateOf(null)

    var onBreathing: ((Boolean) -> Unit)? = null

    var worldSection: WorldSection? by mutableStateOf(null)
    var worldSendPlace: String? by mutableStateOf(null)
    var worldSendFrom: WorldSection? by mutableStateOf(null)
    var worldRaidLayer: String? by mutableStateOf(null)
    var worldTownTitle: String? by mutableStateOf(null)

    /** Which half of World's Explore place is shown: the Atlas (false) or the Guild's requests (true). */
    var worldExploreGuild: Boolean by mutableStateOf(false)


    /** Which pursuit's teams the Expeditions place shows (WORLD 3.9): kept here so it survives a trip to another place and back. */
    var worldPursuit: app.pokeplan.world.Pursuit by mutableStateOf(app.pokeplan.world.Pursuit.EXPLORE)

    var worldLayer: app.pokeplan.world.WorldLayer by mutableStateOf(app.pokeplan.world.WorldLayer.RESCUE)

    var journalDraft: String by mutableStateOf("")

    var worldNow: Long by mutableStateOf(0L)

    var powerSaving: Boolean by mutableStateOf(false)

    var cutscene: Cutscene? by mutableStateOf(null)

    var momentsLeft: Set<app.pokeplan.world.WorldMoment> = emptySet()

    val playedHatches = mutableSetOf<String>()

    var celebratedAt: Long by mutableStateOf(0L)

    /** Home keeps its place when you go into a module and come back (owner, 4 December 2026): the scroll position and which headers are open. */
    /** Counts the times the app was opened from the launcher; each one plays the pixel circle that opens the app (owner, 5 December 2026). */
    var entrance: Int by mutableStateOf(0)

    val homeScroll = androidx.compose.foundation.ScrollState(0)
    val homeOpen = androidx.compose.runtime.mutableStateMapOf<String, Boolean>()

    var now: Long by mutableStateOf(store.nowMillis)
        private set

    fun tick() {
        store.tick()
        notes?.sync()
        // Only the modules that are open: a closed module's getter opens it right here on the main thread (its whole document, Keystore calls for sealed rows), or
        // waits for the open already running on another thread. A diagnostics report showed 1 to 8 s freezes from exactly that; a closed module reads what it missed when it opens.
        if (careHandle.ready) care.sync()
        if (healHandle.ready) heal.sync()
        if (mintHandle.ready) mint.sync()
        if (baseHandle.ready) base.sync()
        if (linkHandle.ready) { link.sync(); link.settleTeams() }
        now = store.nowMillis
        // A background write that kept failing (REP-135): say so once, in words that name no record.
        if (app.pokeplan.app.storage.StoreWrites.acknowledge()) say(SAVE_FAILED_LINE, FeedbackKind.ERROR)
    }

    fun tickClock() {
        now = store.nowMillis
    }

    fun open(place: Place, focusTab: Boolean) {
        recordReturn = null
        // A destination replaces the Pokégear when it is open, or the new screen would open behind it; only Gear asks for it.
        if (place != Place.GEAR) gearOpen = false
        when (place) {
            Place.PLAN -> { module = Module.PLAN; planSection = null }
            Place.PLANNER -> { module = Module.PLAN; planSection = null }
            Place.FOCUS -> { module = Module.PLAN; planSection = if (focusTab) PlanSection.FOCUS else null }
            Place.CARE -> { module = Module.CARE; careSection = null; carePage = null }
            Place.HEAL -> { module = Module.HEAL; healSection = null }
            // The entry's kind is a one-shot from a quick action; arriving from outside Mint starts a plain expense.
            Place.MINT -> { module = Module.MINT; mintSection = null; mintStartType = null; mintStartTo = null; mintStartAmount = null; mintFilterAccount = null; mintFilterQuery = null; mintFilterCategory = null; mintFilterRange = null }
            Place.BASE -> { module = Module.BASE; baseSection = null }
            Place.LINK -> { module = Module.LINK; linkSection = null; linkPersonId = null }
            Place.PARTY -> openParty = true
            Place.GEAR -> gearOpen = true
            Place.WORLD -> { module = Module.WORLD; worldSection = null }
            else -> {}
        }
    }

    init {
        store.observe { data = it }
        if (!lazyModules) {
            listOf<Any>(integrations, care, heal, mint, base, link)
            pruneDanglingLinks()
        }
    }

    // Links to an event or a person that is gone are dropped when the app opens, not while an Undo might still bring them back.
    // It needs LINK's people and the links, so it runs once both are open.
    private fun pruneDanglingLinks() {
        if (linksPruned || !linkHandle.ready || !integrationsHandle.ready || Module.LINK in lockedModules) return
        linksPruned = true
        // Only the modules that are open and unlocked right now are checked; a locked or still-opening one keeps its links (REP-121).
        integrations.prune(store.data.events.map { it.id }.toSet(), link.data.people.map { it.id }.toSet(), store.data.tasks.map { it.id }.toSet(), app.pokeplan.ui.integrations.linkDirectory(this).live())
    }

    /**
     * What Home needs, opened one after another in the background once the first frame is up. BASE comes first, and
     * only when PLAN holds a task a chore owns, because that task's state is read from BASE (PLAN 8.2).
     */
    suspend fun openForHome() {
        if (store.data.tasks.any { it.ownedElsewhere }) baseHandle.open()
        integrationsHandle.open(); careHandle.open(); healHandle.open(); linkHandle.open()
        pruneDanglingLinks()
    }

    /** Opens what a module's screens read, off the UI thread; nothing happens for PLAN, WORLD or a store that is open. */
    suspend fun openIntegrations() = integrationsHandle.open()

    suspend fun openModule(module: Module) {
        when (module) {
            Module.CARE -> careHandle.open()
            Module.HEAL -> healHandle.open()
            Module.MINT -> mintHandle.open()
            Module.BASE -> baseHandle.open()
            Module.LINK -> { integrationsHandle.open(); linkHandle.open(); pruneDanglingLinks() }
            else -> {}
        }
    }

    /** What another store in this process wrote is read again, for the modules that are open; a closed one reads it when it opens. */
    fun reloadOpenModules() {
        if (careHandle.ready) care.reload()
        if (healHandle.ready) heal.reload()
        if (mintHandle.ready) mint.reload()
        if (baseHandle.ready) base.reload()
        if (linkHandle.ready) link.reload()
        notes?.reload()
    }

    /** Opens every module, for the screens that read all of them (Settings, the backup and export lists). */
    suspend fun openAllModules() {
        listOf(Module.CARE, Module.HEAL, Module.BASE, Module.LINK, Module.MINT).forEach { openModule(it) }
    }
}

data class AppLaunch(val place: Place?, val pokemon: String? = null, val addTask: Boolean = false, val target: String? = null, val sharedText: String? = null, val startFocus: Boolean = false, val focusHandOff: String? = null, val fromLauncher: Boolean = false, val notes: List<app.pokeplan.app.platform.NoteFile> = emptyList(), val newNote: Boolean = false)

private const val UNDO_KEPT = 3

@Composable
fun App(
    storage: Storage,
    careStorage: Storage? = null,
    healStorage: Storage? = null,
    mintStorage: Storage? = null,
    baseStorage: Storage? = null,
    linkStorage: Storage? = null,
    integrationsStorage: Storage? = null,
    notesStorage: Storage? = MemoryStorage(),
    placesStorage: Storage? = MemoryStorage(),
    placeServices: app.pokeplan.app.platform.PlaceServices? = null,
    noteMedia: app.pokeplan.app.platform.NoteMedia? = null,
    recipePhotos: app.pokeplan.app.platform.RecipePhotos? = null,
    noteFiles: app.pokeplan.app.platform.NoteFiles? = null,
    startNotes: List<app.pokeplan.app.platform.NoteFile> = emptyList(),
    focusTab: Boolean = true,
    motion: MotionSource? = null,
    start: Place = Place.HOME,
    startPokemon: String? = null,
    startAddTask: Boolean = false,
    startNewNote: Boolean = false,
    startFromLauncher: Boolean = false,
    startSharedText: String? = null,
    startTarget: String? = null,
    startFocusNow: Boolean = false,
    launches: Flow<AppLaunch>? = null,
    externalChanges: Flow<Unit>? = null,
    cries: CryPlayer? = null,
    haptics: HapticPlayer? = null,
    files: FileSaver? = null,
    calendars: CalendarSource? = null,
    phone: PhoneState? = null,
    torch: Torch? = null,
    capabilities: app.pokeplan.app.platform.DeviceCapabilities = app.pokeplan.app.platform.NoCapabilities,
    sensors: app.pokeplan.app.platform.SensorFeed? = null,
    services: app.pokeplan.app.platform.GearServices = app.pokeplan.app.platform.GearServices(),
    camera: app.pokeplan.ui.gear.CameraHost? = null,
    backups: BackupAccess? = null,
    deviceGate: DeviceGate? = null,
    health: HealthSource? = null,
    textFiles: TextFileChooser? = null,
    huawei: HuaweiReader? = null,
    contacts: ContactSource? = null,
    images: ImageChooser? = null,
    galleryPhotos: PhotoBatchChooser? = null,
    filePhotos: PhotoBatchChooser? = null,
    imageViewer: ImageViewer? = null,
    appLauncher: AppLauncher? = null,
    updates: UpdateAccess? = null,
    launcher: app.pokeplan.ui.launcher.LauncherAccess? = null,
    capture: app.pokeplan.app.platform.MessageCapture? = null,
    onDataChanged: ((AppData) -> Unit)? = null,
    onCareChanged: ((CareData) -> Unit)? = null,
    onBreathing: ((Boolean) -> Unit)? = null,
    onHealChanged: ((HealData) -> Unit)? = null,
    onMintChanged: ((MintData) -> Unit)? = null,
    onBaseChanged: ((BaseData) -> Unit)? = null,
    onLinkChanged: ((LinkData) -> Unit)? = null,
    onDark: ((Boolean) -> Unit)? = null,
    asyncModel: Boolean = false,
    startupDispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Default,
    startupDark: Boolean? = null,
    lockedModules: Set<Module> = emptySet(),
    fixedClock: Clock? = null,
    utility: UtilityApp? = null,
    closeUtility: () -> Unit = {},
) {
    // Survives the process being killed: indexes of the module and section only, never text or records.
    var navSaved by rememberSaveable { mutableStateOf("") }
    fun buildModel(): AppModel {
        val clock = fixedClock ?: Clock { SystemClock.System.now().toEpochMilliseconds() }
        val store = GameStore(storage, clock)
        return AppModel(
            store, motion, cries, haptics, files, calendars, phone,
            careOpener = { CareStore(careStorage ?: MemoryStorage(), clock, store, weekStart = { store.data.settings.weekStart }) },
            healOpener = { HealStore(healStorage ?: MemoryStorage(), clock, store, weekStart = { store.data.settings.weekStart }) },
            mintOpener = { MintStore(mintStorage ?: MemoryStorage(), clock, store, weekStart = { store.data.settings.weekStart }) },
            baseOpener = { BaseStore(baseStorage ?: MemoryStorage(), clock, store) },
            linkOpener = { LinkStore(linkStorage ?: MemoryStorage(), clock, store) },
            torch = torch, capabilities = capabilities, sensors = sensors, services = services, camera = camera, backups = backups, gate = deviceGate,
            health = health, textFiles = textFiles, huawei = huawei, contacts = contacts, images = images, galleryPhotos = galleryPhotos,
            filePhotos = filePhotos, imageViewer = imageViewer, appLauncher = appLauncher, updates = updates, launcher = launcher, capture = capture,
            integrationsOpener = { app.pokeplan.app.integrations.IntegrationStore(integrationsStorage ?: MemoryStorage()) },
            lazyModules = asyncModel, lockedModules = lockedModules, moduleStorage = listOf(Module.CARE to careStorage, Module.HEAL to healStorage, Module.MINT to mintStorage, Module.LINK to linkStorage).mapNotNull { (m, s) -> s?.let { m to it } }.toMap(), noteFiles = noteFiles, noteMedia = noteMedia, recipePhotos = recipePhotos, notesStorage = notesStorage, placesStorage = placesStorage, placeServices = placeServices,
        )
    }
    fun AppModel.startHere() {
        openPokemonId = startPokemon
        addTaskRequested = startAddTask
        if (startNotes.isNotEmpty() || startSharedText != null) pendingShare = PendingShare(startSharedText, startNotes)
        if (startFromLauncher) entrance = 1
        open(start, focusTab)
        startTarget?.let { applyTargetNamed(it) }
        startFocusRequested = startFocusNow && data.onboarded
        if (startNewNote && data.onboarded) startNewNote()
        // After the app was killed in the background: back to the module and section it was on (indexes only), unless this start asked for somewhere.
        if (navSaved.isNotEmpty() && start == Place.HOME && startPokemon == null && !startAddTask && !startNewNote && startSharedText == null) restoreNav(navSaved)
    }
    // Opening the save and building the stores is a decode, a few unseals and the Dex tables: on Android the startup
    // screen stays up and keeps its pixels moving while `asyncModel` does that off the UI thread, instead of the first
    // real frame blocking the last drawn one. Every other entry point builds it here, as before.
    var built by remember { mutableStateOf<AppModel?>(null) }
    var settled by remember { mutableStateOf(startupEvolved) }
    var curtain by remember { mutableStateOf(asyncModel && !startupEvolved) }
    val model = if (asyncModel) {
        val ready = built
        if (ready == null) {
            LaunchedEffect(Unit) {
                val started = withContext(startupDispatcher) { warmStartup(); buildModel() }
                started.startHere()
                // The startup screen is drawn at least once before it hands over: the first frame callback runs before that
                // frame is drawn, so wait for a second one. A save that opens faster than the first frame would otherwise
                // swap the screen for the app before it was ever shown.
                androidx.compose.runtime.withFrameNanos { }
                androidx.compose.runtime.withFrameNanos { }
                built = started
            }
        }
        if (ready == null || !settled) {
            StartupLoading(
                darkTheme = startupDark ?: isSystemInDarkTheme(), evolve = ready != null,
                still = phone?.systemReduceMotion == true || ready?.data?.settings?.reduceMotion == true,
                onSettled = { settled = true },
            )
            return
        }
        ready
    } else remember { buildModel().also { it.startHere() } }
    // With the stores opening lazily, Home's modules open now in the background and a module's own stores open when its
    // screen is entered; every screen that reads one shows a loading state until it is open.
    LaunchedEffect(model) { if (asyncModel) model.openForHome() }
    LaunchedEffect(model, model.module) { model.module?.let { model.openModule(it) } }
    LaunchedEffect(model, model.store.streakDay, model.data, model.careData, model.healData, model.mintData, model.baseData, model.linkData) { model.settleMiniQuests() }
    LaunchedEffect(model) { androidx.compose.runtime.snapshotFlow { model.navCode() }.collect { navSaved = it } }
    // Android's "Remove animations" counts as Reduce motion; the in-app toggle can only add to it.
    var systemReduce by remember { mutableStateOf(phone?.systemReduceMotion == true) }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        systemReduce = phone?.systemReduceMotion == true
        AppFormats.fahrenheit = model.launcher?.prefs()?.fahrenheit == true
    }
    val reduceMotion = systemReduce || model.data.settings.reduceMotion || (model.data.settings.stillOnBatterySaver && model.powerSaving)
    // The date format and clock are applied before any screen reads them, and again whenever they change.
    remember(model.data.settings.dateFormat, model.data.settings.clock12Hour, model.data.settings.weekStart) { AppFormats.apply(model.data.settings) }
    val foreground = rememberInForeground()
    // The phone's power saver is read now and then, for the setting that stills animations while it is on.
    LaunchedEffect(model, foreground) {
        if (!foreground) return@LaunchedEffect
        while (true) { model.powerSaving = phone?.powerSaving == true; kotlinx.coroutines.delay(30_000) }
    }
    // The calendar sync (PLAN 8.1): when the app is in front, shortly after PLAN's events change, and every few minutes.
    val syncOn = model.integrationData.calendarSync.enabled
    LaunchedEffect(model, foreground, syncOn, model.data.events) {
        val sync = model.planSync
        if (!foreground || !syncOn || sync == null) return@LaunchedEffect
        kotlinx.coroutines.delay(4_000)
        app.pokeplan.ui.integrations.runCalendarSync(model, sync)
    }
    LaunchedEffect(model, foreground, syncOn) {
        val sync = model.planSync
        if (!foreground || !syncOn || sync == null) return@LaunchedEffect
        while (true) { kotlinx.coroutines.delay(5 * 60_000L); app.pokeplan.ui.integrations.runCalendarSync(model, sync) }
    }
    val store = model.store
    if (onDataChanged != null) DisposableEffect(store) {
        val stop = store.observe(onDataChanged)
        onDataChanged(store.data)
        onDispose(stop)
    }
    SideEffect { model.onBreathing = onBreathing }
    if (onCareChanged != null && model.careReady) DisposableEffect(model.care) {
        val stop = model.care.observe(onCareChanged)
        onCareChanged(model.care.data)
        onDispose(stop)
    }
    if (onHealChanged != null && model.healReady) DisposableEffect(model.heal) {
        val stop = model.heal.observe(onHealChanged)
        onHealChanged(model.heal.data)
        onDispose(stop)
    }
    if (onMintChanged != null && model.mintReady) DisposableEffect(model.mint) {
        val stop = model.mint.observe(onMintChanged)
        onMintChanged(model.mint.data)
        onDispose(stop)
    }
    if (onBaseChanged != null && model.baseReady) DisposableEffect(model.base) {
        val stop = model.base.observe(onBaseChanged)
        onBaseChanged(model.base.data)
        onDispose(stop)
    }
    if (onLinkChanged != null && model.linkReady) DisposableEffect(model.link) {
        val stop = model.link.observe(onLinkChanged)
        onLinkChanged(model.link.data)
        onDispose(stop)
    }
    if (externalChanges != null) LaunchedEffect(externalChanges) {
        externalChanges.collect {
            store.reload()
            model.reloadOpenModules()
        }
    }

    // Only while the app is in sight: a stopped Activity keeps its composition, and a 2 Hz tick would otherwise go on
    // waking the CPU (and settling events) with the screen off. Coming back to the front picks up where it left off.
    LaunchedEffect(foreground) {
        if (!foreground) return@LaunchedEffect
        store.refresh()
        store.safariSettleAway()
        while (true) {
            model.tick()
            delay(500)
        }
    }

    val dark = when (model.data.settings.theme) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    LaunchedEffect(dark) { onDark?.invoke(dark) }
    // Home asks for the newest build each time it opens (HomeScreen), so a newer build raises its notification (once per version) without a visit to Me.
    PixelTheme(dark) {
        Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
            val clock = store.now
            val backdrop = rememberGraphicsLayer()
            Box(Modifier.fillMaxSize().recordedIn(backdrop)) { AppBackdrop(model.data.settings.appBackground, clock.hour, clock.minute, dark) }
            CompositionLocalProvider(LocalPageBackdrop provides backdrop, LocalReduceMotion provides reduceMotion, app.pokeplan.ui.theme.LocalPlainText provides model.data.settings.plainLongText) {
                if (!model.data.onboarded && utility == null) {
                    PixelBackground("bw12", Modifier.fillMaxSize()) { Box(Modifier.fillMaxSize().safeDrawingPadding()) { OnboardingScreen(store) } }
                } else {
                    CompositionLocalProvider(app.pokeplan.ui.plan.LocalTaskLists provides model.data.lists, app.pokeplan.ui.screens.LocalBuddy provides model.data.player.buddy, LocalUiSound provides model::tap, LocalUiHaptic provides model::haptic, app.pokeplan.ui.link.LocalPhotoBytes provides model::linkPhotoBytes) {
                        if (utility == null) MainShell(model, focusTab, start, launches)
                        else UtilityScreen(model, utility, closeUtility)
                    }
                }
            }
            if (curtain) StartupCurtain(startupDark ?: dark) { curtain = false }
        }
    }
}

internal fun hidesBar(model: AppModel, tab: Tab): Boolean =
    model.playing || (tab == Tab.MODULES && model.module == app.pokeplan.ui.screens.Module.WORLD && model.worldSection?.isRegionGame == true)

const val OPEN_BACKUPS = "BACKUPS"

private fun AppModel.applyTargetNamed(name: String) {
    if (name == OPEN_BACKUPS) meRequest = name
    app.pokeplan.ui.launcher.PanelTarget.of(name)?.let { app.pokeplan.ui.launcher.applyPanelTarget(this, it) }
}

private const val ENTRANCE_MS = 220
private val EXPANDED_WIDTH = 840.dp
internal val CONTENT_MAX_WIDTH = 640.dp

@Composable
internal fun MainShell(model: AppModel, focusTab: Boolean, start: Place, launches: Flow<AppLaunch>?) {
    var selected by rememberSaveable { mutableStateOf(start.tab.name) }
    val tab = Tab.entries.firstOrNull { it.name == selected } ?: Tab.HOME
    // A second tap on the tab already open returns it to its first screen, the way a bottom tab usually does.
    var collectionTaps by rememberSaveable { mutableStateOf(0) }
    var meTaps by rememberSaveable { mutableStateOf(0) }
    SideEffect { model.currentTab = tab; if (tab != Tab.ME) app.pokeplan.app.diag.Diagnostics.screen(tab.label) }
    LaunchedEffect(model.tabRequest) { model.tabRequest?.let { selected = it.name; model.tabRequest = null } }
    val onTab = { t: Tab ->
        model.recordReturn = null; model.openRequest = null
        if (t == tab) {
            when (t) {
                Tab.MODULES -> model.module = null
                Tab.COLLECTION -> { model.pokemonReturnTab = null; collectionTaps++ }
                Tab.ME -> meTaps++
                Tab.HOME -> {}
            }
        } else if (t == Tab.COLLECTION) model.pokemonReturnTab = null
        selected = t.name
    }
    // System Back from a tab's first screen goes Home before it leaves the app; anything open inside the tab has its own handler and closes first (DESIGN_SYSTEM 6.7).
    BackHandler(enabled = tab != Tab.HOME) { onTab(Tab.HOME) }
    val go = { to: Place ->
        model.open(to, focusTab)
        selected = to.tab.name
    }
    LaunchedEffect(launches) {
        launches?.collect { launch ->
            model.openPokemonId = launch.pokemon
            model.addTaskRequested = launch.addTask
            if (launch.sharedText != null || launch.notes.isNotEmpty()) model.pendingShare = PendingShare(launch.sharedText, launch.notes)
            if (launch.fromLauncher) model.entrance++
            launch.place?.let(go)
            if (launch.newNote) model.startNewNote()
            launch.target?.let { model.applyTargetNamed(it) }
            if (launch.startFocus) model.startFocusRequested = true
            // Focus as Forest (PLAN 6.3A): only an app on the player's own allowed list can be handed off to.
            launch.focusHandOff?.takeIf { it in model.data.settings.focusAllowedApps }?.let { pkg ->
                if (model.appLauncher?.open(pkg) == true) model.store.focusEvent(app.pokeplan.plan.FocusEvent.HandedOff)
            }
        }
    }

    // Waits for the app to be in front: a routine that fires behind the lock screen starts nothing until it is seen.
    androidx.lifecycle.compose.LifecycleResumeEffect(model.startFocusRequested) {
        model.startRequestedFocus()
        onPauseOrDispose {}
    }

    if (focusTab) FocusWatch(model)
    app.pokeplan.ui.plan.AiChangesSheet(model)

    // Opened from the launcher: the app comes in as a growing pixel circle (still under Reduce motion).
    val reduceMotion = LocalReduceMotion.current
    val reveal = remember { androidx.compose.animation.core.Animatable(if (model.entrance > 0 && !reduceMotion) 0f else 1f) }
    LaunchedEffect(model.entrance) {
        if (model.entrance == 0 || reduceMotion) { reveal.snapTo(1f); return@LaunchedEffect }
        reveal.snapTo(0f)
        reveal.animateTo(1f, androidx.compose.animation.core.tween(ENTRANCE_MS, easing = Ease.Glide))
    }
    BoxWithConstraints(Modifier.fillMaxSize().imePadding().pixelDissolve({ reveal.value }, PixelMotion.CIRCLE)) {
        val rail = maxWidth >= EXPANDED_WIDTH
        val chrome = remember { androidx.compose.runtime.mutableStateOf(Pixel.Chrome) }
        val overChrome = remember { androidx.compose.runtime.mutableStateOf(Pixel.Chrome) }
        val over = model.quickFillOpen || model.pendingShare != null || model.gearOpen
        val barColor by androidx.compose.animation.animateColorAsState(
            if (over) overChrome.value else chrome.value,
            if (reduceMotion) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(PixelGlide.PAGE_MS),
        )
        val share = remember { arrayOfNulls<PendingShare>(1) }
        model.pendingShare?.let { share[0] = it }
        val overlayPx = remember { androidx.compose.runtime.mutableIntStateOf(0) }
        val overlayInset = with(LocalDensity.current) { overlayPx.intValue.toDp() }
        val page: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier) {
                Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(if (over) barColor else chrome.value))
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = CONTENT_MAX_WIDTH).fillMaxSize()) {
                        androidx.compose.runtime.CompositionLocalProvider(LocalRecordBack provides { d -> model.backOr(d) }, LocalOverlayInset provides overlayInset) {
                        ScreenSwitch(tab) { page ->
                            when (page) {
                                Tab.HOME -> HomeScreen(model, { id -> model.openPokemonId = id; model.pokemonReturnTab = Tab.HOME; go(Place.COLLECTION) }, go)
                                Tab.MODULES -> ModulesScreen(model, focusTab) { id -> model.openPokemonId = id; model.pokemonReturnTab = Tab.MODULES; go(Place.COLLECTION) }
                                Tab.COLLECTION -> CollectionScreen(model, resetSignal = collectionTaps, onReturnToTab = { selected = it.name })
                                Tab.ME -> MeScreen(model, resetSignal = meTaps)
                            }
                        }
                        }
                        androidx.compose.foundation.layout.Column(Modifier.align(Alignment.BottomCenter).onSizeChanged { overlayPx.intValue = it.height }) {
                            app.pokeplan.ui.screens.RewardToasts(model)
                            FeedbackHost(model)
                            UndoBar(model)
                        }
                        PageOver(model.quickFillOpen, overChrome) {
                            app.pokeplan.ui.screens.QuickFillScreen(model, model.quickFillModule) { model.quickFillOpen = false }
                        }
                        PageOver(model.pendingShare != null, overChrome) {
                            BackHandler { model.pendingShare = null }
                            share[0]?.let { ShareScreen(model, it) }
                        }
                        PageOver(model.gearOpen, overChrome) {
                            androidx.compose.runtime.CompositionLocalProvider(app.pokeplan.ui.theme.LocalFrameTone provides app.pokeplan.ui.theme.frameToneOf(app.pokeplan.ui.theme.ModuleAccent.GEAR.accent)) {
                                app.pokeplan.ui.gear.GearScreen(model) { model.gearOpen = false }
                            }
                        }
                    }
                }
            }
        }
        val density = LocalDensity.current
        val navDensity = Density(density.density, density.fontScale.coerceAtMost(1.25f))
        CompositionLocalProvider(app.pokeplan.ui.theme.LocalChromeColor provides chrome) {
        if (rail) Row(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalDensity provides navDensity) {
                Column(
                    Modifier.width(96.dp).fillMaxHeight().background(barColor)
                        .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars)).padding(horizontal = Spacing.S, vertical = Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    Tab.entries.forEach { t -> NavButton(t.label, t.icon, selected = t == tab, onClick = { onTab(t) }, modifier = Modifier.fillMaxWidth()) }
                }
            }
            page(Modifier.weight(1f).fillMaxHeight())
        } else Column(Modifier.fillMaxSize()) {
            page(Modifier.weight(1f).fillMaxWidth())
            if (hidesBar(model, tab)) Spacer(Modifier.fillMaxWidth().background(barColor).windowInsetsBottomHeight(WindowInsets.navigationBars))
            else Column(Modifier.fillMaxWidth().background(barColor)) {
                CompositionLocalProvider(LocalDensity provides navDensity) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = Spacing.S, vertical = Spacing.S),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.XS),
                    ) {
                        Tab.entries.forEach { t ->
                            NavButton(t.label, t.icon, selected = t == tab, onClick = { onTab(t) }, modifier = Modifier.weight(1f))
                        }
                    }
                }
                Spacer(Modifier.fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
        }
        PageOver(tab == Tab.MODULES && model.notesOpen) { app.pokeplan.ui.plan.notes.NotesFullScreen(model) }
    }
    app.pokeplan.ui.pokemon.EncounterPopupHost(model)
    CutsceneHost(model)
    app.pokeplan.ui.media.PhotoViewerHost(model)
}
