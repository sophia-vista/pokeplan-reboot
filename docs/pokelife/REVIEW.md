# Product review: general to specific

**Owner's direction, 22 December 2026. Finished; what it decided is in the backlog and the owning files.** The app drifted from the owner's vision. The product is reviewed again in the order below, one step at a time. **During the review only documents and the backlog change; no app code.**

## How a step works

1. Claude first looks at how well-rated apps handle the same thing. Then it shows the owner **pictures of the current screens, always**, with a mockup beside them where it proposes a change.
2. The owner corrects it.
3. Claude writes down what the owner decided and nothing else. A gap stays an open question and is never filled with a recommendation.
4. The owning file is corrected first, then the work it needs goes in the backlog.

## Order

| Step | Covers | State |
|---|---|---|
| 1. Structure | Tabs, what a module is, module home, navigation, settings, Home | Decided, not built |
| 2. Design | Spacing, alignment, boxes, type, and how a screen is checked | Decided, not built |
| 3. Pokémon | How real life brings Pokémon, rewards, party, buddy, collection, quests | Decided, not built |
| 4. Life modules | PLAN, CARE, HEAL, MINT, BASE, LINK, one at a time | Done |
| 5. WORLD | Expeditions, town, story, places | Main pages done |
| 6. GEAR | Tools and shelves | Main pages done |
| 7. Launcher | Launcher, widgets, quick tiles | Main pages done |
| 8. The rest | Notifications and reminders, imports and connections, backups and privacy, first run, search and Quick fill, the Me tab, sound | Notifications, first run, the Me tab and settings done. Others waiting |

Step 8 is Claude's list of what might be overlooked. The owner may add to it or drop from it.

## What the owner has said so far

- **Structure.** The app is made of modules, and each module is made of domains. A module's home is an overview, a today screen. Its navigation holds that module's domains (PLAN: tasks, events, notes) and one Settings covering every domain in the module.
- **Module home (step 1).** In this order: the lead Pokémon scene, today from each domain, Quick actions, the party with the box for found Pokémon. BASE's room is its scene and opens in full with a tap.
- **Home tab (step 1).** One list of what is due today across all modules, then a card for each module.
- **GEAR (step 1).** A row at the top of the Modules list, set apart from the life modules.
- **Navigation (step 1).** A side menu inside each module: Today, its domains, then Settings. This replaces the earlier "leave navigation alone".
- **Settings (step 1).** A module's Settings holds the options for each domain, and its imports and connections. Reminders, reward switches, locks and data are in the Me tab for all modules together.
- **HEAL's domains (step 1).** Activity, Body, Records. Each goal sits next to what it measures. The other modules keep their domains.
- **Design.** There is a design system, yet spacing and alignment problems keep appearing.
- **Documents.** Concise, correct and up to date. Limits are written down, and there is room to think beyond them when a new feature is wanted.
- **No module in front.** The app leaned too much on PLAN. Home has no add key, PLAN can be hidden like any module, every module counts equally toward legendaries, and the Today widget lists tasks, routines and chores.

## What was found (read from the code at 0.389.0)

**Structure**

| Module | Home | Domains in its navigation | Settings |
|---|---|---|---|
| PLAN | Overview | Tasks, Events, Notes | Yes |
| CARE | Today | Routines, Calm, Dream | **None** |
| HEAL | Today | Activity, Body, Records, and also Goals and Connections | Yes |
| MINT | Overview | Accounts, Activity, Plans | Yes |
| BASE | The room, then an overview | Chores, Things, Notes | Yes |
| LINK | Overview | People, Memories, Reminders | Yes |
| WORLD | Overview | Explore, Expeditions, Town (with Finds and Skills), Journal, Game Corner | Yes |

The navigation is behind a **Menu** key in the header, not on the screen.

**Design**

- Almost every gap uses a named size, but each screen picks its own. The rule is 16 between boxes. PLAN, HEAL and MINT use 16; CARE, BASE, LINK, Focus and the Pokédex use 12.
- `TokenBudgetTest` counts raw values, but no test checks that a screen uses the *right* named size, or that things line up. That relies on someone looking at a picture.

## Documents

Every file was rewritten on 22 December 2026 to the standard in `README.md`, at the owner's request and ahead of steps 2 to 8. The rewrite recorded what was already decided and what the code does. It decided nothing new, so each step still starts with the owner's view, and its answers go into the owning file.

## Walkthrough

The owner confirms the documents a few rules at a time, general to specific.

| Round | State |
|---|---|
| 1. Product limits, modules, depth, rewards | Confirmed. Changed: safety copy in the cloud, named places, open module set, equal depth |
| 2. Pokémon | Done. Confirmed: one way for each feature, one place for each Pokémon, growth. Changed: Lures, special Pokémon and their shinies, any buddy, art from any game |
| 3. Design | Done. Confirmed: module colour in header and tab bar, page changes in blocks. Changed: fewer frames, 16 between boxes, even keys, open rows on Home, text that grows, a plain letters switch |
| 4. PLAN | Done. Confirmed: three domains and what is left out, reminders, calendar sync, event companions. Changed: a cut-short focus session pays part, the Tasks page, one page for a task, Events, Notes and their types, tracked days, countdowns. Also changed: one reward choice, notes pay each |
| 5. CARE | Done. Confirmed: three domains, gentle tone, the name Dream. Changed: its pages, one mood flow, steps in routines, scenes. Wanted: more calm tools, mood widget and reminder. Dropped: starter routines, looking back |
| 6. HEAL | Done. Confirmed: three domains, reminders, rewards, Huawei Health as the main way in. Changed: pages as lists with scenes, icons and charts, one water target, gentle ideas. Wanted: food, symptoms, appointments and notes. Not chosen: live workouts |
| 7. MINT | Done. Confirmed: a private notebook, cards and pay later, budgets and savings, bills and paydays, bank alerts. Changed: all its pages, widget amounts hidden until tapped, AI answers in place of its own reader. Wanted: charts |
| 8. BASE | Done. Confirmed: chores, upkeep, stock, shopping, recipes, items, warranties, berry plots. Changed: all its pages. Dropped: home projects, home notes. Chores build a house in place of the decorated room. Wanted: a chores widget |
| 9. LINK | Done. Confirmed: slambook, personality and stars, chapters. Changed: all its pages, sealing for all records and photos. Dropped: OneDrive |
| 10. WORLD | Done. Changed: all its pages and its menu, 24 hours away, the newer story scripts. Wanted one day: contests, Pokéathlon, cooking, camps, fossils, raids, Mega, Z-Moves, Terastal |
| 11. GEAR, launcher | Done. Confirmed: all tools. Changed: GEAR's pages, the launcher's look, its first scene, finds in towns, a Look and feel group in settings, the side panel |
| 12. Pokémon tab, Me, Home, first run | Done. Changed: Pokédex page, a Pokémon's own page, Me, first run, equal Quick fill pay, a backup before a database upgrade |
| 13. Second pass, all modules | Done, except the pages under "Not checked with the owner" below. Large text stays parked. Building is open: agents build one module at a time, PLAN first, and the owner sees before and after pictures of a module before it goes into the app |
| 14. Settings | Done. Confirmed: what no setting may change. Changed: one home for each setting, the settings pages, the settings that go, a fuller Look and feel group |
| 15. Skipped screens and phone pictures | Done. Changed: photo viewer, evolution, Quick fill, the games, forecast, routine editor (REP-224, REP-228), camera (REP-225), Backups (REP-226), calendar dots (REP-227). Open: the look of the launcher's calendar page |

### Not checked with the owner

- **Shown only as "not available", because they need a phone:** most of the pictures, GIF, video and audio, photo details, compass, level, waypoints, sound meter and Locket tools in GEAR, and parts of the QR, flashlight and network tools.
- **Parts seen only on a phone:** the Android widgets, the quick tiles, the locks, and the permission lines under Notifications.
- **Shown, no answer yet:** the QR code in full screen; the drawing of the launcher's calendar page, which the owner did not pick (REP-227).

## Open questions

Asked at the step they belong to. The ones tied to a backlog row are in `IMPLEMENTATION_BACKLOG.md`, "Waiting on the owner".

**Step 2, design**
1. Which other screens look wrong?

**Step 4, life modules**
2. BASE: what happens to the decorations already in a save? (Projects and notes in a save are deleted, owner.)
3. HEAL: how do the Philippine food tables get onto the phone, without being in the public repository?
4. HEAL and BASE: does "Remind me" stay on each medicine and chore, with only the general switches in Me?

**Step 8, the rest**
5. GEAR: should date sums move from World clock to Everyday sums?
