# PokéLife implementation backlog

Open work only. Product rules live in the files `README.md` lists; this file never adds one.

## How to use it

- **Before building a screen, read `DRAWINGS/README.md`:** the approved drawing for each row, its code files, and the steps to follow.
- One row per item. Ids are never reused. **Next free id: REP-277.**
- A finished row is deleted: `CHANGELOG.md` and Git keep it. A partly finished row says only what is left.
- A bug the owner reports becomes a new row. There are no rows that ask the owner to test on a phone.
- **Priorities belong to the owner.** The Priority column carries the old board position and is not a new ranking: `T1` before `T2`, then `L` (the LINK archive order), `B` (the interview follow-up), `T3` and `T4`; lower numbers first. A dash means the board never ranked it.
- The six life modules are equal: none goes first because of its name. Risk of losing the owner's data and licence duties come before features.
- A row marked "ask first" touches the save, the schema or sealed data, and needs the owner's yes before work starts.

## Now

| Id | What | Needs |
|---|---|---|
| REP-163 | **Today screens, one order:** a Mystery Dungeon scene with the lead and what its actions attracted, today from each domain, Quick actions, party with the box for found Pokémon. All six life modules use the order; PLAN's and CARE's scenes are built. Left: GEAR as a row at the top of the Modules list (check), the other scenes, and a scene, item icons and one large chart on every domain page (HEAL is done). Places in `FEATURES/DESIGN_SYSTEM.md`, "Moving around"; walking areas can come from `tools/sprites/extract_map_collision.py` | A place for each page, module by module, and how BASE's place and its decorated room go together |
| REP-165 | **Backup edges, the rest:** daily backups and the copy kept aside by a restore still hold LINK's photos inside one document, so a very large archive can run out of memory there | A real archive large enough to show it | - |
| REP-169 | **Named places.** Saved places noticed on arriving and leaving: tracked days and task reminders | Built; not tried on a phone. Left: Pokémon from places, a place on a memory, event or expense | - |
| REP-170 | **Safety copy, everything encrypted.** The daily copy to a chosen folder stays (the owner points it at a cloud app's folder); the app uploads nothing itself. Today it seals only HEAL, MINT, CARE, LINK, PLAN's notes and places; seal the rest with the same passphrase | Ask first: sealed data |
| REP-171 | **Lures that work everywhere:** by type, rarity or region, for a feature, a module or the whole app, lasting a number of finds. Rules in `FEATURES/POKEMON_ECOSYSTEM.md`, "Lures". Starts at 10 finds; a common Lure triples the match, a rare one guarantees it | Where rare and special ones come from, and their odds: a simulation first
| REP-172 | **Special Pokémon get ways of their own** in place of the general quests. About 125 of them. Rules in `FEATURES/POKEMON_ECOSYSTEM.md`, "Special Pokémon" | A table of one way per special Pokémon, approved by the owner before code; then three PRs. Started quests simply stop
| REP-174 | **Showdown's pixel sprites** for species after 649 with no Mystery Dungeon sprite | A check of quality, licence and credits |
| REP-175 | **The full collection within reach:** one ordinary and one shiny of every unique form, each a separate Pokémon | A simulation for a pace of about 5 years, shown to the owner first. A stored count for each species met (ask first)
| REP-177 | **Visual polish left, module by module.** Even gaps and key sizes, Berry plots text off its frame. Fewer frames (HEAL's Today still frames Poké Radar; BASE, CARE, LINK and WORLD not done). One form style (only MINT's add forms are built). Empty modules: scene, one sentence, one key. The journal's questions behind one key, ready examples only while a page is empty. Rules in `FEATURES/DESIGN_SYSTEM.md`, "Frames and page layout" and "Forms and typed values" | Before and after pictures for the owner |
| REP-178 | **An automatic layout check** on gaps and sizes, with before and after pictures for the owner's yes | Best built before the rest of REP-177 |
| REP-209 | **A backup by itself before the database is upgraded,** the last one kept, sealed parts stay sealed | Ask first: stored data |
| REP-216 | **MINT's other pages:** one record, a card, pay later by month, a plan as a line of dates, a new account in three questions, a balance check on each account in place of Reconcile, holidays as one switch. Rules in `MODULES/MINT.md`, "Today screen" | REP-177 |
| REP-221 | **Settings, what is left:** choosing HEAL's drinks to add, and one line for each setting on the module pages that still use fields | The drinks are a new stored field: ask first |
| REP-224 | **The screens the review had skipped:** photo viewer, evolution and hatching, Quick fill, one frame for the ten games with Voltorb Flip as in the original. Looks in `FEATURES/DESIGN_SYSTEM.md`, `POKEMON_ECOSYSTEM.md` and `MODULES/WORLD.md` | Evolution: show one place per type with pictures, the owner confirms |
| REP-227 | **The launcher's calendar page:** new drawings. The owner did not pick the one shown | The owner picks from pictures |
| REP-231 | **Trim `FEATURES/DESIGN_SYSTEM.md` and `MODULES/MINT.md`,** about 6,000 words each, toward the 2,500 of the other files | - |

## Pokémon batch, order of work

Owner decisions of 25 December 2026. Scope: the whole "Pokémon and economy" section plus REP-171, 172 and 175. REP-255 is dropped, because REP-172 replaces quests. Details are in each row. One PR each, in this order:

1. REP-265 and REP-159 (built).
2. REP-156, the bill trade.
3. REP-069, outbreaks.
4. REP-048.
5. REP-044 and REP-063.
6. REP-136.
7. REP-171.
8. REP-172: the table first, then three PRs.
9. REP-175: the simulation first.
10. REP-263.
11. REP-264, in three PRs.
12. REP-053, one PR for each place.

## Open work

### Structure and design

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-038 | **Search across every module, and capture from anywhere** (quick-settings tiles; the share sheet is built). No private text may leave its module's screen. The today part is built | A spec first | T2.23 |
| REP-119 | **Quick fill.** Built for four modules. PLAN, LINK and BASE cards pay. Left: a card put off stays put off until tomorrow (a small stored field, approved), and more card types (MINT imports to confirm). CARE and HEAL have no cards | - | - |
| REP-260 | **Sound controls:** one mute, audio focus, lower-priority sounds giving way, and separate music and ambience controls if those are added | - | - |
| REP-261 | **Smarter updates:** a background check, small updates from older versions, art kept apart from the app download (was REP-075, REP-077) | - | - |
| REP-262 | **Watch app** or watch experiment | A spec first | - |
| REP-070 | **A gameplay loop of its own for each module.** The one-method-per-feature decision (REP-156) covers most of it | A design note | - |

### Pokémon and economy

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-156 | **The other Pokémon methods.** HEAL: Safari Zone for steps, Pokémon Sleep for nights, fishing rod for water, Pokémon Center for records. MINT: a trade for a paid bill. LINK: Delibird mail for follow-ups. A feature keeps its egg meter until its method ships. HEAL's four are built, on their own pages. A bill's trade is a free offer to accept or decline: each paid bill, card payment or instalment brings one, at most 5 wait, and the Ledger Egg meter is retired | A design note per method, agreed with the owner | - |
| REP-063 | **Rewards for long-term effort.** The weekly bonus is built. Left: lifetime marks for display, then one fixed item at each far-apart mark. The rules are in `FEATURES/POKEMON_ECOSYSTEM.md`. Marks at 30, 100, 250, 500 and 1,000 active days, every 100 caught and each region, one fixed item each; past progress pays once. Built together with REP-044 | The owner picked 10 candy a day, at most 100 a week | B6 |
| REP-069 | **Outbreaks for rare actions** (a pick of three better Pokémon) exist only in MINT. Left: the other modules' rare actions, one shared pick screen, and the Shiny Charm and shiny-helper party Pokémon raising the odds there too. CARE's weekly rhythm, BASE upkeep, a PLAN task of tier 4 or higher, HEAL's weekly goal reached, a LINK follow-up planned a week or more ahead. Waiting ones are never dropped | - | - |
| REP-048 | **Owner decisions of November not yet in the code.** They are listed under "Accepted, not built" | - | T3.31 |
| REP-044 | A use for the Dynamax Band. A fuller history on each Pokémon: its Ball, original nature and what happened to it (how it was met is already kept; ask first). Pokédex completion milestones, permanent and without streaks | - | T2.22 |
| REP-053 | **Places and decorations** (`FEATURES/POKEMON_ECOSYSTEM.md`, "Ideas"). The Day Care, CARE's kitchen, the Pokémon Center, the Poké Mart counter, LINK's letters and eight more places are wanted too. All are wanted, one PR each, the Day Care first. | The owner picks each place by picture first | T2.21 |
| REP-136 | **Cosmetic forms.** A record of past catches does not exist (it needs its own table, ask first). Plates and memories come from WORLD and the Kecleon Shop, and owned ones keep their look; Burmy's cloak follows the last WORLD terrain; Mothim has one look | Arceus, Silvally, Burmy and Mothim follow the games (decided) | - |
| REP-263 | **More ways to grow:** feathers and power items, move mastery, optional research. Limits in `FEATURES/POKEMON_ECOSYSTEM.md` | Rules and numbers first | - |
| REP-264 | **More activities:** crafting (Apricorn Balls, berry meals), picnics, photo missions, more Pokémon jobs, Ranger field moves (never the only way through), Dynamax as a battle choice. Three PRs | Rules first; one battle transformation in a fight | - |

### PLAN

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-153 | **Links from a note** to records other than tasks and events | - | - |
| REP-058 | **Resetting checklists.** Unticked items at a reset are not written to a history, though the rule says they are. The phone calendar can only be shown, not copied in or read from a file | - | B1 |
| REP-266 | **CARE routines in PLAN's calendar** as CARE's own entries, if switched on | - | - |

### CARE

| Id | Still open | Needs | Priority |
|---|---|---|---|

### HEAL

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-040 | **More Health Connect kinds.** Goals for workouts, steps and strength days and reading daily steps are built, not tried on a phone. Left: heart rate, sleep stages, nutrition. Live workouts are only an idea | - | T3.27 |
| REP-064 | **Deeper HEAL charts:** by the hour, sleep stages and scores, stress spread, Huawei's own baseline | Ask first: new sealed data | - |
| REP-046 | **More from Huawei Health's pages:** emotional wellbeing, high and low heart rate, HRV, period length. Check which metrics the watch really supplies | Ask first: new sealed data | - |

### MINT

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-039 | **Specialist level.** Charts for trend, cash flow, net position and categories. Several receipts and other attachment types. Custom repeat rules for bills. | - | T3.27 |
| REP-059 | **Shorter account form:** name, kind and amount, the rest under More (built with REP-216). The category line of an activity row looks clipped at large text | REP-216 | B4 |
| REP-267 | **Statement import and matching:** PDF and spreadsheet statements, saved column choices, rules from description to category, matching row by row in a balance check | - | - |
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
| REP-037 | **Content.** More Mythical episodes. Orre and the Ranger regions. A postgame for the main regions. Settlements and routes on the map. Storage, the Duskull Bank and more skills. Notifications for finds and story. Town and dungeon music. Which module earns which side legendary and which Guardian helps which module: propose a table by theme | The owner approves the table | T3.24 |
| REP-259 | **Maps and tilesets that fit.** The owner: the maps and tilesets used are of uneven quality and almost all do not fit their place. Audit every region map, dungeon tileset and scene against the place it stands for, show each with a proposed real-asset replacement by picture, then swap the approved ones | the owner picks from pictures | - |
| REP-271 | **WORLD extras:** a relaxed setting for the games (longer hints, lighter silhouettes), jobs for Unova, Kalos, Alola, Galar, Paldea and Hisui, power that counts stats, conditional abilities and what a move does | - | - |
| REP-115 | **More gathering places** at a higher Gathering Rank | - | - |
| REP-272 | **Exploration XP in the shared rank record.** Today it stays in WORLD's own data | Rules first | - |
| REP-273 | **Visual leftovers:** canon fixes in WORLD, whole-number sprite scaling, the Buddy widget's crop, World and Gear audit leftovers, focus length steps on the slider | - | - |

### GEAR

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-111 | **Fuller Media Converter,** installed only when needed and removable, as GEAR tools should be. First check whether an app installed from an APK can add and remove ffmpeg at all | Feasibility first | - |
| REP-042 | **GEAR depth:** unit price, ratios, recipe scaling, prices with VAT and custom shares, date sums in a better place, timers typed in hours, minutes and seconds with kept presets, World clock search, free ordering and 12-hour time, flashlight and timer quick tiles, a steadier stopwatch, fewer ways to reach the same tools | - | - |
| REP-274 | **GEAR extras:** QR codes for Wi-Fi and contacts, true north and calibration for Compass, torque and density units, a helper's sprite as the tool's menu icon, notes and typed coordinates for Waypoints, clearing recents and ordering favourites | - | - |
| REP-275 | **New GEAR tools:** an alarm clock, notes, a document scanner that reads text, currency rate history and alerts, direct links to a tool | - | - |
| REP-139 | **Camera extras:** side-by-side check, giving a photo back to another app, the other camera extras | - | - |

### Launcher and widgets

| Id | Still open | Needs | Priority |
|---|---|---|---|

### Reminders and connections

| Id | Still open | Needs | Priority |
|---|---|---|---|

### Data and tests

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-034 | No notification says that a copy is old | Ask first (sealing) | - |
| REP-008 | One archive format that holds the database and its attachments, encrypted as a whole | REP-034 | T4.36 |
| REP-020 | **One storage system.** The old single-document copies and the plain-file fallback are still there behind the per-module tables | Ask first | T4.34 |
| REP-050 | **Lean tests:** remove tests for old save shapes once REP-020 retires them, and pictures that only prove a screen draws | REP-020 | T1 |
| REP-033 | A kill in the middle of a save is data work and needs a design choice | - | T2.20 |
| REP-135 | A change the phone failed to save is reported, but it stays only in memory until a later save succeeds | - | - |
| REP-133 | **Speed leftovers:** the day background drawn on the main thread, one search index for LINK, one shared clock for moving sprites, screens that redraw twice a second, sealing work done twice. Act only when a diagnostics report shows which one matters | Sealing part: ask first | - |
| REP-015 | **Asset list, what is left:** frame and crop data, fallbacks, review status, coverage by form, app size by family. 33 files have unknown rights (12 status icons, 11 battle backdrops, 10 launcher icons) | The owner keeps, replaces or sources the unknown ones | T4.35 |
| REP-104 | One interface in front of every module's storage (`ARCHITECTURE/DATA_AND_MIGRATIONS.md`) | Ask first | - |
| REP-105 | **Two repeat formats.** BASE and PLAN store repeats differently. Merging them needs a converter that runs before BASE's data is read, with backup and restore tests. Read directly, every repeating chore would silently become a one-time one | Ask first, with the owner there to check a restore | - |

### Code upkeep

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-018 | Split `GameStore` (about 1,900 lines). Some actions still read and then write in two steps | Do it with a feature that needs it | T4.32 |
| REP-107 | Move the grant, achievement and log calls out of `GameStore` | REP-018 | - |
| REP-019 | Split `RewardEngine` (about 900 lines) by kind of reward | REP-018 | T4.33 |
| REP-103 | Give each module's screens their own build module. Shared parts and `AppModel` have to move out first, and a broken font path would show only on a phone | A session where nobody else edits the screens | - |
| REP-141 | **The smaller release build.** The first one (0.373.0) did not open on the owner's phone, so the published app is the debug build again | A check on a phone before it is tried again | - |
| REP-242 | Screenshot comparison passes when a golden picture is missing, and none is committed, so nothing is compared | `ScreenshotCompare.kt`: commit reviewed pictures and fail on a missing one | - |
| REP-243 | The bold game font draws a broken degree sign, so bold temperatures need a wrapper | `ui/theme/DegreeSign.kt`: fix or replace the glyph | - |
| REP-246 | Whether an imported MINT record has a real clock time is hidden in the milliseconds of its timestamp | `MintStore.kt`, `MintRules.kt`: a stored flag (ask first, stored data) | - |
| REP-249 | Huawei Health wellbeing pills are still tapped at screen positions taken from one phone when the control is not exposed. The tap now counts only if the page changed | Find the control on screen, needs a phone to check | - |
| REP-250 | 10 sound mappings were guessed from clip length and never heard | `tools/sprites/convert_pmd_sfx.py`: the owner listens and confirms or replaces them | - |
| REP-276 | Leaving a bright picture (a Mint QR) also clears the keep-screen-on flag that a focus session uses | `AndroidImageViewer.bright` | - |

## Waiting on the owner

No question is open.

**Defaults you did not choose.** Say if any is wrong.

- A BASE project has four statuses (Thinking, Planned, Done, Dropped) and no reward of its own.
- The Priority order of the `B` rows was Claude's.
- Whether other WORLD layers also follow "one layer each" for a legendary is assumed to be yes.

## Accepted, not built

Owner decisions the code does not show yet. They need no new answer, except where "ask first" applies.

| Id | Decision |
|---|---|
| REP-048 | **Pokémon growth closer to the games:** candy prices by growth rate, and base friendship by species. Exp. Candy is the wage and a true Rare Candy the prize, rebalanced. Super Candy stays. A new growth speed changes only future levels; Pokémon keep their level |
| REP-048 | **Numbers in the Mystery Dungeon dialogue font,** tried on focus minutes, money, quantities and the calculator. Look at the code first: titles already use that font |
| REP-048 | **Professor Oak's portrait** in the introduction. No such art is in the app yet |

**Accepted on 22 December, then reopened as a starting point for the review.** Do not treat these as settled:

- Adding a medicine or health record may count toward its method. Taking a dose never does.
- Nights and steps read from Huawei Health count once each, for the last 8 days.
- When a method runs out (Unown, Rotom), it gives an ordinary Pokémon of the module's region.
- A bill's trade never costs a Pokémon: the trader offers, and the player accepts or declines.

## Dropped

Decided against, so not to be proposed again:

PLAN goals, milestones, tags, projects, task statistics, saved filters, "N times a week" targets, longer focus break cycle and more focus app rules; caps on how often an action pays (a record must be real and pays once); public release, store listing or web version; LINK keep-in-touch reminders; CARE's safety plan; MINT card designs; GEAR's Device check and Barometer; a Game Corner for MINT; an empty town map; merging look-alike code (only the PLAN and BASE repeats are open, REP-105); a shared art-fallback lookup; a listen-to-every-sound pass (REP-250 stays); removing the Locket tool; counting only the strongest legendary boost; a round of phone pictures.
