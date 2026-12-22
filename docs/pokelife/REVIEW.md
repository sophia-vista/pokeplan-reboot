# Product review: general to specific

**Owner's direction, 22 December 2026. Backlog: REP-160.** The app drifted from the owner's vision. The product is reviewed again in the order below, one step at a time. **During the review only documents and the backlog change; no app code.**

## How a step works

1. Claude shows, on one page, what the app does now and what the documents say.
2. The owner corrects it.
3. Claude writes down what the owner decided and nothing else. A gap stays an open question and is never filled with a recommendation.
4. The documents for that step are rewritten to the standard below, and the work it needs goes in the backlog.

## Order

| Step | Covers | State |
|---|---|---|
| 1. Structure | Tabs, what a module is, module home, navigation, settings, Home | Decided, not built |
| 2. Design | Spacing, alignment, boxes, type, and how a screen is checked | Next: waiting for the owner's screenshots |
| 3. Pokémon | How real life brings Pokémon, rewards, party, buddy, collection, quests | Waiting |
| 4. Life modules | PLAN, CARE, HEAL, MINT, BASE, LINK, one at a time | Waiting |
| 5. WORLD | Expeditions, town, story, places | Waiting |
| 6. GEAR | Tools and shelves | Waiting |
| 7. Launcher | Launcher, widgets, quick tiles | Waiting |
| 8. The rest | Notifications and reminders, imports and connections, backups and privacy, first run, search and Quick fill, the Me tab, sound | Waiting |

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

The navigation is behind a "Sections" key in the header, not on the screen.

**Design**

- Almost every gap uses a named size, but each screen picks its own. The rule is 16 between boxes. PLAN, HEAL and MINT use 16; CARE, BASE, LINK, Focus and the Pokédex use 12.
- `TokenBudgetTest` counts raw values, but no test checks that a screen uses the *right* named size, or that things line up. That relies on someone looking at a picture.

## Document standard

A document is rewritten to this standard when its step is done. Until then it may be long or out of date.

- **One owner per rule.** Other files link to it and do not repeat it.
- **Four parts, in this order:** *Purpose* (a few lines), *Rules* (what must hold), *As built* (what the app does today, with its version), *Ideas* (not decided, not to be built).
- **Limits and freedom.** Rules are limits and only the owner changes them. Ideas is the place to think freely: anything may be proposed there, with the rule it would bend named. An idea becomes a rule only when the owner says so.
- **History leaves.** Dates, old options and "was, then" text go to `docs/archive/` or stay in Git.
- **Size.** A module or feature file aims for 2,500 words. The largest today are MINT 20,000 and LINK 18,000.

## Open questions

1. **Step 2.** Which screens look wrong to the owner, with screenshots.
