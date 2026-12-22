# PokéLife implementation backlog

Open work only. Product rules live in the files `README.md` lists; this file never adds one.

## How to use it

- **Before building a screen, read `DRAWINGS/README.md`:** the approved drawing for each row, its code files, and the steps to follow.
- One row per item. Ids are never reused. **Next free id: REP-240.**
- A finished row is deleted: `CHANGELOG.md` and Git keep it. A partly finished row says only what is left.
- A bug the owner reports becomes a new row. There are no rows that ask the owner to test on a phone.
- **Priorities belong to the owner.** The Priority column carries the old board position and is not a new ranking: `T1` before `T2`, then `L` (the LINK archive order), `B` (the interview follow-up), `T3` and `T4`; lower numbers first. A dash means the board never ranked it.
- The six life modules are equal: none goes first because of its name. Risk of losing the owner's data and licence duties come before features.
- A row marked "ask first" touches the save, the schema or sealed data, and needs the owner's yes before work starts.

## Now

| Id | What | Needs |
|---|---|---|
| REP-160 | **Product review, general to specific** (`REVIEW.md`). The structure step is decided, design is next. Documents and backlog only | The owner's answers, one step at a time |
| REP-161 | **HEAL's menu lists Activity, Body and Records,** with each goal next to what it measures. CARE and WORLD follow their own decided lists. The side menu itself is built | Building is open (owner, 22 December 2026): PLAN first |
| REP-162 | **One home for each setting:** CARE gets a Settings, HEAL's connections move into its Settings, and reminders, Pokémon rewards switches, locks, export and erase live only in Me | REP-161 |
| REP-163 | **One order for every today screen:** lead Pokémon scene, today from each domain, Quick actions, party with the box for found Pokémon. BASE's room becomes its scene, and GEAR becomes a row at the top of the Modules list | REP-161 |
| REP-165 | **Backup edges.** Check and fix: a daily or off-phone copy made while HEAL or MINT cannot be opened may leave it out without saying so; a LINK archive with many photos can make a file above the 64 MB limit, which a restore then refuses; after a restore the calendar links and event additions may keep showing the old ones until the app restarts | Same area as the backup files |
| REP-166 | **Erase this device leaves files behind:** the sealed OneDrive sign-in, damaged database copies, and perhaps the sealed list of banks MINT reads | - |
| REP-167 | **Finishing Rescue Team promises "expeditions find 5% more" and nothing applies it.** Apply it or drop the words | The owner chooses |
| REP-168 | **Work described in older specifications and never confirmed since.** Each file lists its own under "Decided, not built", marked REP-168 | The owner keeps or drops each |
| REP-169 | **Named places.** The player saves places. The app notices arriving and leaving, in the background too. For tracked days, reminders at a place, Pokémon from places, and a place on a memory, event or expense. No route or history | A design note first: battery, permission, and how places bring Pokémon |
| REP-170 | **Safety copy in the player's own cloud,** everything encrypted with a passphrase. A daily copy to a chosen folder exists, but only HEAL, MINT, CARE and PLAN's notes are encrypted in it | The owner says whether the folder is enough or the app should send it to the cloud itself |
| REP-171 | **Lures that work everywhere:** by type, rarity or region, for a feature, a module or the whole app, lasting a number of finds. Rules in `FEATURES/POKEMON_ECOSYSTEM.md`, "Lures" | How many finds, where rare and special ones come from, and the odds: a simulation first |
| REP-172 | **Special Pokémon get ways of their own** in place of the general quests. About 125 of them. Rules in `FEATURES/POKEMON_ECOSYSTEM.md`, "Special Pokémon" | A list giving each one its way, agreed with the owner. Started quests simply stop |
| REP-173 | **Any Pokémon can be the buddy,** legendary and mythical ones included | - |
| REP-174 | **Showdown's pixel sprites** for species after 649 with no Mystery Dungeon sprite | A check of quality, licence and credits |
| REP-175 | **The full collection within reach:** one ordinary and one shiny of every unique form, each a separate Pokémon | A simulation for a pace of about 5 years. A stored count for each species met (ask first) |
| REP-176 | **Mini-quests that match module actions.** About half of the 30 are general tips, and none is for MINT. They are to come from the player's own records and tick themselves | Private names stay out of Home when a module is locked |
| REP-177 | **Even gaps, even keys, no text on a frame, no box in a box.** The faults the owner confirmed on real screens. Listed in `FEATURES/DESIGN_SYSTEM.md`, "Decided, not built" | REP-178, REP-179 |
| REP-178 | **Before and after pictures for the owner's yes, plus an automatic layout check** on gaps and sizes | Best built before REP-177 |
| REP-179 | **Fewer frames:** one main box on a module page, open sections below, open module rows on Home, no boxes on writing, lists, forms, Settings, charts and calendars. Rules in `FEATURES/DESIGN_SYSTEM.md`, "Frames and page layout" | Built with REP-177, one module at a time, with pictures for the owner |
| REP-180 | **A switch to plain letters for long text** (notes, journal, memories, recipes). Pixel letters stay the default | - |
| REP-181 | **Tasks page with the list first, and one page for a task.** Rules in `MODULES/PLAN.md`, "Tasks: the views" and "Tasks: a task". **Half built, not reviewed, not known to compile:** `git show 3b0835c1e:wip/tasks-REP-181.patch`, made on commit 59d469ef1. It shares navigation files with the other one, so apply one at a time | - |
| REP-182 | **A cut-short focus session pays candy for the minutes done,** from 5 minutes. The egg is still lost | A rewards rule change: simulation and a new rules version |
| REP-183 | **Events: four tabs, a new List view, the day's hours first,** tasks without a time in a bar at the foot. Rules in `MODULES/PLAN.md`, "Events: the calendar". Also: dates and times there use an en dash, which app text must not. **Half built, not reviewed, not known to compile:** `git show 3b0835c1e:wip/events-REP-183.patch`, made on commit 59d469ef1. It shares navigation files with the other one, so apply one at a time | - |
| REP-187 | **One reward choice for all tasks, in Plan settings.** (Pay for each note and quiz is built.) | A rewards rule change: simulation and a new rules version |
| REP-188 | **CARE's pages:** a calmer Today, Dream opening on the days, Check in with one tap for each feeling, one mood flow. Rules in `MODULES/CARE.md` | - |
| REP-189 | **Steps in a routine,** gone through one by one, with a timer only where chosen | Stored steps for a routine (ask first) |
| REP-190 | **Dream gets Mist Rise Forest as its scene. The hot spring moves to Calm,** with the visitors and Care Play | Built with REP-156's two CARE ways |
| REP-191 | **Every module's today screen opens on a Mystery Dungeon scene** with its lead and what its actions attracted. Places and the standing rule in `FEATURES/DESIGN_SYSTEM.md`, "Moving around". The walking areas can come from the games' own collision data (`tools/sprites/extract_map_collision.py`), today kept only for two towns | How BASE's place and its decorated room go together |
| REP-192 | **HEAL's pages as lists:** a key on each line of Today, Body as one list with small charts, Activity by week, medicines by time of day. One water target, as an amount | - |
| REP-193 | **Gentle ideas in HEAL,** tied only to a target the player set, with a switch | Exact wording, reviewed by the owner |
| REP-194 | **A scene, item icons and one large chart on every domain page** of the six life modules | REP-191. A place for each page, module by module |
| REP-195 | **AI answers into every life module:** a prompt with a JSON format for any AI app, and one import that files each item, adding or changing it. PLAN tasks are built (0.392.0); other modules are REP-232 to 236. Left: one prompt for all modules, a place for the items that wait that survives closing the sheet, then removing MINT's screenshot reader. Replaces MINT's screenshot reader. Rules in `ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md`, "AI" | Format in `FEATURES/AI_FORMAT.md`. Shares the share entry with REP-038 |
| REP-196 | **MINT's pages:** Today, adding by amount first, Activity by day with the month on top, Accounts as have and owe, Plans on one page | - |
| REP-197 | **Mint widgets hide amounts until tapped** | - |
| REP-198 | **BASE's pages:** chores and upkeep in one list by area with a due bar, counting stock on the row, a shopping list with Put away, Recipes as its own page with one-step cooking, scenes | REP-191 |
| REP-199 | **Home projects and home notes leave BASE.** New household notes go in PLAN's Notes. Projects and notes already in a save are deleted (owner, 22 December 2026) | Stored data: the last daily backup must hold them before they go |
| REP-200 | **Chores build your house:** hut, building site, finished, then the other designs, with an inside for BASE's party. Replaces the Secret Base room and its decorations. Ask first, stored data. Rules in `MODULES/BASE.md`, "The house" | REP-191 |
| REP-201 | **LINK's pages:** a memory first, portraits for people, one page of lines per person, large pictures by month, one list of reminders, follow-ups called To do | REP-191 |
| REP-202 | **Remove OneDrive from LINK.** Photos already added stay, the sign-in is deleted | - |
| REP-203 | **WORLD's pages:** Today with the team in its dungeon and what waits, Map with the place below it, sending on one page, the town square to tap, games as a list. Menu: Today, Map, Teams, Town, Journal, Game Corner | REP-191 |
| REP-204 | **More for WORLD, wanted one day, no rules yet:** contests and Pokéathlon, cooking and camps, fossils and raids, Mega, Z-Moves and Terastal in battle | REP-203, then a design with the owner |
| REP-205 | **GEAR's pages:** every tool on one page with a fitting Pokémon's portrait, tools without boxes, large keys, timers started with one tap | - |
| REP-206 | **The launcher's look:** town square with 8 Pokémon at first, the town filling the screen, plain bands for clock, apps and widgets, a Look and feel group in its settings, the same three finds a day in towns | - |
| REP-207 | **The Pokédex page:** three bars (every Pokémon, every form, every shiny form) and a grid with marks for normal and shiny. The buddy scene leaves the Pokémon tab, which keeps its menu list | - |
| REP-208 | **Me on one page, and first run** with all 29 starters on one screen | - |
| REP-209 | **A backup by itself before the database is upgraded,** the last one kept, sealed parts stay sealed | Ask first: stored data |
| REP-210 | **A Pokémon's own page,** after the fan games: everything on one dark page, Mystery Dungeon sprite, moves in type colours, evolution line, keys at the bottom, the born-with word with its numbers on a tap | - |
| REP-211 | **One style for every form:** title large, one line per setting, Save at the foot. Rules in `FEATURES/DESIGN_SYSTEM.md`, "Forms and typed values" | - |
| REP-212 | **PLAN's other screens:** quick add in one line, From before one at a time, the repeat page in words, the Focus start page, Suggest times in the menu, templates under More | REP-181, REP-211 |
| REP-213 | **CARE's and HEAL's other screens:** breathing break, a skill one step a page, trends as a month of moods, a metric's own page, the period calendar | REP-188, REP-192, REP-211 |
| REP-214 | **HEAL keeps the days a period lasts,** not only the first. No predictions | Ask first: sealed data |
| REP-215 | **Faults seen in the review's pictures:** the launcher's forecast has no degree sign, LINK's key says "Add an era", `ScreenshotTest.planSettingsNotes` once failed while closing ("LayoutNode not found in RectList") | - |
| REP-216 | **MINT's other pages:** one record, a card, pay later by month, a plan as a line of dates, a new account in three questions, a balance check on each account in place of Reconcile, holidays as one switch. Rules in `MODULES/MINT.md`, "Today screen" | REP-196, REP-211 |
| REP-217 | **LINK's other pages:** a chapter as an album, one search field, slambook as readable answers without a count, stars and personality on one page, contacts with ticks. **Question sets:** four plus the player's own | REP-201, REP-211. The sets touch stored answers: ask first |
| REP-218 | **WORLD's other pages:** one Kecleon shop, a team picked from pictures, the journal as a diary, one frame for all ten games, story scenes that fill the screen. Rules in `MODULES/WORLD.md`, "Places" | REP-203 |
| REP-219 | **BASE's record pages:** shopping, a supply, an item, a chore, a recipe. Rules in `MODULES/BASE.md`, "How the pages look" | REP-198, REP-211 |
| REP-220 | **Empty, locked, reminders and dark:** an empty module shows its scene, one sentence and one key; a locked one keeps its colour and scene; reminders as one list with a line when the phone blocks them; dark mode with thin lines and dimmed scenes. Rules in `FEATURES/DESIGN_SYSTEM.md` | REP-179, REP-191 |
| REP-221 | **Settings:** every setting has one home, Me on one page with a line for each group, module Settings with only their own, merged and removed switches. Rules in `FEATURES/DESIGN_SYSTEM.md`, "Settings" | REP-162, REP-208. Units and currency move without changing a stored value |
| REP-222 | **The launcher's side panel:** plain dark without frames, quick actions first, editing on its own pages, ready layouts Daily life, Work and Travel. Rules in `FEATURES/LAUNCHER.md`, "Side panel" | Layouts already saved keep their parts |
| REP-223 | **Three small ones:** the wake-up alarm as one line on HEAL's Sleep page, the journal's questions behind one key, ready examples only while a page is empty | With each module's own pages |
| REP-224 | **The screens the review had skipped:** photo viewer, evolution and hatching, Quick fill, one frame for the ten games with Voltorb Flip as in the original, the forecast page. Looks in `FEATURES/DESIGN_SYSTEM.md`, `POKEMON_ECOSYSTEM.md`, `MODULES/WORLD.md` and `FEATURES/LAUNCHER.md` | A real place for each type, shown to the owner first |
| REP-225 | **The camera's new look.** Rules in `MODULES/GEAR.md`, "Composition camera" | - |
| REP-226 | **The Backups page, and one key to save a file.** Every saved file asks for a passphrase, so it opens on any phone; Save a copy without one goes. Older files still restore. Rules in `FEATURES/DESIGN_SYSTEM.md`, "Settings" | - |
| REP-227 | **Calendar widget:** dots only where they mean something. Rule in `FEATURES/LAUNCHER.md`. Also seen on the phone: today's number is hard to read on red | The rest of the widget's look: the owner did not pick the drawing |
| REP-228 | **CARE's routine editor in the shared form style,** with seven day keys in one row. Rule in `MODULES/CARE.md`. The steps in it wait for REP-189 | REP-211 |
| REP-229 | **Searching MINT's Activity by digits still finds an amount while amounts are hidden** | - |
| REP-230 | **Look at what only a phone shows:** the camera's square view after its fix, the Android widgets, quick tiles, locks, the permission lines, and the GEAR tools in `REVIEW.md`, "Not checked with the owner" | Phone pictures from the owner |
| REP-231 | **Trim `FEATURES/DESIGN_SYSTEM.md` and `MODULES/MINT.md`,** about 6,000 words each, toward the 2,500 of the other files | After PLAN is built |
| REP-232 | **AI files for BASE:** add shopping items, chores, supplies and recipes, and change open shopping lines and chores. Each with Undo | REP-195's Plan part, checked on a phone |
| REP-233 | **AI files for CARE: routines only.** Add and change routines and their days, times and steps. Only routines are exported. Journal entries and Diary Cards are never in a file, in or out (owner, 22 December 2026) | REP-195's Plan part, checked on a phone |
| REP-234 | **AI files for HEAL, add only:** water, weight, sleep, activity and meals, each waiting for a yes, never exported, never a repeat of a record already there. Rewards as for a record typed by hand. No medicines (owner, 22 December 2026) | REP-195's Plan part, checked on a phone |
| REP-235 | **AI files for MINT, add only:** expenses, income, transfers and bills, each waiting for a yes, never exported. Accounts and categories are codes. Replaces the screenshot reader | What hint goes with a code ("AI" in the integrations rules) |
| REP-236 | **AI files for LINK:** add memories, dates and follow-ups and change open follow-ups. People are codes: no name or contact detail leaves the phone by itself | The same question about codes |

**Building waits for the owner.** Until then every row below is a list to review, not a queue to start. A row may be dropped or changed when its module is reviewed.

## Open work

### Structure and design

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-238 | **Focus silences the phone:** an optional PokéLife mode in Android's Do Not Disturb while a session runs (Android 15+, off by default), and a fixed "Focus session" line on the notification for a Samsung routine to match | The owner's report on what Routines lists for the new shortcuts | B2 |
| REP-239 | **The buddy dozes while the phone is on Do Not Disturb,** and app sounds stay silent. No rewards change | REP-238 | B2 |
| REP-065 | **Less clutter.** PLAN's Today, a list and the task editor, and CARE's main screens, still need a pass: count the controls, then fold or cut. Every precise control stays reachable | REP-160 | B2 |
| REP-056 | **First use of LINK.** Its first-use screens have not had the pass the other modules had: examples as placeholders, one next action, and a first record that takes a name and at most one more field | REP-160 | T2.23a |
| REP-038 | **Search across every module, and capture from anywhere** (share sheet, quick-settings tiles). No private text may leave its module's screen. The today part is built | A spec first | T2.23 |
| REP-119 | **Quick fill.** Built for four modules. Left: the same pay for LINK, BASE and PLAN cards as MINT (owner, 22 December 2026; amount from a simulation), remembering cards put off between openings (stored data, ask first), and more card types (a LINK phone or email: today LINK offers a card only once the player has made their own groups, a BASE area, MINT imports to confirm). CARE and HEAL have no cards | Owner decision | - |
| REP-157 | **Text size.** Titles and key labels are drawn in the bitmap font and do not grow with the phone's text size. Decided: everything grows | - | - |
| REP-158 | The launcher's grid editor draws name chips over the widgets' own labels | - | - |
| REP-148 | **Audit leftovers:** name the Pokémon that earned a reward at the moment it is paid, open the record itself from a Home row that names one, show a MINT bill's due date only where a record already names it, and walk the Pokédex, PC, Mart, Quests and PLAN's calendar, lists and settings with screenshots | REP-160 | - |
| REP-074 | **Navigation leftovers.** The place inside a module is lost when Android closes the app in the background. CARE and PLAN build their own headers instead of the shared one. WORLD has a test-only global in its code | - | - |
| REP-023 | One-off sizes in the screens (sprite grids, art widths) that are not a step of the spacing scale | - | - |
| REP-100 | **Photo viewer:** use it in BASE once BASE has photos. Also not built: phone files opened directly, slideshow, thumbnail strip, save or export, open in another app, video | REP-041 for BASE | - |

### Pokémon and economy

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-156 | **The other 12 Pokémon methods.** PLAN: Unown for notes. CARE: hot spring for calm, Dream World for writing. HEAL: Safari Zone for steps, Pokémon Sleep for nights, fishing rod for water, Pokémon Center for records. MINT: a trade for a paid bill. BASE: Rotom for upkeep, rock digging for stock, Pokéblocks for recipes. LINK: Delibird mail for follow-ups. A feature keeps its egg meter until its method ships | A design note per method, agreed with the owner | - |
| REP-159 | **Left from the equal-modules work:** WORLD's 24-hour away limit, an offer to mute reminders when a module is hidden, a weekly recap across modules (it covers tasks and focus only), a reward receipt with a next step, a line saying where a Pokémon was met, and a line saying a team is ready | REP-160 confirms each one | - |
| REP-063 | **Rewards for long-term effort.** A small weekly bonus read from a task's own weekly repeat days, then lifetime marks for display, then one fixed item at each far-apart mark. No goal options: goals are gone. The rules are in `FEATURES/POKEMON_ECOSYSTEM.md`, "Decided, not built" | A simulation, then the owner picks the ceiling | B6 |
| REP-068 | **Is every module level?** Measure how many Pokémon an ordinary active day finds in each life module and raise the everyday action of any that lags, with no daily limit. Re-measure first: 0.389.0 gave all six the same rules | Simulation | - |
| REP-069 | **Outbreaks for rare actions** (a pick of three better Pokémon) exist only in MINT. Left: the other modules' rare actions, and one shared pick screen | REP-068 | - |
| REP-048 | **Owner decisions of November not yet in the code.** They are listed under "Accepted, not built" | - | T3.31 |
| REP-044 | A use for the Dynamax Band. A fuller history on each Pokémon: its Ball, original nature and what happened to it (how it was met is already kept; ask first). Pokédex completion milestones, permanent and without streaks | - | T2.22 |
| REP-051 | Map art for the six newest regions (none could be fetched). Hitmontop evolves by level, although its condition is Attack equal to Defense. The economy simulation leaves out module drops, the shop and the Egg and Items reward focus | - | - |
| REP-053 | **Places and decorations** (`FEATURES/POKEMON_ECOSYSTEM.md`, "Ideas"). The Day Care, CARE's kitchen, the Pokémon Center, the Poké Mart counter, LINK's letters and eight more places are wanted too, one at a time. BASE's icon and scene are stand-ins until real Secret Base art is found | The owner approves each place | T2.21 |
| REP-128 | The economy simulation has not been run again since the buddy assist and the extra-berry find | - | - |
| REP-136 | **Cosmetic forms.** The Pokédex page header, CARE's visitors and the Hall of Fame party still draw the plain form. Moving art for variants, and a record of past catches, do not exist (the record needs its own table, ask first) | Arceus, Silvally, Burmy and Mothim follow the games (decided) | - |

### PLAN

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-151 | **Tracked days and countdowns.** Named states per day (office or WFH, condo or home) from a tap, a phone-calendar title or a weekly pattern, and from saved places once REP-169 exists. Order: the player, a calendar title, a saved place, the pattern. Countdowns with an optional repeat, reminders, days since, a page in Events and a home-screen widget. Neither pays | - | - |
| REP-153 | **Notes, documents:** images and attachments, tables, links between notes, templates (including a reviewer with tap to reveal), and PDF import | - | - |
| REP-154 | **Notes, record sheets:** ready-made sheets first, such as certifications with status, exam date and expiry, with an optional countdown or list link | REP-151 for the countdown | - |
| REP-152 | **Notes leftovers:** a launcher shortcut for quick capture, and links from a note to tasks or events | - | - |
| REP-058 | **Resetting checklists.** Unticked items at a reset are not written to a history, though the rule says they are. The phone calendar can only be shown, not copied in or read from a file | - | B1 |
| REP-080 | **Calendar sync edges:** one changed occurrence of an imported series, and all-day forms of skipped and end dates. Invitations stay read-only | - | - |
| REP-030 | **Small leftovers of the PLAN review:** turn a task into an event. The CARE half is in the CARE table | - | - |

### CARE

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-036 | **CARE depth.** An optional once-a-day diary reminder, a grounding tool (5-4-3-2-1) and a body scan, a History place, a readable journal export, a quick mood widget, and activity tags that show what goes with better days, on the phone only | Tags need a spec first | T3.25 |
| REP-030 | **CARE review leftovers.** Starter routines as keys (water, a stretch, a walk, wind down). History per routine. An in and out cue for eyes closed. Journal tags beyond the fixed six, with a filter. A visitor's notebook (favourite, pat spot, berry; ask first, it is stored). Care Play done through the scene's gestures, with its reward shown there. Reactions in a speaker box. A returning friend waiting on arrival. No meters, streaks, quotas or visitor timers | REP-160 | T3.25 |

### HEAL

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-060, REP-147 | **Nutrition, fast and accurate.** Recent foods in one tap, portions, repeat a meal, saved foods and meals, a recipe from saved foods, water on the same surface. An unknown is never shown as zero. The smallest slice is meal totals with a new sealed table (ask first). A barcode lookup comes later. The nutrition insight waits for this | Licence, region and credit review for the food data | B3 |
| REP-040 | **Symptoms, appointments and health notes** (wanted by the owner). Live workouts are only an idea now. More Health Connect kinds: steps, heart rate, sleep stages, nutrition | - | T3.27 |

### MINT

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-039 | **Specialist level.** Charts for trend, cash flow, net position and categories. Several receipts and other attachment types. Custom repeat rules for bills. | - | T3.27 |
| REP-059 | **Shorter account form:** name, kind and amount, the rest under More (built with REP-216). The category line of an activity row looks clipped at large text | REP-216 | B4 |
| REP-117 | **Import gaps.** A card payment is imported as income on the card instead of a transfer, and instalment charges are not linked to their plan | - | - |

### BASE

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-041 | **Specialist level.** A PLAN shopping task from a supply, and when an area was last done | REP-160 | T3.28 |
| REP-029 | "Put off" on a daily chore does the same as Skip. Deleting asks first in some places and offers Undo in others. A home-screen widget for today's chores | - | T3.28 |
| REP-112 | **Recipe book extras:** a built-in browser with a Save key, recipe photos, importing a Paprika file, meal plans | - | - |
| REP-121 | **Day agenda gaps.** Past days show only PLAN and LINK, upkeep is not in the agenda, "Remember this" uses today instead of the chore's due day | - | - |

### LINK

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-084 | **A shorter profile:** overview and contact first, then slambook, history, photos and connections, with secondary detail on demand. The person page still has two rows of tabs. Connections are missing from the export screen | - | L4 |
| REP-089 | **Search speed** on a large archive: no index, no measurement | - | L7 |
| REP-087 | **Home-screen widgets** for birthdays and important dates | REP-022 | L8 |
| REP-086 | **A Pokémon team for each person,** up to six, gaining EXP slowly over time and through memories and milestones. Rules for placement are decided | The economy numbers, confirmed by the owner | L9 |
| REP-043 | **Contacts.** A chooser for fields that changed on re-import (only empty fields are filled today), several phone numbers and emails, and an automated test of the contacts read. LINK's records are not sealed: see "Accepted, not built" | - | - |
| REP-079 | Groups imported from the phone's contacts, and linked people shown on an event's row in the calendar | - | - |

### WORLD

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-037 | **Content.** Story choices in Unova, Kalos, Alola, Galar, Paldea and Hisui (each has its five chapters). More Mythical episodes. Orre and the Ranger regions. A postgame for the main regions. Settlements and routes on the map. Mission history and Guardian records in the Journal. Storage, the Duskull Bank and more skills. Notifications for finds and story. Town and dungeon music | REP-160 | T3.24 |
| REP-037 | **Exploration XP** is still kept in WORLD's own data instead of the shared rank record (ask first) | - | T3.24 |

### GEAR

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-028 | **One home-screen widget** holding one to four favourite tools | REP-022 | T3.30 |
| REP-139 | **Camera.** The side-by-side comparison with the phone's own camera. Not built: giving a photo back to another app, a strip of the last photos, video, faster shutter. From REP-138: self-timer, burst, RAW, checking a gallery photo against a guide, the player's own guides | - | - |
| REP-113 | **Locket Photo Dater** is a temporary tool. Remove it once the owner's photos are done | The owner says so | - |

### Launcher and widgets

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-045 | Module widgets on the launcher's grid, landmarks that open modules, remembered positions, changing a widget's setup and cleaning up removed ones, launcher settings in the backup, and a first-run guide | REP-160 | T3.30 |
| REP-022 | **Upcoming birthdays on the launcher:** opt-in, first names only, generic words when locked | - | T3.30 |
| REP-140 | **Town maps:** Pokémon Square and Treasure Town are built. Left: how many Pokémon fit the narrow roads, and the three finds a day (REP-206) | - | T3.30b |
| REP-052 | **Town traps.** Red Rescue Team's own warp, sleep and status animations (Explorers of Sky art stands in), and the Hurt pose facing away. The length of a turn is derived, not read from the game | - | - |
| REP-126 | **Side panel extras:** weather at the trip's destination, and saved travel places | - | - |

### Reminders and connections

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-014 | **Provider review.** Terms, privacy and upkeep have not been reviewed for any live HEAL or MINT provider. No live bank connection exists or is claimed | Before any provider is added | - |
| REP-073 | **A master reminders switch for HEAL,** as the other modules have (ask first, it is a sealed setting). The launcher keeps its old layout on screen after Erase this device | REP-162 may cover the switch | - |

### Data and tests

| Id | Still open | Needs | Priority |
|---|---|---|---|
| REP-034 | **Seal LINK (with its photos) and the rest of CARE,** as HEAL and MINT are. BASE stays readable in the backup file. Also: no notification says that a copy is old | Ask first (sealing) | - |
| REP-008 | One archive format that holds the database and its attachments, encrypted as a whole | REP-034 | T4.36 |
| REP-020 | **One storage system.** The old single-document copies and the plain-file fallback are still there behind the per-module tables | Ask first | T4.34 |
| REP-050 | **Lean tests:** remove tests for old save shapes once REP-020 retires them, and pictures that only prove a screen draws | REP-020 | T1 |
| REP-033 | **Android tests** for what the home-screen widgets draw, and for a kill in the middle of a save. The second needs a design choice, because the last change is written a moment later by design | - | T2.20 |
| REP-135 | A change the phone failed to save is reported, but it stays only in memory until a later save succeeds | - | - |
| REP-132 | **Old rows grow forever** in CARE, MINT, HEAL and LINK | Owner decision, it would delete data | - |
| REP-133 | **Speed leftovers:** the day background drawn on the main thread, one search index for LINK, one shared clock for moving sprites, screens that redraw twice a second, sealing work done twice. Act only when a diagnostics report shows which one matters | Sealing part: ask first | - |
| REP-015 | **Asset list:** one checked list of every asset with its source, licence and credit. Today Credits names the sources only, and leaves out pokecrystal (the Johto map) and SilverDeoxys563 (older dungeon tilesets) | - | T4.35 |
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

## Waiting on the owner

Each question stands alone. Nothing changes until it is answered.

1. **REP-160.** The walk through the screens is done, apart from the ones only a phone shows (REP-230). Please send pictures of those when you can.
2. **REP-159.** The first round of equal-modules work left five pieces: an offer to mute a module's reminders when you hide it, a weekly recap across all modules, a reward message that suggests a next step, a line saying where you met a Pokémon, and a line saying a team is ready. Which do you still want?
3. **REP-119.** Should a Quick fill card you put off stay put off after the app closes?
4. **REP-063.** The rewards for long effort need a weekly ceiling. The simulation will show a light, a typical and a heavy week, and you choose.
5. **REP-069.** Should the Shiny Charm, and party Pokémon that help find shinies, also raise the odds in an outbreak? Today the outbreak's own fixed rolls count alone.
6. **REP-030.** CARE's visitors lean toward certain types without telling you. Should the app show that, or drop it?
7. **REP-060.** How do the Philippine food tables get onto the phone, as they may not be in this public repository or its downloads?
8. **REP-086.** How much EXP should a person's Pokémon team gain by itself each day, and from memories and milestones? You will get proposed numbers from a simulation to confirm.
9. **REP-132.** Old diary, money, health and memory rows are kept forever. Keep everything, or roll up rows older than an age you choose? Rolling up deletes detail.
10. **REP-037.** In WORLD, which side legendaries belong to which module, and which Guardian helps which module? Nothing is decided.
11. **REP-111.** The Media Converter uses a small ready-made video engine (ffmpeg) from an outside company, chosen for you by default. Keep it, use its fuller version, or have the app build its own?
12. **REP-113.** Are your Locket photos all dated? If so, the tool can go.
13. **REP-168.** Older specifications list work you have not confirmed since. (WORLD's list is answered: REP-204.) Keep it as ideas, plan it, or drop it?
14. **REP-227.** What should change in the drawing of the launcher's calendar page, which you did not pick?
15. **REP-224.** Which place should each Pokémon type evolve in? You will get a list to confirm.
16. **REP-167.** Finishing Rescue Team promises that expeditions find 5% more, but nothing does it. Make it true, or drop the words?
17. **REP-230.** Is the QR code in full screen fine as it is? You saw it and gave no answer.

**Defaults you did not choose.** Say if any is wrong.

- A BASE project has four statuses (Thinking, Planned, Done, Dropped) and no reward of its own.
- The Priority order of the `B` rows was Claude's. The clutter pass (REP-065) was a proposal.
- Whether other WORLD layers also follow "one layer each" for a legendary is assumed to be yes.

## Accepted, not built

Owner decisions the code does not show yet. They need no new answer, except where "ask first" applies.

| Id | Decision |
|---|---|
| REP-161, 162, 163 | The structure step of the review: see "Now" |
| REP-043 | **Seal LINK's records** like HEAL and MINT. Accepted, but it changes the database: its own session, and ask first |
| REP-060 | **Food data (D12):** saved and custom foods plus a barcode lookup, where only the barcode leaves the phone. Searching by text only if that is not enough. No online database is chosen until its licence, region and credit terms are reviewed. `MODULES/HEAL.md` holds the sources found |
| REP-086 | **LINK teams (D13):** LINK's own party is your team there, and other people have teams of up to six. Passive EXP is a small daily trickle with a weekly cap, no attendance and no decay. A simulation comes first |
| REP-048 | **WORLD legendary boosts (D4):** only the strongest one counts. The code still adds them together |
| REP-048 | **Focus with a stopwatch:** a session that counts up, beside the timer |
| REP-048 | **Pokémon growth closer to the games:** candy prices by growth rate, and base friendship by species. Exp. Candy is the wage and a true Rare Candy the prize, rebalanced. Super Candy stays |
| REP-048 | **Numbers in the Mystery Dungeon dialogue font,** tried on focus minutes, money, quantities and the calculator. Look at the code first: titles already use that font |
| REP-048 | **Professor Oak's portrait** in the introduction. No such art is in the app yet |
| REP-028 | **A widget for favourite GEAR tools (D9).** The two converters at the top of GEAR are built |
| REP-029 | **BASE export and erase (D3):** one export and one erase with a kind picker. The newer decision moves both into Me (REP-162), so build it there |
| REP-063 | **Long-term rewards (3 December):** a weekly bonus from a task's own repeat days, counted inside one calendar week with nothing carried over. Lifetime marks for display, later one fixed item at each. No ceiling was set |
| REP-156 | **Pokémon come in a different way for each feature.** Ten ways are built, twelve are left. Confirmed again in the walkthrough |

**Accepted on 22 December, then reopened as a starting point for the review.** Do not treat these as settled:

- WORLD's away limit goes from 12 to 24 hours, after a simulation.
- A hidden module keeps its reminders, and the app says so and offers to turn them off.
- Adding a medicine or health record may count toward its method. Taking a dose never does.
- Nights and steps read from Huawei Health count once each, for the last 8 days.
- When a method runs out (Unown, Rotom), it gives an ordinary Pokémon of the module's region.
- A bill's trade never costs a Pokémon: the trader offers, and the player accepts or declines.
- CARE's visitors stay as company and may still join.

## Parked

Not planned. The owner reopens one by naming it.

| Id | Parked |
|---|---|
| REP-042 | **GEAR depth.** Unit price, ratios, recipe scaling, prices with VAT and custom shares. Date sums in a better place. Timers typed in hours, minutes and seconds, with kept presets. World clock search, free ordering and 12-hour time. Quick-settings tiles for the flashlight and timer. A steadier stopwatch clock. Fewer ways to reach the same tools |
| REP-070 | A gameplay loop of its own for each module. The one-method-per-feature decision (REP-156) now covers most of it |
| REP-048 | **Design review leftovers.** BASE chores that repeat from when they are done, GEAR alarm clock, notes and a large-key calculator, PC boxes and summary pages, regional Pokédexes, a cry key and form entries in the Pokédex, portraits with emotions, canon fixes in WORLD, whole-number sprite scaling, the Buddy widget's crop, World and Gear audit leftovers, focus length steps on the slider |
| REP-024 | Weather exactly as in Red Rescue Team: rain timing, the sandstorm effect, slow colour changes |
| REP-022 | A now-playing media widget, and the fingerprint prompt in place of the phone's own lock screen |
| REP-064 | HEAL charts by the hour, sleep stages and scores, stress spread and Huawei's own baseline. The owner deferred them, because they need new sealed data |
| REP-046 | More from Huawei Health's pages (emotional wellbeing, high and low heart rate, HRV, period length). Closed by the owner as good enough |
| REP-075, REP-077 | A background check for updates, small updates from older versions, and art kept apart from the app download |
| - | A document scanner that reads text, currency rate history and alerts, direct links to a GEAR tool, a watch app or watch experiment |

## Dropped

Decided against. Do not propose them again as new.

- **PLAN goals and milestones,** with every reward that needed one. Saved goals are kept and can be copied to a note.
- **PLAN tags, projects, task statistics, saved filters and "N times a week" targets.** Lists are the one way to group tasks. A longer focus break cycle and more focus app rules went with them.
- **Caps on how often an action pays.** What stays: a record must be real, and it pays once.
- **A public release, store listing or web version** (REP-047).
- **LINK reminders to keep in touch every few weeks** (D8).
- **CARE's safety plan.** Built, then removed at the owner's request.
- **MINT card designs.** Built, then reverted at the owner's request. The colours stay.
- **GEAR's Device check and Barometer.** Coin and dice is part of the Picker. Sound meter and Network check stay.
- **A Game Corner for MINT:** gambling beside real money records.
- **An empty town map:** Rescue Team's "Square" is a placeholder picture, and Treasure Town's east has no walking data.
- **Merging things that only look alike** (checked in the code): the modules' separate pay steps, reminder settings, import plans, archive states, number readers and pickers. PLAN and BASE repeats are the one open case (REP-105).
