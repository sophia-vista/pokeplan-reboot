# PokéLife implementation backlog

Open work only. Product rules live in the files `README.md` lists; this file never adds one.

## How to use it

- **Before building a screen, read `DRAWINGS/README.md`:** the approved drawing for each row, its code files, and the steps to follow.
- One row per item. Ids are never reused. **Next free id: REP-329.** REP-277 to 297 are left free for sessions that were already claiming ids.
- A finished row is deleted: `CHANGELOG.md` and Git keep it. A partly finished row says only what is left.
- A bug the owner reports, or an open finding from a code review, becomes a new row. There are no rows that ask the owner to test on a phone.
- **Priorities belong to the owner.** The Priority column carries the old board position and is not a new ranking: `T1` before `T2`, then `L` (the LINK archive order), `B` (the interview follow-up), `T3` and `T4`; lower numbers first. A dash means the board never ranked it.
- The six life modules are equal: none goes first because of its name. Risk of losing the owner's data and licence duties come before features.
- A row marked "ask first" touches the save, the schema or sealed data, and needs the owner's yes before work starts.

## Now

| Id | What | Needs |
|---|---|---|
| REP-300 | **A key or decrypt fault must never lose sealed data.** Any decrypt error reads as empty, after which a save moves the real HEAL or MINT rows aside; CARE, and MINT after a failed table move, show as empty and editable instead of locked; backup pruning can drop the last copy that held a locked module | Ask first: sealed data |
| REP-301 | **Plain text left behind.** A restore into a new database after damage writes plain until the same opening seals it; old `heal.json`, `home.json` and `.bak` files are never deleted, even by Erase this device; one failed decrypt empties the list of banks MINT reads | Ask first: sealed data |
| REP-302 | **Save recovery.** A reward note that cannot be afforded can silently roll back a restore or later saves; a damaged database with no backup can start an empty game without asking; one backup made with a future clock stops automatic backups until that date | - |
| REP-303 | **Calendar sync must not change events.** One crossing midnight imports cut short and a later edit writes that back; a repeat rule that only names the start day is not read, so PLAN overwrites the linked event; linked events shift with the time zone. Also: monthly on the 31st, turning sync off during a run, nothing past 500 links, skipped days of a Weekdays series, Huawei sleep on clock-change days | - |
| REP-163 | **Today screens, one order:** a Mystery Dungeon scene with the lead and what its actions attracted, today from each domain, Quick actions, party with the box for found Pokémon. Most today scenes are built. Left: GEAR as a row at the top of the Modules list (today a header key), a scene, item icons and one large chart on the domain pages that lack them (HEAL is done). Places in `FEATURES/DESIGN_SYSTEM.md`, "Moving around"; walking areas can come from `tools/sprites/extract_map_collision.py` | A place for each page, module by module |
| REP-165 | **Backup edges, the rest:** daily backups and the copy kept aside by a restore still hold LINK's photos inside one document, so a very large archive can run out of memory there | A real archive large enough to show it |
| REP-169 | **Named places.** Saved places noticed on arriving and leaving: tracked days and task reminders are built, not tried on a phone. Left: Pokémon from places, a place on a memory, event or expense | - |
| REP-170 | **Safety copy, everything encrypted.** The daily copy to a chosen folder stays (the owner points it at a cloud app's folder); the app uploads nothing itself. Zip archives with photos and sealed private documents are built. Left: seal the rest (BASE, PLAN outside notes, the database) with the same passphrase, and a notification that says a copy is old | Ask first: sealed data |
| REP-174 | **Showdown's pixel sprites** for species after 649 with no Mystery Dungeon sprite | A check of quality, licence and credits |
| REP-177 | **Visual polish left, module by module.** Even gaps and key sizes, Berry plots text off its frame. Fewer frames (BASE, CARE, LINK and WORLD not done). One form style (only MINT's add forms are built). Empty modules: scene, one sentence, one key. The journal's questions behind one key, ready examples only while a page is empty. Dimmed scenes in dark mode. "Log care" and "Log maintenance done" reworded to the verb rule. Rules in `FEATURES/DESIGN_SYSTEM.md`, "Frames and page layout", "Forms and typed values" and "Wording" | Before and after pictures for the owner |
| REP-178 | **An automatic layout check** on gaps and sizes, with before and after pictures for the owner's yes | Best built before the rest of REP-177 |
| REP-209 | **A backup by itself before the database is upgraded,** the last one kept, sealed parts stay sealed | Ask first: stored data |
| REP-216 | **MINT's other pages:** one record, a card, pay later by month, a plan as a line of dates, a new account in three questions, a balance check on each account in place of Reconcile (the check is built, the Reconcile page remains), holidays as one switch. The category line of an activity row looks clipped at large text. Rules in `MODULES/MINT.md`, "Today screen" | REP-177 |
| REP-221 | **Settings, what is left:** choosing HEAL's drinks to add, and one line for each setting on the module pages that still use fields | The drinks are a new stored field: ask first |
| REP-227 | **The launcher's calendar page:** new drawings. The owner did not pick the one shown | The owner picks from pictures |
| REP-278 | **Two more Game Corner games:** Level Tower and Flow Shooter. Logic built and tested, screens not (Gate Run is built). Rules in `MODULES/WORLD.md` | New looks the owner likes |
| REP-279 | **Rescue Base:** first version built (Gather, Battle, base stages, New Rescue Team). Skills, recruits, evolving, Gummis and IQ, endless floors, Explore, challenges, stars and milestones built. `MODULES/RESCUE_BASE.md` | The owner tries it on the phone |
| REP-280 | **Guild Expedition:** built: moves, items, traps, leaving, IQ skills, upgrades, four dungeons, recruits, shops, Monster Houses, roguelike slice 1 (starter pick, room reveal, map) and slice 2 (one expedition of random sections, doors, run upgrades, belly, Poké). Open: slices 3 and 4. `MODULES/DEEP_DIVE.md` | The owner tries it on the phone |
| REP-281 | **Region games:** ten deep side games, one per region, opened from the map. `MODULES/REGION_GAMES.md` | In its build order. Done: doors on the map (#809), engine test, Sinnoh's Underground (#810, then caves, 15 fossils, museum, deep seam and base), Kanto's Safari Zone first and second slice, idle play and couriers, Unova's Join Avenue first slice, Kalos's Battle Maison first slice (the café is shelved in `MODULES/LUMIOSE_CITY.md`) and special challenger, Alola's Poké Pelago first slice |
| REP-323 | **Pokéathlon:** festival of three events, ten events, campaign and long goal. `MODULES/POKEATHLON.md` | Built: festival, ten events, campaign and long goal. Not yet tried on a phone |
| REP-326 | **Battle systems:** move effects, fight poses and the grid engine. `FEATURES/BATTLE_SYSTEMS.md` | In progress: move effects, attack poses (Rescue Base), grid engine, and Guild Expedition running on it |
| REP-327 | **One set of shared parts and engines** (owner, 27 December 2026). Every screen moves onto the parts in `FEATURES/DESIGN_SYSTEM.md`, "Shared parts", and the copies go. Built: the rules, the guard, the WORLD game kit and one set of move, picker and battle parts for the region games (REP-328). Left, in this order: rows, dividers and folds; pop-ups; forms, dates and swipe to delete (with REP-177, 221, 304); module pages (with REP-163); widgets in the app's colours with a dark version; one base for the module stores and one reminder planner | Pictures first for each change to a screen. No change to saved data |
| REP-231 | **Trim the long spec files** (`MODULES/WORLD.md`, `MINT.md`, `PLAN.md`, `HEAL.md`, `FEATURES/DESIGN_SYSTEM.md`, `POKEMON_ECOSYSTEM.md`): all are near 5,000 words or over | - |

## Pokémon batch, order of work

Owner decisions of 25 December 2026. Scope: the whole "Pokémon and economy" section plus REP-171, 172 and 175. REP-255 is dropped, because REP-172 replaces quests. Details are in each row. One PR each, in this order:

1. REP-265 and REP-159 (built).
2. REP-156, the bill trade (built).
3. REP-069, outbreaks (built).
4. REP-048, done.
5. REP-044 and REP-063 (built).
6. REP-136 (built).
7. REP-171 (built).
8. REP-172 (built).
9. REP-175 (built; the odds were checked again after 171 and 172).
10. REP-263 (built).
11. REP-264 (built).

## Open work

### Structure and design

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-038 | **Search across every module.** No private text may leave its module's screen. The today part, the share sheet and the Add task, Focus and Camera tiles are built | A spec first | T2.23 |
| REP-119 | **Quick fill.** Built for four modules. PLAN, LINK and BASE cards pay. Left: a card put off stays put off until tomorrow (a small stored field, approved), and more card types (MINT imports to confirm). CARE and HEAL have no cards | - | - |
| REP-260 | **Sound controls:** audio focus, lower-priority sounds giving way, and separate music and ambience controls if those are added | - | - |
| REP-261 | **Smarter updates:** a background check, and art kept apart from the app download (was REP-075, REP-077). Small patch updates are built | - | - |
| REP-304 | **Swipe left to delete in every list,** as `FEATURES/DESIGN_SYSTEM.md`, "Lists", says. Only CARE's journal and BASE's recipes have it | - | - |
| REP-305 | **PokéLife Calendar and PokéLife Notes,** each with its own app icon and card in the app switcher, like the camera. Same data and rewards as PLAN | - | - |

### Pokémon and economy

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-298 | **Reward and story bugs:** an undated chore pays again if undone and redone another day; restored events can pay a second time; Skip and Put off do nothing on undated chores; "Leave the story" on the introduction reopens it | - | - |

### PLAN

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-153 | **Links from a note** to records other than tasks and events | - | - |
| REP-058 | **Phone calendar beyond the one synced calendar:** other calendars can only be shown, not copied in or read from a file | - | B1 |
| REP-266 | **CARE routines in PLAN's calendar** as CARE's own entries, if switched on | - | - |
| REP-306 | **PLAN drafts lost:** a new event loses its colour and repeat if Android closes the app; event notes can lose the last moment of typing | - | - |

### CARE

| Id | Still open | Needs | Priority |
|---|---|---|---|

### HEAL

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-040 | **Watch data, what is left.** Health Connect: nutrition and live workouts (an idea). Huawei Health: emotional wellbeing and HRV; check which metrics the watch really supplies. Charts by the hour, stress spread and Huawei's own baseline. The owner put off sleep stages, all-day heart rate and HRV (`MODULES/HEAL.md`). Goals for workouts, steps and strength days and reading daily steps are built, not tried on a phone | Ask first: new sealed data | T3.27 |
| REP-307 | **HEAL flags uncertain matches between Health Connect and Huawei Health,** so one workout or night is not counted twice | - | - |

### MINT

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-039 | **Specialist level.** Charts for trend, cash flow, net position and categories. Several receipts and other attachment types. Custom repeat rules for bills. | - | T3.27 |
| REP-308 | **A cancelled account edit comes back** when the form is opened again | - | - |
| REP-322 | **A bill linked to a card hides what the card owes on Mint's pages,** even an unrelated or settled one (`CardCycles.alreadyABill`). The forecast is already right | It changes a screen: pictures first | - |
| REP-267 | **Statement import and matching:** CSV (removed December 2026), PDF and spreadsheet statements, saved column choices, rules from description to category, matching row by row in a balance check | - | - |
| REP-268 | **Richer budgets:** yearly and custom periods, budgets for one account, budget alerts | - | - |
| REP-269 | **Reports and categories:** report filters, sub-categories, entry templates | - | - |
| REP-270 | **States and lock:** clear loading, offline and out-of-date states; the MINT lock also covers MINT's party on the Pokémon side | - | - |

### BASE

| Id | Still open | Needs | Priority |
|---|---|---|---|

### LINK

| Id | Still open | Needs | Priority |
|---|---|---|---|

### WORLD

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-037 | **Content.** More Mythical episodes. Orre and the Ranger regions. A postgame for the main regions. Settlements and routes on the map. Storage, the Duskull Bank and more skills. Notifications for story moments. Town and dungeon music. Which module earns which side legendary and which Guardian helps which module: propose a table by theme | The owner approves the table | T3.24 |
| REP-259 | **Maps and tilesets that fit.** The owner: the maps and tilesets used are of uneven quality and almost all do not fit their place. Audit every region map, dungeon tileset and scene against the place it stands for, show each with a proposed real-asset replacement by picture, then swap the approved ones | the owner picks from pictures | - |
| REP-271 | **WORLD extras:** a relaxed setting for the games (longer hints, lighter silhouettes), fixed board jobs for the later regions, power that counts stats, conditional abilities and what a move does | - | - |
| REP-115 | **More gathering places** at a higher Gathering Rank | - | - |
| REP-272 | **Exploration XP in the shared rank record.** Today it stays in WORLD's own data | Rules first | - |
| REP-273 | **Visual leftovers:** canon fixes in WORLD, Voltorb Flip as in the original, whole-number sprite scaling, the Buddy widget's crop, World and Gear audit leftovers | - | - |
| REP-309 | **WORLD job and news alerts follow quiet hours and rest days,** as every module's alerts should | - | - |

### GEAR

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-111 | **Fuller Media Converter,** installed only when needed and removable, as GEAR tools should be. First check whether an app installed from an APK can add and remove ffmpeg at all | Feasibility first | - |
| REP-042 | **GEAR depth:** unit price, ratios, recipe scaling, prices with VAT and custom shares, date sums in a better place, kept timer presets, World clock search and free ordering, flashlight and timer quick tiles, a steadier stopwatch, focus length steps on the slider, fewer ways to reach the same tools | - | - |
| REP-274 | **GEAR extras:** currency rate history and alerts, direct links to a tool, QR codes for Wi-Fi and contacts, true north and calibration for Compass, torque and density units, a helper's sprite as the tool's menu icon, notes and typed coordinates for Waypoints, clearing recents and ordering favourites | - | - |
| REP-310 | **Gallery:** the phone's photos and videos, with its own app icon, good enough to replace the phone's gallery. Rules in `MODULES/GEAR.md`, "Decided, not built" | Rules and drawings first | - |
| REP-311 | **Clock and alarms:** alarms a Pokémon wakes you with, plus the existing timers, stopwatch and world clock, with its own app icon | Rules and drawings first | - |
| REP-312 | **Document scanner:** paper to PDF and text, into MINT receipts and HEAL records | Rules and drawings first; ask before a new dependency | - |
| REP-139 | **Camera extras:** side-by-side check, giving a photo back to another app, the other camera extras | - | - |

### Launcher and widgets

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-313 | **One Buddy widget** on the launcher in place of Companion and Buddy, which show the same thing | - | - |
| REP-314 | **Android edges:** widget actions crash if the database cannot be opened and can be cut off; two identical purchases in a day merge as one alert; a share while loading is dropped and shared files are read on the main thread; the secure camera may be reused unlocked; bank capture switched back on reads alerts from the time it was off | - | - |

### Reminders and connections

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-315 | **The evening reminder fires when something is still due,** streak or not. Its Android channel stops being called "Streak and weekly recap" | - | - |

### Data and tests

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-020 | **One storage system.** The old single-document copies and the plain-file fallback are still there behind the per-module tables | Ask first | T4.34 |
| REP-050 | **Lean tests:** remove tests for old save shapes once REP-020 retires them, and pictures that only prove a screen draws | REP-020 | T1 |
| REP-033 | A kill in the middle of a save is data work and needs a design choice | - | T2.20 |
| REP-135 | A change the phone failed to save is reported, but it stays only in memory until a later save succeeds | - | - |
| REP-317 | **A page test sometimes fails** with Compose's "LayoutNode not found in RectList" when the UI tests run in three processes. The cause is not known, so they run in one, which costs about 2.5 minutes per gate (`docs/decisions/composeApp.md`) | - | - |
| REP-318 | **A backup that misses photo or note files says it is complete** | Ask first: it touches backups | - |
| REP-319 | **Opening Mint can hold up taps:** opening a module decrypts it while holding the one lock every tap needs. A write between the read and the open must win, so it needs a revision check and race tests | - | - |
| REP-320 | **Every start decrypts all of Link** only to tidy photo files (`LiveStore`). Do it once a day | - | - |
| REP-321 | **Sealing gets slower with years of records:** each sealed row is one Keystore call. A data key kept by the Keystore key would need one | Ask first: sealed Heal and Mint data. Measure on the phone first | - |
| REP-133 | **Speed leftovers:** the day background drawn on the main thread, one search index for LINK, one shared clock for moving sprites, screens that redraw twice a second, sealing work done twice. Act only when a diagnostics report shows which one matters | Sealing part: ask first | - |
| REP-015 | **Asset list, what is left:** frame and crop data, fallbacks, review status, coverage by form, app size by family. 33 files have unknown rights (12 status icons, 11 battle backdrops, 10 launcher icons) | The owner keeps, replaces or sources the unknown ones | T4.35 |
| REP-104 | One interface in front of every module's storage (`ARCHITECTURE/DATA_AND_MIGRATIONS.md`) | Ask first | - |
| REP-105 | **Two repeat formats.** BASE and PLAN store repeats differently. Merging them needs a converter that runs before BASE's data is read, with backup and restore tests. Read directly, every repeating chore would silently become a one-time one | Ask first, with the owner there to check a restore | - |

### Code upkeep

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-316 | **The Gradle download has no checksum:** add `distributionSha256Sum` to `gradle-wrapper.properties`, and change it with every Gradle upgrade. The rest is built: tests before a release, pinned actions | A session that can reach `services.gradle.org` | - |
| REP-299 | **Dead code:** `TaskDomainPills`, `ItemMenuKey`, `RecipeBody`, and the unused `worldScroll` setting and `import_warning` table | Ask first for the stored field and table | - |
| REP-103 | Give each module's screens their own build module. Shared parts and `AppModel` have to move out first, and a broken font path would show only on a phone | A session where nobody else edits the screens | - |
| REP-141 | **The smaller release build.** The first one (0.373.0) did not open on the owner's phone, so the published app is the debug build again. The `small` build type shrinks and installs beside the app | The owner installs `assembleSmall` and says whether it opens; a diagnostics report if not | - |
| REP-249 | Huawei Health wellbeing pills are still tapped at screen positions taken from one phone when the control is not exposed. The tap now counts only if the page changed, and a missing pill lists what is on screen in the read log | Find the control on screen: the owner runs one read and sends the diagnostics report | - |
| REP-250 | 10 sound mappings were guessed from clip length and never heard. They were sent to the owner to listen to; `drawer-open` is played nowhere | `tools/sprites/convert_pmd_sfx.py`: the owner listens and confirms or replaces them | - |

## Waiting on the owner

1. Should date sums move from World clock to Everyday sums? Until answered they stay in World clock.
2. Does "Remind me" stay on each medicine and chore, with only the general switches in Me? Until answered it stays.
3. The old Firebase key left the repository's files but stays in its history. Is that Firebase project shut down or locked? Only you can check, in the Firebase console.

**Defaults you did not choose.** Say if any is wrong.

- A BASE project has four statuses (Thinking, Planned, Done, Dropped) and no reward of its own.
- The Priority order of the `B` rows was Claude's.
- Whether other WORLD layers also follow "one layer each" for a legendary is assumed to be yes.

## Not settled

Accepted on 22 December, then reopened as a starting point for the review:

- Nights and steps read from Huawei Health count once each, for the last 8 days.
- When a method runs out (Unown, Rotom), it gives an ordinary Pokémon of the module's region.

## Dropped

Decided against, so not to be proposed again:

New places in the modules (REP-053: Day Care, kitchen, museum and the rest; owner, 25 December 2026); Professor Oak's portrait in the introduction (REP-048; owner, 25 December 2026).  Numbers in the Mystery Dungeon dialogue font (REP-048; the font has no peso sign). PLAN goals, milestones, tags, projects, task statistics, saved filters, "N times a week" targets, longer focus break cycle and more focus app rules; caps on how often an action pays (a record must be real and pays once); public release, store listing or web version; LINK keep-in-touch reminders; CARE's safety plan; MINT card designs; GEAR's Device check and Barometer; a Game Corner for MINT; an empty town map; merging look-alike code (only the PLAN and BASE repeats are open, REP-105); a shared art-fallback lookup; a listen-to-every-sound pass (REP-250 stays); removing the Locket tool; counting only the strongest legendary boost; a round of phone pictures; a watch app (REP-262); a separate gameplay loop for each module (REP-070); a notes tool in GEAR; hiding private screens from screenshots and recent-app previews (all four: owner, 25 December 2026).
