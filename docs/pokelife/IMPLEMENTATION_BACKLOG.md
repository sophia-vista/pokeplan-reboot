# PokéLife implementation backlog

Open work only, in one place. Product rules live in the files `README.md` lists; this file never adds one.

## How to use it

- **Before building a screen, read `DRAWINGS/README.md`:** the approved drawing for each row, its code files, and the steps to follow.
- One row per item. Ids are never reused. **Next free id: REP-342.** REP-277 to 297 are left free for sessions that were already claiming ids. REP-328 to 331 belong to pull requests 870, 871 and 872 and to the region game screens.
- A finished row is deleted: `CHANGELOG.md` and Git keep it. A partly finished row says only what is left.
- A bug the owner reports, or an open finding from a code review, becomes a new row. There are no rows that ask the owner to test on a phone.
- **Priorities belong to the owner.** "Order of work" is the one ranked list. A row that is not in it has no place yet.
- The six life modules are equal: none goes first because of its name. Risk of losing the owner's data and licence duties come before features.
- A row marked "ask first" touches the save, the schema or sealed data, and needs the owner's yes before work starts.

## Order of work

Joined from three audits of December 2026: **F** is a step of the feature audit (24 steps), **E** of the engine and shared code audit (17 steps, and A to E for sprites and sounds), **S** a phase of the shared parts plan (8 phases). The owner asked for groups 1 and 2 on 28 December 2026 ("do all prio pokelife fixes") and for E1. The order of the rest is Claude's suggestion and waits for the owner's word.

**States:** *written* means the code is in an open pull request and not merged; *under way* means someone is on it; *open* means nobody is. Checked on 28 December 2026.

**First of all** (owner, 28 December 2026): level up many Pokémon at once, REP-341. Under way.

### 1. Protect what there is

| Step | Row | From | State |
|---|---|---|---|
| Sealed data is never lost, no plain text left behind, save recovery | REP-300, 301, 302 | F1 | Written, PR 870 |
| No release when a test fails | REP-316 | F2 | Done, PRs 868 and 873. PR 873 hardens a shop test that failed once on GitHub; the cause is not known |
| Calendar sync never changes real events | REP-303 | F3 | Written, PR 869 |
| A backup says what it missed | REP-318 | F4 | Written, PR 869 |
| A restore and an event across midnight, tried on a phone | "Waiting on the owner" | F5 | The owner's |

### 2. WORLD's main loop

| Step | Row | From | State |
|---|---|---|---|
| Dungeons pay by time and rank; missing Pokémon shown and likelier; Contests equal on level; real strength late and Lookouts to save for; about two finds a day for each team | PR 871 (REP-329) | F6, F8 to F11 | Written, PR 871 |
| Guardians open regions, with an optional restart | PR 872 (REP-330) | F7 | Written, PR 872 |
| A Mint target reached pays; focus is worth more than tiny tasks | REP-332 | F12 | Open |
| Reward and story bugs | REP-298 | F14 | Open |

### 3. WORLD's games look and play right

| Step | Row | From | State |
|---|---|---|---|
| Region game screens decluttered | REP-331 | The owner, 28 December 2026 | Written, branch `design/world-region-screens` |
| Each dungeon has its own floors; Rescue Base makes its battle room once | REP-334 | E1, E15 | Written, PR 875 |
| Guild Expedition: water, ragged rooms, no favour for big rooms | REP-280 | E2 | Open, after REP-331 |
| Real move data and ranges | REP-335 | E3 | Open |
| Contests on the real contest categories | REP-336 | E4 | Open, after PR 871 and REP-331 |
| Move effects in Guild Expedition | REP-326 | E5 | Open, after REP-331 |
| Voltorb Flip as in the original | REP-273 | E10 | Open |
| Monster House floors, and lakes on their own | REP-334 | E14 | Open |
| Quizzes use Pokémon after Unova | REP-273 | E16 | Open |
| Evolution screen, shadows and feet of the sprites | REP-339 | EA, EC | Under way |
| Contest and Berry Blender sounds; one volume rule | REP-340 | EB, ED | Open, after REP-331 |
| The ten guessed sounds, heard together | REP-250 | EE | Open |

### 4. Finish what is started

| Step | Row | From | State |
|---|---|---|---|
| Pelago, Stadium League, Ace Tournament and Village Defence get a campaign and a long goal, with Rescue Base as the model | REP-281 | F15 | Open |
| Mint's trend charts | REP-039 | F16 | Open |
| A recipe leaves unticked what Stock already has | REP-333 | F18 | Open, needs a yes |
| One set of shared parts: rows, pop-ups, forms, pages, widgets | REP-327 | F19, S2 to S6, E11 | Under way |
| The today screens and the visual polish | REP-163, 177 | F19 | Open |
| The documents are true and joined into one set | - | F20 | Done, PR 874 |

### 5. Under the hood

| Step | Row | From | State |
|---|---|---|---|
| One place for type strengths | REP-337 | E6 | Open, one question below |
| Join Avenue and Rescue Base never stand still after a clock change; one shared part for time away | REP-338 | E7 | Open, after PR 872 |
| The guard against copies covers engines; one way to draw walls; floor code out of the launcher | REP-327 | E8, E9 | Open |
| One base for the five stores and the five reminder planners | REP-327 | E12, S7 | Open, after PR 870 |
| One repeat format | REP-105 | E13 | Open, ask first |
| Unused code goes | REP-299 | E17 | Open |

### 6. Then add

Document scanner (REP-312, F21), alarms (REP-311, F22), a module for games, books and shows (F23, `PRODUCT_BIBLE.md`, "Ideas"), Orre with Shadow Pokémon (REP-037, F24).

**Suggested to pause or drop:** Level Tower and Flow Shooter (REP-278); the gallery (REP-310), until the rest is done; more region games, since every region has one.

Old board positions, for the rows that had one: REP-050 T1, REP-033 T2.20, REP-038 T2.23, REP-058 B1, REP-037 T3.24, REP-039 and REP-040 T3.27, REP-020 T4.34, REP-015 T4.35.

## Now

| Id | Still open | Needs |
|---|---|---|
| REP-300 | **A key or decrypt fault must never lose sealed data.** Any decrypt error reads as empty, after which a save moves the real HEAL or MINT rows aside; CARE, and MINT after a failed table move, show as empty and editable instead of locked; backup pruning can drop the last copy that held a locked module | Ask first: sealed data |
| REP-301 | **Plain text left behind.** A restore into a new database after damage writes plain until the same opening seals it; old `heal.json`, `home.json` and `.bak` files are never deleted, even by Erase this device; one failed decrypt empties the list of banks MINT reads | Ask first: sealed data |
| REP-302 | **Save recovery.** A reward note that cannot be afforded can silently roll back a restore or later saves; a damaged database with no backup can start an empty game without asking; one backup made with a future clock stops automatic backups until that date | - |
| REP-303 | **Calendar sync must not change events.** One crossing midnight imports cut short and a later edit writes that back; a repeat rule that only names the start day is not read, so PLAN overwrites the linked event; linked events shift with the time zone. Also: monthly on the 31st, turning sync off during a run, nothing past 500 links, skipped days of a Weekdays series, Huawei sleep on clock-change days | - |
| REP-318 | **A backup that misses photo or note files says it is complete** | Ask first: it touches backups |

## WORLD

| Id | Still open | Needs |
|---|---|---|
| REP-331 | **Region game screens decluttered:** one kind of move key, team picker and battle panel, one main key a screen, less text, one small header, no menu key. Rules in `MODULES/REGION_GAMES.md`, "What always holds" | Merge after PR 871 and 872; pictures of the built screens for the owner first |
| REP-334 | **Each dungeon has its own floors.** The generator is Red Rescue Team's, but every place asks for the same 6 rooms, 15 links and 5 extra hallways, those of the game's first dungeon. Give each place the numbers of its real dungeon (`rip/sky/data/floors.tsv` has Explorers'). Rescue Base makes its battle room once, not on every drawn frame. Later: Monster House floors, and lakes on their own | - |
| REP-280 | **Guild Expedition, what is left:** water and ragged rooms are switched off though the art is in the app; of six floors the one with most room is kept, so one huge room comes up too often; an old fix opens about 8 wall squares a floor. `MODULES/DEEP_DIVE.md` | - |
| REP-326 | **Battle systems, what is left:** move effects and attack poses in Guild Expedition's own fights. The effects, the grid engine and Rescue Base's poses are built. `MODULES/DEEP_DIVE.md`, "The grid engine" | - |
| REP-335 | **Real move data.** The app has no list of a move's range in a dungeon or its contest category, hearts and combos. About 62% of Guild Expedition's ranges match the game. PokeAPI has the contest part | - |
| REP-336 | **Contests as in Emerald:** judged by each move's own contest category, with its hearts, jams and combos, in place of its battle type. `MODULES/CONTESTS.md` | REP-335. Rules first: the owner approves them |
| REP-281 | **Finish the region games.** Poké Pelago, Stadium League, Ace Tournament and Village Defence have a session and little more; Join Avenue and Battle Maison lack parts of theirs. What each misses: `MODULES/REGION_GAMES.md`, "State of each game". From the audit: Pelago runs out of use for beans in two weeks; Galar and Hisui pay nothing; one Paldea cup a week with a rule is the cheapest use of its engine | Nothing new before these |
| REP-337 | **One place for type strengths.** `TypeChart`, `DiveMoves`, `Stadium` and `MaisonBattle` each keep their own numbers for super effective, resisted and no effect | A question for the owner, below |
| REP-339 | **Sprites stand right.** On the evolution screen the feet stay on the ground, at the scenery's size. Shadows and feet come from the artists' own data for every pose and screen: today the app guesses the shadow and places feet in three different ways | - |
| REP-340 | **Sounds that fit.** A short, fitting clip for each moment of a Contest and the Berry Blender (today a surprise mark stands in for a cheering crowd, and an eating sound for the blender). One volume rule: menu taps quiet, game results at normal volume | The owner listens |
| REP-338 | **One shared part for time away.** Six games each work out how long the player was gone. Join Avenue and Rescue Base stand still when the phone's clock goes ahead and then back: fix those two first | - |
| REP-278 | **Two more Game Corner games,** Level Tower and Flow Shooter: logic built and tested, screens not. Rules in `MODULES/WORLD.md` | New looks the owner likes, or a yes to drop them |
| REP-273 | **Visual leftovers:** Voltorb Flip as in the original (8 levels, multiplying, notes on cards), Pokémon after Unova in the quizzes, canon fixes in WORLD, whole-number sprite scaling, the Buddy widget's crop, World and Gear audit leftovers | - |
| REP-271 | **WORLD extras:** a relaxed setting for the games (longer hints, lighter silhouettes), fixed board jobs for the later regions, power that counts stats, conditional abilities and what a move does | - |
| REP-037 | **Content.** More Mythical episodes. Orre and the Ranger regions. A postgame for the main regions. Settlements and routes on the map. Storage, the Duskull Bank and more skills. Notifications for story moments. Town and dungeon music. Which module earns which side legendary and which Guardian helps which module: propose a table by theme | The owner approves the table |
| REP-259 | **Maps and tilesets that fit.** The owner: the maps and tilesets used are of uneven quality and almost all do not fit their place. Audit every region map, dungeon tileset and scene against the place it stands for, show each with a proposed real-asset replacement by picture, then swap the approved ones. Maps found for the six regions without one: `docs/ASSETS/OPEN_ITEMS.md` | The owner picks from pictures |
| REP-115 | **More gathering places** at a higher Gathering Rank | - |
| REP-272 | **Exploration XP in the shared rank record.** Today it stays in WORLD's own data | Rules first |
| REP-309 | **WORLD job and news alerts follow quiet hours and rest days,** as every module's alerts should | - |

## Pokémon and economy

| Id | Still open | Needs |
|---|---|---|
| REP-341 | **Level up many Pokémon at once** (owner, 28 December 2026): choose many Pokémon, choose the level, and see the candies it needs | - |
| REP-298 | **Reward and story bugs:** an undated chore pays again if undone and redone another day; restored events can pay a second time; Skip and Put off do nothing on undated chores; "Leave the story" on the introduction reopens it | - |
| REP-332 | **Two weak spots in the pay.** MINT pays for setting a savings target and nothing on the day it is reached; only "a target was reached" may leave MINT. In PLAN, three tiny E tasks earn more candy than a 50 minute focus session (24 against 20): let focus time count more, with no new cap | Numbers from the simulation; the rules version goes up |
| REP-174 | **Showdown's pixel sprites** for species after 649 with no Mystery Dungeon sprite | A check of quality, licence and credits |
| REP-169 | **Named places.** Saved places noticed on arriving and leaving: tracked days and task reminders are built, not tried on a phone. Left: Pokémon from places, a place on a memory, event or expense | - |

## Screens and shared parts

| Id | Still open | Needs |
|---|---|---|
| REP-327 | **One set of shared parts and engines** (owner, 27 December 2026). Every screen moves onto the parts in `FEATURES/DESIGN_SYSTEM.md`, "Shared parts", and the copies go. Built: the rules, the guard, the WORLD game kit, one divider, one pop-up, taps on rows, swipe to delete and one style for most forms. Left, in this order: the last forms and dates (with REP-177, 221); module pages (with REP-163); widgets in the app's colours with a dark version; one way to draw walls, with the floor code moved out of the launcher; one base for the module stores and one reminder planner. The guard (`SharedPartsTest`) also watches type strengths, walls and time away | Pictures first for each change to a screen. No change to saved data |
| REP-163 | **Module pages, what is left:** GEAR as a row at the top of the Modules list (today a header key); item icons and one large chart on the domain pages that lack them (HEAL is done). `FEATURES/DESIGN_SYSTEM.md`, "Moving around" | - |
| REP-177 | **Visual polish left, module by module.** Even gaps and key sizes on the inner pages, Berry plots text off its frame. Fewer frames (BASE, CARE, LINK and WORLD not done). The last forms in the one style: food, memory, routine steps, tracker, question sets, quick add. Empty modules: scene, one sentence, one key. The journal's questions behind one key, ready examples only while a page is empty. "Log care" and "Log maintenance done" reworded to the verb rule. Rules in `FEATURES/DESIGN_SYSTEM.md`, "Frames and page layout", "Forms and typed values" and "Wording" | Before and after pictures for the owner |
| REP-178 | **An automatic layout check** on gaps and sizes, with before and after pictures for the owner's yes | Best built before the rest of REP-177 |
| REP-221 | **Settings, what is left:** choosing HEAL's drinks to add, and one line for each setting on the module pages that still use fields | The drinks are a new stored field: ask first |
| REP-119 | **Quick fill.** Built for four modules. PLAN, LINK and BASE cards pay. Left: a card put off stays put off until tomorrow (a small stored field, approved), and more card types (MINT imports to confirm). CARE and HEAL have no cards | - |
| REP-038 | **Search across every module.** No private text may leave its module's screen. The today part, the share sheet and the Add task, Focus and Camera tiles are built | A spec first |
| REP-227 | **The launcher's calendar page:** new drawings. The owner did not pick the one shown | The owner picks from pictures |

## Life modules

### PLAN

| Id | Still open | Needs |
|---|---|---|
| REP-153 | **Links from a note** to records other than tasks and events | - |
| REP-058 | **Phone calendar beyond the one synced calendar:** other calendars can only be shown, not copied in or read from a file | - |
| REP-266 | **CARE routines in PLAN's calendar** as CARE's own entries, if switched on | - |
| REP-306 | **PLAN drafts lost:** a new event loses its colour and repeat if Android closes the app; event notes can lose the last moment of typing | - |
| REP-305 | **PokéLife Calendar and PokéLife Notes,** each with its own app icon and card in the app switcher, like the camera. Same data and rewards as PLAN | - |

### HEAL

| Id | Still open | Needs |
|---|---|---|
| REP-307 | **HEAL flags uncertain matches between Health Connect and Huawei Health,** so one workout or night is not counted twice | - |
| REP-040 | **Watch data, what is left.** Health Connect: nutrition and live workouts (an idea). Huawei Health: emotional wellbeing and HRV; check which metrics the watch really supplies. Charts by the hour, stress spread and Huawei's own baseline. The owner put off sleep stages, all-day heart rate and HRV (`MODULES/HEAL.md`). Goals for workouts, steps and strength days and reading daily steps are built, not tried on a phone | Ask first: new sealed data |

### MINT

| Id | Still open | Needs |
|---|---|---|
| REP-039 | **Specialist level.** Charts for trend, cash flow, net position and categories. Several receipts and other attachment types. Custom repeat rules for bills. | - |
| REP-216 | **MINT's other pages:** one record, a card, pay later by month, a plan as a line of dates, a new account in three questions, a balance check on each account in place of Reconcile (the check is built, the Reconcile page remains), holidays as one switch. The category line of an activity row looks clipped at large text. Rules in `MODULES/MINT.md`, "Today screen" | REP-177 |
| REP-308 | **A cancelled account edit comes back** when the form is opened again | - |
| REP-322 | **A bill linked to a card hides what the card owes on Mint's pages,** even an unrelated or settled one (`CardCycles.alreadyABill`). The forecast is already right | It changes a screen: pictures first |
| REP-267 | **Statement import and matching:** CSV (removed December 2026), PDF and spreadsheet statements, saved column choices, rules from description to category, matching row by row in a balance check | - |
| REP-268 | **Richer budgets:** yearly and custom periods, budgets for one account, budget alerts | - |
| REP-269 | **Reports and categories:** report filters, sub-categories, entry templates | - |
| REP-270 | **States and lock:** clear loading, offline and out-of-date states; the MINT lock also covers MINT's party on the Pokémon side | - |

### BASE

| Id | Still open | Needs |
|---|---|---|
| REP-333 | **A recipe leaves unticked what Stock already has,** when its ingredients go to Shopping | The owner's yes: `MODULES/BASE.md`, "Recipes", says every line starts ticked |

CARE and LINK have no rows of their own.

## GEAR

| Id | Still open | Needs |
|---|---|---|
| REP-312 | **Document scanner:** paper to PDF and text, into MINT receipts and HEAL records | Rules and drawings first; ask before a new dependency |
| REP-311 | **Clock and alarms:** alarms a Pokémon wakes you with, plus the existing timers, stopwatch and world clock, with its own app icon | Rules and drawings first |
| REP-042 | **GEAR depth:** unit price, ratios, recipe scaling, prices with VAT and custom shares, date sums in a better place, kept timer presets, World clock search and free ordering, flashlight and timer quick tiles, a steadier stopwatch, focus length steps on the slider, fewer ways to reach the same tools | - |
| REP-274 | **GEAR extras:** currency rate history and alerts, direct links to a tool, QR codes for Wi-Fi and contacts, true north and calibration for Compass, torque and density units, a helper's sprite as the tool's menu icon, notes and typed coordinates for Waypoints, clearing recents and ordering favourites | - |
| REP-111 | **Fuller Media Converter,** installed only when needed and removable, as GEAR tools should be. First check whether an app installed from an APK can add and remove ffmpeg at all | Feasibility first |
| REP-139 | **Camera extras:** side-by-side check, giving a photo back to another app, the other camera extras | - |
| REP-310 | **Gallery:** the phone's photos and videos, with its own app icon, good enough to replace the phone's gallery. Rules in `MODULES/GEAR.md`, "Decided, not built" | Rules and drawings first |

## Launcher, widgets, reminders and sound

| Id | Still open | Needs |
|---|---|---|
| REP-313 | **One Buddy widget** on the launcher in place of Companion and Buddy, which show the same thing | - |
| REP-314 | **Android edges:** widget actions crash if the database cannot be opened and can be cut off; two identical purchases in a day merge as one alert; a share while loading is dropped and shared files are read on the main thread; the secure camera may be reused unlocked; bank capture switched back on reads alerts from the time it was off | - |
| REP-315 | **The evening reminder fires when something is still due,** streak or not. Its Android channel stops being called "Streak and weekly recap" | - |
| REP-260 | **Sound controls:** audio focus, lower-priority sounds giving way, and separate music and ambience controls if those are added | - |
| REP-250 | 10 sound mappings were guessed from clip length and never heard. They were sent to the owner to listen to; `drawer-open` is played nowhere | `tools/sprites/convert_pmd_sfx.py`: the owner listens and confirms or replaces them |
| REP-249 | Huawei Health wellbeing pills are still tapped at screen positions taken from one phone when the control is not exposed. The tap now counts only if the page changed, and a missing pill lists what is on screen in the read log | Find the control on screen: the owner runs one read and sends the diagnostics report |

## Data and storage

| Id | Still open | Needs |
|---|---|---|
| REP-170 | **Safety copy, everything encrypted.** The daily copy to a chosen folder stays (the owner points it at a cloud app's folder); the app uploads nothing itself. Zip archives with photos and sealed private documents are built. Left: seal the rest (BASE, PLAN outside notes, the database) with the same passphrase, and a notification that says a copy is old | Ask first: sealed data |
| REP-165 | **Backup edges, the rest:** daily backups and the copy kept aside by a restore still hold LINK's photos inside one document, so a very large archive can run out of memory there | A real archive large enough to show it |
| REP-209 | **A backup by itself before the database is upgraded,** the last one kept, sealed parts stay sealed | Ask first: stored data |
| REP-020 | **One storage system.** The old single-document copies and the plain-file fallback are still there behind the per-module tables | Ask first |
| REP-105 | **Four repeat formats.** `Recurrence.kt` and `PlanEvents.kt` (PLAN), BASE and MINT each store "every week" their own way, so an option added in one is missing in the others. Start with PLAN and BASE. It needs a converter that runs before BASE's data is read, with backup and restore tests: read directly, every repeating chore would silently become a one-time one | Ask first, with the owner there to check a restore |
| REP-104 | One interface in front of every module's storage (`ARCHITECTURE/DATA_AND_MIGRATIONS.md`) | Ask first |
| REP-135 | A change the phone failed to save is reported, but it stays only in memory until a later save succeeds | - |
| REP-033 | A kill in the middle of a save is data work and needs a design choice | - |
| REP-319 | **Opening Mint can hold up taps:** opening a module decrypts it while holding the one lock every tap needs. A write between the read and the open must win, so it needs a revision check and race tests | - |
| REP-320 | **Every start decrypts all of Link** only to tidy photo files (`LiveStore`). Do it once a day | - |
| REP-321 | **Sealing gets slower with years of records:** each sealed row is one Keystore call. A data key kept by the Keystore key would need one | Ask first: sealed Heal and Mint data. Measure on the phone first |
| REP-133 | **Speed leftovers:** the day background drawn on the main thread, one search index for LINK, one shared clock for moving sprites, screens that redraw twice a second, sealing work done twice. Act only when a diagnostics report shows which one matters | Sealing part: ask first |

## Code, tests and releases

| Id | Still open | Needs |
|---|---|---|
| REP-316 | **The Gradle download has no checksum:** add `distributionSha256Sum` to `gradle-wrapper.properties`, and change it with every Gradle upgrade. The rest is built: tests before a release, pinned actions | A session that can reach `services.gradle.org` |
| REP-317 | **A page test sometimes fails** with Compose's "LayoutNode not found in RectList" when the UI tests run in three processes. The cause is not known, so they run in one, which costs about 2.5 minutes per gate (`docs/decisions/composeApp.md`) | - |
| REP-050 | **Lean tests:** remove tests for old save shapes once REP-020 retires them, and pictures that only prove a screen draws | REP-020 |
| REP-299 | **Dead code:** `TaskDomainPills`, `ItemMenuKey`, `RecipeBody`, the unused `worldScroll` setting and `import_warning` table. Leftover helpers: `guardianPokemon`, `candiesBetween`, `coveredSpecies`, `dismissOffer`, `addMemory`, `addPhoto`, `addRecurring` and about 16 story places. Sounds declared and never played: `docs/ASSETS/OPEN_ITEMS.md` | Ask first for the stored field and table |
| REP-103 | Give each module's screens their own build module. Shared parts and `AppModel` have to move out first, and a broken font path would show only on a phone | A session where nobody else edits the screens |
| REP-141 | **The smaller release build.** The first one (0.373.0) did not open on the owner's phone, so the published app is the debug build again. The `small` build type shrinks and installs beside the app | The owner installs `assembleSmall` and says whether it opens; a diagnostics report if not |
| REP-261 | **Smarter updates:** a background check, and art kept apart from the app download (was REP-075, REP-077). Small patch updates are built | - |
| REP-015 | **The asset list, what is left** (`assets-manifest.tsv` is built and checked): frame and crop data, fallbacks, review status, coverage by form, app size by family. 33 files have unknown rights (12 status icons, 11 battle backdrops, 10 launcher icons) | The owner keeps, replaces or sources the unknown ones |
| REP-231 | **Trim the long spec files:** `MODULES/MINT.md`, `WORLD.md`, `REGION_GAMES.md`, `PLAN.md` and `HEAL.md`, `FEATURES/DESIGN_SYSTEM.md`, `POKEMON_ECOSYSTEM.md`, `ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md`: all are over the 2,500 words a file aims for | - |

## Waiting on the owner

**To try on the phone** (F5): restore a backup and look for the journal, money and photos; make an event that crosses midnight and look at it in Google Calendar. The owner chose which tests to do and has done the other four.

**Questions**

1. **Strength of types** (REP-337): should "super effective" be the same strength in every game, or keep its own number in each? Suggested: keep them, from one shared list, since each game is balanced around its own.
2. **Expedition floors** (E, "Your call"): should a team's floor show on a small map?
3. **Home** (F13): should Home get an Add key and show how close the next find is? Today's rule is that Home adds nothing (`FEATURES/DESIGN_SYSTEM.md`, "Home").
4. **Looking back** (F17): one page for PLAN's week and CARE's year of moods? It would change two earlier decisions: no task statistics, and no looking back in CARE.
5. **Pause or drop** Level Tower and Flow Shooter (REP-278) and the gallery (REP-310)?
6. **PLAN's region** was meant to fill in about six weeks. The simulation now has 142 of its 157 species after 90 days, because the full collection was set to about two years. Is the slower pace fine?
7. Should date sums move from World clock to Everyday sums? Until answered they stay in World clock.
8. Does "Remind me" stay on each medicine and chore, with only the general switches in Me? Until answered it stays.
9. The old Firebase key left the repository's files but stays in its history. Is that Firebase project shut down or locked? Only the owner can check, in the Firebase console.
10. Which module features which side legendary, and which Guardian helps which module (REP-037)?

**Never shown to the owner:** the picture, GIF, video, photo details, compass, level, waypoints, sound meter and Locket tools of GEAR, and parts of QR, flashlight and network, because they need a phone; the Android widgets, quick tiles, locks and permission lines. The QR code in full screen was shown and has no answer yet.

**Defaults the owner did not choose**

- Whether other WORLD layers also follow "one layer each" for a legendary is assumed to be yes.
- Nights and steps read from Huawei Health count once each, for the last 8 days.
- When a method runs out (Unown, Rotom), it gives an ordinary Pokémon of the module's region.

## Dropped

Decided against, so not to be proposed again. Unless noted, by the owner.

- **PLAN:** goals, milestones, tags, projects, task statistics, saved filters, "N times a week" targets, a longer focus break cycle, more focus app rules.
- **CARE:** a safety plan, starter routines, looking back.
- **MINT:** card designs, a Game Corner of its own.
- **BASE:** home projects and home notes.
- **LINK:** keep-in-touch reminders, OneDrive.
- **GEAR:** Device check, Barometer, a notes tool, removing the Locket tool.
- **Pokémon and WORLD:** caps on how often an action pays (a record must be real and pays once); counting only the strongest legendary boost; an empty town map; a separate gameplay loop for each module (REP-070); new places in the modules, such as a Day Care, a kitchen or a museum (REP-053, 25 December 2026); Professor Oak's portrait in the introduction, and numbers in the Mystery Dungeon dialogue font, which has no peso sign (REP-048).
- **The app:** public release, store listing or web version; a watch app (REP-262); hiding private screens from screenshots and recent-app previews (25 December 2026); a round of phone pictures; a listen-to-every-sound pass (REP-250 stays).
- **Code:** merging look-alike code for its own sake (only the repeats are open, REP-105); a shared art-fallback lookup.
