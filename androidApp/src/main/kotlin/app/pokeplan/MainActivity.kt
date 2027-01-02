package app.pokeplan

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import app.pokeplan.app.AppData
import app.pokeplan.app.Settings
import app.pokeplan.app.care.CareReminders
import app.pokeplan.app.heal.HealReminders
import app.pokeplan.heal.HealData
import app.pokeplan.mint.MintData
import app.pokeplan.app.base.BaseReminders
import app.pokeplan.app.mint.MintReminders
import app.pokeplan.base.BaseData
import app.pokeplan.link.LinkData
import app.pokeplan.app.link.LinkReminders
import app.pokeplan.app.upcomingReminders
import app.pokeplan.app.world.worldSettle
import app.pokeplan.app.storage.StoreWrites
import app.pokeplan.care.CareData
import app.pokeplan.core.pokemon.ItemCategory
import app.pokeplan.core.pokemon.Items
import app.pokeplan.ui.App
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.AppLaunch
import app.pokeplan.ui.Place
import app.pokeplan.ui.screens.HeldReason
import app.pokeplan.ui.screens.HeldUpdate
import app.pokeplan.ui.screens.RecoveryChoice
import app.pokeplan.ui.screens.StartupLoading
import app.pokeplan.ui.screens.UpdateHeld
import app.pokeplan.reminders.AppAlerts
import app.pokeplan.reminders.SharedReminders
import app.pokeplan.reminders.TASK_REMINDERS_PREFS
import app.pokeplan.widgets.announceBuddyEvent
import app.pokeplan.widgets.updateWidgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import app.pokeplan.health.AndroidHealthConnect
import app.pokeplan.platform.AccelerometerMotion
import app.pokeplan.platform.AndroidCalendars
import app.pokeplan.platform.AndroidCapabilities
import app.pokeplan.platform.AndroidContacts
import app.pokeplan.platform.AndroidCryPlayer
import app.pokeplan.platform.AndroidDeviceGate
import app.pokeplan.platform.AndroidFileSaver
import app.pokeplan.platform.AndroidHaptics
import app.pokeplan.platform.AndroidPhoneState
import app.pokeplan.platform.AndroidSensorFeed
import app.pokeplan.platform.AndroidImagePicker
import app.pokeplan.platform.AndroidTextFiles
import app.pokeplan.platform.AndroidTorch
import app.pokeplan.platform.androidGearServices

open class MainActivity : ComponentActivity() {

    protected open val utility: app.pokeplan.ui.UtilityApp? = null

    private val resumes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private val launches = MutableSharedFlow<AppLaunch>(extraBufferCapacity = 1)
    private var created = false

    private var widgetSignature: Int? = null
    private var widgetRefresh: Job? = null

    /** A change since the widgets were last brought up to date; what makes the update on leaving the app worth doing. */
    private var widgetsDirty = false
    private var reminderSignature: Int? = null
    private var reminderRefresh: Job? = null
    private var appData: AppData? = null
    private var deviceGate: AndroidDeviceGate? = null
    private var careData: CareData? = null
    private var routineSignature: Int? = null
    private var careWidgetSignature: Int? = null
    private var routineRefresh: Job? = null

    private val torch by lazy { AndroidTorch(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Phones stay portrait; tablets and foldables (smallest width 600 dp or more) rotate freely.
        requestedOrientation = if (resources.configuration.smallestScreenWidthDp < 600) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        app.pokeplan.platform.deleteOneDriveSignIn(this)
        app.pokeplan.platform.deleteAiReaderKey(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        window.isNavigationBarContrastEnforced = false
        val motion = AccelerometerMotion(this)
        val calendars = AndroidCalendars(this)
        val contacts = AndroidContacts(this)
        val capture = app.pokeplan.capture.AndroidMessageCapture(this)
        val gearServices = androidGearServices(this)
        val cameraHost = app.pokeplan.platform.AndroidCameraHost(this)
        val sensors = AndroidSensorFeed(this)
        val backups = AndroidBackups(this)
        val gate = AndroidDeviceGate(this).also { deviceGate = it }
        val health = AndroidHealthConnect(this)
        val textFiles = AndroidTextFiles(this)
        val noteFiles = app.pokeplan.platform.AndroidNoteFiles(this)
        val noteMedia = app.pokeplan.platform.AndroidNoteMedia(this)
        val recipePhotos = app.pokeplan.platform.AndroidRecipePhotos(this)
        val placeServices = app.pokeplan.platform.AndroidPlaceServices(this)
        val images = AndroidImagePicker(this)
        val galleryPhotos = app.pokeplan.platform.AndroidGalleryPhotos(this)
        val filePhotos = app.pokeplan.platform.AndroidFilePhotos(this)
        val updates = app.pokeplan.platform.AndroidUpdates(this)
        val first = launchFrom(intent).let { if (savedInstanceState == null) it else it.copy(notes = emptyList(), target = null, startFocus = false) }
        val place = first.place ?: Place.HOME
        // The palette the app closed in (Settings → Look can differ from the phone's), read here so the window and the
        // startup screens show it from the first frame; until one was ever stored the phone's own setting applies.
        val startupDark = rememberedDark()
        val phoneDark = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        if (startupDark != null) window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(if (startupDark) PAPER_DARK else PAPER_LIGHT))
        setContent {
            var ready by remember { mutableStateOf(false) }
            var recovery by remember { mutableStateOf(false) }
            var held by remember { mutableStateOf<HeldUpdate?>(null) }
            // Opening the database (integrity check, migrations, Keystore keys) is IO and CPU; do it off the main thread
            // while a small branded screen is shown, instead of blocking the first frame of the app.
            var locked by remember { mutableStateOf<Set<app.pokeplan.ui.screens.Module>>(emptySet()) }
            LaunchedEffect(Unit) {
                val app = applicationContext
                val pending = withContext(Dispatchers.IO) {
                    LiveStore.retryHeldUpgrade()
                    val needsChoice = LiveStore.recoveryPending(app)
                    held = LiveStore.heldUpgrade(app)?.let { HeldUpdate(HeldReason.valueOf(it.why.name), it.missingBytes, it.backupMillis) }
                    if (held != null) AppFormats.apply(Settings(clock12Hour = !android.text.format.DateFormat.is24HourFormat(app)))
                    if (!needsChoice && held == null) {
                        LiveStore.get(app)
                        locked = lockedModules(app)
                        // The daily copy is WorkManager's job now; ask for a due one at every start (KEEP: at most one is queued).
                        runCatching { BackupWorker.runSoon(app); OffPhone.watchAge(app) }
                    }
                    needsChoice
                }
                recovery = pending
                ready = true
            }
            when {
                !ready -> StartupLoading(darkTheme = startupDark ?: phoneDark)
                recovery -> RecoveryChoice(
                    olderFromMillis = LiveStore.olderFilesMillis(this@MainActivity),
                    onRetry = { LiveStore.retry(); recreate() },
                    onOlder = { LiveStore.resolveRecovery(this@MainActivity, useOlder = true); recreate() },
                    onFresh = { LiveStore.resolveRecovery(this@MainActivity, useOlder = false); recreate() },
                )
                held != null -> UpdateHeld(
                    held!!, System.currentTimeMillis(),
                    onRetry = { LiveStore.retry(); recreate() },
                    onWithoutCopy = { LiveStore.resolveUpgrade(this@MainActivity, LiveStore.UpgradeChoice.WITHOUT_COPY); recreate() },
                    onBackup = { LiveStore.resolveUpgrade(this@MainActivity, LiveStore.UpgradeChoice.LAST_BACKUP); recreate() },
                    darkTheme = startupDark ?: phoneDark,
                )
                else -> {
                    // Opened once: asking the LiveStore for each document on every recomposition would be a handful of
                    // meta queries and wrappers each time the theme or a dialog changes.
                    val storage = remember { saveStorage(this@MainActivity) }
                    val care = remember { careStorage(this@MainActivity) }
                    val heal = remember { healStorage(this@MainActivity) }
                    val mint = remember { mintStorage(this@MainActivity) }
                    val base = remember { baseStorage(this@MainActivity) }
                    val link = remember { linkStorage(this@MainActivity) }
                    val integrations = remember { integrationsStorage(this@MainActivity) }
                    val notes = remember { notesStorage(this@MainActivity) }
                    val places = remember { placesStorage(this@MainActivity) }
                    CompositionLocalProvider(app.pokeplan.ui.base.LocalShareText provides ::shareText) {
                        App(
                            storage, careStorage = care, healStorage = heal, mintStorage = mint, baseStorage = base, linkStorage = link, integrationsStorage = integrations, notesStorage = notes, noteFiles = noteFiles, noteMedia = noteMedia, recipePhotos = recipePhotos, placesStorage = places, placeServices = placeServices, startNotes = first.notes, focusTab = true, motion = motion, start = place, startPokemon = first.pokemon, startAddTask = first.addTask, startNewNote = first.newNote, startFromLauncher = first.fromLauncher, startSharedText = first.sharedText, startTarget = first.target, startFocusNow = first.startFocus, launches = launches, externalChanges = resumes,
                            cries = AndroidCryPlayer(this@MainActivity), haptics = AndroidHaptics(this@MainActivity), files = AndroidFileSaver(this@MainActivity), calendars = calendars, phone = AndroidPhoneState(this@MainActivity), torch = torch, capabilities = AndroidCapabilities(this@MainActivity), sensors = sensors, services = gearServices, camera = cameraHost, backups = backups, deviceGate = gate, health = health, textFiles = textFiles, images = images, galleryPhotos = galleryPhotos, filePhotos = filePhotos, imageViewer = app.pokeplan.platform.AndroidImageViewer(this@MainActivity), appLauncher = app.pokeplan.platform.AndroidAppLauncher(this@MainActivity), updates = updates, launcher = app.pokeplan.launcher.AndroidLauncherAccess(this@MainActivity), capture = capture, huawei = app.pokeplan.huawei.AndroidHuaweiReader(this@MainActivity), contacts = contacts, onDataChanged = ::keepWidgetsCurrent, onCareChanged = ::careChanged, onBreathing = ::holdForBreathing, onHealChanged = ::healChanged, onMintChanged = ::mintChanged, onBaseChanged = ::homeChanged, onLinkChanged = ::linkChanged, onDark = ::matchSystemBars, asyncModel = true, startupDark = startupDark, lockedModules = locked, utility = utility, closeUtility = ::finish,
                        )
                    }
                }
            }
        }
    }

    private fun shareText(text: String) {
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
    }

    private fun rememberedDark(): Boolean? =
        runCatching { getSharedPreferences(STARTUP_PREFS, MODE_PRIVATE).takeIf { it.contains(KEY_DARK) }?.getBoolean(KEY_DARK, false) }.getOrNull()

    private fun matchSystemBars(dark: Boolean) {
        runCatching { getSharedPreferences(STARTUP_PREFS, MODE_PRIVATE).edit().putBoolean(KEY_DARK, dark).apply() }
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(if (dark) PAPER_DARK else PAPER_LIGHT))
        val controller = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightNavigationBars = !dark
        controller.isAppearanceLightStatusBars = !dark
    }

    private var focusSignature: Int? = null

    /** Focus as Forest (PLAN 6.3A): the ongoing notification follows the session, and only changes when the session does. */
    private fun keepFocusNotification(data: AppData) {
        val f = data.focus
        val signature = listOf(f?.id, f?.phase, f?.pausedMillis, data.settings.focusAllowedApps).hashCode()
        if (signature == focusSignature) return
        focusSignature = signature
        runCatching { app.pokeplan.reminders.FocusService.sync(applicationContext, data, System.currentTimeMillis()) }
    }

    private fun keepWidgetsCurrent(data: AppData) {
        focusRunning = data.focus != null
        keepScreenOn(focusRunning || breathing)
        keepFocusNotification(data)
        // Any change to the save (World's timers, a task, the buddy) may show on a widget, whether or not it moved the signature below.
        if (appData != null && data !== appData) widgetsDirty = true
        appData = data
        keepRoutineRemindersCurrent()
        // The reminder plan and the widget signature scan tasks and inventory: computed off the main thread from the
        // (immutable) snapshot, then applied here; a newer change supersedes one still being computed.
        dataWork?.cancel()
        dataWork = lifecycleScope.launch {
            val computed = withContext(Dispatchers.Default) { computeDataPlan(data) }
            keepRemindersCurrent(computed)
            keepWidgetSignature(computed.widgetSignature)
        }
    }

    private var dataWork: Job? = null
    private var careWork: Job? = null

    private class DataPlan(val ask: Boolean, val reminderSignature: Int, val alerts: AppAlerts.Plan, val widgetSignature: Int)

    private fun computeDataPlan(data: AppData): DataPlan {
        val now = System.currentTimeMillis()
        val zone = TimeZone.currentSystemDefault()
        val upcoming = data.upcomingReminders(now, zone)
        val alerts = AppAlerts.plan(data, now, zone)
        val ask = upcoming.isNotEmpty() || alerts.sessionId != null || alerts.timer != null || data.activeDays.isNotEmpty()
        val s = data.settings
        val nudges = listOf(s.streakReminder, s.streakReminderHour, s.weeklyRecap, s.quietHours)
        val reminderSignature = listOf(upcoming.map { it.taskId to it.atMillis }, alerts, nudges, data.events).hashCode()
        val buddy = data.player.buddy
        val widgetSignature = listOf(
            buddy?.id, buddy?.form?.id, buddy?.isShiny, buddy?.nickname, buddy?.level, buddy?.candyProgress,
            data.focus != null, data.settings.reduceMotion, data.settings.effectsVolume,
            data.tasks.count { it.isOpen }, data.pending.size,
            data.player.inventory.counts.any { (id, n) -> n > 0 && Items.category(id) == ItemCategory.BERRY },
        ).hashCode()
        return DataPlan(ask, reminderSignature, alerts, widgetSignature)
    }

    private fun keepWidgetSignature(signature: Int) {
        if (widgetSignature == null) {
            widgetSignature = signature
            return
        }
        if (signature == widgetSignature) return
        widgetSignature = signature
        widgetsDirty = true
        widgetRefresh?.cancel()
        widgetRefresh = lifecycleScope.launch {
            delay(800)
            withContext(Dispatchers.IO) { StoreWrites.flush(); updateWidgets(applicationContext) }
            widgetsDirty = false
        }
    }

    private fun keepRemindersCurrent(computed: DataPlan) {
        val alerts = computed.alerts
        if (computed.ask) askForNotifications()
        val signature = computed.reminderSignature
        if (signature == reminderSignature) return
        reminderSignature = signature
        reminderRefresh?.cancel()
        reminderRefresh = lifecycleScope.launch {
            delay(800)
            withContext(Dispatchers.IO) {
                StoreWrites.flush()
                SharedReminders.reschedule(applicationContext)
                AppAlerts.schedule(applicationContext, alerts)
            }
        }
    }

    private fun careChanged(data: CareData) {
        careData = data
        keepRoutineRemindersCurrent()
        careWork?.cancel()
        careWork = lifecycleScope.launch {
            val signature = withContext(Dispatchers.Default) {
                listOf(data.routines.map { listOf(it.id, it.title, it.icon, it.time, it.days, it.archived, it.completions.maxOrNull()) }, data.diary.maxOfOrNull { it.day }).hashCode()
            }
            if (careWidgetSignature == null) {
                careWidgetSignature = signature
                return@launch
            }
            if (signature == careWidgetSignature) return@launch
            careWidgetSignature = signature
            widgetsDirty = true
            widgetRefresh?.cancel()
            widgetRefresh = lifecycleScope.launch {
                delay(800)
                withContext(Dispatchers.IO) { StoreWrites.flush(); updateWidgets(applicationContext) }
                widgetsDirty = false
            }
        }
    }

    private var healSignature: Int? = null
    private var healRefresh: Job? = null

    private fun healChanged(data: HealData) {
        val app = appData ?: return
        val upcoming = HealReminders.upcoming(data, app, System.currentTimeMillis(), TimeZone.currentSystemDefault())
        if (upcoming.isNotEmpty()) askForNotifications()
        val signature = upcoming.map { it.ref to it.atMillis }.hashCode()
        if (healSignature == null) { healSignature = signature; if (upcoming.isEmpty()) return }
        else if (signature == healSignature) return
        healSignature = signature
        healRefresh?.cancel()
        healRefresh = lifecycleScope.launch {
            delay(800)
            withContext(Dispatchers.IO) { SharedReminders.reschedule(applicationContext) }
        }
    }

    private var mintSignature: Int? = null
    private var lastMint: MintData? = null
    private var mintRefresh: Job? = null

    private fun mintChanged(data: MintData) {
        // The Mint widgets show balances and bills that are not part of the main signature.
        if (lastMint != null && data !== lastMint) widgetsDirty = true
        lastMint = data
        val app = appData ?: return
        val upcoming = MintReminders.upcoming(data, app, System.currentTimeMillis(), TimeZone.currentSystemDefault())
        if (upcoming.isNotEmpty()) askForNotifications()
        val signature = upcoming.map { it.billId to it.atMillis }.hashCode()
        if (mintSignature == null) { mintSignature = signature; if (upcoming.isEmpty()) return }
        else if (signature == mintSignature) return
        mintSignature = signature
        mintRefresh?.cancel()
        mintRefresh = lifecycleScope.launch {
            delay(800)
            withContext(Dispatchers.IO) { SharedReminders.reschedule(applicationContext) }
        }
    }

    private var homeSignature: Int? = null
    private var homeRefresh: Job? = null

    private fun homeChanged(data: BaseData) {
        val app = appData ?: return
        val upcoming = BaseReminders.upcoming(data, app, System.currentTimeMillis(), TimeZone.currentSystemDefault())
        if (upcoming.isNotEmpty()) askForNotifications()
        val signature = upcoming.map { Triple(it.recordId, it.kind, it.atMillis) }.hashCode()
        if (homeSignature == null) { homeSignature = signature; if (upcoming.isEmpty()) return }
        else if (signature == homeSignature) return
        homeSignature = signature
        homeRefresh?.cancel()
        homeRefresh = lifecycleScope.launch {
            delay(800)
            withContext(Dispatchers.IO) { SharedReminders.reschedule(applicationContext) }
        }
    }

    private var linkSignature: Int? = null
    private var linkRefresh: Job? = null

    private fun linkChanged(data: LinkData) {
        val app = appData ?: return
        val upcoming = LinkReminders.upcoming(data, app, System.currentTimeMillis(), TimeZone.currentSystemDefault())
        if (upcoming.isNotEmpty() || (data.settings.reminders && (data.dates.any { it.remindDays != null } || data.followUps.any { it.remind }))) askForNotifications()
        val signature = upcoming.map { Triple(it.recordId, it.kind, it.atMillis) }.hashCode()
        if (linkSignature == null) { linkSignature = signature; if (upcoming.isEmpty()) return }
        else if (signature == linkSignature) return
        linkSignature = signature
        linkRefresh?.cancel()
        linkRefresh = lifecycleScope.launch {
            delay(800)
            withContext(Dispatchers.IO) { SharedReminders.reschedule(applicationContext) }
        }
    }

    private fun keepRoutineRemindersCurrent() {
        val app = appData ?: return
        val care = careData ?: return
        val upcoming = CareReminders.upcoming(care, app, System.currentTimeMillis(), TimeZone.currentSystemDefault())
        if (upcoming.isNotEmpty()) askForNotifications()
        val signature = upcoming.map { it.routineId to it.atMillis }.hashCode()
        if (signature == routineSignature) return
        routineSignature = signature
        routineRefresh?.cancel()
        routineRefresh = lifecycleScope.launch {
            delay(800)
            withContext(Dispatchers.IO) { SharedReminders.reschedule(applicationContext) }
        }
    }

    private fun askForNotifications() {
        if (Build.VERSION.SDK_INT < 33) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        val prefs = getSharedPreferences(TASK_REMINDERS_PREFS, MODE_PRIVATE)
        if (prefs.getBoolean("asked", false)) return
        prefs.edit().putBoolean("asked", true).apply()
        runOnUiThread { requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1) }
    }

    private var focusRunning = false
    private var breathing = false

    private fun holdForBreathing(on: Boolean) {
        breathing = on
        keepScreenOn(focusRunning || breathing)
    }

    private fun keepScreenOn(on: Boolean) = runOnUiThread {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun launchFrom(intent: Intent?): AppLaunch {
        if (utility != null) return AppLaunch(place = null)
        // Shared to "Note (PokéLife)": the file or text is imported as a note (PLAN.md 9A).
        // Anything shared to PokéLife goes to the one Add screen, which saves nothing until the player says where.
        val send = intent?.takeIf { it.action == Intent.ACTION_SEND }
        if (send?.hasExtra(Intent.EXTRA_STREAM) == true) {
            val (files, problem) = app.pokeplan.platform.AndroidNoteFiles.shared(applicationContext, send)
            problem?.let { android.widget.Toast.makeText(this, it, android.widget.Toast.LENGTH_LONG).show() }
            return AppLaunch(place = null, notes = files)
        }
        val shared = send?.let { it.getStringExtra(Intent.EXTRA_TEXT) ?: it.getStringExtra(Intent.EXTRA_SUBJECT) }?.takeIf { it.isNotBlank() }
        return AppLaunch(
            place = intent?.getStringExtra(EXTRA_TAB)?.let { name -> Place.entries.firstOrNull { it.name == name } },
            pokemon = intent?.getStringExtra(EXTRA_POKEMON),
            addTask = intent?.extras?.get(EXTRA_ADD_TASK)?.toString() == "true",
            newNote = intent?.extras?.get(EXTRA_NEW_NOTE)?.toString() == "true",
            target = intent?.getStringExtra(EXTRA_PANEL_TARGET),
            sharedText = shared,
            startFocus = takeStartFocus(intent),
            focusHandOff = intent?.getStringExtra(EXTRA_FOCUS_HAND_OFF),
            fromLauncher = intent?.getBooleanExtra(EXTRA_FROM_LAUNCHER, false) == true,
        )
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launches.tryEmit(launchFrom(intent))
    }

    override fun onResume() {
        super.onResume()
        val huawei = app.pokeplan.huawei.AndroidHuaweiReader(this)
        lifecycleScope.launch(Dispatchers.IO) { runCatching { huawei.sync() } }
        val first = !created
        created = true
        lifecycleScope.launch {
            // Expeditions settle from elapsed time. Coming back to the foreground is one of the two moments worth
            // settling at (the other is the floor alarm), and it replaces the timer the World screen used to run:
            // read and settle off the main thread, then let the open screen reload the settled save.
            withContext(Dispatchers.IO) { runCatching { widgetStore(applicationContext).worldSettle() } }
            if (!first) resumes.tryEmit(Unit)
        }
    }

    override fun onStop() {
        torch.release()
        deviceGate?.left()
        super.onStop()
        // Leaving the screen: let the last taps reach the disk before the system may freeze or end the process.
        // The thread starts before onStop returns, so the flush is under way even if the process is ended right after.
        Thread({ StoreWrites.flush(1_000) }, "store-flush").start()
        val dirty = widgetsDirty
        lifecycleScope.launch {
            announceBuddyEvent(applicationContext, updateWhenQuiet = dirty)
            if (dirty) widgetsDirty = false
        }
    }

    companion object {
        const val EXTRA_TAB = "app.pokeplan.TAB"
        const val EXTRA_POKEMON = "app.pokeplan.POKEMON"
        const val EXTRA_ADD_TASK = "app.pokeplan.ADD_TASK"
        const val EXTRA_NEW_NOTE = "app.pokeplan.NEW_NOTE"
        const val EXTRA_PANEL_TARGET = "app.pokeplan.PANEL_TARGET"
        const val EXTRA_FOCUS_HAND_OFF = "app.pokeplan.FOCUS_HAND_OFF"
        const val EXTRA_FROM_LAUNCHER = "app.pokeplan.FROM_LAUNCHER"
        const val EXTRA_START_FOCUS = "app.pokeplan.START_FOCUS"
        private const val STARTUP_PREFS = "startup"
        private const val KEY_DARK = "dark"
        /** `Pixel.Paper` in each palette: the colour the window shows behind the first frame. */
        private const val PAPER_LIGHT = 0xFFF7F5F0.toInt()
        private const val PAPER_DARK = 0xFF14151F.toInt()
    }
}

/**
 * Whether this launch asks to start a Focus session. It answers once: the extra is removed, and a relaunch from Recents
 * (which repeats the old intent) never starts a second one.
 */
internal fun takeStartFocus(intent: Intent?): Boolean {
    if (intent?.extras?.get(MainActivity.EXTRA_START_FOCUS)?.toString() != "true") return false
    intent.removeExtra(MainActivity.EXTRA_START_FOCUS)
    return intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0
}
