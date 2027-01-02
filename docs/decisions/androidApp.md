# Decision records: androidApp

Moved here from code comments in the comment audit (21 November 2026). Each entry is a decision, rule or constraint that
the code alone does not show. Entries are grouped by source file; a line saying "Documented in" means the owning doc
already holds the rule and the entry only points to it.

## `androidApp/build.gradle.kts`

### BouncyCastle post-quantum tables are left out

The PDF library pulls in BouncyCastle, whose `org/bouncycastle/pqc` resource tables (4.1 MB in the APK) serve post-quantum signatures that PDF files do not use.

### versionCode comes from VERSION, never from a build number

`versionCode` is `MAJOR * 1,000,000 + MINOR * 1,000 + PATCH`, read from `VERSION` alone; `POKEPLAN_BUILD` is only the "build N" label in About and in the release title. A hand build once used 9,001 as its build number to outrank the phone's installed copy, and every later release, numbered in the hundreds, was then refused with `INSTALL_FAILED_VERSION_DOWNGRADE`. Every build of one version deliberately shares its `versionCode`: Android accepts an equal code as an update, and a build that must outrank one already installed bumps `VERSION`.

### Robolectric dependency mirror

The androidApp unit tests point `robolectric.dependency.repo.url` at Google's mirror of Maven Central, because Robolectric downloads its Android jars itself and Maven Central rate-limits the shared cloud proxy while the Google mirror does not.

### Release build and signing keys

The installed app is the release build (owner decision): not debuggable, minified, and signed with the same committed key as the earlier debug builds, so it installs over them with no reinstall and no data move. The committed key has a public password, like any Android debug key. A private key from CI secrets (POKEPLAN_KEYSTORE and its password and alias variables) is used only when set, because Android refuses an update signed with another key, so switching would need a one time export, reinstall and restore that the owner has to decide on.

### The trial build

The published APK is the debug build (REP-141), and Android does not fully optimise a debuggable app. The `trial` type is the release type without R8 or resource shrinking, under its own application id and label, so it installs beside the real app and a failure to open costs nothing. It starts empty; a saved copy with a passphrase restores into it. Its launcher shortcuts still name the real app, and its updater must not be used.

### The small build

`small` is the release type with R8 and resource shrinking on, under its own application id and label (REP-141). It installs beside the real app, so the owner can see whether a shrunk build opens without risking the saved data. The published APK stays the debug build until it does. `res/raw/keep.xml` keeps the notification sound, which the code names only inside a resource address and the shrinker would otherwise remove.

### R8 keeps names and compiles the baseline profile

R8 shrinks and optimises but does not rename, so stack traces and the diagnostics report stay readable. The baseline profile is compiled into the APK, and the profileinstaller library installs it on a sideloaded install, so startup code is compiled ahead of time.

### ABI filter

The release build targets arm64 because that is the phone. x86_64 exists for emulators, which run the debug build.

### Pinned Fragment version

A dependency pulls in an old Fragment (before 1.3), and the release lint then refuses every registerForActivityResult call. The app uses no fragments, so a current version is pinned only to satisfy that check.

### FFmpegKit build

The media converter uses the community maintained FFmpegKit "min" build of FFmpeg 8.1: LGPL 3.0, no external codecs (only the phone's MediaCodec), 16 KB page aligned, and only arm64 and x86_64.

## `androidApp/src/main/AndroidManifest.xml`

### QUERY_ALL_PACKAGES and package visibility

The launcher declares `QUERY_ALL_PACKAGES` because, from Android 11, an app sees only the apps it has declared a query for; until PokéLife is chosen as the home app it would otherwise list too few apps.

### Camera hardware is optional

The camera is declared optional, and its permission is asked only when the camera tool is opened.

### MINT capture components are off until switched on

The notification listener and the SMS receiver are declared disabled. While they are off Android never binds the listener or wakes the receiver, so nothing is read at all.

### PokéLife Camera entry points

The camera has its own launcher entry and task and answers the system camera intents, including the secure lock screen camera, where it never opens the save.

## `androidApp/src/main/kotlin/app/pokeplan/AndroidBackups.kt`

### Restore note names modules left unchanged

A restore from a backup that lacks some modules says which modules still hold what they held before, so the player does not take a mixed save for a whole one. This is the `restoredNote` shown after a restore.

## `androidApp/src/main/kotlin/app/pokeplan/BackupWorker.kt`

### Daily backup on WorkManager

`BackupWorker` makes the daily backup on WorkManager's schedule, not only when the app opens, so it runs about once a day, survives a restart and waits while storage is low. It calls `LiveBackup.takeIfDue`, so it and the backup the app makes at start never double up.

### Backups never run while the store opens

Opening the store takes no backup, because AES sealing and file writes there could block the first frame. A due backup is queued for shortly after start and runs off the main thread, and it waits for queued edits to be written so they are not missed. A database that cannot be opened is retried twice and then the run stops.

## `androidApp/src/main/kotlin/app/pokeplan/CrashGuard.kt`

### CrashGuard and launcher safe mode

An uncaught exception is recorded (time and a log with no exception messages) before the process dies. More than two crashes within a minute start the launcher in safe mode, a plain list of apps with the log to copy, so the phone can always open its apps. The previous handler still runs, so system crash reporting is unchanged.

### Performance recorder

`diag/AndroidPerfRecorder.kt` watches frame times per screen, main-thread freezes over 700 ms (a probe thread posts to the main thread every 500 ms while a screen is on and reads the main thread's stack when it is late), memory samples and trim events, start-up time, and on Android 11+ the exit reasons of earlier runs. It wraps the pure `Diagnostics` in a lock. Its file work (keeping the last run that drew frames, reading the report) runs off the main thread. It records numbers and code locations only, never player text, exception messages or Heal/Mint values, and nothing leaves the phone until the player shares the report as a .txt through the share sheet.

A stall keeps the first stack sample and the last one inside the app, so the app's own frames are never cut off.

Exit reasons name 14 (frozen by the system), 15 and 16 (app updated) and show resident MB only.

### Crash record written with commit

The crash ledger is written with `commit()`, not `apply()`, because the process is about to die and an asynchronous write would be lost.

### Recording a crash never hides it

`CrashGuard` swallows any failure while recording a crash and still calls the previous uncaught-exception handler, so the bookkeeping can never hide the original crash.

### WorkManager start failure is tolerated

If WorkManager cannot start in `PokeLifeApp.onCreate`, the failure is ignored: the backup still runs when the app opens, so a scheduling failure never stops the app.

### Installed in attachBaseContext

CrashGuard is installed before the content providers start, which happens before onCreate. Installed later, background crashes at update time left no crash log.

### Workers are scheduled once per install

Opening WorkManager's database on every process start, widget and reminder wakes included, is avoidable, and periodic work survives restarts. So the jobs are enqueued once and a preference flag remembers it. A newly added periodic job therefore needs its own flag to reach existing installs.

### StrictMode in debug builds

Debug builds log disk, database and Keystore calls on the UI thread. A violation is logged and never crashes the app.

## `androidApp/src/main/kotlin/app/pokeplan/DeviceReset.kt`

### Erase releases off-phone folder first

`DeviceReset.clear` forgets the off-phone backup setup first, so the folder permission the player granted is released before the preferences that name it are wiped. What is already in that folder belongs to the player and is left alone.

### Erase reschedules alarms after emptying the save

`DeviceReset.clear` re-plans reminders and alerts once the save is empty, so that planning from the empty save cancels every alarm that was set for what is gone.

### A reset clears waiting bank alerts

A bank alert waiting for MINT is MINT data, so resetting the phone's copy leaves none behind.

### Modules that were locked

The stores blank their own records, but a locked module's store works in memory. `eraseLeftovers` takes the names of the modules that were locked in this run and clears their tables itself.

## `androidApp/src/main/kotlin/app/pokeplan/LiveStore.kt`

### Daily backup interval is 20 hours

Daily backups are sealed with a Keystore key (none is taken without it), and the interval is 20 hours, not 24, so the daily job never skips a day by running a little late.

### Module tables move once with read-back

Care, Plan and the player's side (Pokémon, places, Bag, Poké and its ledger) move from their document rows into their own tables once. The save is checked the way the app checks any save it loads, written as rows, read back and compared. Any difference or an unrepresentable save changes nothing: the document row stays the live save and the move is tried again at the next start.

### Keys installed before a backup is restored

Before the newest backup is restored into a fresh database, every Keystore key is installed (`useKeys`), because the backup holds those modules sealed and without the keys they would be set aside as locked. If one key does not answer, nothing is restored yet and the player can try again. The tables are made and sealed while they are still empty, so nothing restored is ever written in clear (REP-301).

### Heal, Care and Link are locked until they are sealed

`sealedStorage` gives the database only once the module is sealed, and otherwise a locked storage in memory, as `mintStorage` does. Until 2 January 2027 an install whose Keystore had never answered saved them in clear. `fill` asks for the keys before it imports an old file, so a file waits where it is until its module can be sealed. `LiveDocuments.seal` is the one way out besides a start with the key: a restore and a fresh start call it first, so neither writes a clear row or keeps a clear copy.

### No key is made over records

A new key replaces the old one under the same name for good. `useKeys` makes one only when the database holds nothing sealed for that module; a keystore that says a key is missing may be wrong for a moment. The backup key waits a day for the same reason, then daily backups go on with a new one.

### Recovery steps

`SaveRecovery` writes its step before it moves the damaged file, so a crash at any point is picked up at the next start. `moving`: the main file goes first, so if it is still there nothing has moved. `pending`: what is at the database's path is an unfinished copy of ours, unless it carries the in-use mark. `older` and `fresh` are the player's answer. A database that was in use and is gone counts as damaged. After a fresh start the picture and note folders are renamed to `<name>.kept`: the new, empty records name none of those files, and the sweep would remove them.

## `androidApp/src/main/kotlin/app/pokeplan/MainActivity.kt`

### MainActivity reminder signature

Events carry their own reminders, so they are part of the signature that reschedules.

### Platform adapters register launchers in onCreate

The Android adapters for the field tools, sensors, backups, device gate, Health Connect, text files and image picker are built in `MainActivity.onCreate` before the activity starts, because they register their `ActivityResult` launchers (permissions and pickers) there, which Android only allows before the activity is started.

### Notification permission asked when any reminder is set

LINK asks for notification permission as soon as any reminder is set, not only when one falls in the next few days, because a birthday chosen months ahead must still be able to notify.

### Shared text lands in the Planner quick add

Text shared to PokéLife from another app's Share sheet opens the Planner's quick add with the text typed in; nothing is added until the player confirms.

### Shortcut extras may arrive as text

A launcher shortcut's boolean extra (such as add-task) can arrive as a boolean or as the string `"true"`, so it is compared through `toString()`.

### First resume is skipped

`MainActivity` emits the resume signal only after the first resume, because the first one follows `onCreate`, which has just read the save.

## `androidApp/src/main/kotlin/app/pokeplan/QuickTiles.kt`

### Quick Settings tiles hold no state

`OpenAppTile` keeps no state and reads nothing from the save, so pulling the notification shade down costs nothing and shows nothing private; the tile only starts the app on one screen, like a launcher shortcut.

### Camera tile on a locked phone

The camera tile asks for unlock first. Opening over the lock screen is left to the lock screen's own camera shortcut, which opens the secure camera.

## `androidApp/src/main/kotlin/app/pokeplan/SaveFile.kt`

### Base save is private and read by no widget

The BASE module's save (private household records, serial numbers among them) is its own set of tables in the database, apart from every other module's, created there from the start; `home.json` exists only as a fallback while the database has never opened. No widget reads it.

### Link save is private and read by no widget

The LINK module's save (people, notes, dates and follow-ups) is its own set of tables in the database, apart from every other module's, created there from the start; `link.json` exists only as a fallback while the database has never opened. No widget reads it.

## `androidApp/src/main/kotlin/app/pokeplan/health/AndroidHealthConnect.kt`

### Health Connect import page cap

When one Health Connect read hits the page or record cap and more data exists, the import keeps what arrived and reports the read as partial (`failed = true`) instead of silently dropping the rest.

## `androidApp/src/main/kotlin/app/pokeplan/huawei/AndroidHuaweiReader.kt`

### Wait for the Huawei screen service to bind

Android binds the Huawei screen service a moment after the accessibility setting changes, so the reader polls every 100 ms for up to about 3 seconds before the walk starts; the walk turns the service off again.

## `androidApp/src/main/kotlin/app/pokeplan/huawei/HuaweiScreenService.kt`

### A position tap counts only if the page changed

Huawei draws the wellbeing pills without exposing them, so they are tapped at fixed screen positions taken from one phone. On a different screen the tap can miss, and reading the page anyway would file one pill's values under another. The first pill on All data may already be selected, so only the second is checked there.

### Huawei Health card list is virtualized

Huawei Health's Health page is a recycled list that holds only the cards near the screen, so `findCard` scrolls back up and down to bring a card (Sleep, Weight, Exercise records) into view before tapping it.

### What the screen reader may do

The service is declared for Huawei Health only and checks the package again on every event and window. It captures what is visible on a settled page, leaving out hidden tabs, and keeps it in memory only. It taps only cards, tabs, menu items and All data rows found by title, never types or changes anything, never presses Delete, and stops as soon as Back does not return to the Health page. It never logs Huawei's text. After every walk or browse it turns itself off, because banking apps refuse to open while a sideloaded accessibility service is on.

### The walk runs off the main thread

Each element read is a call to another process, and a walk of a few minutes on the main thread left the app unresponsive. The result and the service switching itself off are handed back to the main thread.

### Browse yourself mode

The player can open the pages themselves while the service only captures settled pages. It never taps, scrolls or goes Back, and ends on Done, after a timeout, or when turned off.

### Order of a walk

One pass goes down the Health page, opening each card as it comes into view; the Steps summary at the top comes first and is not a card. On a card page, pills are read before scrolling moves them away, other menu items come before All data, and Back is never pressed on the Health page itself because that leaves Huawei Health. Pages that cannot be read get one retry, and pages the app has no parser or model for are captured once. A scan for only new data stops at the first day already saved, because lists are newest first.

### Real touches and retries

Some controls declare a click but refuse it or open a blank window, so a real touch is used after a click fails, and a long press once for a web page menu that ignores both. A list that is settling may refuse a click on a row it has just rebound, so nodes are refreshed or found again, never reused: a moved list once sent a touch to the wrong control.

### Every Huawei Health window is read

Web pages, sheets and pop up menus may draw in their own windows and draw late, so all of them are searched and waited for. The Health page and the Health insights page are never accepted as a card's page.

### Taps by screen position

The Heart and Emotional wellbeing pages can be invisible to accessibility, so their toolbar button and pills are tapped at fixed fractions of the screen taken from the owner's phone. When a pill is not found, the read log lists what is on screen with each element's place in percent and its numbers hidden, so the next report shows whether the pill can be found another way (REP-249).

### Diagnostics hold ids only

The walk log and window summaries record card titles, outcomes, classes and ids, never Huawei's own text.

## `androidApp/src/main/kotlin/app/pokeplan/launcher/LauncherActivity.kt`

### Strict focus holds Home

During a focus session the PokéLife launcher brings the Focus screen back when Home is pressed (strict focus), so leaving through Home does not break the session.

### Only a running timer holds Home

The launcher keeps Home on the Focus screen only while the timer is still running; a session that has ended (completed or failed, waiting to be dismissed) must not pull Home back into the app.

### Launcher skips redraw when the app list is unchanged

Home and every return to the launcher reload the app list; when nothing changed, the list and the drawn icons are kept, because redrawing every icon each time was the slowest part of coming back to the home screen.

### Adaptive icons drawn without the phone's mask

Icons are drawn without the phone's mask (round or squircle): the layers fill the square and the launcher cuts it to its own pixel shape. Only the middle two thirds of an adaptive icon are meant to show, so the layers are drawn 1.5 times as big.

### Widget provider setup screen is started by the host

A hosted widget's configuration screen is started by the launcher as the host, because the provider's activity may not be exported to other apps; its answer returns through `onActivityResult`.

### Widget provider sizes are pixels

A widget provider's sizes are reported in pixels, not dp as they look, so `widgetSpec` converts them once with the screen's density.

### widgetEpoch read to redraw

`widgetSpec` reads `widgetEpoch` only to subscribe the composition to it, so a provider that came or went (a package change) draws the hosted widgets again.

### Hosted widget size on grid and in a list

On the grid a hosted widget is told the room its cells really give it. In a list it gets the height it asks for, times 1, 1.5 or 2 for the small, medium and large sizes, capped at 640 dp.

### Slow system calls run off the main thread

Opening the save and reading every app's label and user serial are slow calls (the labels once took 1.4 s), so they run off the main thread. Nothing is drawn until the save is open, so the wallpaper shows. The app list is read again on return only if it never loaded, because the LauncherApps callback reports every change while the screen lives.

### Side panel gesture and links

A band of the left edge is excluded from the back gesture so the side panel can be dragged open, and the handle always works. The panel opens only allowed link schemes, and keeps a persisted read grant to a chosen document, storing only the link.

### Opening the app from the launcher

The system window animation is switched off because the app plays its own pixel circle transition. PokéLife's own icon opens it the same way as widgets and the town do, and the Camera icon is a separate entry.

### Battery level is cached briefly

Reading the sticky battery broadcast is a Binder call and the level moves slowly, so a reading is reused for a few seconds.

## `androidApp/src/main/kotlin/app/pokeplan/launcher/SafeMode.kt`

### Safe mode uses plain Android views

The launcher's safe mode after a crash loop is built from plain Android views on purpose, with nothing from the normal screen (no Compose, no save, no pictures, no widgets, no town), because the normal screen is what keeps crashing.

## `androidApp/src/main/kotlin/app/pokeplan/launcher/WeatherClient.kt`

### Launcher weather forecast privacy

The launcher's forecast comes from Open-Meteo, which needs no account or key. It is sent only the coordinates of the place the player chose, never the phone's location. A forecast is kept on the device for 30 minutes; when the network is down the last one is shown however old it is.

## `androidApp/src/main/kotlin/app/pokeplan/platform/AndroidCalendars.kt`

### Android activity-bound sources are made in onCreate

AndroidCalendars, AndroidContacts, AndroidDeviceGate, AndroidSensorFeed, AndroidImagePicker and AndroidTextFiles register an ActivityResult launcher when they are constructed, and Android only allows that before the activity starts. They must therefore be created in the activity's `onCreate`, never lazily.

### AndroidCalendars query range

The calendar provider stores all-day events in UTC, so they can fall just outside the local date range being asked for. The query therefore widens the range by a day on each side and the results are trimmed afterwards.

### AndroidCalendars attendee status filter

In the calendar provider an event with no attendees has a null STATUS and a null SELF_ATTENDEE_STATUS, and a plain `!=` comparison in the selection would drop it. The selection tests for null explicitly so events without attendees stay.

### AndroidCalendars all-day versus timed events

All-day events are midnight to midnight in UTC and must be read in UTC, whatever the phone's zone; timed events are instants and are shown in the phone's own zone.

### Only rows PokéLife made are changed

Two way sync offers only calendars the player may write to and touches only rows PokéLife created; calls return quietly if the permission is gone. Importing the player's own events takes only those they organize, excluding edited occurrences, series with edited occurrences (they would be lost), deleted and cancelled ones.

### Repeating rows

A repeating event row carries DURATION and no DTEND, a single one the opposite, because the provider rejects a row with both.

## `androidApp/src/main/kotlin/app/pokeplan/platform/AndroidCapabilities.kt`

### AndroidCapabilities

What the phone has is asked of Android at the moment (sensors from SensorManager, other features from the package manager and the camera service) and is never guessed from the phone model. Asking starts no sensor, opens no camera and requests no permission: it only reads what exists and whether the permission is already granted.

## `androidApp/src/main/kotlin/app/pokeplan/platform/AndroidContacts.kt`

### AndroidContacts

Contacts are read through the contacts provider, read-only, with one query for name, phones, emails, organization and birthday and nothing else (no photos, no call log). Contacts are keyed by their lookup key, which survives a sync. The class registers a permission launcher and must be created in onCreate.

### AndroidContacts name row

The query also asks for the structured-name data row, so that a contact holding nothing but a name is still offered for import.

### Contact groups

Only the player's own groups are listed; automatic and starred groups are left out.

## `androidApp/src/main/kotlin/app/pokeplan/platform/AndroidCries.kt`

### AndroidCryPlayer

Cries play through MediaPlayer, up to MAX_CRIES (3) at once so two Pokémon meeting in the town both speak, and the oldest is cut when another starts. Short effects go through a SoundPool loaded on first use, so a run of taps or the letter scroller never cuts itself off. The one long jingle uses MediaPlayer.

### Compressed sound assets are copied out before playing

Sound files packaged in the compose resources are stored compressed inside the APK, so SoundPool and MediaPlayer cannot open them in place. AndroidCryPlayer copies each file once into the cache directory and loads or plays the copy.

### Compressed sound assets are copied out before playing

Sound files packaged in the compose resources are stored compressed inside the APK, so SoundPool and MediaPlayer cannot open them in place. AndroidCryPlayer copies each file once into the cache directory and loads or plays the copy.

### Voiced cry pitch and speed

A voiced cry (CryVoice) sets pitch and speed through PlaybackParams in the prepared listener. Setting them on a prepared player may already start it, which the following start() then repeats harmlessly.

### Cries open on their own thread

Opening a cry can take seconds when the media service is busy (the main thread was once held 6.8 s), so it runs on a separate thread.

## `androidApp/src/main/kotlin/app/pokeplan/platform/AndroidGearServices.kt`

### AndroidGearServices

The Pokégear field tools (location, microphone, network state, QR scanner) ask for a permission only when a tool is used, after the screen has said why, and nothing runs in the background. The services register permission launchers and must be created in onCreate.

### PermissionAsker

PermissionAsker holds one pending callback, so only one permission request can be in flight at a time and the answer goes to the callback that asked.

### AndroidCodeScanner

The QR scanner is Google's code scanner: it opens its own screen, needs no camera permission from PokéLife and returns the text. It requires Google Play services, and scanning fails where they are missing.

## `androidApp/src/main/kotlin/app/pokeplan/platform/AndroidHaptics.kt`

### AndroidHaptics

Compose's own haptic feedback follows the system touch-feedback setting and is often silent, so ticks go to the phone's vibrator directly. They still respect the phone's vibration and Do Not Disturb settings.

## `androidApp/src/main/kotlin/app/pokeplan/platform/AndroidPhoneState.kt`

### AndroidPhoneState.inCall

Whether a call rings or is on is read from the audio mode (ringtone, in-call, call screening), which needs no phone-state permission.

### AndroidPhoneState dial, message and email

The dialer, messages and mail apps are opened with what the person has written down. None of them is started without the player pressing send or call, and no permission is needed.

### AndroidPhoneState.setAlarm

A wake-up alarm is handed to the clock app, which shows it for the player to save, because an alarm owned by the phone rings loudly and on time whatever PokéLife is doing.

## `androidApp/src/main/kotlin/app/pokeplan/platform/AndroidSensorFeed.kt`

### AndroidSensorFeed

A sensor listener is registered only when a screen asks (at the normal UI rate) and the returned function unregisters it, so nothing listens while no tool is open. It registers an activity permission launcher and must be created in onCreate.

## `androidApp/src/main/kotlin/app/pokeplan/platform/AndroidTorch.kt`

### AndroidTorch

The torch knows every camera that has a flash and tries them in turn. A TorchCallback keeps its state true: a light switched by another app, the system or a camera taking the flash is reported as it happens. release() turns off a light this app turned on and unregisters the callback (the activity calls it on stop), so the torch is never left on and the camera service holds no reference while the app is in the background. The callback registers again on next use and the system then reports the state of every flash.

### AndroidTorch.listen

If the torch callback cannot be registered, the reported state is only what this app last set.

### AndroidTorch turning on

Switching on tries the first flash camera that accepts it, because a camera in use by another app refuses and the next one may succeed.

### AndroidTorch callback state

The lit and taken sets are only valid while the callback is registered. They are cleared on release and rebuilt when the callback registers again, because the system reports every flash's state at that moment.

## `androidApp/src/main/kotlin/app/pokeplan/platform/AndroidUpdates.kt`

### Why the APK is downloaded by hand instead of by DownloadManager

DownloadManager would own the file and hand the installer a `content://downloads` URI, and the app would lose the
checksum and progress control it needs. So the APK is streamed into `filesDir/updates` (internal storage, no external
permission), hashed while it streams, and served to the installer through the existing FileProvider (`<files-path>` in
`file_paths.xml`, authority `${applicationId}.files`). The previous build's file is deleted when a new one starts
downloading, and free space is checked against the manifest's size before the download starts.

### Patches are rebuilt here, never signed here

`AndroidUpdates.download` first looks for a patch for the installed build. When there is one it downloads the patch,
gunzips it (capped at [MAX_PATCH_BYTES]) and replays it with `parseUpdatePatch` against `applicationInfo.sourceDir`, the
APK Android itself installed, streaming the result into `filesDir/updates` while hashing it. The rebuilt file must match
the manifest's size and SHA-256, which is the same checksum the release's own signed APK has, so a patch either
reproduces the published APK exactly or the whole APK is downloaded instead. The app holds no signing key. Free space is
checked for the patch plus the rebuilt APK; the patch file is deleted afterwards, and the installed APK is only read.

### Installing over itself

`install` refuses and opens the phone's "install unknown apps" page when `canRequestPackageInstalls()` is false; the
About screen shows "Allow app installs first" and re-reads that permission when the player comes back (a lifecycle
resume), so one grant is enough for later updates. `REQUEST_INSTALL_PACKAGES` is declared for it.

### PackageInstaller session

Install uses a PackageInstaller session, not an ACTION_VIEW hand off, because the session reports why an install stopped (blocked, conflicting signature, cancelled) where the hand off just vanished.

### Patch failures and safe file names

Any problem with a patch falls back to the full download. The APK file name is rebuilt from validated parts so a manifest cannot escape the app's folder.

## `androidApp/src/main/kotlin/app/pokeplan/reminders/Alarms.kt`

### doAsync

Saves are written on another thread and the process may be killed as soon as a receiver finishes, so it flushes first.

### Notification channel ids with a -2 suffix

Android keeps a channel's sound for good once it is created, so channels that carry the game's notification sound get a new id with a `-2` suffix. That gives installs that already had the old channel the new sound.

### TASK_REMINDERS_PREFS

The preferences file `task_reminders` holds the task reminders' alarm codes. The app also keeps its one-time `asked` flag for the notification permission there.

### Alarms.MAX_ALARMS

Android limits the alarms an app may hold, so at most MAX_ALARMS (24) of the upcoming reminders are set and the rest wait for a later reschedule.

### Alarms.reschedule

Alarms are set for the first MAX_ALARMS of the upcoming items and earlier ones no longer wanted are cancelled. Each alarm is known by its key, kept in a preferences file. The intent builder must make the key part of the intent's identity (its data), so two keys never share an alarm whatever their request codes. The `legacy` finder cancels alarms an older version set under a bare request code, once.

### Alarms.canSetExact

Whether the phone lets the app set exact alarms can change: on Android 12 and 13 the player can switch it off, and Android 14 grants it to alarm apps. Settings shows this state with a button to the phone's permission screen.

### Alarms.set

An alarm is exact where the phone allows it; otherwise it is set as close as the system lets, which can be minutes late. The function returns whether the alarm is exact and never hides the other case: it is logged and canSetExact is what Settings shows.

### BroadcastReceiver.doAsync

A receiver's own time is only about ten seconds, so work runs off the main thread and the receiver is kept alive with goAsync until it ends.

## `androidApp/src/main/kotlin/app/pokeplan/reminders/AppAlerts.kt`

### AppAlerts

AppAlerts holds the app's own notifications beyond task reminders: the focus halfway and end alerts, World job alerts and Pokégear timers. When they are due comes from the pure rules in Nudges; each gets an alarm and NudgeReceiver checks the save again when one goes off, since the save may have changed. None counts as leaving the app: a notification posted by the app never pauses its activity and none uses a full-screen intent, so a running focus session never sees them as Left.

### AppAlerts.Kind.JOB

One alarm is set for the earliest finishing World job. When it goes off it is checked against the settled World before anything is announced.

### AppAlerts.Kind.TIMER

One alarm is set for the earliest running Pokégear timer, and the notification says which timers have finished.

### TimerActionReceiver

The Stop and +1 min buttons in a timer's notification each act only on timers that are still ringing, so a repeated tap does nothing more.

### Expedition floors are silent

Floors are routine and the report waits in World, so they are settled without a notification. A floor uses an inexact alarm because settlement is based on elapsed time and pays the same whenever it lands.

## `androidApp/src/main/kotlin/app/pokeplan/reminders/LegacyReminders.kt`

### ReminderReceiver legacy shim

An alarm of the old task-reminder feature that the app can no longer name (a snooze, a repeat) lands on this receiver and shows nothing, so the old and the new reminder feature can never both deliver. A button on a notification posted before the update is translated to the shared action keys.

### RoutineReminderReceiver legacy shim

Like ReminderReceiver, this receiver for the old routine reminders shows nothing for an old alarm and translates a button on a notification posted before the update to the shared action keys.

## `androidApp/src/main/kotlin/app/pokeplan/reminders/SharedReminders.kt`

### SharedReminders

One scheduler serves PLAN, CARE, HEAL, MINT, BASE and LINK (INTEGRATIONS_AND_PRIVACY.md section 9). The policy and decisions live in ReminderCoordinator, which is JVM-tested; SharedReminders only sets alarms at the planned times, posts what it is told to show, and routes a tapped action to the owning module. Alarms carry only the opaque request (module, reference, kind, occurrence), never a title or a note. Snoozes and repeats are the only thing stored (`reminder_hold`); everything else is rebuilt from the modules' own saves, so a reboot, an update or a time change just plans again.

### SharedReminders.SETTLE_MILLIS

A reminder that came due within the last SETTLE_MILLIS (60 s) may still be on its way to fire, so it counts as missed only at the next plan, which looks back this far.

### SharedReminders refresh

A repeating task's next instances, and so their reminders, are made only by refresh(), which the app runs when it opens. The scheduler runs it too, so the nightly refresh and every fired alarm plan the next bill or chore even when the app has not been opened for weeks.

### BASE chore Done from a notification

A chore's Done button is BASE's own completion, the one that pays Habitat Discovery once. Nothing else in BASE is ever done from a notification.

### LINK follow-up Done from a notification

A follow-up's Done button is LINK's own completion, the one that pays Postcard Trail once. A date's reminder offers no action but Tomorrow.

### Reminders missed while the phone was off

A reminder the modules planned that came due while the phone was off, or whose alarm came too late, is owed once (REP-026). It is held like a snooze: the hold table's `snooze` reason means any reminder held for later, as fire() does for quiet hours. A plan made before it goes off therefore keeps it.

### Overdue snoozes and repeats

A snooze or repeat that came due while the phone was off or the app was being replaced is still owed. It goes off at once and fire() checks again that it is wanted. Without this the planner, which looks only ahead, would leave it until it was dropped.

### SharedReminders last plan time

The next plan looks back to just before now, so a reminder that was on its way to fire() is not taken for missed.

### SharedReminders.setDailyRefresh

One inexact alarm a night only plans everything again. The planner looks HORIZON_MILLIS (three days) ahead, so without it a reminder set days before a date (Link's a-week-before birthday) would be planned only if the app opened, or another alarm fired, in the last three days.

### SharedReminders nightly refresh alarm

If the system refuses the nightly refresh alarm with a SecurityException, nothing is lost: the next time the app opens it plans again.

### SharedReminders.fireIntent

A reminder's alarm uses the reminder id as the intent's data, so two reminders never share an alarm even when their request codes (the id's hash) collide. Extras do not tell PendingIntents apart, and with a shared code one reminder's alarm would replace the other's.

### SharedReminders.identity

The request id holds only the module, an opaque reference, the kind and the occurrence, never a title, so the intent identity leaks nothing private.

### Snoozing a reminder

A snoozed reminder is the same logical reminder later (INTEGRATIONS_AND_PRIVACY.md 9.7): the base request keeps its id, and a repeat becomes the base request again.

### Quiet hours and late Done

Quiet hours can push a late routine reminder to the next morning, so Done ticks the day it was for; yesterday can still be ticked.

### Forced replanning

A fired alarm passes the plan it built so modules are not read and decrypted twice. After a reboot or clock change the alarms are gone even though times did not move, so replanning is forced.

## `androidApp/src/main/kotlin/app/pokeplan/reminders/TaskReminders.kt`

### Task reminder notification buttons

Android shows three notification actions at most, so only the snooze buttons are offered. The Tomorrow action is still handled by the legacy ReminderReceiver for notifications posted by an older version.

## `androidApp/src/main/kotlin/app/pokeplan/reminders/UpkeepReminders.kt`

### UpkeepReminders

How a BASE reminder looks as a notification (rules in BaseReminders and BASE.md section 6): the lock screen shows the same words for every record whatever the user allowed (the kind only, such as a chore is due). The full text, which names the chore, supply or job only when the user said so, shows after unlocking. There is never a quantity, a serial number or a note. A chore's notification has Done (the chore's own completion) and every kind has Tomorrow. A reminder never marks maintenance done, restocks a supply or changes a warranty.

## `androidApp/src/main/kotlin/app/pokeplan/widgets/GlanceWidgets.kt`

### Glance widgets reload data on every update

Glance runs provideGlance once per session (about 45 seconds), and an update to a widget whose session is still open only recomposes. Values worked out in provideGlance then never change, which froze the buddy on its still picture after a pet. So updateWidgets stamps each widget's Glance state and a new stamp makes provideFresh load the data again inside the composition.

### Buddy widget pet callback stays alive

The widget's pet action callback stays alive while the hearts show, through settleLater, so the cry has long enough to play out before the system ends the callback.

### Buddy widget idle animation

The buddy's idle animation plays by itself in a flipper and keeps playing under a reaction. During a focus session the buddy sleeps, using its SpriteCollab Sleep animation (one still picture for a form without it). With Reduce motion on, the widget shows one still picture.

### Focus widget countdown is a Chronometer

The Focus widget's countdown is built as a Chronometer RemoteViews so the system ticks it and it stays right without the widget being updated.

### Widget loads run off the main thread

Each load opens the save and waits for the store lock; on the main thread the Focus widget once held startup for 7 s. Kinds with no widget on the home screen are skipped entirely.

### Only the tick finishes a task

Tapping a task title opens Plan and only the tick completes it, so a stray tap never finishes a task.

### Mint widgets hide figures

Mint widgets show dots until tapped, and only the time they hide again is stored. An expiry further off than one reveal means the clock moved back, so figures stay hidden. With Hide amounts on, a tap opens Mint instead. List rows take their own taps, so each needs the same action as the space around it.

## `androidApp/src/main/kotlin/app/pokeplan/widgets/WidgetArt.kt`

### WidgetArt

Widget bitmaps are made from the app's real assets (sprites, items, box wallpapers). Widgets cannot use the Compose renderer, so tiling and rounded corners are done with a Canvas. Nothing here draws pixel art: the only shape drawn in code is the small shadow under the buddy, which is UI chrome. Its size and place, and the buddy's feet, come from the app's own `footing`.

### WidgetArt.wallpaper

A box wallpaper is tiled and mirrored like the app's PixelBackground, with its two-pixel frame trimmed, and scaled by a whole number so the pixels stay sharp. roundBottom false rounds only the top, for a header strip.

### WidgetArt.scene tint

The night tint is quantized to 20 steps so a slowly changing dusk does not build a new picture every minute.

### WidgetArt.drawnPart

The regular sprites have empty space on every side. It is trimmed so the buddy stands on the line and its shadow fits its body, as in the app.

### WidgetArt frame scale

Mystery Dungeon sprites share one pixel size (a 32 pixel frame fills the canvas), so they are scaled by that size rather than by their own frame size, as in the app.

### WidgetArt.reaction

The widget shows one still frame of a buddy's reaction: the icon's best frame, because a RemoteViews cannot play a strip.

### Bitmap budget

Widget bitmaps travel through Binder, where a large scene can make the update fail, so each picture is capped well under the transaction limit (scaled down with nearest neighbour) and the cache is capped by bytes, not by count.

## `androidApp/src/main/kotlin/app/pokeplan/widgets/WidgetRefresh.kt`

### WidgetRefreshReceiver

A pet or an event shows a still picture for a few seconds and a delayed update then brings the animation back. That update used to run inside the short-lived tap handler, which the system can end early and leave the buddy frozen, so it now runs from an alarm, which survives.

### scheduleWidgetRefresh failure

The refresh alarm is best effort: if it cannot be set, the next widget update brings the animation back anyway.

## `androidApp/src/main/res/values/launcher_theme.xml`

### Launcher window background is dark

The launcher's window before its first frame is dark so starting or returning to the home screen never flashes white.

## `androidApp/src/test/kotlin/app/pokeplan/huawei/HuaweiComponentsTest.kt`

### Huawei listener components stay enabled (REP-055)

The Huawei notification listener is rebound only while notification access is granted, and its components are never disabled, because Android binds a listener or accessibility service only after the player switches it on.

## `androidApp/src/test/kotlin/app/pokeplan/reminders/SharedRemindersTest.kt`

### QuietHours with equal start and end

A QuietHours whose start equals its end is never inside, so tests use it to switch quiet hours off and do not depend on the hour they run at.

## `androidApp/src/main/kotlin/app/pokeplan/CameraActivity.kt`

### Camera over the lock screen

The camera starts at once from its own small private file and only opens the save, after the view is live, when the phone is unlocked. Over the lock screen it never opens the save, the calendar or the Keystore, opens no photo and no part of the app, and ignores the location switch. The secure camera intent action is written as a string because the Android SDK exposes no constant for it.

## `androidApp/src/main/kotlin/app/pokeplan/capture/AlertReader.kt`

### What an alert may leave behind

The raw alert text is used here and nowhere else: only parsed fields reach the sealed box, and nothing about the alert is logged beyond the kind of a failure. The MINT switch is checked again here, so a component left enabled still reads nothing. A receiver reads on its own thread so it can hold the broadcast open until done. Text longer than a bank alert is not parsed.

## `androidApp/src/main/kotlin/app/pokeplan/capture/AndroidMessageCapture.kt`

### Allowed accounts are written before the box is read

The scope the accounts allow is saved first, so the listener checks the same list the player is looking at. Opening the box also cancels the waiting notification.

## `androidApp/src/main/kotlin/app/pokeplan/capture/MintAlertNotification.kt`

### The notification says nothing about the alert

It never shows an amount, bank or merchant, on the lock screen or anywhere else. One notification is updated as more alerts arrive, alerts only once, and is cancelled when the box is read or erased.

## `androidApp/src/main/kotlin/app/pokeplan/capture/MintCaptureBox.kt`

### Sealed box that fails closed

Unread alerts are kept sealed with MINT's own key, never with the raw message, only until the MINT screen takes them. Duplicates and alerts older than a week are dropped. Without the key nothing is written in the clear.

### A box that cannot be opened is kept

A key that fails for a moment and a damaged file look the same, so neither is treated as an empty box. Reading deletes nothing: Mint reads what waits, then removes only the alerts it has recorded, refused or skipped (`done`), and only once the save has reached the disk. A failure in between leaves the alert in the box; an alert read twice is recorded once by its `captureRef`. A file that does not open stays for the next try. A new alert moves it aside, still sealed, as `mint-capture-aside-<time>.sealed` and starts a new box; if the new alert cannot be sealed either, that alert is dropped and the box stays as it was. A file that still does not open is deleted a week after its last write, when everything in it has expired. Erasing captured alerts and erasing the device remove the box and every file set aside.

## `androidApp/src/main/kotlin/app/pokeplan/capture/MintCaptureScopeBox.kt`

### Which packages may be read

The listener checks a notification's package against a small sealed file before reading any field, without opening the save. It holds package names and account labels only. An install that has never written it uses the fixed list of banks, but a file that exists and cannot be opened reads nothing. A failed read is not remembered, and a list that cannot be sealed leaves the one before in place: removing it would bring back the wide fixed list. The database is opened only if the key is missing, to learn whether a new one may be made.

## `androidApp/src/main/kotlin/app/pokeplan/capture/MintNotificationService.kt`

### Package checked before any field

Android grants notification access to the whole app, so every notification reaches this service. Each one is dropped on its package name before any field is read, and nothing from other apps is kept, counted or logged.

### Catching up after being unbound

Android can unbind a listener, and alerts posted meanwhile are never delivered. The service asks to be bound again and, on reconnect, reads bank alerts still in the shade that are newer than the last one seen. Only that post time is stored. On first connect the mark is set to now, so alerts from before the switch was turned on are not swept in.

### Reading the fullest text

The collapsed line is often cut off, so the expanded text and inbox lines are preferred. Group summaries are skipped because their children arrive on their own.

## `androidApp/src/main/kotlin/app/pokeplan/capture/MintSmsReceiver.kt`

### Sender checked before the body

The receiver is disabled unless bank messages are switched on, and an unknown sender is dropped before the body is touched. Opening the MINT store is done off the main thread the broadcast arrives on.

## `androidApp/src/main/kotlin/app/pokeplan/diag/AndroidPerfRecorder.kt`

### Saved run is read before the first flush

All diagnostics file work runs in order on one thread, so the previous run is read before it can be overwritten. A process started only by a widget or reminder, with no screen, must not push out the last run that drew frames.

### What exit reasons keep

The system's note is kept for a freeze because it names the cause of the wait and holds no player text. For a crash only up to three exception class names are kept, never the message.

## `androidApp/src/main/kotlin/app/pokeplan/huawei/HuaweiCapture.kt`

### Page budget

More pages are kept while the player browses Huawei Health themselves, because a scrolled All data list is many pages.

## `androidApp/src/main/kotlin/app/pokeplan/locket/AndroidLocketProbe.kt`

### Switching the accessibility service on

The service is switched on automatically only when the app already holds the secure settings permission; otherwise Accessibility settings are opened.

## `androidApp/src/main/kotlin/app/pokeplan/locket/LocketRunner.kt`

### Stop rather than mislabel

The copy run skips or stops on anything it did not expect and never guesses a date. Locket turns the share button into a check briefly after a download, so the run waits for it to return.

### Setting every file date

Samsung Gallery sorts by the file's dates, not the date taken inside the picture, so date added, date taken, date modified and the file time are all set and rescanned. Each is tried on its own because Android may refuse one, usually date added.

## `androidApp/src/main/kotlin/app/pokeplan/locket/LocketService.kt`

### Limits of the Locket service

It reads only the named app and only when the tool asks, refuses another app's screen before looking at it, narrows its events to this app's own package when idle, and keeps readings in memory only. The copy loop lives in the service so it continues while Locket is in front.

### Finding the share button

The share button has no label, so it is taken to be the unlabelled tappable furthest right in the top fifth of the screen.

## `androidApp/src/main/kotlin/app/pokeplan/platform/AndroidCameraHost.kt`

### Preview matches the saved picture

Preview and capture share one viewport so the guide drawn over the view sits on what is saved, and the view is clipped or a square frame would show more than is saved. The camera opens plain first while the extensions manager answers, and falls back to plain when an extension will not bind.

### Privacy and phone settings

Nothing is uploaded, no file name is remembered, and a place is added only when the owner switched it on, from the last known location with no new lookup. Haptics use the view's own feedback so no vibrate permission is needed, and the shutter click follows silent mode except where the phone requires it.

## `androidApp/src/main/kotlin/app/pokeplan/platform/AndroidExifWorkshop.kt`

### The original photo is never changed

The picked photo is copied to the cache, edited there, saved as a new picture and read back to show what it still carries. Clearing camera details keeps size and orientation so the picture still shows upright.

## `androidApp/src/main/kotlin/app/pokeplan/platform/AndroidImagePicker.kt`

### Re-encode only when needed

A picked picture is read once and re-encoded as PNG only when it is too big or not PNG, JPEG or WebP.

## `androidApp/src/main/kotlin/app/pokeplan/platform/AndroidImageWorkshop.kt`

### Decode at the size asked for

Pictures are decoded one at a time at the final size, so a large frame such as 4K video is not decoded whole. Nothing leaves the phone and no file name is remembered.

## `androidApp/src/main/kotlin/app/pokeplan/platform/AndroidMediaWorkshop.kt`

### Using FFmpegKit

Input is read through FFmpeg's file descriptor protocol so nothing is copied first. Only FFmpegKit, FFprobeKit and FFmpegKitConfig are used. A native library load failure (32 bit ARM) is reported, not crashed on.

### Encoder detection fallbacks

The error log level hides the encoder listing, so the session output is read instead, and if that fails the software encoders known to be in this build are assumed. Cover art appears as a one frame video stream with no frame rate, which is how it is told apart from real video.

## `androidApp/src/main/kotlin/app/pokeplan/platform/AndroidNoteFiles.kt`

### Shared files must be content from another app

Only content URIs are accepted, because a file path could point at this app's private files. Only names and sizes are inspected and nothing is logged.

## `androidApp/src/main/kotlin/app/pokeplan/platform/AndroidPhotoBatches.kt`

### Choosing many photos

The system file picker allows any documents provider, such as a cloud drive folder, with no account inside PokéLife and no storage permission.

## `androidApp/src/main/kotlin/app/pokeplan/platform/CameraPrefsFile.kt`

### Separate camera preferences file

A small private copy of the camera switches and last guide lets the camera start without opening the save, which never happens over the lock screen. It holds no photo, place or name; the save's copy wins once open, and a locked camera never uses the place switch.

## `androidApp/src/main/kotlin/app/pokeplan/platform/RemovedOneDrive.kt`

### Cleaning up after OneDrive

LINK no longer connects to OneDrive, but a phone that signed in before still holds sealed tokens and their key, so both are deleted. Photos already added are local copies and are kept.

## `androidApp/src/main/kotlin/app/pokeplan/reminders/FocusService.kt`

### Foreground service rules

A started foreground service must call startForeground even if the session is already over. If Android refuses a background start, the alarms still deliver the halfway and end alerts.

## `androidApp/src/main/res/values/colors_startup.xml`

### Startup window colour

The window uses the page colour before the first Compose frame so opening never flashes white.

## `androidApp/src/test/kotlin/app/pokeplan/SafBackupFolderTest.kt`

### Fake documents provider

DocumentsContract method and extra names are hidden constants missing from the public android.jar, so the fake provider matches them as strings.

## CARE, 22 December 2026

The mood widget never shows which mood was chosen, because the home screen is for anyone to see. Without the phone's key it writes nothing.

## Note PDFs

- `PdfRenderer` needs a seekable file descriptor. A proxy descriptor serves the opened bytes from memory, so a PDF is never written to disk in the clear.

## `androidApp/src/main/kotlin/app/pokeplan/widgets/GlanceWidgets.kt`

### Dates widget

- While LINK is locked the widget does not open LINK's store at all.
- Names are off until turned on, because a home screen is seen by others.

## `androidApp/src/main/kotlin/app/pokeplan/platform/RemovedAiReader.kt`

Mint's screenshot reader is gone (REP-195), but a phone may still hold its sealed API key. The key and its Keystore alias are deleted when the app starts. Delete this file once every phone has run a build that has it.

## `androidApp/src/main/kotlin/app/pokeplan/LiveStore.kt`, a held upgrade

- A held upgrade is not treated as damage, even when its cause says "malformed": the old data is back in place, and the daily backup is up to a day older.
- `upgrade.choice` holds the player's answer until a start succeeds, so a kill in between does not lose it. It is then deleted: going on without a copy counts for one upgrade.
- Opening the newest backup first checks that one can be read. The old database is moved aside, never deleted, and the copy from before the upgrade stays 30 days, so nothing done since the backup is lost.
- `retryHeldUpgrade` runs at every start of the activity, because the process can outlive it: a player who frees some space and comes back should not need to press Try again.
- The held screen uses the phone's own 12 or 24 hour clock. The app's setting is in the database that did not open.

## `androidApp/src/main/kotlin/app/pokeplan/AndroidBackups.kt`, the copy from before an update

The copy is duplicated to the cache and opened there, so its own schema step never touches the copy itself. An error while opening is worded as "cannot open", not "damaged": the checksum has already passed, and it is most likely the upgrade that failed before.

## `androidApp/src/main/kotlin/app/pokeplan/OffPhone.kt`, an old copy

The age is checked by a worker of its own. The one that makes the copies waits for free storage, which is one of the reasons a copy grows old. The time of the last notice is saved only when it could be shown, so allowing notifications later does not cost a week.

## `androidApp/src/main/kotlin/app/pokeplan/LiveStore.kt`, flush outside the lock

`forgetForTests` flushes before it takes the `LiveStore` lock. The writer thread takes the same lock to clear the decoded save, so a flush under the lock waited out its 5 s timeout.
