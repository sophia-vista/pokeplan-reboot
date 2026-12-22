# BASE

## Purpose

BASE keeps the household in order for one person: what needs doing, what is running low, what needs upkeep and when, where a useful detail was written down, and what was already done.

It is not a task manager, a finance tracker, a general notes app, property management or a smart home. It works fully offline and with Pokémon rewards off. The one thing that uses the network is importing a recipe from a link.

On screen the module is **Base**. Saved names keep the older word `home`.

## Rules

### Boundaries

| Record | Owner |
|---|---|
| Household chores and their history, upkeep, warranties, supplies, belongings, projects, recipes, household notes | BASE |
| General tasks, projects with steps, focus, general notes | PLAN. A PLAN note may link to a BASE note |
| Purchases, bills and transactions | MINT. BASE may hold a reference the player chose, never an amount, account or copy. Restocking makes no transaction |
| People and service providers | LINK |
| Recipe nutrition | HEAL. The two are not linked |
| Calculators and converters | GEAR |

**A chore shown in PLAN**
- A repeating chore is a BASE record, never a PLAN repeating task. The player may choose to show it in PLAN; that task only mirrors the chore's current occurrence.
- Finishing, reopening or dropping it in PLAN does the same to the chore. It is completed once and pays once, in BASE.
- Removing it from PLAN leaves the chore. Deleting the chore removes the mirror. Turning a chore into a real PLAN task must say that this makes a new PLAN record.

**Links** from a chore to a LINK memory, PLAN event, CARE entry or MINT bill hold two references only. Removing a link or one side deletes nothing else, and linking pays nothing. **Remember this** on a chore or a finished project opens a memory form with its title and the day.

### Today

The order of the screen is in `../FEATURES/DESIGN_SYSTEM.md`, "Moving around".

- **The Secret Base room is the picture at the top. Tapping it opens the full room** (not built). The room is not in the menu.
- Below it, only what needs attention, in this order: chores due or overdue, upkeep that is overdue or coming up, supplies running low, warranties ending soon. Each row opens its record. It is not a list of everything and not a chart page.
- **Quick actions** add a chore, a supply, a shopping line or a note from one title.
- One search covers every BASE record, says what kind each result is, opens it, and works offline.

### How the pages look

Not built (REP-198).

- **Menu:** Today, Chores, Stock, Things (items and warranties), Recipes, Settings.
- **Today:** the scene, what is due with a tick, what runs low with **To list**, the berry plots as one line with **Pick**, then the keys Chore and Shopping.
- **Chores** is one list of chores and upkeep, grouped by area. Each row has a tick, its due day and a bar that fills as it comes due. The bar changes no colour and passes no judgement.
- **Stock** has minus and plus keys on every row and opens the shopping list.
- **Shopping** is a list to tick, grouped by area. **Put away** adds what was bought to the stock.
- **Recipes** is a page of its own. **Cooking** shows one step at a time in large text, with a timer, the servings and the next step.
- Each page has a scene: inside the team base for Chores, Kangaskhan's storage for Stock, Kecleon's shop for Shopping, the guild's dining hall for Recipes.

**One record's page** (not built, REP-219)

- **Shopping:** a line to add on top, things by area with what is left or the recipe they are for, then the basket. **Put away** and **Share list** are at the foot.
- **A supply:** what is left in large figures between minus and plus, whether it is low, its settings, then its last changes.
- **An item:** its warranty first, then its next care with a tick, what was done before, and its details.
- **A chore:** when it is due and when it was last done, its last 14 days without a judgement, its settings, **Done** and **Skip**.
- **A recipe:** time and servings, ingredients with their amounts lined up, the steps, **Cook** and **Add to shopping**.

### Areas

An area is an optional label such as Kitchen or Storage, never a required step, a room tree or a floor plan. Areas can be added, renamed, reordered and archived. Archiving or deleting one never deletes what is in it.

### Chores

Chores holds two views: `Chores | Upkeep`.

**Chores**
- Only a title is needed. Optional: instructions, area, category, minutes, a first date, a repeat and a reminder.
- Repeats are daily, on chosen weekdays, weekly, monthly or yearly, every 1 to 99. No expressions to write.
- One tap completes a chore, from its row. It can also be skipped, put off, paused, resumed or archived. Pausing and archiving keep the history.
- Each occurrence stands alone: finishing one does not finish the next, putting one off does not move the rest, and an early finish counts.
- **Missed chores never pile up.** Only the latest occurrence is shown. No penalty, no streak, no shaming words.
- Editing a chore or its repeat never changes past entries.
- History remembers what was done, skipped and put off. "Last done 8 Dec" is a plain date, never a count of days.
- With no chores yet, common ones are offered as one-tap starters.

**Upkeep**
- Planned upkeep and finished upkeep are different things. A finished record keeps its own date and notes when the schedule changes later.
- Only a title is needed. It may name a belonging, instructions, notes and a cost. **A cost is a note in the player's words, never a transaction.**
- A schedule is one-time or repeating, either by the calendar or counted from when it was last done. Completing it records the event and sets the next date.

### Things

Things holds four views: `Stock | Shopping | Items | Projects`.

**Stock**
- Only a name is needed. Optional: quantity, unit, low point, area, category and notes.
- Quantity can be set, added to or taken from, with an optional reason. It never goes below zero: the player is asked to correct the entry.
- **Unknown is not zero and not low.** A supply is low when its known quantity is at or under the player's own low point. No low point is ever guessed. The low notice can be dismissed; that changes nothing else.

**Shopping**
- The list is low supplies plus lines added by hand, grouped by area. One thing to buy appears once.
- **Bought** updates the linked supply, asking for the amount if it was unknown, with Undo. A low supply leaves the list only with a new quantity.
- **Copy the list as text** copies names only, and sends nothing anywhere.

**Items**
- One record per belonging, shared by the inventory and upkeep. Only a name is needed. Optional: category, brand, model, serial number, purchase date, area and notes. Price and seller are never required.
- An item can have warranties: provider, cover, dates, reference and notes. BASE never guesses cover or legal rights, and never deletes an expired warranty on its own.
- Deleting an item says what goes with it. Archiving is offered where history matters.

**Projects** (to be removed, REP-199)
- A project is one planned purchase or improvement: a name, and optionally an area, a rough budget, a target date and a note. Status is Thinking, Planned, Done or Dropped, set freely.
- **No milestones, sub-projects, dependencies or percentages.** Something that needs steps belongs in PLAN.
- The budget is text the player types. It is never added up or compared with MINT.
- A project may point to one MINT transaction, chosen from a list of dates and payees that never shows an amount, and only dates when MINT is locked. If the transaction is gone, it reads "no longer in MINT".
- Marking a project Done offers **Add as an asset** once, with a check never, every 6 months or every year. Deleting that item keeps the project.
- An occasional job at another home is a project with a note. BASE has one household.

### Notes

Notes holds two views: `Notes | Recipes`.

**Notes** (to be removed, REP-199: household notes are PLAN notes)
- Practical household reference: manuals, measurements, router details, where things are, service details. A title, and optionally a category, text, area or item. Search covers the text.
- No folders, backlinks, block editor or wiki.

**Recipes**
- A recipe is a name, and optionally a category, link, servings, prep and cook minutes, ingredient lines, steps and a note. Lines are free text.
- **Servings** scale only the quantity that starts a line, on screen, never in the saved recipe. Quantities inside a line and lines without one stay as written. No unit is converted.
- **Add ingredients to Shopping** lists the lines, all ticked; the player unticks what is at home. A name already on the list is skipped. It touches no supply, and nothing in PLAN or MINT.
- This is a recipe book with a shopping shortcut. It is not meal planning, a pantry matcher or nutrition.

**Importing a recipe**
- The player pastes a link and taps **Get recipe**, or shares a page to **Recipe (PokéLife)**. Nothing is fetched at any other time, and no recipe is refreshed.
- One request goes to that site only: no cookies, no account, a generic app name, nothing about the player or the household. An http link is fetched as https. A link with a name or password in it is refused. At most 3 MB and 15 seconds.
- Only the recipe that the page declares is read. A page without one is not guessed at; the player may save the link alone. The page is not logged or kept, and pictures are not downloaded.
- What was read fills an ordinary form to check first. **Save** keeps it, **Cancel** keeps nothing.
- A link already in the book opens that recipe instead. A failure says what happened and never loses what the player typed.

### The house

Not built (REP-200). It takes the place of the Secret Base room and its decorations below, which the owner found do not fit the Mystery Dungeon art.

- BASE's scene shows a team base from Red Rescue Team. **Finished chores and upkeep build it:** a small hut, then a building site, then the finished house.
- After that, more houses can be built, one for each of the game's 16 designs, and the player chooses which one stands.
- Tapping the house opens its inside, where BASE's party stands. Inside and outside use the game's own pictures of that house and stage.
- A view, never a place: it holds and moves no Pokémon. Nothing falls down, wears out or asks for a visit.
- Open: how much work each stage takes, and what a save that already has decorations gets for them.

### The Secret Base room (until the house is built)

A Hoenn Secret Base room in Pokémon Emerald art, with BASE's party standing among the decorations the player placed.

- **A view, never a place.** It holds, assigns and moves no Pokémon. An empty party shows an empty, furnished room.
- **No upkeep.** Nothing wilts, gathers dust or asks for a visit.
- It works with rewards off; only earning stops.
- **The look follows the main type of BASE's lead.** It cannot be chosen.

| Look | Types of the lead |
|---|---|
| Tree | Grass, Bug, Flying |
| Shrub | Normal, Fairy, Psychic, or no lead |
| Red cave | Fire, Fighting, Dragon |
| Brown cave | Rock, Ground, Steel |
| Blue cave | Water, Ice, Ghost |
| Yellow cave | Electric, Dark, Poison |

- **One room, one size,** with the same 44 cells in every look, so a change of look or party never moves or loses a decoration.
- **Decorations** are 42 sprites: dolls, mats, desks, plants, tents, bricks, ornaments and others. Each is owned once and is only for show: no effect, no price for selling, not in the Bag. One per cell; a mat lies flat and Pokémon may stand on it.
- **Arrange:** placing, moving and putting away are free and unlimited, each with Undo.
- **Earning:** a paid chore adds 1 point and paid upkeep 2. Every 5 points *(tune)* bring one random decoration the player does not own. It stops when all are owned. A new save starts with three. Undo takes nothing back.

### Berry plots

- **Four plots** *(tune)* sit under the room, with nothing to buy or unlock. Nothing withers, needs a visit or sends a notification. A ripe berry waits as long as it takes.
- Each grows a random berry of the five flavours in **8 real hours** *(tune)*, also while the app is closed. A clock turned back never delays it by more than that.
- A paid chore or upkeep waters the first growing plot not yet watered. A watered plot gives 2 berries *(tune)*, otherwise 1. There is no watering key and extra watering is not saved up.
- Tapping a ripe plot puts the berries in the Bag and starts the next one. There is no Undo. A berry that does not fit pays 1 Poké.
- If berries flood the Bag, change the 8 hours or the 2, never a reward rule.

### Settings

One Settings for all of BASE: areas and the options of each domain. Which settings live in **Me** instead is decided in `../FEATURES/DESIGN_SYSTEM.md`, "Moving around".

### Reminders

The engine, quiet hours and permissions are in `../ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md`, "Reminders". All BASE reminders start off, are chosen record by record, come once and never nag.

| Record | When |
|---|---|
| Chore | The day of its next open occurrence. Never for an overdue one |
| Upkeep | A chosen number of days before its next date |
| Supply | Once, when it runs low |
| Warranty | A chosen number of days before it ends |

- Changing, finishing, pausing, archiving or deleting the record updates or cancels its reminder. An old notification can never change a record that is gone.
- A chore's notification offers **Done**, which is the chore's own completion. Every kind offers **Tomorrow**. No notification records upkeep, restocks or changes a warranty.
- The lock screen says only the kind, such as "A chore is due". A name shows after unlocking, and only if the player allowed it. The shared store never holds household words.

### Pokémon

What holds in every module is in `../FEATURES/POKEMON_ECOSYSTEM.md`, "What every module promises"; its method table lists BASE's methods. Amounts are in `../../economy.md`. Only this is BASE's own:

- A chore done and upkeep done are BASE's paid work. One occurrence or due date pays once, however often it is undone and done again.
- A new record pays the flat "record kept" reward once: chore, supply, item, upkeep, warranty, note, project, recipe or area. Editing, quantities, the shopping list, scaling, schedule changes, skipping, viewing and reminders pay nothing.
- **Household content never decides a species, a rarity or a reward's size.**

### Privacy

- Household records show routines, belongings and where things are. All of it is private. It stays on the phone, with no sync, advertising or telemetry.
- No title, area, supply, quantity, item, serial number, cost, note, warranty, project, recipe or file name reaches WORLD, the launcher, the reward service or a log. A reward event carries an opaque id, the module, a reference, a broad kind and a time.
- No location, ever. Camera, photos and files are asked for only when used, through Android's own pickers, and refusing them never breaks BASE.
- BASE is not sealed the way HEAL and MINT are, which the owner confirmed. It is in the daily backup and follows the shared data rules.
- The player can export everything or one kind, and erase one record, one kind or all of BASE. That never touches Pokémon, the Bag, PLAN or MINT. Erasing recipes keeps the shopping lines made from them.

### Outside BASE

More than one property, landlord tools or rent; shared households and accounts; smart-home control or watching the home; price comparison and full shopping; meal planning; accounting; project management; a general wiki.

## As built

**Small parts the rules above do not name**

- **Supply units** of the player's own.
- **Examples with More ideas** for supplies, upkeep and items too, not only chores.

Checked in the code at 0.389.0.

- **The regrouping is built.** The menu (still behind a **Sections** key) lists Chores, Things, Notes and Settings, with the views named above.
- **Today:** the whole room, with **Arrange** and the berry plots, sits at the top. Tapping the picture does nothing outside Arrange. Below are what needs a look, Quick actions, the Secret Base visitor, and the party. Upkeep shows from 14 days ahead and warranties from 30.
- **Home** can tick a chore that is due: the chore's own completion, with the same Undo, hidden while BASE is locked. BASE upkeep and other rows have no such key.
- Chores show as Due, Later and History. A change to a repeat applies to the whole schedule from a chosen date; "this and later ones" is not offered.
- Search leaves out what is archived and one-time upkeep that is finished.
- Chore entries are kept for 400 days and the last 300 stock changes are kept. A supply shows its last five.
- The first **Remind me** on a chore turns BASE reminders on. The other kinds offer theirs once reminders are on.
- Recipe limits: 1,000 recipes, 100 ingredients, 100 steps, servings to 999.
- Items are always both inventory and upkeep records.
- Settings also holds the reward switch, reminders, export and erase.
- A screen reader can use the decoration box and the keys, but not pick a cell in the room.
- Sharing a page to the recipe import and a live fetch have not been tried on a phone.

## Decided, not built

| What | Backlog |
|---|---|
| One record's page: shopping, supply, item, chore, recipe | REP-219 |
| The pages as described above | REP-198 |
| The house in place of the room and decorations | REP-200 |
| Home projects and home notes leave BASE | REP-199 |
| A widget to tick today's chores | REP-029 |
| Side menu in place of the Sections key | REP-161 |
| Reminders, reward switch, lock, export and erase only in Me | REP-162 |
| The common order of the today screen | REP-163 |
| Rotom (upkeep), rock digging (stock), Pokéblocks (recipes), replacing the egg meter | REP-156 |
| A PLAN shopping task from a supply, "last done" for an area | REP-041 |
| Photos in the shared photo viewer | REP-100 |
| A LINK person as a service provider | REP-168 |

## Ideas

- **Asked and not chosen:** expiry dates on supplies, photos of receipts and belongings, a meal plan for the week.
- Barcode capture for supplies; household documents from an outside source the player picks.
- A reward for a household upkeep milestone. It must be real finished work that cannot be split up to earn more.
- For recipes: photos, tags, ratings, a timer from a step, unit conversion, importing a Paprika file.
- An extension most often meets three rules: one household, one person; no second task manager or money tracker; nothing household leaves the phone.
