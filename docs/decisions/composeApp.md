# Decision records: composeApp

Moved here from code comments in the comment audit (21 November 2026). Each entry is a decision, rule or constraint that
the code alone does not show. Entries are grouped by source file; a line saying "Documented in" means the owning doc
already holds the rule and the entry only points to it.

## `composeApp/build.gradle.kts`

### Art is packaged as lossless WebP

`tools/assets/to_webp.py` rewrites each PNG as lossless WebP under the same `.png` name when that is smaller; Android and Skia read the format from the bytes, so no code names change. Files with colour chunks (gAMA, cHRM, iCCP) stay PNG, because converting would drop them and shift their colours. It is a step after `prepareComposeAssets`, so `AssetManifestTest` still compares the untouched copies with the repository. Building needs Python with Pillow.

### Short resource package

The resource class lives in package `res` because that name is part of every bundled file's path, which the APK stores twice for each of about 44,000 files (3.3 MB saved). `AndroidCries` and `WidgetArt` read the same path by hand, so it changes there too.

### Story ground maps bundled as a subset

Only the Mystery Dungeon ground maps that story scenes are set on (the places of Red Rescue Team and Explorers of Sky, `storyRescueMaps`) are bundled into the Compose resources, not all 685, because each is up to a few hundred KB.

### Berry and Mail item icons not bundled

The Berry and Mail icons under `assets/items` are fetched for REP-053 (Berry plots) but no screen uses them yet, so `prepareComposeAssets` excludes `*-berry.png` and `*-mail.png` from the bundle.

### Black/White animations bundled only as fallback

The Black/White animation sheets are read only for a form SpriteCollab has no sprite for, because the Mystery Dungeon sheet wins. So `prepareComposeAssets` bundles only the animations of forms missing from `assets/pmd/pmd.tsv`.

### zxing is a test-only dependency

`com.google.zxing:core` is a dependency only so tests can read the QR generator's codes back with an independent decoder.

### ScreenshotTest skipped by jvmTest

`ScreenshotTest` renders every screen (about 12 of the full gate's 15 minutes), so `jvmTest` skips it unless a test is named with `--tests` or `-Pscreenshots` is passed. The release run skips it too. Name the screens a change touches, for example `--tests "*ScreenshotTest.collection*"`. The default tier is `release`; detailed checks run with `-PtestTier=full`.

Compose version values are generated as an `app-version.properties` resource read by `AppVersion`, not as Kotlin source. `packComposeAssets` caches only the static asset outputs excluding `files/changelog.md`, and `prepareComposeChangelog` writes the generated notes alongside them so a new release notes file does not repack every sprite. The Compose Android asset copy task writes under `generated/composeAndroidAssets` instead of `generated/assets`, because the Android asset merger otherwise includes the same 51,000 files twice and exceeds the unit test APK zip entry limit.

### The UI tests run in three processes

On four cores (28 December 2026) `:composeApp:jvmTest --rerun` took 418 seconds in one process and 158 to 170 in three, and passed ten times out of ten. The count follows the machine: one less than its cores, between 1 and 3. `-PtestForks=1` runs them in one. A test class must not depend on another class or write a file another one writes. `ScreenshotTest` is one class, so `-Pscreenshots` gains nothing.

### Page tests run on the UI thread

In 2 of 8 suite runs with three processes a page test failed with "LayoutNode not found in RectList" (`CarePagesTest`, `MintActivityTapTest`), and the tests went back to one process. The cause, read in the source of Compose 1.12.2 (REP-317) and shown by `UiThreadTest` failing without the rule: a layout change starts a 16 ms timer (`RectManager.scheduleDebounceCallback`) that fires on the desktop's UI thread, whatever `coroutineContext` the scene has. The end of the frame normally cancels it. When a layout takes longer, as on a busy machine, the timer tidies the list of positions while the test's own thread is still using it. So every test that draws an `ImageComposeScene` has the `UiThread` rule, which runs the test on that same thread: the timer then waits its turn. `UiThreadTest` fails when a test lacks the rule, or when the timer runs on another thread. The phone has one UI thread, so the app itself is not affected.

### World page tests wait in real time

`kecleonsOneShopSellsWhatIsTapped` failed once on GitHub (28 December 2026, "no control says Buy for") on code that had passed there minutes before. It did not fail again in 8 local suite runs or in repeats of the test alone, so the cause is not known. As a precaution the page's coroutines stay on the test thread, a control is waited for up to 10 seconds, and a failure lists the controls on screen. If it fails again, start from that list. Later that day three release runs failed checks in this class made right after a tap (a restart not yet applied, a type filter not yet applied). Those two now wait up to 10 seconds for the state before checking it. They passed here under load, so the cause on GitHub is still not proven.

### Files the guards read are test inputs

Some tests read files Gradle does not see: Android source and pictures, `assets/`, the asset list. Until they were declared, a banned date format added to `androidApp` left `:composeApp:jvmTest` up to date and the gate passed without running the guard. A new test that reads a file from disk adds it to `guardedFiles`.

### Budgets fail when they are too high

A caption, token or comment budget above the real count lets new ones in unseen, so the guards fail in both directions and when they find too few files. `copy-budget.txt` holds the long captions each UI file had on 26 December 2026; it can only fall (`python3 tools/checks/captions.py update`). One exception: `base/CookingLibraryUI.kt` has 4 for the food safety limits (cooking temperatures and the thermometer check), which must not be shortened to fit. The saved picture `home-rewards` is drawn five minutes after the reward: before that the buddy reacts for 2.2 real seconds, so the picture depended on the speed of the computer.

### SharedPartsTest counts taps, dividers, pop-ups, dates, timers and game sessions

A hand-made row cannot be recognised from its text, but it always holds a raw `.clickable`, so that is what is counted. A real new need for one (a drawing the player taps) raises the line in `shared-parts-budget.txt` by hand, with the reason in the pull request. `UPDATE_SHARED_PARTS=1` with `--tests "*SharedPartsTest*"` only lowers it.

### DashCopyTest exceptions

App text uses no en or em dash. The unit converter's lone em dash for "no value" stays (owner, 26 December 2026), and `RecipeImport.kt` names both dashes to read web pages. The test skips lines with `Regex(` or `.replace(`, which read text and do not show it, and does not see text joined from single characters or raw strings over several lines.

### TrapReelTest run only by name

The trap reel renders about 80 seconds of frames, so `jvmTest` leaves it out unless it is named with `--tests app.pokeplan.ui.launcher.TrapReelTest`.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/AnimatedSprite.kt`

### Mystery Dungeon sprites share one pixel size

`pixelScale` fits a 32 pixel frame (`PMD_REFERENCE_PIXELS`; seven in ten sheets are this size or smaller) into the space for Mystery Dungeon sprites, as the games do, so a Weedle stays smaller than a Snorlax and only bigger sprites step down to fit.

### Animation source precedence

`animations()` reads the Black/White table first and the Mystery Dungeon (SpriteCollab) table on top of it, so the Mystery Dungeon style sprite wins where one exists.

### SpriteAction plays and stand-in

Each `SpriteAction` is one SpriteCollab animation folder under `assets/pmd`. `plays` is how many times a one-off runs before it hands back to idle, and 0 loops it. `stand` names the action used when the form lacks that row.

### Side-facing sprite rows face right

The side rows of a SpriteCollab sprite (`WALK_SIDE`, `IDLE_SIDE`) face right, and the UI mirrors them for left.

### No non-shiny stand-in for a shiny

`actionAnimation` returns a shiny form's action only if the shiny recolour exists, because the regular colours on a shiny would look like a different Pokémon for the length of the action.

### AnimatedSprite action contract

`AnimatedSprite` plays the `action` animation at the idle animation's size. `SLEEP` loops. A one-off (`HOP`, `EAT`) runs its `plays` and then calls `onActionDone`, and a new `actionKey` plays it again. A form without that animation stays idle and calls `onActionDone` at once. With `animate` off (Reduce motion) it shows the first frame.

### Sheet state is paired with its name

`AnimatedSprite` keeps a loaded sheet as a pair with its name, so a sheet still being read can be told from one that is missing.

### Sheet state is replaced when the name changes

The sheet state is reloaded whenever the sheet name differs, not only when empty, because after an evolution the same sprite shows another form and the held sheet is the old form's.

### Only the pick for the current request is used

`AnimatedSprite` uses a stored pick only if it matches the form, shiny flag and action asked for now, because the previous pick stays in the state for a moment after a change.

### Empty box while the animation sheet loads

While the animation sheet is being read, `AnimatedSprite` draws an empty box rather than the still sprite, because the still sprite is in another art style and would flash first.

### Actions draw at the idle sprite scale

Every `SpriteAction` draws at the idle sprite's scale, so the Pokémon never changes size when it lies down, eats or hops. Hop frames are taller than idle ones (they hold the jump), so the top of a jump may reach above the box.

### Sheet decodes are shared

Several sprites asking for the same sheet share one decode. The map of pending reads and the cache are touched from the main thread only; the decoding itself runs off the UI dispatcher.

### Head points

Head positions come from SpriteCollab's offset images (`assets/pmd/heads.tsv`, built by `tools/sprites/fetch_heads.py`). The sideways offset is stored doubled so a half pixel stays whole. A form without a row has no head point and its bubbles use a height guess.

### Rows a form may lack

A form without diagonal rows walks the straight row. The hurt rows are the games' two frame Hurt animation facing down and right; a Pokémon facing away shows the front one.

### Animation stops in the background

A stopped Activity keeps its composition, so sprites animate only while the app is in front. Without that gate every visible sprite would keep waking the CPU with the screen off. Coming back restarts from the first frame.

### Cosmetic variants use their own PMD art when it exists
`assets/pmd/variants.tsv` gives each cosmetic look SpriteCollab has drawn an id of its own (30000 up, so it never meets a form id), and the sheets, portraits, heads and credits are filed under it like a form's. A look without PMD art, or a shiny look without a shiny sheet, keeps the PokeAPI still of that look, which is not animated: the species animation would show the plain form, and the regular PMD sheet would show a shiny as not shiny.

### Stand-in art
`assets/pmd/standins.tsv` lists the forms that look the same as another and have no PMD art of their own (Own Tempo Rockruff, totems, Power Construct Zygarde, Minior's other meteors). It is an explicit list: a form that looks different never borrows art.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/App.kt`

### Place names are fixed for external entry points

The `Place` names ("PLANNER", "FOCUS", "CARE") are named by widgets, shortcuts and notifications, so they must keep their spelling when screens move.

### Module screen-lock timestamps

`moduleUnlockedAt` and `moduleLeftAt` hold, by module name, when each module behind the screen lock was last opened with it and last left (epoch millis). They are used by `ScreenLockGate` in `screens/ModuleGate.kt`.

### Cry gain is shown against the loudest

`AppModel.cry` shows a voice's gain against `CryVoice.LOUD`, because the player has no headroom above full volume. A default cry in a story therefore plays a sixth under the Sound level and a loud one at it.

### mintStartTo is read once

`AppModel.mintStartTo` holds the account a "Pay card" action asked the Activity screen to send money to. The Activity screen reads it once and then clears it.

### linkPersonTab indexes

`AppModel.linkPersonTab` is the tab index of a Link person screen: 0 Overview, 1 Profile, 2 Notes, 3 Follow-ups.

### Quick-add drafts live in memory only

`AppModel.quickAddDrafts` keeps the unsent words of each quick-add box, keyed by where it files, while the player visits another screen and returns. They are in memory only, never saved.

### Calm break survives leaving the screen

`AppModel.calmBreakStartedAt` and `calmBreakSeconds` hold a calm break in progress (start in epoch millis, length in seconds) on the model, so leaving Care's screen for a moment does not lose it.

### addTaskRequested

`AppModel.addTaskRequested` is set by the widget's "+" and the app icon's "Add task" shortcut. The Planner then opens on Today with the keyboard up.

### sharedText is typed in but not added

`AppModel.sharedText` is text another app shared to PokéLife. The Planner's quick add opens with it typed in but does not add it until the player says so. It is used once.

### openPokemonId is used once

`AppModel.openPokemonId` names a Pokémon the Pokémon tab should open on (the buddy's level chip on Home, the widget's chip). It is used once.

### openParty is used once

`AppModel.openParty` is set by the "Party" shortcut so the Pokémon tab opens on the Party page. It is used once.

### reflectJournal is read once

`AppModel.reflectJournal` is set by Care's "Write" quick action so Reflect opens on the journal instead of the diary card. It is read once and then cleared.

### worldTeamDungeon is UI only

`AppModel.worldTeamDungeon` is the dungeon the World team editor is choosing a team for. It is UI state only, never saved. Null means the team's own dungeon, else the next one to explore.

### worldNow

`AppModel.worldNow` is the clock World's screens read. It is the store's clock, refreshed every few seconds while a World screen is open, so lists that depend on the day or a brew follow it.

### playedHatches is per run

`AppModel.playedHatches` holds the ids of Pokémon whose hatch already played in this run, so one still waiting for its OK plays only once.

### celebratedAt

`AppModel.celebratedAt` records when the buddy last celebrated an event, so opening Home again does not repeat the celebration.

### Reminder Done refreshes module records

`AppModel.tick` calls each module store's `sync()` because a reminder's "Done" may have changed a module's records while the app is open. The game's own save is picked up in `store.tick()`.

### tickClock settles nothing

`AppModel.tickClock` only moves the clock. It is for the launcher, which shows the time and settles nothing because the app owns the save.

### focusTab is false on desktop and web

`App`'s `focusTab` is false on desktop and web, because strict focus makes no sense there: people work in other windows.

### Heal change callback leaks nothing

`onHealChanged` receives the settings' reminder times only through the data. Nothing else leaves Heal.

### Mint change callback is local

`onMintChanged` is for the host's own reminder code only, which looks inside the records. Nothing is sent anywhere.

### Link change callback is local

`onLinkChanged` is for the host's own reminder code only, which looks inside the records. Nothing is sent anywhere.

### Initial data is reported too

`App` calls `onDataChanged(store.data)` once at start as well as after each change, because the state the app starts in counts too: a focus session already running keeps the screen on.

### System bars match the header

The header colour continues under the status bar, and the tab bar wears it under the system navigation bar, so the system bars match the app instead of showing the page colour. The keyboard lifts the whole column. Wide windows keep the page a phone-width column and move the tabs to a side rail.

### Tabs keep their scroll position

The tabs crossfade in `ScreenSwitch`, and each keeps its scroll position while another tab is open.

### Feedback and undo bars stack

`FeedbackHost` and `UndoBar` are stacked in one column, so neither hides the other.

### Tab label text scale capped at 1.25x

The tab labels cannot grow with the system text size without being cut off, so their text scales up to 1.25x only, and the icons and touch targets carry the rest.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/AppBackdrop.kt`

### Page backdrop sits under a veil

`AppBackdrop` draws a scene or dungeon town behind every screen under a veil of the page colour, so the text on top stays readable.

### Long background groups start closed

Background choice groups start closed unless the chosen background is in them, because only an open group draws its pictures.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/BackHandler.kt`

### App-wide BackHandler wrapper

Compose's own `BackHandler` is deprecated in favour of `NavigationBackHandler`, which needs a state object. The app's `BackHandler` wraps it and keeps the old call shape `BackHandler(enabled) { ... }` so every screen stays a one-line call.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/Background.kt`

### Background cache key may change

In `PixelBackground` the `name` key may change under the same composable, so the loader starts from what is cached for the new name and never shows the old name's image.

### Wallpaper frame is cropped

The box wallpapers carry a 2 pixel frame. `PixelBackground` drops it so the tiles run together, and mirrors every other tile.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/BitmapCache.kt`

### BitmapCache eviction rules

`BitmapCache` holds decoded pictures by name up to `maxBytes` of pixels (width x height x 4). Beyond that the least recently used are dropped and re-read on demand. A missing name is cached as null so it is not re-read every frame. The newest picture always stays even if it alone exceeds the limit. It is for the UI thread only.

### Per-kind cache budgets

`CacheBudget` gives each kind of picture its own cache budget, so a big scene cannot push every sprite sheet out.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/Cries.kt`

### SfxPart, the one volume rule

Each `Sfx` says what it is, and that decides its volume, so no screen has to choose. MENU (the cursor and accept beeps) is always at TAP_GAIN. RESULT (what happened in a game or an app: a win, a find, a level, a hit) is always at normal volume, also through `AppModel.tap`; before, the region games played their fanfares through `tap` and they could hardly be heard. TOUCH is for clips that do both: `SELECT` ticks a switch quietly through `tap` and marks a finished task at normal volume through `effect`. A clip that repeats by itself or while a key is held is not a result, however well it fits: Rescue Base ticks a new floor and a held level key with `SELECT`, because a fanfare at normal volume would play over and over.

### CryPlayer platforms

Each platform provides its own `CryPlayer`: Android uses MediaPlayer and the web an audio element. The desktop build has none, because the JVM cannot play Ogg without extra libraries.

### CryPlayer never throws

`CryPlayer.play` and `effect` never throw: a missing file is silent.

### playVoiced default

`playVoiced` has a default that plays the cry as recorded, so `play` stays the one method every player must implement. A player that cannot shift pitch or speed uses it.

### Evolution clip

`Sfx.EVOLUTION` is the first 6.5 seconds of the games' evolution music, faded out ("What? it is evolving"), not the healing jingle. It streams.

### Notification sound is not played by the cry player

The notification sound is not played through `CryPlayer`: the notification channel needs it as `res/raw/pokelife_notify.ogg` (the same clip as `assets/sfx/reminder.ogg`). `assets/sfx` also keeps pokemon-center, drawer-open, drawer-close and timer-done for later, and the build does not bundle them.

### Trap sound order

The trap sounds are Red Rescue Team's and play in the game's order: the spring sound when any trap triggers, then the trap animation's own sound, then the status sound.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/CryVoice.kt`

### Gain is shown against LOUD

A `CryVoice.Voice` gain is relative to a cry at its default level (1; `Condition.LOUD` is 1.2). The player has no headroom above full volume, so `AppModel.cry` shows a gain against `CryVoice.LOUD`.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/DayBackground.kt`

### DayBackground palette rule

DayBackground paints the page behind every screen as a pixel-dithered gradient whose hue follows the time of day (peach dawn, mint morning, cream afternoon, rose dusk, blue-grey night). The light tones stay pale so the dark text on them is always readable; only the mood changes. In dark mode the same hues are pulled down to deep navy so the light text stays readable.

### DayBackground dark mode has no dither

On the dark page DayBackground draws a smooth, quiet gradient instead of the Bayer dither, because the ordered dither reads as noise against a dark ground; the dither belongs to the light page only.

### DayBackground bitmap cache key

The dithered bitmap is cached under a key built from the rounded top and bottom colours, because the colours drift slowly through the day; rounding keeps a handful of pictures (the cache is cleared past six) instead of one per minute.

### Dither built outside the draw pass

The dithered background is built once per size and palette step and cached. A whole screen dither is thousands of draw calls and would be redone every time the Canvas redraws.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/Ease.kt`

### Ease curves

Ease is the app's one set of easing curves and the platform default easings are not used. They are tuned by feel, so a change is made in Ease alone and everything follows. Smooth is for almost everything, Out for decorative entrances, Spring for things that pop (a tiny overshoot) and InOut for symmetric moves and loops.

### Modifier.entrance has no blur

The entrance effect (rise 6 dp while fading in over 280 ms on Ease.Smooth) deliberately uses no blur, because the art is crisp pixels and a blur would smear it. It happens at once under Reduce motion.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/Feedback.kt`

### Feedback bar

The app tells the player how something went (saved, earned, did not work) in one place: a single line in one bar pinned above the tabs (FeedbackHost), the same on every screen. A screen says it once with AppModel.say when it happens, or keeps it up while it holds with Report, and never draws its own message box. Rich reward moments such as an egg hatching or a level up keep their own scenes; the bar is for the sentence that goes with an ordinary action.

### Feedback bar shows one line

FeedbackHost shows at most one line at a time, the newest, but an error is not replaced by a plain "Saved." arriving at the same moment.

### Feedback sticky and timed lines

A sticky feedback line is taken down by whoever put it up (Report on dispose); a timed one takes itself down after its kind's duration. The serial number identifies the line so a timer cannot remove a newer one that replaced it.

### Room under scrolling pages

Scrolling pages leave room equal to the height of the feedback bars below their last row, so a bar never sits on a key that cannot be scrolled clear.

### Background save failures

The line shown when a background write keeps failing is generic and names no record.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/Foreground.kt`

### rememberInForeground

A stopped Android Activity keeps its composition, so a `while (true)` loop inside a LaunchedEffect would keep waking the CPU in the background. A loop that only paints or polls for the screen must therefore run while rememberInForeground is true.

### rememberRunningSeconds

rememberRunningSeconds advances one frame callback at a time and none while not running, carrying on from where it stopped. Read its value inside a draw or layout block (`{ seconds.value }`) so each frame redraws or re-lays-out instead of recomposing the whole screen.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/Portrait.kt`

### Emotion.stand fallback faces

Emotion.stand lists the faces to try in turn when a form has no portrait for the requested emotion, because about a third of forms have only a Normal face; the last resort is Normal.

### portraitCredit

portraitCredit returns who drew a form's SpriteCollab portraits, because the CC BY-NC 4.0 licence asks for credit; it is null when the form has no portrait.

### Portrait shiny rule

A shiny shows only its own SpriteCollab recolour; the regular colours would be a different-looking Pokémon, so a shiny without its own portrait falls back to the still Sprite.

### Portraits are never resampled

The portrait square is a whole number of sprite pixels, and the placeholder shown while the sheet decodes uses the same square and frame.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/RewardText.kt`

### Acquisition kinds

How a new Pokémon came to the player decides the scene and the words (owner, 8 November 2026: not everything is an egg). Only Plan's eggs, a visitor's gift and anything unrecognised hatch from an egg; Care's friends wander over, Heal's are found on a route, Mint's are catalogued by Ledger Research, Base's settle into the habitat and Link's come by postcard.

### acquisitionOfSource

acquisitionOfSource infers the acquisition from a reward-log source text because the log keeps no Origin beside it: "Care: a routine" arrives, "Care: made a friend" is an egg, and the Heal and Mint log prefixes map to field and ledger. Changing a source string changes the scene shown.

### Reward.describe source

Reward.describe writes one short line per reward in the voice of the old games' text boxes. It takes the reward log entry's source so that what World gives (a recruit, a legendary) is not said to hatch.

### Reward headings

The heading says in words why a reward was paid. The saved source string is never changed, and a module's entry names only the module, never the record behind it.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/Scene.kt`

### isGroundMap

isGroundMap is true for a background that is a ground map of the Mystery Dungeon games ("map:" names) or a Friend Area, which are pixel art with a grid of their own, as opposed to a stock scene photo; callers draw them crisp and not smoothed.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/Sprite.kt`

### orNull

orNull returns null when a load fails (missing or broken file) but passes a CancellationException on. If it were caught, a page left before its sprite was read (Next in the Pokédex) would cache that sprite as missing for good.

### Sprite produceState seed

Sprite seeds its produceState from the animation and sprite caches so that a list being scrolled does not flash the still sprite before the Mystery Dungeon sprite arrives.

### Assets decode off the UI dispatcher

Decoding in the composition coroutine made screens with many new sprites (Pokédex, PC, Town) drop frames.

### Items without an icon

Mega Stones and form items have no icon in the sprite set, so they show the form they unlock.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/UiSound.kt`

### TAP_GAIN

TAP_GAIN is 6% of the Sound effects volume because the owner found 10% still loud and 3% not audible at all; 6% is heard in a quiet room and never over a game sound. `Sfx.gain` is the only place it is applied.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/world/WorldContests.kt`

### contestSound

`contestSound` gives an act at most one clip, the biggest news first, and nothing when there is no news; then the Pokémon's cry is heard in its place. An act lasts 0.9 seconds and the player keeps three sounds at once, so a cry and a clip for each of four acts ran into each other.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/updates/Updates.kt`

### Why the release, not a store or a server

The app is installed from the repository's GitHub releases, so the updater reads them rather than adding an update
server, an account or a store listing (the repository is public; the app holds no token). The rolling release's
manifest is downloaded first because the API's unauthenticated limit is shared per IP and the manifest is tiny; the
release API is the fallback for a release built before the manifest existed, and it reads the version and build from the
release title.

### The rolling release names the version; the version's own release is installed

Patches can only be made from the exact APK a phone has, and builds of one version (or every merge's rolling build)
would make that base unguessable. So the updater installs the version's own APK: it reads the rolling "latest" release
only to learn the newest version, then reads `releases/download/vX.Y.Z/update.json` for the target and its patches, and
keeps using that version's release as its base. A rolling build that is later than the versioned one is not offered,
which is fine because the repository bumps `VERSION` for every shipped change.

### A small patch instead of the whole APK

Only the dex files, the signing block and the ZIP central directory change in an update; the 30,000 sprite, cry and map
entries are byte-identical. `Patch.kt` parses a patch that copies those unchanged ranges from the installed APK
(`applicationInfo.sourceDir`) and carries the changed bytes, then checks the rebuilt APK against the manifest's size and
SHA-256. The format is a byte stream of COPY and LITERAL ops, gzipped, written by `tools/update/make_patch.py`; the
applier only verifies the target size, and the SHA-256 check (in `AndroidUpdates`) is what makes a wrong base or a
damaged patch safely fall back to the full download. Measured: 4.5 MB for the next version, about 17 MB after five
versions, against 116 MB.

### A newer build number of the same VERSION is still an update

`versionCode` comes from `VERSION` alone, so every build of a version shares it and Android accepts the reinstall while
keeping the data. So an update is a higher version, or the same version with a higher build number (which is how a
rebuild of the same version, e.g. a local dev build being replaced by the release build, still installs). The size and
SHA-256 come from the manifest and are checked before the installer opens; a release without a checksum (the API
fallback) is still installed, over HTTPS.

### Release title and asset name are a contract

When a release has no update.json, the app reads the GitHub API and parses the build number from the title "Latest build (vX.Y.Z, build N)", and expects the APK asset to be named pokeplan.apk.

### Malformed checksum means damaged

A present but malformed SHA-256 means a damaged manifest, not an old release without one. A malformed patch entry is dropped while the full download still works.

### Free space margin for installs

An install needs about two more copies of the APK free plus a margin, because the installer copies the file into its session before writing the app.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/base/Base.kt`

### tickChore undo

tickChore marks a chore done from any list and offers to take it back, because a tick on the overview or on an overdue chore leaves no row in the list from which to undo it.

### tickMaintenance undo

tickMaintenance records a schedule's work as done and offers to take it back: the record goes and the schedule returns to its date, and nothing is paid twice.

### baseSubtitle privacy

The line under the household card in Modules shows how much waits today, or what the module is for, and never a private word of the household, such as a chore or item name.

### Supply quantity unit

A quantity of exactly one drops the trailing s of a plural unit ("1 bottles" reads wrong) only when the unit is longer than three characters, so short units such as kg or L, which have no s to drop, are left alone.

### inDueTab

The Due tab lists what waits plus chores done or skipped today, so a tick can be taken back on the screen where it was made.

### warranty edit state

In the asset detail screen the `warranty` state holds the id of the warranty being edited, the empty string for a new one, and null when none is being edited.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/base/HouseView.kt`

### SPRITE_BOX_PX

SPRITE_BOX_PX is the box a Pokémon is drawn in inside the house: a frame of up to 48 art pixels, and the Pokémon stands on the bottom edge of the box.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/care/Care.kt`

### Care navigation back

In Care the header stays put and only the page under it changes; Back from a place goes to Today, and Back from Today goes to the module list.

### RoutineLine day

RoutineLine takes the day it is ticked for, which is today or yesterday; ticking yesterday only records the routine and never pays.

### Routines Yesterday tab

The Routines list can tick yesterday for a day that slipped by; it only records the routine and never pays.

### Calm break left open

A calm break whose elapsed time exceeds its length by more than 600 seconds (the screen was closed and reopened much later) is dropped and not paid, instead of paying a break that was not actually done.

### Diary card day

The diary card can be opened for any day up to today, so a forgotten day can be filled in and an earlier card corrected.

### Diary card urges

Taking an urge off the diary card is rare and asks first; cards already saved keep that urge.

### Care screens redraw on careData

A bare read of `model.careData` in a composable subscribes it to Care's observable state, so the screen redraws when Care changes; the `model.care` store queries used beside it read plain fields and would not trigger a redraw on their own.

### Care screens redraw on careData

A bare read of `model.careData` in a composable subscribes it to Care's observable state, so the screen redraws when Care changes; the `model.care` store queries used beside it read plain fields and would not trigger a redraw on their own.

### Journal draft in the model

The half-written journal entry lives in the app model (model.journalDraft), not in the screen, so leaving the screen or a tab and coming back finds it still there.

### Journal draft persistence

The journal draft is also saved to Care's own save about 1.2 seconds after the player stops typing, so it survives the app being closed.

### Journal writtenAt

In the journal screen `writtenAt` is null when the entry was written just now; otherwise it holds the chosen moment of the entry.

### Care screens redraw on careData

A bare read of `model.careData` in a composable subscribes it to Care's observable state, so the screen redraws when Care changes; the `model.care` store queries used beside it read plain fields and would not trigger a redraw on their own.

### Care screens redraw on careData

A bare read of `model.careData` in a composable subscribes it to Care's observable state, so the screen redraws when Care changes; the `model.care` store queries used beside it read plain fields and would not trigger a redraw on their own.

### Mood row box

The mood row uses the same dialogue box as the Quick actions box under it (a TextBox), because a form box sits 16 dp inside its frame and made this row look tighter than its neighbours.

### Links carry no journal text

Records tied to a journal entry store only ids and show it as "Journal entry" with its date. A memory started from an entry carries its day only.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/care/CareDream.kt`

### Dream visit versus Care Play

In Dream a dreamer (a visitor) is visited or played with right on the scene (the visit scene), while Care Play, below it, is for Pokémon the player owns.

### CareDream timeWith state

In the Care Dream screen, `timeWith` is null while Care Play is closed. Otherwise it holds the id of the Pokémon Care Play opens on, and the empty string means the buddy.

### Dream spot coordinates

The four Dream spots for dreamers are fixed positions given as shares of the scene (x, y of the sprite's bottom centre), not pixels. The buddy always takes the centre.

### Dream and Calm scenes

Dream shows only the lead, asleep until touched. The hot spring, its visitors and Care Play belong to Calm.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/CalcEngine.kt`

### CalcEngine rules

The Pokégear calculator reads `+ - × ÷ ^`, brackets, a unary minus, `%`, `!`, scientific functions, `pi`/π and `e`. A percent after a number alone is a hundredth (`50%` is 0.5); after `+` or `-` it is that share of what came before (`200 + 10%` is 220), as on a shop calculator. Numbers are Double and the answer is shown rounded to 12 significant digits (so `0.1 + 0.2` shows 0.3); that is the precision policy and nothing claims more. Errors (divide by zero, domain errors such as `sqrt(-1)`, overflow, unreadable input) are reported in words and never produce NaN or Infinity as an answer.

### CalcEngine formatSignificant exponent fix

log10 can round up just below a power of ten (999.9999999999999 gives 3), which leaves the mantissa one digit short. The formatter then takes the mantissa again one exponent lower.

### CalcEngine expression percent flag

`expression()` returns the value and a flag saying the last term was a bare percentage, so that `+ 10%` or `- 10%` means a share of what came before rather than a hundredth.

### CalcEngine implicit multiplication

A number straight before a bracket, a constant name or a function is a product: `2(3)` and `2pi` multiply.

### CalcEngine exponent literals

A number like `2e3` is read as an exponent only when digits follow the `e`, so `2e` stays the product of 2 and the constant e.

### CalcEngine trigonometric zero

`sin(180°)` is about 1.2e-16 in floating point, so a trigonometric result with magnitude below 1e-14 is shown as exactly 0.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/Currencies.kt`

### Currencies.rate manual rates

A rate the player typed by hand wins only when one of the two currencies is the home currency and the other has a manual rate; a manual rate is units of that currency per one unit of home. Otherwise the reference rates through the dollar are used. The result is null for an unknown currency or a rate that is not a positive finite number.

### Travel.estimate inputs

`referenceRate` is foreign units per one home unit; `quotedRate` is the rate the player was offered in the same unit (null uses the reference). The home cost at the quoted rate gets `feePercent` on top and then `feeFixed` in home currency. The reference rate is only an estimate, since banks, cards and changers each use their own.

### Board rows

A currency appears once: picking one already on another row swaps them. Every row is equal and the top row is simply the home currency. The last row cannot be removed.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/Everyday.kt`

### Everyday.savings contribution timing

`Everyday.savings` grows the start amount at the annual percent compounded `perYear` times a year, and adds `addEach` at the end of every period.

### Everyday.money formatting

`Everyday.money` always shows two decimals without a locale, because common Kotlin has no locale number formatting to rely on.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/Gear.kt`

### Gear reactionFor

`reactionFor` returns a pair: (true, item id) when the reaction picture is an item icon, or (false, Pixelarticons glyph name) when it is a glyph.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/GearCalculator.kt`

### Calculator behaviour

The Pokégear calculator shows the result as the player types, but an error only after `=`, and says what is wrong. The calculator history is off until the player turns it on and stays on the device. Nothing in it pays or records anything else.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/GearClock.kt`

### World clock conversion date

The World clock converts a typed time using today's date, so the answer follows the summer time in force now rather than a fixed offset.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/GearCurrency.kt`

### Currency tool refetch window

The reference rates change once a working day, so a copy fetched within `RATES_REFETCH_MS` (6 hours) is not fetched again on every opening of the tool; Refresh always asks.

### Currency fee input

A fee field whose text is not a valid non-negative number is reported as such and leaves the saved fee as it was; it is never turned into 0.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/GearEveryday.kt`

### Everyday sums input

Text in an Everyday sums field that is not a number is reported under the field and gives no answer; it is never read as 0 or as the field's default.

### Everyday sums, Dates

Its fields take letters, because a date may be typed as "14 Feb" or "tomorrow" and a number keyboard has no minus on some phones.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/GearField.kt`

### Sound meter level floor

Readings at or below -119 dB full scale (silence is -120) are left out of the quietest, average and loudest, so changing the offset moves those figures together with the live reading.

### Sound meter spectrum bands

The spectrum is drawn as 24 bands whose bin ranges follow a squared curve, so the low pitches are not squashed into a few pixels.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/GearLight.kt`

### Flashlight SOS limits

The SOS signal only starts on request after a warning, only on the torch, never with Reduce motion on, never faster than one change in 250 ms and for at most five minutes (`Sos.MAX_MS`). Leaving the flashlight tool turns the torch off, and the torch state shown is the hardware's, so another app switching it shows here.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/GearRandom.kt`

### Picker skip last pick

The pick to skip is read before the roll animation starts, because the animation puts other names on screen (`shown`) and would change what counts as the last pick.

### Coin flip animation target

The coin turns four whole turns from the last whole turn, plus a half turn for tails, so it always ends showing a face rather than on its edge.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/GearTime.kt`

### Timer tool tick loop

The timer face ticks twice a second only while the app is in the foreground, because a stopped Activity keeps its composition; the timers' alarms ring on their own, and a timer that ran out is marked finished once.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/Geo.kt`

### Geo accuracy

Distances and bearings treat the Earth as a sphere, which is good to about half a percent.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/Light.kt`

### Sos.MAX_MS

The SOS signal stops by itself after five minutes, so a forgotten SOS cannot drain the battery.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/Qr.kt`

### QR generator scope

The QR generator follows ISO/IEC 18004 in byte mode, versions 1 to 10 and error correction L, M, Q or H, written from the standard so the QR tool needs no library and works on every platform. It holds up to 271 bytes at level L (version 10) and the screen draws it with a quiet border.

### Mask scoring

The format area is reserved but left light while masks are scored, as the standard and reference encoders do.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/TimeFormat.kt`

### formatTimer rounding

The timer shows whole seconds rounded up, so a timer with 400 ms left shows 0:01 and 0:00 only means it has ended.

### formatStopwatch truncation

The stopwatch cuts to hundredths instead of rounding, so the shown time never runs ahead of the real elapsed time.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/UnitCatalog.kt`

### UnitInfo id and conversion functions

`UnitInfo.id` is `category:symbol`. It is what favourites save, so it must stay stable and never be a translated label. `toBase` and `fromBase` are functions, not factors, because temperature and fuel economy are not a simple multiple of a base unit. `note` flags units that are easy to mistake (US gallon vs imperial gallon, decimal vs binary kilobyte).

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/heal/Heal.kt`

### Hydration entry time default

In the hydration form a null time means the drink is stamped now when logging for today and at noon when logging for an earlier day, since no real time of day is known for a backfilled glass.

### GoalKind title without bracketed unit

`GoalKind.title` drops the unit in brackets from the label because the dialogue font has no bracket glyphs, and a label containing one falls back to a different, bold font.

### Heal settings promises

Field Research can only come from a session of `HealRules.RESEARCH_MIN_MINUTES` or more just logged and from the day's first drink; weight, sleep and other numbers never earn anything. Heal never sets a water target; reminders are off by default, at most `HealSettings.MAX_REMINDERS` a day and silent in quiet hours. Erasing Heal records never touches Pokemon, Poke, the Bag, Plan or Care.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/heal/HealHuawei.kt`

### Huawei probe polls every second

The Huawei probe rechecks the readers' state every second while the page is open, because both accessibility readers are switched in Android's settings and pages arrive while Huawei Health is in front, so no callback tells the page when to refresh.

### Screen reading comes first

Owner, 8 December 2026: screen reading is the main way Huawei Health data gets in, so it is listed first and Health Connect is the fallback.

### Three kinds of read

Read only what is new, read every page again, or browse Huawei Health yourself while the app only captures (owner, 22 November and 1 December 2026). A page that cannot be opened can be browsed to by hand.

### No parsing during a read

Captured pages are not parsed while a read is running: pages arrive every second and parsing them all each time froze the screen. Preview and page report are read only and in memory, and the report never shows Huawei's own text.

### Only the newest pages are drawn

A long read keeps up to 150 pages and laying out all their text made the screen unresponsive.

### Button may open Android settings

The button shows whenever Huawei Health is installed, because screen reading switches off after each read and some phones cannot switch it on, so it then opens Accessibility settings.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/BuddyWidget.kt`

### Buddy face size

The buddy's face is 40 art pixels drawn at twice the town's pixel scale so it stays crisp, and its frame hugs it, adding only the frame's own 3 art pixels of room above and below.

### Buddy name box height

The name box is given the frame's height (face plus 3 art pixels of room above and below) explicitly instead of using intrinsic sizes, because the text is measured lazily and intrinsic measurement would fail.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/DungeonFloor.kt`

### restingCells only reachable squares

`restingCells` returns only squares the mover can both rest on and walk to from the stairs. A pocket it cannot leave (a lake in the rock for a swimmer, a hollow in a wall for a ghost) is never a place to start, be warped to or head for, or the Pokemon there would be stuck.

### Path may start off the floor

`DungeonFloor.path` allows the start square to be off the floor, for example a wall a ghost is resting in, and always lets the Pokemon leave it.

### Gust trap landing square

A Pokemon blown by a Gust Trap flies in a straight line until the next square is a wall or water it cannot cross, holds another Pokemon, or `max` squares have passed, as in the games. It lands on the last square along the way where it can rest (not a trap, the stairs or under a widget), or stays at its origin if there is none.

### Ponds kept off room edges

Only a tileset with the full autotile set gets rivers and lakes inside walls and ragged rooms.

### Autotile neighbourhood bit layout

The autotile column for a wall or water square is picked from the 47 neighbourhoods of `tools/tiles/extract_sky_tiles.py` (`blob_masks`). Bits are N 1, NE 2, E 4, SE 8, S 16, SW 32, W 64, NW 128, set where the neighbour is the same; a diagonal counts only when both squares beside it do. Squares beyond the map count as the same, so walls run off the edge.

### Rooms and corridors

As in the games, Pokémon rest and sleep only in rooms, never in corridors where they would block the way, and never on stairs, traps or under a widget. Sight crosses water and monsters but not walls.

### Layout follows the games

Hallways leave a room, jog once half way and enter the next, never diagonally. A trap has room squares all round it so it never sits at a doorway a corridor passes through.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/Forecast.kt`

### Temperature text without degree sign

Temperatures are written `28 C` or `82 F` with no degree sign because the dialogue font cannot draw one.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/GridPage.kt`

### Edit canvas has two spare rows

While editing, the grid canvas is two rows taller than its lowest widget so there is always a free place to drop a widget lower.

### GridEditBar floats over pages

The grid edit bar floats at the foot of the screen over the pages instead of standing in them, so entering edit mode moves nothing. Page- removes the shown page only when it is one of the user's own, and its widgets move to the page beside it.

### Add-page buttons on a second line

The Left+ and Right+ add-page buttons sit on their own second line so their names fit at any text size.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/HostedWidgets.kt`

### Launcher search finds places by name only

`LauncherDestination` lets the launcher search open a PokeLife place by its name or keywords only; no search ever reads a record, so private Care, Heal or Mint content cannot surface in results.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/LauncherModel.kt`

### Launcher data stays on the device

The launcher's rules describe the apps installed on this device, so the app list, pins, hidden apps and moved apps stay on the device and are never synced.

### LauncherApp key

`LauncherApp.key` names an app uniquely (its component and, for a work profile, the profile) and is what pins and hidden apps remember. `removable` is false for system apps, which have no uninstall.

### Launcher page order

`pageOrder` always contains the home page and Today plus up to three of the user's own pages, each of which can sit left of Home or after Today. Only grid mode shows more than two pages. It starts as Home, Today.

### Launch counts only

`launches` stores how many times each app was opened from the launcher, to drive suggestions. It holds counts only, never what was done inside an app.

### Grid null falls back to legacy slots

`grid` is null until the grid is first changed; until then the old `widgets` slot list is converted and laid out as a grid, so users who never edited the grid keep their layout.

### LauncherPrefs grid and stacked layout stay twins

LauncherPrefs holds two layouts of the same widgets: the stacked `layout` and the free `grid`. Once the grid has been changed it is the layout that counts, so a widget added later also goes into its first free spot on the grid, not only into the stacked list.

### Removing a grid widget removes its stacked twin

LauncherPrefs.removeGridWidget removes the widget from the grid and its twin from the stacked layout too, so the two representations never disagree about what is on screen (switching grid mode off must not bring a removed widget back).

### Legacy edge-drag and triple-tap switches still count

LauncherPrefs.action returns the gesture the user chose, or the trigger's usual job. For the edge drag and the triple tap the older on/off switches (`edgeDrag`, `gatherTap`) still apply when no gesture is set: switched off means no action. Old saved preferences therefore keep behaving as the user left them.

### Deleting a launcher page keeps its widgets

LauncherPrefs.deletePage never loses widgets: what was on the removed page moves to the page next to it (the one before, or the one after when it is the first user page). Only the user's own pages can be removed; Home and Today stay.

### New grid widget also enters the stacked layout

LauncherPrefs.addGridWidget puts a widget in its first free grid spot, once only (a widget lives on one page). On Home and Today it also adds the widget to the old stacked layout, so switching the grid off still shows it; a widget on a user-made page exists only on the grid.

### Moving a grid widget between pages keeps its stacked twin in step

LauncherPrefs.moveGridWidgetToPage creates the target page first when it is past the last one, and moves the widget's stacked-layout twin along, so grid and stacked layouts stay consistent.

### Launch counts are halved at a cap

LauncherPrefs.recordLaunch counts each app opening; when any one count passes MAX_LAUNCHES (60) all counts are halved (and zeros dropped), so recent use outweighs old use in the Often used suggestions.

### Launcher reset keeps what the user built

LauncherPrefs.reset restores every setting to a new launcher's start (town, widgets and grid, pages, gestures, weather, battery saver) but keeps what the user built or chose about their apps and place: pinned apps and icons, hidden apps, moved categories, folders, the launch counts behind Often used, and the weather place.

### Page order is saved as a count when it is the usual one

LauncherPrefs.encode writes the page order as a plain page count when it is the default order (Home, Today, then Page 3 and on), as older saves did, and by page name only for any other order, so old and new saves read the same way.

### Launcher prefs decode skips bad lines

LauncherPrefs.decode skips any damaged or unknown line of the stored text instead of failing, so a corrupted or newer preferences string can never stop the launcher from starting.

### Long press on empty space excludes Pokémon

The LONG_PRESS gesture trigger fires only on empty space; a long press on a Pokémon in the town opens that Pokémon's own menu instead.

### Side panel layouts start unset

Panel layouts stay null until the user first changes them, which reads as the Daily life preset.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/LauncherScreen.kt`

### LauncherHost.icon threading

LauncherHost.icon draws an app's icon off the main thread and the host caches it; it returns null when the app has none, and callers must tolerate that.

### LauncherHost.forecast sources

LauncherHost.forecast returns a recent forecast kept on the device when there is one, else a fresh one from the network, and null when there is neither.

### Hosted widget sizing

LauncherHost.HostedWidget shows another app's widget by its Android widget id. On the widget grid the widget is told exactly the room its cells give it (widthDp, heightDp). In a list (heightDp 0) it gets the given width and a height of its own times 1, 1.5 or 2 for size 0, 1 or 2. Only a phone can host widgets; elsewhere it shows nothing.

### pickWidget callback contract

LauncherHost.pickWidget asks the user to choose a widget from the installed apps; onPicked receives its id and is not called at all when the user cancels.

### Hosted widget whose provider is gone

LauncherHost.widgetSpec returns null when a hosted widget's provider is gone (app uninstalled, disabled or being updated). The slot then shows a note instead of an empty space and keeps its place until the user removes it.

### Launcher pays nothing itself

The launcher home screen shows and starts what already pays and never pays anything itself: rewards stay with the app's own stores.

### Launcher only ticks the clock

The launcher's loop only ticks the clock (every second, every 10 seconds in battery saver) and stops when the screen is inactive. A task or focus session is settled by the app, which owns the save; the launcher never settles rewards.

### Town Guardian rotation is read from the clock

The Guardian that visits the town changes each day (see shownGuardian). The rotation is derived from the model clock inside derivedStateOf, so it turns over at midnight without recomposing the town every second.

### Triple tap window

The launcher's gather gesture counts a tap only when it comes within 600 ms of the previous one; a third such tap sends every Pokémon to the main screen.

### App list reveal value

The launcher's app list slides in from the right: the reveal value 1 is fully off screen and 0 is in place. A drag from the edge moves it with the finger; letting go settles it.

### Release velocity units

The release velocity of the app list drag is in screen widths per second, negative towards the open end; the list keeps gliding with it after the finger lifts.

### Launcher page positions

The launcher's page position 0 is Home and -1 the page to its left. Without grid mode there are two pages (Home and Today); on the grid there are up to three more of the user's own, each left of Home or after Today.

### Page derived state

Values such as atHome, current page and visible sides are read through derivedStateOf so the screen recomposes only when one of them changes, not on every frame of a page swipe.

### Town is two screens wide

The launcher town is two screens wide so its Pokémon can wander over to the Today page; only on the main screen can they be touched or meet one another.

### Touches pass through widget pages to the town

The launcher's widget pages are drawn over the town and swallow touches meant for the Pokémon below, so a tap that lands on a widget page is handed on to the town by explicit hit handling.

### Two-finger swipe observed without consuming

The two-finger up and down gestures are watched on the Initial pointer pass without consuming touches, so the town and widgets still receive them.

### Pager layout width

The launcher's page strip is laid out as pageCount screens wide with a fixed measure and placed from the left edge, slid by the page value; a required size would be centred instead and shift every page.

### Home never closes on back

Home is the one screen that must never close: back only steps out of an open sheet, menu or list and never leaves the launcher.

### App icon is square from the host

AppIcon expects the host's icon without the phone's round or squircle mask (the picture is square), cuts it to stair-stepped corners with a one-pixel edge, and shows a quiet placeholder while loading so scrolling never waits on it.

### Icon edge colour cached

AppIcon's border takes the icon's own edge colour so it melts into the picture and only the pixel corners show. The colour is computed once per icon and cached, because scanning pixels on every scroll-in made the list stutter.

### Icon frame filled with edge colour

AppIcon fills the whole stair-cornered square with the icon's edge colour before drawing the picture, so nothing shows through a rounded or transparent corner and no gap is left between picture and frame.

### App list blur support

The app list page darkens the wallpaper always but blurs it only on Android 12 and later, where blur is available.

### PmdVolume

PmdVolume is a ten-block volume control (0 to 10) that says '7 of 10' because the pixel font has no % sign. onDone fires when the finger lifts so the new level can be heard; its text and bar start and end where a menu line's do, and the bar's row is a full Spacing.Target tall.

### PmdVolume first block toggles off

In PmdVolume tapping a block sets that level, but tapping the first block again at level 1 sets 0, so a sound can be switched off without a separate switch.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/LauncherWidgets.kt`

### Cells

Cells gives the widget being drawn its size in grid cells; the stacked layout counts as 4 wide and as tall as it needs. Widgets with a short form use it to choose that form (narrow is under the grid's column count).

### Buddy widget sits flush

Launcher widgets keep the page margin except the buddy widget's portraits, which sit flush against the sides of the screen.

### Hosted widgets get the cells' room

On the widget grid a hosted app widget gets exactly its cells' room with no frame of ours around it, and the provider is told that size.

### Unavailable widget keeps its cells

When another app's widget is gone, UnavailableWidget keeps its cells so nothing moves, until the user removes it (hold, then the X).

### Clock reads the model tick

The clock widget reads the model's seconds tick so the displayed minute stays right; without seconds it derives the minute so it redraws only on a new minute.

### Agenda task rows pay through the model

Tapping a task in the launcher agenda calls model.completeTask, so it finishes and pays exactly like the Plan tab; the launcher itself computes no reward.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/PmdUi.kt`

### PmdBox frame and inset units

PmdBox draws a see-through black panel in a layered frame (pale hairline, blue band, deep line; band thicker at the sides than at top and bottom), every part a whole number of art pixels. Its `inset` is the room in art pixels between frame and content; text lines add 6 more (where the cursor goes), so text sits 9 art pixels in. The frame is drawn in code as UI chrome.

### PmdBox on the widget grid

On the widget grid a PmdBox is as tall as its cells; content that does not fit is cut off inside it, never squeezed, and is centred vertically so the room above and below is equal.

### ROW_X

ROW_X is the room, in art pixels, at the side of a line of text in a PmdBox. Every row (menu line, slider label and bar) starts and ends this far in so rows line up.

### PmdBox frame thickness constants

The PmdBox frame is 1 (pale line) + 1 (band) + 1 (deep line) = 3 art pixels thick at top and bottom and 1 + 5 + 1 = 7 at the sides; TOP and SIDE encode this.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/Town.kt`

### TOWN_CAP

At most TOWN_CAP (24) Pokémon walk the launcher town at once: the buddy first, then the highest levels, so a big collection never slows the home screen.

### townResidents ordering

The town shows the buddy first, then the Guardian, then favourites, then the other Pokémon (LAUNCHER.md 6.1). Inside the last two groups a Pokémon with a sprite sheet comes before one without, then higher level first, up to TOWN_CAP. At most one Guardian walks the town (shownGuardian among guardianIds); the other Guardians stay in their modules.

### Town pixel grid

Every Pokemon in the home-screen town is drawn at one whole-number townScale without smoothing, on one pixel grid, so art pixels never blur or shear. With Reduce motion the residents stand still.

### Town avoid rectangles

The avoid rectangles mark where launcher widgets cover the town: x is in screens (pages) and y is a fraction of the height. A Pokémon prefers to walk elsewhere and never stops, rests or meets under one.

### TownTapper

Widget pages are drawn over the town and would swallow touches, so the launcher passes taps through a TownTapper: its hit function takes a point in the town's pixels and says whether a Pokémon was there. Without it a Pokémon under a widget page could not be tapped.

### Sprite sheets load once

Sprite sheets are read once; until they arrive every Pokémon counts as having one, and the town picks its residents again when they load. So the first frame shows a full town and later swaps in the right order.

### Town finds recompose on counters

Town finds are read inside remember keyed on data.counters, so collecting a find changes the counters and the collected find disappears at once. Dropping that key would leave a picked-up find on the floor until tomorrow.

### Night tint over the whole town

The night tint is one sheet laid over every screen of the town, not one per backdrop, so it reaches the right edge whatever the backdrops' widths.

### Guardian change without a departure

The old Guardian only walks off the edge if it is still owned; with Reduce motion, or while the launcher is off screen, a Guardian change is just a change with no departure or arrival.

### Town spot coordinates

A Pokémon's spot is in fractions of the ground: x runs across the screens (pages), y from the back of the ground (0) to the front (1).

### Walk direction weighs depth

The ground is deeper than it looks: a step in depth covers more screen than a step across, so the walk direction (side, up or down) is chosen from the distance weighed for depth, not from the raw screen offset.

### Scene stroll pace

A scene stroll takes about 7 seconds for the width of the screen, a little quicker or slower for each Pokémon and for a livelier town. It follows TownBehavior.path, a gentle curve that eases in and out, not a ruler line at one speed.

### Floor walk is steady

On a dungeon floor a Pokémon walks each straight run at a steady pace with no ease in or out, as the games' Pokémon do; the eased curve is only for the scene ground band.

### Floor paths off the main thread

The floor path search runs on Dispatchers.Default: two dozen Pokémon setting off together when the home screen comes back must not hold up its first frames.

### Ghost fade only on change

The faint shade while a Ghost is inside a wall is animated only when the target shade changes, and beside the step, never before it. An animation to the value it already has still waits out its whole time, which put a pause before every square.

### Gathering the town

Three taps on the screen call the town together: each Pokémon, after a moment of its own, strolls to the main screen (Home) where it can be touched. Rooted species stay put, and one that already answered a gathering is not sent again.

### Scene towns wrap round

A scene town has no side walls: a Pokémon may walk off one edge and come back in at the other (the position is wrapped after each leg). Dungeon floors have walls and do not wrap.

### Only Home Pokémon are touchable

Only on the main screen (Home) can a Pokémon be touched or long-pressed; while it wanders over the other launcher pages it is scenery with no pointer handling.

### Town accessibility semantics

For screen readers only the buddy, the Guardian and the favourites are exposed, by name and level, with the tap and the long-press menu as actions; the rest of the crowd is scenery so the page does not read out two dozen Pokémon.

### Find-seeking rate

On a dungeon floor, 15 in a hundred long legs (FIND_SEEK_PERCENT) send a non-Guardian Pokémon to the nearest find it has spotted instead of wandering. The value is a starting number to tune.

### Who sleeps at night

A third of the Pokémon sleep at night, always the same ones: the choice is the id's hash modulo 3, so it does not change between runs.

### Crowding gap between Pokémon

Two Pokémon are too close when the gap is the two half-widths (and the two half-heights, a little less since the one behind is only partly covered) plus a quarter of a square. Sprites meet edge to edge at a square's width, so a Wailord is given more room than a Pidgey.

### Holds are released in finally

startleAround holds each startled Pokémon (alert mark, hop, turned towards the source) with a chance in a hundred, at most max of them. Every hold is taken off in a finally, so a cancelled effect never leaves a Pokémon standing for good.

### TownTapper hit test

TownTapper.hit is the launcher's way to a tap on a Pokémon when widget pages are drawn over the town: it takes a point in the town's pixels and says whether a Pokémon was there.

### Town meetings

Two Pokémon that walk up to each other stop and react, as in a Mystery Dungeon town: a greeting (one curious, the other startled), a quarrel (one cross, the other startled) or both startled at once, with matching emote sounds. There is at most one sound every few seconds, none in Reduce motion or while the launcher is out of sight, and each pair meets again after a while.

### Meeting sounds only with the buddy

Each meeting icon has the games' own sound beside it, but only when the buddy is in the meeting, because the buddy is the Pokémon the person is watching. Other meetings are silent.

### TileTown atlas cache key

The composable's key may change (a new scene) under the same instance, so the atlas starts from what is cached for the new key, never the old one's image.

### Weather-graded tiles

The dungeon's weather grades the colours of its tiles (WeatherGrade.kt); the picture shows as it was until the graded one is made, so the town never flashes blank when the weather changes.

### Town map fallback

A town map waits for the game's walkable data and is drawn as a plain scene if it cannot be read.

### Trap effects follow the games

Each trap follows Red Rescue Team: trigger sound, then the animation's sound, then the status sound, each after the last has finished because one player cuts the other off. Warp timing follows `warp_target.c` in pret/pmd-red. Gust picks among directions that have a landing square, because the game can pick a wall and not move, which read as a dud. Poison hurts on the first turn and every tenth after, and a confused Pokémon turns a random way each turn.

### One Pokémon per square

A Pokémon holds both the square it leaves and the one it enters until it arrives. It waits for one moving into or out of the target and swaps only with one standing still; a cancelled step finishes on the nearest square.

### Depth sort

Pokémon are drawn in order of how far down their feet are, with a stable tie break, as the games do. The order is read while placing so a step re sorts without recomposing.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/TownBehavior.kt`

### Restless spell rhythm

Spells of rest and pottering last a while, so the town has a rhythm (a few walk while most rest, and it changes) instead of every Pokémon rolling fresh dice each beat. The time restless is about 15% at the sleepiest, 35% at the default and 70% at the most restless; the Guardian is half as much.

### Per-id spread hash

spread maps an id to 0..1 with a multiplicative hash, so ids that differ in one character still land far apart, and a salt gives each use (temper, pace, bedtime) its own spread. A plain hashCode would make similar ids behave alike.

### Perspective depth factor

The ground is drawn in perspective: a whole step from the back to the front (y 0 to 1) looks about DEPTH screen widths long. Directions and distances are worked out in that looks-like space so a turning walk does not speed up or stretch when it heads towards the viewer.

### Leg heading units

A Leg's heading is in radians, 0 to the right, in the looks-like space of DEPTH, not in raw screen fractions.

### Bend in looks-like space

The curve's bend is applied across the way the Pokémon goes in the looks-like space of DEPTH, then converted back into the ground's fractions, so it bends the same whichever way it walks.

### Partly linear easing

The stroll easing mixes 45% linear with 55% smoothstep so the pace dips at the ends without the feet sliding to a stop.

### Staggered bedtimes

Each sleeping Pokémon lies down at its own darkness between 0.4 and 0.65, so they do not all drop off in the same minute, and the same threshold wakes it in the morning. A third of the Pokémon sleep at night, always the same ones (sleepsAtNight).

### Naps and who may be disturbed

The Slumber trap's nap is timed in turns (3 to 7, `gSleepTurnRange`; 0.350.0), apart from the roaming coroutine, and counts as standing still like a hold, so cancelling a walk part way cannot leave the nap flag on. Anyone asleep or in a nap is not free (`TownLife.free`): startles, meetings, Guardian glances, chirps and weather reactions skip them. A Pokémon that leaves the town is taken off the floor (`TownLife.forget`), so a stale sleeper does not stay as an obstacle. A Pokémon walking to a bed retries up to 3 times when the walk is blocked or an unseen trap is in the way, rather than lying down in a corridor.

### Ground engine pace

Walk speeds come from the Explorers of Sky scripts, with an ordinary walk of 204/256 pixels a frame at 59.83 frames a second over 24 pixel squares, about 503 ms a square, which is also one status turn. Dungeon effects use the Game Boy Advance rate of 59.7275.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/TownChirps.kt`

### Chirp hold released in finally

The chirp hold is taken off in a finally: the effect is cancelled when the town stops being calm, and a hold left behind would keep that Pokémon standing for good.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/TownFloor.kt`

### Floor item columns

FLOOR_ITEM_COLUMNS must list the items in the order of assets/tiles/floor-items.png (FLOOR_ITEMS in tools/tiles/extract_sky_floor.py): each item's index is the column of its floor picture.

### FloorGeometry coordinates

FloorGeometry maps a floor's squares onto the town: tilePx screen pixels a square, screenPx a page, heightPx tall. A Pokémon's spot is the town's fraction (x in pages, y down the whole height) of its feet, a little below the middle of its square.

### restingCell rooms-only flag

restingCell picks a square a mover can stop on and walk away from, avoiding crowded squares if there is room. With roomsOnly it picks inside a room and not a corridor, for a Pokémon that stays put and must not block the way.

### Floor image decoded off main thread

The floor atlas is decoded on Dispatchers.Default, so coming back to the home screen does not wait on it.

### Layers above Pokémon

Pokémon sort by depth within 0 to 1; pick up names, trap effects and weather sit above them.

### Trap status length

Statuses last the games' turn ranges, except poison, which the game holds until cured: the home screen ends it after 21 turns (three damage ticks). Poison does not slow.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/TownGuardian.kt`

### TownGuardianAwe holds are released in a finally

The Guardian-awe effect releases the holds it put on the Guardian and the startled Pokemon in a finally block. The effect is cancelled whenever the town stops being calm (page swiped away, launcher out of sight), and a hold left behind would keep both standing for good.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/TownMap.kt`

### drawInnerCorners tile geometry

drawInnerCorners fills the notch a bay leaves in a wall rim by copying rim-thick blocks (3/8 of the 24 pixel tile) from the wall block of the 3 x 3 tileset: the left or right edge tile without its outermost column (ground colour, because an edge tile expects ground beside it), and that column from the top or bottom edge tile, where the rim of the bay's other side begins. It does nothing unless the tile is 24 pixels. The scale is screen pixels per atlas pixel.

### Inner corner source tiles

In the town atlas the edge tiles sit at left (column 0, row 1), right (2, 1), top (1, 0) and bottom (1, 2). The right edge's rim is x 13 to 22 and the left edge's x 1 to 10. The three pixels of the copied column nearest the ground are the rim's own outline carried on, so no ground-coloured pixel is left at the turn.

### TownMap areas are plain rectangles

A wall or water area in a TownMap is always a plain rectangle at least two squares wide and tall, so its edge tiles come from the 3 x 3 block of the tileset (corners, edges, middle) and need no other rules. Squares beyond the map count as the nearest square inside it, so an area that runs off the screen shows no edge there.

### TownMap.atlas tile layout

The town atlas (tools/tiles/cut_tiles.py) is 6 x 4 tiles: the wall block at columns 0 to 2, the water block at 3 to 5 (rows 0 to 2), and on row 3 the ground tile and its two alternates, which a few ground squares use. The alternate is chosen from the seed, so a town always looks the same.

### TownMap.innerCorners

innerCorners returns a bit per diagonal (CORNER_TL, TR, BL, BR) of a wall square that is open while both squares beside it are wall. The 3 x 3 tile block has only outer corners, so where a bay is cut into a wall its rim has a notch there, which drawInnerCorners fills from the block's own edge tiles.

### TownLayout walk band

TownLayout.WALK_TOP and WALK_BOTTOM are fractions of the screen height between which the town's Pokemon walk; the generated ponds and wall clumps stay clear of that band.

### TownLayout areas keep a square of ground apart

When TownLayout places a wall or water area it must not come within one square of an existing one, so a square of ground always stays between areas.

### alternatesFit

alternatesFit decides per atlas whether each ground alternate (row 3, columns 1 and 2) is close enough to the plain ground tile to scatter over a floor. A few tilesets' alternates are something else (a pit, a patch of water) and would look like holes. It is worked out from the pixels, once per atlas.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/TownQuirks.kt`

### TownQuirks.stays

TownQuirks.stays is true for a quirk that keeps a Pokemon in one place (ROOTED, ASLEEP), so such a Pokemon is set down in a room and not in a corridor that others need to walk through.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/WeatherGrade.kt`

### gradedFor threading

gradedFor works out the graded colours of a big atlas (thousands of points to draw) on Dispatchers.Default, off the main thread. The graded-image cache itself is read and written on the caller's thread.

### ImageBitmap.graded draws points

ImageBitmap.graded sends every colour through the ramp by drawing every pixel of one colour with one call (a tileset has a few dozen colours), so it needs no pixel buffer to write to: it only reads the pixels and draws points.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/WeatherLayer.kt`

### WeatherLayer sheet loading on key change

The weather layer's sheet key can change under the same composable. It must start from what is cached for the new key and never show the previous key's image.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/WidgetGrid.kt`

### WidgetPage

WidgetPage covers the home page (over the town), Today and up to three pages of the user's own (Page 3 to 5), made and deleted in edit mode. Pages are saved by name, and their order (any of the user's own pages may stand left of Home) is LauncherPrefs.pageOrder.

### GridWidget

GridWidget.arg is a folder's name or an Android widget's id. The position is the top-left cell (col, row) and the size is in cells (w wide, h tall); rows grow downwards without end.

### WidgetGrid layout rules

WidgetGrid holds the layout rules of the launcher's widget grid (4 columns, like Smart Launcher's): where a new widget goes, moving one (what it bumps moves down out of the way), resizing between its limits, and turning the old stacked layout into a grid. It is pure, so it is tested without a screen; the screens only draw it and report where a finger dropped a widget.

### WidgetGrid.NOMINAL_COLUMN_DP

NOMINAL_COLUMN_DP (82 dp) is a column's width on a typical phone (a 360 dp screen less its margins), used to size a widget before the grid is on screen to measure.

### WidgetGrid.ROW_DP

ROW_DP (36 dp) is about a twelfth of a phone's width, so the old stacked layout (about 17 rows) fits one screen and a half-width widget is not tall and thin.

### WidgetGrid.settle

settle keeps the given widget where it is; any other widget it overlaps goes down below it, and what that bumps goes down in turn. Widgets are settled top to bottom, so the order they had is kept.

### WidgetGrid.fromSlots

A launcher that has only the old stacked layout (WidgetSlot) gets its grid from fromSlots: each page's widgets keep their order, one under the other and full width, and a widget's old size (Small, Medium, Large) becomes a height between its limits. On the home page the bottom widgets end at row homeRows (16), as they sat at the foot of the screen, with the town between.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/WidgetsPage.kt`

### Widgets page and folders

On the launcher's Widgets page (stacked layout) widgets are listed by area (top of the home page, its bottom, the Today page) with Up, Down, Remove and Add. A folder widget is a labelled folder with its apps; "New folder" makes the folder and its widget together, and the folder's apps are chosen from the long-press sheet in All apps.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/link/ContactImportView.kt`

### ContactImportView off-main-thread work

The contact import reads the address book and matches it against Link on Dispatchers.Default, so a large address book is not a freeze on the main thread.

### LINK value wins by default

When a contact differs, LINK's value stays picked unless the player chooses the phone's.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/link/Link.kt`

### pendingLinkJump

pendingLinkJump holds where the next Link section should open (a search hit or an overview line) and is read once when the section appears.

### openPerson tab index

openPerson takes the person screen's tab as an index: 0 Overview, 1 Profile, 2 Notes, 3 Follow-ups.

### linkSubtitle never shows a record

The line under Link's card in Modules says how many follow-ups are due today, or what the module is for. It never shows a name or a word of a record.

### linkSubtitle reads model.linkData

linkSubtitle reads model.linkData only so Compose observes the save: the store itself is not Compose state, so without that read the due count would not be recomputed when the save changes.

### planTask reads model.data

planTask reads model.data only to observe the save, because model.store is not Compose state and the task's status would otherwise not refresh.

### People filter pinnedKey

The People filter uses "\u0001pinned" as the key of its Pinned choice, a string no relationship category can equal, so it shares the dropdown with the category names.

### Person screen tabs in two rows

The person screen's four tabs (Overview, Profile, Notes, Follow-ups) are shown as two rows of two so no label is clipped at a phone's width or a larger system font.

### Add-a-date form after saving

After saving, the Add-a-date form closes when it was opened from a person's profile, and clears for the next date when it was opened from the Dates list.

### Follow-up reminders

A follow-up can be given a reminder only when it is open and has a due day, and a follow-up handed to Plan is reminded about by Plan alone, so Link offers no reminder for it.

### Shared anniversaries

A couple has one anniversary: with one partner it is shared without asking, with several the player picks.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/link/PersonCard.kt`

### Avatar species 0

Avatar takes a Pokemon species number for a person's picture; 0 means no picture and shows a Friend Ball in the same plain frame. Passing onClick makes it a button.

### SafariPanel reads model.linkData

SafariPanel reads model.linkData only so Compose observes the save and the visit state is read again after a visit.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/mint/AccountList.kt`

### AccountGroup name

AccountGroup.name is the empty string for accounts with no group; the list shows that group under the heading "Other".

### Freshness note stays in account options

"Checked never" is shown in the account's own options beside the key that fixes it, not on every row.

### Ledger walk is remembered

The account list remembers the ledger walk until the records change, so opening a row or arranging does not walk it again.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/mint/Accounts.kt`

### qrFilter

A bare, roughly square QR image (aspect ratio 0.9 to 1.1) is upscaled, so it is drawn with FilterQuality.None to keep its modules crisp; a tall wallet screenshot is shrunk, so it is drawn with FilterQuality.Medium.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/mint/Activity.kt`

### Transaction form payAt null

In the transaction form payAt is null when the record happened just now; the time is read when Save is pressed, not when the form opens.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/mint/Bills.kt`

### BillsView recordKey and recordAccount

In BillsView, recordKey is the occurrence whose small account picker for "Paid, record it" is open, and recordAccount is the account chosen there (the bill's own until another is tapped).

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/mint/Mint.kt`

### mintSubtitle never shows an amount

The line under Mint's card in Modules says how many accounts there are, or what the module is for. It never shows an amount, so the Modules list shows no figure.

### Account detail buttons in two rows

The account detail screen's buttons are laid out as two rows of two so the longest label ("Archive") is never clipped at a large font.

### Receive money edits save at once

The Edit form's "Receive money" section saves an added, replaced or removed picture at once, not with the form's Save button.

### Transfer target choice

A transfer can go to another open account in the same currency. The account shown as chosen is the one saved: if the chosen id is no longer a valid target, the first target is used.

### Bill settlement always offers Undo

Settling a bill occurrence takes it off the list, so every settlement offers an Undo.

### Amount drops under the text at large sizes

When the figure would take over half a row, as with large text, it drops under the text so the payee keeps its name.

### Owed is never shown as money held

A balance on a card or loan is worded as owed so a glance cannot read it as money you have.

### Old section ids kept for links

A second view that is now a pill keeps its own section id so existing links to it still work.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/mint/Plans.kt`

### CreditLine

The statement payment form closes on success: a filled form left open invites a second payment.

### percentToBasisPoints

percentToBasisPoints (Mint Plans) turns "1.5" or "1,5" into basis points (150) by plain digit parsing with no floating point, because Mint never uses binary floats for money or rates. It returns null unless the text is a percentage with at most two decimals.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/plan/DayPlan.kt`

### DayPlan drag Item

The planner drag `Item` carries a task or one of the Plan module's own events (`event`). `start` is minutes after midnight and is null for a task without a time; `minutes` is the length; `day` is where it sits now.

### DayPlan Drag pointer

`Drag.pointer` is the finger position in root coordinates, not the hours' own; `Grid.local` converts it. With `resize` set the drag moves the block's lower edge instead of the block.

### DayPlan drop Target

A drop `Target` is a day, a `start` in minutes after midnight and a length in `minutes`.

### DayPlan Grid.scrolled

`Grid.scrolled` counts the hours moving under a drag (the page scrolling while the finger stays still), so the drop preview, which is computed from the finger, follows the scroll.

### DayPlan Grid.local

`Grid.local` takes the pointer in root coordinates and returns it in the hours' own coordinates (null when detached); `target` and `minuteAt` expect the latter.

### DayPlan Grid.target recomposition

`Grid.target` reads `scrolled` on purpose and discards the value: the read subscribes the composable to the counter so the drop preview recomposes when the page scrolls under a still finger.

### dragToPlan gesture

`dragToPlan` starts a drag after a long press on touch, or as soon as the pointer moves with a mouse. `onStart` gets the finger in the element's own coordinates and its size, `onMove` the finger in root coordinates, `onEnd` says whether it was dropped (released after moving) rather than cancelled. Moving consumes the pointer, so a drag never also counts as a tap and the page does not scroll under it.

### Plan week view on a phone

On a phone the Plan week view shows three days at a time (from today, paging by three) instead of seven, so each column is wide enough for a title. Wider screens (600 dp and up) show seven.

### Repeating events in the day view

A repeating Plan event is shown as each of its occurrences on the days in view, and each occurrence gets an id of its own so it can be picked, moved or dragged without touching the others.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/plan/EventPanels.kt`

### EventPanel edits on a repeating event

On a repeating Plan event, edits made in `EventPanel` (rename, length, colour, repeat) apply to every occurrence, while moving one occurrence on the calendar moves just that one, and Delete asks this one or all. `follow` receives the id the event has after a change that gives it a new one, so the panel stays on it.

### END_AFTER in repeat end

`END_AFTER` is 10: "Set an end" for a repeating event ends it after ten occurrences counting the one shown.

### RepeatEnd

A repeating event ends never, or on one of its occurrences stepped with the arrows; the end is never before the occurrence being shown, and "Set an end" picks the tenth counted from that one.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/plan/Focus.kt`

### Failed focus session buddy face

When a focus session fails the buddy shows a mild face: dizzy when the phone was moved, a sigh otherwise, never a sad or crying one. The failure is a gentle notice, not a punishment.

### FocusWatch placement

`FocusWatch` watches a running session wherever the player is in the app, not only on the Focus tab: leaving the app, a call, a locked screen and, for Deep Focus, the phone moving. It therefore has to be composed at the app root, not inside the Focus screen.

### FocusWatch lifecycle events

Leaving the app (ON_PAUSE) starts the 10 second grace period and coming back stops it. A call pauses the clock instead, and a locked screen is not leaving. ON_STOP re-checks the call and screen-off states because the screen can report off only after the pause has already fired.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/plan/Growth.kt`

### ProgressView in Me

Plan's progress and trends (the balance wheel and charts, `GrowthView`) are shown in Me as Progress (owner, 20 November 2026). The weekly review is scrapped and has no screen.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/plan/Lists.kt`

### ListEditor archive and delete

`ListEditor` makes or edits a task list. An existing list can be archived (hidden from the menu, its tasks kept) or deleted (its tasks go back to no list). `done` gets the list's id, or null when the list was deleted or nothing was made.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/plan/MonthView.kt`

### Month view lane order

In the month grid, spans are laid out in a fixed order: all-day events first (the longest keep the top lanes), then timed events by start, then tasks. The order of the concatenated lists decides which items get the first lanes.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/plan/Planner.kt`

### PlanView onFocus

`PlanView` receives `onFocus` to start Focus on a task; it is null where there is no Focus (desktop and the web, which are dev conveniences), and the Focus buttons are then hidden. `open` moves to another Plan section (the Tasks screen's Calendar key).

### Today "From before" Move to today

Only tasks planned for an earlier day (no deadline) get the Move to today action; a passed deadline stays as it is, because moving the plan would not change the deadline.

### DuplicateButton

Duplicate makes an open copy of a task with the same words, list and steps and nothing paid, and says so. It is hidden for a task another module owns (`task.link != null`), because that module owns the record.

### Quick add focus request

"Add task" from a widget or the app icon's shortcut sets `model.addTaskRequested`, and the quick add box answers by opening with the keyboard up.

### Shared text in quick add

Text shared from another app (`model.sharedText`) is typed into quick add, cut to 200 characters, for the player to look at, change and add; it is never added automatically.

### Quick add time and evening

In quick add, a time ("tomorrow 5pm") and "tonight" (evening) are kept only when the task has a planned day; they mean nothing on an undated task.

### Task deadline time of day

A task's deadline keeps its time of day. A deadline with no time typed is stored as the end of that day, 23:59, so 23:59 is the stored form of "no time" and the editor shows it as none.

### Monthly repeat day 31

A monthly repeat takes a day of the month from 1 to 31, or the last day; in a month too short for the chosen day the occurrence falls on that month's last day.

### Task reminder limits

A task carries up to three reminders, counted from its planned time or its deadline; a task with no day has nothing to count from and can carry a nudge instead. The common offsets are keys; Other takes a typed length of up to a week.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/pokemon/Collection.kt`

### Pokémon tab keeps PC view state

The PC's view (search, sort, filters, box) is held by the Pokémon tab's Collection page, not inside the PC section, so opening a Pokémon and coming back leaves the sort and filters as they were.

### Outside jumps win once and Back returns

A jump from outside wins over the place the Pokémon tab was left in, also while the tab is already open, and is used once. Back then returns to where it came from. A second tap on the tab returns to its menu.

### Transfer quote respects the candy cap

Candy past a full stack is paid as Poké, so the transfer quote states what will really arrive.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/pokemon/EvolutionTrial.kt`

### DeviceTrial sensors and step counting

DeviceTrial shows an evolution done with the phone (upside down, a spin or a walk) under its option on the Pokémon's page. Sensors listen only while it is on screen. Once done, the store keeps it (GameStore.deviceTrialDone) and the option can evolve. A walk keeps counting with the app closed because the phone's step counter runs on; the next reading adds the steps since the last one.

### Upside-down test

The upside-down trial reads the accelerometer's gravity on the y axis: below -7 (well below zero) means the phone is upside down, whichever way the screen faces.

### Spin trial rotation

The spin trial counts the turn around the axis through the screen (phone held flat) in one direction. A pause (rate under 1 rad/s) or a spin taking over 5 seconds starts the count again.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/pokemon/PartyPanel.kt`

### Party header baseline

The party header's title and its count are two text sizes on one row, so they share a baseline rather than a centre line (BaselineTest); this is the exception to the one-centre-line row rule.

### PartyGrid tap and long press

PartyGrid lays the party's six places in two rows of three equal slots, the lead first and named by its role. With tapOpens a tap opens the Pokémon and a long press plays its cry (as on the Pokémon tab); otherwise a tap plays the cry and a long press opens it (as inside a module page).

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/pokemon/PartySwitcher.kt`

### PartySwitcher design

Six module names do not fit as tabs on a phone (they came out as "Pl...", "Ca...") and a dropdown would hide the choices, so the switcher follows the games' box screens: the module's full name and count in its colour between two wrapping arrows, six squares for where you are (a swipe along the party does the same), and a tap on the name opens all six in a list with their leads and Guardians. Nothing is conveyed by colour alone.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/pokemon/Pokedex.kt`

### DexView kept by the Pokémon tab

The Pokédex's chosen list (region or National, generation, filter) is held by the Pokémon tab, not the Pokédex section, so opening an entry and coming back leaves it as it was.

### Dex height and weight units

Species height is stored in decimetres and weight in hectograms (tenths of a metre and of a kilogram), as the games keep them; tenths() shows them as "0.7 m" and "6.9 kg".

### Species state is built once

The state of every species is built once from the player's lists, because computing it per row on every keystroke was quadratic in rows and owned Pokémon.

### Unfound species are not revealed

A species not yet found matches search by number only and is not named. Uncaught species are tinted grey, and words as well as colour tell the states apart.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/pokemon/PokemonDetail.kt`

### Place picker PC row

In the place picker the PC row says "Here" only for a Pokémon that really is in the PC (not the buddy, a Guardian, a team member or a helper), and its button sends such a Pokémon back to the PC; the buddy is changed by choosing another buddy.

### One lead card and rare actions folded

The page has one tinted primary card so the eye lands in one place. Growth and next steps come first, reference cards fold away, and rare actions sit in one collapsed place with Transfer last.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/BuddyStage.kt`

### Buddy stage height

The buddy stage is 248 dp tall (112 dp compact) so a whole hop fits: hop frames hold the jump and draw at the idle scale, about 200 dp high at the peak.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/Components.kt`

### SpeakerBox

SpeakerBox puts the buddy's portrait at the start of a text box, as Mystery Dungeon games put a face beside text. The face only listens and cheers: the words are the app's, never the buddy talking. With no buddy it is a plain text box.

### Deleted task undo window

A deleted task can be brought back for as long as a finished one can be undone (the 10 second undo window), so both share one timing.

### Decoration reward has no Bag icon

Reward.Decoration has no Bag icon (iconItem returns null): an old reward of this kind only shows as text.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/Cutscenes.kt`

### CutsceneHost World moment must not replace a hatch scene

In CutsceneHost the effect that opens a World moment reads `model.cutscene` when it runs, not the value captured by the composition, because the arrival effect above it may just have started a hatch scene in the same pass and the World moment must not replace it.

### A story left stays left for the visit

`AppModel.momentsLeft` holds the World moments closed in this visit, and is emptied when the player leaves World. The opening is the only moment that stays pending until it is finished, so without this it opened again at once. It is not saved: the next visit offers it again.

### Story scenes wait for World

A story scene waits until the player is in World so it never opens over what they were doing.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/ExactFields.kt`

### TypedValueField rewrite and keep-last-value rules

A typed field (date, time, length) rewrites the text to the app's one spelling only when it loses focus. Every valid spelling is applied at once through `onChange` so Save reads what is on screen; while the text is not yet a value (`9:` on the way to `9:30`) the last good value stays. When the value changes from outside (a key or a stepper) the text is rewritten to match, but typing is never rewritten under the cursor.

### PixelMomentField never lies in the future

PixelMomentField picks a moment on the phone's clock: the day is never after today and, unless `future` is true, the time is never later than `nowMillis`.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/Form.kt`

### SEGMENT_LABEL_MAX

`SEGMENT_LABEL_MAX` (9 letters) is the longest label a segmented key holds on a 360 dp phone when four keys share the row; longer labels or more than four options use a dropdown.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/Help.kt`

### Help text leaves out tuned numbers

The help text is written from docs/design.md in plain words and leaves out numbers that are still being tuned, so the text does not go stale when a reward changes.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/Home.kt`

### Home is the world at a glance, not Plan's dashboard

Home shows the trainer, every region with its lead and its one most useful next step, then the day's streak, mini-quests and what happened lately. It is not Plan's dashboard: the planner, focus and each lead's scene stay inside their region, and nothing on Home punishes a quiet day.

### Bare state read subscribes a screen to a module store

A composable reads a module's Compose state (such as `model.careData`, `model.healData`, `model.data`) as a bare statement to subscribe to it, because the module stores are not observable on their own. Without the read the card never redraws after the module changes and its buttons look dead, so the read must stay even though its value is unused.

### Bare state read subscribes a screen to a module store

A composable reads a module's Compose state (such as `model.careData`, `model.healData`, `model.data`) as a bare statement to subscribe to it, because the module stores are not observable on their own. Without the read the card never redraws after the module changes and its buttons look dead, so the read must stay even though its value is unused.

### Bare state read subscribes a screen to a module store

A composable reads a module's Compose state (such as `model.careData`, `model.healData`, `model.data`) as a bare statement to subscribe to it, because the module stores are not observable on their own. Without the read the card never redraws after the module changes and its buttons look dead, so the read must stay even though its value is unused.

### Bare state read subscribes a screen to a module store

A composable reads a module's Compose state (such as `model.careData`, `model.healData`, `model.data`) as a bare statement to subscribe to it, because the module stores are not observable on their own. Without the read the card never redraws after the module changes and its buttons look dead, so the read must stay even though its value is unused.

### Bare state read subscribes a screen to a module store

A composable reads a module's Compose state (such as `model.careData`, `model.healData`, `model.data`) as a bare statement to subscribe to it, because the module stores are not observable on their own. Without the read the card never redraws after the module changes and its buttons look dead, so the read must stay even though its value is unused.

### Update check on every Home open

Home asks for the newest build each time it opens so the Update cue and notification stay current.

### Unused and locked modules add no Today row

A module the player does not use adds no row to Today, the same as a locked one.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/Me.kt`

### MeSection order is persisted by index

Me's sections are opened from a saved index (owner, 20 November 2026), so new sections are appended at the end of `MeSection` and existing ones are never reordered; otherwise a saved index would open a different section.

### MeSection order is persisted by index

Settings is a menu of pages (owner, 20 November 2026) and its page entries are appended at the end of `MeSection` so a saved index still opens the same section.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/Menu.kt`

### MenuEntry.detail is spoken, not drawn

`MenuEntry.detail` is no longer drawn because the owner wants every menu card the same, an icon and a title only; it is kept as what a screen reader says after the title.

### ScreenSwitch content must draw the page it is given

`ScreenSwitch` keeps each screen's saved state (such as scroll position) while another is shown. Its `content` must draw the page it is given, not read the current one, because the old page is still drawn while it leaves. Going deeper slides in from the end, coming back slides the other way, same-depth screens crossfade, and with Reduce motion the switch is instant.

### A moving page carries its own background

Screens paint no background, so a page sliding or fading over another let the old text show through. While two pages are present, `pageBack` draws the app's recorded backdrop under each page, lined up with the real one, and the page's own status bar colour above it. At rest it draws nothing. Inside a page that sits on plain paper `LocalPageBackdrop` is null and the paper is drawn instead. In a sideways move only the newest page fades; fading both made the headers pale and mixed their text.

### ScreenSwitch key and forgets

`key` names pages that are one screen with changing values (a check-in whose day changes, a quiz and its overview), so they keep their state and do not move. `forgets` drops the saved state of a page that is left, for pages that must open fresh, such as a routine's steps or a calculator.

### A leaving page is still composed

For up to 250 ms after a move the old page is still there. It must not navigate, and it must save when `LocalPageActive` turns false rather than only on dispose: a note saves then, and a deleted note keeps its last look instead of saying it is gone.

### ScreenSwitch size transform is null

Every page fills the screen, so `ScreenSwitch` animates no size change.

### ScreenSwitch saved-state key is a string

The saveable-state key is the page's string form, so the saved state survives on Android, which keeps it in a Bundle.

### Back goes up one level at a time

A page opened inside a section registers its own Back, so the header key and the system gesture go up one level at a time instead of leaving the section and losing a draft or place.

### Lazy screens skip the scrolling column

A screen with its own lazy list opts out of the section scaffold's scrolling column, because nesting a lazy list there gives it infinite height.

### Transitions cross fade sideways and ignore Reduce motion

Page changes are pixel block wipes, circles or dissolves and stay under Reduce motion. Sideways moves cross fade because there is no direction to sweep and a full page of scattered blocks flickers. The container keeps both pages for the move and adds no slide or fade.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/ModuleGate.kt`

### A module that cannot open

`AppModel.lockedModules` joins what was locked at the start with storages that refused later. `closedModules` adds the modules the player locked. Every other screen asks `closedModules`, so Home and Quick fill never write into a store that only lives in memory, and links are not pruned against a LINK that looks empty.

### Screen lock is a door, not encryption

The screen lock in front of a private module is a door only: the person proves themselves with the phone's own lock, nothing is encrypted with it and no password is made, so it can never make a record unreadable. One door serves every private module, Mint included, whose records stay sealed either way.

### ScreenLockGate grace only counts while the app is in front

Returning inside the grace period keeps a module open, but only while the app is in front (state RESUMED): a tick after the app was left must not count as being back, or the door would never close again.

### Locked state without a key

A module whose sealed rows cannot be opened on this run shows a locked state: nothing is read or written for it, the rest of the app works, and the rows open at the next start that has the key.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/ModuleNav.kt`

### NavSheet needs an opaque page colour behind the box

The sheet's dialogue box sits on an opaque page colour because the dialogue box alone lets the page behind show through the rows.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/ModuleStage.kt`

### Module lead stage rules

A module's lead stage shows nothing until the module has a lead, so a new player sees what to do first. A tap pets the lead (friendship, with the day's cap shared by all), and it celebrates what its module paid. The global buddy never appears there (it lives on Home) and there is no berry button: feeding belongs to the buddy and Care's meadow.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/Modules.kt`

### Switching Care off hides it but keeps its data

Switching Care off in Settings hides the module, but what it saved is kept.

### Bare state read subscribes a screen to a module store

A composable reads a module's Compose state (such as `model.careData`, `model.healData`, `model.data`) as a bare statement to subscribe to it, because the module stores are not observable on their own. Without the read the card never redraws after the module changes and its buttons look dead, so the read must stay even though its value is unused.

### Focus handles Back inside its own screens

Focus has its own header, and the screens it opens handle Back themselves before the module-level handler does.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/Settings.kt`

### Notification permissions re-read on return

The notification settings re-read Android's permissions when the player comes back from the phone's settings, so the state shown is current.

### Screen lock is a door, not encryption

The screen lock in front of a private module is a door only: the person proves themselves with the phone's own lock, nothing is encrypted with it and no password is made, so it can never make a record unreadable. One door serves every private module, Mint included, whose records stay sealed either way.

### Module exports are plain text once saved

Each module export is one readable file from the module's own export (the complete, restorable copy is the backup). Heal's and Mint's files are plain text once saved, so the player chooses where each one goes.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/VisitorPlay.kt`

### Visitor free play pays nothing

Free play with a visitor (a pat, a treat, a game of tag) warms nothing and pays nothing; it is only the visitor's answer.

### Kind words are warm and never about feelings

The visitor scene's kind words are warm and plain and never about how anyone feels.

### Leaving a visit pays a friend and retries

Leaving a visit whenever you like keeps what the visit warmed; a friend is paid at that moment, and the payment is tried again if it did not go through.

### VisitorPlay gesture routing

In VisitorPlay the visitor's own pointer handler does nothing while the chosen care is Service (swipe to tidy) or the play is Tag: the meadow behind the visitor takes those gestures, so the visitor must not consume them.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/theme/DialogueFrame.kt`

### StairShape insets

StairShape draws a rectangle whose corners are stairs of whole art pixels; `insets` lists, for each row from the corner, how far in the row starts, and must end in 0. `roundTop` and `roundBottom` square off a side (a header is round only at the bottom). It serves for clipping, backgrounds and borders alike.

### dialogueBox inner line colour

On a light card the game's saturated violet inner line is too loud, so the app's default light-palette version (CardDeep) is a muted indigo; the dark palette keeps the game's own violet.

### pixelDiscPath pixel snapping

pixelDiscPath draws a disc as one flat span per row of whole art pixels, so its edge is stairs and never an anti-aliased curve. The centre and each row snap to the pixel grid so a ring and its fill line up.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/theme/Fields.kt`

### Field error text

PixelField's `error` text says what went wrong and what to do, replaces the helper line, turns the field red and is read out by screen readers. It never blames the user.

### PixelField text lift

A BasicTextField draws its own text and ignores the text style's baselineShift. PixelField therefore offsets the text box by -2.25 dp so field text sits on the same centre line as the lifted Pokémon DP text elsewhere.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/theme/HoldToConfirm.kt`

### HoldToConfirm

HoldToConfirm is the key for a step that cannot be undone (design rule REP-014): press and hold about 1.2 seconds while a PixelBar fills; letting go early empties it and nothing happens. With Reduce motion on there is no bar: the first tap arms the key ("Tap again to confirm") and a second tap within about 4 seconds confirms, so nobody must hold a finger still. A screen reader's own activate action confirms at once because it was chosen on purpose.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/theme/PixelInputs.kt`

### PixelToggle is a picture only

PixelToggle only draws the on/off state (stair-cornered track, square knob left for off and grey, right for on and green). The row that holds it takes the tap and speaks the state to screen readers.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/theme/PixelTheme.kt`

### Pixel.Outline

Pixel.Outline is the dark frame of the EXP and HP style bars and stays dark (#252637) in both palettes, so the bars keep the game's look on a dark theme.

### PixelTheme palette ordering

PixelTheme sets `Pixel.dark` (inside `remember(dark)`) before anything below reads a colour token, so the first frame already uses the right palette.

### Material helper and label styles

Material draws field labels, helper text and error text with `bodySmall` and `labelSmall`, so those two styles are set to the app's body font; otherwise they would show in the system typeface.

### GameBox versus TextBox

GameBox is the game's pixel-bordered text box and is reserved for the moments that deserve it: rewards, the Professor's dialogue and a hatch. Everything else uses the calm TextBox.

### GameBox inner frame

The GameBox inner frame sits 3 dp inside the outer one, so its corner stairs are 3 dp smaller and the two outlines stay concentric.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/theme/PmdFont.kt`

### lettersOnly filter

lettersOnly paints only the white pixels of the dialogue bitmap font in the given colour and drops the black shadow, so tinted text is one thin colour; letters merged with their shadow looked bold.

### PmdGlyph dy

PmdGlyph.dy is how far the glyph's top lies below the baseline, in art pixels; a negative value means above the baseline.

### PmdFont.LINE

PmdFont.LINE (10 art pixels) is the height of the capitals plus their shadow, so a line of text is centred by its letters; descenders hang below the line.

### PmdText emoji rendering

PmdText draws text in the bitmap dialogue font on one line, cut with "..." if it does not fit; marks the font lacks become look-alikes or `?`. Emoji are the one exception: the system emoji font draws them at the height of the letters beside the bitmap text, so a task called "🏠 Home" still shows its house.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/theme/RegionLook.kt`

### RegionLook

RegionLook is a region's own look, the first of three visual layers: the real scene its lead stands in, and its colour. A region's page, its section headers and its card on Home and in Modules wear it; the lists, forms and settings inside stay in the plain look, and game moments (hatch, evolution) keep their own.

### MINT region scene

Mint's cave scene is only a backdrop and never sits behind a figure, since Mint is a utility surface with sensitive money data.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/theme/ThemeWidgets.kt`

### `MainText` changes the text scale, not the styles

The three main screens draw their text a fifth larger by raising the density's font scale, so rows that change their layout at large text do so at the size the player really sees. It stops at 150%: a player who chose larger text gets exactly what they chose.

### Rank meaning

A difficulty rank says how hard a task feels to the player, not how urgent it is; harder ranks earn more.

### RankBadge letter size

The rank letter sits in a fixed-size square and is composed with a Density whose font scale is 1, so the badge keeps its size when the system text size grows.

### LocalChromeColor

LocalChromeColor holds the colour of the header on the page now shown, which the bottom tab bar takes on: `App` provides the state and each screen header writes to it.

### Notice copy

A Notice is one calm sentence about the state of something (offline, a save to choose, a sign-in that did not work) in a tinted card with a coloured edge, announced politely by screen readers. It says what happened and what to do, and never blames the user.

### quietClickable

quietClickable is a tap with no ripple, for a Pokémon or tile whose answer is plain to see (a page opens, a cry plays): a ripple there reads as a grey box stuck on the sprite.

### focusRing placement

Modifier.focusRing draws a 2 dp keyboard focus ring while the control after it in the modifier chain has focus, so it must go just before the `clickable`, `selectable` or `toggleable`. Touch users never see it.

### ChoiceRow

ChoiceRow is one choice out of a few as a full-width row with a radio dot; the dot is filled and the border darker on the chosen one, so the choice does not rest on colour, and choices never look like action buttons.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/world/ShopVoice.kt`

### Explorers of Sky text sources

The Town shopkeepers' lines (ShopLines) are the Explorers of Sky text from rip/sky/text/strings.tsv ("Kecleon Market Strings", "Spinda's Juice Bar Strings", "Recycle Shop Strings"), with the game's line breaks and ♪ kept as words and its tags removed. Only the shop's own words change where the app's shop differs from the game's (the Swap Shop is the Recycle Shop's counter). Nintendo / Chunsoft text; private use only.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/world/SkyBarks.kt`

### SkyBarks source and determinism

SkyBarks holds what a Pokémon says when happy to be with you, taken from the Explorers of Sky text (rip/sky/text/strings.tsv: "Pokemon HEALTHY Dialogue" and "Pokemon LEVEL_UP Dialogue", only the lines that name no move, item or player; line breaks removed). A Pokémon always says the same line (via pick), so a species sounds like itself. Nintendo / Chunsoft text; private use only.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/world/SkyJobs.kt`

### SkyJobs rescue calls

Rescue notices on the job board use Explorers of Sky wording (rip/sky/text/strings.tsv, "Mission Title Set Phrases": the lost Pokémon's own call for help) in place of the app's description. Nintendo / Chunsoft text; private use only.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/world/StoryCues.kt`

### Feeling cry before the face

A speaker's cry plays immediately before its feeling is shown (what the games' sound design does), so what is heard and what is seen agree; only a change into a strong feeling cries, so a calm or pleased face is silent.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/world/StoryPlayer.kt`

### Story buddy cast

In a story scene the buddy character is whichever Pokémon the player chose as their buddy, never a fixed partner.

### Story portrait fallback

When a Pokémon form has no portrait for an expression, the next nearest one is used: sad falls back to teary, worried to surprised, then Normal.

### StoryPlayer progress

StoryPlayer plays an episode scene by scene; each scene watched to its end is recorded as a record for the Story archive, never as a reward, so replaying changes nothing.

### MapScope pixel scale

In StoryPlayer, a scene on a ground map draws with one whole-number screen-pixels-per-art-pixel scale shared by the map and every sprite, so all the art has the same pixel size. Characters' feet are placed on a whole map pixel by rounding against the camera origin.

### MapStage camera

StoryPlayer's MapStage shows a ground map at a whole-number pixel scale, about 256 art pixels across (a tile is about a tenth of the width), never squeezed to fit. The camera centres on the characters when they all fit, follows the speaker when they are further apart, glides, stays inside the map and always rests on a whole map pixel.

### faceSpecies for the buddy

faceSpecies returns null for the buddy: the buddy's cry and face come from its own current form, not from a cast species id in the scene.

### big_ character ids

A character id that starts with "big_" in a StoryPlayer scene is drawn large (about 4.6 cells instead of 2.2) to fill the frame, for cinematics. The prefix is the only marker; there is no separate flag in the script.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/world/World.kt`

### townPageToOpen test hook

TownPage selection in World.kt can be preset through the internal townPageToOpen variable so a screenshot test opens straight on a Town page; in the app it stays null and the Town opens on its menu.

### Team editor dungeon choice is UI only

In the World team editor the dungeon chosen to suit the team to is only UI state and is never saved: it just steers Recommend and the favoured-type ordering.

### Story archive replays

Replaying a story moment from the Journal's story archive changes nothing (it is a scene, not a reward). Chapters that are not opened yet are not listed, so the archive gives nothing away.

### Adventure Log wording

The Records page words the counters World keeps as in the Adventure Log of Pokemon Mystery Dungeon: Explorers of Sky ("Adventure Log Entries"), so the labels follow the game's own text.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/world/WorldArt.kt`

### Art cache restarts on key change

World art images (worldArt, tileAtlases, fxSheets) are loaded in produceState keyed by name. The key can change under the same composable, so the state restarts from what is cached for the new key and never shows the previous key's image.

### Team base art by partner

Team base pictures live in assets/rescue-maps and are bundled as team-base-<partner>-<stage>, for the Rescue Team games' sixteen partners; partnerLines maps each partner to its evolution line of species ids.

### Dungeon tileset choice

dungeonTiles gives a dungeon its own Explorers of Sky sheet where one is bundled, otherwise the closest Red Rescue Team tileset (assets/tiles/rr-NN) by look; the rifts keep the World Abyss tileset.

### Dungeon tileset choice

dungeonTiles gives a dungeon its own Explorers of Sky sheet where one is bundled, otherwise the closest Red Rescue Team tileset (assets/tiles/rr-NN) by look; the rifts keep the World Abyss tileset.

### Dungeon tileset choice

dungeonTiles gives a dungeon its own Explorers of Sky sheet where one is bundled, otherwise the closest Red Rescue Team tileset (assets/tiles/rr-NN) by look; the rifts keep the World Abyss tileset.

### TileBox motion modes

TileBox draws the dungeon's own tiles inside the dialogue border: the floor scrolls while the team walks right on it, and content is set on wall tiles under a dark veil. With Reduce motion (animate false) nothing moves. With scrolls false only the Pokemon move, because a screen with many boxes, such as the map, must not redraw them all every frame.

### Art cache restarts on key change

World art images (worldArt, tileAtlases, fxSheets) are loaded in produceState keyed by name. The key can change under the same composable, so the state restarts from what is cached for the new key and never shows the previous key's image.

### TileBox animation clock

TileBox moves only while the app is in the foreground and the box is on screen, and reads the running time in the draw block, so a frame redraws without recomposing anything.

### TileBox floor layout

The TileBox floor is the dungeon's own layout, 40 squares wide and repeated along the strip; ponds and bays sit well inside it so the wrap shows no seam.

### TileWalker sample

A TileWalker with sample true (a wild Pokemon of a dungeon shown on the map) is drawn as a still dark silhouette: it is a hint of who lives there, not someone the player owns.

### Art cache restarts on key change

World art images (worldArt, tileAtlases, fxSheets) are loaded in produceState keyed by name. The key can change under the same composable, so the state restarts from what is cached for the new key and never shows the previous key's image.

### CampYard time reads

CampYard reads the running time where the offset is laid out and where the facing is derived, so each frame moves the Pokemon without recomposing the yard.

### Art cache restarts on key change

World art images (worldArt, tileAtlases, fxSheets) are loaded in produceState keyed by name. The key can change under the same composable, so the state restarts from what is cached for the new key and never shows the previous key's image.

### Art cache restarts on key change

World art images (worldArt, tileAtlases, fxSheets) are loaded in produceState keyed by name. The key can change under the same composable, so the state restarts from what is cached for the new key and never shows the previous key's image.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/world/WorldSpeed.kt`

### oneDecimal avoids String.format

oneDecimal formats a number with one decimal by rounding and toString, because String.format is not available in common Kotlin code.

### WorldReportCard three kinds

WorldReportCard splits what teams brought back into three kinds so a chance is never read as a promise: what every floor gives, the fixed milestone rewards, and the chance finds. Berries, Poke and milestone items are already in the Bag and Pokemon wait in Finds. The card shows until dismissed and is not saved, since the reward log is the record.

## `composeApp/src/commonTest/kotlin/app/pokeplan/ui/gear/LightTest.kt`

### SOS flash rate cap

The SOS light never changes faster than once per 200 ms (five a second at most with the default unit), well below the rate that can trouble people with photosensitivity; a test pins it.

## `composeApp/src/commonTest/kotlin/app/pokeplan/ui/launcher/TownBehaviorTest.kt`

### TownBehavior turn measure

In TownBehaviorTest the turn measure is the average heading change per leg in radians: a ruler-straight walk scores 0 and a fresh random direction each leg scores about 1.57 on average. The roam must stay below 1.0, which is what makes the town walk read as mostly gentle turns.

### Walk speed reference

An ordinary walk of 0.7969 pixels a frame at 59.83 fps takes 503 ms over a 24 pixel square, and a run at 2.0 is 2.51 times quicker.

## Animatable.animateTo to its current value

An Animatable animated to the value it already holds (for example `fade.animateTo(1f, tween(160))` before every step) still waits out the whole tween. The launcher town walk (`roamFloor` in Town.kt) once did this and its Pokemon moved tile by tile, so it now sets the fade beside the step and only when the value changes.

## `composeApp/src/jvmTest/kotlin/app/pokeplan/ui/BaselineTest.kt`

### Baseline alignment of two texts on one row

Two texts of different sizes on one row (a title and its count, a name and its value) must sit on one baseline, not one centre line; the owner saw 'Party' and '6 of 6' at different heights on the phone. BaselineTest measures it on a rendered image with capitals that have no descenders: the ink of both ends must end on the same row within 1 dp.

### 24 sp titles are centred by letters

24 sp titles are centred by their letters alone (TextCentreTest) and are not set on a row beside a smaller text, so BaselineTest does not cover them.

## `composeApp/src/jvmTest/kotlin/app/pokeplan/ui/DayPlanTapTest.kt`

### DayPlanTapTest tap coordinates

In DayPlanTapTest, once a task is picked its panel sits above 'To plan' (with its how-to line, shown until a task has a time) and the hours start under both. 8:00 is at about y 1046 px and every hour is 96 px, so 14:00 starts at about 1622 px; the tap at y 1640 relies on this layout.

## `composeApp/src/jvmTest/kotlin/app/pokeplan/ui/NavigationTest.kt`

### Place names used by Android side

The Android side (widgets, shortcuts, notifications) looks an app Place up by its enum name, so every name it uses must exist in Place; NavigationTest lists them and fails if one is renamed or removed.

## `composeApp/src/jvmTest/kotlin/app/pokeplan/ui/ScreenshotTest.kt`

### ScreenshotTest frame pump

Sprites load asynchronously, so a screenshot render draws a few frames with a short wait between them before taking the picture.

### ScreenshotTest opening story

The opening story ('A New Explorer') covers Home until it is done, so ScreenshotTest marks it done first (`worldEpisodeDone` of the intro) before screenshotting a real screen.

### Buddy reaction screenshot frame

A buddy reaction lasts about two seconds of animation time, so the screenshot of the Home buddy event stops at frame 30 (50 ms per frame) to catch it on screen.

### Sprite stays after in-place evolution

The Home buddy sprite stays on screen while its Pokemon evolves in place. It once went blank because the sprite composable kept the old form's sheet; the test changes the form id in place and checks the new sheet draws.

### Image composable keyed in place

An image composable whose key changes in place (a map card showing another dungeon's tiles) once drew the wrong picture; it must draw exactly what a freshly composed one draws, which the test checks by comparing frames.

### Lock screen screenshot size floor

The Mint lock screen is only a title and two keys, so there is little to draw and its screenshot uses a lower minimum byte size (3,000 instead of 5,000).

### Phone-size launcher screenshot

The launcher is also rendered at a real phone's size and density (923 x 1990 px at 2.625), where a box's width is not a multiple of the pixel scale, to catch seams and rounding that whole-number densities hide.

## `composeApp/src/jvmTest/kotlin/app/pokeplan/ui/SfxAssetsTest.kt`

### Sfx bundled from two folders

The composeApp build bundles assets/sfx and the three Explorers of Sky jingles from assets/sky-sfx together under files/sfx, so a Sfx file may live in either folder; SfxAssetsTest checks both.

## `composeApp/src/androidMain/kotlin/app/pokeplan/ui/screens/MenuWindow.android.kt`

### Menu window dim follows the panel

The dialog window has no animation of its own and its dim follows the sliding panel, because the platform fade and instant dim would fight the slide.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/Formats.kt`

### AppFormats

The player's date format and clock are held as Compose state so every screen showing a date redraws when the setting changes. All title casing of words and enum names goes through `titleCase`.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/Images.kt`

### One cached image loader

When the key changes under the same composable the value starts from the cache for the new key and never keeps the old key's image. All loaders share this helper so a fix applies everywhere.

### Failed loads show an empty frame

A picture that cannot be made returns null. An exception thrown inside a composition's coroutine would close the app, again on every launch that shows the same picture.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/ModuleHandle.kt`

### Module stores open on first use

A module store opens when first needed, not at app start, because opening reads the whole document and unseals Heal and Mint rows. Screens wait for `ready`; reading `value` earlier still works by opening on the caller's thread, which entry points without a startup screen rely on.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/PixelMotion.kt`

### Pixel dissolve and wipe

The owner asked on 4 December 2026 for a pixel wipe or dissolve instead of sliding. Blocks are cut out of the content itself, so nothing is art. Callers show no transition under Reduce motion. Progress is read while drawing so the content never recomposes, and neighbouring blocks are cut as one strip to keep a frame cheap.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/ShareScreen.kt`

### Nothing saves until Add

Shared content waits for the player to choose where it goes and nothing is written before Add. A refused item stays on the page to be corrected.

### Locked modules

A locked module opens here only after the phone's screen lock, and its items are neither checked nor shown before that. The player's choices are kept apart from what was read, so unlocking loses nothing.

### Hide amounts applies

MINT's Hide amounts setting covers this screen too.

### Task and shopping line swap

Only a bare line can move between tasks and shopping, because a day or notes would be lost.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/StartupWarmup.kt`

### Startup warmup

The Dex tables and dialogue font atlas are parsed while the startup screen is up, because parsing them lazily on the UI thread would freeze the last drawn frame. The parsers cache, so calling again is cheap.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/StatusIcon.kt`

### Frame timing from the games

Red Rescue Team status graphics step every fourth engine frame (67 ms), from `dungeon_pokemon_sprites.c` in pret/pmd-red, with frame counts from `sStatusGfxInfo`. Explorers of Sky frame lengths are in 1/60 s from `rip/sky/effects/effects.tsv` and `assets/status/emotes.tsv`.

### Bubble gap and mirroring

`gap` is the distance in sprite pixels from the strip's bottom to the head point: 11 for bubbles as the game anchors them, negative for the confusion ducks whose ring is centred on the head. Shocked and angry emotes mirror when the actor faces right, as the game's own scripts mostly do.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/base/BerryPlots.kt`

### Plot sheet layout

A growing tree is one 16 by 32 frame of the Emerald sheet (frames 0 and 1 tall, 2 and 3 flowering, 4 and 5 berries); the dirt pile and sprout are separate 16 by 16 pictures.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/base/CookView.kt`

### Cook view is read only

Stepping through a recipe, scaling servings and running the timer never change the saved recipe.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/base/RecipeClient.kt`

### The one BASE network request

BASE makes only one request: a GET of the link the player gave, with a plain client name, capped in size. It happens only on Get recipe or when a link is shared to Recipe, and the page text is never logged or kept.

### Plain http is fetched as https

Android refuses plain http, so the fetch upgrades it while the saved source link stays as the player gave it.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/care/CarePages.kt`

### Quiet empty state

The nudge on Dream has no streak and no shame and shows only while today has nothing.

### Journal editor keeps a local copy

The text field reads local state, not the model. Binding it to the model made every keystroke recompose the whole page; the model still keeps the draft and the debounced save still runs.

### Practised skill preselected

A skill practised today is offered already chosen only until something on the check in page is changed.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/care/CareRoutines.kt`

### Walking a routine

Only finishing the last step ticks the routine; leaving early changes nothing. The routine is read fresh at that point because it may have been ticked since the page opened.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/care/CareSkill.kt`

### Skill answers are not kept

What is typed while walking through a skill is never saved, logged or sent, because these responses are private.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/CameraPlatform.kt`

### Camera limits come from the phone

HDR and Night are offered only when the camera extensions report them, and zoom and exposure ranges are read from the camera, never assumed.

### Camera privacy

Nothing is uploaded and the camera runs only while the viewfinder is composed and the app is in front. Over the lock screen only the camera and this session's photos are available, gallery viewing does nothing and location is never requested.

### Camera choices kept outside the save

A copy of the camera choices is kept where the camera screen can read it without opening the save.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/CompositionGuides.kt`

### Guides are pure geometry

The guide catalogue has no drawing or camera code so its rules run under JVM tests. Coordinates are 0 to 1 of the visible frame and a ring radius is a fraction of the shorter side.

### Right angles on screen

Constructions such as the golden triangle are worked in a frame as wide as the aspect and then scaled back, so right angles are right on screen.

### Zoom chips

Only zoom ratios the camera can reach are shown. A wide lens that stops short of 0.5 still gets a chip at its own widest zoom.

### Level line

Roll is folded into minus 45 to 45 degrees so a phone held sideways is judged against its own horizon, and a phone lying flat has none. The level haptic fires once on entering level and again only after leaving the wider band.

### Held orientation hysteresis

The held quarter turn changes only once the phone is more than 55 degrees away (45 plus 10), so it does not flip back and forth near a boundary.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/ExifFormat.kt`

### What photo details show

Mirrored orientations are shown as such but not offered for editing. Coordinates are rounded to about a hundred metres so a place is not printed to the metre.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/GifEncoder.kt`

### Frames compress one at a time

Each frame is quantised and compressed on its own so full size frames are never all held in memory, and a ping pong repeats compressed frames without redoing them. The quantiser works on a 15 bit histogram so cost does not grow with photo size.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/MediaPlan.kt`

### ffmpeg arguments from typed options

The ffmpeg argument list is built only from typed options, never from typed text. Stream copy writes into another container without encoding, so it cannot also resize or change speed.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/gear/SoundMeter.kt`

### Sound meter off the UI thread

Processing runs on the default dispatcher and uses no Android API. A new reading is produced at most ten times a second and only when a displayed value changed, so a steady room costs no UI work.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/heal/Exercises.kt`

### No exercise library

Exercise names are suggested from what the player used before; there is no built in library. Fields stay text until saved.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/heal/HealMetric.kt`

### Period has no predictions

The period calendar records first days and lengths only: no flow, no prediction and no comment about a length.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/heal/HealOverview.kt`

### Missing data is never zero

A metric with too little logged says "Not enough yet" and still opens, and a day with nothing is never shown as zero.

### Cycle history only

Cycle length columns cover finished cycles only; the running cycle has no length and nothing is predicted.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/heal/HealTrendChart.kt`

### Charts are the default view

Owner, 8 December 2026: charts first, lists secondary. Charts use neutral ink and the HEAL accent with no red or green, target or arrow, and `Trend.summary` is the text alternative.

### Gaps stay visible

A day with nothing is a tick, never a zero column. Lines join neighbouring days solidly and cross a gap dashed and softer, so the gap stays visible and no values are invented. Derived lines are named as derived.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/integrations/AgendaGather.kt`

### One gather for Home and the calendar

The Home agenda and the bill and chore overlays use the same gather so they cannot disagree. A locked module contributes nothing, MINT only when open and past its gate, and entries carry only a title, time and id.

### Other views of records

On this day shows titles only, never a memory's note or a journal's text, and only events that have links. A chore ticked from Home is BASE's own completion, so it pays once with the same dedupe and Undo. Bills cannot be completed from Home because they need an amount.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/integrations/CalendarSyncCard.kt`

### Device calendar sync

Sync is off until turned on, asks for permission only then and writes only events PokéLife put there. Undo restores what the calendar changed or removed and keeps anything that arrived or was made since.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/integrations/EventMemories.kt`

### Event and memory links

Only ids are stored, in the integration document; the memory and event stay independent and neither is edited.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/integrations/EventPeople.kt`

### People on events stay in the app

Names tied to an event are shown only in the app, never while LINK is locked and never in the device calendar or a widget.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/integrations/LinkCalendarOverlay.kt`

### LINK dates in the calendar

The overlay lives outside both modules: PLAN asks for read only entries and LINK keeps its own records. It is off when disabled or LINK is locked and never shows on the launcher.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/integrations/LinkedRecords.kt`

### What a module exposes to links

Each module exposes an id, a label and a day, and whether it can be read now. A journal entry is only "Journal entry", a Heal activity only "Activity", a bill its name; never an amount, a note or journal text. Old goals keep their name for existing links but cannot be linked or opened.

### Jump and Back

Opening a linked record remembers where it came from so Back returns once, and switches tab so a tap on Home arrives in the module. Me, Stats opens MINT's Reports the same way, so the page stays inside MINT with its lock and Hide amounts. A module's lock screen honours the return too, or Back from a lock would strand the player in Modules.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/integrations/PersonTimelineUi.kt`

### Timeline does not follow links

A person's timeline shows only what is tied directly to them and does not follow links on to bills or chores, which would surprise.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/integrations/StartFrom.kt`

### Starting one record from another

The target form opens filled in and the link is stored only when the new record is saved. Only a title, day or prompt crosses over, never journal text, mood, a bill's name or amount, or a note. An existing journal draft is kept and the prompt goes under it.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/PanelModel.kt`

### Panel model is pure

The side panel model draws and reads nothing from the phone. A trip destination is typed by the user and never read from location, calendar or Mint.

### Scheduled layouts

A scheduled layout takes over when its window begins, and a layout the user picks holds until that window ends.

### Safe links

Links that run code or read another app's private files are refused; text without a scheme is treated as a web address.

### Stored form

Layouts are lines in the launcher preferences: `Q` which, `N` layout, `C` component, `T` group item. Unknown lines are dropped. Presets are copied before editing.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/PanelTargets.kt`

### Targets respect locks

A panel target only sets where a module's screen starts; that screen does the work and its own locks still apply.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/SidePanel.kt`

### Closed panel composes nothing

Nothing is composed while the panel is closed. The edit controls wrap so none drops below a 48 dp target.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/TownMapFloor.kt`

### Real town maps

A town map uses the game's ground picture at a whole number scale and its collision layer, one value per 8 pixel tile. A 24 pixel square is free only if all nine tiles are. It has no rooms, water, traps or pick ups. The map covers all pages, keeps its bottom edge and is cropped from the top, and Guardians enter near the top middle of the largest open area.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/link/ArchiveCheck.kt`

### Archive check never deletes photos

The check runs only when asked, reports counts and never names a record. Orphan photos move to a "Recovered photos" memory and Fix has Undo.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/link/Connections.kt`

### Connections are only what was recorded

A connection is shared by both people's profiles. Nothing is inferred, counted or scored.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/link/Memories.kt`

### Thumbnails are bounded

Thumbnails are made off the main thread, at most two decodes at once so full size bitmaps do not pile up, and shared by every list. The stored photo is never changed; rotation is saved as metadata, and a turn that cannot be drawn leaves the photo as is.

### Edits are staged until Save

Added and removed pictures and captions are staged in the form and written with the text in one write on Save, so Cancel leaves nothing behind.

### Pinch leaves one finger alone

The gallery pinch never consumes a single finger, so scrolling and taps still work.

### Nothing is guessed about people

The player says who is in a photo; the choice is offered only when the memory names someone.

### Partial dates

Year, month and day can each be unknown, and editing never invents a part the player left blank.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/link/MemoryDetail.kt`

### Memory detail is read only

Every list, search result and photo opens this page; nothing on it writes and Edit is the only way to the form.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/link/PersonPage.kt`

### Shared anniversary counting

A date shared with a partner stays with the partner and is not counted as the person's own. A person is not a link end, so starting from a person links nothing.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/link/QuestionSets.kt`

### Removing questions keeps answers

Removing a question or a set never deletes an answer, and changing one set changes no other.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/link/RemindersPage.kt`

### Year shown only for distant months

A month heading in the reminders list names the year only when it is a year or more away, where the month name alone would mislead.

### One list for reminders

Reminders are one list: what is to do comes first, then every date under the month it next falls in, then finished records behind a single line.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/link/SearchFilters.kt`

### Filters store nothing

Search and Memories filters only narrow what is listed and never store anything; clearing them brings everything back.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/link/VideoFramePicker.kt`

### Only the chosen frame is kept

Adding a photo from a video hands on one JPEG frame only. The video is never stored or remembered, and backing out of any step leaves nothing staged.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/media/ImageTurn.kt`

### Decoder already applies EXIF orientation

The platform decoder already applies a JPEG's EXIF orientation, so nothing is rotated after decoding. Rotating again once showed such photos upside down.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/media/MediaItem.kt`

### Media sources are read only and engine is platform free

A media source supplies bytes only when a page is near the screen, off the UI thread, and must not write, move or delete anything. Null means unavailable. The shared viewer knows no Android type, so an Android Uri source is an adapter in androidApp.

### Date label is formatted text

A viewer item carries a date as text the module already formatted, not as an instant, because LINK dates can be flexible (such as "Summer 2019") and a timestamp would lie. Module specific records stay in the module.

### Rotation is view only unless the module stores it

Rotate turns the view and never the file. A module may persist the new turn count through the rotate callback; with no callback the rotation is view only.

### Light backdrop for QR codes

QR codes are shown on white, with hard pixel edges and the screen at full brightness and kept on, so they scan.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/media/PhotoViewerController.kt`

### One entry point to the viewer

Modules open the viewer only through the controller with their pictures and options and never learn how it works. It is a dialog over the module's screen, so Back returns to the same screen and scroll position.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/media/PhotoViewerScreen.kt`

### Picture cache lives with the viewer

Decoded pictures are cached only while the viewer is open, so closing it releases them all.

### Zoom keys as gesture alternative

The Zoom keys exist as the accessible alternative to pinching and double tapping and zoom about the centre.

### One finger pans only when zoomed

A pinch always zooms, but a single finger pans only once zoomed in, so at scale 1 the drag reaches the pager and turns the page.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/mint/HiddenAmount.kt`

### Hidden figures never enter field state

Under Hide amounts, a stored figure is never put into the edit field. The typed value stays null until the player types, so the field is empty and saving keeps the stored figure.

### History lines hide amounts

A stored history line names both amounts, so while amounts are hidden they are replaced with dots for both the screen and the screen reader.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/mint/Interest.kt`

### Nothing counts until confirmed

One box holds every record waiting for the player, both interest estimates and transactions proposed by bank alerts. Nothing in it enters a balance, budget or report until confirmed.

### Capture follows accounts and switches

Only alerts matching the player's accounts may be read: a listed bank with an account, or an app tied to one. The Android capture parts follow the settings switches whichever Mint screen opens first.

### Unclaimed alerts are kept, refusals are shown

A captured alert waits in its own sealed box and becomes a proposal while Mint is open, checked every few seconds. One that no account claims stays there until the player places or skips it; any other refusal is shown, not dropped.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/mint/MintPages.kt`

### Map head pixel scale

One map pixel is drawn as one and a half dp, held to whole screen pixels so map and sprites share a grid. The cut was chosen for a 320 by 135 dp head and wider screens grow evenly on both sides.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/mint/MintReview.kt`

### One figure per row

The review shows three figures on one row each because a long sentence in the value column read badly on a phone.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/mint/MintSettings.kt`

### Erasing records also clears waiting alerts

A waiting bank alert is Mint data too, so erasing records removes it and nothing comes back afterwards.

### Bank alert reading is off by default and local

Each bank alert source is its own switch, off until turned on, with Android's permission asked first. Nothing is read while off and what is read never leaves the phone. Android binds the listener and receiver only while switched on.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/plan/AiChangesUi.kt`

### Each AI export kind is opted in

Each kind of data in the file for an AI app is the player's own tick, and the LINK ones stay off until set.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/plan/notes/NoteScreen.kt`

### Only edited content is written back

A note is read and written on one page. Only what the player changes is written back, and a line the page does not know keeps the text it was read from.

### Saving is debounced and keeps concurrent changes

A note saves a moment after typing stops and on leaving, because each save seals the whole document. State is read at save time so a pin or archive made meanwhile is kept.

### Hidden answers are never discarded

A hidden answer that stops being one keeps its answer as lines below it.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/plan/notes/Page.kt`

### Notes covers the tabs

Notes takes the whole screen over the app tabs, with its own bar, plain paper and no dialogue boxes.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/plan/notes/QuizEdit.kt`

### Repeated answers are caught when editing

Reading a quiz silently drops a repeated answer, so the editor catches it before saving.

### Undo of a deleted question never pays

A deleted question is restored through import, which never pays, and only if the note has not changed since. A draft belongs to the question it was typed for and never lands on another one.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/plan/notes/QuizScreen.kt`

### Quiz runs are not saved

A quiz run lives only on screen and leaving forgets it.

### Colour is never the only sign

Right and wrong are shown with a tick or a cross as well as colour.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/plan/notes/SettingsGroups.kt`

### Notes settings live in the sealed notes

Notes and quiz settings are stored inside the sealed notes, so a locked run shows neither group.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/pokemon/ItemUse.kt`

### Exp. Candy undo is all or nothing

Undoing a feed of Exp. Candies restores all of them or none.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/pokemon/PerksPanel.kt`

### Own and assist perks apply in different places

A Pokémon's own perks work wherever it is, while a party assist share applies only while it sits in that module's party, so they are listed as two groups.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/DiagnosticsSettings.kt`

### Diagnostics stay on the phone

Diagnostics record only numbers and code locations, on this phone, and share nothing until the player taps Share.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/HomeAgenda.kt`

### A row is crossed out only when it was ticked here

Home's list holds open things only, so a finished one simply is not in it any more, and neither is one that was deleted or moved. `AgendaRows` therefore remembers which rows were ticked on this page and crosses out only those.

### Agenda rows show no amounts

The Home agenda shows a title and a time, never an amount, and a locked module adds nothing. It uses the same gather as the calendar's bill and chore overlays, showing at most six rows a day or four a day in the week view.

### Bills are not finished from Home

A bill cannot be ticked from Home because paying it needs an amount, which Home never shows; it opens in Mint.

### Tickable rows come first

Rows that can be ticked are listed first so the row limit never hides them behind events.

### On this day shows titles only

On this day shows only titles and years. A memory never shows its note and a journal entry never shows its text, locked modules add nothing, and it never appears on a widget or the launcher.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/HomeModules.kt`

### Locked modules are not read

A locked module's records are never read to build its Home row.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/HomeOpportunities.kt`

### Home shows only expiring actions

Home's live lines list only things that can be acted on now and will expire, one line each and most urgent first, and nothing when there is nothing live. The selection is a pure function over gathered counts and flags so it can be tested without a store, clock or device.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/HomeToday.kt`

### Missing is never zero

A module with nothing to say (locked, still opening or switched off) has no Today row, never a zero. Nothing logged says so, while a logged zero is shown as zero.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/PullReveal.kt`

### Typed filters survive a swipe up

A swipe up leaves the pulled down block open while it holds something typed. The gesture is consumed so the page does not bounce first.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/QuickFill.kt`

### Quick fill saves like a hand edit

Each module builds Quick fill cards from its own records and saves answers through the same store call as a hand edit. Locked or opening modules give none, as do CARE and HEAL. Home shows only counts, never names or amounts, and an undone paid record never pays twice.

### No swipe is the only way

The deck's swipes are mirrored by visible keys and screen reader actions, and under Reduce motion cards snap back.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/RewardToasts.kt`

### Routine rewards are not dialogs

Routine rewards are a short line with a phone tick, never a box to dismiss. Hatches and evolutions keep their scene.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/SideMenu.kt`

### Menu page dim is a sibling

The dimmed page is a sibling of the panel, not its parent, so a screen reader does not read the whole menu as one button.

### First way out wins

Once the panel is closing, further taps do nothing.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/StartupLoading.kt`

### Startup screen draws before any content

The startup screen uses only tokens and text so it appears before save, sprite or font work is done. It is deliberately not a skeleton of Home, whose shape depends on the save.

### Slow start wait counts frames

The wait before the slow start line is counted on the frame clock, not with delay, so it follows the frames actually drawn.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/SwipeRow.kt`

### Swipe is never the only way

A swipe action is also offered as a screen reader action, and the caller keeps a visible key for it inside the row's page. Under Reduce motion the row snaps back.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/Tabs.kt`

### Selected tab is marked by shape

The selected tab has a bar above its icon as well as colour, and the bar's row is always reserved so the icon never moves.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/theme/Controls.kt`

### Keys fill their touch target in wrapped rows

Inside a wrapping row keys fill their 48 dp target, so the visible gap equals the gap the row sets. Compact keys used to leave hidden space between rows.

### Loading keys keep their label

A key keeps its label while the loading pixels show, so the action keeps its name for TalkBack.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/theme/Loading.kt`

### Loading pixels step from frame time

The loading pixels take their phase from frame time, not an animation tween, because a tween is shortened by the phone's animation setting. They also keep their step across the two startup screens. Under Reduce motion or animations off all three are solid.

### One loading vocabulary

Loading is always three pixels, never a spinner or shimmer, and placeholders are static. Loading components use only tokens and text so they can draw before any sprite or save is ready.

### Restore overlay swallows taps

While a save is being replaced the overlay swallows every tap so nothing can be written over the copy being restored.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/updates/Patch.kt`

### Patch rebuilds the exact signed APK

The patch copies unchanged ZIP entries from the installed APK and carries changed entries, the signing block and central directory, so the app needs no signing key. The result is checked against the manifest size and SHA-256, and any patch that does not apply falls back to the full download.

## `composeApp/src/commonTest/kotlin/app/pokeplan/ui/StatusIconTimingTest.kt`

### Status effect timing sources

Status effect timings follow the source games: Explorers of Sky frame counts in sixtieths of a second, and pmd-red stepping each graphic by frame divided by 4 at 59.7275 fps.

## `composeApp/src/jvmTest/kotlin/app/pokeplan/ui/ScreenshotCompare.kt`

### Screenshot baselines are written only on request

Baselines are written only with UPDATE_SCREENSHOTS=1, so an ordinary run cannot accept a changed screen. Comparison allows small per channel and area tolerances for font noise and assumes the same environment that made the baseline.

## `composeApp/src/jvmTest/kotlin/app/pokeplan/ui/SemanticsTest.kt`

### What the semantics gate cannot prove

The semantics walk proves labels and touch targets exist, not TalkBack's spoken order or ease of use; those stay in the on device checklist.

## `composeApp/src/jvmTest/kotlin/app/pokeplan/ui/TokenBudgetTest.kt`

### Literal size and colour ratchet

Screens take sizes and colours from theme tokens. Each file may keep its current count of literals but never exceed it, new files start at zero, and counts are lowered as literals are removed.

## `composeApp/src/jvmTest/kotlin/app/pokeplan/ui/LoadingDotsTest.kt`

### Loading dots must move with animations off scale

A tween based indicator froze on its first dot when animations were off, so the test renders the real composable at known frame times and reads the dots back.

## `composeApp/src/jvmTest/kotlin/app/pokeplan/ui/StartupScreenTest.kt`

### Startup builds off the UI thread

Android builds the save, stores and Dex off the UI thread behind the startup screen so the pixels keep moving.

## `composeApp/src/jvmTest/kotlin/app/pokeplan/ui/gear/QrCodeTest.kt`

### QR reference masks

Expected QR masks come from an independent encoder (python-qrcode) at the same version and level.

## `composeApp/src/jvmTest/kotlin/app/pokeplan/ui/launcher/TrapReelTest.kt`

### Trap reel is run by name only

The trap reel renders frames for a GIF and is slow, so the default gate skips it and it runs only when named.

## `composeApp/src/jvmTest/kotlin/app/pokeplan/ui/updates/UpdatePatchTest.kt`

### Patch fixtures and probe

The fixture pair is made by the update tool scripts, so the test also proves script and applier agree on the format. The real APK case runs only when a probe variable points at release files, so CI never needs them.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/Me.kt`

### Saved section order

The order of Me's sections is kept, so a section saved by number still names the same page. A second tap on the Me tab returns to the menu; the shell counts the taps so a restored place is not reset. Frame timings are filed under the section the player is in, so the diagnostics report names the slow screen.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/screens/Onboarding.kt`

### Modules I use

The owner's decision of 12 December 2026: Plan is always on, the rest as the player picks, and Settings changes it later.

## PLAN screens

- An event's own page keeps each change as it is made, words as they are typed, so Back loses nothing. A new event keeps nothing until Save.
- The calendar overlays answer at most 62 days at a time, so a longer stretch is asked for in pieces.
- An all-day bar measures its title first, so a long title is never cut short to make room for the source.
- Nothing is dropped on an hour hidden under the foot or above the head.
- A place scene can keep only the top share of its art, to leave out what stands low in the picture.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/launcher/`

### Saved launchers keep their old look
`LauncherPrefs.encode` writes only values that differ from the defaults, so a change of defaults would silently restyle every saved launcher. Saved text without the `K look 2` line is read with the earlier defaults; no saved text at all is a new launcher.

### Study and Gaming stay in `PanelMode`
They are no longer offered, but layouts made from them are saved by name, so the enum values and their presets stay.

### A preview town collects nothing
The Look and feel preview passes `collects = false`, so looking at settings never picks up a find.

## CARE, 22 December 2026

Settings is last in `CareSection`, so a place saved by number still names the same page. The routine export is its own tick, off until set, so routine names never leave with the tasks by accident.

## UI tests close every rendered frame

`ImageComposeScene.render` returns a Skia image held outside the Java heap, so the collector does not see its size. A test that drops frames without `close()` can fill the machine's memory and get the test process killed.
## Sprite pixel size and shadows
- The sprite pixel size comes from screen density (`density * 1.75`), which matches the launcher town's pixel on common phones. The window width is not used: it is unreliable in the screenshot renderer, so pictures would not show what a phone shows.
- Featured Pokémon (Home buddy, Pokédex entry, cutscenes) may use double that size.
- The shadow's size and place come from the artists (`assets/pmd/ground.tsv`), never from the picture's width: wings, petals and a hammer are not feet.
- The ground line of a scene is where the front of the standing Pokémon is: its feet, or its shadow's near edge when that is lower. So a small one, a big one and one that hovers stand on the same line, and the line is the same for every pose. A frame that dips lower than the first one may cross it; a widget has no room there, so its line moves up (`lineInside`).
- A pose is placed by its own ground point, so a Pokémon no longer moves when it changes pose. A lunge goes past the line on a map; in a tile (`keepIn`) it stops at the tile's edge.
- `lift` raises the body and leaves the shadow on the ground, for a hop, a bob or a warp. `flash` paints the body white and leaves the shadow, for an evolution.
- A tile (`keepIn`) keeps the picture inside its box, so a wide one may stand beside the middle. On a map the shadow is always on the spot itself.
- `headPoints` are turned into distances from the ground spot when they load, so a bubble follows the head wherever the picture goes.
- Older art (Black/White sheets and stills) has no ground data and about twice the detail. In a scene it is drawn at half the scene's pixel, on the same line, with a shadow from its width.
- `stand` in the World canvas games still takes a point a quarter of the picture's height above the feet. New code calls `footing` with the feet's own place.
- On a map or scene a Pokémon is drawn at the scene's pixel size and big ones take more room (`fixedScale`, or `scene = true`). Only list tiles and icons shrink to fit their box (owner, 27 December 2026).

### Battle Maison screen

Sprites and people are drawn at a whole number of screen pixels for each art pixel, so they stay square. The rooms behind them are pictures six times that size, drawn smoothed, because the X and Y maps look ugly pixelated. The front pair in Doubles and Rotation stands wider, clear of the carpet's middle (owner). At large text each room's name plate moves under its room instead of covering it. A return with fewer than 3 battles is collected without a card, so a quick look away does not stop the player with a dialogue. The panel with the next arrival slides up with the visible edge of the lobby, or the Super button would push it out of sight. Switching the Super line asks once when a run would end, because the switch sits next to Cheer and a long run was one stray tap from gone. Diancie gets a card of its own: the wall can fill while the app is closed, and the PC does not announce who arrives.

### Ace Tournament engine

`assets/paldea/showdown.js` is `@pkmn/sim` with the small adapter in `tools/paldea/engine.js`, run by quickjs-kt. It sits in composeApp, not world-core, because world-core has only a JVM target and Android needs quickjs-kt's Android library. QuickJS is confined to one lane and closed when the screen is left, which frees about 27 MB. The team screen keeps "Start the battle" at the foot, because a large collection would push it far below the list.

## `composeApp/src/commonMain/kotlin/app/pokeplan/ui/world/RescueRoom.kt`

### The room and everyone in it share one grid

The room is an odd number of squares wide and is centred, so what the screen cuts off is the same on both sides and the middle of the screen is the middle of a square. Pokémon used to be placed by shares of the picture while the floor started at its left edge, which put them a fifth of a square off and the back row on the bottom wall. The square is the largest that still gives six rows, so a wide screen gets a wider room, not a lower one.

### The room follows the foe that is shown

The room, its tiles and the foe all go by the floor that is held on screen for a second, not the live floor, which can pass several floors a second and changed the walls behind a foe still standing there. It is built once per floor and size.

### Walls use the full wall sheet

Walls are drawn from the tileset's `-auto` sheet with all 47 pieces. The nine-piece sheet has none for a wall one square thick. `tiny-woods` reads from `rr-14`, the same tileset in full, because the third ground square of the old sheet is the edge of a pond.

## Region game screens, 28 December 2026

### Even rows and pixel keys

`EvenGrid` gives a row one height by asking each cell for its smallest height. `PixelButton` draws its label inside a `BoxWithConstraints`, which cannot answer that question and crashes. So `EvenGrid`, `MoveKeys` and `PickKeys` hold `Text` cells only; a row of `PixelButton`s is a plain `Row` with weights.

### Two Pokémon with the same name

The team pickers show no level (owner). The level is still read out by a screen reader, and "By level" still sorts, so two Pokémon of one species can be told apart.

### Move types in the Ace Tournament

The battle engine names a move and its uses, not its type. `AceTournament.type` looks the move up in the Pokémon's own set first and by name second. A move the Dex does not know shows no type plate.

### No menu key in a region game

The menu only led to WORLD's own pages. Those stay in the menu of every other WORLD page, one Back away, so no page lost its way in when the key went.

## `composeApp/src/commonMain/.../ui/PixelGlide.kt`

### Pixel motion runs its own frame loop

`rememberGlide` sets the first position while the change is composed, so the press's own frame already shows movement; an `Animatable` shows its old value for one more frame. Positions are rounded in the layout or draw phase, so a moving part never recomposes, and the loop ends with the motion. It reads `MotionDurationScale`, so the phone's own animation speed counts.

### A finished row stays by itself, not in the save

`rememberFinishing` keeps the last open copy of a task on the page while it is crossed out. The save changes at once: a tick is never lost because the app closed during half a second of motion.

### Keys stay down for 80 ms

A quick tap inside a scrolling page sends its press and its release almost together, so without a shortest time the key would never be seen to sink.

### Guild Expedition's next turn waits for the last one

`DiveScene` plays a turn, then asks for the next. The walk so follows the animation instead of a timer, stops with the app in the background, and cannot run ahead of what is shown. With Reduce motion it waits the same time without drawing it.

### WORLD backup completion and type controls

In [run 52447971355](https://github.com/sophia-vista/pokeplan-reboot/actions/runs/52447971355) both restart failures were at the backup result message. The UI thread drains the scene queue, but cannot drain a backup sent to Dispatchers.Default. Hold the fake backup on a second queue, assert the old XP while pending, then release it and require one call, the message and the resulting save state. The phone continues to use Dispatchers.Default.

The same log listed five empty type controls. TypePlate supplied the only label and emitted nothing until decodeAsset completed. A failed decode can also leave it empty. Put the label on the clickable box and suppress duplicate image speech there. Both operations used Default, but the log cannot distinguish pool starvation, a slow decode or another shared worker problem. It provides no evidence of lost saves. The 17 earlier REP-401 failures included other controls and remain a separate investigation.
