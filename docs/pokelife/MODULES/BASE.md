# BASE

## Purpose

BASE keeps the household in order for one person: what needs doing, what is running low, what needs upkeep and when, and what was already done.

It is not a task manager, a finance tracker, a general notes app, property management or a smart home. It works fully offline and with Pokémon rewards off. The one thing that uses the network is recipes: importing one from a link, and the recipe browser.

On screen the module is **Base**. Saved names keep the older word `home`.

## Rules

### Boundaries

| Record | Owner |
|---|---|
| Household chores and their history, upkeep, warranties, supplies, belongings, recipes | BASE |
| General tasks, projects with steps, focus, all notes, household ones too | PLAN |
| Purchases, bills and transactions | MINT. BASE may hold a reference the player chose, never an amount, account or copy. Restocking makes no transaction |
| People and service providers | LINK |
| Recipe nutrition | HEAL. The two are not linked |
| Calculators and converters | GEAR |

**A chore shown in PLAN**
- A repeating chore is a BASE record, never a PLAN repeating task. The player may choose to show it in PLAN; that task only mirrors the chore's current occurrence.
- Finishing, reopening or dropping it in PLAN does the same to the chore. It is completed once and pays once, in BASE.
- Removing it from PLAN leaves the chore. Deleting the chore removes the mirror. Turning a chore into a real PLAN task must say that this makes a new PLAN record.

**Links** from a chore to a LINK memory, PLAN event, CARE entry or MINT bill hold two references only. Removing a link or one side deletes nothing else, and linking pays nothing. **Remember this** on a chore opens a memory form with its title and the day.

### Today

The order of the screen is in `../FEATURES/DESIGN_SYSTEM.md`, "Moving around".

- **The house is the picture at the top. Tapping it opens the inside** ("The house"). It is not in the menu.
- Below it, only what needs attention, in this order: chores due or overdue, upkeep that is overdue or coming up, supplies running low, warranties ending soon. Each row opens its record. It is not a list of everything and not a chart page.
- The keys **Chore** and **Shopping** open the add form and the shopping list.
- One search covers every BASE record, says what kind each result is, opens it, and works offline.

### How the pages look

- **Home screen widget "Chores today":** chores and upkeep due today or overdue, each with a tick. No names while BASE is locked.
- **Menu:** Today, Chores, Stock, Things (items and warranties), Recipes, Settings.
- **Today:** the scene, what is due with a tick, what runs low with **To list**, the berry plots as one line with **Pick**, then the keys Chore and Shopping.
- **Chores** is one list of chores and upkeep, grouped by area. Each row has a tick, its due day and a bar that fills as it comes due. It fills from the day the chore or upkeep was last done, or added, to its due day, and is full from then on. An area heading says when a chore in it was last done. A record with no due day has no bar. The bar changes no colour and passes no judgement. Upkeep sits in its item's area; without one, under Everywhere.
- **Stock** has minus and plus keys on every row, with one item icon for all of them, and opens the shopping list. Recipe rows have one too; chore rows have none, so names stay on one line.
- **Shopping** is a list to tick, grouped by area. A tick puts a line in the basket, which is remembered until it is put away. **Put away** asks on one screen how much to add to each ticked supply, starting at 1, and offers Undo. A ticked line with no supply is simply cleared.
- **Recipes** is a page of its own, with **From a link**, **Browse** and **Add** at its foot. **Cooking** shows one step at a time in large text, with a timer, the servings and the next step.
- Each list page opens on a scene with BASE's lead: inside the team base for Chores, Kangaskhan's storage for Stock, Kecleon's shop for Shopping, the guild's dining hall for Recipes.

**One record's page.** The less-used keys of a record sit under **More** on its page. An upkeep schedule has no page of its own: it opens under its row and on its item's page.

- **Shopping:** a line to add on top, things by area with what is left or the recipe they are for, then the basket. **Put away** and **Share list** are at the foot; a line written from a recipe says which one.
- **A supply:** what is left in large figures between minus and plus, whether it is low, its settings, then its last changes.
- **An item:** its warranty first, then its next care with a tick, what was done before, and its details.
- **A chore:** when it is due and when it was last done, its last 14 days without a judgement, its settings, **Done** and **Skip**.
- **A recipe:** time and servings, ingredients with their amounts lined up, the steps, **Cook** and **Add to shopping**.

### Areas

An area is an optional label such as Kitchen or Storage, never a required step, a room tree or a floor plan. Areas can be added, renamed, reordered and archived. Archiving or deleting one never deletes what is in it.

### Chores

Chores is one list of chores and upkeep. What was done, what is paused and what is archived sit behind **Done before**.

**Chores**
- Only a title is needed. Optional: instructions, area, category, minutes, a first date, a repeat and a reminder.
- Repeats are daily, on chosen weekdays, weekly, monthly or yearly, every 1 to 99. No expressions to write. A week starts on the first weekday chosen in **Me**, so "every 2 weeks on chosen weekdays" counts those weeks, and changing the setting can move such a chore by a week.
- One tap completes a chore, from its row. It can also be skipped, put off, paused, resumed or archived. Pausing and archiving keep the history. A daily chore has no Put off: that is Skip.
- A chore with no date waits for whenever. **Skip** leaves it for today and it waits again tomorrow. **Put off** brings it back on the chosen day. It is never overdue: after that day it simply waits again.
- Deleting anything in BASE happens at once and offers Undo. Erasing in Me asks first.
- Each occurrence stands alone: finishing one does not finish the next, putting one off does not move the rest, and an early finish counts.
- **Missed chores never pile up.** Only the latest occurrence is shown. No penalty, no streak, no shaming words.
- Editing a chore or its repeat never changes past entries.
- **Count from when done** (off unless chosen, for repeats without chosen weekdays): the next due day is one interval after the day it was done or skipped. Done or skipped today, it cannot be done again today. Done before it is due, it moves the date and finds nothing, so ticking it early cannot be repeated for Pokémon. After the first time, move it with Put off; the first date no longer applies.
- **Done before** opens on a chart of chores and upkeep done in each of the last six weeks.
- History remembers what was done, skipped and put off. "Last done 8 Dec" is a plain date, never a count of days.
- With no chores yet, common ones are offered as one-tap starters.
- A supply's page has **Add to Plan**: a PLAN task "Buy" and its name, for today. It is not added twice and is not tied to the stock.

**Upkeep**
- Planned upkeep and finished upkeep are different things. A finished record keeps its own date and notes when the schedule changes later.
- Only a title is needed. It may name a belonging, instructions, notes and a cost. **A cost is a note in the player's words, never a transaction.**
- A schedule is one-time or repeating, either by the calendar or counted from when it was last done. Completing it records the event and sets the next date.

### Things

Stock and Shopping are pages of their own. Things holds items and their warranties.

**Stock**
- Only a name is needed. Optional: quantity, unit, low point, area, category and notes.
- Quantity can be set, added to or taken from, with an optional reason. It never goes below zero: the player is asked to correct the entry.
- **Unknown is not zero and not low.** A supply is low when its known quantity is at or under the player's own low point. No low point is ever guessed. The low notice can be dismissed; that changes nothing else.

**Shopping**
- The list is low supplies plus lines added by hand, grouped by area. One thing to buy appears once.
- **Put away** adds the asked amount to the supply (an unknown quantity becomes that amount) and takes the line off the list. A supply still low after that stays listed.
- **Copy the list as text** copies names only, and sends nothing anywhere.

**Items**
- One record per belonging, shared by the inventory and upkeep. Only a name is needed. Optional: category, brand, model, serial number, purchase date, area and notes. Price and seller are never required.
- An item can have warranties: provider, cover, dates, reference and notes. BASE never guesses cover or legal rights, and never deletes an expired warranty on its own.
- Deleting an item says what goes with it. Archiving is offered where history matters.

### Recipes

- A recipe is a name, and optionally one photo, a category, link, servings, prep and cook minutes, ingredient lines, steps and a note. Lines are free text.
- **The photo** is chosen with Android's picker, shrunk and kept in the app's private storage, unsealed like the rest of BASE. Copies that leave the phone and the BASE export carry it. A deleted or replaced photo is kept 35 days; erasing recipes removes photos at once.
- **Servings** scale only the quantity that starts a line, on screen, never in the saved recipe. Quantities inside a line and lines without one stay as written. No unit is converted.
- **Add ingredients to Shopping** lists the lines. What Stock already has starts unticked, with the amount beside it (owner, 28 December 2026); everything else starts ticked, and the player can change any line.
  - A supply counts as there when its amount is known, above zero and not low. A low one and one that is not counted stay ticked and say so.
  - The names must be the same food after the amount, the unit, sizes and cuts ("large", "minced"), anything in brackets or after a comma, and plurals are taken away. Nothing looser: "sesame oil" is not "Oil". A needed amount is never compared with the amount in Stock, because units are not converted. A name already on the list is skipped. It touches no supply, and nothing in PLAN or MINT.
- This is a recipe book with a shopping shortcut. It is not meal planning or nutrition, and it matches Stock only for that first tick.

**Importing a recipe**
- The player pastes a link and taps **Get recipe**, or shares a page to PokéLife and picks **Recipe**. No recipe is refreshed, and apart from the browser below nothing is fetched at any other time.
- One request goes to that site only: no cookies, no account, a generic app name, nothing about the player or the household. An http link is fetched as https. A link with a name or password in it is refused. At most 3 MB and 15 seconds.
- Only the recipe that the page declares is read. A page without one is not guessed at; the player may save the link alone. The page is not logged or kept, and pictures are not downloaded.
- What was read fills an ordinary form to check first. **Save** keeps it, **Cancel** keeps nothing.
- A link already in the book opens that recipe instead. A failure says what happened and never loses what the player typed.
- An AI answer file can add whole recipes too, without photos (`FEATURES/AI_FORMAT.md`, `base.recipe`).

**Browsing**
- **Browse** in Recipes opens a web page inside the app: an address line, **Back** and **Save recipe**. Save recipe sends the page's address to the import above.
- Only https pages open; an http link is loaded as https and other kinds of link do nothing. No search service is built in.
- The page gets no way into the app, the files or the location. Cookies and stored site data are cleared when the browser closes. Addresses are not kept or logged.

**Cooking Library**
- Recipes has three entry points inside the same page: **My Recipes**, **Explore** and **Learn**. The local search covers personal recipes and the library, including titles, aliases, ingredients and curated keywords. It needs no network or AI.
- Explore has flexible frameworks and reusable components, such as sauces and marinades. Learn has techniques, ingredient guides, fundamentals, troubleshooting and food safety.
- A framework has ordered slots. A slot may be required or optional, single or multiple choice, and may accept a custom entry. Each folded slot shows its choices. Hiding a custom field keeps its contents. Remove clears those entries, and Reset restores the current framework's defaults and closes its editors. One Review recipe action stays at the foot of the page and opens the ordinary editable recipe form.
- Built ingredients and steps are copied into the saved recipe in authored preparation order, ending with assembly steps. Missing quantities and instructions stay missing. Duplicate ingredients are not combined across components. Component yield and use notes are copied into the recipe note. The saved recipe keeps source framework and component ids, step learning links and safety notes, but later bundled library changes never rewrite it. Too much combined content is refused before review instead of being cut.
- Substitutions belong to the ingredient use or component they were authored for. They show a starting amount where authored, what changes in flavour or texture, and cautions. They are never applied automatically.
- Tips and guides are shown only when explicitly linked to a recipe, step, component, framework or ingredient. Safety limits appear at the applicable step and in the Learn entry, with sources and review dates. Ordinary explanations are expandable. Returning from a guide keeps the recipe step and framework choices.
- Built-in content is versioned JSON in `assets/cooking/library.json`, packaged into the app for offline use. Stable ids identify entries.
- The player makes their own **parts** and **frameworks**. Both stay in BASE and creating or editing them never edits repository files. Starters are read only: **Duplicate to edit** makes an own copy.
- A part has a type (Aromatics, Protein, Liquid, Slow add-in, Quick greens, Vegetable, Topping, Sauce, Base or one the player names), the servings it is written for, ingredients, optional steps and **Ready to eat?** (fully cooked, chicken, ground beef or other raw meat). A framework slot takes parts by type.
- A framework has ordered slots, each with a name, the types it takes, one or many picks, required or optional, and a step used when the picked part has none. It has final steps and the slot before which raw meat is checked.
- **Servings:** the builder asks. Each part scales from its own servings. Ingredients marked to stay one batch do not scale, also later in the saved recipe. A sauce stays one batch unless the player changes it. A starter part with a yield is one batch; other starter parts count per serving. A part with no servings is left as written.
- **Raw meat:** a raw part always adds a "cooked through" step before the framework's chosen slot (the final steps if none), and never before the part itself. Chicken is 74?C (165?F) and ground beef 71?C (160?F), with the sourced tip. Other raw meat gets no number. The app cannot judge cooking time from typed steps, so it does not try.
- These personal fields, frameworks included, travel with the BASE Recipes export and erase, and older backups without them still open with empty values. Deleting a personal component removes its links without changing saved recipes.

### The house

A team base from Red Rescue Team that finished chores and upkeep build. It took the place of the Secret Base room and its decorations.

- **Points:** a paid chore adds 1 and paid upkeep 2. Chores and upkeep recorded before the house existed count the same, once.
- **Stages:** a small hut, a building site from 10 points, the finished house from 40.
- **Designs:** the game's 16. The player chooses the first one at the start and may change it until it is finished. Every 50 points after 40 allow one more, chosen by the player, and it stands already finished. The player chooses which of their houses stands.
- Today shows the standing house with BASE's lead in front. Tapping it opens its inside, where BASE's party stands, with the player's houses and the berry plots below.
- Inside and outside use the game's own pictures of that design and stage.
- A view, never a place: it holds and moves no Pokémon. Nothing falls down, wears out or asks for a visit.
- It works with rewards off; only the points stop. Undo takes nothing back.
- **The old room:** its decorations and their places are removed from the save for good, only after a backup holding them is written. Without one they stay and the removal is tried again at the next start.

### Berry plots

- **Four plots** *(tune)* sit under the inside of the house, with nothing to buy or unlock. Nothing withers, needs a visit or sends a notification. A ripe berry waits as long as it takes.
- Each grows a random berry of the five flavours in **8 real hours** *(tune)*, also while the app is closed. A clock turned back never delays it by more than that.
- A paid chore or upkeep waters the first growing plot not yet watered. A watered plot gives 2 berries *(tune)*, otherwise 1. There is no watering key and extra watering is not saved up.
- Tapping a ripe plot puts the berries in the Bag and starts the next one. There is no Undo. A berry that does not fit pays 1 Poké.
- If berries flood the Bag, change the 8 hours or the 2, never a reward rule.

### Settings

BASE's Settings holds how early upkeep and warranties warn, and the areas. Three lines at its foot lead to **Me**, which holds BASE's reminders with their hour and names, the reward switch, the lock, and export and erase by kind.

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

- A chore done and upkeep done are BASE's paid work. One occurrence or due date pays once, however often it is undone and done again. A chore with no date is one occurrence, whichever day it is done.
- A new record pays the flat "record kept" reward once: chore, supply, item, upkeep, warranty, recipe or area. Editing, quantities, the shopping list, scaling, schedule changes, skipping, viewing and reminders pay nothing.
- A Quick fill card that gives a supply its amount or its area pays once for that supply, only with rewards on.
- **Household content never decides a species, a rarity or a reward's size.**

### Privacy

- Household records show routines, belongings and where things are. All of it is private. It stays on the phone, with no sync, advertising or telemetry.
- No title, area, supply, quantity, item, serial number, cost, warranty, recipe or file name reaches WORLD, the launcher, the reward service or a log. A reward event carries an opaque id, the module, a reference, a broad kind and a time.
- No location, ever. Camera, photos and files are asked for only when used, through Android's own pickers, and refusing them never breaks BASE.
- BASE is not sealed the way HEAL and MINT are, which the owner confirmed. It is in the daily backup and follows the shared data rules.
- The player can export everything or one kind, and erase one record, one kind or all of BASE. That never touches Pokémon, the Bag, PLAN or MINT. Erasing recipes keeps the shopping lines made from them.

### Outside BASE

More than one property, landlord tools or rent; shared households and accounts; smart-home control or watching the home; price comparison and full shopping; meal planning; accounting; project management; a general wiki.

## As built

Checked line by line at 0.389.0, and corrected where the code had moved on at 0.525.0.

- **Supply units** of the player's own.
- **Examples with More ideas** for supplies, upkeep and items too, not only chores.
- **Today:** the house with BASE's lead, what is due with ticks, low supplies with **To list**, warranties, the berry plots as one line with **Pick** (tapping it shows the trees), the Chore and Shopping keys, one line each for the Secret Base visitor, Rotom, Pokéblocks and rock digging, and the party. Upkeep shows from 14 days ahead and warranties from 30.
- **Ways to find Pokémon** (`../FEATURES/POKEMON_ECOSYSTEM.md`): chores, upkeep, cooking with **Finish** on the last step, and **Put away**. BASE has no egg meter. All follow the reward switch.
- **Home** can tick a chore that is due: the chore's own completion, with the same Undo, hidden while BASE is locked. BASE upkeep and other rows have no such key.
- A change to a repeat applies to the whole schedule from a chosen date; "this and later ones" is not offered.
- Search leaves out what is archived and one-time upkeep that is finished.
- Chore entries are kept for 400 days and the last 300 stock changes are kept. A supply shows its last five.
- The first **Remind me** on a chore turns BASE reminders on. The other kinds offer theirs once reminders are on.
- Recipe limits: 1,000 recipes, 100 ingredients, 100 steps, servings to 999.
- Items are always both inventory and upkeep records.
- Reminders, the reward switch, the lock, export and erase are in Me. The today screen follows the common order.
- Sharing a page to the recipe import and a live fetch have not been tried on a phone.

## Decided, not built

Nothing.

## Ideas

- **Asked and not chosen:** expiry dates on supplies, photos of receipts and belongings, a meal plan for the week.
- Barcode capture for supplies; household documents from an outside source the player picks.
- A reward for a household upkeep milestone. It must be real finished work that cannot be split up to earn more.
- For recipes: tags, ratings, a timer from a step, unit conversion, importing a Paprika file.
- An extension most often meets three rules: one household, one person; no second task manager or money tracker; nothing household leaves the phone.
